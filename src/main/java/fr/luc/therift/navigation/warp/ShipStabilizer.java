package fr.luc.therift.navigation.warp;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import fr.luc.therift.navigation.jump.JumpService;
import net.minecraft.server.level.ServerLevel;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Remet un vaisseau a plat (cap garde, tangage et roulis annules) en pilotant sa vitesse angulaire : pendant
 * l'aspiration de la faille, puis quelques secondes apres la sortie. Sans cela, la trainee d'une plateforme tiree a
 * 10 blocs/s la fait basculer et elle ressort de la faille sur la tranche (bug vu en jeu par Luc).
 */
public final class ShipStabilizer {

    /** Vitesse de correction : fraction de l'ecart corrigee par seconde. */
    private static final double GAIN = 5.0;
    /** Vitesse angulaire de correction maximale (rad/s). */
    private static final double MAX_SPIN = 1.5;
    /** Duree de la stabilisation apres la sortie de la faille (ticks). */
    public static final int AFTER_JUMP_TICKS = 100;

    private ShipStabilizer() {
    }

    /** Orientation a plat qui garde le cap : seule la rotation autour de la verticale est conservee. */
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

    /** Vitesse angulaire (repere du monde, rad/s) qui ramene {@code orientation} vers la position a plat. */
    public static Vector3d correction(Quaterniondc orientation) {
        return correction(orientation, levelTarget(orientation));
    }

    /** Vitesse angulaire (rad/s) qui ramene {@code orientation} vers {@code target}. */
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
     * Un tick de stabilisation : la vitesse angulaire rejoint la correction (le reste du mouvement est garde).
     * @param blend part de la correction appliquee ce tick (0 a 1)
     */
    public static void step(ServerLevel level, ServerSubLevel ship, double blend) {
        step(level, ship, blend, null);
    }

    /**
     * Un tick de stabilisation vers une orientation donnee.
     * @param blend part de la correction appliquee ce tick (0 a 1)
     * @param heading orientation a plat a tenir (cap verrouille), ou null pour garder le cap du moment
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

    /** Un tick d'immobilisation : vitesse lineaire imposee (rappel vers un point), a plat. */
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

    /** Stabilise le vaisseau pendant {@code ticks} ticks en gardant le cap du moment. */
    public static void hold(ServerLevel level, UUID shipId, int ticks) {
        hold(level, shipId, ticks, null);
    }

    /**
     * Stabilise le vaisseau pendant {@code ticks} ticks (apres la sortie d'une faille).
     * @param heading orientation a plat a tenir (cap verrouille), ou null pour garder le cap du moment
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
