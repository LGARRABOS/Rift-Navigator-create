package fr.luc.riftnavigator.network;

import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Serveur vers client : le vaisseau du joueur est dans le sous-espace. Sens de la course (normale de la faille) et
 * duree restante en ticks ; une duree de 0 met fin a l'effet.
 */
public record SubspacePayload(float nx, float ny, float nz, int ticks) implements CustomPacketPayload {

    public static final Type<SubspacePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RiftNavigator.MOD_ID, "subspace"));

    public static final StreamCodec<FriendlyByteBuf, SubspacePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeFloat(p.nx());
                buf.writeFloat(p.ny());
                buf.writeFloat(p.nz());
                buf.writeVarInt(p.ticks());
            },
            buf -> new SubspacePayload(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
