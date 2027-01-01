package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player opens or folds their glider. */
public record GliderPayload(boolean open) implements CustomPacketPayload {
    public static final Type<GliderPayload> TYPE = new Type<>(TheRift.id("glider"));
    public static final StreamCodec<FriendlyByteBuf, GliderPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, GliderPayload::open, GliderPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
