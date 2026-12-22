package fr.luc.therift.navigation.jump;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.navigation.warp.DeferredRiderMoves;
import fr.luc.therift.navigation.warp.ShipStabilizer;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Sortie de la faille d'arrivee quand des joueurs sont a bord (demande de Luc, 19 decembre 2026) : pendant le vortex
 * ({@link Passage}), le vaisseau attend immobile et a plat dans la faille d'arrivee ; a la fin du vortex il en sort
 * le long de sa normale. Sans cela il filait avec son elan pendant le vortex, et le joueur ne le voyait jamais sortir.
 */
public final class ArrivalHold {

    /** Ticks de poussee a la sortie, pour que le vaisseau degage la faille. */
    private static final int PUSH_TICKS = 20;

    private ArrivalHold() {
    }

    /**
     * @param holdTicks duree d'attente (celle du vortex)
     * @param exit      vitesse de sortie (blocs/s), ou vecteur nul pour rester sur place
     * @param onRelease appele a la sortie (approche d'une ancre connecteur), ou null
     */
    public static void start(ServerLevel level, UUID shipId, int holdTicks, Vector3dc exit, @Nullable Runnable onRelease) {
        step(level, shipId, holdTicks, PUSH_TICKS, new Vector3d(exit), onRelease);
    }

    private static void step(ServerLevel level, UUID shipId, int hold, int push, Vector3d exit,
                             @Nullable Runnable onRelease) {
        final ServerSubLevel ship = JumpService.findShip(level, shipId);
        if (ship == null) {
            if (hold > 0) {
                // Vaisseau pas encore retrouve (changement de monde en cours) : on reessaie au tick suivant.
                DeferredRiderMoves.later(1, () -> step(level, shipId, hold - 1, push, exit, onRelease));
            } else if (onRelease != null) {
                onRelease.run();
            }
            return;
        }
        if (hold > 0) {
            ShipStabilizer.holdStill(level, ship, new Vector3d());
            DeferredRiderMoves.later(1, () -> step(level, shipId, hold - 1, push, exit, onRelease));
            return;
        }
        if (onRelease != null) {
            onRelease.run();
        }
        if (push > 0 && exit.lengthSquared() > 1.0e-6) {
            ShipStabilizer.holdStill(level, ship, exit);
            if (push == 1) {
                // La remise a plat lancee au saut s'est usee pendant l'attente : sans celle-ci, la trainee fait basculer
                // le vaisseau pendant qu'il freine, et il s'immobilise penche (14 degres vus avec un joueur a bord).
                ShipStabilizer.hold(level, shipId, ShipStabilizer.AFTER_JUMP_TICKS,
                        ShipStabilizer.levelTarget(ship.logicalPose().orientation()));
                return;
            }
            DeferredRiderMoves.later(1, () -> step(level, shipId, 0, push - 1, exit, null));
        }
    }
}
