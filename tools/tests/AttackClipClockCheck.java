package team.useless.therift.dimension.client;

public final class AttackClipClockCheck {
    private static void equal(float value, float expected) {
        if (value != expected) throw new AssertionError(value + " != " + expected);
    }

    public static void main(String[] args) {
        var clock = new AttackClipClock();
        equal(clock.update(0, 0, 12), -1);
        equal(clock.update(1, .1f, 12), 0);
        equal(clock.update(1, .1f, 12), 0); // repeated render
        equal(clock.update(2, .3f, 12), 1);
        equal(clock.update(6, 0, 12), 5); // swing ended, clip continues
        equal(clock.update(12, 0, 12), 11);
        equal(clock.update(13, 0, 12), -1);
        equal(clock.update(20, .1f, 12), 0); // next attack
        equal(clock.update(21, .8f, 12), 1);
        equal(clock.update(22, .1f, 12), 0); // wrapped swing
        equal(clock.update(0, 0, 12), -1); // new timeline
        equal(clock.update(1, .1f, 18), 0);
        equal(clock.update(18, 0, 18), 17); // full 0.9-second rearing attack
        equal(clock.update(19, 0, 18), -1);
        System.out.println("AttackClipClock OK: trigger, duration, recovery, repeated renders, next swing, timeline reset.");
    }
}
