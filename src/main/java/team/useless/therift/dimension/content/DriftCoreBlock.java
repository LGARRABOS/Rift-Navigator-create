package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Drift core. {@code natural}: placed by generation under a small island, which it will set adrift as soon as a player
 * approaches (navigation, {@link TheRift#drift}). Placed by a player, it is a simple lamp: it does not carry away the ground
 * under their feet.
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
