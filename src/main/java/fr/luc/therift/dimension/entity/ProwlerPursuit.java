package fr.luc.therift.dimension.entity;

/** Approche lente de loin, course de pres ; marge pour stabiliser le changement d'allure. */
final class ProwlerPursuit {
    static final double DETECTION_RANGE = 64;
    private static final double RUN_RANGE = 24;
    private static final double WALK_AGAIN_RANGE = 28;

    private boolean running;

    double update(double distanceSquared) {
        if (distanceSquared <= RUN_RANGE * RUN_RANGE) {
            running = true;
        } else if (distanceSquared > WALK_AGAIN_RANGE * WALK_AGAIN_RANGE) {
            running = false;
        }
        return running ? ProwlerGait.RUN_NAVIGATION_MULTIPLIER : 1.0;
    }

    void reset() {
        running = false;
    }
}
