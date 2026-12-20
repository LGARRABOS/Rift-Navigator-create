package fr.luc.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Pulsation de la faille : un cycle commun a tout le monde, lu dans l'heure du monde (30 s allume, 10 s eteint).
 * Les blocs qui pulsent (propriete {@code lit}) se recalent a chaque changement de phase par un tick programme, sauve
 * avec le tronçon. Le ciel et les sons de la pulsation (dimension, plus tard) liront le meme cycle.
 */
public final class RiftPulse {
    public static final int PERIOD = 800;
    public static final int DARK = 200;

    private RiftPulse() {
    }

    public static boolean lit(Level level) {
        return level.getGameTime() % PERIOD < PERIOD - DARK;
    }

    /** Ticks jusqu'au prochain changement de phase (au moins 1). */
    public static int untilChange(Level level) {
        long t = level.getGameTime() % PERIOD;
        long next = t < PERIOD - DARK ? PERIOD - DARK : PERIOD;
        return (int) Math.max(1, next - t);
    }

    /** Recale le bloc sur la phase et programme le prochain changement. */
    public static void sync(BlockState state, ServerLevel level, BlockPos pos) {
        boolean lit = lit(level);
        if (state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, state.getBlock(), untilChange(level));
    }
}
