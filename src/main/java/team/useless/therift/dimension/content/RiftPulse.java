package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Pulse of the rift: a cycle shared by everyone, read from the world time: 10 min of calm phase, 3 min of dark phase (the team's
 * choice of 23 December 2026, close to a Minecraft day; before: 30 s and 10 s). Pulsing blocks (property {@code lit})
 * realign at each change of phase through a scheduled tick, saved with the chunk. The sky and sounds of the pulse
 * (dimension, later) will read the same cycle.
 */
public final class RiftPulse {
    public static final int PERIOD = 15_600;
    public static final int DARK = 3_600;
    /**
     * At most this delay between two realignments of a block: after a sleep (shift of the cycle), it follows within 20
     * s.
     */
    private static final int RESYNC = 400;

    /**
     * Shift of the cycle in The Rift (sleeping skips the dark phase, 23 December 2026): saved in {@code RiftWorldData}, copied
     * here by the server and sent to the clients. Other dimensions ignore it.
     */
    private static volatile long serverOffset, clientOffset;

    private RiftPulse() {
    }

    public static void setOffset(boolean client, long offset) {
        if (client) {
            clientOffset = offset;
        } else {
            serverOffset = offset;
        }
    }

    /** Time of the cycle: game time, plus the shift in The Rift. */
    public static long time(Level level) {
        if (level.dimension() != team.useless.therift.dimension.world.RiftWorld.LEVEL) {
            return level.getGameTime();
        }
        return level.getGameTime() + (level.isClientSide() ? clientOffset : serverOffset);
    }

    public static boolean lit(Level level) {
        return Math.floorMod(time(level), PERIOD) < PERIOD - DARK;
    }

    /** At this place: in a dungeon, it is always calm (asked by the team, 28 December 2026). */
    public static boolean lit(ServerLevel level, BlockPos pos) {
        return lit(level) || team.useless.therift.dimension.dungeon.DungeonRules.holds(level, pos);
    }

    /** Ticks until the next change of phase (at least 1). */
    public static int untilChange(Level level) {
        long t = Math.floorMod(time(level), PERIOD);
        long next = t < PERIOD - DARK ? PERIOD - DARK : PERIOD;
        return (int) Math.max(1, next - t);
    }

    /** Realigns the block with the phase and schedules the next change. */
    public static void sync(BlockState state, ServerLevel level, BlockPos pos) {
        boolean lit = lit(level, pos);
        if (state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, state.getBlock(), Math.min(untilChange(level), RESYNC));
    }
}
