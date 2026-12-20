package fr.luc.therift.dimension.content;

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
 * Herbe de faille : comme l'herbe, elle meurt sous un bloc opaque (redevient terre de faille) et s'etend a la lumiere,
 * mais seulement sur la terre de faille (la terre vanilla n'est pas touchee, et l'herbe vanilla ne gagne pas la notre).
 */
public class RiftGrassBlock extends Block {

    public RiftGrassBlock(Properties properties) {
        super(properties);
    }

    /** Lumiere qui passe au-dessus : faux sous un bloc opaque ou de l'eau. */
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
