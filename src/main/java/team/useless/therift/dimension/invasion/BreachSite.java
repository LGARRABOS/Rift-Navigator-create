package team.useless.therift.dimension.invasion;

import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Where a breach pierces the ground, and which way it faces (the team, 29 December 2026: some opened against a wall or in the ground). Each place is judged on
 * the blocks of the moment, in sixteen directions: the whole volume of the model must be free, the ground flat beneath, and the street clear in front of
 * the maw. The least bad one is kept if there is no good one: an attack always has its breach.
 */
record BreachSite(Vec3 floor, float yaw, double flaw) {
    /** Bounds of the model: half-width, half-depth, setback of its middle, height. */
    private static final double WIDE = 3.7, DEEP = 3.2, BACK = 1.1;
    private static final int TALL = 8;
    /** What it must see clear in front of it, in blocks. */
    private static final int AHEAD = 14, CLEAR = 9;
    private static final int TURNS = 16, SAMPLES = 220, REACH = 16;
    private static final double APART = 9, ALIKE = 1.2;
    /** Enough good places seen: no need to look further. */
    private static final int ENOUGH = 6;

    /**
     * @param places cells where one can stand
     * @param route  where one heads from this cell, or null
     * @param taken  breaches already there
     */
    @Nullable
    static BreachSite find(ServerLevel level, List<BlockPos> places, Function<BlockPos, Vec3> route, List<Vec3> taken, RandomSource random) {
        final List<BlockPos> left = new ArrayList<>(places);
        final List<BreachSite> good = new ArrayList<>();
        double best = Double.MAX_VALUE;
        for (int seen = 0, fine = 0; seen < SAMPLES && fine < ENOUGH && !left.isEmpty(); ) {
            final int i = random.nextInt(left.size());
            final BlockPos at = left.get(i);
            left.set(i, left.getLast());
            left.removeLast();
            if (taken.stream().anyMatch(t -> t.closerThan(Vec3.atCenterOf(at), APART)) || !FlowField.standable(level, at)) {
                continue;
            }
            seen++;
            final BreachSite site = judge(level, at, route.apply(at));
            fine += site.flaw < 1 ? 1 : 0;
            if (site.flaw < best + ALIKE) {
                best = Math.min(best, site.flaw);
                good.add(site);
            }
        }
        final double limit = best + ALIKE;
        good.removeIf(s -> s.flaw > limit);
        return good.isEmpty() ? null : good.get(random.nextInt(good.size()));
    }

    static BreachSite judge(ServerLevel level, BlockPos at, @Nullable Vec3 towards) {
        final Ground ground = new Ground(level, at);
        final double base = ground.floor(0, 0);
        final double roof = level.canSeeSky(at.above(2)) ? 0 : 6;
        BreachSite best = null;
        for (int turn = 0; turn < TURNS; turn++) {
            final double angle = turn * Mth.TWO_PI / TURNS, fx = -Math.sin(angle), fz = Math.cos(angle);
            double flaw = roof;
            if (towards != null) {
                final Vec3 way = towards.subtract(Vec3.atBottomCenterOf(at)).multiply(1, 0, 1).normalize();
                flaw += 3 * (1 - way.x * fx - way.z * fz);
            }
            flaw += 4 * Math.max(0, CLEAR - ground.ahead(base, fx, fz)) + ground.body(base, fx, fz);
            if (best == null || flaw < best.flaw) {
                best = new BreachSite(new Vec3(at.getX() + 0.5, at.getY() + base, at.getZ() + 0.5), (float) (angle * Mth.RAD_TO_DEG), flaw);
            }
        }
        return best;
    }

    /** Columns around a place, read only once. */
    static final class Ground {
        private static final int SIDE = 2 * REACH + 1, LOW = -6, HIGH = TALL + 2;
        private final ServerLevel level;
        private final BlockPos at;
        /** Top of each block, from LOW to HIGH; 0 = empty, 2 = liquid. */
        private final float[][] columns = new float[SIDE * SIDE][];

        Ground(ServerLevel level, BlockPos at) {
            this.level = level;
            this.at = at;
        }

        private float[] column(int x, int z) {
            final int key = (x + REACH) * SIDE + z + REACH;
            if (columns[key] == null) {
                final float[] tops = columns[key] = new float[HIGH - LOW + 1];
                final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(at.getX() + x, at.getY(), at.getZ() + z);
                if (!RiftWorld.here(level, p)) {
                    Arrays.fill(tops, 2);
                    return tops;
                }
                for (int y = LOW; y <= HIGH; y++) {
                    p.setY(at.getY() + y);
                    final BlockState state = level.getBlockState(p);
                    if (!state.getFluidState().isEmpty()) {
                        tops[y - LOW] = 2;
                    } else if (!state.isAir()) {
                        final VoxelShape shape = state.getCollisionShape(level, p);
                        tops[y - LOW] = shape.isEmpty() ? 0 : (float) shape.max(Direction.Axis.Y);
                    }
                }
            }
            return columns[key];
        }

        /** Ground of the column at about this height; -9: hole or liquid. */
        double floor(int x, int z) {
            return floor(x, z, 0);
        }

        double floor(int x, int z, double near) {
            final float[] tops = column(x, z);
            for (int y = Math.min(HIGH, (int) Math.ceil(near)); y >= LOW; y--) {
                final float top = tops[y - LOW];
                if (top > 0) {
                    return top > 1 ? -9 : y + top;
                }
            }
            return -9;
        }

        /** Blocks the model would go through, and ground too high or too low beneath it. */
        double body(double base, double fx, double fz) {
            double flaw = 0;
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    final double along = (x * fx + z * fz + BACK) / DEEP, side = (x * -fz + z * fx) / WIDE;
                    if (along * along + side * side > 1) {
                        continue;
                    }
                    final float[] tops = column(x, z);
                    for (int y = 0; y <= TALL; y++) {
                        final float top = tops[y - LOW];
                        flaw += top <= 0 || y + top <= base + 0.5 ? 0 : 1;
                    }
                    final double floor = floor(x, z, base);
                    flaw += floor < base - 1.05 ? 2 : floor < base - 0.55 ? 0.3 : 0;
                }
            }
            return flaw;
        }

        /** Length of clear street in front of the maw, three blocks wide, one step at a time; higher near it, so that it is seen. */
        int ahead(double base, double fx, double fz) {
            double walk = base;
            for (int d = 1; d <= AHEAD; d++) {
                double next = -9;
                for (int s = -1; s <= 1; s++) {
                    final int x = Mth.floor(0.5 + fx * d - fz * s), z = Mth.floor(0.5 + fz * d + fx * s);
                    final double floor = floor(x, z, walk + 0.5);
                    if (floor < walk - 1.05 || floor > walk + 1.05) {
                        return d - 1;
                    }
                    final float[] tops = column(x, z);
                    for (int y = Mth.ceil(floor); y < floor + (d <= 7 ? 6 : 3) && y <= HIGH; y++) {
                        if (tops[y - LOW] > 0) {
                            return d - 1;
                        }
                    }
                    next = s == 0 ? floor : next;
                }
                walk = next;
            }
            return AHEAD;
        }
    }
}
