package fr.luc.therift.dimension.crystal;

import java.util.BitSet;
import java.util.SplittableRandom;

/** Outils de dessin du donjon des cristaux : bruit, volumes, prismes, colonnes, couloirs et salles rondes. */
class CrystalBrush {
    static final short AIR = CrystalPlan.AIR, KEEP = -1;
    static final short BRICK = b("crystal_dungeon_bricks"), CRACKED = b("cracked_crystal_dungeon_bricks"), INLAID = b("inlaid_crystal_dungeon_bricks"),
            CHISELED = b("chiseled_crystal_dungeon_bricks"), SMOOTH = b("smooth_crystal_dungeon_stone"), PAVING = b("crystal_dungeon_paving"), TILES = b("crystal_dungeon_tiles"),
            LAMP = b("crystal_dungeon_lamp"), PILLAR = b("crystal_dungeon_pillar[axis=y]"), BASE = b("crystal_pillar_base"), CAPITAL = b("crystal_pillar_capital"),
            PANEL = b("crystal_panel"), MEDALLION = b("crystal_medallion"), CEILING = b("crystal_ceiling"), SILVER = b("crystal_silver"), MIRROR = b("queen_mirror"),
            TRIM = b("crystal_silver_trim[axis=y]"), TRIM_X = b("crystal_silver_trim[axis=x]"), TRIM_Z = b("crystal_silver_trim[axis=z]"),
            GLASS = b("crystal_glass"), FLOOR_GLASS = b("crystal_floor_glass"), CYAN = b("cyan_crystal_block"), MAGENTA = b("magenta_crystal_block"), VIOLET = b("rift_crystal_block"),
            AMBER = b("amber_crystal_block"), DULL = b("dull_crystal_block"), WHITE = b("white_crystal_block"), SHELL = b("geode_shell"), ROCK = b("riftstone"),
            WALL = b("smooth_crystal_dungeon_stone_wall"), SLAB = b("smooth_crystal_dungeon_stone_slab[type=bottom]"), TOP_SLAB = b("smooth_crystal_dungeon_stone_slab[type=top]"),
            TILE_SLAB = b("crystal_dungeon_tile_slab[type=bottom]"), SPROUTS = b("crystal_sprouts"), SAND = b("crystal_sand");
    static final String[] FACES = {"north", "east", "south", "west"};

    final CrystalPlan plan;
    final long seed;
    final SplittableRandom random;
    /** Cases ou l'on passe : aucun meuble ni colonne dessus. */
    final BitSet way = new BitSet();

    CrystalBrush(CrystalPlan plan, long seed) {
        this.plan = plan;
        this.seed = seed;
        this.random = new SplittableRandom(seed);
    }

    static short b(String name) {
        return CrystalPlan.code(name);
    }

    interface Shape {
        short at(int x, int y, int z);
    }

    // ------------------------------------------------------------------ bruit
    static double hash(int i, int j, int s) {
        int h = i * 374761393 + j * 668265263 + s * 1442695041;
        h = (h ^ h >>> 15) * 1274126177;
        h = (h ^ h >>> 13) * (int) 2246822519L;
        return ((h ^ h >>> 16) & 0xffffffffL) / 4294967296.0;
    }

    double noise(double x, double z, double size, int salt) {
        final int s = salt + (int) (seed & 0xffff) * 131;
        final double fx = x / size, fz = z / size;
        final int i = (int) Math.floor(fx), j = (int) Math.floor(fz);
        double u = fx - i, v = fz - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return 2 * ((hash(i, j, s) * (1 - u) + hash(i + 1, j, s) * u) * (1 - v) + (hash(i, j + 1, s) * (1 - u) + hash(i + 1, j + 1, s) * u) * v) - 1;
    }

    double noise(double x, double y, double z, double size, int salt) {
        final double f = y / size;
        final int j = (int) Math.floor(f);
        double v = f - j;
        v = v * v * (3 - 2 * v);
        return noise(x + j * 57.3, z + j * 31.7, size, salt) * (1 - v) + noise(x + (j + 1) * 57.3, z + (j + 1) * 31.7, size, salt) * v;
    }

    static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** Interpolation lineaire dans une table croissante. */
    static double table(double v, double... xy) {
        for (int i = 2; i < xy.length; i += 2) {
            if (v < xy[i]) {
                final double t = clamp((v - xy[i - 2]) / (xy[i] - xy[i - 2]));
                return xy[i - 1] + (xy[i + 1] - xy[i - 1]) * t;
            }
        }
        return xy[xy.length - 1];
    }

    // ------------------------------------------------------------------ volumes
    boolean open(int x, int y, int z) {
        final short c = plan.get(x, y, z);
        return c == AIR || c == CrystalPlan.NOTHING;
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, Shape shape) {
        for (int y = Math.max(y0, CrystalPlan.MIN_Y); y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    final short c = shape.at(x, y, z);
                    if (c != KEEP) {
                        plan.set(x, y, z, c);
                    }
                }
            }
        }
    }

    void around(double cx, double cy, double cz, double rx, double ry, double rz, Shape shape) {
        box((int) Math.floor(cx - rx), (int) Math.floor(cy - ry), (int) Math.floor(cz - rz), (int) Math.ceil(cx + rx), (int) Math.ceil(cy + ry), (int) Math.ceil(cz + rz), shape);
    }

    /** Prisme a six pans, du pied {@code a} a la pointe {@code b}. {@code tip} : part effilee. */
    void prism(double ax, double ay, double az, double bx, double by, double bz, double r, short c, double tip, boolean onlyOpen) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        final double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= length;
        dy /= length;
        dz /= length;
        double ex = dy * .93 - dz * .2, ey = dz * .31 - dx * .93, ez = dx * .2 - dy * .31;
        final double e = Math.sqrt(ex * ex + ey * ey + ez * ez);
        ex /= e;
        ey /= e;
        ez /= e;
        final double fx = dy * ez - dz * ey, fy = dz * ex - dx * ez, fz = dx * ey - dy * ex;
        final double ux = dx, uy = dy, uz = dz, vx = ex, vy = ey, vz = ez;
        around((ax + bx) / 2, (ay + by) / 2, (az + bz) / 2, Math.abs(bx - ax) / 2 + r + 1, Math.abs(by - ay) / 2 + r + 1, Math.abs(bz - az) / 2 + r + 1, (x, y, z) -> {
            final double qx = x - ax, qy = y - ay, qz = z - az, t = qx * ux + qy * uy + qz * uz;
            if (t < 0 || t > length || onlyOpen && !open(x, y, z)) {
                return KEEP;
            }
            final double u = qx * vx + qy * vy + qz * vz, v = qx * fx + qy * fy + qz * fz;
            double m = 0;
            for (int k = 0; k < 6; k++) {
                m = Math.max(m, u * Math.cos(k * Math.PI / 3) + v * Math.sin(k * Math.PI / 3));
            }
            final double f = t / length, w = f > 1 - tip ? r * (1 - f) / tip : r * (.82 + .18 * Math.min(1, f * 2.5));
            return m <= Math.max(w, .62) ? c : KEEP;
        });
    }

    // ------------------------------------------------------------------ passages
    static int key(int x, int y, int z) {
        return CrystalPlan.isInside(x, y, z) ? CrystalPlan.index(x, y, z) : 0;
    }

    void keepClear(int x, int y, int z) {
        way.set(key(x, y, z));
    }

    boolean isWay(int x, int y, int z) {
        return way.get(key(x, y, z));
    }

    /** Reserve les cases du sol {@code floor} dans un cercle, pour qu'aucun meuble n'y soit pose. */
    void keepDisc(double cx, int floor, double cz, double r) {
        box((int) (cx - r - 1), floor, (int) (cz - r - 1), (int) (cx + r + 1), floor, (int) (cz + r + 1), (x, y, z) -> {
            if (Math.hypot(x - cx, z - cz) <= r) {
                keepClear(x, y, z);
            }
            return KEEP;
        });
    }

    /**
     * Couloir voute le long de {@code path} (x, y du sol sur lequel on marche, z), y = haut du dallage + 1. Les pentes montent par demi-dalles.
     * Rien n'est mur dans une salle deja creusee.
     */
    void corridor(double w, double h, double[]... path) {
        int samples = 0;
        final double[][] p = new double[4096][];
        double run = 0;
        for (int i = 1; i < path.length; i++) {
            final double[] a = path[i - 1], c = path[i];
            final double length = Math.hypot(c[0] - a[0], c[2] - a[2]);
            final int n = Math.max(1, (int) (length * 3));
            for (int k = i == 1 ? 0 : 1; k <= n; k++) {
                final double t = k / (double) n;
                p[samples++] = new double[]{a[0] + (c[0] - a[0]) * t, a[1] + (c[1] - a[1]) * t, a[2] + (c[2] - a[2]) * t, run + length * t};
            }
            run += length;
        }
        double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9;
        for (int i = 0; i < samples; i++) {
            x0 = Math.min(x0, p[i][0]);
            x1 = Math.max(x1, p[i][0]);
            z0 = Math.min(z0, p[i][2]);
            z1 = Math.max(z1, p[i][2]);
        }
        final int bays = Math.max(1, (int) Math.round(run / 6));
        final double bay = run / bays;
        for (int pass = 0; pass < 2; pass++) {
            for (int z = (int) (z0 - w - 4); z <= z1 + w + 4; z++) {
                for (int x = (int) (x0 - w - 4); x <= x1 + w + 4; x++) {
                    double best = 1e9;
                    int at = 0;
                    for (int i = 0; i < samples; i++) {
                        final double d = (x - p[i][0]) * (x - p[i][0]) + (z - p[i][2]) * (z - p[i][2]);
                        if (d < best) {
                            best = d;
                            at = i;
                        }
                    }
                    final double d = Math.sqrt(best), s = p[at][3];
                    if (d > w + 3 || (at == 0 || at == samples - 1) && d > .6 && beyond(p, samples, at, x, z)) {
                        continue;
                    }
                    final double height = Math.round(p[at][1] * 2) / 2.0;
                    final int feet = (int) Math.floor(height);
                    final boolean half = height > feet, rib = Math.abs(s / bay - Math.round(s / bay)) * bay < .7;
                    final int top = feet + (int) Math.round(d > w + .5 ? 0 : 3 + (h - 3) * Math.sqrt(Math.max(0, 1 - Math.pow(d / (w + .8), 2))));
                    if (pass == 0) { // murs et voute, dans la roche seulement
                        for (int y = feet - 3; y <= (d > w + .5 ? feet + h + 2 : top + 2); y++) {
                            if (plan.get(x, y, z) != AIR && y - feet <= h + 2 - Math.max(0, d - w) * .8) {
                                final int k = y - feet;
                                plan.set(x, y, z, rib && d <= w + 1.6 ? k < 0 ? SMOOTH : k == 0 ? BASE : d > w + .5 && k < 4 ? k == 3 ? CAPITAL : PILLAR : SILVER
                                        : k == 0 && d > w + .5 ? SMOOTH : k == 4 && d > w + .5 ? PANEL : brick(x, y, z));
                            }
                        }
                    } else if (d <= w + .5) {
                        plan.set(x, feet - 1, z, d > w - .6 ? TILES : PAVING);
                        for (int y = feet; y < top; y++) {
                            plan.set(x, y, z, AIR);
                        }
                        if (half) {
                            plan.set(x, feet, z, d > w - .6 ? TILE_SLAB : SLAB);
                        }
                        keepClear(x, feet - 1, z);
                        keepClear(x, feet, z);
                    } else if (d <= w + 1.5 && !rib && Math.abs((s / bay) % 1 - .5) * bay < .6 && plan.get(x, feet + 2, z) != AIR) {
                        plan.set(x, feet + 2, z, LAMP);
                    }
                }
            }
        }
    }

    /** Vrai si la case est derriere le bout du trace : le couloir s'y arrete net. */
    private static boolean beyond(double[][] p, int n, int at, int x, int z) {
        final double[] a = at == 0 ? p[1] : p[n - 2], e = p[at];
        return (x - e[0]) * (e[0] - a[0]) + (z - e[2]) * (e[2] - a[2]) > .3 * Math.hypot(e[0] - a[0], e[2] - a[2]);
    }

    /** Brique de mur : surtout pleine, quelques-unes fendues ou incrustees d'eclats. */
    short brick(int x, int y, int z) {
        final double r = hash(x * 31 + y, z * 17 - y, (int) seed);
        return r < .04 ? CRACKED : r < .055 ? INLAID : BRICK;
    }

    // ------------------------------------------------------------------ salles
    /** Distance au centre d'un polygone regulier a {@code sides} cotes (0 : cercle), a comparer a son rayon. */
    static double ring(double x, double z, int sides, double turn) {
        final double r = Math.hypot(x, z);
        if (sides == 0) {
            return r;
        }
        final double step = 2 * Math.PI / sides;
        double a = (Math.atan2(z, x) - turn) % step;
        if (a < 0) {
            a += step;
        }
        return r * Math.cos(a - step / 2) / Math.cos(step / 2);
    }

    /** Salle a coupole : mur droit de {@code wall} blocs puis dome jusqu'a {@code h}. {@code floor} : dernier bloc du dallage. */
    void room(double cx, int floor, double cz, double r, int wall, int h, int sides, double turn, short accent) {
        final int ribs = sides == 0 ? 8 : sides;
        around(cx, floor + h / 2.0, cz, r + 5, h / 2.0 + 5, r + 5, (x, y, z) -> {
            final double q = ring(x - cx, z - cz, sides, turn), a = Math.atan2(z - cz, x - cx) - turn;
            final int k = y - floor;
            final double inner = k <= wall ? r : r * Math.sqrt(Math.max(0, 1 - Math.pow((k - wall) / (double) (h - wall), 2)));
            if (k <= 0) {
                if (q > r + 2 || k < -2) {
                    return KEEP;
                }
                return plan.get(x, y, z) == AIR && q > r + .5 ? KEEP : k < 0 || q > r + .5 ? SMOOTH : Math.abs(q - (r - 2.5)) < .55 || q < r * .16 ? TILES : Math.abs(q - r * .5) < .5 ? SMOOTH : PAVING;
            }
            if (k < h && q <= inner) {
                return AIR;
            }
            final double outer = k <= wall ? r + 2.2 : k > h + 2 ? -1 : (r + 2.2) * Math.sqrt(Math.max(0, 1 - Math.pow((k - wall) / (h + 2.2 - wall), 2)));
            if (q > outer || plan.get(x, y, z) == AIR) {
                return KEEP;
            }
            final double phase = a / (2 * Math.PI) * ribs, off = Math.abs(phase - Math.round(phase)) * 2 * Math.PI / ribs * Math.hypot(x - cx, z - cz);
            if (off < .8 && (k == wall + (h - wall) * 2 / 5 + 1 || r > 15 && k == wall + (h - wall) * 4 / 5)) {
                return LAMP; // sinon le haut de la coupole reste noir
            }
            if (off < .8 && k < h - 1) {
                return k == 1 ? BASE : k < wall ? PILLAR : k == wall ? CAPITAL : SILVER;
            }
            return k == 1 ? SMOOTH : k == wall ? PANEL : k > wall && off < 2.4 ? CEILING : k == wall - 1 && Math.abs(off - Math.PI * r / ribs) < 1.2 ? accent : brick(x, y, z);
        });
    }

    /** Colonne entiere, du dallage au plafond ou de hauteur {@code h} ; ignoree si l'on passe la. */
    boolean column(double cx, int floor, double cz, int h, short head) {
        final int x = (int) Math.round(cx), z = (int) Math.round(cz);
        if (isWay(x, floor, z) || !open(x, floor + 1, z) || !open(x, floor + 2, z)) {
            return false;
        }
        int top = floor + h;
        boolean roof = false;
        for (int y = floor + 1; y <= floor + h + 1; y++) {
            if (!open(x, y, z)) {
                top = y - 1;
                roof = true;
                break;
            }
        }
        for (int y = floor + 1; y <= top; y++) {
            plan.set(x, y, z, y == floor + 1 ? BASE : y == top ? CAPITAL : PILLAR);
        }
        if (!roof && head != KEEP) {
            plan.set(x, top + 1, z, head);
        }
        return true;
    }

    void put(double x, double y, double z, short c) {
        plan.set((int) Math.round(x), (int) Math.round(y), (int) Math.round(z), c);
    }

    void putOpen(double x, double y, double z, short c) {
        final int i = (int) Math.round(x), j = (int) Math.round(y), k = (int) Math.round(z);
        if (open(i, j, k) && !isWay(i, j, k) && !isWay(i, j - 1, k)) {
            plan.set(i, j, k, c);
        }
    }

    /** Lustre : tige d'argent et grappe de cristaux. */
    void chandelier(double cx, double cz, int from, int length, short c) {
        final int x = (int) Math.round(cx), z = (int) Math.round(cz);
        int y = from;
        while (y < from + 60 && open(x, y, z)) {
            y++;
        }
        final int foot = y - length;
        for (int k = y - 1; k > foot; k--) {
            plan.set(x, k, z, TRIM);
        }
        plan.set(x, foot, z, LAMP);
        plan.set(x, foot - 1, z, c);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            plan.set(x + d[0], foot, z + d[1], SILVER);
            plan.set(x + 2 * d[0], foot, z + 2 * d[1], LAMP);
            plan.set(x + 2 * d[0], foot - 1, z + 2 * d[1], b(short4(c)));
        }
    }

    private static String short4(short c) {
        return (c == CYAN ? "cyan_crystal_cluster" : c == MAGENTA ? "magenta_crystal_cluster" : "large_rift_crystal_cluster") + "[facing=down]";
    }

    static short cluster(short c) {
        return b((c == CYAN ? "cyan_crystal_cluster" : c == MAGENTA ? "magenta_crystal_cluster" : "large_rift_crystal_cluster") + "[facing=up]");
    }
}
