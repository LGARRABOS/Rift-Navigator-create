package fr.luc.therift.dimension.crystal;

import net.minecraft.core.BlockPos;

/**
 * La Couronne de la Reine, donjon des champs de cristaux : bati seulement (30 decembre 2026), sans enigmes, creatures ni boss.
 * Canyon et portail au sud, grande geode au milieu, une aile par etage (cyan a l'ouest, magenta au nord, ambre a l'est), escalier tournant dans la roche,
 * arene sous verriere au sommet, salle a l'envers sous son sol de verre, salle de la table a facettes derriere.
 */
public final class CrystalDungeon extends CrystalBrush {
    /** Etages de la geode (dernier bloc du sol) et sol de l'arene. */
    static final int GROUND = 68, MIDDLE = 88, UPPER = 106, ARENA = 157, CROWN_ROOMS = 153;
    private static final double DOWN = Math.PI / 2;
    private static long lastSeed;
    private static CrystalPlan last;

    private CrystalDungeon(CrystalPlan plan, long seed) {
        super(plan, seed);
    }

    /** Plan complet, garde en memoire ; se calcule en quelques secondes, hors du fil du serveur si l'on veut. */
    public static synchronized CrystalPlan plan(long seed) {
        if (last == null || lastSeed != seed) {
            final CrystalPlan plan = new CrystalPlan();
            new CrystalDungeon(plan, seed).build();
            last = plan;
            lastSeed = seed;
        }
        return last;
    }

    private void build() {
        final CrystalMountain mountain = new CrystalMountain(plan, seed);
        mountain.build();
        mountain.crown();
        geode();
        final CrystalWing[] wings = {new CrystalWing(this, "cyan", 3, GROUND, CYAN, MAGENTA), new CrystalWing(this, "magenta", 0, MIDDLE, MAGENTA, CYAN),
                new CrystalWing(this, "amber", 1, UPPER, AMBER, VIOLET)};
        for (CrystalWing wing : wings) {
            wing.rooms();
        }
        groundRooms();
        arena();
        summitRooms();
        ascent();
        mountain.approach();
        entrance();
        ledges();
        doorways();
        geodeFloor();
        stops();
        for (CrystalWing wing : wings) {
            wing.furnish();
        }
        furnishGround();
        furnishSummit();
        invertedHall();
        mountain.slopes();
        mountain.settle();
        new CrystalFinish(this).run();
    }

    // ------------------------------------------------------------------ grande geode
    /** Rayon de la geode a cette hauteur. */
    static double geodeRadius(double y) {
        return 54 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 92) / 44, 2)));
    }

    private void geode() {
        around(0, 92, 0, 60, 50, 60, (x, y, z) -> {
            final double d = Math.sqrt((x * x + z * z) / 2916.0 + Math.pow((y - 92) / 44.0, 2)), wob = noise(x, y, z, 9, 70);
            if (d + .05 * wob <= 1 && y > GROUND) {
                return AIR;
            }
            if (d + .035 * wob > 1.1 || y < GROUND - 4) {
                return KEEP;
            }
            if (y <= GROUND) {
                return ROCK;
            }
            // croute : un etage par couleur, coupee de roche a nu et de veines blanches
            final double level = y + 5 * noise(x + z, x - z, 20, 90), v = noise(x, y, z, 7, 77);
            return d + .05 * wob > 1.06 || v > -.25 && v < .42 ? SHELL : v >= .42 ? WHITE : level < 86 ? CYAN : level < 108 ? MAGENTA : AMBER;
        });
        for (int i = 0; i < 560; i++) {
            final double a = random.nextDouble() * 2 * Math.PI, e = Math.asin(-.5 + random.nextDouble() * 1.45), ce = Math.cos(e);
            final double x = 54 * ce * Math.cos(a), y = 92 + 44 * Math.sin(e), z = 54 * ce * Math.sin(a);
            if (y < 80 && i % 2 == 0 || y > MIDDLE - 3 && y < MIDDLE + 6 || y > UPPER - 3 && y < UPPER + 6) {
                continue; // corniches degagees
            }
            double dx = -x, dy = 96 - y, dz = -z;
            final double n = Math.sqrt(dx * dx + dy * dy + dz * dz), l = i % 5 == 0 ? 10 + random.nextDouble() * 9 : 4 + random.nextDouble() * 5;
            dx /= n;
            dy /= n;
            dz /= n;
            final short c = i % 9 == 0 ? VIOLET : y < 86 ? CYAN : y < 108 ? MAGENTA : AMBER;
            prism(x - dx * 5, y - dy * 5, z - dz * 5, x + dx * l + bend(l), y + dy * l + bend(l), z + dz * l + bend(l), l * .1 + .7 + random.nextDouble() * .6, c, .72, false);
        }
        // le prisme, tenu par trois bras de cristal
        final short[] arms = {CYAN, MAGENTA, AMBER};
        for (int k = 0; k < 3; k++) {
            final double a = k * 2 * Math.PI / 3 + .5;
            prism(52 * Math.cos(a), 123, 52 * Math.sin(a), 5 * Math.cos(a), 104, 5 * Math.sin(a), 2.4, arms[k], .25, false);
        }
        prism(0, 100, 0, 0, 125, 0, 8, WHITE, .95, false);
        prism(0, 101, 0, 0, 85, 0, 8, WHITE, .95, false);
        plan.places.put("prism", new BlockPos(0, 102, 0));
        // oculus : la voute s'ouvre sur la salle a l'envers
        around(0, 137, 0, 5, 5, 5, (x, y, z) -> {
            final double r = Math.hypot(x, z);
            return y < 133 || y > 141 || r > 4.6 ? KEEP : r > 3.5 ? SILVER : y == 137 ? GLASS : y < 137 ? AIR : KEEP;
        });
    }

    private double bend(double l) {
        return (random.nextDouble() - .5) * .45 * l;
    }

    /** Corniches des deux etages et rampes en helice : on monte par demi-dalles, contre la paroi. */
    private void ledges() {
        for (int f : new int[]{MIDDLE, UPPER}) {
            final double rad = geodeRadius(f);
            around(0, f - 2, 0, rad + 2, 3, rad + 2, (x, y, z) -> {
                final double r = Math.hypot(x, z), in = rad - 8 + .9 * noise(x, z, 11, 33);
                if (r > rad + 2 || isWay(x, y, z) || y > f) {
                    return KEEP;
                }
                return y == f ? r > in ? Math.abs(r - in) < 1.2 ? SMOOTH : r > rad - 2.2 ? TILES : PAVING : KEEP : r > in + (f - y) * 2.3 ? SHELL : KEEP;
            });
            around(0, f + 3, 0, rad + 1, 2, rad + 1, (x, y, z) -> Math.hypot(x, z) > rad - 8 && Math.hypot(x, z) < rad - .4 && y > f ? AIR : KEEP);
        }
        ramp(GROUND, MIDDLE, Math.PI + .5, 1.75);
        ramp(MIDDLE, UPPER, -Math.PI / 2 + .85, 1.6);
        balustrade(MIDDLE);
        balustrade(UPPER);
    }

    /** Rampe large de quatre blocs, de l'angle {@code a0} sur {@code sweep} radians. */
    private void ramp(int from, int to, double a0, double sweep) {
        around(0, (from + to) / 2.0, 0, 56, (to - from) / 2.0 + 7, 56, (x, y, z) -> KEEP);
        for (int z = -56; z <= 56; z++) {
            for (int x = -56; x <= 56; x++) {
                double a = Math.atan2(z, x) - a0;
                a -= Math.floor(a / (2 * Math.PI)) * 2 * Math.PI;
                if (a > sweep) {
                    continue;
                }
                final double s = Math.round((from + 1 + (to - from) * a / sweep) * 2) / 2.0, q = geodeRadius(s) - Math.hypot(x, z);
                if (q < -1.6 || q > 4.6) {
                    continue;
                }
                final int feet = (int) Math.floor(s);
                for (int y = feet; y < feet + 5; y++) {
                    plan.set(x, y, z, AIR);
                }
                plan.set(x, feet - 1, z, q > 3.7 ? SMOOTH : PAVING);
                if (s > feet) {
                    plan.set(x, feet, z, q > 3.7 ? SMOOTH : SLAB);
                }
                for (int y = feet - 2; y > feet - 5 - (4.6 - q) * 1.5; y--) {
                    if (y > from && (y > from + 9 || !isWay(x, from + 1, z))) {
                        plan.set(x, y, z, SHELL);
                    }
                }
                if (q > 3.7) { // garde-corps
                    plan.set(x, s > feet ? feet + 1 : feet, z, WALL);
                }
                keepClear(x, feet - 1, z);
                keepClear(x, feet, z);
            }
        }
    }

    private void balustrade(int f) {
        final double rad = geodeRadius(f);
        for (int z = -56; z <= 56; z++) {
            for (int x = -56; x <= 56; x++) {
                final double r = Math.hypot(x, z), in = rad - 8 + .9 * noise(x, z, 11, 33);
                if (r <= in || plan.get(x, f, z) == AIR || isWay(x, f, z) || isWay(x, f + 1, z) || !open(x, f + 1, z)) {
                    continue;
                }
                boolean edge = false;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    edge |= open(x + d[0], f, z + d[1]) && open(x + d[0], f - 1, z + d[1]) && Math.hypot(x + d[0], z + d[1]) < r;
                }
                if (edge) {
                    plan.set(x, f + 1, z, WALL);
                }
            }
        }
        for (int k = 0; k < 20; k++) {
            final double a = k * Math.PI / 10 + .13, x = (rad - 7) * Math.cos(a), z = (rad - 7) * Math.sin(a);
            if (!isWay((int) Math.round(x), f + 1, (int) Math.round(z)) && !open((int) Math.round(x), f, (int) Math.round(z))) {
                put(x, f + 1, z, BASE);
                put(x, f + 2, z, TRIM);
                put(x, f + 3, z, LAMP);
            }
        }
    }

    /** Encadrement taille dans la paroi autour de chaque porte de la geode : deux colonnes, une archivolte, un medaillon. */
    private void doorways() {
        doorway(3, GROUND, 47.5);
        doorway(2, GROUND, 45);
        doorway(1, GROUND, 47.5);
        doorway(0, GROUND, 47.5);
        doorway(0, MIDDLE, 53);
        doorway(1, UPPER, 50.5);
    }

    private void doorway(int turn, int f, double dist) {
        for (int v = -7; v <= 7; v++) {
            for (int k = 1; k <= 13; k++) {
                for (int u = -2; u <= 3; u++) {
                    final double z0 = -(dist + u);
                    final int x = (int) Math.round(turn == 0 ? v : turn == 1 ? -z0 : turn == 2 ? -v : z0), z = (int) Math.round(turn == 0 ? z0 : turn == 1 ? v : turn == 2 ? -z0 : -v);
                    final double q = k > 5 ? Math.hypot(v, k - 5) : Math.abs(v);
                    if (q < 3.3) {
                        plan.set(x, f + k, z, AIR);
                    } else if (q < 4.6 && u >= -1) {
                        plan.set(x, f + k, z, k > 5 ? SILVER : k == 1 ? BASE : k == 5 ? CAPITAL : PILLAR);
                    } else if (q < 6.6 && u >= 0 && k < 12) {
                        plan.set(x, f + k, z, v == 0 && k > 9 ? MEDALLION : brick(x, f + k, z));
                    } else if (u >= -1 && Math.abs(v) < 7 && k <= 13 && k >= 12 - Math.abs(v) / 2 && q < 7.6) {
                        plan.set(x, f + k, z, SMOOTH);
                    }
                }
            }
        }
        for (int v = -3; v <= 3; v++) {
            for (int u = -3; u <= 3; u++) {
                final double z0 = -(dist + u);
                final int x = (int) Math.round(turn == 0 ? v : turn == 1 ? -z0 : turn == 2 ? -v : z0), z = (int) Math.round(turn == 0 ? z0 : turn == 1 ? v : turn == 2 ? -z0 : -v);
                if (plan.get(x, f, z) != SLAB) {
                    plan.set(x, f, z, Math.abs(v) == 3 ? TILES : PAVING);
                }
                keepClear(x, f, z);
                keepClear(x, f + 1, z);
            }
        }
    }

    private void geodeFloor() {
        final double rad = 46;
        around(0, GROUND - 1, 0, rad + 2, 2, rad + 2, (x, y, z) -> {
            final double r = Math.hypot(x, z), a = Math.atan2(z, x), spoke = Math.abs(Math.sin(2 * a)) * r / 2;
            if (y > GROUND || r > rad + 1 || isWay(x, y, z) && r > 43) {
                return KEEP;
            }
            if (y < GROUND) {
                return SMOOTH;
            }
            if (spoke < 2.4) {
                return spoke > 1.6 ? TILES : PAVING;
            }
            if (Math.abs(r - 14) < .8 || Math.abs(r - 30) < .8 || Math.abs(r - 41) < .8) {
                return TILES;
            }
            // parterres de sable et de cristaux entre les allees
            final double bed = Math.hypot(Math.abs(Math.cos(a - Math.PI / 4) * r) % 1e9, 0);
            return r > 32 && r < 39.5 && spoke > 8 && bed >= 0 ? SAND : Math.abs(r - 8) < .6 ? SILVER : r < 8 ? TILES : PAVING;
        });
        for (int i = 0; i < 4; i++) { // allees gardees libres
            for (int r = 5; r < 47; r++) {
                for (int v = -2; v <= 2; v++) {
                    keepClear(i % 2 == 0 ? (i == 0 ? r : -r) : v, GROUND, i % 2 == 0 ? v : i == 1 ? r : -r);
                }
            }
        }
        // rotonde de douze colonnes reliees par un anneau d'argent, sous le prisme
        for (int i = 0; i < 12; i++) {
            final double a = (i + .5) * Math.PI / 6;
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    final int x = (int) Math.floor(22 * Math.cos(a)) + dx, z = (int) Math.floor(22 * Math.sin(a)) + dz;
                    for (int y = 1; y <= 9; y++) {
                        plan.set(x, GROUND + y, z, y == 1 ? BASE : y == 9 ? CAPITAL : PILLAR);
                    }
                }
            }
            final double x = 22 * Math.cos(a), z = 22 * Math.sin(a);
            prism(x, GROUND + 11, z, x * 1.05, GROUND + 15 + i % 3, z * 1.05, 1, i % 3 == 0 ? CYAN : i % 3 == 1 ? MAGENTA : AMBER, .6, true);
        }
        around(0, GROUND + 9, 0, 25, 3, 25, (x, y, z) -> {
            final double r = Math.hypot(x, z), a = Math.atan2(z, x), arc = Math.abs((a * 6 / Math.PI - .5) - Math.round(a * 6 / Math.PI - .5)) * 11.5;
            final int k = y - GROUND;
            if (Math.abs(r - 22) > 1.25) {
                return KEEP;
            }
            return k == 11 ? SMOOTH : k == 10 ? SILVER : k == 9 && arc < 3.2 || k == 8 && arc < 2.2 ? open(x, y, z) ? SMOOTH : KEEP : KEEP;
        });
        for (int i = 0; i < 12; i++) { // lampes au milieu de chaque arc
            final double a = i * Math.PI / 6;
            put(22 * Math.cos(a), GROUND + 9, 22 * Math.sin(a), LAMP);
        }
        // estrade au centre, ouverte en marches de demi-dalles
        for (int i = 0; i < 3; i++) {
            final int k = i;
            around(0, GROUND + 1 + i, 0, 7, 0, 7, (x, y, z) -> {
                final double r = Math.hypot(x, z);
                return r > 6.6 - k * 1.7 ? KEEP : r > 5.6 - k * 1.7 ? SLAB : k == 2 ? MEDALLION : SMOOTH;
            });
        }
        plan.places.put("focus", new BlockPos(0, GROUND + 4, 0));
        for (int i = 0; i < 46; i++) {
            final double a = random.nextDouble() * 2 * Math.PI, r = 33 + random.nextDouble() * 6, x = r * Math.cos(a), z = r * Math.sin(a);
            if (plan.get((int) Math.round(x), GROUND, (int) Math.round(z)) == SAND && open((int) Math.round(x), GROUND + 1, (int) Math.round(z))) {
                final double l = 2 + random.nextDouble() * (i % 4 == 0 ? 8 : 3);
                prism(x, GROUND, z, x + bend(l), GROUND + l, z + bend(l), .7 + l * .1, i % 3 == 0 ? VIOLET : i % 3 == 1 ? CYAN : WHITE, .6, false);
            }
        }
        for (int i = 0; i < 260; i++) {
            final int x = random.nextInt(-40, 41), z = random.nextInt(-40, 41);
            if (plan.get(x, GROUND, z) == SAND && open(x, GROUND + 1, z)) {
                plan.set(x, GROUND + 1, z, i % 3 == 0 ? cluster(i % 2 == 0 ? CYAN : VIOLET) : SPROUTS);
            }
        }
        for (double[] k : new double[][]{{14, 8}, {30, 20}, {41, 28}}) {
            for (int i = 0; i < k[1]; i++) {
                final double a = (i + .5) * 2 * Math.PI / k[1];
                put(k[0] * Math.cos(a), GROUND, k[0] * Math.sin(a), LAMP);
            }
        }
        // ponts de lumiere entre les corniches et l'anneau qui entoure le prisme
        lightWay(MIDDLE, "cyan", new double[]{Math.PI * .75, -.3, -Math.PI / 2});
        lightWay(UPPER, "magenta", new double[]{Math.PI * .5, -Math.PI * .75, 0});
    }

    private void lightWay(int f, String color, double[] angles) {
        final short c = b(color + "_light_bridge");
        final double rad = geodeRadius(f) - 7;
        around(0, f, 0, rad + 1, 0, rad + 1, (x, y, z) -> {
            final double r = Math.hypot(x, z);
            boolean on = r >= 9.3 && r <= 12.6;
            for (double a : angles) {
                final double u = x * Math.cos(a) + z * Math.sin(a), v = z * Math.cos(a) - x * Math.sin(a);
                on |= u > 9 && u < rad + 1 && Math.abs(v) < 1.6;
            }
            return on && open(x, y, z) ? c : KEEP;
        });
        for (double a : angles) { // garde-corps ouvert la ou le pont arrive
            for (int v = -1; v <= 1; v++) {
                for (double r = rad - 3; r < rad + 3; r += .5) {
                    final int x = (int) Math.round(r * Math.cos(a) - v * Math.sin(a)), z = (int) Math.round(r * Math.sin(a) + v * Math.cos(a));
                    final short here = plan.get(x, f + 1, z);
                    if (here == WALL || here == BASE) {
                        for (int k = 1; k < 4; k++) {
                            plan.set(x, f + k, z, AIR);
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ entree et salles du rez-de-chaussee
    private void entrance() {
        corridor(4.4, 9, new double[]{0, GROUND + 1, 44}, new double[]{0, GROUND + 1, 50}, new double[]{0, 71, 57}, new double[]{0, 71, 64.4});
        for (int side = -1; side <= 1; side += 2) { // deux alcoves face a face, l'une pour la pierre d'eveil
            final int s = side;
            around(side * 7, 73, 60, 4, 5, 3, (x, y, z) -> {
                final double q = Math.abs(z - 60);
                final int k = y - 70, out = Math.abs(x);
                if (out < 5 || q > 3 || k < 0 || k > 6) {
                    return KEEP;
                }
                return q <= 1.9 && out < 9 && (k <= 3 || k == 4 && q < 1.5 || k == 5 && q < 1) ? k == 0 ? TILES : AIR : out < 6 ? q < 3 ? SILVER : KEEP : out == 9 && k > 0 ? PANEL : brick(x, y, z);
            });
            plan.set(s * 8, 74, 60, LAMP);
            plan.set(s * 8, 71, 60, side < 0 ? AIR : SMOOTH);
        }
        prism(8, 71, 60, 8, 74, 60, .7, CYAN, .5, true);
        plan.places.put("waking_entrance", new BlockPos(-8, 71, 60));
        plan.gates.put("entrance", new BlockPos(0, 71, 62));
    }

    private void groundRooms() {
        // salle d'audience a l'est, petite geode a filons au nord
        room(72, GROUND, 0, 15, 8, 17, 8, Math.PI / 8, MEDALLION);
        corridor(3, 7, new double[]{44, GROUND + 1, 0}, new double[]{57.6, GROUND + 1, 0});
        around(0, GROUND + 4, -70, 15, 13, 14, (x, y, z) -> {
            final double d = Math.sqrt(x * x / 144.0 + Math.pow((y - GROUND - 3) / 9.0, 2) + (z + 70) * (z + 70) / 121.0) + .09 * noise(x, y, z, 6, 44);
            return d > 1.22 ? KEEP : d > 1 || y <= GROUND - 1 ? noise(x, y, z, 4, 45) > .25 ? VIOLET : SHELL : y == GROUND ? noise(x, z, 5, 46) > 0 ? SAND : SHELL : AIR;
        });
        corridor(2, 5, new double[]{0, GROUND + 1, -44}, new double[]{0, GROUND + 1, -61});
        plan.gates.put("veins", new BlockPos(0, GROUND + 1, -58));
        plan.places.put("veins", new BlockPos(0, GROUND + 1, -70));
    }

    private void furnishGround() {
        for (int i = 0; i < 5; i++) {
            for (int s = -1; s <= 1; s += 2) {
                column(62 + i * 4.4, GROUND, s * (6.5 + (i == 0 || i == 4 ? -.5 : 1.5)), 6, LAMP);
            }
        }
        for (int i = 0; i < 3; i++) { // trone sur trois marches
            final int k = i;
            around(82, GROUND + 1 + i, 0, 7, 0, 7, (x, y, z) -> {
                final double r = Math.hypot(x - 84, z);
                return !open(x, y, z) || r > 7.6 - k * 1.8 ? KEEP : r > 6.6 - k * 1.8 ? SLAB : SMOOTH;
            });
        }
        throne(83, GROUND + 3, 0, -1, 1);
        queen(this, 64, GROUND, -9.5, "south", 1, CYAN);
        queen(this, 64, GROUND, 9.5, "north", 1, MAGENTA);
        chandelier(71, 0, GROUND + 9, 4, MAGENTA);
        plan.set(74, GROUND + 1, -12, b("minecraft:chest[facing=south]"));
        plan.set(74, GROUND + 1, 12, b("minecraft:chest[facing=north]"));
        final String[] ores = {"rich_rift_ore", "rift_gold_ore", "ember_crystal_ore", "rift_redstone_ore"};
        for (int i = 0; i < 90; i++) {
            final double a = random.nextDouble() * 2 * Math.PI, e = random.nextDouble() * 1.5 - .3, x = 12.4 * Math.cos(a) * Math.cos(e), z = -70 + 11.4 * Math.sin(a) * Math.cos(e), y = GROUND + 3 + 9.4 * Math.sin(e);
            if (i < 40) {
                for (int k = 0; k < 4; k++) {
                    final int ix = (int) Math.round(x) + random.nextInt(2), iy = (int) Math.round(y) + random.nextInt(2), iz = (int) Math.round(z) + random.nextInt(2);
                    if (plan.get(ix, iy, iz) == SHELL && iy > GROUND) {
                        plan.set(ix, iy, iz, b(ores[i % 4]));
                    }
                }
            } else if (!isWay((int) x, GROUND + 1, (int) z) && z < -63) {
                prism(x * 1.15, y + .15 * (y - 74), z - .15 * (70 + z), x * .7, y * .7 + 74 * .3, -70 + (z + 70) * .7, 1, i % 2 == 0 ? VIOLET : CYAN, .7, true);
            }
        }
        for (int i = 0; i < 40; i++) {
            putOpen(random.nextInt(-9, 10), GROUND + 1, -70 + random.nextInt(-7, 8), i % 2 == 0 ? cluster(VIOLET) : SPROUTS);
        }
    }

    /** Trone a dossier de prismes ; {@code up} vaut -1 quand il pend la tete en bas. */
    private void throne(int x, int y, int z, int face, int up) {
        for (int dz = -2; dz <= 2; dz++) {
            plan.set(x, y + up, z + dz, Math.abs(dz) == 2 ? SILVER : SMOOTH);
            plan.set(x - face, y + up, z + dz, SMOOTH);
            plan.set(x - face, y + 2 * up, z + dz, SMOOTH);
            if (Math.abs(dz) == 2) {
                plan.set(x, y + 2 * up, z + dz, SILVER);
            }
        }
        for (int dz = -3; dz <= 3; dz++) {
            final double l = 8 - Math.abs(dz) * 1.3;
            prism(x - face, y + up, z + dz * .8, x - face * 1.6, y + up * l, z + dz * 1.25, .85, dz == 0 ? WHITE : dz % 2 == 0 ? CYAN : MAGENTA, .55, false);
        }
    }

    /** Statue de la Reine : robe en prisme, buste, couronne et sceptre ({@code hand} : cote du sceptre). */
    static void queen(CrystalBrush b, double px, int f, double pz, String facing, int hand, short color) {
        final int x = (int) Math.round(px), z = (int) Math.round(pz);
        final int fx = facing.equals("east") ? 1 : facing.equals("west") ? -1 : 0, fz = facing.equals("south") ? 1 : facing.equals("north") ? -1 : 0;
        final int sx = -fz * hand, sz = fx * hand;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                b.plan.set(x + dx, f + 1, z + dz, CHISELED);
                b.plan.set(x + dx, f + 2, z + dz, dx == 0 || dz == 0 ? SMOOTH : SLAB);
            }
        }
        b.plan.set(x, f + 3, z, SMOOTH);
        b.plan.set(x, f + 4, z, SMOOTH);
        b.plan.set(x, f + 5, z, SILVER);
        b.plan.set(x, f + 6, z, SMOOTH);
        b.plan.set(x, f + 7, z, cluster(color));
        b.plan.set(x + sx, f + 5, z + sz, WALL);
        b.plan.set(x - sx, f + 5, z - sz, WALL);
        b.plan.set(x - sx, f + 4, z - sz, WALL);
        for (int k = 3; k <= 6; k++) { // sceptre
            b.plan.set(x + 2 * sx, f + k, z + 2 * sz, k == 6 ? color : k == 5 ? TRIM : WALL);
        }
        b.plan.set(x + 2 * sx, f + 7, z + 2 * sz, cluster(color));
        b.plan.set(x + 2 * sx, f + 2, z + 2 * sz, WALL);
        b.plan.set(x + 2 * sx, f + 1, z + 2 * sz, SMOOTH);
    }

    // ------------------------------------------------------------------ sommet
    private static double dome(double x, double y, double z) {
        return Math.sqrt((x * x + z * z) / 1089.0 + Math.pow((y - ARENA) / 27.0, 2));
    }

    private static double bowl(double x, double y, double z, double r, double h) {
        return Math.sqrt((x * x + z * z) / (r * r) + Math.pow((y - ARENA) / h, 2));
    }

    /** Arene ronde de 60 blocs : sol de verre, verriere fermee sur un mur bas ; dessous, la cuvette de la salle a l'envers. */
    private void arena() {
        around(0, ARENA, 0, 36, 29, 36, (x, y, z) -> {
            final double r = Math.hypot(x, z), a = Math.atan2(z, x);
            if (y < ARENA) {
                if (bowl(x, y, z, 31.3, 18) <= 1) {
                    return AIR;
                }
                final double d = bowl(x, y, z, 34, 21);
                if (d > 1) {
                    return KEEP;
                }
                final boolean floor = bowl(x, y + 1, z, 31.3, 18) <= 1;
                return !floor ? brick(x, y, z) : r < 3.5 && plan.get(x, y, z) == AIR ? GLASS : Math.abs(r - 9) < .8 || Math.abs(r - 18) < .8 ? TILES
                        : Math.abs(Math.sin(a * 3)) * r / 3 < .7 && r > 9 ? SILVER : PAVING;
            }
            if (y == ARENA) {
                if (r > 34.4) {
                    return KEEP;
                }
                return r > 27.6 ? r > 31 ? SMOOTH : PAVING : r > 26.5 ? SILVER : Math.abs(r - 9) < .6 || Math.abs(r - 18) < .6 || Math.abs(Math.sin(a * 3)) * r / 3 < .7 && r > 9 ? TILES : FLOOR_GLASS;
            }
            final double d = dome(x, y, z);
            if (d > 1.02) {
                return y < ARENA + 5 && r < 35.4 && r > 31 ? brick(x, y, z) : KEEP;
            }
            if (d < .955) {
                return AIR;
            }
            if (y < ARENA + 5) {
                return y == ARENA + 1 ? SMOOTH : y == ARENA + 4 ? PANEL : brick(x, y, z);
            }
            return Math.abs(Math.sin(a * 6)) * r / 6 < .75 ? SILVER : y == ARENA + 11 || y == ARENA + 20 || r < 3.4 ? SILVER : GLASS;
        });
        // lampes prises dans le sol de verre et dans la cuvette, en rosace
        final double[][] rings = {{0, 1}, {9, 6}, {18, 12}, {26.5, 18}};
        for (double[] k : rings) {
            for (int i = 0; i < k[1]; i++) {
                final double a = (i + .5) * 2 * Math.PI / k[1], x = k[0] * Math.cos(a), z = k[0] * Math.sin(a);
                put(x, ARENA, z, k[1] == 1 ? MEDALLION : LAMP);
                if (k[1] > 1 && k[0] < 20) {
                    int y = ARENA - 20;
                    while (!open((int) Math.round(x), y, (int) Math.round(z))) {
                        y++;
                    }
                    put(x, y - 1, z, LAMP);
                }
            }
        }
        plan.places.put("queen", new BlockPos(0, ARENA + 1, 0));
    }

    /** Antichambre au sud et salle de la table a facettes au nord, sous le rebord du plateau ; un passage descend vers la salle a l'envers. */
    private void summitRooms() {
        for (int side = -1; side <= 1; side += 2) { // butte de roche sur chaque salle : rien ne depasse nu
            final int s = side;
            around(0, 161, side * 47, 17, 14, 16, (x, y, z) -> {
                final double d = Math.sqrt(x * x / 170.0 + (z - s * 47) * (z - s * 47) / 150.0 + Math.pow((y - 152) / 17.5, 2)) + .1 * noise(x, y, z, 6, 91);
                return d > 1 || !open(x, y, z) || Math.hypot(x, z) < 35 ? KEEP : b((y / 3) % 2 == 0 ? "white_banded_stone" : "pink_banded_stone");
            });
        }
        room(0, CROWN_ROOMS, 47, 8, 5, 11, 8, Math.PI / 8, CHISELED);
        room(0, CROWN_ROOMS, -48, 9.5, 5, 12, 6, Math.PI / 6, MEDALLION);
        corridor(2.6, 6, new double[]{0, CROWN_ROOMS + 1, 41}, new double[]{0, CROWN_ROOMS + 1, 40.5}, new double[]{0, ARENA + 1, 32}, new double[]{0, ARENA + 1, 29});
        corridor(2.2, 5, new double[]{0, CROWN_ROOMS + 1, -40.5}, new double[]{0, CROWN_ROOMS + 1, -40}, new double[]{0, ARENA + 1, -31.5}, new double[]{0, ARENA + 1, -29});
        plan.gates.put("arena", new BlockPos(0, ARENA + 1, 31));
        plan.gates.put("reward", new BlockPos(0, ARENA + 1, -31));
        plan.places.put("waking_arena", new BlockPos(-5, CROWN_ROOMS + 1, 48));
        // sortie de la salle a l'envers : du bord de la cuvette vers la salle du nord
        final double x = -13, z = -21.5, y = Math.ceil(ARENA - 18 * Math.sqrt(1 - Math.pow(Math.hypot(x, z) / 31.3, 2)));
        corridor(1.8, 4, new double[]{x, y, z}, new double[]{-17, y, -30}, new double[]{-15, CROWN_ROOMS + 1, -42}, new double[]{-7.5, CROWN_ROOMS + 1, -47});
        plan.gates.put("inverted_exit", new BlockPos(-17, (int) y, -30));
    }

    private void furnishSummit() {
        chandelier(0, 47, CROWN_ROOMS + 5, 3, VIOLET);
        for (int i = 0; i < 4; i++) {
            final double a = Math.PI / 4 + i * Math.PI / 2;
            column(5.6 * Math.cos(a), CROWN_ROOMS, 47 + 5.6 * Math.sin(a), 4, LAMP);
        }
        // table a facettes : socle, plateau de prismes, quatre coffres pour les combattants
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                plan.set(dx, CROWN_ROOMS + 1, -49 + dz, dx == 0 && dz == 0 ? CHISELED : SLAB);
            }
        }
        plan.set(0, CROWN_ROOMS + 2, -49, MEDALLION);
        plan.set(0, CROWN_ROOMS + 3, -49, cluster(MAGENTA));
        plan.places.put("facet_table", new BlockPos(0, CROWN_ROOMS + 2, -49));
        for (int i = 0; i < 4; i++) {
            putOpen(-4.5 + i * 3, CROWN_ROOMS + 1, -54.5, b("minecraft:chest[facing=south]"));
        }
        for (int i = 0; i < 6; i++) {
            final double a = i * Math.PI / 3;
            if (column(7 * Math.cos(a), CROWN_ROOMS, -48 + 7 * Math.sin(a), 4, KEEP)) {
                put(7 * Math.cos(a), CROWN_ROOMS + 5, -48 + 7 * Math.sin(a), i % 2 == 0 ? CYAN : MAGENTA);
            }
        }
        chandelier(0, -48, CROWN_ROOMS + 5, 3, MAGENTA);
        // arene : douze lampadaires, trois miroirs et quatre voiles contre le mur
        for (int i = 0; i < 12; i++) {
            final double a = i * Math.PI / 6 + .26;
            column(29.6 * Math.cos(a), ARENA, 29.6 * Math.sin(a), 3, LAMP);
        }
        final double[] mirrors = {Math.PI * .95, Math.PI * 1.5, Math.PI * .05};
        for (int i = 0; i < 3; i++) {
            final double c = Math.cos(mirrors[i]), s = Math.sin(mirrors[i]), x = 23.5 * c, z = 23.5 * s;
            for (double q = -3.2; q <= 3.2; q += .3) {
                for (double v = -3.2; v <= 3.2; v += .3) {
                    final double r = Math.hypot(q, v);
                    if (r < 3.2) {
                        put(x - s * q, ARENA + 5 + v, z + c * q, r > 2.3 ? SILVER : MIRROR);
                    }
                }
            }
            put(x, ARENA + 1, z, BASE);
            put(x, ARENA + 2, z, CAPITAL);
            plan.places.put("arena_mirror_" + (i + 1), new BlockPos((int) Math.round(x), ARENA + 1, (int) Math.round(z)));
        }
        final double[] veils = {.75, 2.4, 3.95, 5.5};
        for (int i = 0; i < 4; i++) {
            final double c = Math.cos(veils[i]), s = Math.sin(veils[i]);
            final boolean alongX = Math.abs(s) > Math.abs(c);
            for (double q = -3; q <= 3; q += .4) {
                final double x = 25.5 * c - s * q, z = 25.5 * s + c * q;
                for (int k = 1; k <= 6; k++) {
                    put(x, ARENA + k, z, k == 6 ? SILVER : Math.abs(q) > 2.5 ? k == 1 ? BASE : k == 5 ? CAPITAL : PILLAR : b((i % 2 == 0 ? "cyan" : "magenta") + "_light_veil[axis=" + (alongX ? "x" : "z") + "]"));
                }
            }
            plan.places.put("arena_veil_" + (i + 1), new BlockPos((int) Math.round(25.5 * c), ARENA + 1, (int) Math.round(25.5 * s)));
        }
    }

    /** Sous le sol de verre : le trone et les colonnes pendent la tete en bas. */
    private void invertedHall() {
        for (int i = 0; i < 12; i++) {
            final double a = i * Math.PI / 6 + .26, x = 27.5 * Math.cos(a), z = 27.5 * Math.sin(a);
            for (int q = 1; q <= 4; q++) {
                putOpen(x, ARENA - q, z, q == 1 ? BASE : q == 4 ? LAMP : PILLAR);
            }
        }
        for (int i = 0; i < 3; i++) {
            final int k = i;
            around(0, ARENA - 1 - i, 0, 7, 0, 7, (x, y, z) -> Math.hypot(x, z) < 6 - k * 1.4 ? SMOOTH : KEEP);
        }
        throne(0, ARENA - 3, 0, -1, -1);
        for (int i = 0; i < 40; i++) {
            final double a = i * 2.4, r = 22 + random.nextDouble() * 8, y = ARENA - 18 * Math.sqrt(1 - Math.pow(r / 31.3, 2)), l = 2 + random.nextDouble() * 4, x = r * Math.cos(a), z = r * Math.sin(a);
            if (Math.hypot(x + 13, z + 21.5) > 5) {
                prism(x * 1.05, y - 2, z * 1.05, x * .93, y + l, z * .93, 1, i % 3 == 0 ? CYAN : i % 3 == 1 ? MAGENTA : VIOLET, .6, true);
            }
        }
        plan.places.put("reflection", new BlockPos(0, ARENA - 18, 4));
    }

    // ------------------------------------------------------------------ montee
    private static final double CLIMB_FROM = -2.05, CLIMB_SWEEP = 2.66;

    /** Escalier tournant dans la roche, de la corniche ambre a l'antichambre ; trois paliers vitres regardent la geode d'en haut. */
    private void ascent() {
        final double[][] path = new double[42][];
        path[0] = new double[]{47.5 * Math.cos(CLIMB_FROM), UPPER + 1, 47.5 * Math.sin(CLIMB_FROM)};
        for (int i = 0; i < 40; i++) {
            final double t = i / 39.0, a = CLIMB_FROM - CLIMB_SWEEP * t, r = table(t, 0, 62, .12, 62, .5, 54, 1, 47);
            // paliers : la pente s'arrete un moment a un quart, a la moitie et aux trois quarts
            final double rise = Math.min(1, t * 1.06), y = UPPER + 1 + (CROWN_ROOMS - UPPER) * clamp((rise - .06) / .94 + .018 * Math.sin(rise * 8 * Math.PI));
            path[i + 1] = new double[]{r * Math.cos(a), y, r * Math.sin(a)};
        }
        path[41] = new double[]{7, CROWN_ROOMS + 1, 47};
        corridor(2.6, 6, path);
        plan.gates.put("ascent", new BlockPos((int) Math.round(58 * Math.cos(CLIMB_FROM)), UPPER + 1, (int) Math.round(58 * Math.sin(CLIMB_FROM))));
        for (double t : new double[]{.3, .5}) {
            final double a = CLIMB_FROM - CLIMB_SWEEP * t, r = table(t, 0, 62, .12, 62, .5, 54, 1, 47), c = Math.cos(a), s = Math.sin(a);
            final double y = path[(int) Math.round(t * 39) + 1][1];
            // baie vers la geode, fermee par une resille de verre
            for (double q = r - 2; q > 30; q -= .4) {
                boolean out = false;
                for (double v = -2.2; v <= 2.2; v += .4) {
                    for (int k = 1; k <= 4; k++) {
                        final int x = (int) Math.round(q * c - v * s), z = (int) Math.round(q * s + v * c), h = (int) Math.floor(y) + k;
                        final boolean frame = Math.abs(v) > 1.7 || k == 4;
                        if (q > r - 3.4) {
                            plan.set(x, h, z, frame ? SILVER : GLASS);
                        } else if (plan.get(x, h, z) != AIR) {
                            plan.set(x, h, z, AIR);
                        } else if (k == 2 && Math.abs(v) < .3 && q < geodeRadius(h) - 1) {
                            out = true;
                        }
                    }
                }
                if (out) {
                    break;
                }
            }
        }
    }

    // ------------------------------------------------------------------ visite
    private void stop(String id, String fr, String en, double x, int feet, double z, double lookX, double lookZ) {
        plan.stops.add(new CrystalPlan.Stop(id, fr, en, new BlockPos((int) Math.round(x), feet, (int) Math.round(z)), (float) Math.toDegrees(Math.atan2(-(lookX - x), lookZ - z))));
    }

    private void stops() {
        stop("canyon", "Canyon d'arrivée", "Canyon", CrystalMountain.canyon(125), CrystalMountain.canyonFloor(125) + 1, 125, CrystalMountain.canyon(110), 110);
        stop("portal", "Portail", "Portal", 0, CrystalMountain.canyonFloor(84) + 1, 84, 0, 60);
        stop("geode", "Grande géode", "Great geode", 0, GROUND + 1, 38, 0, 0);
        stop("audience", "Salle d'audience", "Audience room", 60, GROUND + 1, 0, 80, 0);
        stop("veins", "Petite géode à filons", "Vein geode", 0, GROUND + 1, -62, 0, -75);
        stop("middle", "Corniche du milieu", "Middle ledge", 0, MIDDLE + 1, -47, 0, 0);
        stop("upper", "Corniche du haut", "Upper ledge", 45, UPPER + 1, 0, 0, 0);
        stop("antechamber", "Antichambre de l'arène", "Arena antechamber", 0, CROWN_ROOMS + 1, 48, 0, 30);
        stop("arena", "Arène de la Reine", "Queen's arena", 0, ARENA + 1, 27, 0, 0);
        stop("facet_table", "Salle de la table à facettes", "Facet table room", 0, CROWN_ROOMS + 1, -42, 0, -50);
        stop("inverted", "Salle à l'envers", "Inverted hall", 5, 141, 9, 0, 0);
    }
}
