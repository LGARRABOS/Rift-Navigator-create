package fr.luc.therift.dimension.client;

/** Phase d'un pas suivant la distance horizontale, independante du nombre d'images par seconde. */
final class DistanceWalkCycle {
    private boolean initialized, wasWalking;
    private double lastX, lastZ, phase;
    private float lastAge;

    double update(double x, double z, float age, boolean walking, double blocksPerCycle) {
        if (!(blocksPerCycle > 0) || !Double.isFinite(blocksPerCycle)) {
            throw new IllegalArgumentException("Distance par cycle invalide");
        }
        if (initialized) {
            final double distance = Math.hypot(x - lastX, z - lastZ);
            // Un bond, une teleportation ou une longue absence du rendu ne constitue pas un pas au sol.
            if (walking && wasWalking && age >= lastAge && age - lastAge <= 10 && distance <= 4) {
                phase = (phase + distance / blocksPerCycle) % 1;
            }
        }
        initialized = true;
        wasWalking = walking;
        lastX = x;
        lastZ = z;
        lastAge = age;
        return phase;
    }
}
