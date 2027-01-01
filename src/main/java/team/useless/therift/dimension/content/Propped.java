package team.useless.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What castaways hang up holds on anything: a fence, a rope, the edge of an awning, not only a full face. */
final class Propped {
    private Propped() {
    }

    static boolean on(BlockGetter level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.canBeReplaced() && state.getFluidState().isEmpty() && !state.getShape(level, pos).isEmpty();
    }

    /** Lamp standing on a table or hanging from a rope. */
    static final class Lamp extends LanternBlock {
        Lamp(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return on(level, state.getValue(HANGING) ? pos.above() : pos.below());
        }
    }

    /** Rope ladder: against a wall, or hanging from whatever is above. */
    static final class RopeLadder extends LadderBlock {
        RopeLadder(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return on(level, pos.above()) || on(level, pos.relative(state.getValue(FACING).getOpposite()));
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos from) {
            final BlockState out = super.updateShape(state, side, neighbor, level, pos, from);
            return side == Direction.UP && !state.canSurvive(level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : out;
        }
    }
}
