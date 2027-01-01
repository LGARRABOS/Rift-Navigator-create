package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Rift grass: like grass, it dies under an opaque block (turns back into rift dirt) and spreads in the light, but only
 * on rift dirt (vanilla dirt is not touched, and vanilla grass does not take over ours).
 */
public class RiftGrassBlock extends Block {

    public RiftGrassBlock(Properties properties) {
        super(properties);
    }

    /** Light passing above: false under an opaque block or water. */
    private static boolean canBeGrass(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState top = level.getBlockState(above);
        if (top.getFluidState().getAmount() == 8) {
            return false;
        }
        int opacity = LightEngine.getLightBlockInto(level, state, pos, top, above, Direction.UP,
                top.getLightBlock(level, above));
        return opacity < level.getMaxLightLevel();
    }

    private static boolean canPropagate(BlockState state, LevelReader level, BlockPos pos) {
        return canBeGrass(state, level, pos) && !level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canBeGrass(state, level, pos)) {
            if (level.isAreaLoaded(pos, 1)) {
                level.setBlockAndUpdate(pos, TerrainContent.RIFT_DIRT.get().defaultBlockState());
            }
            return;
        }
        if (!level.isAreaLoaded(pos, 3) || level.getMaxLocalRawBrightness(pos.above()) < 9) {
            return;
        }
        BlockState grass = defaultBlockState();
        for (int i = 0; i < 4; i++) {
            BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
            if (level.getBlockState(target).is(TerrainContent.RIFT_DIRT.get()) && canPropagate(grass, level, target)) {
                level.setBlockAndUpdate(target, grass);
            }
        }
    }
}
