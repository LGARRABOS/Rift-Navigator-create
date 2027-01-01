package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player fires or releases their grapple. */
public record GrapplePayload(boolean fire) implements CustomPacketPayload {
    public static final Type<GrapplePayload> TYPE = new Type<>(TheRift.id("grapple"));
    public static final StreamCodec<FriendlyByteBuf, GrapplePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, GrapplePayload::fire, GrapplePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
