package team.useless.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Elbow: one mouth towards {@code facing}, the other up, down, or to the right of {@code facing} (clockwise seen from above).
 */
public class EnginePipeElbowBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<EnginePipeElbowBlock> CODEC = simpleCodec(EnginePipeElbowBlock::new);
    public static final EnumProperty<Turn> TURN = EnumProperty.create("turn", Turn.class);
    private static final VoxelShape CORE = Block.box(2, 2, 2, 14, 14, 14);

    public EnginePipeElbowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURN, Turn.UP));
    }

    @Override
    protected MapCodec<EnginePipeElbowBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TURN);
    }

    /** The first mouth touches the clicked block, the second opens on the player's side. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        final Direction first = context.getClickedFace().getOpposite();
        for (final Direction look : context.getNearestLookingDirections()) {
            if (look.getAxis() != first.getAxis()) {
                return between(first, look.getOpposite());
            }
        }
        return defaultBlockState();
    }

    private BlockState between(Direction a, Direction b) {
        if (a.getAxis().isVertical()) {
            return between(b, a);
        }
        if (b.getAxis().isVertical()) {
            return defaultBlockState().setValue(FACING, a).setValue(TURN, b == Direction.UP ? Turn.UP : Turn.DOWN);
        }
        return defaultBlockState().setValue(FACING, a.getClockWise() == b ? a : b).setValue(TURN, Turn.SIDE);
    }

    private static Direction second(BlockState state) {
        return switch (state.getValue(TURN)) {
            case UP -> Direction.UP;
            case DOWN -> Direction.DOWN;
            case SIDE -> state.getValue(FACING).getClockWise();
        };
    }

    /** A mirror swaps the two mouths of a flat elbow: the vanilla rotation is not enough. */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return between(mirror.mirror(state.getValue(FACING)), mirror.mirror(second(state)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.or(CORE, arm(state.getValue(FACING)), arm(second(state)));
    }

    private static VoxelShape arm(Direction side) {
        return switch (side) {
            case NORTH -> Block.box(2, 2, 0, 14, 14, 2);
            case SOUTH -> Block.box(2, 2, 14, 14, 14, 16);
            case WEST -> Block.box(0, 2, 2, 2, 14, 14);
            case EAST -> Block.box(14, 2, 2, 16, 14, 14);
            case UP -> Block.box(2, 14, 2, 14, 16, 14);
            case DOWN -> Block.box(2, 0, 2, 14, 2, 14);
        };
    }

    /** Second mouth. */
    public enum Turn implements StringRepresentable {
        UP("up"), DOWN("down"), SIDE("side");

        private final String name;

        Turn(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
