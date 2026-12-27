package fr.luc.therift.dimension.entity;

/** Portee de la patte/morsure, devant le corps ; le serveur controle aussi hauteur et visibilite. */
final class ProwlerStrike {
    private static final double REACH = 2.7;
    private static final double HALF_ANGLE_COS = 0.5; // eventail de 120 degres

    static boolean contains(double dx, double dz, double targetRadius, float yaw) {
        double distance = Math.hypot(dx, dz);
        double radius = Math.max(0, Math.min(targetRadius, 0.6));
        if (distance > REACH + radius) return false;
        if (distance < 1.0e-6) return true;
        double angle = Math.toRadians(yaw);
        double forward = -Math.sin(angle) * dx + Math.cos(angle) * dz;
        return forward >= HALF_ANGLE_COS * distance - radius;
    }

    private ProwlerStrike() { }
}
