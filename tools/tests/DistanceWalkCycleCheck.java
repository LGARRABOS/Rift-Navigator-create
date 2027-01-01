package team.useless.therift.dimension.client;

/** Standalone regression check: no Minecraft process or test framework required. */
public final class DistanceWalkCycleCheck {
    private static final double STRIDE = 10.5 / .66 / 16;

    private static void close(double actual, double expected) {
        if (Math.abs(actual - expected) > 1e-9) {
            throw new AssertionError(actual + " != " + expected);
        }
    }

    private static double travel(int fps) {
        final var cycle = new DistanceWalkCycle();
        double phase = 0;
        for (int i = 0; i <= 2 * fps; i++) {
            phase = cycle.update(.2 * i / fps, 0, 20f * i / fps, true, STRIDE);
            // A second render pass at exactly the same position must not add another step.
            close(cycle.update(.2 * i / fps, 0, 20f * i / fps, true, STRIDE), phase);
        }
        return phase;
    }

    public static void main(String[] args) {
        close(travel(20), .4 / STRIDE);
        close(travel(144), travel(20));

        var cycle = new DistanceWalkCycle();
        cycle.update(0, 0, 0, true, STRIDE);
        double phase = cycle.update(.1, 0, 1, true, STRIDE);
        close(cycle.update(.1, 0, 2, true, STRIDE), phase); // stopped
        close(cycle.update(20, 0, 3, true, STRIDE), phase); // teleport
        close(cycle.update(21, 0, 4, false, STRIDE), phase); // airborne
        close(cycle.update(22, 0, 5, true, STRIDE), phase); // landing
        close(cycle.update(22.1, 0, 6, true, STRIDE), phase + .1 / STRIDE);

        cycle = new DistanceWalkCycle();
        cycle.update(0, 0, 0, true, STRIDE);
        close(cycle.update(STRIDE, 0, 1, true, STRIDE), 0); // one complete cycle
        close(cycle.update(STRIDE, STRIDE / 2, 2, true, STRIDE), .5); // a turn

        cycle = new DistanceWalkCycle();
        cycle.update(0, 0, 0, true, STRIDE / 2);
        close(cycle.update(STRIDE / 4, 0, 1, true, STRIDE / 2), .5); // smaller model
        cycle = new DistanceWalkCycle();
        cycle.update(0, 0, 0, true, STRIDE);
        close(cycle.update(STRIDE / 4, 0, 1, true, STRIDE), .25);
        double runStride = 12 / .36 / 16;
        close(cycle.update(STRIDE / 4, 0, 1, true, runStride), .25); // gait change must not reset phase
        close(cycle.update(STRIDE / 4 + runStride / 2, 0, 2, true, runStride), .75);
        System.out.println("DistanceWalkCycle OK: distance, FPS, repeated renders, stop, teleport, landing, turn, scale.");
    }
}
