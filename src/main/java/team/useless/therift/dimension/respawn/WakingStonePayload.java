package team.useless.therift.dimension.respawn;

import team.useless.therift.TheRift;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the stone where this player respawns, to draw it open for them alone. */
public record WakingStonePayload(Optional<GlobalPos> stone) implements CustomPacketPayload {
    public static final Type<WakingStonePayload> TYPE = new Type<>(TheRift.id("waking_stone"));
    public static final StreamCodec<ByteBuf, WakingStonePayload> CODEC =
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC).map(WakingStonePayload::new, WakingStonePayload::stone);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
