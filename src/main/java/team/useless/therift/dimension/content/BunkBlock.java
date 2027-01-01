package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Castaway bunk: a Minecraft bed (sleep, respawn, residents) drawn by a model. Its block entity is empty: the bed one refuses mod
 * blocks, and without any, Minecraft reports every bunk of a structure in the log.
 */
public class BunkBlock extends BedBlock {
    public BunkBlock(DyeColor color, Properties properties) {
        super(color, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlockEntity(RiggingContent.BUNK.get(), pos, state) {
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
