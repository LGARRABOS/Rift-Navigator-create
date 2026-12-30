package fr.luc.therift.dimension.abyss;

import java.lang.ref.SoftReference;

/**
 * Donjon de l'abime, bati seulement (30 decembre 2026) : ni monstre, ni enigme, ni boss. <b>Il n'est genere dans aucun monde</b> (choix de
 * Luc) : seul l'atelier du serveur de test appelle {@link #plan}.
 */
public final class AbyssDungeon {
    private static SoftReference<AbyssPlan> last = new SoftReference<>(null);
    private static long lastSeed;
    private static int lastRock;

    private AbyssDungeon() {
    }

    /**
     * Blocs de roche gardes derriere chaque paroi ; 0 = toute la roche de l'ile (11 millions de blocs). Moins de blocs a poser et a garder
     * en memoire si l'atelier en a besoin.
     */
    public static volatile int rock = Integer.getInteger("therift.abyssRock", 0);

    /** Quelques secondes de calcul : a appeler hors du fil du serveur. Garde le dernier plan en memoire. */
    public static synchronized AbyssPlan plan(long seed) {
        AbyssPlan plan = last.get();
        if (plan == null || lastSeed != seed || lastRock != rock) {
            plan = new AbyssPlan(seed);
            if (rock > 0) {
                plan.hollow(rock);
            }
            lastRock = rock;
            last = new SoftReference<>(plan);
            lastSeed = seed;
        }
        return plan;
    }
}
