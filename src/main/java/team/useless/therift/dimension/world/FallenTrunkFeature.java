package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Giant trunk lying in the petrified forest (plan: "petrified giants and fallen trunks"): petrified logs of 2 x 2 or 3 x
 * 3 over 12 to 24 blocks, half sunk in the ground, stump standing at one end, crystal clusters and pale lichen on top.
 * Refused if the ground varies by more than 3 blocks under the trunk or if it is missing (edge of the void). Centred in
 * the middle of the chunk: the trunk stays in the zone a feature is allowed to modify.
 */
public final class FallenTrunkFeature extends Feature<NoneFeatureConfiguration> {
    public FallenTrunkFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    static BlockState state(String name) {
        return BuiltInRegistries.BLOCK.get(TheRift.id(name)).defaultBlockState();
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final BlockPos origin = context.origin();
        final int size = random.nextInt(3) == 0 ? 3 : 2;
        final int length = 12 + random.nextInt(13);
        final Direction along = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        final Direction across = along.getClockWise();
        final int cx = (origin.getX() & ~15) + 8, cz = (origin.getZ() & ~15) + 8;
        final int start = -length / 2;
        // ground under the trunk and under the stump (a gap of one block before the trunk)
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        final int stumpAt = start - 1 - size;
        for (int a = stumpAt; a < start + length; a++) {
            for (int c = 0; c < size; c++) {
                final int x = cx + along.getStepX() * a + across.getStepX() * c;
                final int z = cz + along.getStepZ() * a + across.getStepZ() * c;
                final int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                if (h <= level.getMinBuildHeight() + 2 || h < origin.getY() - 6
                        || level.getBlockState(new BlockPos(x, h - 1, z)).is(state("petrified_log").getBlock())) {
                    return false; // edge of the void, or another trunk already lying there (neighbouring chunks)
                }
                if (a >= start) {
                    min = Math.min(min, h);
                    max = Math.max(max, h);
                }
            }
        }
        if (max - min > 3) {
            return false;
        }
        final BlockState ground = level.getBlockState(new BlockPos(cx, min - 1, cz));
        if (!ground.is(state("rift_ash").getBlock()) && !ground.is(state("ash_gravel").getBlock())
                && !ground.is(state("rift_slate").getBlock())) {
            return false;
        }
        final BlockState log = state("petrified_log").setValue(RotatedPillarBlock.AXIS, along.getAxis());
        final BlockState upright = state("petrified_log").setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        final int bottom = min - 1; // half sunk: the bottom row replaces the ground at the lowest point
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int a = start; a < start + length; a++) {
            // the broken end tapers a little
            final boolean tip = a >= start + length - 2;
            for (int c = 0; c < size; c++) {
                for (int y = 0; y < size; y++) {
                    if (size == 3 && (c != 1 && y == 2) || tip && y == size - 1 && c != size / 2) {
                        continue;
                    }
                    pos.set(cx + along.getStepX() * a + across.getStepX() * c, bottom + y,
                            cz + along.getStepZ() * a + across.getStepZ() * c);
                    level.setBlock(pos, log, Block.UPDATE_CLIENTS);
                }
            }
        }
        // stump: standing column, sunk by 2 blocks, uneven height per column
        for (int s = 0; s < size; s++) {
            for (int c = 0; c < size; c++) {
                final int x = cx + along.getStepX() * (stumpAt + s) + across.getStepX() * c;
                final int z = cz + along.getStepZ() * (stumpAt + s) + across.getStepZ() * c;
                final int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                final int top = h + 2 + random.nextInt(3);
                for (int y = h - 2; y < top; y++) {
                    level.setBlock(pos.set(x, y, z), upright, Block.UPDATE_CLIENTS);
                }
            }
        }
        // decor on top of the trunk: crystal clusters and pale lichen
        final BlockState small = state("small_rift_crystal_cluster").setValue(BlockStateProperties.FACING, Direction.UP);
        final BlockState medium = state("medium_rift_crystal_cluster").setValue(BlockStateProperties.FACING, Direction.UP);
        final BlockState lichen = state("pale_lichen").setValue(BlockStateProperties.DOWN, true);
        final int decor = 4 + random.nextInt(length / 2);
        for (int i = 0; i < decor; i++) {
            // 3 x 3: only the middle row goes all the way up (rounded top)
            final int a = start + random.nextInt(length - 2), c = size == 3 ? 1 : random.nextInt(size);
            final int x = cx + along.getStepX() * a + across.getStepX() * c;
            final int z = cz + along.getStepZ() * a + across.getStepZ() * c;
            pos.set(x, bottom + size, z);
            while (!level.isEmptyBlock(pos) && pos.getY() < bottom + size + 2) {
                pos.move(Direction.UP);
            }
            if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).is(log.getBlock())) {
                continue;
            }
            final int roll = random.nextInt(5);
            level.setBlock(pos, roll < 2 ? lichen : roll < 4 ? small : medium, Block.UPDATE_CLIENTS);
        }
        if (Boolean.getBoolean("therift.logRuins")) {
            TheRift.LOGGER.info("Tronc couche en {} {} {} ({} x {}, {} blocs)", cx, bottom, cz, size, size, length);
        }
        return true;
    }
}
