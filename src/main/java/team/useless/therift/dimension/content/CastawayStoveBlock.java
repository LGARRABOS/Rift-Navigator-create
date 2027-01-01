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
import net.minecraft.world.phys.shapes.Shapes;

/** Brass stove: right click lights it or puts it out. Decorative, it cooks nothing. */
public class CastawayStoveBlock extends FurnitureBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public CastawayStoveBlock(Properties properties) {
        super(properties, Shapes.or(Block.box(1, 0, 1, 15, 12.6, 15), Block.box(2, 12.6, 2, 14, 16, 14)));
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
            level.playSound(null, pos, state.getValue(LIT) ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.4f, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        if (random.nextInt(12) == 0) {
            level.playLocalSound(pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, 1, false);
        }
        if (random.nextInt(4) == 0) {
            final Direction front = state.getValue(FACING);
            final double side = random.triangle(0, 0.16);
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + front.getStepX() * 0.48 + front.getStepZ() * side, pos.getY() + 0.36,
                    pos.getZ() + 0.5 + front.getStepZ() * 0.48 + front.getStepX() * side, 0, 0.004, 0);
        }
    }
}
