package team.useless.therift.dimension.abyss;

import static team.useless.therift.dimension.abyss.AbyssStyle.ABYSS;
import static team.useless.therift.dimension.abyss.AbyssStyle.CRYSTAL;
import static team.useless.therift.dimension.abyss.AbyssStyle.FOREST;
import static team.useless.therift.dimension.abyss.AbyssStyle.KNOT;
import static team.useless.therift.dimension.abyss.AbyssStyle.NERVE;
import static team.useless.therift.dimension.abyss.AbyssStyle.REEF;

import team.useless.therift.dimension.abyss.AbyssBuild.Decor;
import team.useless.therift.dimension.abyss.AbyssBuild.Path;
import team.useless.therift.dimension.abyss.AbyssBuild.Room;
import team.useless.therift.dimension.abyss.AbyssBuild.Shape;

/**
 * Acts 2 and 3: the spiral gallery, the three swallowed worlds (seven rooms each), the node of worlds, the nerve, the final arena and
 * the chamber at the bottom. The swallowed crystals are provisional: their dungeon does not exist yet.
 */
final class AbyssWorlds {
    static final int ARENA_Y = 26;
    private static final int W = 5;
    private static final int H = 6;
    private final AbyssBuild b;
    private Path nerve;

    AbyssWorlds(AbyssBuild build) {
        b = build;
    }

    private Room room(String id, String fr, String en, int x, int y, int z, int rx, int rz, int h, AbyssStyle style, Shape shape, double ex, double ez, Decor decor) {
        final Room r = new Room(id, fr, en, x, y, z, rx, rz, h, style, shape, decor);
        r.ex = ex;
        r.ez = ez;
        b.rooms.add(r);
        return r;
    }

    private void chain(AbyssStyle style, Room... rooms) {
        for (int i = 0; i + 1 < rooms.length; i++) {
            b.link(rooms[i], rooms[i + 1], W, H, style);
        }
    }

    void declare() {
        final Room hole = room("fall", "Le trou", "The Fall", 0, 70, 0, 12, 12, 6, ABYSS, Shape.ROUND, 0, 1, this::fall).low(4);
        spiral(hole);
        reef();
        forest();
        crystals();
        knot();
        arena();
    }

    /** Spiral gallery: from the hole, a full turn around the final arena (north, west, south, east). */
    private void spiral(Room hole) {
        final double[] pts = new double[3 * 27];
        pts[0] = 0;
        pts[1] = 70;
        pts[2] = -10;
        pts[3] = 0;
        pts[4] = 69;
        pts[5] = -44;
        for (int i = 0; i < 25; i++) {
            final double t = i / 24.0;
            final double a = Math.toRadians(-90 - 325 * t);
            pts[6 + 3 * i] = 69 * Math.cos(a);
            pts[7 + 3 * i] = spiralY(325 * t);
            pts[8 + 3 * i] = 69 * Math.sin(a);
        }
        b.path(7, 8, ABYSS, pts);
    }

    /** Floor height of the spiral after {@code turned} degrees from the north. */
    private static double spiralY(double turned) {
        return 67 - 34 * turned / 325;
    }

    private static double spiralY(double x, double z) {
        final double a = Math.toDegrees(Math.atan2(z, x));
        return spiralY(((-90 - a) % 360 + 360) % 360);
    }

    /** From the spiral, at point (x, z), to a room. */
    private void fromSpiral(Room r, AbyssStyle style, double x, double z, double x1, double z1) {
        final double y = Math.round(spiralY(x, z) * 2) / 2.0;
        b.enter(r, W, H, style, x, y, z, x1, y, z1);
    }

    private void fall(Room r) {
        // under the central eye: this is where you fall when it draws back
        b.disc(r.x, r.y, r.z, 5, "abyss_dungeon_tiles");
        b.disc(r.x, r.y, r.z, 2.5, "abyss_eyelid");
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (Math.hypot(x, z) < 5) {
                    b.set(x, r.y + 6, z, Math.hypot(x, z) < 4 ? "abyss_eyelid" : "abyss_eyelid_rim");
                }
            }
        }
    }

    // ------------------------------------------------------------------ the swallowed reef (west)
    private void reef() {
        final int y = 55;
        final Room a = room("reef_shore", "Récif avalé", "Swallowed Reef", -106, y, 0, 20, 19, 17, REEF, Shape.CAVE, 1, 0, this::shore).low(6).rough(0.8);
        final Room d = room("reef_twins", "Bassins jumeaux", "Twin Basins", -106, y, -48, 17, 17, 14, REEF, Shape.OCTAGON, 0, 1, this::twinBasins);
        final Room e = room("reef_curtains", "Les rideaux", "The Curtains", -154, y, -48, 17, 17, 14, REEF, Shape.HALL, 1, 0, this::curtains);
        final Room f = room("reef_wheels", "Roues brûlantes", "Burning Wheels", -154, y, 0, 17, 17, 16, REEF, Shape.ROUND, 0, -1, this::wheels);
        final Room g = room("reef_ball", "La boule sur le pont", "The Ball on the Bridge", -154, y, 48, 18, 16, 13, REEF, Shape.HALL, 0, -1, this::ball);
        final Room k = room("reef_crab", "Le crabe aux cloches", "The Crab and the Bells", -106, y, 50, 20, 19, 16, REEF, Shape.ROUND, -1, 0, this::crab).low(6).ribs(12);
        final Room s = room("reef_secret", "Épave de nacre", "The Pearl Wreck", -130, y - 1, -24, 9, 8, 8, REEF, Shape.CAVE, 1, 0, this::wreck).low(3).rough(0.9);
        fromSpiral(a, REEF, -68, 0, -73, 0);
        chain(REEF, a, d, e, f, g);
        b.linkFrom(g, 12, k, W, H, REEF);
        fromSpiral(k, REEF, -44, 53, -56, 52);
        b.path(3, 4, REEF, s.x + 6, y - 1, -24, -118, y - 0.5, -28, -114, y, -34);
    }

    private void shore(Room r) {
        b.patches(r, 0.0, 70, "reef_sand");
        b.patches(r, 0.62, 71, "shell_gravel");
        b.patches(r, 0.7, 72, "golden_moss_block");
        // shallow sea inlet
        b.pit(r, 2, "reef_sand", (x, z) -> Math.abs(z - 7 - 3 * Math.sin(x / 5.0)) < 3.4 && Math.abs(x) < 15);
        flood(r, r.y - 1, r.y - 1);
        // half-sunken temple
        for (int i = 0; i < 5; i++) {
            final int x = r.x - 12 + i * 5;
            final int h = 5 + (int) (b.rnd(x, 0, 1) * 6);
            b.bigColumn(x, r.y + 1, r.z - 9, r.y + h, 1.1, REEF);
        }
        b.box(r.x - 13, r.y + 1, r.z - 13, r.x + 9, r.y + 1, r.z - 11, "reef_dungeon_paving");
        final String[] corals = {"rose_coral_block", "amber_coral_block", "turquoise_coral_block"};
        for (int i = 0; i < 11; i++) {
            final int x = r.x + b.random.nextInt(-15, 16);
            final int z = r.z + b.random.nextInt(-13, 15);
            if (b.dist(r, x, z, 0) < 0.86 && b.c.full(x, r.y, z) && b.c.air(x, r.y + 1, z)) {
                coral(x, r.y + 1, z, 3 + b.random.nextInt(5), corals[i % 3]);
            }
        }
        b.scatter(r, 0.2, 73, "rose_coral", "amber_coral", "turquoise_coral", "golden_reef_flower", "blue_reef_flower");
        b.stop("reef", "Le récif avalé", "The Swallowed Reef", r.x + 14, r.y + 1, r.z, r.x - 8, r.z - 2);
    }

    private void coral(int x, int y, int z, int h, String block) {
        for (int k = 0; k < h; k++) {
            b.set(x, y + k, z, block);
        }
        for (int i = 0; i < 4; i++) {
            final int dx = i == 0 ? 1 : i == 1 ? -1 : 0;
            final int dz = i == 2 ? 1 : i == 3 ? -1 : 0;
            final int from = 1 + (int) (b.rnd(x + i, y, z) * (h - 1));
            b.put(x + dx, y + from, z + dz, block);
            b.put(x + dx * 2, y + from, z + dz * 2, block);
            b.put(x + dx * 2, y + from + 1, z + dz * 2, block);
        }
    }

    /** Fills the empty cells of the room between two heights with still water. */
    private void flood(Room r, int y0, int y1) {
        for (int x = r.x - r.rx; x <= r.x + r.rx; x++) {
            for (int z = r.z - r.rz; z <= r.z + r.rz; z++) {
                for (int y = y0; y <= y1; y++) {
                    if (b.c.air(x, y, z)) {
                        b.set(x, y, z, "rift_water[level=0]");
                    }
                }
            }
        }
    }

    private void twinBasins(Room r) {
        b.pit(r, 5, "reef_dungeon_tiles", (x, z) -> Math.hypot(Math.abs(x) - 7.5, z * 0.75) < 5);
        for (int x = r.x - 14; x <= r.x + 14; x++) {
            for (int z = r.z - 8; z <= r.z + 8; z++) {
                final int top = x < r.x ? r.y - 1 : r.y - 3;
                for (int y = r.y - 4; y <= top; y++) {
                    if (b.c.air(x, y, z)) {
                        b.set(x, y, z, "rift_water[level=0]");
                    }
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            final int x = r.x + (int) (s * 7.5);
            b.box(x - 1, r.y + 1, r.z - 11, x + 1, r.y + 3, r.z - 9, "reef_dungeon_bricks");
            b.set(x, r.y + 2, r.z - 9, "reef_medallion");
            b.box(x - 1, r.y + 4, r.z - 11, x + 1, r.y + 4, r.z - 9, "reef_bronze_trim");
            b.bigColumn(x + s * 5, r.y + 1, r.z + 9, r.y + 9, 1.1, REEF);
        }
        b.box(r.x, r.y - 4, r.z - 1, r.x, r.y, r.z + 1, "reef_bronze");
    }

    private void curtains(Room r) {
        // three cascades screen three niches
        for (int s = -9; s <= 9; s += 9) {
            final int[] q = b.at(r, 9, s);
            b.disc(q[0], r.y + 1, q[1], 2, "smooth_reef_dungeon_stone");
            b.pedestal(q[0], r.y + 2, q[1], REEF, s == 0 ? "abyss_eye_iris_light" : "reef_medallion");
            for (int o = -4; o <= 4; o += 8) {
                final int[] p = b.at(r, 7, s + o / 2 * 2 / 2);
                b.column(p[0], r.y + 1, p[1], r.y + 9, REEF);
            }
            for (int o = -2; o <= 2; o++) {
                final int[] p = b.at(r, 6, s + o);
                b.set(p[0], r.y + 10, p[1], "reef_bronze_trim");
                b.set(p[0], r.y, p[1], "reef_grille");
                b.set(p[0], r.y - 1, p[1], "reef_dungeon_bricks");
            }
        }
        b.pit(r, 2, "reef_dungeon_tiles", (x, z) -> {
            final int f = (int) Math.round(-x * r.ex - z * r.ez);
            return f >= 1 && f <= 4 && Math.abs(x * r.ez - z * r.ex) < 13;
        });
        flood(r, r.y - 1, r.y - 1);
    }

    private void wheels(Room r) {
        // three bronze wheels lying flat, small, medium, large
        final int[][] w = {{-6, -7, 3}, {-3, 7, 4}, {7, 0, 6}};
        for (int[] q : w) {
            final int[] p = b.at(r, q[0], q[1]);
            for (int x = p[0] - q[2] - 1; x <= p[0] + q[2] + 1; x++) {
                for (int z = p[1] - q[2] - 1; z <= p[1] + q[2] + 1; z++) {
                    final double d = Math.hypot(x - p[0], z - p[1]);
                    if (d > q[2] + 0.5 || b.dist(r, x, z, 0) > 0.96) {
                        continue;
                    }
                    final double a = Math.atan2(z - p[1], x - p[0]) / Math.PI * 4;
                    b.set(x, r.y, z, d > q[2] - 0.7 ? "reef_bronze" : d < 1.2 ? "reef_medallion" : Math.abs(a - Math.round(a)) < 0.2 ? "reef_bronze_trim" : "reef_dungeon_tiles");
                }
            }
            b.pedestal(p[0], r.y + 1, p[1], REEF, "black_crust");
        }
        for (int i = 0; i < 6; i++) {
            final double a = Math.toRadians(i * 60 + 30);
            b.bigColumn(r.x + Math.cos(a) * 14, r.y + 1, r.z + Math.sin(a) * 14, r.y + 9, 0.9, REEF);
        }
        b.wallEye(r, b.angle(r, 0), 8, 3, 0.8);
    }

    private void ball(Room r) {
        b.pit(r, 9, "reef_sand", (x, z) -> {
            final double f = -x * r.ex - z * r.ez;
            return f > -9 && f < 9;
        });
        for (int f = -10; f <= 10; f++) {
            for (int s = -9; s <= 9; s++) {
                final boolean lane = Math.abs(s) <= 2 || Math.abs(f) < 3 && s > 0 || s >= 7;
                if (!lane) {
                    continue;
                }
                final int[] p = b.at(r, f, s);
                if (b.dist(r, p[0], p[1], 0) < 0.96) {
                    b.set(p[0], r.y, p[1], s == 0 || s == 8 ? "reef_dungeon_tiles" : "smooth_reef_dungeon_stone");
                    if (f % 6 == 0) {
                        b.box(p[0], r.y - 8, p[1], p[0], r.y - 1, p[1], "reef_dungeon_pillar");
                    }
                }
            }
        }
        final int[] q = b.at(r, -12, 8);
        b.blob(q[0], r.y + 3, q[1], 1.9, 1.9, 1.9, "reef_bronze", "reef_bronze_trim");
        final int[] p = b.at(r, 12, 0);
        b.ring(p[0], r.y, p[1], 1, 2.2, "reef_bronze_trim");
    }

    private void crab(Room r) {
        b.patches(r, 0.5, 74, "reef_sand");
        for (int i = 0; i < 4; i++) {
            final double a = Math.toRadians(i * 90 + 45);
            final int x = (int) Math.round(r.x + Math.cos(a) * 12);
            final int z = (int) Math.round(r.z + Math.sin(a) * 12);
            // bell portico, without the bell
            for (int s = -2; s <= 2; s += 4) {
                b.column(x + s, r.y + 1, z, r.y + 6, REEF);
            }
            b.box(x - 3, r.y + 7, z, x + 3, r.y + 7, z, "reef_dungeon_tiles");
            b.set(x, r.y + 7, z, "chiseled_reef_dungeon_bricks");
            b.set(x, r.y + 6, z, "reef_bronze");
            b.set(x, r.y + 5, z, "reef_bronze_trim");
        }
        b.ring(r.x, r.y, r.z, 6, 7.2, "reef_bronze_trim");
        b.disc(r.x, r.y, r.z, 2, "reef_medallion");
        b.scatter(r, 0.07, 75, "rose_coral", "bleached_coral");
        b.stop("reef_crab", "Récif avalé : le crabe", "Swallowed Reef: the Crab", r.x - 14, r.y + 1, r.z, r.x, r.z);
    }

    private void wreck(Room r) {
        b.patches(r, 0.0, 76, "reef_sand");
        // hull on its side, mother-of-pearl and broken wood
        for (int t = -6; t <= 6; t++) {
            final double w = 3 * Math.sqrt(1 - t * t / 42.0);
            for (int s = -3; s <= 3; s++) {
                if (Math.abs(s) > w) {
                    continue;
                }
                b.set(r.x + t, r.y + 1, r.z + s, Math.abs(s) > w - 1 ? "mist_planks" : "mist_slab[type=bottom]");
                if (Math.abs(s) > w - 1 && b.rnd(t, 2, s) < 0.72) {
                    b.set(r.x + t, r.y + 2, r.z + s, t % 3 == 0 ? "bone_log[axis=y]" : "mist_planks");
                }
            }
        }
        b.set(r.x, r.y + 1, r.z, "bone_planks");
        b.chest(r.x, r.y + 2, r.z, "east", "abyss_secret_reef");
    }

    // ------------------------------------------------------------------ the swallowed forest (south)
    private void forest() {
        final int y = 46;
        final Room a = room("forest_glade", "Forêt avalée", "Swallowed Forest", 0, y, 106, 20, 19, 18, FOREST, Shape.CAVE, 0, -1, this::glade).low(6).rough(0.8);
        final Room d = room("forest_song", "Le chant surveillé", "The Watched Song", -48, y, 106, 17, 17, 14, FOREST, Shape.OCTAGON, 1, 0, this::song);
        final Room e = room("forest_current", "Courant coupé en deux", "The Split Current", -48, y, 152, 17, 15, 13, FOREST, Shape.HALL, 0, -1, this::current);
        final Room f = room("forest_steles", "Stèles infidèles", "Unfaithful Steles", 0, y, 154, 16, 16, 13, FOREST, Shape.ROUND, -1, 0, this::steles);
        final Room g = room("forest_charge", "La charge détournée", "The Turned Charge", 48, y, 152, 18, 15, 13, FOREST, Shape.HALL, -1, 0, this::charge);
        final Room k = room("forest_golems", "Les deux golems", "The Two Golems", 48, y, 104, 20, 19, 16, FOREST, Shape.OCTAGON, 0, 1, this::golems).low(6).ribs(12);
        final Room s = room("forest_secret", "Tombe profonde", "The Deep Tomb", -24, y, 130, 8, 8, 8, FOREST, Shape.OCTAGON, 0, -1, this::tomb).low(4);
        fromSpiral(a, FOREST, 0, 68, 0, 73);
        chain(FOREST, a, d, e, f, g);
        b.linkFrom(g, 12, k, W, H, FOREST);
        fromSpiral(k, FOREST, 56, 42, 54, 62);
        b.path(3, 4, FOREST, s.x, y, s.z - 5, -20, y, 121, -13, y, 116);
    }

    private void glade(Room r) {
        b.patches(r, 0.0, 80, "rift_ash");
        b.patches(r, 0.6, 81, "ash_gravel");
        b.patches(r, 0.74, 82, "abyss_moss");
        for (int[] q : new int[][] {{-8, -10}, {4, -12}, {10, -3}, {8, 9}, {-5, 11}, {-13, 5}}) {
            final int[] p = b.at(r, q[0], q[1]);
            if (b.dist(r, p[0], p[1], 0) < 0.86) {
                tree(p[0], r.y + 1, p[1], 7 + (int) (b.rnd(p[0], 0, p[1]) * 5));
            }
        }
        // fallen trunk
        final int[] t = b.at(r, 3, 3);
        for (int i = -7; i <= 7; i++) {
            b.box(t[0] + i, r.y + 1, t[1], t[0] + i, r.y + 2, t[1] + 1, "petrified_log[axis=x]");
        }
        b.scatter(r, 0.22, 83, "ash_mushroom", "dead_rift_bush", "rift_ash_layer[layers=2]", "rift_ash_layer[layers=1]");
        b.stop("forest", "La forêt avalée", "The Swallowed Forest", r.x, r.y + 1, r.z - 14, r.x, r.z + 5);
    }

    private void tree(int x, int y, int z, int h) {
        for (int k = 0; k < h; k++) {
            b.set(x, y + k, z, "petrified_log[axis=y]");
        }
        for (int[] o : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (b.rnd(x + o[0], 1, z + o[1]) < 0.7) {
                b.put(x + o[0], y, z + o[1], "petrified_log[axis=y]");
            }
            for (int k = 1; k <= 2; k++) {
                b.put(x + o[0] * k, y + h - 2, z + o[1] * k, "petrified_log[axis=" + (o[0] != 0 ? "x" : "z") + "]");
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    if (Math.sqrt(dx * dx + dz * dz + dy * dy * 4.0) + b.rnd(x + dx, y + dy, z + dz) < 4.2) {
                        b.put(x + dx, y + h - 1 + dy, z + dz, "crystal_leaves[persistent=true]");
                    }
                }
            }
        }
    }

    private void song(Room r) {
        // five crystal bells in an arc, the eye above
        final String[] tone = {"cyan_crystal_block", "rift_crystal_block", "magenta_crystal_block", "cyan_crystal_block", "rift_crystal_block"};
        for (int i = 0; i < 5; i++) {
            final double a = Math.toRadians(-70 + i * 35);
            final int[] p = b.at(r, Math.cos(a) * 9, Math.sin(a) * 9);
            b.disc(p[0], r.y + 1, p[1], 1.5, "smooth_forest_dungeon_stone");
            b.set(p[0], r.y + 2, p[1], "forest_dungeon_pillar");
            b.set(p[0], r.y + 3, p[1], tone[i]);
        }
        b.ring(r.x, r.y, r.z, 4, 5, "forest_dungeon_tiles");
        b.wallEye(r, b.angle(r, 0), 9, 3, 0.8);
        shelterF(r, -6, -9, -6);
        shelterF(r, -6, 6, 9);
    }

    private void shelterF(Room r, int f, int s0, int s1) {
        b.box(r, f, s0, 1, f, s1, 3, "forest_dungeon_bricks");
        b.box(r, f, s0, 4, f, s1, 4, "smooth_forest_dungeon_stone");
    }

    private void current(Room r) {
        // two panels separated by a rift
        for (int s = -1; s <= 1; s += 2) {
            for (int o = 0; o < 9; o++) {
                for (int k = 1; k <= 7; k++) {
                    final int[] p = b.at(r, 10, s * (4 + o));
                    if (b.dist(r, p[0], p[1], 0) > 1) {
                        continue;
                    }
                    final boolean edge = o == 0 || o == 8 || k == 1 || k == 7;
                    b.set(p[0], r.y + k, p[1], edge ? "smooth_forest_dungeon_stone" : (o + k) % 2 == 0 ? "forest_dungeon_tiles" : "forest_dungeon_paving");
                }
            }
        }
        final int[] q = b.at(r, 9, 0);
        b.rift(q[0], r.y + 1, q[1], r.ex, r.ez, 1.6, 7, null);
        for (int f = -8; f <= 8; f++) {
            for (int s = -7; s <= 7; s += 14) {
                final int[] p = b.at(r, f, s);
                b.set(p[0], r.y, p[1], f % 4 == 0 ? "chiseled_forest_dungeon_bricks" : "forest_dungeon_tiles");
            }
        }
    }

    private void steles(Room r) {
        for (int i = 0; i < 6; i++) {
            final double a = Math.toRadians(i * 60 + 30);
            final int x = (int) Math.round(r.x + Math.cos(a) * 9);
            final int z = (int) Math.round(r.z + Math.sin(a) * 9);
            b.box(x - 1, r.y + 1, z - 1, x + 1, r.y + 1, z + 1, "smooth_forest_dungeon_stone");
            b.box(x, r.y + 2, z, x, r.y + 5, z, "forest_dungeon_pillar");
            b.set(x, r.y + 4, z, i % 2 == 0 ? "chiseled_forest_dungeon_bricks" : "abyss_eye_iris");
            b.set(x, r.y + 6, z, "smooth_forest_dungeon_stone_slab[type=bottom]");
        }
        b.disc(r.x, r.y, r.z, 3, "forest_dungeon_tiles");
        b.pedestal(r.x, r.y + 1, r.z, FOREST, "forest_dungeon_lamp");
    }

    private void charge(Room r) {
        b.pit(r, 9, "abyss_eye_pupil", (x, z) -> {
            final double f = -x * r.ex - z * r.ez;
            final double s = x * r.ez - z * r.ex;
            return f > -7 && f < 8 && (s < -4 || s > 4);
        });
        for (int[] q : new int[][] {{-4, -2}, {5, 2}, {0, 0}}) {
            final int[] p = b.at(r, q[0], q[1]);
            if (q[0] != 0) {
                b.bigColumn(p[0], r.y + 1, p[1], r.y + 8, 1, FOREST);
            }
        }
        final int[] a = b.at(r, 11, 6);
        b.rift(a[0], r.y + 1, a[1], r.ex, r.ez, 2, 6, FOREST);
        final int[] c = b.at(r, -10, -6);
        b.rift(c[0], r.y + 1, c[1], r.ex, r.ez, 2, 6, FOREST);
    }

    private void golems(Room r) {
        for (int i = 0; i < 6; i++) {
            final double a = Math.toRadians(i * 60);
            b.bigColumn(r.x + Math.cos(a) * 11.5, r.y + 1, r.z + Math.sin(a) * 11.5, r.y + 12, 1.5, FOREST);
        }
        for (int s = -1; s <= 1; s += 2) {
            final int[] p = b.at(r, 0, s * 5);
            b.ring(p[0], r.y, p[1], 2, 3.2, "chiseled_forest_dungeon_bricks");
            b.disc(p[0], r.y, p[1], 2, "swallowed_forest_bricks");
        }
        for (int i = 0; i < 40; i++) {
            final int x = r.x + b.random.nextInt(-16, 17);
            final int z = r.z + b.random.nextInt(-15, 16);
            b.hang(x, r.y + 5, z, 1 + b.random.nextInt(3), "hanging_roots_plant", "hanging_roots");
        }
        b.stop("forest_golems", "Forêt avalée : les deux golems", "Swallowed Forest: the Two Golems", r.x, r.y + 1, r.z + 14, r.x, r.z);
    }

    private void tomb(Room r) {
        b.box(r.x - 1, r.y + 1, r.z, r.x + 1, r.y + 1, r.z + 3, "smooth_forest_dungeon_stone");
        b.box(r.x - 1, r.y + 2, r.z, r.x + 1, r.y + 2, r.z + 3, "forest_dungeon_tile_slab[type=bottom]");
        for (int s = -4; s <= 4; s += 8) {
            b.column(r.x + s, r.y + 1, r.z + 2, r.y + 4, FOREST);
        }
        b.chest(r.x, r.y + 1, r.z - 1, "north", "abyss_secret_forest");
    }

    // ------------------------------------------------------------------ the swallowed crystals (east), provisional
    private void crystals() {
        final int y = 36;
        final Room a = room("crystal_field", "Cristaux avalés", "Swallowed Crystals", 106, y, 0, 20, 19, 19, CRYSTAL, Shape.CAVE, -1, 0, this::field).low(6).rough(0.8);
        final Room d = room("crystal_colors", "Couleurs inversées", "Turned Colours", 106, y, 48, 17, 17, 14, CRYSTAL, Shape.OCTAGON, 0, -1, this::colors);
        final Room e = room("crystal_mirrors", "Les miroirs et l'œil", "Mirrors and the Eye", 154, y, 48, 17, 17, 14, CRYSTAL, Shape.ROUND, -1, 0, this::mirrors);
        final Room f = room("crystal_double", "Le pont du double", "Bridge of the Double", 154, y, 0, 17, 17, 14, CRYSTAL, Shape.HALL, 0, 1, this::doubleBridge);
        final Room g = room("crystal_statues", "Fausses statues", "False Statues", 154, y, -48, 17, 17, 14, CRYSTAL, Shape.OCTAGON, 0, 1, this::statues);
        final Room k = room("crystal_court", "Les courtisans", "The Courtiers", 106, y, -50, 20, 19, 17, CRYSTAL, Shape.ROUND, 1, 0, this::court).low(6).ribs(12);
        final Room s = room("crystal_secret", "Derrière le miroir", "Behind the Mirror", 130, y, 24, 8, 8, 8, CRYSTAL, Shape.OCTAGON, -1, 0, this::behindMirror).low(4);
        fromSpiral(a, CRYSTAL, 68, 0, 73, 0);
        chain(CRYSTAL, a, d, e, f, g, k);
        fromSpiral(k, CRYSTAL, 58, -37, 68, -41);
        b.path(3, 4, CRYSTAL, s.x - 5, y, 26, 120, y, 31, 115, y, 35);
    }

    private void field(Room r) {
        b.patches(r, 0.0, 90, "crystal_sand");
        b.patches(r, 0.7, 91, "geode_shell");
        final String[] c = {"cyan_crystal_block", "magenta_crystal_block", "rift_crystal_block"};
        for (int i = 0; i < 14; i++) {
            final int x = r.x + b.random.nextInt(-16, 17);
            final int z = r.z + b.random.nextInt(-15, 16);
            if (b.dist(r, x, z, 0) < 0.88 && Math.abs(z - r.z) > 3) {
                b.crystal(x, r.y + 1, z, 1.2 + b.rnd(x, 0, z) * 1.5, 5 + b.random.nextInt(8), 4 * (b.rnd(x, 1, z) - 0.5), 4 * (b.rnd(x, 2, z) - 0.5), c[i % 3]);
            }
        }
        b.scatter(r, 0.2, 92, "crystal_sprouts", "cyan_crystal_cluster[facing=up,waterlogged=false]", "magenta_crystal_cluster[facing=up,waterlogged=false]");
        b.stop("crystal", "Les cristaux avalés (provisoires)", "The Swallowed Crystals (placeholder)", r.x - 14, r.y + 1, r.z, r.x + 5, r.z);
    }

    private void colors(Room r) {
        for (int i = 0; i < 6; i++) {
            final double a = Math.toRadians(i * 60 + 30);
            final int x = (int) Math.round(r.x + Math.cos(a) * 9);
            final int z = (int) Math.round(r.z + Math.sin(a) * 9);
            final String m = i % 3 == 0 ? "cyan_crystal_block" : i % 3 == 1 ? "magenta_crystal_block" : "rift_crystal_block";
            b.disc(x, r.y, z, 2.2, "crystal_dungeon_tiles");
            b.pedestal(x, r.y + 1, z, CRYSTAL, m);
        }
        b.disc(r.x, r.y, r.z, 3, "inlaid_crystal_dungeon_bricks");
    }

    /** Mirror: a sheet of glass in a frame. */
    private void mirror(Room r, int f, int s, int half, int height) {
        for (int o = -half - 1; o <= half + 1; o++) {
            final int[] p = b.at(r, f, s + o);
            for (int k = 1; k <= height + 1; k++) {
                b.set(p[0], r.y + k, p[1], Math.abs(o) > half ? "crystal_dungeon_pillar" : k == height + 1 ? "smooth_crystal_dungeon_stone" : "rift_glass");
            }
        }
    }

    private void mirrors(Room r) {
        mirror(r, -4, -8, 1, 4);
        mirror(r, 2, 8, 1, 4);
        mirror(r, 8, -5, 1, 4);
        mirror(r, -8, 6, 1, 4);
        b.wallEye(r, b.angle(r, 0), 7, 3.4, 0.9);
        final int[] q = b.at(r, 3, -1);
        b.pedestal(q[0], r.y + 1, q[1], CRYSTAL, "black_crust");
    }

    private void doubleBridge(Room r) {
        b.pit(r, 8, "crystal_sand", (x, z) -> {
            final double f = -x * r.ex - z * r.ez;
            return f > -11 && f < 11;
        });
        for (int s = -8; s <= 8; s += 16) {
            b.box(r, -11, s - 1, 0, 11, s + 1, 0, "smooth_crystal_dungeon_stone");
            for (int f = -9; f <= 9; f += 6) {
                final int[] p = b.at(r, f, s);
                b.box(p[0], r.y - 7, p[1], p[0], r.y - 1, p[1], "crystal_dungeon_pillar");
            }
        }
        // large mirror between the two bridges, standing on its wall
        for (int f = -11; f <= 11; f++) {
            final int[] p = b.at(r, f, 0);
            for (int k = -8; k <= 8; k++) {
                b.set(p[0], r.y + k, p[1], k < 0 ? "crystal_dungeon_bricks" : k == 0 || k == 8 || f % 11 == 0 ? "smooth_crystal_dungeon_stone" : "rift_glass");
            }
        }
    }

    private void statues(Room r) {
        for (int i = 0; i < 8; i++) {
            final int f = -8 + i / 2 * 5;
            final int[] p = b.at(r, f, i % 2 == 0 ? -7 : 7);
            b.box(p[0] - 1, r.y + 1, p[1] - 1, p[0] + 1, r.y + 1, p[1] + 1, "smooth_crystal_dungeon_stone");
            b.set(p[0], r.y + 2, p[1], "crystal_dungeon_pillar");
            b.set(p[0], r.y + 3, p[1], "crystal_dungeon_pillar");
            b.set(p[0], r.y + 4, p[1], i == 5 ? "magenta_crystal_block" : "cyan_crystal_block");
            b.set(p[0], r.y + 5, p[1], "small_rift_crystal_cluster[facing=up,waterlogged=false]");
        }
        b.box(r, -10, -1, 0, 11, 1, 0, "crystal_dungeon_tiles");
    }

    private void court(Room r) {
        // state room: empty throne at the back, crystal carpet, two rows of pillars
        for (int f = -10; f <= 8; f += 6) {
            for (int s = -9; s <= 9; s += 18) {
                final int[] p = b.at(r, f, s);
                b.bigColumn(p[0], r.y + 1, p[1], r.y + 12, 1.1, CRYSTAL);
            }
        }
        b.box(r, 9, -5, 1, 16, 5, 1, "smooth_crystal_dungeon_stone");
        b.box(r, 11, -4, 2, 16, 4, 2, "crystal_dungeon_tiles");
        b.box(r, 13, -1, 3, 14, 1, 4, "magenta_crystal_block");
        b.box(r, 15, -1, 3, 15, 1, 8, "rift_crystal_block");
        for (int s = -4; s <= 4; s += 8) {
            final int[] p = b.at(r, 14, s);
            b.crystal(p[0], r.y + 3, p[1], 1.1, 7, 0, 0, "cyan_crystal_block");
        }
        b.box(r, -14, -1, 0, 9, 1, 0, "inlaid_crystal_dungeon_bricks");
        b.chandelier(r.x, r.y + 1, r.z, 7, CRYSTAL);
        b.stop("crystal_court", "Cristaux avalés : les courtisans", "Swallowed Crystals: the Courtiers", r.x + 14, r.y + 1, r.z, r.x, r.z);
    }

    private void behindMirror(Room r) {
        mirror(r, -3, 0, 2, 4);
        final int[] q = b.at(r, -3, 0);
        for (int k = 1; k <= 3; k++) {
            b.air(q[0], r.y + k, q[1]);
        }
        b.chest(r.x + 4, r.y + 1, r.z, "west", "abyss_secret_crystal");
        b.scatter(r, 0.15, 93, "crystal_sprouts");
    }

    // ------------------------------------------------------------------ the node of worlds (north), the nerve
    private void knot() {
        final int y = 31;
        final Room a = room("knot_fountain", "La fontaine de verre", "The Glass Fountain", 50, y, -106, 21, 20, 20, KNOT, Shape.ROUND, 0, 1, this::fountain).low(7).ribs(12);
        final Room d = room("knot_organ", "L'orgue des trois mondes", "Organ of Three Worlds", -2, y, -126, 21, 19, 20, KNOT, Shape.OCTAGON, 1, 0, this::organ).low(7).ribs(12);
        final Room e = room("knot_wheel", "La roue des yeux", "The Wheel of Eyes", -54, y, -106, 21, 20, 20, KNOT, Shape.ROUND, 1, 0, this::eyeWheel).low(7).ribs(12);
        b.enter(a, W, H, KNOT, 49, 33, -49, 50, 32, -62);
        chain(KNOT, a, d, e);
        // the nerve: three stretches of chase, from the hall of the double to the arena door
        nerve = b.path(9, 9, NERVE, -168, 20, -38, -168, 20, -28, -160, 21.5, -10, -168, 23.5, 10, -152, 25, 28, -126, 26, 34, -98, 27, 56, -72, 27, 54, -54, 26.5, 72, -30, 26, 70, -10, 26, 78, 0, 26, 74, 0, 26, 52);
    }

    private void fountain(Room r) {
        b.pit(r, 4, "reef_dungeon_tiles", (x, z) -> {
            final double d = Math.hypot(x, z);
            return d > 4 && d < 10;
        });
        flood(r, r.y - 3, r.y - 1);
        for (int k = 1; k <= 9; k++) {
            b.disc(r.x, r.y + k, r.z, k == 1 || k == 9 ? 3.4 : 1.6, k == 1 || k == 9 ? "smooth_reef_dungeon_stone" : "reef_glass");
        }
        b.ring(r.x, r.y + 10, r.z, 2.4, 3.4, "reef_glass");
        b.disc(r.x, r.y + 10, r.z, 2.4, "rift_water[level=0]");
        for (int i = 0; i < 6; i++) {
            final double a = Math.toRadians(i * 60);
            final int x = (int) Math.round(r.x + Math.cos(a) * 13);
            final int z = (int) Math.round(r.z + Math.sin(a) * 13);
            b.pedestal(x, r.y + 1, z, i % 3 == 0 ? REEF : i % 3 == 1 ? FOREST : CRYSTAL, i % 3 == 0 ? "reef_dungeon_lamp" : i % 3 == 1 ? "forest_dungeon_lamp" : "crystal_dungeon_lamp");
        }
        for (int i = 0; i < 3; i++) {
            final double a = Math.toRadians(i * 120 + 30);
            for (double t = 3; t < 11; t += 0.5) {
                for (double w = -1; w <= 1; w += 0.5) {
                    b.set((int) Math.round(r.x + Math.cos(a) * t - Math.sin(a) * w), r.y, (int) Math.round(r.z + Math.sin(a) * t + Math.cos(a) * w), "smooth_reef_dungeon_stone");
                }
            }
        }
        b.stop("knot", "Le nœud des mondes", "The Knot of Worlds", r.x, r.y + 1, r.z + 15, r.x, r.z);
    }

    private void organ(Room r) {
        // pipes of three stones against the back wall (north), keyboard of slabs in front
        for (int i = -9; i <= 9; i++) {
            final double edge = b.reach(r, 0, -1, 2);
            final int h = 6 + (int) (6 * Math.abs(Math.cos(i * 0.5)));
            final int z = (int) (r.z - edge + 3);
            final String m = i < -3 ? "reef_dungeon_pillar" : i <= 3 ? "forest_dungeon_pillar" : "crystal_dungeon_pillar";
            if (i % 2 == 0) {
                b.box(r.x + i, r.y + 2, z, r.x + i, r.y + 1 + h, z, m);
                b.set(r.x + i, r.y + 2 + h, z, i < -3 ? "reef_bronze_trim" : i <= 3 ? "cyan_crystal_block" : "magenta_crystal_block");
            }
            b.box(r.x + i, r.y + 1, z - 1, r.x + i, r.y + 1, z + 1, "smooth_abyss_dungeon_stone");
            b.box(r.x + i, r.y + 1, z - 2, r.x + i, r.y + 5, z - 1, "abyss_dungeon_bricks");
        }
        final String[] key = {"swallowed_reef_bricks", "swallowed_forest_bricks", "swallowed_crystal_bricks"};
        for (int i = -8; i <= 8; i++) {
            for (int f = 0; f < 6; f++) {
                b.set(r.x + i, r.y, r.z - 7 + f, Math.floorMod(i, 3) == 1 && f != 5 && f != 0 ? key[Math.floorMod(i / 3 + f / 3, 3)] : "smooth_abyss_dungeon_stone");
            }
        }
        b.chandelier(r.x, r.y + 1, r.z + 4, 9, KNOT);
    }

    private void eyeWheel(Room r) {
        for (int i = 0; i < 5; i++) {
            b.ring(r.x, r.y, r.z, 2.4 + i * 2.6, 3.2 + i * 2.6, i % 2 == 0 ? "abyss_dungeon_tiles" : "smooth_abyss_dungeon_stone");
        }
        for (int k = 1; k <= 2; k++) {
            b.disc(r.x, r.y + k, r.z, 4 - k, "abyss_dungeon_tiles");
        }
        b.blob(r.x, r.y + 5, r.z, 2.4, 2.4, 2.4, "abyss_eyelid");
        b.eye(r.x + 2, r.y + 5, r.z, 1, 0, 1.6, 0.9);
        for (int i = 0; i < 6; i++) {
            final double a = Math.toRadians(i * 60 + 30);
            final int x = (int) Math.round(r.x + Math.cos(a) * 12);
            final int z = (int) Math.round(r.z + Math.sin(a) * 12);
            b.disc(x, r.y + 1, z, 2, "smooth_abyss_dungeon_stone");
            b.set(x, r.y + 2, z, "abyss_dungeon_pillar");
            b.blob(x, r.y + 4, z, 2.1, 2, 2.1, "abyss_eyelid");
            b.eye(x - Math.cos(a) * 2, r.y + 4, z - Math.sin(a) * 2, -Math.cos(a), -Math.sin(a), 1.4, i % 2 == 0 ? 0.9 : 0);
        }
        b.wallEye(r, b.angle(r, 0), 9, 4, 0.7);
        b.stop("knot_wheel", "La roue des yeux", "The Wheel of Eyes", r.x + 15, r.y + 1, r.z, r.x, r.z);
    }

    /** Cords of the nerve: on the floor, walls and ceiling; rifts, eyes and holes depending on the stretch. */
    void nerves() {
        final Path p = nerve;
        final double third = p.length / 3;
        p.columns.forEach((k, v) -> {
            final int[] q = AbyssCells.unkey(k);
            final int x = q[0];
            final int z = q[2];
            final int floor = Math.floorDiv((int) Math.round(v[1] * 2), 2);
            if (v[0] < 4.4) {
                if (Math.abs(v[0] - 1.6 - 1.4 * Math.sin(v[2] / 6)) < 0.55) {
                    b.swap(x, floor, z, "abyss_nerve");
                }
                int top = floor + 1;
                while (top < floor + 14 && b.c.open(x, top, z)) {
                    top++;
                }
                if (Math.abs(v[0] - 1.8 - 1.4 * Math.cos(v[2] / 5)) < 0.6) {
                    b.swap(x, top, z, "abyss_nerve");
                }
            } else if (v[0] < 6) {
                for (int y = floor + 2; y < floor + 8; y++) {
                    if (Math.abs(y - floor - 4.5 - 2 * Math.sin(v[2] / 4)) < 0.7 && b.nextToAir(x, y, z)) {
                        b.swap(x, y, z, "abyss_nerve");
                    }
                }
            }
        });
        // first stretch: rifts on the sides; second: eyes; third: pits and walkways
        for (double at = 12; at < p.length - 16; at += 14) {
            final double[] q = pointAt(p, at);
            final int side = (int) (at / 14) % 2 == 0 ? 1 : -1;
            final int floor = (int) Math.round(q[1]);
            if (at < third) {
                b.rift(q[0] - q[4] * side * 3, floor + 1, q[2] + q[3] * side * 3, q[3], q[4], 1.3, 5, null);
            } else if (at < 2 * third) {
                b.eye(q[0] - q[4] * side * 4.6, floor + 5, q[2] + q[3] * side * 4.6, q[4] * side, -q[3] * side, 2, 0.8);
            } else if (at < p.length - 40) {
                trench(p, at, floor);
            }
        }
        final double[] m = pointAt(p, third * 1.5);
        b.stop("nerve", "Le nerf", "The Nerve", m[0], (int) Math.round(m[1]) + 1, m[2], m[0] + m[3], m[2] + m[4]);
    }

    /** Trench across the nerve, crossed by a walkway three blocks wide. */
    private void trench(Path p, double at, int floor) {
        p.columns.forEach((k, v) -> {
            if (v[0] >= 4 || Math.abs(v[2] - at) > 2.6) {
                return;
            }
            final int[] q = AbyssCells.unkey(k);
            for (int y = floor - 4; y <= floor + 1; y++) {
                if (y == floor && v[0] < 1.6) {
                    b.set(q[0], y, q[2], "gaze_walkway");
                } else if (y == floor - 4) {
                    b.set(q[0], y, q[2], "abyss_eye_pupil");
                } else {
                    b.air(q[0], y, q[2]);
                }
            }
            b.set(q[0], floor - 5, q[2], "abyss_eyelid");
        });
    }

    /** Point (x, y, z) and direction (dx, dz) at length {@code at}. */
    private static double[] pointAt(Path p, double at) {
        double done = 0;
        for (int i = 0; i + 1 < p.points.size(); i++) {
            final double[] a = p.points.get(i);
            final double[] c = p.points.get(i + 1);
            final double len = Math.hypot(c[0] - a[0], c[2] - a[2]);
            if (done + len >= at) {
                final double t = (at - done) / len;
                return new double[] {a[0] + (c[0] - a[0]) * t, a[1] + (c[1] - a[1]) * t, a[2] + (c[2] - a[2]) * t, (c[0] - a[0]) / len, (c[2] - a[2]) / len};
            }
            done += len;
        }
        return new double[] {0, 0, 0, 1, 0};
    }

    // ------------------------------------------------------------------ act 3
    private void arena() {
        room("final_arena", "Arène de la Créature", "Arena of the Creature", 0, ARENA_Y, 0, 55, 55, 39, ABYSS, Shape.ROUND, 0, 1, this::finalArena).low(9).ribs(18).rough(0.6);
        room("last_chamber", "Chambre du fond", "The Last Chamber", 0, ARENA_Y, -76, 13, 10, 11, ABYSS, Shape.OCTAGON, 0, 1, this::lastChamber);
        b.path(7, 7, ABYSS, 0, ARENA_Y, -70, 0, ARENA_Y, -51);
    }

    private void finalArena(Room r) {
        for (int x = -55; x <= 55; x++) {
            for (int z = -55; z <= 55; z++) {
                final double d = Math.hypot(x, z);
                if (d > 53.5) {
                    continue;
                }
                final double a = Math.atan2(z, x) / Math.PI * 12;
                final boolean ray = d > 14 && Math.abs(a - Math.round(a)) * d / 7.6 < 0.42;
                final double m = d % 13;
                final String s = m < 1.1 ? "smooth_abyss_dungeon_stone" : ray ? "abyss_dungeon_tiles" : m < 2.2 && d > 12 ? "abyss_dungeon_tiles"
                        : b.noise(x, 0, z, 8, 95) > 0.76 ? b.rnd(x, 0, z) < 0.4 ? "cobbled_abyss_stone" : "abyss_stone" : b.rnd(x, 1, z) < 0.06 ? "cracked_abyss_dungeon_bricks" : "abyss_dungeon_paving";
                b.set(x, r.y, z, s);
            }
        }
        // the eye in the floor, dead
        b.disc(0, r.y, 0, 5.4, "abyss_eyelid");
        for (int x = -5; x <= 5; x++) {
            b.set(x, r.y, 0, "abyss_eyelid_rim");
        }
        // the great rift on the back wall, open onto darkness
        b.rift(0, r.y + 1, -46, 0, 1, 13, 31, null);
        for (int s = -1; s <= 1; s += 2) {
            // broken giant uprights
            for (int k = 0; k < (s < 0 ? 27 : 21); k++) {
                final double w = 2.6 - k * 0.045;
                b.box((int) Math.round(s * 17.5 - w), r.y + 1 + k, -48, (int) Math.round(s * 17.5 + w), r.y + 1 + k, -44, k % 7 == 6 ? "abyss_dungeon_tiles" : k == 0 ? "smooth_abyss_dungeon_stone" : b.wallOf(ABYSS, s * 17, k, -46, 0.3));
            }
            // four ties: two on the floor, two in the air, stretched between the rift and their bases
            attach(s * 11, r.y + 8, -45, s * 24, r.y + 2, -36);
            attach(s * 11, r.y + 23, -45, s * 32, r.y + 14, -39);
            // low base
            b.disc(s * 24, r.y + 1, -36, 2.6, "smooth_abyss_dungeon_stone");
            // high base: stone bracket attached to the wall
            for (int k = 0; k < 7; k++) {
                b.blob(s * (32 + k * 0.9), r.y + 13 - k, -39 - k * 0.7, 3.4 - k * 0.2, 1.4, 3.4 - k * 0.2, "abyss_stone", "abyss_dungeon_bricks");
            }
        }
        // broken columns, shelters for the fight
        for (int i = 0; i < 10; i++) {
            final double a = Math.toRadians(i * 36 + 108);
            final double t = 36;
            final int x = (int) Math.round(Math.cos(a) * t);
            final int z = (int) Math.round(Math.sin(a) * t);
            if (z < -22) {
                continue;
            }
            final int h = 5 + (int) (b.rnd(x, 2, z) * 9);
            for (int k = 1; k <= h; k++) {
                b.disc(x, r.y + k, z, k <= 2 ? 3 : 2.2, k == 1 ? "smooth_abyss_dungeon_stone" : k == h ? "cracked_abyss_dungeon_bricks" : k == 2 ? "abyss_dungeon_tiles" : "abyss_dungeon_pillar");
            }
        }
        for (int i = 0; i < 8; i++) {
            final double a = Math.toRadians(i * 45 + 22);
            final int x = (int) Math.round(Math.cos(a) * 24);
            final int z = (int) Math.round(Math.sin(a) * 24);
            b.pedestal(x, r.y + 1, z, ABYSS, "abyss_dungeon_lamp");
        }
        // nerves coming out of the rift
        for (int i = 0; i < 9; i++) {
            double x = -12 + i * 3;
            double z = -43;
            double dir = Math.toRadians(90 + (4 - i) * 9);
            for (int k = 0; k < 24 + i * 5 % 17; k++) {
                b.swap((int) Math.round(x), r.y, (int) Math.round(z), "abyss_nerve");
                dir += (b.rnd(i, k / 3, 7) - 0.5) * 0.5;
                x += Math.cos(dir) * 0.8;
                z += Math.sin(dir) * 0.8;
            }
        }
        b.stop("arena", "L'arène finale", "The Final Arena", 0.5, r.y + 1, 46.5, 0, -46);
    }

    private void attach(double x0, double y0, double z0, double x1, double y1, double z1) {
        final double len = Math.sqrt(AbyssBuild.sq(x1 - x0) + AbyssBuild.sq(y1 - y0) + AbyssBuild.sq(z1 - z0));
        for (double t = 0; t <= len; t += 0.4) {
            final double q = t / len;
            final double x = x0 + (x1 - x0) * q;
            final double y = y0 + (y1 - y0) * q - 2.2 * Math.sin(Math.PI * q) * 0.5;
            final double z = z0 + (z1 - z0) * q;
            b.blob(x, y, z, 1.5, 1.5, 1.5, "rift_binding");
        }
        b.blob(x1, y1 + 0.5, z1, 2.6, 3, 2.6, "rift_binding");
    }

    private void lastChamber(Room r) {
        b.disc(r.x, r.y, r.z, 3.4, "chiseled_abyss_dungeon_bricks");
        b.rift(r.x, r.y + 1, r.z - 6, 0, 1, 2.2, 7, ABYSS);
        for (int s = -1; s <= 1; s += 2) {
            b.chest(r.x + s * 7, r.y + 1, r.z - 3, "south", "abyss_final");
            b.chest(r.x + s * 9, r.y + 1, r.z + 1, s > 0 ? "west" : "east", "abyss_final");
            final int x = r.x + s * 5;
            b.pedestal(x, r.y + 1, r.z + 5, ABYSS, "abyss_dungeon_lamp");
        }
        b.stop("last_chamber", "La chambre du fond", "The Last Chamber", 0.5, r.y + 1, r.z + 7.5, 0, r.z - 6);
    }
}
