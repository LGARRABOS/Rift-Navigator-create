package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.util.Locale;

/**
 * Density function {@code therift:giant_terrain}: relief specific to each kind of giant island ({@link GiantIslands}). Field {@code
 * field}:
 * <ul>
 * <li>{@code weight}: 0 outside the giant islands, 1 inside (smoothed ramp on the coast); blends the surface of the ordinary islands
 * with that of the giant islands;</li>
 * <li>{@code surface}: height of the top of the island (forest: low plateau covered in ash dunes; crystal fields: highlands cut by
 * canyons; abyss: tormented relief);</li>
 * <li>{@code sharp}: sharp density offset, added outside the interpolation (forest: stone needles; crystal fields: steps of 3 blocks;
 * abyss: chasms going through the island).</li>
 * </ul> Reefs: marked hills, peaks and rocky tables (asked by the team on 22 December 2026: "it looks flat").
 */
public final class GiantTerrain implements DensityFunction.SimpleFunction {
    public enum Field { WEIGHT, SURFACE, SHARP }

    public static final MapCodec<GiantTerrain> MAP_CODEC = Codec.STRING.fieldOf("field").xmap(
            s -> new GiantTerrain(Field.valueOf(s.toUpperCase(Locale.ROOT))), f -> f.field.name().toLowerCase(Locale.ROOT));
    public static final KeyDispatchDataCodec<GiantTerrain> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private final Field field;

    public GiantTerrain(Field field) {
        this.field = field;
    }

    /**
     * Values already computed, per thread and per column (16 x 16 columns, like a chunk): the generator goes through
     * the blocks changing column at every block, so vanilla's {@code cache_2d} (last column only) retains nothing for
     * the sharp offset, computed outside the interpolation. Without this cache, generation was 2.4 times slower.
     */
    private final ThreadLocal<long[]> cacheKeys = ThreadLocal.withInitial(() -> {
        final long[] keys = new long[256];
        java.util.Arrays.fill(keys, Long.MIN_VALUE);
        return keys;
    });
    private final ThreadLocal<double[]> cacheValues = ThreadLocal.withInitial(() -> new double[256]);
    /** Seed for which the thread's cache was filled (emptied if the world changes, in single player). */
    private final ThreadLocal<long[]> cacheSeed = ThreadLocal.withInitial(() -> new long[]{RiftSeed.value()});

    @Override
    public double compute(FunctionContext context) {
        final int x = context.blockX(), z = context.blockZ();
        final long key = ((long) x << 32) | (z & 0xffffffffL);
        final int slot = ((x & 15) << 4) | (z & 15);
        final long[] keys = cacheKeys.get();
        final double[] values = cacheValues.get();
        final long[] seed = cacheSeed.get();
        if (seed[0] != RiftSeed.value()) {
            seed[0] = RiftSeed.value();
            java.util.Arrays.fill(keys, Long.MIN_VALUE);
        }
        if (keys[slot] == key) {
            return values[slot];
        }
        final double value = computeColumn(x, z);
        keys[slot] = key;
        values[slot] = value;
        return value;
    }

    private double computeColumn(int x, int z) {
        final GiantIslands.Island island = GiantIslands.nearest(x, z);
        if (island == null) {
            return field == Field.SURFACE ? 100.0 : 0.0;
        }
        final double v = island.value(x, z);
        double w = Mth.clamp(v / 0.12, 0.0, 1.0);
        w = w * w * (3.0 - 2.0 * w);
        return switch (field) {
            case WEIGHT -> w;
            case SURFACE -> surface(island.kind(), x, z);
            case SHARP -> w <= 0.0 ? 0.0 : w * sharp(island.kind(), x, z, v);
        };
    }

    // --- Tools ---

    /** Hash of (i, j, salt), 0..1 (splitmix-style mixing). */
    public static double hash(long i, long j, long salt) {
        // world seed in addition (RiftSeed): different relief from one world to another
        long h = i * 0x9E3779B97F4A7C15L + j * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L + RiftSeed.value();
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Smooth value noise, -1..1, grid of step scale. */
    public static double noise(double x, double z, double scale, long salt) {
        final double fx = x / scale, fz = z / scale;
        final long i = (long) Math.floor(fx), j = (long) Math.floor(fz);
        double u = fx - i, t = fz - j;
        u = u * u * (3.0 - 2.0 * u);
        t = t * t * (3.0 - 2.0 * t);
        final double a = Mth.lerp(u, hash(i, j, salt), hash(i + 1, j, salt));
        final double b = Mth.lerp(u, hash(i, j + 1, salt), hash(i + 1, j + 1, salt));
        return 2.0 * Mth.lerp(t, a, b) - 1.0;
    }

    // --- Surface ---

    /** The same plateau without the dungeon mound. */
    public static double naturalForest(int x, int z) {
        return 92.0 + 4.0 * noise(x, z, 96, 1) + 1.5 * noise(x, z, 24, 2);
    }

    /**
     * Low plateau, raised into a mound under the dungeon tree, without the dunes: reference points of the dungeon, also valid in a
     * world from before.
     */
    public static double calmForest(int x, int z) {
        return forest(x, z, naturalForest(x, z));
    }

    /** The dunes fade on the mound of the tree. */
    private static double forest(int x, int z, double natural) {
        final var site = team.useless.therift.dimension.dungeon.DungeonSite.around(x, z);
        return site == null ? natural : site.surface(x, z, natural);
    }

    /** Wind direction in the petrified forest: the dunes and the ash piles ({@link AshDunesFeature}) follow it. */
    static final double WIND_X = 0.6, WIND_Z = 0.8;

    /** Dune fields of the forest (about three quarters of the island): 1 inside, 0 in the ash plains between them. */
    private static double ashFields(int x, int z) {
        final double t = Mth.clamp((noise(x, z, 170, 64) + 0.4 * noise(x, z, 60, 65) + 0.62) / 0.45, 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }

    /** Share of the ground covered in ash layers, 0..1. */
    static double ashCover(int x, int z) {
        return 0.3 + 0.7 * ashFields(x, z);
    }

    /**
     * Ash dunes (asked by the team on 27 December 2026), 0 to 8 blocks, never below the previous ground: the dungeon rooms keep their
     * ceiling. Long crests across the wind, which wind about and break; gentle slope facing the wind, steeper behind.
     */
    private static double ashDunes(int x, int z) {
        final double field = ashFields(x, z);
        final double along = x * WIND_X + z * WIND_Z;
        final double phase = (along + 26 * noise(x, z, 74, 66) + 7 * noise(x, z, 27, 67)) / 42.0;
        final double f = phase - Math.floor(phase);
        final double crest = f < 0.7 ? Math.pow(f / 0.7, 1.5) : (1 - f) / 0.3;
        final double high = Mth.clamp(5.4 + 3.8 * noise(x, z, 52, 68), 1.5, 8.5);
        return (0.3 + 0.7 * field) * high * crest;
    }

    /** Height of the steps of the crystal fields. */
    private static final double TERRACE = 4.0;

    private static double crystalHeight(int x, int z) {
        return 104 + 30 * noise(x, z, 180, 3) + 12 * noise(x, z, 52, 4);
    }

    /** Canyons of the crystal fields: up to 30 blocks deep along the lines where the noise is zero. */
    private static double canyon(int x, int z) {
        final double c = Math.abs(noise(x, z, 110, 7));
        return c < 0.07 ? 30.0 * Math.sqrt(1.0 - c / 0.07) : 0.0;
    }

    /**
     * Dune zone of the crystal fields (asked by the team on 22 December 2026: "no variety in the terrain"): 1 in the large
     * zones of crystal sand dunes (about a third of the island), 0 in the terraces.
     */
    static double dunes(int x, int z) {
        final double n = noise(x, z, 240, 60) + 0.35 * noise(x, z, 90, 61);
        double t = Mth.clamp((-n - 0.1) / 0.25, 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }

    /** Undulation of the dunes: elongated, asymmetrical crests, 0 to 9 blocks. */
    private static double duneRipple(int x, int z) {
        final double warp = 18 * noise(x, z, 70, 62);
        final double phase = (x * 0.8 + z * 0.6 + warp) / 26.0;
        final double f = phase - Math.floor(phase);
        // gentle slope facing the wind, steep downwind
        final double crest = f < 0.75 ? f / 0.75 : (1 - f) / 0.25;
        return 9 * crest * crest * (0.6 + 0.4 * noise(x, z, 45, 63));
    }

    public static double surface(GiantIslands.Kind kind, int x, int z) {
        return switch (kind) {
            case FOREST -> forest(x, z, naturalForest(x, z) + ashDunes(x, z));
            case CRYSTAL -> crystalHeight(x, z) - canyon(x, z) * (1 - dunes(x, z)) + dunes(x, z) * duneRipple(x, z);
            case ABYSS -> 112.0 + 22.0 * noise(x, z, 140, 5) + 9.0 * noise(x, z, 36, 6);
            case REEFS -> {
                final ReefTerrain.Column c = ReefTerrain.at(x, z);
                // the density reaches zero at the top of the last solid block
                yield c == null ? 103.0 : c.height() + 0.5;
            }
        };
    }

    // --- Sharp offsets ---

    static double sharp(GiantIslands.Kind kind, int x, int z, double v) {
        return switch (kind) {
            case FOREST -> {
                // no needles around the dungeon tree
                final var site = team.useless.therift.dimension.dungeon.DungeonSite.around(x, z);
                yield site != null && site.hillDistance(x, z) < 50 ? 0.0 : needles(x, z, v);
            }
            case CRYSTAL -> {
                // stepped tables (mesas) in addition to the steps, cut at the same steps
                final double h = crystalHeight(x, z) + 1.0 * noise(x, z, 20, 8) + mesas(x, z, v);
                // ; nothing in the dunes
                yield (1 - dunes(x, z)) * (Math.floor(h / TERRACE) * TERRACE - crystalHeight(x, z));
            }
            case ABYSS -> chasms(x, z, v);
            case REEFS -> 0.0; // giant corals in place of the peaks (ReefDecorFeature)
        };
    }

    /** Stone needles: cells of 28 blocks, one in two, root-shaped tip. */
    private static double needles(int x, int z, double v) {
        if (v < 0.2) {
            return 0.0;
        }
        final int ci = Math.floorDiv(x, 28), cj = Math.floorDiv(z, 28);
        double best = 0.0;
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                if (hash(i, j, 21) > 0.5) {
                    continue;
                }
                final double cx = i * 28 + 4 + hash(i, j, 22) * 20, cz = j * 28 + 4 + hash(i, j, 23) * 20;
                final double r = 2.0 + hash(i, j, 24) * 2.0;
                final double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                if (d < r) {
                    best = Math.max(best, (14.0 + hash(i, j, 25) * 20.0) * Math.sqrt(1.0 - d / r));
                }
            }
        }
        return best;
    }

    /** Chasms of the abyss: cells of 72 blocks, one in two, irregular edge; they go through the whole island. */
    private static double chasms(int x, int z, double v) {
        if (v < 0.25) {
            return 0.0;
        }
        final int ci = Math.floorDiv(x, 72), cj = Math.floorDiv(z, 72);
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                if (hash(i, j, 31) > 0.5) {
                    continue;
                }
                final double cx = i * 72 + 16 + hash(i, j, 32) * 40, cz = j * 72 + 16 + hash(i, j, 33) * 40;
                final double r = (6.0 + hash(i, j, 34) * 9.0) * (1.0 + 0.25 * noise(x, z, 9, 35));
                final double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                if (d < r) {
                    return -400.0;
                }
            }
        }
        return 0.0;
    }

    /** Tables of the crystal fields: one 64-block cell in two, radius 10 to 26, 8 to 24 blocks high. */
    private static double mesas(int x, int z, double v) {
        if (v < 0.15) {
            return 0;
        }
        final int cell = 64;
        double best = 0;
        final int ci = Math.floorDiv(x, cell), cj = Math.floorDiv(z, cell);
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                if (hash(i, j, 51) > 0.5) {
                    continue;
                }
                final double px = i * cell + 12 + hash(i, j, 52) * (cell - 24);
                final double pz = j * cell + 12 + hash(i, j, 53) * (cell - 24);
                final double r = (10 + hash(i, j, 54) * 16) * (1 + 0.25 * noise(x, z, 12, 56));
                final double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d < r) {
                    best = Math.max(best, (8 + hash(i, j, 55) * 16) * Math.min(1.0, (1 - d / r) * 3));
                }
            }
        }
        return best;
    }

    @Override
    public double minValue() {
        return field == Field.SHARP ? -400.0 : 0.0;
    }

    @Override
    public double maxValue() {
        return switch (field) {
            case WEIGHT -> 1.0;
            case SURFACE -> 200.0;
            case SHARP -> 40.0;
        };
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
