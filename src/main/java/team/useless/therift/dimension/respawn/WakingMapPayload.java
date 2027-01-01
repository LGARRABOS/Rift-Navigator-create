package team.useless.therift.dimension.respawn;

import team.useless.therift.TheRift;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: waking stones known to the player in their world, and the temple as long as it is not done. {@code open}: open the map, otherwise
 * only update it.
 */
public record WakingMapPayload(boolean open, List<Stone> stones) implements CustomPacketPayload {
    public static final Type<WakingMapPayload> TYPE = new Type<>(TheRift.id("waking_map"));

    /**
     * @param name  name given by the player, empty without a name
     * @param owner name of whoever placed it, empty for a stone of the game
     * @param mine  placed by this player
     * @param home  they respawn there
     */
    public record Stone(String key, BlockPos pos, String name, String owner, boolean mine, boolean home) {
        /** Key of the temple still to be done: a place to go to, not a stone, so no travel. */
        private static final String TEMPLE = "temple_goal";

        static Stone temple(BlockPos entrance) {
            return new Stone(TEMPLE, entrance, "", "", false, false);
        }

        public boolean goal() {
            return key.equals(TEMPLE);
        }

        static final StreamCodec<ByteBuf, Stone> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Stone::key, BlockPos.STREAM_CODEC, Stone::pos,
                ByteBufCodecs.STRING_UTF8, Stone::name, ByteBufCodecs.STRING_UTF8, Stone::owner, ByteBufCodecs.BOOL, Stone::mine, ByteBufCodecs.BOOL, Stone::home, Stone::new);
    }

    public static final StreamCodec<ByteBuf, WakingMapPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, WakingMapPayload::open,
            Stone.CODEC.apply(ByteBufCodecs.list()), WakingMapPayload::stones, WakingMapPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
