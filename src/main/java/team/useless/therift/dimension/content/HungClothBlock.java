package team.useless.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Washing or bunting: against a wall, under a block, or on a horizontal rope placed just above, which the cloth wraps around.
 */
public class HungClothBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<HungClothBlock> CODEC = simpleCodec(HungClothBlock::new);
    public static final EnumProperty<Hang> HANG = EnumProperty.create("hang", Hang.class);
    private static final VoxelShape ALONG_X = Block.box(1, 1, 6.5, 15, 16, 9.5);
    private static final VoxelShape ALONG_Z = Block.box(6.5, 1, 1, 9.5, 16, 15);
    private static final VoxelShape NORTH = Block.box(1, 1, 13, 15, 16, 16);
    private static final VoxelShape SOUTH = Block.box(1, 1, 0, 15, 16, 3);
    private static final VoxelShape WEST = Block.box(13, 1, 1, 16, 16, 15);
    private static final VoxelShape EAST = Block.box(0, 1, 1, 3, 16, 15);

    public HungClothBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HANG, Hang.LINE));
    }

    @Override
    protected MapCodec<HungClothBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANG);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        final LevelReader level = context.getLevel();
        final BlockPos pos = context.getClickedPos();
        final BlockState above = level.getBlockState(pos.above());
        if (above.getBlock() instanceof ChainBlock && above.getValue(ChainBlock.AXIS).isHorizontal()) {
            final Direction side = above.getValue(ChainBlock.AXIS) == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
            return defaultBlockState().setValue(FACING, side);
        }
        final Direction face = context.getClickedFace();
        if (face.getAxis().isHorizontal()) {
            final BlockState wall = defaultBlockState().setValue(FACING, face).setValue(HANG, Hang.WALL);
            if (wall.canSurvive(level, pos)) {
                return wall;
            }
        }
        final BlockState ceiling = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(HANG, Hang.CEILING);
        return ceiling.canSurvive(level, pos) ? ceiling : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        final Direction facing = state.getValue(FACING);
        final BlockPos above = pos.above();
        return switch (state.getValue(HANG)) {
            case WALL -> Propped.on(level, pos.relative(facing.getOpposite()));
            case CEILING -> Block.canSupportCenter(level, above, Direction.DOWN);
            case LINE -> {
                final BlockState line = level.getBlockState(above);
                yield line.getBlock() instanceof ChainBlock && line.getValue(ChainBlock.AXIS) == facing.getClockWise().getAxis();
            }
        };
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        final Direction facing = state.getValue(FACING);
        if (state.getValue(HANG) != Hang.WALL) {
            return facing.getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
        }
        return switch (facing) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    /** How it hangs; the name is that of the model. */
    public enum Hang implements StringRepresentable {
        LINE("line"), CEILING("ceiling"), WALL("wall");

        private final String name;

        Hang(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
