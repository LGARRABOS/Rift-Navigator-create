package team.useless.therift.dimension.entity;

public final class AttackWindupCheck {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        final int impact = ProwlerGait.ATTACK_IMPACT_TICKS;
        final int duration = ProwlerGait.ATTACK_DURATION_TICKS;
        require(impact == 7 && duration == 10, "Blockbench marker should place impact at 0.35 / 0.50 seconds");
        var attack = new AttackWindup(impact, duration);
        require(attack.start(), "starts");
        require(!attack.start(), "no restart while attacking");
        int hits = 0;
        int[] checks = {0};
        for (int tick = 1; tick <= duration; tick++) {
            var step = attack.tick(() -> { checks[0]++; return true; });
            if (tick < impact) require(step == AttackWindup.Step.WINDUP, "no damage before marker");
            if (step == AttackWindup.Step.IMPACT) {
                require(tick == impact, "correct impact tick");
                hits++;
            }
            if (tick == duration) require(step == AttackWindup.Step.FINISHED, "recovery finishes with clip");
        }
        require(hits == 1 && checks[0] == 1, "one hit and one reach/visibility check");
        require(attack.tick(() -> true) == AttackWindup.Step.IDLE, "no repeated damage");

        attack.start();
        hits = 0;
        for (int tick = 1; tick <= duration; tick++) {
            final boolean inRange = tick != impact;
            var step = attack.tick(() -> inRange);
            if (tick == impact) require(step == AttackWindup.Step.MISSED, "escaped or occluded target misses");
            if (step == AttackWindup.Step.IMPACT) hits++;
        }
        require(hits == 0, "returning after impact does not cause a late hit");

        attack.start();
        for (int i = 0; i < impact - 1; i++) attack.tick(() -> true);
        attack.cancel();
        for (int i = 0; i <= duration; i++) {
            require(attack.tick(() -> { throw new AssertionError("cancelled target cannot be hit"); })
                    == AttackWindup.Step.IDLE, "target loss / goal stop cancels pending hit");
        }
        require(attack.start(), "can start again after cancellation");
        attack = new AttackWindup(impact, duration, 3);
        attack.start();
        hits = 0;
        checks[0] = 0;
        for (int tick = 1; tick <= duration; tick++) {
            final boolean entersDuringStrike = tick >= impact + 1;
            var step = attack.tick(() -> { checks[0]++; return entersDuringStrike; });
            if (tick < impact) require(step == AttackWindup.Step.WINDUP, "contact window never shortens windup");
            if (tick == impact) require(step == AttackWindup.Step.ACTIVE, "strike remains active after initial miss");
            if (step == AttackWindup.Step.IMPACT) {
                require(tick == impact + 1, "target can enter during strike");
                hits++;
            }
        }
        require(hits == 1 && checks[0] == 2, "window allows one hit, then stops checking");
        attack.start();
        hits = 0;
        checks[0] = 0;
        for (int tick = 1; tick <= duration; tick++) {
            final boolean tooLate = tick >= impact + 3;
            var step = attack.tick(() -> { checks[0]++; return tooLate; });
            if (tick == impact + 2) require(step == AttackWindup.Step.MISSED, "window ends after three ticks");
            if (step == AttackWindup.Step.IMPACT) hits++;
        }
        require(hits == 0 && checks[0] == 3, "no hit during recovery, including after occlusion");
        System.out.println("AttackWindup OK: delayed single hit, reach/visibility at impact, miss, recovery, cancellation.");
    }
}
