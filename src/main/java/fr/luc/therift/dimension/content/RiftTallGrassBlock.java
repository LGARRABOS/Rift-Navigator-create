package fr.luc.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Grande herbe de faille (deux blocs) : sur le sol de The Rift seulement. */
public class RiftTallGrassBlock extends DoublePlantBlock {

    public RiftTallGrassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(RiftSaplingBlock.RIFT_SOIL);
    }
}
