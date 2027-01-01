package team.useless.therift.dimension.client;

/** Phase of a step following the horizontal distance, independent of the frame rate. */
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
            // A leap, a teleport or a long absence from rendering is not a step on the ground.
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
