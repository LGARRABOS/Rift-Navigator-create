package fr.luc.therift.dimension.crystal;

/** La montagne : relief en terrasses, canyon d'arrivee, dessous de l'ile, aiguilles et couronne de cristaux geants. */
final class CrystalMountain extends CrystalBrush {
    /** Rayon ou la montagne s'arrete : au-dela, le bord de l'ile. */
    private static final int RIM = 154;
    private static final short[] STRATA = {b("pink_banded_stone"), b("white_banded_stone"), b("banded_stone"), b("mauve_banded_stone"), b("white_banded_stone"), b("banded_stone")};
    private static final short SANDSTONE = b("crystal_sandstone"), ABYSS = b("abyss_stone"), MAUVE = b("mauve_banded_stone");
    private static final short[] COLORS = {CYAN, MAGENTA, VIOLET};
    private final int[] heights = new int[CrystalPlan.SIZE_X * CrystalPlan.SIZE_Z];

    CrystalMountain(CrystalPlan plan, long seed) {
        super(plan, seed);
    }

    int height(int x, int z) {
        return Math.abs(x) > 158 || Math.abs(z) > 158 ? 0 : heights[(z + 158) * CrystalPlan.SIZE_X + x + 158];
    }

    /** Milieu du canyon a cette distance. */
    static double canyon(double z) {
        return 16 * Math.sin(z / 38) * clamp((z - 75) / 50);
    }

    static int canyonFloor(double z) {
        return 70 + (int) Math.floor(Math.max(0, Math.min(9, (z - 70) / 12)));
    }

    void build() {
        for (int z = -158; z <= 158; z++) {
            for (int x = -158; x <= 158; x++) {
                column(x, z);
            }
        }
        underside();
    }

    private double natural(int x, int z, double hill) {
        return Math.floor((hill + 1.4 * noise(x, z, 20, 8)) / 4) * 4;
    }

    private void column(int x, int z) {
        final double r = Math.hypot(x, z), coast = r + 9 * noise(x, z, 30, 71) + 5 * noise(x, z, 11, 72);
        final double natural = 100 + 12 * noise(x + 900, z + 300, 90, 3) + 6 * noise(x, z, 40, 4);
        // le bord du plateau remonte autour de l'arene : elle est prise dans la roche, pas posee dessus
        final double hill = table(r + (6 * noise(x, z, 34, 9) + 3.5 * noise(x, z, 13, 10)) * clamp((r - 30) / 16),
                0, 153, 33, 154, 39, 161, 53, 163, 60, 154, 74, 146, 92, 139, 120, 129, 140, 111, 158, 100);
        final double blend = clamp((r - 122) / 34);
        double h = hill * (1 - blend) + natural * blend;
        final double step = 4 + (noise(x, z, 50, 12) > 0 ? 1 : 0);
        h = r < 36 ? 153 : Math.floor((h + 1.4 * noise(x, z, 20, 8)) / step) * step + (noise(x, z, 9, 31) > .5 ? 1 : 0);
        boolean path = false;
        if (z > 73) {
            // gradins de plus en plus larges vers le haut ; le bruit deplace chaque arete, aucune ne file droit
            final double q = Math.abs(x - canyon(z)) + 2.6 * noise(x, z, 15, 12) + 1.1 * noise(x, z, 5, 14), floor = canyonFloor(z);
            final double wall = table(q, 0, 0, 6.5, 0, 9, 4, 12, 11, 17, 21, 20, 27, 27, 40, 38, 62, 60, 110);
            path = wall < 1.5;
            h = path ? Math.min(h, floor) : Math.min(h, floor + Math.floor(wall / 4) * 4 + (noise(x, z, 8, 13) > .35 ? 1 : 0));
        }
        if (z > 52 && z <= 73 && Math.abs(x) < 60) {
            // fond du canyon : cinq ressauts au-dessus du portail, en creux au milieu, sous le bord de l'arene
            final double back = 74 - z + 2.6 * noise(x, z, 10, 16) + 1.2 * noise(x, z, 4, 17) + Math.max(0, Math.abs(x) - 9) * .4;
            h = Math.min(natural(x, z, hill), back < 3.2 ? 94 : back < 6.2 ? 106 + (noise(x, z, 7, 18) > .2 ? 3 : 0) : back < 9.2 ? 121 : back < 12 ? 134 + (noise(x, z, 6, 19) > .1 ? 3 : 0) : back < 14.6 ? 149 : 999);
        }
        if (coast >= RIM) {
            return;
        }
        final double lobes = 9 * noise(x, z, 22, 21) + 4 * noise(x, z, 8, 22) + 3 * noise(x, z, 4, 23);
        double under = table(r + 10 * noise(x, z, 40, 20), 0, 26, 40, 32, 80, 44, 120, 58, 158, 72) + lobes;
        under += (h - under) * Math.pow(clamp((coast - 122) / (RIM - 122.0)), 2.2);
        final int top = (int) h, bottom = Math.min(top - 3, Math.max(CrystalPlan.MIN_Y + 1, (int) under));
        heights[(z + 158) * CrystalPlan.SIZE_X + x + 158] = top;
        final boolean dune = path ? noise(x, z, 5, 61) > -.35 : noise(x, z, 40, 60) > -.1;
        final int wave = (int) Math.round(2 * noise(x, z, 60, 40));
        for (int y = bottom; y <= top; y++) {
            final int d = top - y;
            short c = d == 0 && dune ? SAND : d <= 2 && dune ? SANDSTONE : STRATA[Math.floorMod((y + wave) / 3, 6)];
            if (d > 26 && coast < RIM - 14 && (z < 40 || Math.abs(x - canyon(z)) > 46)) {
                c = noise(x, y, z, 12, 50) > .55 ? MAUVE : y < bottom + 5 + 3 * noise(x, z, 7, 24) ? ABYSS : ROCK;
            }
            plan.set(x, y, z, c);
        }
    }

    /** Pointes de roche et cristaux qui pendent sous l'ile. */
    private void underside() {
        for (int i = 0; i < 120; i++) {
            final double a = random.nextDouble() * 2 * Math.PI, r = 118 * Math.sqrt(random.nextDouble());
            final int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a));
            int y = CrystalPlan.MIN_Y;
            while (y < 110 && plan.get(x, y, z) == CrystalPlan.NOTHING) {
                y++;
            }
            if (y > 100) {
                continue;
            }
            final boolean crystal = i % 3 == 0;
            final double length = 5 + random.nextDouble() * (crystal ? 9 : 14);
            prism(x, y + 5, z, x + random.nextDouble() * 5 - 2.5, Math.max(CrystalPlan.MIN_Y + 1, y - length), z + random.nextDouble() * 5 - 2.5, crystal ? 1.8 : 3.2, crystal ? COLORS[random.nextInt(3)] : ABYSS, .8, true);
        }
    }

    // ------------------------------------------------------------------ cristaux du dehors
    private static final double[][] CROWN = {{62, .34, 39, 5.6}, {33, .55, 44, 4}, {50, .34, 40, 5.2}, {33, .55, 44, 3.8}};

    /** La couronne : seize prismes geants autour de l'arene, puis une foule de petits. */
    void crown() {
        final short[] colors = {CYAN, MAGENTA, VIOLET, CYAN, MAGENTA, VIOLET, MAGENTA, CYAN, VIOLET, CYAN, MAGENTA, VIOLET, CYAN, MAGENTA, VIOLET, MAGENTA};
        for (int i = 0; i < 16; i++) {
            final double a = i / 16.0 * 2 * Math.PI + .2, c = Math.cos(a), s = Math.sin(a);
            final double[] k = CROWN[i % 4];
            prism(k[2] * c, 141, k[2] * s, (k[2] + k[0] * k[1]) * c, 152 + k[0], (k[2] + k[0] * k[1]) * s, k[3], colors[i], .5, false);
        }
        for (int i = 0; i < 70; i++) {
            final double a = random.nextDouble() * 2 * Math.PI, r = 38.5 + random.nextDouble() * 18, l = 6 + random.nextDouble() * 13, c = Math.cos(a), s = Math.sin(a);
            final int base = height((int) (r * c), (int) (r * s));
            prism(r * c, base - 4, r * s, (r + l * .5) * c, base + l, (r + l * .5) * s, 1.2 + random.nextDouble() * 1.2, COLORS[random.nextInt(3)], .6, true);
        }
    }

    /** Aiguilles sur les pentes, puis pousses et grappes. */
    void slopes() {
        for (int i = 0; i < 120; i++) {
            final double a = random.nextDouble() * 2 * Math.PI, r = 62 + random.nextDouble() * 82, x = r * Math.cos(a), z = r * Math.sin(a);
            if (z > 40 && Math.abs(x - canyon(z)) < 15) {
                continue;
            }
            final int h = height((int) x, (int) z);
            if (h == 0) {
                continue;
            }
            // un grand prisme et ses petits au pied : jamais un piquet seul
            final double length = 6 + 20 * Math.pow(random.nextDouble(), 2);
            final short c = COLORS[random.nextInt(3)];
            for (int k = 0; k < 3; k++) {
                final double f = k == 0 ? 1 : .45, dx = k == 0 ? 0 : random.nextDouble() * 5 - 2.5, dz = k == 0 ? 0 : random.nextDouble() * 5 - 2.5;
                prism(x + dx, h - 4, z + dz, x + dx * 2 + (random.nextDouble() - .5) * length * .5, h + length * f, z + dz * 2 + (random.nextDouble() - .5) * length * .5, Math.max(1, length * .1 * f), c, .6, true);
            }
        }
        for (int i = 0; i < 34; i++) { // sur les ressauts du fond du canyon
            final int x = random.nextInt(-30, 31), z = random.nextInt(60, 74), h = height(x, z);
            if (h > 93 && h < 152 && open(x, h + 1, z)) {
                final double l = 4 + random.nextDouble() * 8;
                prism(x, h - 2, z, x + random.nextDouble() * 4 - 2, h + l, z + l * .35, 1 + l * .06, COLORS[i % 3], .6, true);
            }
        }
        for (int i = 0; i < 2600; i++) {
            final int x = random.nextInt(-150, 151), z = random.nextInt(-150, 151), h = height(x, z);
            if (h > 0 && plan.get(x, h + 1, z) == CrystalPlan.NOTHING && plan.get(x, h, z) == SAND) {
                plan.set(x, h + 1, z, i % 4 == 0 ? cluster(COLORS[random.nextInt(3)]) : SPROUTS);
            }
        }
    }

    // ------------------------------------------------------------------ canyon et portail
    /** Chemin use, arches en ruine et lampadaires dans le canyon, puis la facade du portail. */
    void approach() {
        for (int z = 70; z <= 150; z++) {
            final double c = canyon(z);
            for (int x = (int) c - 4; x <= c + 4; x++) {
                final int f = canyonFloor(z);
                final double q = Math.abs(x - c), worn = noise(x, z, 6, 81) * 1.6 + (z - 70) / 60.0;
                if (height(x, z) == f && q < 3.4 && worn < 1.15 - q * .12) {
                    plan.set(x, f, z, q > 2.4 ? TILES : hash(x, z, 5) < .1 ? b("cobbled_riftstone") : PAVING);
                    keepClear(x, f, z);
                }
                // demi-marche la ou le sol monte
                if (q < 3.4 && canyonFloor(z + 1) > f && height(x, z) == f) {
                    plan.set(x, f + 1, z, SLAB);
                }
            }
        }
        for (int k = 0; k < 5; k++) {
            final int z = 78 + k * 15;
            for (int side = -1; side <= 1; side += 2) {
                final int x = (int) Math.round(canyon(z) + side * 5.2), h = height(x, z);
                if (h == 0 || h > canyonFloor(z) + 3) {
                    continue;
                }
                plan.set(x, h, z, SMOOTH);
                plan.set(x, h + 1, z, BASE);
                plan.set(x, h + 2, z, PILLAR);
                plan.set(x, h + 3, z, TRIM);
                plan.set(x, h + 4, z, LAMP);
                plan.set(x, h + 5, z, SLAB);
            }
        }
        arch(92, 9, 13, .0);
        arch(116, 9, 12, .34);
        portal();
    }

    /** Arche au-dessus du canyon, ancree dans ses deux parois ; {@code lost} : part du cintre tombee. */
    private void arch(int z0, double w, int rise, double lost) {
        final double c = canyon(z0);
        final int f = canyonFloor(z0);
        around(c, f + rise / 2.0, z0, w + 14, rise / 2.0 + 5, 1.6, (x, y, z) -> {
            final double u = (x - c) / w, v = (y - f - rise * .45) / (rise * .55), q = v > 0 ? Math.hypot(u, v) : Math.abs(u);
            final double a = Math.atan2(v, u);
            if (y <= f || q < 1 || q > 1.24 || lost > 0 && v > 0 && a > 1.2 && a < 1.2 + lost * 2.4 + noise(x, y, 4, 15) * .15) {
                return KEEP;
            }
            return Math.abs(z - z0) == 2 ? KEEP : q < 1.09 ? Math.abs(z - z0) < 1 ? SILVER : SMOOTH : brick(x, y, z);
        });
    }

    /** Portail : quatre voussures en retrait dans la paroi du canyon, sous une couronne de cristaux. */
    private void portal() {
        final int f = 70;
        around(0, f + 14, 66, 17, 17, 9, (x, y, z) -> {
            final int k = y - f;
            final double ax = Math.abs(x);
            if (z < 62 || z > 73 || k < 0) {
                return KEEP;
            }
            for (int i = 0; i < 4; i++) { // du fond vers le dehors, chaque arc est plus grand
                final double w = 5.5 + i * 1.9, h = 10 + i * 2.2;
                final int front = 65 + i * 2;
                final double q = k > h - w ? Math.hypot(ax, k - h + w) : ax;
                if (q < w) {
                    if (z > front) {
                        continue;
                    }
                    return k == 0 ? PAVING : AIR;
                }
                if (z <= front && z > front - 2 && q < w + 2) {
                    return k == 0 ? SMOOTH : q < w + 1 && z == front ? k > h - w ? SILVER : k == 1 ? BASE : k >= h - w - .5 ? CAPITAL : PILLAR : brick(x, y, z);
                }
            }
            return z > 71 && k > 0 && ax < 11 && k < 16 ? AIR : z <= 71 && ax < 15 && k > 0 && k < 21 - ax * .25 ? brick(x, y, z) : KEEP;
        });
        plan.set(0, f + 18, 71, MEDALLION);
        plan.set(-1, f + 18, 71, SILVER);
        plan.set(1, f + 18, 71, SILVER);
        plan.set(0, f + 19, 71, SILVER);
        plan.set(0, f + 17, 71, SILVER);
        for (int i = -3; i <= 3; i++) {
            final double l = 15 - Math.abs(i) * 3.2;
            prism(i * 3.2, f + 19, 68, i * 4.6, f + 21 + l, 70.5, 1.9 - Math.abs(i) * .2, COLORS[Math.floorMod(i, 3)], .55, false);
        }
        for (int side = -1; side <= 1; side += 2) {
            prism(side * 14, f - 3, 73, side * 16, f + 15, 76, 2.4, side < 0 ? CYAN : MAGENTA, .5, false);
            prism(side * 13, f - 3, 75, side * 12.5, f + 7, 78, 1.6, VIOLET, .6, false);
            prism(side * 17, f - 3, 75, side * 20, f + 9, 78, 1.8, side < 0 ? MAGENTA : CYAN, .6, false);
        }
    }

    /** Le sable ne tient pas sur du vide ; une grotte ou une salle a pu s'ouvrir dessous. */
    void settle() {
        for (int z = -158; z <= 158; z++) {
            for (int x = -158; x <= 158; x++) {
                for (int y = CrystalPlan.MIN_Y + 1; y < CrystalPlan.MIN_Y + CrystalPlan.SIZE_Y; y++) {
                    if (plan.get(x, y, z) == SAND && open(x, y - 1, z)) {
                        plan.set(x, y, z, SANDSTONE);
                    }
                }
            }
        }
    }
}
