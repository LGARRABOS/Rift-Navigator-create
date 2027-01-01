package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.DriftCoreBlock;
import team.useless.therift.dimension.content.MechanicsContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.material.FluidState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Floating micro-islands (asked by the team on 23 December 2026: islets to cross with the grapple and the glider, at varied
 * heights, then "far too many small islands and they look too much alike").
 * <p> Placement in chains: the world is cut into cells of {@link #CELL} blocks; some of the cells carry a chain
 * (segment of 40 to 90 blocks, starting height, slope and undulation drawn from the world seed). A chunk receives an
 * islet only if the segment passes near its centre: this gives small archipelagos of 2 to 5 islets, with large spaces
 * between them, instead of a regular cloud.
 * <p> Shapes drawn at random ({@link Shape}): drop, table, needle, ring, twins joined by a wooden bridge, tilted islet,
 * heap of boulders, hollow islet with a small cave (and sometimes a chest). Roots or tendrils hanging under some
 * islets.
 * <p> Above the void (at least {@link #COAST} blocks from the land of an island), or high above a giant island or the
 * crash island depending on the configuration. The ground is read from the terrain noise (without the features already
 * placed, so without the other islets), the crash island from the footprint of its tiles. Everything placed stays in
 * the zone a feature is allowed to modify (the chunk and its neighbours).
 */
public final class MicroIslandFeature extends Feature<MicroIslandFeature.Config> {
    private static final int MARGIN = 4;
    /** Minimum horizontal distance between an islet above the void and the land of an island. */
    private static final int COAST = 14;
    private static final int CELL = 40;

    public record Config(BlockStateProvider top, BlockStateProvider soil, BlockStateProvider stone,
                         BlockStateProvider plant, HolderSet<ConfiguredFeature<?, ?>> trees, float treeChance,
                         float springChance, int landClearance, float landChance,
                         int crashRing, BlockStateProvider bridge, BlockStateProvider hanging,
                         Optional<ResourceLocation> loot, float chainChance, float driftChance) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("top").forGetter(Config::top),
                BlockStateProvider.CODEC.fieldOf("soil").forGetter(Config::soil),
                BlockStateProvider.CODEC.fieldOf("stone").forGetter(Config::stone),
                BlockStateProvider.CODEC.fieldOf("plant").forGetter(Config::plant),
                ConfiguredFeature.LIST_CODEC.fieldOf("trees").forGetter(Config::trees),
                Codec.FLOAT.fieldOf("tree_chance").forGetter(Config::treeChance),
                Codec.FLOAT.fieldOf("spring_chance").forGetter(Config::springChance),
                // above an island: minimum distance between the underside of the islet and the ground (0 = never), and
                // chance
                Codec.INT.optionalFieldOf("land_clearance", 0).forGetter(Config::landClearance),
                Codec.FLOAT.optionalFieldOf("land_chance", 0f).forGetter(Config::landChance),
                // > 0: only less than this number of blocks from the clearance edge of the crash island (separate
                // chains)
                Codec.INT.optionalFieldOf("crash_ring", 0).forGetter(Config::crashRing),
                // bridge of the twins (log of the biome), plant hanging under the islets
                BlockStateProvider.CODEC.optionalFieldOf("bridge", BlockStateProvider.simple(Blocks.OAK_LOG))
                        .forGetter(Config::bridge),
                BlockStateProvider.CODEC.optionalFieldOf("hanging", BlockStateProvider.simple(Blocks.AIR))
                        .forGetter(Config::hanging),
                ResourceLocation.CODEC.optionalFieldOf("loot").forGetter(Config::loot),
                // share of the cells that carry a chain
                Codec.FLOAT.optionalFieldOf("chain_chance", 0.5f).forGetter(Config::chainChance),
                // share of the one-piece islets, above the void, that drift (drift core underneath)
                Codec.FLOAT.optionalFieldOf("drift_chance", 0f).forGetter(Config::driftChance)
        ).apply(i, Config::new));
    }

    /** Shapes and weights of the draw. */
    enum Shape {
        DROP(2), TABLE(3), SPIRE(2), RING(1), TWIN(2), TILTED(2), BOULDERS(2), HOLLOW(1);

        final int weight;

        Shape(int weight) {
            this.weight = weight;
        }

        static Shape pick(RandomSource random) {
            int total = 0;
            for (Shape s : values()) {
                total += s.weight;
            }
            int k = random.nextInt(total);
            for (Shape s : values()) {
                k -= s.weight;
                if (k < 0) {
                    return s;
                }
            }
            return DROP;
        }
    }

    /**
     * A block of the islet: offset from the centre, radius, depth of the underside, shape of the underside (exponent:
     * small = flat, large = pointed), slope of the top, central hole (ring), dirt on top or bare rock.
     */
    private record Blob(int dx, int dz, int dy, double radius, int depth, double exponent, double slopeX,
                        double slopeZ, double hole, boolean soil) {
        int reach() {
            return (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) + radius) + 1;
        }
    }

    public MicroIslandFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final Config config = context.config();
        final int chunkX = context.origin().getX() & ~15, chunkZ = context.origin().getZ() & ~15;
        // chain passing through this chunk: point of the segment nearest to the centre of the chunk
        final double[] chain = chainNear(level.getSeed() ^ (config.crashRing() > 0 ? 0x5eedc4a5L : 0L),
                chunkX + 8, chunkZ + 8, config.chainChance());
        if (chain == null) {
            return false;
        }
        final int cx = (int) Math.round(chain[0]) + random.nextInt(5) - 2;
        final int cz = (int) Math.round(chain[1]) + random.nextInt(5) - 2;
        if (cx < chunkX + 4 || cx > chunkX + 11 || cz < chunkZ + 4 || cz > chunkZ + 11) {
            return false;
        }
        if (config.crashRing() > 0 && RiftWorld.crashClearance(cx, cz) > config.crashRing()) {
            return false;
        }
        final Shape shape = Shape.pick(random);
        final List<Blob> blobs = blobs(shape, random);
        int reach = 0, depth = 0, rise = 0;
        for (Blob b : blobs) {
            reach = Math.max(reach, b.reach());
            depth = Math.max(depth, b.depth() - b.dy());
            rise = Math.max(rise, b.dy() + (int) Math.ceil(b.radius() * Math.max(Math.abs(b.slopeX()), Math.abs(b.slopeZ()))));
        }
        int top = (int) Math.round(chain[2]) + random.nextInt(7) - 3;

        // ground under the islet, and land less than COAST blocks around (refused for an islet above the void): read
        // from the terrain noise, which does not see the islets already placed
        final ChunkGenerator generator = context.chunkGenerator();
        final RandomState randomState = level.getLevel().getChunkSource().randomState();
        int ground = generator.getBaseHeight(cx, cz, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
        int coast = level.getMinBuildHeight();
        for (int k = 0; k < 12; k++) {
            final double a = k * Math.PI / 6;
            final int near = generator.getBaseHeight(cx + (int) Math.round(Math.cos(a) * reach),
                    cz + (int) Math.round(Math.sin(a) * reach), Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
            final int far = generator.getBaseHeight(cx + (int) Math.round(Math.cos(a) * (reach + COAST)),
                    cz + (int) Math.round(Math.sin(a) * (reach + COAST)), Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
            ground = Math.max(ground, near);
            coast = Math.max(coast, far);
        }
        // crash island: its tiles are placed only when each chunk is decorated, so their footprint is read; never above
        // the landing area or the colony
        if (RiftWorld.inIsland(cx, cz, reach + COAST)) {
            if (near(cx, cz, RiftWorld.LANDING, LANDING_FREE) || near(cx, cz, RiftWorld.VILLAGE, VILLAGE_FREE)
                    || near(cx, cz, RiftWorld.TEMPLE, TEMPLE_FREE)) {
                return false;
            }
            final var manager = level.getLevel().getStructureManager();
            final int far = reach + COAST;
            for (int dx = -far; dx <= far; dx += 2) {
                for (int dz = -far; dz <= far; dz += 2) {
                    final int h = CrashIsland.islandTop(manager, cx + dx, cz + dz) + 1;
                    if (Math.abs(dx) <= reach && Math.abs(dz) <= reach) {
                        ground = Math.max(ground, h);
                    } else {
                        coast = Math.max(coast, h);
                    }
                }
            }
        }
        final int min = level.getMinBuildHeight() + 1;
        final boolean overLand = ground > min;
        if (overLand) {
            if (config.landClearance() <= 0 || random.nextFloat() >= config.landChance()) {
                return false;
            }
            // high enough above the ground: the islet is raised rather than refused
            top = Math.max(top, ground + depth + config.landClearance() + random.nextInt(24));
        } else if (coast > min) {
            return false;
        }
        top = Math.min(top, 200);
        if (top - depth < Math.max(level.getMinBuildHeight() + 4, 40) || top + rise + 12 > level.getMaxBuildHeight()
                || overLand && top - depth - config.landClearance() < ground) {
            return false;
        }
        if (team.useless.therift.dimension.dungeon.OutsideDungeon.blocks(cx, top - depth, cz, reach + 6)) {
            return false;
        }
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int scan = reach + MARGIN;
        for (int dx = -scan; dx <= scan; dx += 2) {
            for (int dz = -scan; dz <= scan; dz += 2) {
                for (int y = top - depth - MARGIN; y <= top + rise + 6; y += 2) {
                    if (!level.getBlockState(pos.set(cx + dx, y, cz + dz)).isAir()) {
                        return false;
                    }
                }
            }
        }
        final List<int[]> bottoms = new ArrayList<>();
        for (Blob b : blobs) {
            build(level, random, config, b, cx, cz, top, bottoms);
        }
        if (bottoms.isEmpty()) {
            return false;
        }
        if (shape == Shape.TWIN) {
            bridge(level, random, config, blobs.get(0), blobs.get(1), cx, cz, top);
        }
        boolean chest = false;
        if (shape == Shape.HOLLOW) {
            chest = hollow(level, random, config, blobs.get(0), cx, cz, top);
        }
        final boolean drifts = !overLand && shape != Shape.RING && shape != Shape.TWIN && shape != Shape.BOULDERS
                && random.nextFloat() < config.driftChance();
        if (drifts) {
            driftCore(level, bottoms, cx, cz);
        }
        hang(level, random, config, bottoms);
        final Blob main = blobs.get(0);
        if (main.soil()) {
            decorate(level, random, config, context, cx + main.dx(), cz + main.dz(), top + main.dy(), main.radius(),
                    !overLand && !drifts, shape != Shape.SPIRE && shape != Shape.HOLLOW && shape != Shape.RING);
        }
        if (Boolean.getBoolean("therift.logRuins")) {
            TheRift.LOGGER.info("Micro-ile en {} {} {} (forme {}, rayon {}, {}{})", cx, top, cz,
                    shape.name().toLowerCase(), Math.round(main.radius() * 10) / 10.0,
                    overLand ? "sol " + (top - ground) + " blocs dessous" : "vide", (chest ? ", coffre" : "") + (drifts ? ", derive" : ""));
        }
        return true;
    }

    // ---- Chains

    /**
     * Point of the chain nearest to (x, z), with its height: {px, pz, y}, or null if no chain passes less than 7 blocks
     * away. Neighbouring cells are read too, since a chain may spill out of its cell.
     */
    static double[] chainNear(long seed, int x, int z, float chance) {
        final int gx = Math.floorDiv(x, CELL), gz = Math.floorDiv(z, CELL);
        double[] best = null;
        double bestDist = 7.0;
        for (int i = gx - 1; i <= gx + 1; i++) {
            for (int j = gz - 1; j <= gz + 1; j++) {
                final RandomSource r = RandomSource.create(seed ^ (i * 341873128712L) ^ (j * 132897987541L) ^ 0x1517L);
                if (r.nextFloat() >= chance) {
                    continue;
                }
                final double ox = i * CELL + r.nextInt(CELL), oz = j * CELL + r.nextInt(CELL);
                final double angle = r.nextDouble() * Math.PI;
                final double half = 20 + r.nextInt(26);
                final double base = 70 + r.nextInt(115);
                final double slope = (r.nextDouble() - 0.5) * 0.9;
                final double ux = Math.cos(angle), uz = Math.sin(angle);
                final double u = Mth.clamp((x - ox) * ux + (z - oz) * uz, -half, half);
                final double px = ox + u * ux, pz = oz + u * uz;
                final double d = Math.hypot(x - px, z - pz);
                if (d < bestDist) {
                    bestDist = d;
                    // undulation along the chain: steps of varied heights
                    best = new double[]{px, pz, base + slope * u + 6 * Math.sin(u * 0.21 + ox)};
                }
            }
        }
        return best;
    }

    // ---- Shapes

    private static List<Blob> blobs(Shape shape, RandomSource random) {
        final List<Blob> list = new ArrayList<>();
        switch (shape) {
            case DROP -> {
                final double r = 2 + 4.5 * Math.pow(random.nextDouble(), 1.3);
                list.add(new Blob(0, 0, 0, r, depth(r, 1.3, 2.5, random) + 2, 1.4, 0, 0, 0, true));
            }
            case TABLE -> {
                final double r = 3.5 + 6 * random.nextDouble();
                list.add(new Blob(0, 0, 0, r, 2 + random.nextInt(3 + (int) (r / 3)), 0.35, 0, 0, 0, true));
            }
            case SPIRE -> {
                final double r = 1.5 + 1.4 * random.nextDouble();
                list.add(new Blob(0, 0, 0, r, 12 + random.nextInt(14), 0.7, 0, 0, 0, true));
            }
            case RING -> {
                final double r = 5 + 3.5 * random.nextDouble();
                list.add(new Blob(0, 0, 0, r, depth(r, 0.8, 1.4, random) + 2, 1.1, 0, 0,
                        r * (0.38 + 0.1 * random.nextDouble()), true));
            }
            case TWIN -> {
                final double ra = 2.5 + 2 * random.nextDouble(), rb = 2 + 2 * random.nextDouble();
                final double gap = 3 + random.nextInt(4);
                final double angle = random.nextDouble() * Math.PI * 2;
                final double off = (ra + rb + gap) / 2;
                final int ax = (int) Math.round(-Math.cos(angle) * off), az = (int) Math.round(-Math.sin(angle) * off);
                final int bx = (int) Math.round(Math.cos(angle) * off), bz = (int) Math.round(Math.sin(angle) * off);
                list.add(new Blob(ax, az, 0, ra, depth(ra, 1.3, 2.4, random) + 2, 1.4, 0, 0, 0, true));
                list.add(new Blob(bx, bz, random.nextInt(9) - 4, rb, depth(rb, 1.3, 2.4, random) + 2, 1.4, 0, 0, 0, true));
            }
            case TILTED -> {
                final double r = 3 + 4 * random.nextDouble();
                final double angle = random.nextDouble() * Math.PI * 2, s = 0.35 + 0.3 * random.nextDouble();
                list.add(new Blob(0, 0, 0, r, depth(r, 1.4, 2.4, random) + 3, 1.3, Math.cos(angle) * s,
                        Math.sin(angle) * s, 0, true));
            }
            case BOULDERS -> {
                final int n = 3 + random.nextInt(2);
                for (int k = 0; k < n; k++) {
                    final double r = 1.2 + 1.3 * random.nextDouble();
                    final int dx = k == 0 ? 0 : random.nextInt(11) - 5, dz = k == 0 ? 0 : random.nextInt(11) - 5;
                    list.add(new Blob(dx, dz, k == 0 ? 0 : random.nextInt(11) - 5, r, depth(r, 1.2, 2.0, random) + 1,
                            1.0, 0, 0, 0, k == 0 && random.nextBoolean()));
                }
            }
            case HOLLOW -> {
                final double r = 5 + 3 * random.nextDouble();
                list.add(new Blob(0, 0, 0, r, depth(r, 1.5, 2.2, random) + 3, 1.2, 0, 0, 0, true));
            }
        }
        return list;
    }

    private static int depth(double radius, double min, double max, RandomSource random) {
        return Mth.ceil(radius * (min + random.nextDouble() * (max - min)));
    }

    private static void build(WorldGenLevel level, RandomSource random, Config config, Blob b, int cx, int cz, int top,
                              List<int[]> bottoms) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final double[] edge = new double[8];
        for (int k = 0; k < 8; k++) {
            edge[k] = b.radius() * (0.75 + random.nextDouble() * 0.4);
        }
        final double tiltX = (random.nextDouble() - 0.5) * 0.8, tiltZ = (random.nextDouble() - 0.5) * 0.8;
        final int r = Mth.ceil(b.radius());
        final int x0 = cx + b.dx(), z0 = cz + b.dz(), y0 = top + b.dy();
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                final double angle = Math.atan2(dz, dx);
                final double a = (angle / (Math.PI * 2) + 1) % 1 * 8;
                final int k0 = (int) a;
                final double rim = Mth.lerp(a - k0, edge[k0 % 8], edge[(k0 + 1) % 8]);
                final double d = Math.sqrt(dx * dx + dz * dz);
                if (d > rim || d < b.hole()) {
                    continue;
                }
                double t = d / rim;
                if (b.hole() > 0) {
                    // ring: the underside is deepest in the middle of the crown
                    final double mid = (rim + b.hole()) / 2, half = Math.max(0.5, (rim - b.hole()) / 2);
                    t = Math.min(1, Math.abs(d - mid) / half);
                }
                final int surface = y0 + (int) Math.round(b.slopeX() * dx + b.slopeZ() * dz)
                        + (t < 0.45 && b.radius() > 3 && b.hole() == 0 ? 1 : 0);
                final int bottom = surface - Math.max(1, (int) Math.round(b.depth() * Math.pow(1 - t, b.exponent())
                        * (1 + tiltX * dx / rim + tiltZ * dz / rim) + random.nextDouble() * 1.2));
                for (int y = bottom; y <= surface; y++) {
                    pos.set(x0 + dx, y, z0 + dz);
                    final BlockState state;
                    if (b.soil() && y == surface) {
                        state = config.top().getState(random, pos);
                    } else if (b.soil() && y >= surface - 2 && t < 0.9) {
                        state = config.soil().getState(random, pos);
                    } else {
                        state = config.stone().getState(random, pos);
                    }
                    level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                }
                bottoms.add(new int[]{x0 + dx, bottom, z0 + dz});
            }
        }
    }

    /** Log bridge between the two twins, from one top to the other, vines hanging underneath. */
    private static void bridge(WorldGenLevel level, RandomSource random, Config config, Blob a, Blob b, int cx, int cz,
                               int top) {
        final int ax = cx + a.dx(), az = cz + a.dz(), bx = cx + b.dx(), bz = cz + b.dz();
        final int steps = Math.max(Math.abs(bx - ax), Math.abs(bz - az));
        if (steps == 0) {
            return;
        }
        final Direction.Axis axis = Math.abs(bx - ax) >= Math.abs(bz - az) ? Direction.Axis.X : Direction.Axis.Z;
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final BlockState ivy = BuiltInRegistries.BLOCK.get(TheRift.id("rift_ivy")).defaultBlockState();
        for (int k = 0; k <= steps; k++) {
            final double t = k / (double) steps;
            // the bridge sags a little in the middle
            final int y = (int) Math.round(Mth.lerp(t, top + a.dy(), top + b.dy()) - Math.sin(t * Math.PI) * 1.5);
            pos.set((int) Math.round(Mth.lerp(t, ax, bx)), y, (int) Math.round(Mth.lerp(t, az, bz)));
            if (!level.isEmptyBlock(pos)) {
                continue;
            }
            BlockState log = config.bridge().getState(random, pos);
            if (log.hasProperty(RotatedPillarBlock.AXIS)) {
                log = log.setValue(RotatedPillarBlock.AXIS, axis);
            }
            level.setBlock(pos, log, Block.UPDATE_CLIENTS);
            if (ivy.hasProperty(VineBlock.UP) && random.nextInt(3) == 0) {
                final int len = 1 + random.nextInt(3);
                for (int l = 1; l <= len && level.isEmptyBlock(pos.move(Direction.DOWN)); l++) {
                    level.setBlock(pos, ivy.setValue(VineBlock.UP, true), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Small cave under the top of the hollow islet, open on one side; a chest one time in two. */
    private static boolean hollow(WorldGenLevel level, RandomSource random, Config config, Blob b, int cx, int cz,
                                  int top) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final double cave = 2.2 + random.nextDouble() * 0.8;
        final int cy = top - 2 - (int) cave;
        final Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        final int c = Mth.ceil(cave);
        for (int dx = -c; dx <= c; dx++) {
            for (int dz = -c; dz <= c; dz++) {
                for (int dy = -c; dy <= c; dy++) {
                    if (dx * dx + dz * dz + dy * dy * 1.6 <= cave * cave) {
                        level.setBlock(pos.set(cx + dx, cy + dy, cz + dz), Blocks.CAVE_AIR.defaultBlockState(),
                                Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // corridor to the outside
        for (int k = c; k <= Mth.ceil(b.radius()) + 1; k++) {
            for (int dy = 0; dy <= 1; dy++) {
                pos.set(cx + side.getStepX() * k, cy + dy, cz + side.getStepZ() * k);
                level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        if (config.loot().isEmpty() || random.nextInt(2) != 0) {
            return false;
        }
        final Direction back = side.getOpposite();
        pos.set(cx + back.getStepX() * (c - 1), cy, cz + back.getStepZ() * (c - 1));
        while (level.isEmptyBlock(pos) && pos.getY() > cy - c - 2) {
            pos.move(Direction.DOWN);
        }
        if (level.isEmptyBlock(pos)) {
            return false;
        }
        pos.move(Direction.UP);
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side), Block.UPDATE_CLIENTS);
        RandomizableContainer.setBlockEntityLootTable(level, random, pos,
                ResourceKey.create(Registries.LOOT_TABLE, config.loot().get()));
        return true;
    }

    /** Drift core at the lowest point of the central column: its glow is seen from below. */
    private static void driftCore(WorldGenLevel level, List<int[]> bottoms, int cx, int cz) {
        for (int[] b : bottoms) {
            if (b[0] == cx && b[2] == cz) {
                final BlockPos pos = new BlockPos(cx, b[1], cz);
                final DriftCoreBlock core = MechanicsContent.DRIFT_CORE.get();
                level.setBlock(pos, core.defaultBlockState().setValue(DriftCoreBlock.NATURAL, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, core, DriftCoreBlock.CHECK_TICKS);
                return;
            }
        }
    }

    /** Roots, tendrils or clusters hanging under two islets out of three. */
    private static void hang(WorldGenLevel level, RandomSource random, Config config, List<int[]> bottoms) {
        if (bottoms.size() < 6 || random.nextInt(3) == 0) {
            return;
        }
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int[] b : bottoms) {
            if (random.nextInt(4) != 0) {
                continue;
            }
            pos.set(b[0], b[1] - 1, b[2]);
            final BlockState state = config.hanging().getState(random, pos);
            if (!state.isAir() && level.isEmptyBlock(pos) && state.canSurvive(level, pos)) {
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Radii kept free above the landing area (128 x 128) and the colony. */
    private static final int LANDING_FREE = 100, VILLAGE_FREE = 90, TEMPLE_FREE = 90;

    private static boolean near(int x, int z, BlockPos center, int radius) {
        final long dx = x - center.getX(), dz = z - center.getZ();
        return dx * dx + dz * dz < (long) radius * radius;
    }

    private static void decorate(WorldGenLevel level, RandomSource random, Config config,
                                 FeaturePlaceContext<Config> context, int cx, int cz, int top, double radius,
                                 boolean overVoid, boolean tree) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int r = (int) radius;
        // a small tree in the centre on wide enough islets
        if (tree && radius >= 3 && config.trees().size() > 0 && random.nextFloat() < config.treeChance()) {
            final int surface = topOf(level, cx, cz, top);
            if (surface > 0) {
                config.trees().getRandomElement(random).ifPresent(t ->
                        t.value().place(level, context.chunkGenerator(), random, new BlockPos(cx, surface + 1, cz)));
            }
        }
        // a few plants
        final int plants = 1 + random.nextInt(2 + r);
        for (int i = 0; i < plants; i++) {
            final int x = cx + random.nextInt(2 * r + 1) - r, z = cz + random.nextInt(2 * r + 1) - r;
            final int surface = topOf(level, x, z, top);
            if (surface < 0) {
                continue;
            }
            pos.set(x, surface + 1, z);
            final BlockState plant = config.plant().getState(random, pos);
            if (!plant.isAir() && level.isEmptyBlock(pos) && plant.canSurvive(level, pos)) {
                level.setBlock(pos, plant, Block.UPDATE_CLIENTS);
            }
        }
        // spring flowing into the void from the edge
        if (overVoid && radius >= 3 && random.nextFloat() < config.springChance()) {
            final Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            for (int k = r; k >= 1; k--) {
                final int x = cx + side.getStepX() * k, z = cz + side.getStepZ() * k;
                final int surface = topOf(level, x, z, top);
                if (surface < 0 || !level.isEmptyBlock(pos.set(x + side.getStepX(), surface, z + side.getStepZ()))) {
                    continue;
                }
                pos.set(x, surface, z);
                final BlockState water = BuiltInRegistries.BLOCK.get(TheRift.id("rift_water")).defaultBlockState();
                level.setBlock(pos, water, Block.UPDATE_CLIENTS);
                final FluidState fluid = water.getFluidState();
                level.scheduleTick(pos, fluid.getType(), 0);
                break;
            }
        }
    }

    /** Height of the last solid block of the column near the top of the islet, -1 if there is none. */
    private static int topOf(WorldGenLevel level, int x, int z, int top) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top + 3, z);
        for (int y = top + 3; y >= top - 3; y--) {
            pos.setY(y);
            if (!level.getBlockState(pos).isAir() && level.getBlockState(pos).getFluidState().isEmpty()) {
                return level.isEmptyBlock(pos.above()) ? y : -1;
            }
        }
        return -1;
    }
}
