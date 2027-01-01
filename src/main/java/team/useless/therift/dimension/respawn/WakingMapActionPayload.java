package team.useless.therift.dimension.respawn;

import team.useless.therift.TheRift;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: leave for this stone, or rename it if a name is given. Empty key: open the carried map (key press). */
public record WakingMapActionPayload(String key, Optional<String> name) implements CustomPacketPayload {
    public static final Type<WakingMapActionPayload> TYPE = new Type<>(TheRift.id("waking_map_action"));
    public static final StreamCodec<ByteBuf, WakingMapActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), WakingMapActionPayload::key,
            ByteBufCodecs.optional(ByteBufCodecs.stringUtf8(64)), WakingMapActionPayload::name, WakingMapActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
