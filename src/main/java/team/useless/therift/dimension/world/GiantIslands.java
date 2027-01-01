package team.useless.therift.dimension.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Giant islands of the dungeon biomes (the team's decision of 21 December 2026): ordinary islands have the ground of the crash island (rift grass); the reefs, the
 * petrified forest, the crystal fields and the abyss are each one giant island, the size of the crash island (about 800 blocks). One per cell of {@link #CELL}
 * blocks, irregular outline. Place drawn from the world seed ({@link RiftSeed}): in worlds born since 29 December 2026, the grid of cells is shifted at random
 * and the island can be anywhere in its own, at least {@link #APART} blocks from the others (before, always towards the middle of a fixed cell: all worlds
 * looked alike, see {@link RiftOpening}). A cell is found with {@link #cellX} and {@link #cellZ}, never by dividing by {@link #CELL}. Biome drawn at random for
 * each island, in no order (the team's choice of 21 December 2026).
 */
public final class GiantIslands {
    public static final int CELL = 2048;
    /** No giant island less than this distance from the centre of the crash island. */
    private static final int CRASH_CLEARANCE = 1300;

    /** Wanted distance between the centres of two islands, and distance below which the cell stays empty. */
    private static final int APART = 1500, LEAST = 1250;
    /** Places tried per cell. */
    private static final int TRIES = 40;

    /** Value of the island at the limit of its biome: it spills a little over the void around it (about 30 blocks). */
    public static final double BORDER = -0.08;

    public enum Kind { FOREST, CRYSTAL, ABYSS, REEFS }

    /**
     * Outline of an island: five waves (amplitude, phase) of 2, 3, 5, 9 and 17 bumps around the radius. The first elongates it. The sum
     * of the amplitudes never exceeds {@link #ROUGH}: the dungeons always have room.
     */
    public record Shape(double a2, double p2, double a3, double p3, double a5, double p5, double a9, double p9, double a17, double p17) {
        double at(double angle) {
            return 1.0 + a2 * Math.sin(2 * angle + p2) + a3 * Math.sin(3 * angle + p3) + a5 * Math.sin(5 * angle + p5)
                    + a9 * Math.sin(9 * angle + p9) + a17 * Math.sin(17 * angle + p17);
        }
    }

    private static final double ROUGH = 0.31;

    public record Island(int x, int z, double radius, Kind kind, long seed, Shape shape) {
        /** 1 at the centre, 0 on the coast, negative outside (-1 at two radii and more). */
        public double value(double px, double pz) {
            return contour(px - x, pz - z, radius, shape);
        }

        /** Blocks from the limit of the biome, negative outside (never less than -0.92 radius). */
        public double depth(double px, double pz) {
            return (value(px, pz) - BORDER) * radius;
        }

        /** Random angle, specific to the island (1 to 5: outline). */
        public double phase(int salt) {
            return hash(seed, salt) * Math.PI * 2;
        }
    }

    private GiantIslands() {
    }

    /**
     * Value at (dx, dz) from the centre of an island; the client uses it too, without knowing the seed ({@code
     * GazeEyesPayload}).
     */
    public static double contour(double dx, double dz, double radius, Shape shape) {
        final double d = Math.sqrt(dx * dx + dz * dz);
        final double r = radius * shape.at(Math.atan2(dz, dx));
        return Mth.clamp(1.0 - d / r, -1.0, 1.0);
    }

    private static double hash(long a, long salt) {
        long h = a * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * Start of the adventure (the team's choice of 29 December 2026): in a new world, the giant island nearest to the landing area is a reef and
     * its nearest neighbour a petrified forest, instead of a reef 1,500 blocks away on average and sometimes 6,000. The others stay random.
     */
    private record Opening(int reefI, int reefJ, int forestI, int forestJ) {
    }

    /**
     * Placement of the islands of a world: grid shifted by (dx, dz), or {@code free} false for a world from before 29 December 2026.
     * Computed islands are kept: a cell depends on its neighbours.
     */
    private record Layout(boolean free, int dx, int dz, @Nullable Opening opening, Map<Long, Optional<Island>> cells) {
        Layout(boolean free, int dx, int dz, @Nullable Opening opening) {
            this(free, dx, dz, opening, new ConcurrentHashMap<>());
        }
    }

    private static volatile Layout layout = new Layout(false, 0, 0, null);

    /**
     * To be called after {@link RiftSeed#set}, before generation. {@code free}: islands without a visible grid; {@code guided}: first
     * islands chosen. Both depend on the birth of the world ({@link RiftOpening}).
     */
    static void open(boolean free, boolean guided) {
        final int dx = free ? (int) (hash(RiftSeed.value(), 21) * CELL / 16) * 16 : 0, dz = free ? (int) (hash(RiftSeed.value(), 22) * CELL / 16) * 16 : 0;
        layout = new Layout(free, dx, dz, null);
        if (!guided) {
            return;
        }
        final int lx = RiftWorld.LANDING.getX(), lz = RiftWorld.LANDING.getZ();
        final int[] reef = closest(lx, lz, cellX(lx), cellZ(lz), null);
        final Island first = inCell(reef[0], reef[1]);
        final int[] forest = closest(first.x(), first.z(), reef[0], reef[1], reef);
        layout = new Layout(free, dx, dz, new Opening(reef[0], reef[1], forest[0], forest[1]));
    }

    /** True in a world born with freely placed islands; {@link WorldCharacter} changes nothing in the others. */
    static boolean isFree() {
        return layout.free;
    }

    /** Cell containing x. */
    public static int cellX(int x) {
        return Math.floorDiv(x - layout.dx, CELL);
    }

    /** Cell containing z. */
    public static int cellZ(int z) {
        return Math.floorDiv(z - layout.dz, CELL);
    }

    /** First block of the cell. */
    public static BlockPos corner(int i, int j) {
        return new BlockPos(i * CELL + layout.dx, 0, j * CELL + layout.dz);
    }

    /** Cell, at most two away from (ci, cj), whose island has the centre nearest to (x, z). */
    private static int[] closest(int x, int z, int ci, int cj, @Nullable int[] except) {
        int[] best = null;
        double least = Double.MAX_VALUE;
        for (int i = ci - 2; i <= ci + 2; i++) {
            for (int j = cj - 2; j <= cj + 2; j++) {
                final Island island = except != null && except[0] == i && except[1] == j ? null : inCell(i, j);
                final double d = island == null ? Double.MAX_VALUE : Math.hypot(island.x() - x, island.z() - z);
                if (d < least) {
                    least = d;
                    best = new int[] {i, j};
                }
            }
        }
        return best;
    }

    /** Island of cell (i, j), or null (cell of the crash island, or without a place far enough from the others). */
    @Nullable
    public static Island inCell(int i, int j) {
        return inCell(layout, i, j);
    }

    @Nullable
    private static Island inCell(Layout now, int i, int j) {
        final long key = ((long) i << 32) | (j & 0xffffffffL);
        Optional<Island> known = now.cells.get(key);
        if (known == null) {
            // no computeIfAbsent: one cell computes others
            known = Optional.ofNullable(make(now, i, j));
            now.cells.put(key, known);
        }
        return known.orElse(null);
    }

    @Nullable
    private static Island make(Layout now, int i, int j) {
        final long seed = ((long) i << 32) ^ (j & 0xffffffffL) ^ 0x5EED_6A_1E5L ^ RiftSeed.value();
        final int[] at = now.free ? place(now, i, j, seed) : new int[] {i * CELL + 512 + (int) (hash(seed, 11) * (CELL - 1024)),
                j * CELL + 512 + (int) (hash(seed, 12) * (CELL - 1024))};
        if (at == null || fromCrash(at[0], at[1]) < CRASH_CLEARANCE) {
            return null;
        }
        final Opening o = now.opening;
        // a quarter are reefs; the others keep the draw from before the reefs were added (same islands as before)
        final Kind kind = o != null && i == o.reefI && j == o.reefJ ? Kind.REEFS : o != null && i == o.forestI && j == o.forestJ ? Kind.FOREST
                : hash(seed, 17) < 0.25 ? Kind.REEFS : Kind.values()[(int) (hash(seed, 14) * 3)];
        // before: all of roughly the same size and the same outline
        return new Island(at[0], at[1], now.free ? 365 + 135 * Math.pow(hash(seed, 13), 1.4) : 360 + hash(seed, 13) * 80, kind, seed,
                now.free ? shape(seed) : new Shape(0, 0, 0.14, turn(seed, 1), 0.09, turn(seed, 2), 0.05, turn(seed, 3), 0.03, turn(seed, 4)));
    }

    private static double turn(long seed, int salt) {
        return hash(seed, salt) * Math.PI * 2;
    }

    /** Random outline: round, elongated, three-pointed, star-shaped or jagged, depending on the dominant wave. */
    private static Shape shape(long seed) {
        final double[] most = {0.31, 0.24, 0.15, 0.07, 0.03}, a = new double[5];
        double sum = 0;
        for (int k = 0; k < 5; k++) {
            a[k] = most[k] * (0.05 + 0.95 * Math.pow(hash(seed, 31 + k), 1.5));
            sum += a[k];
        }
        final double keep = (0.18 + (ROUGH - 0.18) * hash(seed, 36)) / sum;
        return new Shape(a[0] * keep, turn(seed, 5), a[1] * keep, turn(seed, 1), a[2] * keep, turn(seed, 2), a[3] * keep, turn(seed, 3), a[4] * keep, turn(seed, 4));
    }

    private static double fromCrash(int x, int z) {
        return Math.hypot(x - RiftWorld.LANDING.getX(), z - RiftWorld.LANDING.getZ());
    }

    /**
     * Random place in the whole cell, far from the islands already placed around. Cells have four ranks according to their parity and each
     * looks only at the earlier ranks: the result does not depend on the order of exploration. The first place {@link #APART} blocks from the
     * others, otherwise the most distant, otherwise nothing.
     */
    @Nullable
    private static int[] place(Layout now, int i, int j, long seed) {
        final int rank = rank(i, j);
        final List<Island> around = new ArrayList<>();
        for (int a = i - 1; a <= i + 1; a++) {
            for (int b = j - 1; b <= j + 1; b++) {
                final Island other = rank(a, b) < rank ? inCell(now, a, b) : null;
                if (other != null) {
                    around.add(other);
                }
            }
        }
        int[] best = null;
        double widest = LEAST;
        for (int n = 0; n < TRIES && widest < APART; n++) {
            final int x = i * CELL + now.dx + (int) (hash(seed, 100 + 2 * n) * CELL), z = j * CELL + now.dz + (int) (hash(seed, 101 + 2 * n) * CELL);
            if (fromCrash(x, z) < CRASH_CLEARANCE) {
                continue;
            }
            double gap = APART;
            for (Island other : around) {
                gap = Math.min(gap, Math.hypot(x - other.x(), z - other.z()));
            }
            if (gap >= widest) {
                widest = gap;
                best = new int[] {x, z};
            }
        }
        return best;
    }

    private static int rank(int i, int j) {
        return (i & 1) + 2 * (j & 1);
    }

    /** Island nearest to (x, z) among the neighbouring cells (null if there is none). */
    public static Island nearest(int x, int z) {
        final int ci = cellX(x), cj = cellZ(z);
        Island best = null;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                final Island island = inCell(i, j);
                if (island != null) {
                    final double v = island.value(x, z);
                    if (v > bestValue) {
                        bestValue = v;
                        best = island;
                    }
                }
            }
        }
        return best;
    }

    /** Value of the nearest giant island at (x, z): 1 at the centre, 0 on the coast, -1 far away. */
    public static double value(int x, int z) {
        final Island island = nearest(x, z);
        return island == null ? -1.0 : island.value(x, z);
    }
}
