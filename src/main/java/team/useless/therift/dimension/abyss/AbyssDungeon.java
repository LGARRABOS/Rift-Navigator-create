package team.useless.therift.dimension.abyss;

import java.lang.ref.SoftReference;

/**
 * Abyss dungeon, structure only (30 December 2026): no monster, no puzzle, no boss. <b>It is not generated in any world</b> (the team's
 * choice): only the test server's workshop calls {@link #plan}.
 */
public final class AbyssDungeon {
    private static SoftReference<AbyssPlan> last = new SoftReference<>(null);
    private static long lastSeed;
    private static int lastRock;

    private AbyssDungeon() {
    }

    /**
     * Blocks of rock kept behind each wall; 0 = all the rock of the island (11 million blocks). Fewer blocks to place and keep in memory
     * if the workshop needs it.
     */
    public static volatile int rock = Integer.getInteger("therift.abyssRock", 0);

    /** A few seconds of computation: call it off the server thread. Keeps the last plan in memory. */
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
