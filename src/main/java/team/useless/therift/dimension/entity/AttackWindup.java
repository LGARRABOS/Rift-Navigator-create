package team.useless.therift.dimension.entity;

import java.util.function.BooleanSupplier;

/** A delayed strike, followed by its recovery; a single impact per attack. */
final class AttackWindup {
    enum Step { IDLE, WINDUP, ACTIVE, IMPACT, MISSED, RECOVERY, FINISHED }

    private final int impactTick, duration, contactTicks;
    private int elapsed = -1;
    private boolean struck;

    AttackWindup(int impactTick, int duration) {
        this(impactTick, duration, 1);
    }

    AttackWindup(int impactTick, int duration, int contactTicks) {
        if (impactTick <= 0 || contactTicks <= 0 || impactTick + contactTicks > duration) {
            throw new IllegalArgumentException("L'impact doit preceder la fin de l'attaque");
        }
        this.impactTick = impactTick;
        this.duration = duration;
        this.contactTicks = contactTicks;
    }

    boolean active() {
        return elapsed >= 0;
    }

    boolean start() {
        if (active()) return false;
        elapsed = 0;
        struck = false;
        return true;
    }

    int elapsedTicks() {
        return elapsed;
    }

    Step tick(BooleanSupplier canHit) {
        if (!active()) return Step.IDLE;
        elapsed++;
        if (!struck && elapsed >= impactTick && elapsed < impactTick + contactTicks) {
            if (canHit.getAsBoolean()) {
                struck = true;
                return Step.IMPACT;
            }
            return elapsed == impactTick + contactTicks - 1 ? Step.MISSED : Step.ACTIVE;
        }
        if (elapsed >= duration) {
            cancel();
            return Step.FINISHED;
        }
        return elapsed < impactTick ? Step.WINDUP : Step.RECOVERY;
    }

    void cancel() {
        elapsed = -1;
    }
}
