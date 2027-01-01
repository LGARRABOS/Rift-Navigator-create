package fr.luc.therift.dimension.content;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Enseigne de metier : pendue comme une etoffe (cordage, plafond), mais au mur elle s'avance dans la rue sur une potence,
 * {@code facing} etant le sens de la potence.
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
