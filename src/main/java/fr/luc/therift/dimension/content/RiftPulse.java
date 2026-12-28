package fr.luc.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Pulsation de la faille : un cycle commun a tout le monde, lu dans l'heure du monde : 10 min de phase calme, 3 min de phase
 * sombre (choix de Luc du 23 decembre 2026, proche d'un jour de Minecraft ; avant : 30 s et 10 s).
 * Les blocs qui pulsent (propriete {@code lit}) se recalent a chaque changement de phase par un tick programme, sauve
 * avec le tronçon. Le ciel et les sons de la pulsation (dimension, plus tard) liront le meme cycle.
 */
public final class RiftPulse {
    public static final int PERIOD = 15_600;
    public static final int DARK = 3_600;
    /** Au plus ce delai entre deux recalages d'un bloc : apres un sommeil (decalage du cycle), il suit en 20 s au plus. */
    private static final int RESYNC = 400;

    /**
     * Decalage du cycle dans The Rift (le sommeil fait passer la phase sombre, 23 decembre 2026) : sauvegarde dans
     * {@code RiftWorldData}, recopie ici par le serveur et envoye aux clients. Les autres dimensions n'en tiennent pas compte.
     */
    private static volatile long serverOffset, clientOffset;

    private RiftPulse() {
    }

    public static void setOffset(boolean client, long offset) {
        if (client) {
            clientOffset = offset;
        } else {
            serverOffset = offset;
        }
    }

    /** Heure du cycle : heure du jeu, plus le decalage dans The Rift. */
    public static long time(Level level) {
        if (level.dimension() != fr.luc.therift.dimension.world.RiftWorld.LEVEL) {
            return level.getGameTime();
        }
        return level.getGameTime() + (level.isClientSide() ? clientOffset : serverOffset);
    }

    public static boolean lit(Level level) {
        return Math.floorMod(time(level), PERIOD) < PERIOD - DARK;
    }

    /** A cet endroit : dans un donjon, il fait toujours calme (demande de Luc, 28 decembre 2026). */
    public static boolean lit(ServerLevel level, BlockPos pos) {
        return lit(level) || fr.luc.therift.dimension.dungeon.DungeonRules.holds(level, pos);
    }

    /** Ticks jusqu'au prochain changement de phase (au moins 1). */
    public static int untilChange(Level level) {
        long t = Math.floorMod(time(level), PERIOD);
        long next = t < PERIOD - DARK ? PERIOD - DARK : PERIOD;
        return (int) Math.max(1, next - t);
    }

    /** Recale le bloc sur la phase et programme le prochain changement. */
    public static void sync(BlockState state, ServerLevel level, BlockPos pos) {
        boolean lit = lit(level, pos);
        if (state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, state.getBlock(), Math.min(untilChange(level), RESYNC));
    }
}
