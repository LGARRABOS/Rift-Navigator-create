package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Ancient ruins of The Rift (asked by the team on 22 December 2026: "ruined structures, that could be nice"): broken
 * colonnade, section of wall pierced by an arch, or base of a round tower (sometimes with a chest). Eroded walls, fallen
 * stones around. Materials per biome in the configuration ({@code wall}, {@code pillar}, {@code floor}: weighted state
 * providers, see make_rift_world.py; cracked dungeon bricks on the dungeon islands, like collapsed outposts). Each placed
 * column goes down to the ground (6 blocks at most, otherwise the ruin is refused): nothing floats at the edge of a
 * slope. Radius of 8 blocks at most, to stay in the zone a feature is allowed to modify.
 */
public final class RuinFeature extends Feature<RuinFeature.Config> {
    public record Config(BlockStateProvider wall, BlockStateProvider pillar, BlockStateProvider floor)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockStateProvider.CODEC.fieldOf("wall").forGetter(Config::wall),
                BlockStateProvider.CODEC.fieldOf("pillar").forGetter(Config::pillar),
                BlockStateProvider.CODEC.fieldOf("floor").forGetter(Config::floor)
        ).apply(instance, Config::new));
    }

    private static final int MAX_FOUNDATION = 6;
    private static final ResourceKey<LootTable> LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("chests/ruin"));

    public RuinFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        return build(context.level(), context.random(), context.origin(), context.config());
    }

    /** Builds the ruin at {@code origin} (feature or structure piece {@link RuinStructure}). */
    public static boolean build(WorldGenLevel level, RandomSource random, BlockPos origin, Config config) {
        if (level.isEmptyBlock(origin.below()) || !level.getFluidState(origin.below()).isEmpty()) {
            return false;
        }
        final Config p = config;
        final int kind = random.nextInt(3);
        // footprint: disc of radius 7 (colonnade, tower) or strip along the wall; the ground must be near enough
        // everywhere
        final int reach = kind == 1 ? 7 : 6;
        if (!grounded(level, origin, reach)) {
            return false;
        }
        switch (kind) {
            case 0 -> colonnade(level, random, origin, p);
            case 1 -> wall(level, random, origin, p);
            default -> tower(level, random, origin, p);
        }
        rubble(level, random, origin, p, reach + 1);
        return true;
    }

    /** True if the ground is at most {@value #MAX_FOUNDATION} blocks under each column of a disc (step of 2). */
    private static boolean grounded(WorldGenLevel level, BlockPos origin, int radius) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                pos.set(origin.getX() + dx, origin.getY() - 1, origin.getZ() + dz);
                int d = 0;
                while (level.getBlockState(pos).canBeReplaced()) {
                    if (++d > MAX_FOUNDATION) {
                        return false;
                    }
                    pos.move(Direction.DOWN);
                }
            }
        }
        return true;
    }

    /** Places a block if it replaces air or a plant. */
    private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos).canBeReplaced()) {
            level.setBlock(pos, state, 2);
        }
    }

    /** Foundation under (x, z): from level {@code y - 1} down to the ground. */
    private static void foundation(WorldGenLevel level, int x, int y, int z, BlockState state) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y - 1, z);
        for (int i = 0; i < MAX_FOUNDATION + 2 && level.getBlockState(pos).canBeReplaced(); i++) {
            level.setBlock(pos, state, 2);
            pos.move(Direction.DOWN);
        }
    }

    /** Column of {@code height} blocks set on its foundations. */
    private static void column(WorldGenLevel level, int x, int y, int z, int height, BlockState state) {
        foundation(level, x, y, z, state);
        for (int i = 0; i < height; i++) {
            put(level, new BlockPos(x, y + i, z), state);
        }
    }

    /** Damaged paving: one slab in three is missing. */
    private static void floor(WorldGenLevel level, RandomSource random, BlockPos origin, double radius, Config p) {
        final int r = Mth.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radius * radius || random.nextFloat() < 0.33f) {
                    continue;
                }
                final BlockPos pos = origin.offset(dx, -1, dz);
                foundation(level, pos.getX(), pos.getY(), pos.getZ(), p.wall().getState(random, pos));
                level.setBlock(pos, p.floor().getState(random, pos), 2);
                // plant of a neighbouring chunk already decorated: the paving no longer carries it
                final BlockPos above = pos.above();
                final BlockState plant = level.getBlockState(above);
                if (!plant.isAir() && !plant.canSurvive(level, above)) {
                    level.setBlock(above, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Colonnade: 5 to 8 columns in a circle, broken at different heights, one column fallen to the ground. */
    private static void colonnade(WorldGenLevel level, RandomSource random, BlockPos origin, Config p) {
        final double radius = 4 + random.nextInt(3);
        floor(level, random, origin, radius + 0.5, p);
        final int count = 5 + random.nextInt(4);
        final double phase = random.nextDouble() * Math.PI * 2;
        int fallen = random.nextInt(count);
        for (int i = 0; i < count; i++) {
            final double a = phase + i * Math.PI * 2 / count;
            final int x = origin.getX() + Mth.floor(Math.cos(a) * radius + 0.5);
            final int z = origin.getZ() + Mth.floor(Math.sin(a) * radius + 0.5);
            if (i == fallen) {
                // column fallen outwards, lying on the ground
                final Direction dir = Direction.fromYRot(Math.toDegrees(a) - 90);
                        final BlockState stump = p.pillar().getState(random, origin);
                final BlockState lying = stump.hasProperty(RotatedPillarBlock.AXIS)
                        ? stump.setValue(RotatedPillarBlock.AXIS, dir.getAxis()) : stump;
                column(level, x, origin.getY(), z, 1, stump);
                for (int k = 2; k < 2 + 2 + random.nextInt(3); k++) {
                    final BlockPos pos = new BlockPos(x, origin.getY(), z).relative(dir, k);
                    foundation(level, pos.getX(), pos.getY(), pos.getZ(), p.wall().getState(random, pos));
                    put(level, pos, lying);
                }
                continue;
            }
            final int height = 2 + random.nextInt(6);
            column(level, x, origin.getY(), z, height, p.pillar().getState(random, origin));
            if (height >= 6 && random.nextBoolean()) {
                put(level, new BlockPos(x, origin.getY() + height, z), p.wall().getState(random, origin));
            }
        }
    }

    /** Section of wall of 9 to 15 blocks pierced by an arch, eroded top. */
    private static void wall(WorldGenLevel level, RandomSource random, BlockPos origin, Config p) {
        final Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        final int half = 4 + random.nextInt(4);
        final int top = 4 + random.nextInt(3);
        final int door = 1 + random.nextInt(2);
        // height falling towards the ends, jagged
        final int[] heights = new int[2 * half + 1];
        for (int s = -half; s <= half; s++) {
            final double edge = 1.0 - Math.abs(s) / (double) (half + 1);
            heights[s + half] = Math.max(1, (int) Math.round(top * (0.45 + 0.55 * edge)) - random.nextInt(3));
        }
        // above the arch, each column does not exceed its neighbour on the outer side: the lintel always holds to the
        // wall (otherwise it floated when one side had collapsed lower)
        for (int s = door; s >= 0; s--) {
            heights[s + half] = Math.min(heights[s + half], heights[s + 1 + half]);
            heights[-s + half] = Math.min(heights[-s + half], heights[-s - 1 + half]);
        }
        for (int s = -half; s <= half; s++) {
            final BlockPos base = origin.relative(along, s);
            final int h = heights[s + half];
            for (int t = 0; t <= 1; t++) {
                final BlockPos b = base.relative(along.getClockWise(), t);
                foundation(level, b.getX(), b.getY(), b.getZ(), p.wall().getState(random, b));
                for (int y = 0; y < h; y++) {
                    // arch in the middle: opening (2 x door + 1) wide, semicircular vault
                    if (Math.abs(s) <= door && y < 3 + (door - Math.abs(s) >= 1 ? 1 : 0)) {
                        continue;
                    }
                    put(level, b.above(y), p.wall().getState(random, b));
                }
            }
        }
    }

    /** Base of a round tower: eroded walls of 2 to 8 blocks, paving, chest one time in two. */
    private static void tower(WorldGenLevel level, RandomSource random, BlockPos origin, Config p) {
        final double radius = 3 + random.nextInt(2);
        floor(level, random, origin, radius, p);
        final int r = Mth.ceil(radius) + 1;
        final double phase = random.nextDouble() * Math.PI * 2;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                final double d = Math.sqrt(dx * dx + dz * dz);
                if (d < radius - 0.5 || d > radius + 0.7) {
                    continue;
                }
                final double a = Math.atan2(dz, dx);
                // height undulating around the tower: one side has collapsed
                final int h = Math.max(0, (int) Math.round(4.5 + 3.5 * Math.cos(a - phase)) - random.nextInt(2));
                if (h == 0) {
                    continue;
                }
                column(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, h, p.wall().getState(random, origin));
            }
        }
        if (random.nextBoolean()) {
            final BlockPos chest = origin.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)), 2);
            if (level.getBlockEntity(chest) instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(LOOT, random.nextLong());
            }
        }
    }

    /** Fallen stones around the ruin, set on the ground. */
    private static void rubble(WorldGenLevel level, RandomSource random, BlockPos origin, Config p, int radius) {
        final int count = 6 + random.nextInt(8);
        for (int i = 0; i < count; i++) {
            final int dx = random.nextInt(2 * radius + 1) - radius, dz = random.nextInt(2 * radius + 1) - radius;
            if (dx * dx + dz * dz > radius * radius) {
                continue;
            }
            final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(origin.getX() + dx, origin.getY() + 2,
                    origin.getZ() + dz);
            for (int k = 0; k < 10 && level.getBlockState(pos.below()).canBeReplaced(); k++) {
                pos.move(Direction.DOWN);
            }
            if (!level.getBlockState(pos.below()).canBeReplaced() && level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, p.wall().getState(random, pos), 2);
            }
        }
    }
}
