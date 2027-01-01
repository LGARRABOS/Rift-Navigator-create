package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Tall rift grass (two blocks): on The Rift's soil only. */
public class RiftTallGrassBlock extends DoublePlantBlock {

    public RiftTallGrassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(RiftSaplingBlock.RIFT_SOIL);
    }
}
