package fr.luc.therift.dimension.reef;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Trace de la muraille des recifs : un carre tres arrondi autour du site. Elle va jusqu'au bord de l'ile et s'y arrete par une tour ; au-dessus du
 * vide, le trace continue sans mur, pour savoir ce qu'elle entoure (Luc, 29 decembre 2026 : « aller jusqu'au bord, pas se rejoindre »).
 */
final class ReefWall {
    /** Demi-cote de l'enceinte. */
    private static final int HALF = 121;
    /** Du milieu de la derniere tour au vide ; un vide plus court que {@code GAP} se franchit en porte-a-faux, une terre plus courte que {@code BIT} ne porte rien. */
    private static final double BRINK = 4.5, GAP = 22, BIT = 26;
    private static final int TURN = 1440, GRID_MIN = -160, GRID = 371, REACH = 60;
    private static final double STEP = 2 * Math.PI / TURN;
    private static final Map<ReefSite, ReefWall> KNOWN = new ConcurrentHashMap<>();

    private final double[] radius = new double[TURN];
    /** Points du trace, un peu moins d'un bloc entre deux, et leur distance le long du mur. */
    final double[] px, pz, run;
    /** Pas de mur a ce point : le vide, ou ce qui depasse la derniere tour. */
    final boolean[] open;
    /** Points des tours qui terminent le mur au bord du vide. */
    final java.util.List<Integer> ends = new java.util.ArrayList<>();
    private final float[] far = new float[GRID * GRID];
    private final short[] near = new short[GRID * GRID];

    static ReefWall of(ReefSite site) {
        final ReefWall known = KNOWN.get(site);
        if (known != null) {
            return known;
        }
        if (KNOWN.size() > 24) {
            KNOWN.clear(); // autre monde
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
            open[i] = site.value((int) Math.round(p[0]), (int) Math.round(p[1])) <= 0;
            run[i] = i == 0 ? 0 : run[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
        }
        stretches(false, BIT);
        stretches(true, GAP);
        stretches(false, BIT);
        brinks();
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

    /** Efface les troncons de cette sorte (vide ou terre) plus courts que {@code least}. */
    private void stretches(boolean kind, double least) {
        final int count = open.length - 1;
        int start = 0;
        while (start < count && open[start] == open[count - 1]) {
            start++;
        }
        if (start == count) {
            return; // tout pareil
        }
        for (int k = 0; k < count; ) {
            int n = 0;
            double length = 0;
            final int from = start + k;
            while (n < count - k && open[(from + n) % count] == open[from % count]) {
                length += run[(from + n) % count + 1] - run[(from + n) % count];
                n++;
            }
            if (open[from % count] == kind && length < least) {
                for (int i = 0; i < n; i++) {
                    open[(from + i) % count] = !kind;
                }
            }
            k += n;
        }
        open[count] = open[0];
    }

    /** Recule chaque bout du mur jusqu'au milieu de sa derniere tour. */
    private void brinks() {
        final int count = open.length - 1;
        final boolean[] was = open.clone();
        for (int i = 0; i < count; i++) {
            final int next = (i + 1) % count;
            if (was[i] == was[next]) {
                continue;
            }
            final int way = was[i] ? 1 : -1;
            int at = was[i] ? next : i;
            for (double gone = 0; gone < BRINK; at = Math.floorMod(at + way, count)) {
                open[at] = true;
                final int other = Math.floorMod(at + way, count);
                gone += Math.hypot(px[other] - px[at], pz[other] - pz[at]);
            }
            ends.add(at);
        }
        open[count] = open[0];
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

    /** Distance signee au milieu du mur, positive dehors ; exacte jusqu'a soixante blocs. */
    double at(double x, double z) {
        final int c = cell(x, z);
        return c < 0 ? REACH : far[c];
    }

    /** Point du trace le plus proche ; seulement pres du mur. */
    int nearest(double x, double z) {
        final int c = cell(x, z);
        return c < 0 ? 0 : near[c];
    }

    /** Premier point a cette distance le long du mur. */
    int index(double along) {
        final int i = java.util.Arrays.binarySearch(run, along);
        return Math.min(run.length - 1, i < 0 ? -i - 1 : i);
    }
}
