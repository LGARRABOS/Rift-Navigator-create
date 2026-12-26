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
 * @param keys   etapes du trajet, dans l'ordre ; la camera ralentit a chacune
 * @param length duree en ticks, avant le retour au joueur
 */
public record ScenePayload(List<Key> keys, int length) implements CustomPacketPayload {
    /**
     * @param tick  moment de l'etape
     * @param at    place de la camera
     * @param look  point regarde
     * @param shake tremblement, en blocs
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
    }, buf -> new ScenePayload(buf.readList(b -> new Key(b.readVarInt(), b.readVec3(), b.readVec3(), b.readFloat())), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
