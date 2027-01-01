package team.useless.therift.dimension.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;

/**
 * Relief of the reefs (the team's decisions of 27 December 2026): a former seabed torn from its world. An undulating plain, dry beds, and seas of rift
 * water whose surface is flat and whose edge is always higher than the water. One large sea is guaranteed; the number, size, shape and place of
 * the others are drawn at random for each island (asked by the team, same day). Everything is a function of (x, z) and the seed: each chunk computes
 * its share without reading its neighbours. Formulas taken from the model {@code blockbench/biomes/proposition_recifs/outil/relief.js}.
 */
public final class ReefTerrain {
    /** Share of the islands by number of seas besides the large one: 0, 1, 2... up to 7. */
    private static final double[] MORE_SEAS = {0.1, 0.15, 0.2, 0.2, 0.14, 0.1, 0.07, 0.04};
    /** Share of the islands where a sea overflows towards the void, and maximum length of the stream. */
    private static final double SPILL = 0.7;
    private static final int SPILL_LENGTH = 190;
    /** Place kept for the reef dungeon: no sea in it. */
    private static final double[] DUNGEON = {-215, 215, 140};

    /** Beyond this value of {@code t}, the ground is placed to the exact block (see {@link ReefSea}). */
    public static final double EXACT = -0.5, BLEND = -0.75;

    /**
     * A column. {@code t}: 1 in the middle of a sea, 0 on the shore, negative on land. {@code ground}: last solid block.
     * {@code water}: water level (last water block), or {@link #DRY}. {@code channel}: 0 to 1 in a dry bed. {@code
     * stream}: distance to the overflow stream (99 far away).
     */
    public record Column(double v, double t, double height, int ground, int water, double channel, double depth, double stream) {
        public boolean wet() {
            return water != DRY;
        }

        /** Shore or dry bed: sand, no moss. */
        public boolean sandy() {
            return t > -0.27 || channel > 0.35;
        }
    }

    public static final int DRY = Integer.MIN_VALUE;

    private record Sea(double x, double z, double radius, int level, double depth, int salt, int group) {
    }

    /** Successive draws specific to an island. */
    private static final class Draw {
        private final GiantIslands.Island island;
        private int next = 40;

        Draw(GiantIslands.Island island) {
            this.island = island;
        }

        double next() {
            return island.phase(next++) / (Math.PI * 2);
        }

        double between(double a, double b) {
            return a + (b - a) * next();
        }
    }

    private record Layout(GiantIslands.Island island, long worldSeed, List<Sea> seas, double dungeonX, double dungeonZ, double dungeonR,
                          double[][] stream, int streamLevel, double minX, double minZ, double maxX, double maxZ) {
    }

    private static volatile Layout[] layouts = new Layout[0];

    private ReefTerrain() {
    }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }

    private static double noise(double x, double z, double scale, long salt) {
        return GiantTerrain.noise(x, z, scale, salt);
    }

    private static Layout layout(GiantIslands.Island island) {
        for (Layout l : layouts) {
            if (l.island.seed() == island.seed() && l.worldSeed == RiftSeed.value()) {
                return l;
            }
        }
        final Layout made = make(island);
        final Layout[] old = layouts;
        final int keep = Math.min(old.length, 7);
        final Layout[] next = new Layout[keep + 1];
        next[0] = made;
        System.arraycopy(old, 0, next, 1, keep);
        layouts = next;
        return made;
    }

    /** Middle of the temple site, world (x, z) ({@code dimension/reef/ReefSite}). */
    public static double[] temple(GiantIslands.Island island) {
        final double turn = island.phase(31), c = Math.cos(turn), s = Math.sin(turn), k = island.radius() / 400.0;
        return new double[]{island.x() + (DUNGEON[0] * c - DUNGEON[1] * s) * k, island.z() + (DUNGEON[0] * s + DUNGEON[1] * c) * k};
    }

    private static Layout make(GiantIslands.Island island) {
        final double[] temple = temple(island);
        final double k = island.radius() / 400.0, dungeonX = temple[0], dungeonZ = temple[1];
        final Draw draw = new Draw(island);
        final List<Sea> seas = new ArrayList<>();
        // the large one: far enough from the coast and the temple to keep its size
        Sea great = null;
        double most = -9;
        final double size = draw.between(112, 158) * k;
        for (int i = 0; i < 40; i++) {
            final double angle = draw.between(0, Math.PI * 2), d = 190 * k * Math.sqrt(draw.next());
            final double x = island.x() + Math.cos(angle) * d, z = island.z() + Math.sin(angle) * d;
            final double room = Math.min(room(island, x, z, size), Math.hypot(x - dungeonX, z - dungeonZ) - DUNGEON[2] - 0.8 * size);
            // beyond what is needed, all places are equal: chance chooses
            final double score = Math.min(room, 12) + 6 * draw.next();
            if (score > most) {
                most = score;
                great = new Sea(x, z, size, 95 + (int) (draw.next() * 4), draw.between(20, 28), 1, 1);
            }
        }
        seas.add(great);
        // one or two lobes at the same level: bays, straits, elongated seas
        final int lobes = draw.next() < 0.45 ? 0 : draw.next() < 0.6 ? 1 : 2;
        for (int i = 0; i < lobes; i++) {
            final double angle = draw.between(0, Math.PI * 2), radius = size * draw.between(0.4, 0.75), d = size * 0.75 + radius * 0.55;
            final double x = great.x + Math.cos(angle) * d, z = great.z + Math.sin(angle) * d;
            if (island.value(x, z) > 0.16) {
                seas.add(new Sea(x, z, radius, great.level, great.depth, 1, 1));
            }
        }
        double pick = draw.next();
        int more = 0;
        while (more < MORE_SEAS.length - 1 && pick >= MORE_SEAS[more]) {
            pick -= MORE_SEAS[more++];
        }
        for (int n = 0; n < more; n++) {
            double radius = (24 + 72 * Math.pow(draw.next(), 1.15)) * k;
            for (int i = 0; i < 30; i++) {
                final double angle = draw.between(0, Math.PI * 2), d = 330 * k * Math.sqrt(draw.next());
                final double x = island.x() + Math.cos(angle) * d, z = island.z() + Math.sin(angle) * d;
                boolean free = room(island, x, z, radius) > 0 && Math.hypot(x - dungeonX, z - dungeonZ) > DUNGEON[2] + 0.8 * radius;
                for (Sea o : seas) {
                    free &= Math.hypot(x - o.x, z - o.z) > (radius + o.radius) * 1.15 + 14;
                }
                if (free) {
                    seas.add(new Sea(x, z, radius, 95 + (int) (draw.next() * 8), Math.min(24, 5 + radius * draw.between(0.12, 0.2)), n + 2, n + 2));
                    break;
                }
                radius = Math.max(22 * k, radius * 0.96); // no more room: it shrinks
            }
        }
        final Layout dry = new Layout(island, RiftSeed.value(), List.copyOf(seas), dungeonX, dungeonZ, DUNGEON[2], new double[0][], 0, 0, 0, 0, 0);
        // stream: from the shore to the edge of the island, the shortest; on some islands only
        Sea sea = great;
        double[][] best = new double[0][];
        if (draw.next() < SPILL) {
            for (Sea from : seas) {
                for (int a = 0; a < 16; a++) {
                    final double[][] path = path(dry, from, a * Math.PI / 8);
                    if (path.length > 12 && path.length < SPILL_LENGTH && (best.length == 0 || path.length < best.length)) {
                        best = path;
                        sea = from;
                    }
                }
            }
        }
        double minX = 1e9, minZ = 1e9, maxX = -1e9, maxZ = -1e9;
        for (double[] p : best) {
            minX = Math.min(minX, p[0]);
            minZ = Math.min(minZ, p[1]);
            maxX = Math.max(maxX, p[0]);
            maxZ = Math.max(maxZ, p[1]);
        }
        return new Layout(island, dry.worldSeed, dry.seas, dry.dungeonX, dry.dungeonZ, dry.dungeonR, best, sea.level, minX - 10, minZ - 10,
                maxX + 10, maxZ + 10);
    }

    /** Margin between this circle and the coast, in blocks roughly. */
    private static double room(GiantIslands.Island island, double x, double z, double radius) {
        double least = 1;
        for (int a = 0; a < 12; a++) {
            least = Math.min(least, island.value(x + Math.cos(a * Math.PI / 6) * radius * 0.9, z + Math.sin(a * Math.PI / 6) * radius * 0.9));
        }
        return (least - 0.1) * island.radius();
    }

    /** Course of the stream in this direction, empty if it crosses another sea or the temple site. */
    private static double[][] path(Layout l, Sea sea, double angle) {
        final List<double[]> points = new ArrayList<>();
        final double c = Math.cos(angle), s = Math.sin(angle);
        for (int r = 0; r < 400; r++) {
            final double w = 3 * Math.sin(r / 9.0), x = sea.x + c * r - s * w, z = sea.z + s * r + c * w;
            if (l.island.value(x, z) <= -0.012) {
                return points.toArray(new double[0][]);
            }
            final double t = seaValue(l, x, z);
            if (t < 0.02 || !points.isEmpty()) {
                if (points.size() > 25 && t > -0.2 || Math.hypot(x - l.dungeonX, z - l.dungeonZ) < l.dungeonR) {
                    return new double[0][];
                }
                points.add(new double[]{x, z});
            }
        }
        return new double[0][];
    }

    /** Value {@code t}: see {@link Column}. */
    private static double seaValue(Layout l, double ox, double oz) {
        return sea(l, ox, oz, null);
    }

    private static double sea(Layout l, double ox, double oz, Sea[] which) {
        final double x = ox + 13 * noise(ox, oz, 37, 175), z = oz + 13 * noise(ox + 500, oz, 37, 176);
        double best = -9, other = -9;
        int group = 0;
        for (Sea s : l.seas) {
            final double d = Math.hypot(x - s.x, z - s.z) / s.radius;
            if (1 - d + 0.44 <= other) {
                continue;
            }
            final double t = 1 - d + 0.34 * noise(x, z, 58, 170 + s.salt) + 0.1 * noise(x, z, 19, 180 + s.salt);
            if (t <= best) {
                other = s.group == group ? other : Math.max(other, t);
            } else {
                other = s.group == group ? other : best;
                best = t;
                group = s.group;
                if (which != null) {
                    which[0] = s;
                }
            }
        }
        // two seas at different levels stay separated by a spit of sand
        best = Math.min(best, (best - other) * 1.5 - 0.06);
        best = Math.min(best, (l.island.value(ox, oz) - 0.09) * 7);
        return Math.min(best, (Math.hypot(ox - l.dungeonX, oz - l.dungeonZ) - l.dungeonR) / 30);
    }

    /** Value {@code t} of the nearest sea, -9 outside a reef island. */
    public static double sea(int x, int z) {
        final GiantIslands.Island island = GiantIslands.nearest(x, z);
        return island == null || island.kind() != GiantIslands.Kind.REEFS || island.value(x, z) <= 0 ? -9 : seaValue(layout(island), x, z);
    }

    /** The column (x, z), or null outside a reef island. */
    public static Column at(int x, int z) {
        final GiantIslands.Island island = GiantIslands.nearest(x, z);
        if (island == null || island.kind() != GiantIslands.Kind.REEFS) {
            return null;
        }
        return island.value(x, z) <= -0.02 ? null : column(island, x, z);
    }

    static Column column(GiantIslands.Island island, int x, int z) {
        final Layout l = layout(island);
        final Sea[] which = new Sea[]{l.seas.get(0)};
        final double t = sea(l, x, z, which);
        final Sea s = which[0];
        double h = 103 + 9 * noise(x, z, 170, 160) + 3.5 * noise(x, z, 52, 161)
                + 0.9 * Math.sin((x * 0.55 + z * 0.83 + 9 * noise(x, z, 40, 162)) / 3.6);
        // dry beds: old currents
        final double c = Math.abs(noise(x, z, 125, 163));
        double channel = c < 0.085 ? smooth(1 - c / 0.085) * smooth((-t - 0.42) / 0.25) : 0;
        h -= 9 * channel;
        int water = DRY;
        double depth = 0;
        if (t >= 0) {
            depth = Math.max(0.6, Math.min(3, t * 34) + (s.depth - 3) * smooth((t - 0.16) / 0.5)
                    + 3 * noise(x, z, 24, 164) * smooth((t - 0.2) * 3));
            h = s.level + 1 - Math.max(1, depth) - 0.5;
            water = s.level;
        } else {
            // shore: the ground rises above the water all the way round
            final double w = smooth(1 + t / 0.55);
            h = h * (1 - w) + (s.level + 1.6 + 5 * Math.min(0.5, -t)) * w;
            if (t > -0.3) {
                h = Math.max(h, s.level + 1.05);
            }
        }
        double near = 99;
        if (t < 0.03 && l.stream.length > 0 && x > l.minX && x < l.maxX && z > l.minZ && z < l.maxZ) {
            int at = 0;
            for (int i = 0; i < l.stream.length; i++) {
                final double d = Math.hypot(l.stream[i][0] - x, l.stream[i][1] - z);
                if (d < near) {
                    near = d;
                    at = i;
                }
            }
            if (near < 9) {
                final int level = l.streamLevel - (int) Math.floor(Math.max(0, at / (double) l.stream.length - 0.12) * 7);
                if (near < 2.7) {
                    h = level - 0.5;
                    water = level;
                } else if (near < 5) {
                    h = Mth.clamp(h, level + 1.01, level + 2.01);
                } else {
                    h = level + 2 + (h - level - 2) * (near - 5) / 4;
                    h = Math.max(h, level + 1.01);
                }
            } else {
                near = 99;
            }
        }
        if (t < 0 && near > 9) {
            // the dungeon: plateau, and a hill behind its gardens
            final double land = Mth.lerp(smooth((-t - 0.05) / 0.25), h, team.useless.therift.dimension.reef.ReefSite.land(island, x, z, h));
            channel *= 1 - Mth.clamp(Math.abs(land - h) / 3, 0, 1); // no dry bed climbs the hill
            h = land;
        }
        final int ground = (int) Math.floor(h);
        return new Column(island.value(x, z), t, h, ground, water, channel, depth, near);
    }

    /** Tree of the 7-block cell (i, j) at this spot: in groves (density of the first version, the team's choice), never on sand. */
    static boolean tree(Column c, int i, int j, int x, int z) {
        return c.v > 0.03 && c.t < -0.3 && c.channel < 0.2 && c.stream > 9
                && GiantTerrain.hash(i, j, 220) < Mth.clamp(0.14 + 0.26 * noise(x, z, 75, 260), 0.02, 0.36);
    }

    /** Fallen tree of the 19-block cell (i, j): in the same groves as the standing trees, rare elsewhere. */
    static boolean fallenTree(Column c, int i, int j, int x, int z) {
        return c.v > 0.05 && c.t < -0.3 && c.channel < 0.2 && c.stream > 12
                && GiantTerrain.hash(i, j, 270) < Mth.clamp(0.34 + 0.5 * noise(x, z, 75, 260), 0.08, 0.75);
    }
}
