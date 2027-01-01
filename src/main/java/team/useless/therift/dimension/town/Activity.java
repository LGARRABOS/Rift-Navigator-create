package team.useless.therift.dimension.town;

import team.useless.therift.dimension.content.RiftPulse;

import java.util.Locale;

/**
 * What a resident is doing at the moment. Their day follows the pulse: 10 min of calm, then 3 min of dark phase when they sleep.
 */
public enum Activity {
    SLEEP, EAT, WORK, FREE, DEFEND, SHELTER, REST;

    /** Start of each part of the day, in ticks since the calm returned. */
    private static final int WORKS = 1200, LUNCH = 5400, AGAIN = 6600, LEISURE = 9600, BED = RiftPulse.PERIOD - RiftPulse.DARK - 300;
    /** Ticks of work per cycle. */
    public static final int WORKED = LUNCH - WORKS + LEISURE - AGAIN;

    /** At this time of the cycle, without danger or wound. */
    public static Activity at(long phase) {
        return phase < WORKS ? EAT : phase < LUNCH ? WORK : phase < AGAIN ? EAT : phase < LEISURE ? WORK : phase < BED ? FREE : SLEEP;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
