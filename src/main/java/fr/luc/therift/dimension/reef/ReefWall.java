package fr.luc.therift.dimension.reef;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Trace de la muraille des recifs : un carre tres arrondi autour du site, qui recule la ou l'ile s'arrete et suit alors le bord du vide.
 * Avant, elle s'arretait net des deux cotes de l'anse de l'arene (Luc, 29 decembre 2026 : « la muraille ne va pas au bout »).
 */
final class ReefWall {
    /** Demi-cote de l'enceinte, la ou l'ile est assez large. */
    private static final int HALF = 121;
    /** Du vide au milieu du mur ; au plus pres du lac, il ne reste que la place d'un portique. */
    private static final double BACK = 8, NEAREST = ReefDungeon.R + 11.4;
    private static final int TURN = 1440, GRID_MIN = -160, GRID = 371, REACH = 60;
    private static final double STEP = 2 * Math.PI / TURN;
    private static final Map<ReefSite, ReefWall> KNOWN = new ConcurrentHashMap<>();

    private final double[] radius = new double[TURN];
    /** Points du trace, un peu moins d'un bloc entre deux, et leur distance le long du mur. */
    final double[] px, pz, run;
    /** Le mur longe le vide a ce point ; il y est trop pres du lac pour etre un vrai mur. */
    final boolean[] coast, narrow;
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
        final double[] full = new double[TURN], shore = new double[TURN];
        for (int i = 0; i < TURN; i++) {
            final double c = Math.cos(i * STEP), s = Math.sin(i * STEP);
            double r = 60;
            while (inSquare(c * r, s * r)) {
                r += 0.5;
            }
            full[i] = r;
            r = ReefDungeon.R + 6;
            while (r < full[i] + BACK + 2 && site.value((int) Math.round(c * r), (int) Math.round(s * r)) > 0) {
                r += 1;
            }
            shore[i] = r;
        }
        // a BACK blocs au moins de tout point du bord
        final double[] cut = new double[TURN];
        for (int i = 0; i < TURN; i++) {
            double r = full[i];
            for (int k = -400; k <= 400; k++) {
                final int j = Math.floorMod(i + k, TURN);
                if (shore[j] >= full[j] + BACK + 2) {
                    continue;
                }
                final double along = shore[j] * Math.cos(k * STEP), off = shore[j] * Math.sin(k * STEP);
                if (Math.abs(off) < BACK && along > 0) {
                    r = Math.min(r, along - Math.sqrt(BACK * BACK - off * off));
                }
            }
            cut[i] = Math.max(r, NEAREST);
        }
        for (int i = 0; i < TURN; i++) {
            double least = 999;
            for (int k = -10; k <= 10; k++) {
                least = Math.min(least, cut[Math.floorMod(i + k, TURN)]);
            }
            shore[i] = least;
        }
        for (int i = 0; i < TURN; i++) {
            double sum = 0, weight = 0;
            for (int k = -14; k <= 14; k++) {
                final double w = 15 - Math.abs(k);
                sum += w * shore[Math.floorMod(i + k, TURN)];
                weight += w;
            }
            radius[i] = Math.max(NEAREST, sum / weight);
        }
        final java.util.List<double[]> points = new java.util.ArrayList<>();
        for (int i = 0; i < TURN; i++) {
            final double r0 = radius[i], r1 = radius[(i + 1) % TURN], length = Math.hypot(r1 - r0, r0 * STEP);
            final int parts = Math.max(1, (int) Math.ceil(length / 0.7));
            for (int k = 0; k < parts; k++) {
                final double t = (double) k / parts, r = r0 + t * (r1 - r0), an = (i + t) * STEP;
                points.add(new double[]{Math.cos(an) * r, Math.sin(an) * r, r < full[i] - 4 ? 1 : 0, r < ReefDungeon.R + 18 ? 1 : 0});
            }
        }
        final int count = points.size();
        px = new double[count + 1];
        pz = new double[count + 1];
        run = new double[count + 1];
        coast = new boolean[count + 1];
        narrow = new boolean[count + 1];
        for (int i = 0; i <= count; i++) {
            final double[] p = points.get(i % count);
            px[i] = p[0];
            pz[i] = p[1];
            coast[i] = p[2] > 0;
            narrow[i] = p[3] > 0;
            run[i] = i == 0 ? 0 : run[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
        }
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
