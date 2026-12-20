package fr.luc.riftnavigator.network;

import fr.luc.riftnavigator.RiftNavigator;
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
 */
public record PassagePayload(int minMillis, boolean otherLevel) implements CustomPacketPayload {

    public static final Type<PassagePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RiftNavigator.MOD_ID, "passage"));

    public static final StreamCodec<FriendlyByteBuf, PassagePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.minMillis());
                buf.writeBoolean(p.otherLevel());
            },
            buf -> new PassagePayload(buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
