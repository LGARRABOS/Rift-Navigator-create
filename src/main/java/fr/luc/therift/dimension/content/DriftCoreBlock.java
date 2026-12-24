package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Coeur de derive. {@code natural} : pose par la generation sous une petite ile, qu'il fera deriver des qu'un joueur approche
 * (navigation, {@link TheRift#drift}). Pose par un joueur, c'est une simple lampe : il n'emporte pas le sol sous ses pieds.
 */
public class DriftCoreBlock extends Block {
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final int CHECK_TICKS = 60;

    public DriftCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NATURAL);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (state.getValue(NATURAL) && !level.isClientSide) {
            level.scheduleTick(pos, this, CHECK_TICKS);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(NATURAL) && TheRift.drift.test(level, pos)) {
            level.scheduleTick(pos, this, CHECK_TICKS);
        }
    }
}
