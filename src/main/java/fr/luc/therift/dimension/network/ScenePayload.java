package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Serveur vers client : la camera du joueur quitte ses yeux et suit un trajet ({@code client/SceneCamera}).
 *
 * @param keys   etapes du trajet, dans l'ordre ; la camera passe par chacune sans s'arreter ; deux etapes au meme endroit font une pause
 * @param length duree en ticks, avant le retour au joueur
 * @param entry  facon de quitter les yeux du joueur
 * @param start  heure du jeu ou le trajet commence, pour suivre ce qui bouge au serveur ; -1 : des que possible
 * @param aboard joueur a bord d'un vaisseau : il suit son mouvement, le client ne le tient pas en place
 * @param cut    la camera passe a un autre endroit a ce tick, sous un noir complet ; -1 : un seul trajet. La derniere etape d'avant et la premiere
 *               d'apres (a ce tick) ne sont pas reliees
 * @param timed  le serveur fait quelque chose a heure fixe apres le changement de lieu : la scene n'attend pas que le decor soit pret
 * @param more   une autre scene suit ({@code Cinematic.next}) : a la fin, le client reste dans le noir et la demande ; elle a {@code cut} 0
 */
public record ScenePayload(List<Key> keys, int length, Entry entry, long start, boolean aboard, int cut, boolean timed, boolean more) implements CustomPacketPayload {
    /** Fondu au noir ; coupe nette ; ou a la sortie du vortex, sous son eclat blanc. */
    public enum Entry {
        FADE, CUT, VORTEX
    }

    public ScenePayload(List<Key> keys, int length, Entry entry, long start, boolean aboard) {
        this(keys, length, entry, start, aboard, -1);
    }

    public ScenePayload(List<Key> keys, int length, Entry entry, long start, boolean aboard, int cut) {
        this(keys, length, entry, start, aboard, cut, false, false);
    }

    public ScenePayload onTime() {
        return new ScenePayload(keys, length, entry, start, aboard, cut, true, more);
    }

    public ScenePayload followed() {
        return new ScenePayload(keys, length, entry, start, aboard, cut, timed, true);
    }

    public ScenePayload(List<Key> keys, int length) {
        this(keys, length, Entry.FADE, -1, false);
    }

    /**
     * @param tick  moment de l'etape
     * @param at    place de la camera
     * @param look  point regarde
     * @param shake tremblement, en blocs ; seulement pour un choc de quelques ticks : plus long, il gene (Luc, 27 decembre 2026)
     */
    public record Key(int tick, Vec3 at, Vec3 look, float shake) {
    }

    public static final Type<ScenePayload> TYPE = new Type<>(TheRift.id("scene"));
    public static final StreamCodec<FriendlyByteBuf, ScenePayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeCollection(p.keys(), (b, key) -> {
            b.writeVarInt(key.tick());
            b.writeVec3(key.at());
            b.writeVec3(key.look());
            b.writeFloat(key.shake());
        });
        buf.writeVarInt(p.length());
        buf.writeEnum(p.entry());
        buf.writeVarLong(p.start());
        buf.writeBoolean(p.aboard());
        buf.writeVarInt(p.cut());
        buf.writeBoolean(p.timed());
        buf.writeBoolean(p.more());
    }, buf -> new ScenePayload(buf.readList(b -> new Key(b.readVarInt(), b.readVec3(), b.readVec3(), b.readFloat())), buf.readVarInt(),
            buf.readEnum(Entry.class), buf.readVarLong(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
