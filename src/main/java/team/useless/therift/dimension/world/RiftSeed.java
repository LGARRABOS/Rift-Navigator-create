package team.useless.therift.dimension.world;

/**
 * World seed for the custom generation of The Rift (asked by the team on 22 December 2026: the place of the giant islands
 * and their relief must depend on the seed, like the rest of the world). Recorded when the server starts, before the
 * worlds are created ({@code ServerAboutToStartEvent}), and mixed to serve as salt for the hashes of {@link
 * GiantIslands} and {@link GiantTerrain}. The crash island stays at the centre whatever the seed.
 */
public final class RiftSeed {
    private static volatile long value;

    private RiftSeed() {
    }

    /** Mixed seed (0 before the first start of a server). */
    public static long value() {
        return value;
    }

    public static void set(long worldSeed) {
        long h = worldSeed * 0x9E3779B97F4A7C15L;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        value = h;
    }
}
