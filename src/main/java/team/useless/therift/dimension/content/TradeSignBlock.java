package team.useless.therift.dimension.content;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Trade sign: hung like a cloth (rope, ceiling), but on a wall it juts into the street on a bracket, {@code facing} being
 * the direction of the bracket.
 */
public class TradeSignBlock extends HungClothBlock {
    private static final Map<Direction, VoxelShape> ACROSS = FurnitureBlock.around(Block.box(0, 0, 6.5, 16, 16, 9.5));
    private static final Map<Direction, VoxelShape> BRACKET = FurnitureBlock.around(Block.box(6.5, 0, 0, 9.5, 16, 16));

    public TradeSignBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(HANG) == Hang.WALL ? BRACKET : ACROSS).get(state.getValue(FACING));
    }
}
