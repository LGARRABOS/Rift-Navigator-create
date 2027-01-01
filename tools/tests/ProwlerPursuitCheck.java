package team.useless.therift.dimension.entity;

public final class ProwlerPursuitCheck {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static double at(ProwlerPursuit pursuit, double distance) {
        return pursuit.update(distance * distance);
    }

    public static void main(String[] args) {
        var pursuit = new ProwlerPursuit();
        final double run = ProwlerGait.RUN_NAVIGATION_MULTIPLIER;
        require(ProwlerPursuit.DETECTION_RANGE == 64, "long-range detection");
        require(at(pursuit, 60) == 1, "walk from far away");
        require(at(pursuit, 25) == 1, "walk until entering original range");
        require(at(pursuit, 24) == run, "run at original 24-block boundary");
        require(at(pursuit, 0) == run, "continue running at melee range");
        require(at(pursuit, 24.1) == run, "no oscillation across entry boundary");
        require(at(pursuit, 28) == run, "retain run at outer boundary");
        require(at(pursuit, 28.1) == 1, "walk beyond outer boundary");
        require(at(pursuit, 27.9) == 1, "no oscillation across exit boundary");
        require(at(pursuit, 23.9) == run, "run when close again");
        pursuit.reset();
        require(at(pursuit, 26) == 1, "new pursuit starts with no stale run state");
        System.out.println("Prowler pursuit: OK");
    }
}
