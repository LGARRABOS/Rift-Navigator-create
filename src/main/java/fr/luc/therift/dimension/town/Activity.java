package fr.luc.therift.dimension.town;

import fr.luc.therift.dimension.content.RiftPulse;

import java.util.Locale;

/** Ce que fait un habitant en ce moment. Sa journee suit la pulsation : 10 min de calme, puis 3 min de phase sombre ou il dort. */
public enum Activity {
    SLEEP, EAT, WORK, FREE, DEFEND, SHELTER, REST;

    /** Debut de chaque partie de la journee, en ticks depuis le retour du calme. */
    private static final int WORKS = 1200, LUNCH = 5400, AGAIN = 6600, LEISURE = 9600, BED = RiftPulse.PERIOD - RiftPulse.DARK - 300;
    /** Ticks de travail par cycle. */
    public static final int WORKED = LUNCH - WORKS + LEISURE - AGAIN;

    /** A cette heure du cycle, sans danger ni blessure. */
    public static Activity at(long phase) {
        return phase < WORKS ? EAT : phase < LUNCH ? WORK : phase < AGAIN ? EAT : phase < LEISURE ? WORK : phase < BED ? FREE : SLEEP;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
