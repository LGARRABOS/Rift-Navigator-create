package team.useless.therift.navigation.warp;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.server.level.ServerLevel;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Levels a ship (heading kept, pitch and roll cancelled) by driving its angular speed: during the pull of the rift,
 * then for a few seconds after coming out. Without this, the drag of a platform pulled at 10 blocks/s tips it over and
 * it comes out of the rift on its edge (bug seen in game by the team).
 */
public final class ShipStabilizer {

    /** Correction speed: fraction of the deviation corrected per second. */
    private static final double GAIN = 5.0;
    /** Maximum angular correction speed (rad/s). */
    private static final double MAX_SPIN = 1.5;
    /** Duration of the stabilisation after leaving the rift (ticks). */
    public static final int AFTER_JUMP_TICKS = 100;

    private ShipStabilizer() {
    }

    /** Level orientation that keeps the heading: only the rotation around the vertical is kept. */
    public static Quaterniond levelTarget(Quaterniondc orientation) {
        final Vector3d forward = orientation.transform(new Vector3d(1, 0, 0));
        if (forward.x * forward.x + forward.z * forward.z < 1.0e-4) {
            orientation.transform(forward.set(0, 0, 1));
            final double yaw = Math.atan2(forward.x, forward.z);
            return new Quaterniond().rotationY(yaw);
        }
        final double yaw = Math.atan2(-forward.z, forward.x);
        return new Quaterniond().rotationY(yaw);
    }

    /** Angular speed (world frame, rad/s) that brings {@code orientation} back to level. */
    public static Vector3d correction(Quaterniondc orientation) {
        return correction(orientation, levelTarget(orientation));
    }

    /** Angular speed (rad/s) that brings {@code orientation} to {@code target}. */
    public static Vector3d correction(Quaterniondc orientation, Quaterniondc target) {
        final Quaterniond error = new Quaterniond(target).mul(new Quaterniond(orientation).invert());
        if (error.w < 0) {
            error.set(-error.x, -error.y, -error.z, -error.w);
        }
        final double sin = Math.sqrt(error.x * error.x + error.y * error.y + error.z * error.z);
        if (sin < 1.0e-6) {
            return new Vector3d();
        }
        final double angle = 2.0 * Math.atan2(sin, error.w);
        final Vector3d spin = new Vector3d(error.x, error.y, error.z).div(sin).mul(angle * GAIN);
        if (spin.length() > MAX_SPIN) {
            spin.normalize(MAX_SPIN);
        }
        return spin;
    }

    /**
     * One tick of stabilisation: the angular speed joins the correction (the rest of the motion is kept).
     * @param blend share of the correction applied this tick (0 to 1)
     */
    public static void step(ServerLevel level, ServerSubLevel ship, double blend) {
        step(level, ship, blend, null);
    }

    /**
     * One tick of stabilisation towards a given orientation.
     * @param blend share of the correction applied this tick (0 to 1)
     * @param heading level orientation to hold (locked heading), or null to keep the current heading
     */
    public static void step(ServerLevel level, ServerSubLevel ship, double blend, @Nullable Quaterniondc heading) {
        final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
        if (system == null || ship.isRemoved()) {
            return;
        }
        final PhysicsPipeline pipeline = system.getPipeline();
        final Vector3d linear = pipeline.getLinearVelocity(ship, new Vector3d());
        final Vector3d angular = pipeline.getAngularVelocity(ship, new Vector3d());
        if (linear == null) {
            return;
        }
        final Quaterniondc orientation = ship.logicalPose().orientation();
        final Vector3d target = heading != null ? correction(orientation, heading) : correction(orientation);
        final Vector3d spin = angular == null ? target : angular.lerp(target, blend);
        pipeline.resetVelocity(ship);
        pipeline.addLinearAndAngularVelocity(ship, linear, spin);
        pipeline.wakeUp(ship);
    }

    /** One tick of immobilisation: linear speed imposed (pull back to a point), level. */
    public static void holdStill(ServerLevel level, ServerSubLevel ship, Vector3d linear) {
        final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
        if (system == null || ship.isRemoved()) {
            return;
        }
        final PhysicsPipeline pipeline = system.getPipeline();
        pipeline.resetVelocity(ship);
        pipeline.addLinearAndAngularVelocity(ship, linear, correction(ship.logicalPose().orientation()));
        pipeline.wakeUp(ship);
    }

    /** Stabilises the ship for {@code ticks} ticks, keeping the current heading. */
    public static void hold(ServerLevel level, UUID shipId, int ticks) {
        hold(level, shipId, ticks, null);
    }

    /**
     * Stabilises the ship for {@code ticks} ticks (after coming out of a rift).
     * @param heading level orientation to hold (locked heading), or null to keep the current heading
     */
    public static void hold(ServerLevel level, UUID shipId, int ticks, @Nullable Quaterniondc heading) {
        if (ticks <= 0) {
            return;
        }
        final ServerSubLevel ship = JumpService.findShip(level, shipId);
        if (ship == null) {
            return;
        }
        step(level, ship, 1.0, heading);
        DeferredRiderMoves.later(1, () -> hold(level, shipId, ticks - 1, heading));
    }
}
