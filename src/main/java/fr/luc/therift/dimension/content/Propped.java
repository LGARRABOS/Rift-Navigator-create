package fr.luc.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Ce que des naufrages accrochent tient a n'importe quoi : une cloture, un cordage, le bord d'un auvent, pas seulement a une face pleine. */
final class Propped {
    private Propped() {
    }

    static boolean on(BlockGetter level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.canBeReplaced() && state.getFluidState().isEmpty() && !state.getShape(level, pos).isEmpty();
    }

    /** Lampe posee sur une table ou pendue a un cordage. */
    static final class Lamp extends LanternBlock {
        Lamp(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return on(level, state.getValue(HANGING) ? pos.above() : pos.below());
        }
    }

    /** Echelle de corde : contre un mur, ou pendue a ce qu'il y a au-dessus. */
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
