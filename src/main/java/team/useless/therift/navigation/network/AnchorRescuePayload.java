package team.useless.therift.navigation.network;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: "rescue rift" button of an anchor's screen. */
public record AnchorRescuePayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<AnchorRescuePayload> TYPE = new Type<>(TheRift.id("anchor_rescue"));
    public static final StreamCodec<FriendlyByteBuf, AnchorRescuePayload> CODEC =
            StreamCodec.of((buf, p) -> buf.writeBlockPos(p.pos()), buf -> new AnchorRescuePayload(buf.readBlockPos()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
