package team.useless.therift.dimension.invasion;

import team.useless.therift.dimension.world.RiftWorld;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ShortOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Walking paths from all around to a goal, computed once for all invaders: Minecraft's pathfinding does not go far enough. The computation
 * starts from the goal and is spread over the ticks. It reads the blocks of the moment, so a player's wall is walked around.
 */
final class FlowField {
    private static final int RADIUS = 64, DEPTH = 26, PER_TICK = 1500;
    private static final int STEP_UP = 1, DROP = 3;

    final BlockPos goal;
    private final ServerLevel level;
    private final Long2ShortOpenHashMap distance = new Long2ShortOpenHashMap();
    private final Long2LongOpenHashMap next = new Long2LongOpenHashMap();
    private final LongArrayFIFOQueue open = new LongArrayFIFOQueue();

    FlowField(ServerLevel level, BlockPos goal) {
        this.level = level;
        this.goal = goal;
        distance.defaultReturnValue((short) -1);
        distance.put(goal.asLong(), (short) 0);
        open.enqueue(goal.asLong());
    }

    boolean done() {
        return open.isEmpty();
    }

    int size() {
        return distance.size();
    }

    void advance() {
        advance(PER_TICK);
    }

    /** All at once, but no further than this number of steps. */
    void reach(int steps) {
        while (!open.isEmpty() && distance.get(open.firstLong()) < steps) {
            advance(1);
        }
    }

    void advance(int cells) {
        final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < cells && !open.isEmpty(); i++) {
            final long from = open.dequeueLong();
            final int x = BlockPos.getX(from), y = BlockPos.getY(from), z = BlockPos.getZ(from);
            final short far = (short) (distance.get(from) + 1);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                final int nx = x + side.getStepX(), nz = z + side.getStepZ();
                if (Math.abs(nx - goal.getX()) > RADIUS || Math.abs(nz - goal.getZ()) > RADIUS) {
                    continue;
                }
                // the path is walked backwards: the walker comes from over there, so it can jump a step or drop down
                for (int dy = -STEP_UP; dy <= DROP; dy++) {
                    at.set(nx, y + dy, nz);
                    final long key = at.asLong();
                    if (Math.abs(at.getY() - goal.getY()) > DEPTH || distance.containsKey(key) || !standable(level, at)) {
                        continue;
                    }
                    distance.put(key, far);
                    next.put(key, from);
                    open.enqueue(key);
                }
            }
        }
    }

    /** Steps to the goal, -1 if it cannot be reached from here. */
    int steps(BlockPos pos) {
        final long key = nearest(pos);
        return key == Long.MIN_VALUE ? -1 : distance.get(key);
    }

    /** The cell reached by following the path for this number of steps. */
    @Nullable
    BlockPos ahead(BlockPos pos, int steps) {
        long key = nearest(pos);
        if (key == Long.MIN_VALUE) {
            return null;
        }
        for (int i = 0; i < steps && next.containsKey(key); i++) {
            key = next.get(key);
        }
        return BlockPos.of(key);
    }

    private long nearest(BlockPos pos) {
        long best = Long.MIN_VALUE;
        int least = Integer.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 1, 1))) {
            final short d = distance.get(p.asLong());
            if (d >= 0) {
                final int cost = p.distManhattan(pos) * 100 + d;
                if (cost < least) {
                    least = cost;
                    best = p.asLong();
                }
            }
        }
        return best;
    }

    /** A reachable cell, at random, at this walking distance. */
    @Nullable
    BlockPos pick(RandomSource random, int least, int most) {
        final List<BlockPos> found = within(least, most);
        return found.isEmpty() ? null : found.get(random.nextInt(found.size()));
    }

    /** Cells from which a breach can attack this goal: far enough on foot, and as the crow flies. */
    List<BlockPos> outskirts(int least, int most) {
        final double far = least * 0.8;
        final List<BlockPos> found = within(least, most);
        found.removeIf(p -> Mth.square(p.getX() - goal.getX()) + Mth.square(p.getZ() - goal.getZ()) < far * far);
        return found;
    }

    /** All the cells at this walking distance from the goal. */
    List<BlockPos> within(int least, int most) {
        final List<BlockPos> found = new ArrayList<>();
        distance.long2ShortEntrySet().fastForEach(e -> {
            if (e.getShortValue() >= least && e.getShortValue() <= most) {
                found.add(BlockPos.of(e.getLongKey()));
            }
        });
        return found;
    }

    /** The goal is clear enough to be reached: at least this number of cells around. */
    static boolean roomy(ServerLevel level, BlockPos goal, int cells) {
        if (!standable(level, goal)) {
            return false;
        }
        final FlowField field = new FlowField(level, goal);
        while (!field.done() && field.size() < cells) {
            field.advance(16);
        }
        return field.size() >= cells;
    }

    static boolean standable(ServerLevel level, BlockPos pos) {
        if (!RiftWorld.here(level, pos)) {
            return false;
        }
        final double feet = top(level, pos);
        if (feet > 0.5 || !level.getFluidState(pos).isEmpty() || top(level, pos.above()) > 0 || top(level, pos.above(2)) > 0) {
            return false;
        }
        final double floor = top(level, pos.below());
        return feet > 0.3 || floor > 0.85 && floor <= 1;
    }

    private static double top(ServerLevel level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return 0;
        }
        final VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
    }
}
