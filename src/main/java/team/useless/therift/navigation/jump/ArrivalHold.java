package team.useless.therift.navigation.jump;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.navigation.warp.DeferredRiderMoves;
import team.useless.therift.navigation.warp.ShipStabilizer;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Leaving the arrival rift when players are aboard (asked by the team, 19 December 2026): during the vortex ({@link
 * Passage}), the ship waits still and level in the arrival rift; at the end of the vortex it comes out along its
 * normal. Without this it sped off with its momentum during the vortex, and the player never saw it come out.
 */
public final class ArrivalHold {

    /** Ticks of push on the way out, so that the ship clears the rift. */
    private static final int PUSH_TICKS = 20;

    private ArrivalHold() {
    }

    /**
     * @param holdTicks length of the wait (that of the vortex)
     * @param exit      exit speed (blocks/s), or zero vector to stay in place
     * @param onRelease called on leaving (approach of a connector anchor), or null
     */
    public static void start(ServerLevel level, UUID shipId, int holdTicks, Vector3dc exit, @Nullable Runnable onRelease) {
        step(level, shipId, holdTicks, PUSH_TICKS, new Vector3d(exit), onRelease);
    }

    private static void step(ServerLevel level, UUID shipId, int hold, int push, Vector3d exit,
                             @Nullable Runnable onRelease) {
        final ServerSubLevel ship = JumpService.findShip(level, shipId);
        if (ship == null) {
            if (hold > 0) {
                // Ship not found again yet (world change in progress): we try again at the next tick.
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
                // The levelling started at the jump has worn off during the wait: without this one, the drag tips the
                // ship while it brakes, and it stops tilted (14 degrees seen with a player aboard).
                ShipStabilizer.hold(level, shipId, ShipStabilizer.AFTER_JUMP_TICKS,
                        ShipStabilizer.levelTarget(ship.logicalPose().orientation()));
                return;
            }
            DeferredRiderMoves.later(1, () -> step(level, shipId, 0, push - 1, exit, null));
        }
    }
}
