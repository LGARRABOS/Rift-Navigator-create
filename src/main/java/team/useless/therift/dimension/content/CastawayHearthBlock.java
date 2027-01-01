package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Open hearth: side by side and turned the same way, several hearths form a single fireplace. Right click lights or puts out the whole fireplace. Decorative,
 * it cooks nothing and burns nobody.
 */
public class CastawayHearthBlock extends RowFurnitureBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final int REACH = 8;

    public CastawayHearthBlock(Properties properties) {
        super(properties, Block.box(0, 0, 0.4, 16, 16, 16));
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
            final boolean lit = !state.getValue(LIT);
            level.setBlock(pos, state.setValue(LIT, lit), UPDATE_ALL);
            final Direction left = state.getValue(FACING).getClockWise();
            for (final Direction side : new Direction[] {left, left.getOpposite()}) {
                for (int i = 1; i <= REACH; i++) {
                    final BlockPos next = pos.relative(side, i);
                    final BlockState other = level.getBlockState(next);
                    if (!joins(state, other)) {
                        break;
                    }
                    level.setBlock(next, other.setValue(LIT, lit), UPDATE_ALL);
                }
            }
            level.playSound(null, pos, lit ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6f + random.nextFloat() * 0.4f, 0.8f + random.nextFloat() * 0.4f, false);
        }
        if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + random.triangle(0, 0.3), pos.getY() + 0.45, pos.getZ() + 0.5 + random.triangle(0, 0.2), 0, 0.012, 0);
        }
    }
}
