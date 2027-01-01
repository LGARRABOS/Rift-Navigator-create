package team.useless.therift.dimension.abyss;

import static team.useless.therift.dimension.abyss.AbyssStyle.ABYSS;
import static team.useless.therift.dimension.abyss.AbyssStyle.CRYSTAL;
import static team.useless.therift.dimension.abyss.AbyssStyle.FOREST;
import static team.useless.therift.dimension.abyss.AbyssStyle.REEF;

import team.useless.therift.dimension.abyss.AbyssBuild.Room;
import team.useless.therift.dimension.abyss.AbyssBuild.Shape;

/**
 * The factory, between the node of worlds and the nerve: here the Creature copies what it snatched, to fill the ruined dungeons again. On the
 * right the originals, on the left their unfinished copies, between them rows of vats, and at the back three rifts towards the dungeons.
 * The last vats hold explorers, and one of them is broken: the next hall is the one of the players' clone.
 */
final class AbyssFactory {
    private static final int FLOOR = 20;
    /** Height of the balcony: the floor of the node. */
    private static final int HIGH = 11;
    private static final String GLASS = "vat_glass";
    private static final String NERVE = "abyss_nerve";
    private static final String FLESH = "abyss_eyelid";
    private final AbyssBuild b;
    private Room r;
    private Room twin;

    AbyssFactory(AbyssBuild build) {
        b = build;
    }

    void declare() {
        r = new Room("factory", "L'usine", "The Factory", -138, FLOOR, -110, 46, 26, 36, ABYSS, Shape.HALL, this::decor).low(20).ribs(0).rough(0.5);
        r.ex = 1;
        r.ez = 0;
        b.rooms.add(r);
        twin = new Room("clone", "La salle du double", "Hall of the Double", -168, FLOOR, -55, 20, 20, 17, ABYSS, Shape.OCTAGON, this::mirrored).low(8).ribs(0).rough(0.1);
        twin.ex = 0;
        twin.ez = -1;
        b.rooms.add(twin);
        // from the wheel of eyes to the balcony, then from the far end of the factory to the hall of the double
        b.path(7, 7, ABYSS, -73, FLOOR + HIGH, -106, -80, FLOOR + HIGH, -107, -88, FLOOR + HIGH, -110, -96, FLOOR + HIGH, -110);
        b.path(7, 7, ABYSS, -168, FLOOR, -87, -168, FLOOR, -72);
    }

    // ------------------------------------------------------------------ frame of a room: f towards the back, s to the right, up above the floor
    private void set(Room o, double f, double s, int up, String block) {
        final int[] p = b.at(o, f, s);
        b.set(p[0], o.y + up, p[1], block);
    }

    private void decor(Room room) {
        ground();
        balcony();
        // the walk shows creatures at every stage: a knot of nerves, bones, flesh, then the animal
        vat(-30, 19, "crab", 0);
        vat(-30, -19, "golem", 0);
        vat(-20, 19, "urchin", 1);
        vat(-20, -19, "sentinel", 1);
        vat(-20, 9, "crab", 3);
        vat(-20, -9, "golem", 2);
        vat(25, -9, "sentinel", 3);
        boss(-9, "hermit", 16, 9);
        boss(15, "guardian", 16, 13);
        queen(3, 15);
        heart();
        departures();
        explorers();
        // lamps in the vault: the heart and the creatures must be seen from the balcony
        for (int f = -36; f <= 36; f += 8) {
            for (int s = -21; s <= 21; s += 14) {
                final int[] p = b.at(r, f, s);
                int y = r.y + 21;
                while (y < r.y + 40 && b.c.open(p[0], y, p[1])) {
                    y++;
                }
                b.swap(p[0], y, p[1], "abyss_dungeon_lamp");
            }
        }
        b.stop("factory", "L'usine aux monstres", "The Monster Factory", r.x + 41, r.y + HIGH + 1, r.z, r.x, r.z);
        b.stop("factory_floor", "L'usine : les cuves", "The Factory: the Vats", r.x + 24, r.y + 1, r.z, r.x - 20, r.z);
        b.stop("factory_rifts", "L'usine : les départs", "The Factory: the Departures", r.x - 24, r.y + 1, r.z, r.x - 44, r.z);
    }

    private void ground() {
        for (int f = -28; f <= 42; f++) {
            for (int s = -25; s <= 25; s++) {
                final int off = Math.abs(s);
                if (b.dist(r, r.x - f, r.z - s, 0) >= 1) {
                    continue;
                }
                if (off == 4 && f < 36) {
                    set(r, f, s, 0, NERVE);
                } else if (off < 4) {
                    set(r, f, s, 0, off == 3 ? "smooth_abyss_dungeon_stone" : Math.floorMod(f, 6) == 0 ? "abyss_dungeon_tiles" : "abyss_dungeon_paving");
                } else if (off == 14 && f < 33) {
                    set(r, f, s, 0, "abyss_dungeon_tiles");
                }
            }
        }
    }

    /** Arrival above the hall, then wide stairs: everything is seen at once before going down. */
    private void balcony() {
        for (int f = -46; f <= -37; f++) {
            for (int s = -26; s <= 26; s++) {
                final int[] p = b.at(r, f, s);
                if (b.dist(r, p[0], p[1], 0) >= 1) {
                    continue;
                }
                final boolean front = f == -37;
                for (int u = 1; u <= HIGH; u++) {
                    final boolean rib = front && Math.floorMod(s, 6) == 0;
                    set(r, f, s, u, u == HIGH ? f >= -38 ? "smooth_abyss_dungeon_stone" : Math.floorMod(s, 8) == 0 || f == -42 ? "abyss_dungeon_tiles" : "abyss_dungeon_paving"
                            : rib ? u == 1 ? "abyss_pillar_base" : u == HIGH - 1 ? "abyss_pillar_capital" : "abyss_dungeon_pillar" : b.wallOf(ABYSS, p[0], r.y + u, p[1], 0.3));
                }
                if (front && Math.abs(s) > 4) {
                    set(r, f, s, HIGH + 1, Math.floorMod(s, 6) == 0 ? "abyss_dungeon_bricks" : "abyss_bars[east=false,north=true,south=true,waterlogged=false,west=false]");
                    if (Math.floorMod(s, 12) == 0) {
                        set(r, f, s, HIGH + 2, "abyss_dungeon_lamp");
                    }
                }
            }
        }
        for (int i = 0; i < HIGH; i++) {
            final int f = -36 + i;
            final int u = HIGH - i;
            for (int s = -5; s <= 5; s++) {
                final boolean edge = Math.abs(s) == 5;
                for (int k = 1; k < u; k++) {
                    set(r, f, s, k, edge ? "abyss_dungeon_bricks" : "abyss_dungeon_tiles");
                }
                set(r, f, s, u, edge ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
                if (edge) {
                    set(r, f, s, u + 1, "smooth_abyss_dungeon_stone_slab[type=bottom,waterlogged=false]");
                }
            }
        }
    }

    // ------------------------------------------------------------------ vats
    /** Creature drawn by the game on a socket, turned towards {@code facing}: 0 = a knot of nerves, 1 = bones, 2 = flesh, 3 = finished. */
    private void specimen(double f, double s, String creature, int stage, String facing) {
        set(r, f, s, 2, "specimen_socket[creature=" + creature + ",facing=" + facing + ",stage=" + stage + "]");
    }

    private void vat(int f, int s, String creature, int stage) {
        shellOf(f, s, 4.2, 11, false);
        specimen(f, s, creature, stage, s > 0 ? "south" : "north");
    }

    /** Radius of a vat at the height {@code u}: straight, then a dome closed at {@code high}. */
    private static double bulge(double radius, int high, int u) {
        final double dome = radius * 0.9;
        final double t = (u - (high - dome)) / (dome + 0.6);
        return t <= 0 ? radius : t >= 1 ? 0 : radius * Math.sqrt(1 - t * t);
    }

    /**
     * Vat: a stepped base, a glass bell full of liquid lit from below, four claws that hold it and close on the nerve that feeds it.
     * {@code broken}: open towards the alley, and dry.
     */
    private void shellOf(int f, int s, double radius, int high, boolean broken) {
        final int[] p = b.at(r, f, s);
        final int n = (int) Math.ceil(radius) + 1;
        for (int dx = -n; dx <= n; dx++) {
            for (int dz = -n; dz <= n; dz++) {
                final double d = Math.hypot(dx, dz);
                final int x = p[0] + dx;
                final int z = p[1] + dz;
                if (d <= radius + 0.7) {
                    b.set(x, r.y, z, "abyss_dungeon_tiles");
                    b.set(x, r.y + 1, z, d > radius ? "smooth_abyss_dungeon_stone_slab[type=bottom,waterlogged=false]" : "smooth_abyss_dungeon_stone");
                }
                if (d > radius) {
                    continue;
                }
                final boolean rim = d > radius - 1;
                b.set(x, r.y + 2, z, rim ? "abyss_dungeon_bricks" : d > radius - 2 ? "abyss_dungeon_lamp" : FLESH);
                for (int u = 3; u <= high; u++) {
                    if (d > bulge(radius, high, u)) {
                        continue;
                    }
                    final boolean wall = d > bulge(radius, high, u + 1) || Math.max(Math.hypot(Math.abs(dx) + 1, dz), Math.hypot(dx, Math.abs(dz) + 1)) > bulge(radius, high, u);
                    final boolean gone = broken && u + 4 * b.rnd(x, 7, z) > (dz < 0 ? 6.5 : 11);
                    if (wall && !gone) {
                        b.set(x, r.y + u, z, GLASS);
                    } else if (!broken) {
                        b.set(x, r.y + u, z, "vat_liquid");
                    } else {
                        b.air(x, r.y + u, z);
                    }
                }
            }
        }
        // the claws: short ones rising from the base, long ones coming down from the nerve, the glass free between them
        final int low = high / 4 + 1;
        for (int i = 0; i < 4; i++) {
            final int sx = i % 2 * 2 - 1;
            final int sz = i / 2 * 2 - 1;
            int before = 1;
            for (int u = high + 1; u >= 2; u--) {
                int k = 1;
                while (Math.hypot(k, k) <= bulge(radius, high, u)) {
                    k++;
                }
                if (u > high - radius - 1 || u < low) {
                    for (int q = Math.min(k, before + 1); q <= k; q++) {
                        b.set(p[0] + sx * q, r.y + u, p[1] + sz * q, u == low - 1 || u - 1 <= high - radius - 1 && u > low ? "abyss_eyelid_rim" : NERVE);
                    }
                }
                before = k;
            }
        }
        b.disc(p[0], r.y + high, p[1], 1.2, FLESH);
        b.disc(p[0], r.y + high + 1, p[1], 1.5, FLESH);
        b.disc(p[0], r.y + high + 2, p[1], 1, NERVE);
        cord(0, 0, 26, f, s, high + 3, 0.55, b.rnd(f, 3, s) * 2 + 1);
    }

    /** The Queen is copied too, but her original is not here: across the alley, her throne is empty and the cords hang loose. */
    private void queen(int f, int s) {
        shellOf(f, -s, 4.4, 14, false);
        specimen(f, -s, "queen", 2, "north");
        for (int df = -4; df <= 4; df++) {
            for (int ds = 9; ds <= 25; ds++) {
                if (b.dist(r, r.x - f - df, r.z - ds, 0) >= 1) {
                    continue;
                }
                final boolean edge = Math.abs(df) == 4 || ds == 9;
                set(r, f + df, ds, 1, edge ? CRYSTAL.smooth : CRYSTAL.paving);
                if (ds >= 16 && Math.abs(df) <= 3) {
                    set(r, f + df, ds, 2, ds == 16 || Math.abs(df) == 3 ? CRYSTAL.smooth : CRYSTAL.tiles);
                }
            }
        }
        for (int df = -4; df <= 4; df += 8) {
            final int[] q = b.at(r, f + df, 20);
            b.column(q[0], r.y + 2, q[1], r.y + 13, CRYSTAL);
            set(r, f + df, 10, 2, CRYSTAL.lamp);
        }
        for (int df = -4; df <= 4; df++) {
            set(r, f + df, 20, 14, df == 0 ? CRYSTAL.chiseled : CRYSTAL.smooth);
        }
        // the throne: a seat, two arms, a back in points
        for (int df = -2; df <= 2; df++) {
            final int top = 11 - Math.abs(df) * 2 - Math.abs(df) % 2;
            for (int u = 3; u <= top; u++) {
                set(r, f + df, 20, u, u == top ? "magenta_crystal_block" : df == 0 && u == 8 ? CRYSTAL.lamp : CRYSTAL.smooth);
            }
            for (int ds = 18; ds <= 19; ds++) {
                set(r, f + df, ds, 3, CRYSTAL.smooth);
                if (Math.abs(df) == 2) {
                    set(r, f + df, ds, 4, CRYSTAL.smooth);
                }
            }
        }
        // what held her: torn off
        for (int i = -1; i <= 1; i++) {
            cord(f + i * 2, 12, 27, f + i * 2.5, 15 + Math.abs(i), 12 + 2 * i, 0.55, 0);
            set(r, f + i * 2.5, 15 + Math.abs(i), 11 + 2 * i, FLESH);
        }
    }

    /** Nerve stretched between two points, sagging by {@code sag}. */
    private void cord(double f0, double s0, double u0, double f1, double s1, double u1, double thick, double sag) {
        final double len = Math.sqrt(AbyssBuild.sq(f1 - f0) + AbyssBuild.sq(s1 - s0) + AbyssBuild.sq(u1 - u0));
        for (double t = 0; t <= 1; t += 0.3 / len) {
            final double f = f0 + (f1 - f0) * t;
            final double s = s0 + (s1 - s0) * t;
            final double u = u0 + (u1 - u0) * t - Math.sin(Math.PI * t) * sag;
            final int[] p = b.at(r, f, s);
            final int y = (int) Math.round(r.y + u);
            if (thick < 1) {
                b.put(p[0], y, p[1], NERVE);
            } else {
                b.blob(r.x - f, r.y + u, r.z - s, thick, thick, thick, NERVE, FLESH);
            }
        }
    }

    // ------------------------------------------------------------------ the bosses
    /** On the right the original, held asleep in front of the rift it came through; on the left its copy, still being built. */
    private void boss(int f, String creature, int s, int top) {
        for (int side = -1; side <= 1; side += 2) {
            for (int df = -7; df <= 7; df++) {
                for (int ds = -25; ds <= 25; ds++) {
                    final double q = Math.pow(Math.pow(Math.abs(df) / 7.2, 4) + Math.pow(Math.abs(ds - s) / 9.0, 4), 0.25);
                    if (q > 1 || ds < 7 || b.dist(r, r.x - f - df, r.z - side * ds, 0) >= 1) {
                        continue;
                    }
                    set(r, f + df, side * ds, 1, q > 0.84 ? "smooth_abyss_dungeon_stone" : side > 0 ? Math.hypot(df, ds - s) % 3 < 1 ? NERVE : FLESH : Math.floorMod(df, 3) == 0 ? "abyss_dungeon_tiles" : "abyss_dungeon_paving");
                }
            }
            if (side > 0) {
                final int[] p = b.at(r, f, 24);
                b.rift(p[0], r.y + 2, p[1], 0, 1, 5.5, top + 7, null);
            }
            for (int i = -1; i <= 1; i += 2) {
                final int[] q = b.at(r, f + i * 5, side * 8);
                b.disc(q[0], r.y + 1, q[1], 0.5, "abyss_dungeon_lamp");
            }
            set(r, f, side * s, 1, "specimen_socket[creature=" + creature + ",facing=" + (side > 0 ? "south" : "north") + ",stage=" + (side > 0 ? 3 : 2) + "]");
            if (side > 0) {
                // plugged to the heart: this is where the pattern comes from
                cord(0, 0, 26, f, s, top + 1, 1.15, 2);
                for (int i = -1; i <= 1; i += 2) {
                    cord(f + i * 7, 9, 1, f + i * 3, s - 1, 2, 0.6, -1);
                    cord(f + i * 7, 22, 1, f + i * 3, s + 1, top * 0.5, 0.6, -1);
                }
            } else {
                // gantry: four posts, a frame at the top, threads coming down on the unfinished part
                for (int i = -1; i <= 1; i += 2) {
                    for (int e = 9; e <= 23; e += 14) {
                        final int[] p = b.at(r, f + i * 7, -e);
                        b.column(p[0], r.y + 1, p[1], r.y + top + 4, ABYSS);
                    }
                    for (int e = 9; e <= 23; e++) {
                        set(r, f + i * 7, -e, top + 5, "smooth_abyss_dungeon_stone");
                    }
                }
                for (int e = 9; e <= 23; e += 7) {
                    for (int df = -7; df <= 7; df++) {
                        set(r, f + df, -e, top + 5, df == 0 ? "abyss_dungeon_lamp" : "smooth_abyss_dungeon_stone");
                    }
                }
                for (int i = 0; i < 9; i++) {
                    final int df = i % 3 * 3 - 3;
                    final int e = s - 4 + i / 3 * 4;
                    for (int u = top + 4; u > top + (i == 4 ? 1 : -2 + i % 3); u--) {
                        set(r, f + df, -e, u, NERVE);
                    }
                    set(r, f + df, -e, top + 5, FLESH);
                }
                cord(0, 0, 26, f, -s, top + 6, 1.15, 1);
            }
        }
    }

    /** The heart that feeds every vat, hung from the vault. */
    private void heart() {
        final int top = (int) b.vault(r, 0, r.x, r.z);
        for (int i = 0; i < 5; i++) {
            final double a = Math.toRadians(72 * i);
            cord(Math.cos(a) * 2, Math.sin(a) * 2, 29, Math.cos(a) * 8, Math.sin(a) * 8, top, 1.2, 0);
        }
        b.blob(r.x, r.y + 26, r.z, 6.5, 5.5, 6.5, FLESH);
        for (int x = -8; x <= 8; x++) {
            for (int y = -7; y <= 7; y++) {
                for (int z = -8; z <= 8; z++) {
                    if (!b.c.base(Math.max(2, b.c.cell(r.x + x, r.y + 26 + y, r.z + z))).equals(FLESH) || !b.nextToAir(r.x + x, r.y + 26 + y, r.z + z)) {
                        continue;
                    }
                    final double vein = Math.abs(b.noise(x, y, z, 4, 142) - 0.5);
                    if (vein < 0.045) {
                        b.set(r.x + x, r.y + 26 + y, r.z + z, "rift_binding");
                    } else if (vein < 0.09) {
                        b.set(r.x + x, r.y + 26 + y, r.z + z, NERVE);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ the far end
    /** Three rifts framed in the stone of each dungeon; the finished creatures leave through them, in cocoons. */
    private void departures() {
        final AbyssStyle[] to = {REEF, FOREST, CRYSTAL};
        for (int i = 0; i < 3; i++) {
            final int s = 15 - 15 * i;
            final AbyssStyle m = to[i];
            for (int f = 38; f <= 45; f++) {
                for (int q = s - 6; q <= s + 6; q++) {
                    if (b.dist(r, r.x - f, r.z - q, 0) < 1) {
                        set(r, f, q, 1, f == 38 || Math.abs(q - s) == 6 ? m.smooth : m.paving);
                    }
                }
            }
            for (int q = s - 3; q <= s + 3; q++) {
                set(r, 37, q, 1, m.brickSlab + "[type=bottom,waterlogged=false]");
            }
            b.rift(r.x - 43, r.y + 2, r.z - s, 1, 0, 3.6, 12, null);
            for (int side = -1; side <= 1; side += 2) {
                final int[] p = b.at(r, 43, s + side * 5);
                b.column(p[0], r.y + 2, p[1], r.y + 14, m);
                set(r, 42, s + side * 5, 2, m.smooth);
                set(r, 42, s + side * 5, 3, m.lamp);
            }
            for (int q = s - 6; q <= s + 6; q++) {
                set(r, 43, q, 15, q == s ? m.chiseled : m.smooth);
                set(r, 43, q, 16, m.tiles);
            }
            // conveyor: a beam under the vault, cocoons hanging from it, the last one already at the rift
            for (int f = 20; f <= 45; f++) {
                set(r, f, s, 20, f % 8 == 4 ? m.lamp : f % 4 == 0 ? m.chiseled : m.smooth);
            }
            for (int f = i == 1 ? 24 : 32; f <= 41; f += 4) {
                final int drop = 5 + (int) (b.rnd(f, 4, s) * 3);
                for (int u = 19; u > 19 - drop; u--) {
                    set(r, f, s, u, "minecraft:chain[axis=y]");
                }
                b.blob(r.x - f, r.y + 17.5 - drop, r.z - s, 1.5, 2.6, 1.5, FLESH, FLESH, "abyss_eyelid_rim", NERVE);
                set(r, f, s, 20 - drop, FLESH);
            }
            final int[] up = b.at(r, 20, s);
            for (int y = r.y + 21; b.c.air(up[0], y, up[1]); y++) {
                set(r, 20, s, y - r.y, m.pillar);
            }
        }
    }

    /** The newest models: three explorers along the alley, and a fourth vat broken from the inside, on the way out. */
    private void explorers() {
        for (int i = 0; i < 3; i++) {
            shellOf(23 + 6 * i, 8, 2.7, 12, false);
            specimen(23 + 6 * i, 8, "explorer", i + 1, "south");
        }
        shellOf(26, -19, 2.7, 12, true);
        // glass on the floor and a wet trail towards the door
        for (int i = 0; i < 26; i++) {
            final double t = i / 25.0;
            final double f = 27 + 7 * t;
            final double s = -15 - 9 * t + 2 * Math.sin(t * 3);
            for (int k = 0; k < 2; k++) {
                final int[] p = b.at(r, f + b.rnd(i, k, 1) * 2 - 1, s + b.rnd(i, k, 2) * 2 - 1);
                if (b.c.air(p[0], r.y + 1, p[1])) {
                    b.swap(p[0], r.y, p[1], i % 3 == 0 ? FLESH : NERVE);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the hall of the double
    /** A hall and its reflection: the half beyond the line repeats the first one block for block, but made of flesh. */
    private void mirrored(Room o) {
        for (int s = -20; s <= 20; s++) {
            for (int f = -20; f < 0; f++) {
                final int[] p = b.at(o, f, s);
                if (b.dist(o, p[0], p[1], 0) < 1) {
                    final int ring = (int) Math.round(Math.hypot(f, s));
                    set(o, f, s, 0, ring == 9 || ring == 17 ? "abyss_dungeon_tiles" : ring == 10 || Math.abs(s) == 4 ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_paving");
                }
            }
        }
        for (int s = -12; s <= 12; s += 24) {
            final int[] p = b.at(o, -7, s);
            b.bigColumn(p[0], o.y + 1, p[1], roof(o, -7, s), 1.3, ABYSS);
        }
        for (int s = -7; s <= 7; s += 14) {
            final int[] p = b.at(o, -13, s);
            b.bigColumn(p[0], o.y + 1, p[1], roof(o, -13, s), 0.9, ABYSS);
            set(o, -12, s, 4, "abyss_dungeon_lamp");
            final int[] q = b.at(o, -6, s);
            b.pedestal(q[0], o.y + 1, q[1], ABYSS, "abyss_dungeon_lamp");
        }
        for (int s = -8; s <= 8; s += 8) {
            for (int f = -12; f <= -4; f += 8) {
                set(o, f, s, roof(o, f, s) - o.y, "abyss_dungeon_lamp");
            }
        }
        // one broken vat per player at most, two on each side of the line
        for (int s = -15; s <= 15; s += 30) {
            final int[] p = b.at(o, -2, s);
            b.disc(p[0], o.y + 1, p[1], 1.5, "smooth_abyss_dungeon_stone");
            for (int q = -1; q <= 1; q++) {
                final int h = 3 + (int) (b.rnd(q, 5, s) * 3);
                for (int u = 2; u <= h; u++) {
                    set(o, -3, s + q, u, GLASS);
                }
            }
        }
        for (int f = 1; f <= 24; f++) {
            for (int s = -24; s <= 24; s++) {
                for (int u = -1; u <= 21; u++) {
                    final int[] from = b.at(o, -f, s);
                    final int[] p = b.at(o, f, s);
                    final int id = b.c.cell(from[0], o.y + u, from[1]);
                    if (id < AbyssCells.AIR) {
                        continue;
                    }
                    final String copy = id == AbyssCells.AIR ? null : flesh(b.c.name(id).replace("therift:", ""), p[0], o.y + u, p[1]);
                    b.set(p[0], o.y + u, p[1], copy);
                }
            }
        }
        for (int s = -20; s <= 20; s++) {
            final int[] p = b.at(o, 0, s);
            if (b.dist(o, p[0], p[1], 0) < 1) {
                set(o, 0, s, 0, "abyss_eye_iris_light");
            }
        }
        b.stop("clone", "La salle du double", "Hall of the Double", o.x, o.y + 1, o.z - 17, o.x, o.z);
    }

    private int roof(Room o, int f, int s) {
        final int[] p = b.at(o, f, s);
        int y = o.y + 1;
        while (y < o.y + 30 && b.c.open(p[0], y, p[1])) {
            y++;
        }
        return y;
    }

    private String flesh(String block, int x, int y, int z) {
        final boolean vein = Math.abs(b.noise(x, y, z, 6, 143) - 0.5) < 0.035;
        return switch (block) {
            case "abyss_dungeon_lamp" -> "abyss_eye_iris_light";
            case "abyss_dungeon_pillar" -> "bone_log[axis=y]";
            case "abyss_pillar_base", "abyss_pillar_capital" -> "bone_planks";
            case "abyss_dungeon_tiles", "smooth_abyss_dungeon_stone" -> "abyss_eyelid_rim";
            case GLASS -> GLASS;
            default -> vein ? NERVE : FLESH;
        };
    }
}
