package fr.luc.therift.dimension.content;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Table ou tapis : les blocs voisins du meme type forment une seule piece ; bords et pieds seulement sur les cotes libres. */
public class JoinedBlock extends Block {
    private static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
    private final VoxelShape shape;
    private final boolean onFloor;

    /** @param onFloor tombe si rien ne le porte, comme un tapis */
    public JoinedBlock(Properties properties, VoxelShape shape, boolean onFloor) {
        super(properties);
        this.shape = shape;
        this.onFloor = onFloor;
        BlockState state = stateDefinition.any();
        for (final Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(SIDES.get(side), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        Direction.Plane.HORIZONTAL.forEach(side -> builder.add(SIDES.get(side)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (final Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(SIDES.get(side), context.getLevel().getBlockState(context.getClickedPos().relative(side)).is(this));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        if (side.getAxis().isHorizontal()) {
            return state.setValue(SIDES.get(side), neighbor.is(this));
        }
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !onFloor || !level.isEmptyBlock(pos.below());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return moved(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return moved(state, mirror::mirror);
    }

    private static BlockState moved(BlockState state, java.util.function.UnaryOperator<Direction> move) {
        BlockState out = state;
        for (final Direction side : Direction.Plane.HORIZONTAL) {
            out = out.setValue(SIDES.get(move.apply(side)), state.getValue(SIDES.get(side)));
        }
        return out;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}
