package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.TerrainContent;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Natural stone arches (asked by the team on 27 December 2026: "increase the variety", models approved): nine shapes ({@link
 * Shape}), size, orientation and bumps drawn at random, stones and plants of the biome ({@link Style}). Each shape is a
 * signed distance (negative in the rock) in the frame of the arch: s along, y up, t across. All the feet must find the
 * ground, the middle may span the void. What does not hold to the ground is not placed. The arch is brought back towards
 * the middle of its chunk: a feature writes only in the neighbouring chunks.
 */
public final class StoneArchFeature extends Feature<StoneArchFeature.Config> {
    /**
     * Maximum depth of the ground under each column of a foot (the team's feedback of 22 December 2026: "badly anchored
     * pillar").
     */
    private static final int FOOT_DEPTH = 5;
    /** A feature writes from 16 blocks before its chunk to 31 after its corner. */
    private static final int REACH = 22;

    /** Materials of the biome. */
    public enum Style implements StringRepresentable {
        ISLES("isles"), REEFS("reefs"), FOREST("forest"), CRYSTAL("crystal"), ABYSS("abyss");

        private final String name;

        Style(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** {@code chance}: share of candidate chunks; of two neighbouring candidates, only one is kept. */
    public record Config(Style style, float chance) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                StringRepresentable.fromEnum(Style::values).fieldOf("style").forGetter(Config::style),
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Config::chance)).apply(i, Config::new));
    }

    /** Shapes: weight of the draw, half-footprint, height, bumps, number of pieces placed on the ground. */
    private enum Shape {
        ROUND(2, 12, 18, 0, 1), BRIDGE(2, 19, 18, 1.1, 1), DOUBLE(2, 19, 20, 1.2, 1), EYE(1.2, 13, 30, 1.4, 1),
        TRUNK(2, 18, 20, 0.9, 1), BROKEN(2, 16, 20, 1.1, 2), ROW(1.2, 18, 20, 0.7, 3), TRIPOD(1.6, 17, 21, 0.9, 1),
        CASCADE(4, 19, 18, 1.0, 1);

        final double weight, bumps;
        final int radius, height, parts;

        Shape(double weight, int radius, int height, double bumps, int parts) {
            this.weight = weight;
            this.radius = radius;
            this.height = height;
            this.bumps = bumps;
            this.parts = parts;
        }

        /** Flat top, where one walks: covered with the ground of the biome. */
        boolean flat() {
            return this == BRIDGE || this == CASCADE;
        }
    }

    @FunctionalInterface
    private interface Field {
        double at(double s, double y, double t);
    }

    public StoneArchFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final Config config = context.config();
        if (!chosen(level.getSeed(), context.origin().getX() >> 4, context.origin().getZ() >> 4, config.chance())
                || level.isEmptyBlock(context.origin().below())) {
            return false;
        }
        final Style style = config.style();
        // rift water flows only on the ordinary islands and the reefs
        final List<Shape> left = new ArrayList<>(Arrays.asList(Shape.values()));
        // and never in a reef sea or on its shore: its basin would pierce it
        if (style != Style.ISLES && style != Style.REEFS
                || ReefTerrain.sea(context.origin().getX(), context.origin().getZ()) > -0.4) {
            left.remove(Shape.CASCADE);
        }
        // there may not be room for a large shape: three different shapes tried at most
        for (int i = 0; i < 3; i++) {
            final Shape shape = pick(left, random);
            left.remove(shape);
            if (new Arch(level, random, style, shape).place(context.origin())) {
                return true;
            }
        }
        return false;
    }

    /** Draw of the chunk: candidate, and the best placed among its eight neighbours, so that two arches almost never touch. */
    private static boolean chosen(long seed, int x, int z, float chance) {
        final double mine = draw(seed, x, z);
        if (mine >= chance) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && draw(seed, x + dx, z + dz) < mine) {
                    return false;
                }
            }
        }
        return true;
    }

    private static double draw(long seed, int x, int z) {
        return RandomSource.create(Mth.getSeed(x, 71, z) ^ seed).nextDouble();
    }

    private static Shape pick(List<Shape> shapes, RandomSource random) {
        double total = 0;
        for (Shape s : shapes) {
            total += s.weight;
        }
        double k = random.nextDouble() * total;
        for (Shape s : shapes) {
            k -= s.weight;
            if (k < 0) {
                return s;
            }
        }
        return shapes.get(shapes.size() - 1);
    }

    private static BlockState b(String name) {
        return FallenTrunkFeature.state(name);
    }

    // --- shapes -----------------------------------------------------------------------------------------------------

    /** Tube along points {s, y, t, radius}. */
    private static Field tube(double[]... p) {
        return (s, y, t) -> {
            double best = 99;
            for (int i = 0; i + 1 < p.length; i++) {
                final double[] a = p[i], c = p[i + 1];
                final double ds = c[0] - a[0], dy = c[1] - a[1], dt = c[2] - a[2];
                final double k = Mth.clamp(((s - a[0]) * ds + (y - a[1]) * dy + (t - a[2]) * dt) / (ds * ds + dy * dy + dt * dt), 0, 1);
                final double es = s - a[0] - ds * k, ey = y - a[1] - dy * k, et = t - a[2] - dt * k;
                best = Math.min(best, Math.sqrt(es * es + ey * ey + et * et) - (a[3] + (c[3] - a[3]) * k));
            }
            return best;
        };
    }

    /**
     * Half-ring from {@code from} to {@code to} (0 = one foot, 1 = the other), radius from {@code r0} to {@code r1}, widened at the feet by
     * {@code foot}.
     */
    private static Field ring(double half, double rise, double at, double across, double r0, double r1, double foot, double from, double to) {
        final double[][] p = new double[21][];
        for (int i = 0; i <= 20; i++) {
            final double f = from + (to - from) * i / 20, c = Math.cos(Math.PI * f);
            p[i] = new double[]{at - half * c, -1 + (rise + 1) * Math.sin(Math.PI * f), across, r0 + (r1 - r0) * f + foot * c * c};
        }
        return tube(p);
    }

    private static double hole(double s, double y, double at, double high, double a, double c) {
        final double u = (s - at) / a, v = (y - high) / c;
        return (Math.sqrt(u * u + v * v) - 1) * Math.min(a, c);
    }

    private static Field union(Field... fields) {
        return (s, y, t) -> {
            double best = 99;
            for (Field f : fields) {
                best = Math.min(best, f.at(s, y, t));
            }
            return best;
        };
    }

    private static Field field(Shape shape, RandomSource random) {
        final double a = random.nextDouble(), c = random.nextDouble();
        return switch (shape) {
            case ROUND -> {
                final double half = 6 + a * 4;
                yield ring(half, half * (0.9 + c * 0.6) + 2, 0, 0, 2.1, 2.1, 0.75, 0, 1);
            }
            case BRIDGE -> (s, y, t) -> {
                final double wide = 3.6 + Math.max(0, Math.abs(s) - 9) * 0.28 + Math.max(0, 4 - y) * 0.25;
                final double body = Math.max(Math.max(Math.abs(s) - 17 + Math.max(0, y - 3) * 0.12, Math.abs(t) - wide),
                        y - 12.4 - noise(s / 7 + a * 90, 3, t / 7) * 0.8);
                return Math.max(body, -hole(s, y, (c - 0.5) * 4, -1, 11, 10.2));
            };
            case DOUBLE -> (s, y, t) -> {
                final double top = s < 2 ? 15.5 - 0.024 * (s + 5) * (s + 5) : 15.2 - (s - 2) * 0.42;
                final double wide = 2.9 + Math.max(0, 5 - y) * 0.3 - Math.max(0, y - 11) * 0.15;
                final double body = Math.max(Math.max(Math.abs(s) - 16.5 + Math.max(0, y) * 0.12, Math.abs(t) - wide), y - top);
                return Math.max(Math.max(body, -hole(s, y, -6.5, 0, 6.2, 10 + a * 1.4)), -hole(s, y, 7.8, 0, 4.2, 6 + c * 1.8));
            };
            case EYE -> (s, y, t) -> {
                final double top = 25 - Math.abs(s - 2) * 1.05 - Math.max(0, -s - 3) * 0.4;
                final double wide = 3.2 - y * 0.045 + Math.max(0, 5 - y) * 0.35;
                final double body = Math.max(Math.max(Math.abs(s) - 10.5 + y * 0.1, Math.abs(t) - wide), y - top);
                return Math.max(body, -hole(s, y, 0.5, 11 + a * 2, 4.2 + c * 0.6, 5.6));
            };
            case TRUNK -> {
                final double bend = (a - 0.5) * 5;
                yield tube(new double[]{-11, -2, 0, 5.6}, new double[]{-10.5, 4, 0, 4.9}, new double[]{-9, 9, bend * 0.3, 4.4},
                        new double[]{-5.5, 13, bend * 0.7, 3.8}, new double[]{-0.5, 14.6, bend, 3.1}, new double[]{5, 13.6, bend * 0.9, 2.6},
                        new double[]{9.5, 10, bend * 0.5, 2.1}, new double[]{12, 5, 0, 1.9}, new double[]{12.8, -2, 0, 2.3});
            }
            case BROKEN -> union(ring(12, 15, 0, 0, 3, 1.3, 0, 0, 0.36 + a * 0.1), ring(12, 15, 0, 0, 1.2, 2.8, 0, 0.7 + c * 0.08, 1));
            case ROW -> union(ring(10, 16, 0, -13, 1.9, 1.9, 0.7, 0, 1), ring(7.6, 11.5, (a - 0.5) * 3, 0, 1.7, 1.7, 0.7, 0, 1),
                    ring(5.2, 7.5, (a - 0.5) * 6, 11.5, 1.6, 1.6, 0.6, 0, 1));
            case TRIPOD -> {
                final Field[] legs = new Field[3];
                for (int i = 0; i < 3; i++) {
                    final double angle = i * 2.1 + (i == 1 ? a - 0.5 : i == 2 ? c - 0.5 : 0) * 0.7, far = 12 + (i * 1.7 + a * 3) % 2;
                    final double r = 2.1 + (i * 0.8 + c) % 0.6, x = Math.cos(angle) * far, z = Math.sin(angle) * far;
                    legs[i] = tube(new double[]{x, -2, z, r * 1.25}, new double[]{x * 0.86, 7.5, z * 0.86, r},
                            new double[]{x * 0.55, 13, z * 0.55, r * 0.95}, new double[]{0, 15, 0, r * 1.15});
                }
                yield union(legs);
            }
            case CASCADE -> (s, y, t) -> {
                final double wide = 4.2 + Math.max(0, Math.abs(s) - 8) * 0.3 + Math.max(0, 4 - y) * 0.3;
                final double body = Math.max(Math.max(Math.abs(s) - 16.5 + Math.max(0, y - 3) * 0.15, Math.abs(t) - wide),
                        y - 13.4 + Math.abs(s) * 0.09);
                return Math.max(body, -hole(s, y, 0, -1, 9.6, 10.4));
            };
        };
    }

    // --- noise ------------------------------------------------------------------------------------------------------

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1440662683;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xffffffffL) / 4294967296.0;
    }

    /** Smooth noise between -1 and 1, with no setting to keep. */
    private static double noise(double x, double y, double z) {
        final int i = Mth.floor(x), j = Mth.floor(y), k = Mth.floor(z);
        return Mth.lerp3(Mth.smoothstep(x - i), Mth.smoothstep(y - j), Mth.smoothstep(z - k),
                hash(i, j, k), hash(i + 1, j, k), hash(i, j + 1, k), hash(i + 1, j + 1, k),
                hash(i, j, k + 1), hash(i + 1, j, k + 1), hash(i, j + 1, k + 1), hash(i + 1, j + 1, k + 1)) * 2 - 1;
    }

    // --- placing
    // -------------------------------------------------------------------------------------------------------

    /** An arch being placed. */
    private static final class Arch {
        private final WorldGenLevel level;
        private final RandomSource random;
        private final Style style;
        private final Shape shape;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private final Long2ObjectOpenHashMap<int[]> tops = new Long2ObjectOpenHashMap<>();
        private int cx, cz, base, side;
        private double cos, sin, scale, seed;
        private LongOpenHashSet rock = new LongOpenHashSet();

        Arch(WorldGenLevel level, RandomSource random, Style style, Shape shape) {
            this.level = level;
            this.random = random;
            this.style = style;
            this.shape = shape;
        }

        /** Height of the last block of the ground, or -1 above the void. */
        private int ground(int x, int z) {
            final long key = BlockPos.asLong(x, 0, z);
            int[] g = tops.get(key);
            if (g == null) {
                final int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                g = new int[]{h <= level.getMinBuildHeight() + 2 ? -1 : h - 1};
                // a cave or a basin may have opened the surface since: go down to the real ground
                for (int i = 0; g[0] > 0 && level.getBlockState(pos.set(x, g[0], z)).canBeReplaced(); i++) {
                    g[0] = i > FOOT_DEPTH + 4 ? -1 : g[0] - 1;
                }
                tops.put(key, g);
            }
            return g[0];
        }

        private double s(int x, int z) {
            return ((x - cx) * cos + (z - cz) * sin) / scale;
        }

        private double t(int x, int z) {
            return ((z - cz) * cos - (x - cx) * sin) * side / scale;
        }

        boolean place(BlockPos origin) {
            scale = Math.min(0.72 + random.nextDouble() * 0.45, REACH / (double) shape.radius);
            final int reach = Math.min(REACH, Mth.ceil(shape.radius * scale));
            final int x0 = origin.getX() & ~15, z0 = origin.getZ() & ~15;
            cx = x0 + Mth.clamp(origin.getX() & 15, Math.min(reach - 15, 8), Math.max(30 - reach, 8));
            cz = z0 + Mth.clamp(origin.getZ() & 15, Math.min(reach - 15, 8), Math.max(30 - reach, 8));
            // never on a whale skeleton
            if (style == Style.REEFS && ReefRuinStructure.nearWhale(level, cx, cz, reach + 3)) {
                return false;
            }
            final double angle = random.nextDouble() * Math.PI * 2;
            cos = Math.cos(angle);
            sin = Math.sin(angle);
            side = random.nextBoolean() ? 1 : -1;
            seed = random.nextDouble() * 1000;
            final Field field = field(shape, random);
            // level of the feet: the median ground under them
            final List<int[]> feet = new ArrayList<>();
            final IntArrayList heights = new IntArrayList();
            for (int x = cx - reach; x <= cx + reach; x++) {
                for (int z = cz - reach; z <= cz + reach; z++) {
                    if (field.at(s(x, z), 0, t(x, z)) * scale <= 0) {
                        final int g = ground(x, z);
                        if (g < 0) {
                            return false;
                        }
                        feet.add(new int[]{x, z});
                        heights.add(g);
                    }
                }
            }
            if (feet.isEmpty()) {
                return false;
            }
            heights.sort(null);
            base = heights.getInt(heights.size() / 2) + 1;
            for (int[] f : feet) {
                final int g = ground(f[0], f[1]);
                if (g < base - 1 - FOOT_DEPTH || g > base + 4) {
                    return false;
                }
            }
            // the ground must not block the way
            if (ground(cx, cz) > base + (shape == Shape.EYE ? 6 : 3) || base + shape.height * scale + 4 > level.getMaxBuildHeight() - 8) {
                return false;
            }
            // the bumps may cut a thin leg: in that case, the same arch without bumps
            if (!carve(field, reach, shape.bumps, feet) && !carve(field, reach, 0, feet)) {
                return false;
            }
            final LongArrayList cells = new LongArrayList(rock);
            cells.sort(null); // fixed order: the random draw does not depend on the table
            // place taken: hill, other arch, islet
            int blocked = 0;
            for (long c : cells) {
                if (BlockPos.getY(c) > base + 4 && !level.getBlockState(pos.set(c)).canBeReplaced()) {
                    blocked++;
                }
            }
            if (blocked * 25 > cells.size()) {
                return false;
            }
            int[] pool = null;
            if (shape == Shape.CASCADE) {
                pool = poolSpot();
                if (pool == null) {
                    return false;
                }
            }
            for (long c : cells) {
                pos.set(c);
                if (level.getBlockState(pos).canBeReplaced()) {
                    level.setBlock(pos, material(pos.getX(), pos.getY(), pos.getZ()), Block.UPDATE_CLIENTS);
                }
            }
            for (int[] f : feet) {
                for (int y = base; y > ground(f[0], f[1]); y--) {
                    if (level.getBlockState(pos.set(f[0], y, f[1])).canBeReplaced()) {
                        level.setBlock(pos, stone(f[0], y, f[1]), Block.UPDATE_CLIENTS);
                    }
                }
            }
            if (pool != null) {
                water(pool);
            }
            if (shape == Shape.BROKEN) {
                rubble();
            }
            scree(reach);
            plants(cells);
            if (Boolean.getBoolean("therift.logRuins")) {
                TheRift.LOGGER.info("Arche {} {} en {} {} {} (taille {}, {} blocs)", shape, style.getSerializedName(), cx, base, cz,
                        String.format(java.util.Locale.ROOT, "%.2f", scale), cells.size());
            }
            return true;
        }

        /** Fills {@link #rock} with what holds to the ground; false if the arch is cut into pieces. */
        private boolean carve(Field field, int reach, double bumps, List<int[]> feet) {
            final LongOpenHashSet all = new LongOpenHashSet();
            for (int x = cx - reach; x <= cx + reach; x++) {
                for (int z = cz - reach; z <= cz + reach; z++) {
                    final double s = s(x, z), t = t(x, z);
                    for (int y = 0; y <= (shape.height + 2) * scale; y++) {
                        double d = field.at(s, y / scale, t) * scale - Math.max(0, 1 - scale) * 1.2;
                        if (d > 2.5) {
                            continue;
                        }
                        if (bumps > 0) {
                            d += bumps * (noise(x / 4.5 + seed, y / 4.5, z / 4.5) * 0.75 + noise(x / 2.0 + seed, y / 2.0, z / 2.0) * 0.3);
                        }
                        if (d <= 0) {
                            all.add(BlockPos.asLong(x, base + y, z));
                        }
                    }
                }
            }
            final LongOpenHashSet held = new LongOpenHashSet();
            int parts = 0;
            for (int[] f : feet) {
                final long start = BlockPos.asLong(f[0], base, f[1]);
                if (!all.contains(start) || !held.add(start)) {
                    continue;
                }
                final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
                queue.enqueue(start);
                int size = 0;
                while (!queue.isEmpty()) {
                    final long c = queue.dequeueLong();
                    size++;
                    for (Direction d : Direction.values()) {
                        final long n = BlockPos.offset(c, d);
                        if (all.contains(n) && held.add(n)) {
                            queue.enqueue(n);
                        }
                    }
                }
                if (size > 12) {
                    parts++;
                }
            }
            rock = held;
            return parts == shape.parts;
        }

        // --- materials ---

        private boolean isRock(int x, int y, int z) {
            return rock.contains(BlockPos.asLong(x, y, z));
        }

        private String top() {
            return switch (style) {
                case ISLES -> "rift_grass_block";
                case REEFS -> "golden_moss_block";
                case FOREST -> "rift_ash";
                case CRYSTAL -> "crystal_sandstone";
                case ABYSS -> "abyss_moss";
            };
        }

        private BlockState material(int x, int y, int z) {
            final int high = y - base;
            if (high > (shape.flat() ? shape.height * scale * 0.58 : 3) && (shape != Shape.ROUND || style != Style.ISLES)) {
                int around = 0;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    around += isRock(x + d.getStepX(), y, z + d.getStepZ()) ? 1 : 0;
                }
                if (!isRock(x, y + 1, z)) {
                    if (shape.flat() ? around >= 2 : around >= 3 && noise(x / 4.0, 7, z / 4.0) > -0.35) {
                        return b(top());
                    }
                } else if (shape.flat() && around == 4 && !isRock(x, y + 2, z)) {
                    return b(switch (style) {
                        case ISLES, REEFS -> "rift_dirt";
                        case FOREST -> "rift_ash";
                        case CRYSTAL -> "crystal_sandstone";
                        case ABYSS -> "abyss_stone";
                    });
                }
            }
            return stone(x, y, z);
        }

        private BlockState stone(int x, int y, int z) {
            final double n = noise(x / 5.0 + 9, y / 5.0, z / 5.0 + seed) * 0.8 + (random.nextDouble() - 0.5) * 0.5;
            return b(switch (style) {
                case ISLES -> n > 0.12 ? "mossy_riftstone" : n < -0.38 ? "cobbled_riftstone" : "riftstone";
                case REEFS -> n > -0.05 ? "mossy_riftstone" : n < -0.45 ? "cobbled_riftstone" : "riftstone";
                case FOREST -> n < -0.3 ? "cobbled_rift_slate" : "rift_slate";
                case CRYSTAL -> switch (Math.floorMod(Mth.floor((y - base + n * 1.3) / 2), 5)) {
                    case 0 -> "white_banded_stone";
                    case 2 -> "banded_stone";
                    case 3 -> "mauve_banded_stone";
                    default -> "pink_banded_stone";
                };
                case ABYSS -> n > 0.34 ? "cracked_abyss_stone" : n < -0.3 ? "cobbled_abyss_stone" : "abyss_stone";
            });
        }

        private String loose() {
            return switch (style) {
                case ISLES, REEFS -> "cobbled_riftstone";
                case FOREST -> "cobbled_rift_slate";
                case CRYSTAL -> "banded_stone";
                case ABYSS -> "cobbled_abyss_stone";
            };
        }

        // --- blocks on the ground ---

        /** Pieces of the fallen top, in the middle of the broken arch; each column goes down to the ground. */
        private void rubble() {
            for (int i = 0; i < 5; i++) {
                final double r = (i == 0 ? 2.6 : 1.1 + random.nextDouble() * 1.1) * scale;
                final int x0 = cx + Mth.floor((random.nextDouble() - 0.5) * 11 * scale), z0 = cz + Mth.floor((random.nextDouble() - 0.5) * 11 * scale);
                final int g0 = ground(x0, z0), ri = Mth.ceil(r) + 1;
                for (int x = x0 - ri; g0 > 0 && x <= x0 + ri; x++) {
                    for (int z = z0 - ri; z <= z0 + ri; z++) {
                        final int g = ground(x, z);
                        if (g < g0 - 3) {
                            continue;
                        }
                        // angular block: between ball and cube, slightly tilted
                        for (int y = g + 1; y <= g0 + ri + 1; y++) {
                            final double h = y - g0 - 0.5, a = x - x0 + h * 0.3, c = z - z0 + h * 0.2;
                            final double d = Math.sqrt(a * a + h * h + c * c) * 0.55 + Math.max(Math.abs(a), Math.max(h, Math.abs(c))) * 0.5;
                            if (d > r || !level.getBlockState(pos.set(x, y, z)).canBeReplaced()) {
                                break;
                            }
                            level.setBlock(pos, stone(x, y, z), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }

        /** Scree: small heaps of stones and slabs around the feet. */
        private void scree(int reach) {
            final BlockState block = b(loose()), slab = b(loose() + "_slab");
            for (int i = 0; i < 6; i++) {
                final double a = random.nextDouble() * Math.PI * 2, d = reach * (0.5 + random.nextDouble() * 0.45);
                final int x0 = cx + Mth.floor(Math.cos(a) * d), z0 = cz + Mth.floor(Math.sin(a) * d);
                for (int k = 0; k < 5; k++) {
                    if (k > 0 && random.nextFloat() < 0.4f) {
                        continue;
                    }
                    final int x = x0 + (k == 1 ? 1 : k == 2 ? -1 : 0), z = z0 + (k == 3 ? 1 : k == 4 ? -1 : 0), g = ground(x, z);
                    if (Math.abs(x - cx) > REACH || Math.abs(z - cz) > REACH || g < 0) {
                        continue;
                    }
                    pos.set(x, g, z);
                    final boolean firm = level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
                    pos.move(Direction.UP);
                    if (firm && level.isEmptyBlock(pos)) {
                        level.setBlock(pos, k == 0 && random.nextFloat() < 0.6f ? block : slab, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // --- cascade ---

        private int worldX(double s, double t) {
            return Mth.floor(cx + 0.5 + (s * cos - t * side * sin) * scale);
        }

        private int worldZ(double s, double t) {
            return Mth.floor(cz + 0.5 + (s * sin + t * side * cos) * scale);
        }

        private int rockTop(int x, int z) {
            for (int y = base + Mth.ceil(shape.height * scale) + 2; y > base + 5; y--) {
                if (isRock(x, y, z)) {
                    return y;
                }
            }
            return -1;
        }

        /**
         * Column where the water falls, with the level of the basin below and that of the top; null if the ground there
         * is not flat enough.
         */
        private int[] poolSpot() {
            int x = cx, z = cz, high = Integer.MAX_VALUE;
            for (double t = 0; ; t += 0.25) {
                final int nx = worldX(0, t), nz = worldZ(0, t), h = rockTop(nx, nz);
                if (h < 0) {
                    x = nx;
                    z = nz;
                    break;
                }
                high = Math.min(high, h);
                if (t > 12) {
                    return null;
                }
            }
            if (Math.abs(x - cx) + 5 > REACH || Math.abs(z - cz) + 5 > REACH) {
                return null;
            }
            int low = Integer.MAX_VALUE, top = 0;
            for (int a = -5; a <= 5; a++) {
                for (int c = -5; c <= 5; c++) {
                    if (a * a + c * c <= 25) {
                        final int g = ground(x + a, z + c);
                        if (g < 0) {
                            return null;
                        }
                        low = Math.min(low, g);
                        top = Math.max(top, g);
                    }
                }
            }
            return top - low > 3 || high - low < 6 ? null : new int[]{x, z, low, high};
        }

        private void water(int[] pool) {
            final BlockState liquid = b("rift_water"), air = Blocks.AIR.defaultBlockState();
            // bottom basin: dug at the level of the lowest ground, edged with mossy stone
            for (int a = -5; a <= 5; a++) {
                for (int c = -5; c <= 5; c++) {
                    final int x = pool[0] + a, z = pool[1] + c;
                    final double d = Math.sqrt(a * a + c * c) + noise(x / 2.0, 1, z / 2.0) * 0.6;
                    if (d > 4.9 || isRock(x, base, z) || isRock(x, base + 1, z)) {
                        continue;
                    }
                    if (d < 3.7) {
                        for (int y = ground(x, z) + 1; y > pool[2]; y--) {
                            level.setBlock(pos.set(x, y, z), air, Block.UPDATE_CLIENTS);
                        }
                        level.setBlock(pos.set(x, pool[2], z), liquid, Block.UPDATE_CLIENTS);
                        level.setBlock(pos.set(x, pool[2] - 1, z), b("cobbled_riftstone"), Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(pos.set(x, ground(x, z), z), b("mossy_riftstone"), Block.UPDATE_CLIENTS);
                        level.setBlock(pos.set(x, pool[2], z), b("mossy_riftstone"), Block.UPDATE_CLIENTS);
                    }
                }
            }
            // top channel: a small basin in the middle, then a canal to the edge
            final int y = pool[3];
            final LongOpenHashSet wet = new LongOpenHashSet();
            for (double s = -5; s <= 5; s += 0.4) {
                for (double t = -2; t <= 2; t += 0.4) {
                    if (s * s / 25 + t * t / 4 < 1) {
                        wet.add(BlockPos.asLong(worldX(s, t), y, worldZ(s, t)));
                    }
                }
            }
            int px = worldX(0, 0), pz = worldZ(0, 0);
            for (double t = 0; t <= 12; t += 0.25) {
                final int x = worldX(0, t), z = worldZ(0, t);
                if (x != px && z != pz) {
                    wet.add(BlockPos.asLong(x, y, pz)); // not diagonally: water passes only through the sides
                }
                px = x;
                pz = z;
                if (rockTop(x, z) < 0) {
                    break;
                }
                wet.add(BlockPos.asLong(x, y, z));
            }
            final LongArrayList cells = new LongArrayList(wet);
            cells.sort(null);
            for (long c : cells) {
                final int x = BlockPos.getX(c), z = BlockPos.getZ(c);
                for (int k = y + 1; k <= y + 3; k++) {
                    if (isRock(x, k, z)) {
                        level.setBlock(pos.set(x, k, z), air, Block.UPDATE_CLIENTS);
                        rock.remove(BlockPos.asLong(x, k, z));
                    }
                }
                // rim: the water leaves only through the canal
                for (Direction d : Direction.values()) {
                    final int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (d == Direction.UP || wet.contains(BlockPos.offset(c, d)) || d != Direction.DOWN && nx == pool[0] && nz == pool[1]) {
                        continue;
                    }
                    pos.set(nx, y + d.getStepY(), nz);
                    if (level.getBlockState(pos).canBeReplaced()) {
                        level.setBlock(pos, b("mossy_riftstone"), Block.UPDATE_CLIENTS);
                        rock.add(pos.asLong());
                    }
                }
                level.setBlock(pos.set(c), liquid, Block.UPDATE_CLIENTS);
                rock.remove(c);
                level.scheduleTick(pos.immutable(), TerrainContent.RIFT_WATER.get(), 1);
            }
        }

        // --- plants ---

        private void plants(LongArrayList cells) {
            final BlockState cover = b(top());
            final double hang = shape == Shape.ROUND ? 0.045 : 0.06;
            for (long c : cells) {
                final int x = BlockPos.getX(c), y = BlockPos.getY(c), z = BlockPos.getZ(c);
                if (!rock.contains(c)) {
                    continue;
                }
                if (random.nextFloat() < 0.42f && level.getBlockState(pos.set(x, y, z)).is(cover.getBlock())
                        && level.isEmptyBlock(pos.move(Direction.UP))) {
                    final BlockState plant = plant();
                    if (plant.canSurvive(level, pos)) {
                        level.setBlock(pos, plant, Block.UPDATE_CLIENTS);
                    }
                }
                if (y > base + 4 && random.nextFloat() < hang && (style == Style.ISLES || style == Style.REEFS || style == Style.FOREST)) {
                    curtain(x, y, z);
                }
                if (y > base + 5 && style != Style.FOREST && random.nextFloat() < 0.1f && level.isEmptyBlock(pos.set(x, y - 1, z))) {
                    under(x, y - 1, z);
                }
            }
        }

        private BlockState plant() {
            final int r = random.nextInt(12);
            return switch (style) {
                case ISLES -> r < 10 ? b("rift_short_grass") : r == 10 ? b("glow_mushroom") : b("rift_berry_bush").setValue(BlockStateProperties.AGE_3, 3);
                case REEFS -> r < 8 ? b("golden_grass") : r == 8 ? b("golden_lantern_flower") : r == 9 ? b("blue_reef_flower") : b("golden_reef_flower");
                case FOREST -> r < 8 ? b("dead_rift_bush") : b("ash_mushroom");
                case CRYSTAL -> r < 6 ? b("crystal_sprouts") : b(r < 9 ? "cyan_crystal_cluster" : "magenta_crystal_cluster").setValue(BlockStateProperties.FACING, Direction.UP);
                case ABYSS -> r < 9 ? b("black_fern") : b("red_bulb");
            };
        }

        /** Curtain of ivy (or patch of lichen in the forest) against a side. */
        private void curtain(int x, int y, int z) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                final int nx = x - d.getStepX(), nz = z - d.getStepZ();
                if (!level.isEmptyBlock(pos.set(nx, y, nz))) {
                    continue;
                }
                final boolean lichen = style == Style.FOREST;
                final BlockState state = lichen ? b("pale_lichen").setValue(MultifaceBlock.getFaceProperty(d), true)
                        : b("rift_ivy").setValue(VineBlock.getPropertyForFace(d), true);
                final int length = 2 + random.nextInt(7);
                for (int i = 0; i < length && level.isEmptyBlock(pos) && state.canSurvive(level, pos); i++) {
                    level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    pos.move(Direction.DOWN);
                }
                return;
            }
        }

        /** Roots, tendrils or crystal heaps under the vault. */
        private void under(int x, int y, int z) {
            if (style == Style.CRYSTAL) {
                final BlockState cluster = b(random.nextBoolean() ? "cyan_crystal_cluster" : "magenta_crystal_cluster")
                        .setValue(BlockStateProperties.FACING, Direction.DOWN);
                if (cluster.canSurvive(level, pos.set(x, y, z))) {
                    level.setBlock(pos, cluster, Block.UPDATE_CLIENTS);
                }
                return;
            }
            final String name = style == Style.ABYSS ? "abyss_tendrils" : "hanging_roots";
            final int wanted = 1 + random.nextInt(4);
            int length = 0;
            while (length < wanted && level.isEmptyBlock(pos.set(x, y - length, z))) {
                length++;
            }
            if (!b(name).canSurvive(level, pos.set(x, y, z))) {
                return;
            }
            for (int i = 0; i < length; i++) {
                level.setBlock(pos.set(x, y - i, z), i == length - 1 ? b(name).setValue(BlockStateProperties.AGE_25, 25) : b(name + "_plant"),
                        Block.UPDATE_CLIENTS);
            }
        }
    }
}
