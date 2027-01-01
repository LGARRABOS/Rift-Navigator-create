package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Curtain: stacked, it makes a single piece (rod at the top, hem at the bottom). Right click opens or closes the whole column; you can walk
 * through it.
 */
public class CanvasCurtainBlock extends FurnitureBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    public static final BooleanProperty FOOT = BooleanProperty.create("foot");

    public CanvasCurtainBlock(Properties properties) {
        super(properties, Block.box(0, 0, 6.5, 16, 16, 9.5));
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(TOP, true).setValue(FOOT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN, TOP, FOOT);
    }

    /** Below or above another curtain, it takes its direction and opening. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        final BlockGetter level = context.getLevel();
        final BlockState above = level.getBlockState(context.getClickedPos().above());
        final BlockState below = level.getBlockState(context.getClickedPos().below());
        final BlockState like = above.is(this) ? above : below.is(this) ? below : super.getStateForPlacement(context);
        return like.setValue(TOP, !above.is(this)).setValue(FOOT, !below.is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return switch (side) {
            case UP -> state.setValue(TOP, !neighbor.is(this));
            case DOWN -> state.setValue(FOOT, !neighbor.is(this));
            default -> state;
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            final boolean open = !state.getValue(OPEN);
            BlockPos at = pos;
            while (level.getBlockState(at.above()).is(this)) {
                at = at.above();
            }
            for (BlockState here = level.getBlockState(at); here.is(this); at = at.below(), here = level.getBlockState(at)) {
                level.setBlock(at, here.setValue(OPEN, open), UPDATE_ALL);
            }
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6f, open ? 1.2f : 0.9f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
