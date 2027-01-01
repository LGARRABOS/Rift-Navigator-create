package team.useless.therift.dimension.village;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Post at the entrance of a quarter: pennant in its colour, crystal in that of what is happening there (tints by {@code client/Districts}).
 * Placed by {@link QuarterServices}, unbreakable.
 */
public final class QuarterPostBlock extends Block {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    /** Direction of the street. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** 0 calm, 1 attacked, 2 captured. */
    public static final IntegerProperty MARK = IntegerProperty.create("mark", 0, 2);
    public static final MapCodec<QuarterPostBlock> CODEC = simpleCodec(QuarterPostBlock::new);
    private static final VoxelShape LOW = box(3, 0, 3, 13, 16, 13), HIGH = box(5, 0, 5, 11, 32, 11);

    public QuarterPostBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER).setValue(AXIS, Direction.Axis.X).setValue(MARK, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, AXIS, MARK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOW : HIGH;
    }
}
