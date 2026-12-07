package fr.luc.riftnavigator.network;

import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Serveur vers client : le vaisseau du joueur vient de sauter. Pendant {@code ticks} ticks, le client efface
 * la vitesse que Sable fait heriter au joueur de son vaisseau (voir {@link fr.luc.riftnavigator.warp.JumpInertia}).
 */
public record JumpSettlePayload(int ticks) implements CustomPacketPayload {

    public static final Type<JumpSettlePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RiftNavigator.MOD_ID, "jump_settle"));

    public static final StreamCodec<FriendlyByteBuf, JumpSettlePayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.ticks()),
            buf -> new JumpSettlePayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
