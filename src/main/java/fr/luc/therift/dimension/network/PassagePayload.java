package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Serveur vers client : le joueur va traverser une faille (vaisseau qui saute, ou voyageur a pied). Le client
 * couvre le saut par le vortex ({@code client/RiftPassage}) au lieu de l'ecran de chargement.
 *
 * @param minMillis  duree minimale du vortex, en millisecondes (selon la distance)
 * @param otherLevel le joueur change de monde (le vortex attend le nouveau monde)
 * @param wreck      saut devie : le vortex vire au rouge, avec secousses et alarme
 */
public record PassagePayload(int minMillis, boolean otherLevel, boolean wreck) implements CustomPacketPayload {

    public static final Type<PassagePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "passage"));

    public static final StreamCodec<FriendlyByteBuf, PassagePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.minMillis());
                buf.writeBoolean(p.otherLevel());
                buf.writeBoolean(p.wreck());
            },
            buf -> new PassagePayload(buf.readVarInt(), buf.readBoolean(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
