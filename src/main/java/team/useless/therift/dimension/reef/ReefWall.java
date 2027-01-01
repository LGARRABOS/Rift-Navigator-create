package team.useless.therift.dimension.reef;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Course of the reef rampart: a heavily rounded square around the site. Wherever it crosses land, it carries a wall; each end goes past the edge
 * of the island and finishes with an overhanging tower: no way through at its foot (the team, 29 December 2026). Above the void, the course goes on
 * without a wall, to know what it surrounds.
 */
final class ReefWall {
    /** Half-side of the enclosure. */
    private static final int HALF = 121;
    /** A void shorter than {@code GAP} is crossed by an overhang; a wall shorter than {@code BIT} is only a tower. */
    private static final double GAP = 22, BIT = 14;
    /** Land (value above -0.02, like {@code ReefTerrain}) searched on each side of the course: a slanting coast left a way through along the last tower. */
    private static final int SIDE = 4;
    private static final int TURN = 1440, GRID_MIN = -160, GRID = 371, REACH = 60;
    private static final double STEP = 2 * Math.PI / TURN;
    private static final Map<ReefSite, ReefWall> KNOWN = new ConcurrentHashMap<>();

    private final double[] radius = new double[TURN];
    /** Points of the course, a little less than a block apart, and their distance along the wall. */
    final double[] px, pz, run;
    /** No wall at this point: the void, or what goes past the last tower. */
    final boolean[] open;
    /** Points of the towers that end the wall at the edge of the void. */
    final java.util.List<Integer> ends = new java.util.ArrayList<>();
    private final float[] far = new float[GRID * GRID];
    private final short[] near = new short[GRID * GRID];

    static ReefWall of(ReefSite site) {
        final ReefWall known = KNOWN.get(site);
        if (known != null) {
            return known;
        }
        if (KNOWN.size() > 24) {
            KNOWN.clear(); // another world
        }
        return KNOWN.computeIfAbsent(site, ReefWall::new);
    }

    private static boolean inSquare(double x, double z) {
        final double a = (x - ReefSite.MIDDLE) / HALF, b = (z - ReefSite.MIDDLE) / HALF;
        return a * a * a * a + b * b * b * b < 1;
    }

    private ReefWall(ReefSite site) {
        for (int i = 0; i < TURN; i++) {
            final double c = Math.cos(i * STEP), s = Math.sin(i * STEP);
            double r = 60;
            while (inSquare(c * r, s * r)) {
                r += 0.1;
            }
            radius[i] = r;
        }
        final java.util.List<double[]> points = new java.util.ArrayList<>();
        for (int i = 0; i < TURN; i++) {
            final double r0 = radius[i], r1 = radius[(i + 1) % TURN], length = Math.hypot(r1 - r0, r0 * STEP);
            final int parts = Math.max(1, (int) Math.ceil(length / 0.7));
            for (int k = 0; k < parts; k++) {
                final double t = (double) k / parts, r = r0 + t * (r1 - r0), an = (i + t) * STEP;
                points.add(new double[]{Math.cos(an) * r, Math.sin(an) * r});
            }
        }
        final int count = points.size();
        px = new double[count + 1];
        pz = new double[count + 1];
        run = new double[count + 1];
        open = new boolean[count + 1];
        for (int i = 0; i <= count; i++) {
            final double[] p = points.get(i % count);
            px[i] = p[0];
            pz[i] = p[1];
            run[i] = i == 0 ? 0 : run[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
        }
        for (int i = 0; i <= count; i++) {
            final int a = Math.floorMod(i - 6, count), b = (i + 6) % count;
            final double dx = px[b] - px[a], dz = pz[b] - pz[a], d = Math.hypot(dx, dz);
            open[i] = true;
            for (int k = -SIDE; k <= SIDE && open[i]; k++) {
                open[i] = site.value((int) Math.round(px[i] - dz / d * k), (int) Math.round(pz[i] + dx / d * k)) <= -0.02;
            }
        }
        bridge();
        towers();
        java.util.Arrays.fill(far, REACH);
        for (int i = 0; i < count; i++) {
            final int cx = (int) Math.round(px[i]) - GRID_MIN, cz = (int) Math.round(pz[i]) - GRID_MIN;
            for (int a = Math.max(0, cx - REACH); a <= Math.min(GRID - 1, cx + REACH); a++) {
                for (int b = Math.max(0, cz - REACH); b <= Math.min(GRID - 1, cz + REACH); b++) {
                    final double dx = a + GRID_MIN - px[i], dz = b + GRID_MIN - pz[i], d = dx * dx + dz * dz;
                    final int at = a * GRID + b;
                    if (d < far[at] * far[at]) {
                        far[at] = (float) Math.sqrt(d);
                        near[at] = (short) i;
                    }
                }
            }
        }
        for (int a = 0; a < GRID; a++) {
            for (int b = 0; b < GRID; b++) {
                if (contains(a + GRID_MIN, b + GRID_MIN)) {
                    far[a * GRID + b] *= -1;
                }
            }
        }
    }

    /** Crosses the voids shorter than {@code GAP}. */
    private void bridge() {
        final int count = open.length - 1;
        for (int from : starts(true)) {
            final int to = end(from);
            if (length(from, to) < GAP) {
                for (int i = from; i != to; i = (i + 1) % count) {
                    open[i] = false;
                }
            }
        }
        open[count] = open[0];
    }

    /** A tower at each end of the wall, beyond the edge; only one for a very short piece. */
    private void towers() {
        final int count = open.length - 1;
        for (int from : starts(false)) {
            final int to = end(from), last = Math.floorMod(to - 1, count);
            if (length(from, to) < BIT) {
                ends.add((from + Math.floorMod(to - from, count) / 2) % count);
            } else {
                ends.add(from);
                ends.add(last);
            }
        }
    }

    /** First points of the sections of this kind (void or wall); none if the whole loop is the same. */
    private java.util.List<Integer> starts(boolean kind) {
        final int count = open.length - 1;
        final java.util.List<Integer> starts = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (open[i] == kind && open[(i + count - 1) % count] != kind) {
                starts.add(i);
            }
        }
        return starts;
    }

    /** Point following the section started at {@code from}. */
    private int end(int from) {
        int i = from;
        while (open[i] == open[from]) {
            i = (i + 1) % (open.length - 1);
        }
        return i;
    }

    private double length(int from, int to) {
        return to > from ? run[to] - run[from] : run[open.length - 1] - run[from] + run[to];
    }

    private boolean contains(double x, double z) {
        final double an = (Math.atan2(z, x) + 2 * Math.PI) / STEP;
        final int i = (int) an;
        return Math.hypot(x, z) < radius[i % TURN] + (an - i) * (radius[(i + 1) % TURN] - radius[i % TURN]);
    }

    private static int cell(double x, double z) {
        final int a = (int) Math.round(x) - GRID_MIN, b = (int) Math.round(z) - GRID_MIN;
        return a < 0 || b < 0 || a >= GRID || b >= GRID ? -1 : a * GRID + b;
    }

    /** Signed distance to the middle of the wall, positive outside; exact up to sixty blocks. */
    double at(double x, double z) {
        final int c = cell(x, z);
        return c < 0 ? REACH : far[c];
    }

    /** Nearest point of the course; only near the wall. */
    int nearest(double x, double z) {
        final int c = cell(x, z);
        return c < 0 ? 0 : near[c];
    }

    /** First point at this distance along the wall. */
    int index(double along) {
        final int i = java.util.Arrays.binarySearch(run, along);
        return Math.min(run.length - 1, i < 0 ? -i - 1 : i);
    }
}
