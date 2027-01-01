package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Large signal lamp: an empty-handed right click lights it or puts it out. Both halves give light. */
public class SignalLampBlock extends TallFurnitureBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public SignalLampBlock(Properties properties) {
        super(properties, Block.box(1, 0, 1, 15, 16, 15), Block.box(0, 0, 0, 16, 16, 16));
        registerDefaultState(defaultBlockState().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild() || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.cycle(LIT), UPDATE_ALL);
            final BlockPos other = other(state, pos);
            final BlockState half = level.getBlockState(other);
            if (half.is(this)) {
                level.setBlock(other, half.setValue(LIT, !state.getValue(LIT)), UPDATE_ALL);
            }
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, state.getValue(LIT) ? 0.7f : 0.9f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
