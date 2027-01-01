package team.useless.therift.dimension.abyss;

import java.util.Arrays;

/** The island, the eye-shaped well, its tiers, the central eye and what grows around it. */
final class AbyssWell {
    /** Edge of each tier (share of the whole almond) and floor height inside. */
    static final double[] EDGE = {1, 0.87, 0.74, 0.61};
    static final int[] FLOOR = {124, 113, 102, 91, 80};
    static final int SURFACE = FLOOR[0];
    static final int BOTTOM = FLOOR[4];
    static final double HALF_U = 122;
    static final double HALF_V = 82;
    private static final String[] ROCKS = {"abyss_stone", "abyss_stone", "cobbled_abyss_stone", "abyss_stone", "cracked_abyss_stone"};

    private final AbyssBuild b;
    private final double[] k = new double[AbyssCells.SIZE_X * AbyssCells.SIZE_Z];
    private final int[] top = new int[AbyssCells.SIZE_X * AbyssCells.SIZE_Z];

    AbyssWell(AbyssBuild build) {
        b = build;
    }

    private static int col(int x, int z) {
        return (z - AbyssCells.MIN_Z) * AbyssCells.SIZE_X + x - AbyssCells.MIN_X;
    }

    /** Half-width (along z) of the almond of size {@code k} at abscissa {@code u}. */
    static double halfAt(double u, double k) {
        final double t = u / (HALF_U * k);
        return t * t >= 1 ? 0 : HALF_V * k * Math.pow(1 - t * t, 0.8);
    }

    static double almond(double u, double v) {
        double lo = 0;
        double hi = 4;
        for (int i = 0; i < 22; i++) {
            final double m = (lo + hi) / 2;
            if (Math.abs(u) < HALF_U * m && Math.abs(v) < halfAt(u, m)) {
                hi = m;
            } else {
                lo = m;
            }
        }
        return hi;
    }

    double k(int x, int z) {
        return AbyssCells.in(x, 0, z) ? k[col(x, z)] : 9;
    }

    int top(int x, int z) {
        return AbyssCells.in(x, 0, z) ? top[col(x, z)] : -1;
    }

    /** Edge of the island: 0 in the middle, 1 at the coast. */
    private double coast(int x, int z) {
        final double r = Math.pow(Math.pow(Math.abs(x) / 224.0, 2.5) + Math.pow(Math.abs(z) / 194.0, 2.5), 0.4);
        return r + (b.noise(x, 5, z, 34, 41) - 0.5) * 0.13 + (b.noise(x, 5, z, 11, 42) - 0.5) * 0.05;
    }

    void terrain() {
        final int[] low = new int[top.length];
        Arrays.fill(top, -1);
        for (int z = AbyssCells.MIN_Z; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z; z++) {
            for (int x = AbyssCells.MIN_X; x < AbyssCells.MIN_X + AbyssCells.SIZE_X; x++) {
                final double q = almond(x, z);
                k[col(x, z)] = q;
                final double shore = coast(x, z);
                if (shore > 1) {
                    continue;
                }
                final double away = AbyssBuild.clamp((q - 1.12) * 95 / 70, 0, 1);
                double t = SURFACE + 22 * away * away * (3 - 2 * away) + away * ((b.noise(x, 1, z, 26, 43) - 0.5) * 14 + (b.noise(x, 1, z, 9, 44) - 0.5) * 5);
                if (shore > 0.93) {
                    t -= Math.pow((shore - 0.93) / 0.07, 1.6) * 16;
                }
                // path: the ground levels out from the south edge to the well
                final double road = AbyssBuild.clamp((Math.abs(x - bend(z)) - 6) / 14, 0, 1);
                if (z > 0) {
                    t = t * road + (SURFACE + 0.35 * (t - SURFACE)) * (1 - road);
                }
                top[col(x, z)] = (int) Math.round(t);
                final double d = Math.hypot(x, z * 1.1);
                final double n = (b.noise(x, 3, z, 13, 45) - 0.5) * 16 + (b.noise(x, 9, z, 5, 46) - 0.5) * 6;
                double deep = d < 62 ? 13 - 4 * Math.sqrt(1 - AbyssBuild.sq(d / 66)) : 13 + (d - 62) * 0.42;
                deep += Math.pow(AbyssBuild.clamp((shore - 0.8) / 0.2, 0, 1), 2.2) * 55 + n;
                low[col(x, z)] = (int) Math.round(deep);
            }
        }
        for (AbyssBuild.Room r : b.rooms) {
            under(low, r.x, r.z, r.rx, r.rz, r.y - 8);
        }
        for (AbyssBuild.Path p : b.paths) {
            for (double[] q : p.points) {
                under(low, (int) q[0], (int) q[2], 9, 9, (int) q[1] - 6);
            }
        }
        for (int z = AbyssCells.MIN_Z; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z; z++) {
            for (int x = AbyssCells.MIN_X; x < AbyssCells.MIN_X + AbyssCells.SIZE_X; x++) {
                final int t = top[col(x, z)];
                if (t < 0) {
                    continue;
                }
                for (int y = Math.max(11, Math.min(t - 5, low[col(x, z)])); y <= t; y++) {
                    b.set(x, y, z, rock(x, y, z));
                }
                if (k[col(x, z)] >= 1) {
                    final double moss = b.noise(x, 2, z, 12, 47);
                    final boolean steep = Math.abs(top(x + 1, z) - t) > 1 || Math.abs(top(x, z + 1) - t) > 1;
                    if (!steep && moss > 0.36) {
                        b.set(x, t, z, b.noise(x, 2, z, 7, 48) > 0.58 ? "veined_abyss_moss" : "abyss_moss");
                    }
                }
            }
        }
    }

    private void under(int[] low, int cx, int cz, int rx, int rz, int y) {
        final double wx = rx * 1.55 + 5;
        final double wz = rz * 1.55 + 5;
        for (int x = (int) (cx - wx); x <= cx + wx; x++) {
            for (int z = (int) (cz - wz); z <= cz + wz; z++) {
                final double q = Math.hypot((x - cx) / wx, (z - cz) / wz);
                if (q < 1 && AbyssCells.in(x, 0, z)) {
                    final double n = (b.noise(x, 7, z, 6, 49) - 0.5) * 6;
                    low[col(x, z)] = Math.min(low[col(x, z)], (int) Math.round(y + 3 - 7 * Math.sqrt(1 - q * q) + n));
                }
            }
        }
    }

    private String rock(int x, int y, int z) {
        return ROCKS[(int) (b.noise(x, y, z, 5, 50) * 0.999 * ROCKS.length)];
    }

    /** Middle of the south path at distance {@code z}. */
    static double bend(double z) {
        return 14 * Math.sin((z - 86) / 26) * AbyssBuild.clamp((z - 90) / 30, 0, 1);
    }

    // ------------------------------------------------------------------ well
    void carve() {
        for (int z = -90; z <= 90; z++) {
            for (int x = -125; x <= 125; x++) {
                final double q = k(x, z);
                if (q >= 1.05) {
                    continue;
                }
                final int level = level(q);
                final int floor = FLOOR[level];
                // facade: three blocks thick behind each edge
                for (int i = 0; i < 4; i++) {
                    if (q >= EDGE[i] && q < EDGE[i] + 0.045) {
                        for (int y = FLOOR[i + 1] - 1; y <= FLOOR[i]; y++) {
                            b.set(x, y, z, facade(x, y, z, FLOOR[i + 1], FLOOR[i]));
                        }
                    }
                }
                if (q >= 1) {
                    continue;
                }
                for (int y = floor + 1; y <= SURFACE + 40; y++) {
                    b.air(x, y, z);
                }
                b.set(x, floor, z, tread(x, floor, z, q, level));
                for (int y = floor - 1; y > floor - 3; y--) {
                    b.set(x, y, z, "abyss_dungeon_bricks");
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            pilasters(i);
        }
    }

    static int level(double q) {
        int level = 0;
        while (level < 4 && q < EDGE[level]) {
            level++;
        }
        return level;
    }

    private String facade(int x, int y, int z, int low, int high) {
        if (y == high) {
            return "smooth_abyss_dungeon_stone";
        }
        if (y == low + 1) {
            return "smooth_abyss_dungeon_stone";
        }
        if (y == high - 2) {
            return "abyss_dungeon_tiles";
        }
        return b.wallOf(AbyssStyle.ABYSS, x, y, z, 0.42);
    }

    private String tread(int x, int y, int z, double q, int level) {
        final double inner = level < 4 ? q - EDGE[level] : 1;
        final double outer = level > 0 ? EDGE[level - 1] - q : 1;
        if (inner < 0.014 || outer < 0.012) {
            return "smooth_abyss_dungeon_stone";
        }
        if (level == 4) {
            // arena of the Two Hands: concentric almonds around the eye
            final double m = q * 100 % 9;
            return m < 1.6 ? "abyss_dungeon_tiles" : b.noise(x, y, z, 6, 51) > 0.8 ? "abyss_stone" : b.rnd(x, y, z) < 0.07 ? "cracked_abyss_dungeon_bricks" : "abyss_dungeon_paving";
        }
        if (inner < 0.03) {
            return "abyss_dungeon_tiles";
        }
        final double r = b.rnd(x, y, z);
        return b.noise(x, y, z, 7, 52) > 0.74 ? r < 0.5 ? "abyss_stone" : "veined_abyss_moss" : r < 0.07 ? "cracked_abyss_dungeon_bricks" : "abyss_dungeon_paving";
    }

    /** Pilasters against each wall, evenly spaced along the edge. */
    private void pilasters(int i) {
        walk(EDGE[i], 9, (x, z, nx, nz, s) -> {
            final int px = (int) Math.round(x - nx * 0.6);
            final int pz = (int) Math.round(z - nz * 0.6);
            final int y0 = FLOOR[i + 1] + 1;
            for (int y = y0; y <= FLOOR[i]; y++) {
                b.set(px, y, pz, y == y0 ? "abyss_pillar_base" : y == FLOOR[i] ? "abyss_pillar_capital" : "abyss_dungeon_pillar");
            }
        });
    }

    interface Step {
        void at(double x, double z, double nx, double nz, int s);
    }

    /** Walks the edge of the almond of size {@code q} every {@code step} blocks; (nx, nz) points outwards. */
    static void walk(double q, double step, Step action) {
        for (int side = -1; side <= 1; side += 2) {
            double done = 0;
            int s = 0;
            double px = 0;
            double pz = side * halfAt(0, q);
            action.at(px, pz, 0, side, 0);
            for (double u = 0.05; u < HALF_U * q; u += 0.05) {
                final double z = side * halfAt(u, q);
                done += Math.hypot(u - px, z - pz);
                if (done >= step) {
                    final double len = Math.hypot(u - px, z - pz);
                    final double nx = Math.abs(z - pz) / len;
                    final double nz = side * (u - px) / len;
                    s++;
                    action.at(u, z, nx, nz, s);
                    action.at(-u, z, -nx, nz, -s);
                    done = 0;
                }
                px = u;
                pz = z;
            }
        }
    }

    /** Stairs, railings, posts: after the corridors. */
    void furnish() {
        final int[] start = {-40, 26, -34, 18};
        final int[] side = {1, -1, 1, -1};
        final int[] way = {1, -1, 1, -1};
        for (int i = 0; i < 4; i++) {
            parapet(i);
        }
        for (int i = 0; i < 4; i++) {
            stairs(i, start[i], side[i], way[i]);
        }
        centralEye();
        // two broken circles where the hands will come through
        for (int s = -1; s <= 1; s += 2) {
            b.ring(s * 46, BOTTOM, 0, 6.2, 7.6, "chiseled_abyss_dungeon_bricks");
            b.ring(s * 46, BOTTOM, 0, 5, 6.2, "abyss_dungeon_tiles");
            for (int a = 0; a < 6; a++) {
                final double t = Math.toRadians(a * 60 + 30);
                final int x = (int) Math.round(s * 46 + 8.4 * Math.cos(t));
                final int z = (int) Math.round(8.4 * Math.sin(t));
                final int h = 3 + (int) (b.rnd(x, 3, z) * 5);
                b.column(x, BOTTOM + 1, z, BOTTOM + h, AbyssStyle.ABYSS);
            }
        }
    }

    private void parapet(int i) {
        final int y = FLOOR[i] + 1;
        final double q0 = EDGE[i];
        for (int z = -84; z <= 84; z++) {
            for (int x = -124; x <= 124; x++) {
                if (k(x, z) >= q0 && (k(x + 1, z) < q0 || k(x - 1, z) < q0 || k(x, z + 1) < q0 || k(x, z - 1) < q0) && b.noise(x, i, z, 5, 53) < 0.72) {
                    b.put(x, y, z, "abyss_dungeon_brick_wall");
                }
            }
        }
        walk(q0, 10, (x, z, nx, nz, s) -> {
            final int px = (int) Math.round(x + nx * 0.6);
            final int pz = (int) Math.round(z + nz * 0.6);
            b.set(px, y, pz, "abyss_pillar_base");
            b.set(px, y + 1, pz, "abyss_dungeon_lamp");
            b.set(px, y + 2, pz, "smooth_abyss_dungeon_stone_slab[type=bottom]");
        });
    }

    private void stairs(int i, int u0, int side, int way) {
        final int up = FLOOR[i];
        for (int t = -1; t <= 13; t++) {
            final int x = u0 + t * way;
            final int edge = (int) Math.floor(halfAt(x, EDGE[i]) - 0.01);
            for (int w = -3; w < 6; w++) {
                final int z = side * (edge - w);
                if (w < 0) {
                    if (t <= 3) {
                        for (int y = up + 1; y <= up + 3; y++) {
                            b.air(x, y, z);
                        }
                    }
                    continue;
                }
                if (t < 0 || t > 10) {
                    for (int y = up - 10; y <= up + 3 && t > 10; y++) {
                        b.air(x, y, z);
                    }
                    if (t < 0) {
                        for (int y = up - 10; y <= up; y++) {
                            b.set(x, y, z, y == up ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_bricks");
                        }
                        b.set(x, up + 1, z, "abyss_dungeon_brick_wall");
                    }
                    continue;
                }
                final int y = up - t;
                for (int k = up - 10; k < y; k++) {
                    b.set(x, k, z, "abyss_dungeon_bricks");
                }
                for (int k = y + 1; k <= y + 4; k++) {
                    b.air(x, k, z);
                }
                if (w == 5) {
                    b.set(x, y, z, "smooth_abyss_dungeon_stone");
                    b.set(x, y + 1, z, "abyss_dungeon_brick_wall");
                } else {
                    b.set(x, y, z, "smooth_abyss_dungeon_stone_stairs[facing=" + (way > 0 ? "west" : "east") + "]");
                }
            }
        }
    }

    private void centralEye() {
        for (int x = -26; x <= 26; x++) {
            for (int z = -20; z <= 20; z++) {
                final double q = Math.hypot(x / 25.0, z / 19.0);
                if (q > 1) {
                    continue;
                }
                final double open = 15 * (1 - AbyssBuild.sq(x / 21.5));
                final double lid = Math.abs(z) - Math.max(0, open);
                final int dome = (int) Math.round(6 * Math.pow(1 - q * q, 0.6));
                if (lid <= 0) {
                    final double d = Math.hypot(x, z);
                    final int y = BOTTOM + (int) Math.round(4.2 * Math.sqrt(Math.max(0, 1 - AbyssBuild.sq(d / 22))));
                    final String m = d < 3.9 ? "abyss_eye_pupil" : d < 8.6 ? "abyss_eye_iris" : d < 10.4 ? "abyss_eye_iris_light" : "abyss_eye_white";
                    for (int k = BOTTOM - 1; k <= y; k++) {
                        b.set(x, k, z, m);
                    }
                } else {
                    for (int k = BOTTOM - 1; k <= BOTTOM + dome; k++) {
                        b.set(x, k, z, lid < 1.6 ? "abyss_eyelid_rim" : "abyss_eyelid");
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ surface
    void surface() {
        road();
        walk(1.1, 19, (x, z, nx, nz, s) -> {
            if (z > 0 && Math.abs(x) < 9) {
                return;
            }
            final double len = Math.hypot(x / 1.4, z);
            final double lx = x / 1.4 / len;
            final double lz = z / len;
            final int h = 27 + (int) (b.rnd((int) x, 4, (int) z) * 9);
            b.spike(x, Math.max(SURFACE, top((int) x, (int) z)), z, 3.3, h, lx * 10, lz * 10, "abyss_stone", "abyss_dungeon_bricks", "cobbled_abyss_stone", "abyss_stone", "oozing_abyss_dungeon_bricks");
        });
        int grown = 0;
        final java.util.List<int[]> done = new java.util.ArrayList<>();
        for (int i = 0; i < 4000 && grown < 34; i++) {
            final int x = b.random.nextInt(-205, 205);
            final int z = b.random.nextInt(-178, 178);
            final int t = top(x, z);
            if (t < 0 || k(x, z) < 1.34 || coast(x, z) > 0.9 || Math.abs(x - bend(z)) < 14 && z > 0 || done.stream().anyMatch(o -> Math.hypot(o[0] - x, o[1] - z) < 24)) {
                continue;
            }
            done.add(new int[] {x, z});
            final int h = b.random.nextInt(9, 27);
            b.mushroom(x, t, z, h, h > 14 ? 7 + h * 0.16 : 4 + h * 0.2);
            grown++;
        }
        for (int i = 0; i < 90; i++) {
            final int x = b.random.nextInt(-210, 210);
            final int z = b.random.nextInt(-182, 182);
            final int t = top(x, z);
            if (t < 0 || k(x, z) < 1.25 || Math.abs(x - bend(z)) < 9 && z > 0) {
                continue;
            }
            if (i % 3 == 0) {
                b.blob(x, t, z, 2 + b.rnd(x, 0, z) * 3, 1.6 + b.rnd(x, 1, z) * 2, 2 + b.rnd(x, 2, z) * 3, "abyss_stone", "cobbled_abyss_stone", "veined_abyss_moss");
            } else {
                b.spike(x, t, z, 1.4 + b.rnd(x, 3, z), 5 + (int) (b.rnd(x, 4, z) * 9), 3 * (b.rnd(x, 5, z) - 0.5), 3 * (b.rnd(x, 6, z) - 0.5), "abyss_stone", "cracked_abyss_stone");
            }
        }
        for (int z = AbyssCells.MIN_Z; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z; z++) {
            for (int x = AbyssCells.MIN_X; x < AbyssCells.MIN_X + AbyssCells.SIZE_X; x++) {
                final int t = top(x, z);
                if (t < 0 || k(x, z) < 1.03) {
                    continue;
                }
                final String on = b.c.base(b.c.cell(x, t, z));
                if (!on.endsWith("abyss_moss") || !b.c.open(x, t + 1, z)) {
                    continue;
                }
                final double r = b.rnd(x, 7, z);
                if (r < 0.05) {
                    b.set(x, t + 1, z, "black_fern");
                } else if (r < 0.062) {
                    b.set(x, t + 1, z, "red_bulb");
                } else if (r < 0.13) {
                    b.set(x, t + 1, z, "abyss_moss_carpet");
                }
            }
        }
        drips();
    }

    /**
     * Paved path from the south edge to the first tier, between two rows of posts; a ruined portico marks the arrival.
     */
    private void road() {
        for (int z = 82; z < 200; z++) {
            for (int x = -28; x <= 28; x++) {
                final int t = top(x, z);
                final double d = Math.abs(x - bend(z));
                if (t < 0 || d > 3.6 || k(x, z) < 1) {
                    continue;
                }
                b.set(x, t, z, d > 2.8 ? "smooth_abyss_dungeon_stone" : b.noise(x, 1, z, 4, 54) > 0.7 ? "abyss_moss" : b.rnd(x, 0, z) < 0.15 ? "cracked_abyss_dungeon_bricks" : "abyss_dungeon_paving");
                for (int y = t + 1; y < t + 5; y++) {
                    if (b.c.cell(x, y, z) > AbyssCells.AIR) {
                        b.air(x, y, z);
                    }
                }
            }
            if (z % 12 == 4 && z < 186) {
                for (int s = -1; s <= 1; s += 2) {
                    final int x = (int) Math.round(bend(z) + s * 5);
                    final int t = top(x, z);
                    if (t > 0) {
                        final int h = 2 + (int) (b.rnd(x, 1, z) * 3);
                        b.column(x, t + 1, z, t + h, AbyssStyle.ABYSS);
                        b.set(x, t + h + 1, z, "abyss_dungeon_lamp");
                    }
                }
            }
        }
        final int z = 170;
        final int cx = (int) Math.round(bend(z));
        final int t = top(cx, z);
        for (int s = -1; s <= 1; s += 2) {
            b.box(cx + s * 6, t - 2, z - 1, cx + s * 8, t + (s < 0 ? 15 : 11), z + 1, "abyss_dungeon_bricks");
            for (int y = t + 1; y < t + 11; y++) {
                b.set(cx + s * 6, y, z, y == t + 1 ? "abyss_pillar_base" : y == t + 10 ? "abyss_pillar_capital" : "abyss_dungeon_pillar");
            }
        }
        for (int x = -7; x <= 3; x++) {
            b.box(cx + x, t + 13, z - 1, cx + x, t + 14, z + 1, x % 4 == 0 ? "chiseled_abyss_dungeon_bricks" : "abyss_dungeon_tiles");
        }
    }

    /** Tendrils and spikes under the island, cloud banks under the arena. */
    private void drips() {
        for (int z = AbyssCells.MIN_Z + 1; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z - 1; z++) {
            for (int x = AbyssCells.MIN_X + 1; x < AbyssCells.MIN_X + AbyssCells.SIZE_X - 1; x++) {
                if (top(x, z) >= 0) {
                    int y = 0;
                    while (y < 170 && b.c.open(x, y, z)) {
                        y++;
                    }
                    if (b.rnd(x, 11, z) < 0.03 && y > 12) {
                        final int n = 2 + (int) (b.rnd(x, 12, z) * 6);
                        for (int i = 1; i <= n; i++) {
                            b.set(x, y - i, z, i == n ? "abyss_tendrils" : "abyss_tendrils_plant");
                        }
                    }
                }
                final double d = Math.hypot(x / 1.1, z);
                final double cloud = b.noise(x, 1, z, 24, 55) * 0.7 + b.noise(x, 2, z, 9, 56) * 0.3;
                if (cloud > 0.56 && d < 175) {
                    final int mid = 5;
                    final int thick = (int) Math.min(3, (cloud - 0.56) * 34);
                    for (int y = mid - thick; y <= mid + (thick + 1) / 2; y++) {
                        if (b.c.cell(x, y, z) == AbyssCells.NONE) {
                            b.set(x, y, z, "rift_cloud");
                        }
                    }
                }
            }
        }
    }
}
