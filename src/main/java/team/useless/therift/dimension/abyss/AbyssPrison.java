package team.useless.therift.dimension.abyss;

import static team.useless.therift.dimension.abyss.AbyssStyle.ABYSS;

import team.useless.therift.dimension.abyss.AbyssBuild.Room;
import team.useless.therift.dimension.abyss.AbyssBuild.Shape;

/**
 * The prison, under the end of the nerve: three cabins torn from the Albatros, held in the flesh of the abyss, and empty cells around them.
 * It is seen from a barred balcony before the final arena; its stairs are meant to open only once the Creature is beaten.
 */
final class AbyssPrison {
    /** Who waits in each cell, from left to right when coming in. */
    static final String[] HELD = {"holt", "varga", "mira"};
    private static final int FLOOR = 8;
    private static final int STEP = 12;
    /** Where the bars of the balcony stand. */
    private static final int EDGE = -10;
    private static final String PLANKS = "mist_planks";
    private static final String DARK = "dusk_planks";
    /** Drawn with the bars gone and the way out open: for the pictures of the release only. */
    private final boolean free = Boolean.getBoolean("prisonFree");
    private final AbyssBuild b;
    private Room r;

    AbyssPrison(AbyssBuild build) {
        b = build;
    }

    void declare() {
        r = new Room("prison", "La prison", "The Prison", -8, FLOOR, 103, 18, 19, 19, ABYSS, Shape.HALL, this::decor).low(9).ribs(0).rough(0.7);
        r.ex = 0;
        r.ez = -1;
        b.rooms.add(r);
        b.path(5, 6, ABYSS, -28, 26, 75, -38, 26, 89, -54, 22, 92, -62, 17, 80, -48, 13, 73, -24, 8, 74, -10, 8, 76, -8, 8, 84, -8, 8, 88);
    }

    /**
     * Sets a block in the frame of the hall: {@code f} towards the cells, {@code s} to the right when coming in. States are written as if the
     * cells were to the east, and turned here towards the south.
     */
    private void set(int f, int s, int up, String block) {
        final int[] p = b.at(r, f, s);
        b.set(p[0], r.y + up, p[1], turned(block));
    }

    private boolean isAir(int f, int s, int up) {
        final int[] p = b.at(r, f, s);
        return b.c.air(p[0], r.y + up, p[1]);
    }

    private static String turned(String block) {
        final int open = block == null ? -1 : block.indexOf('[');
        if (open < 0) {
            return block;
        }
        final String state = block.substring(open).replace("east", "S").replace("south", "W").replace("west", "N").replace("north", "E").replace("axis=x", "axis=Z").replace("axis=z", "axis=x");
        return block.substring(0, open) + state.replace("S", "south").replace("W", "west").replace("N", "north").replace("E", "east").replace("Z", "z");
    }

    private void fill(int f0, int s0, int u0, int f1, int s1, int u1, String block) {
        for (int f = f0; f <= f1; f++) {
            for (int s = s0; s <= s1; s++) {
                for (int u = u0; u <= u1; u++) {
                    set(f, s, u, block);
                }
            }
        }
    }

    /** Bars in a plane across {@code f} (along = true) or across {@code s}. */
    private static String bars(boolean along) {
        return "abyss_bars[east=" + !along + ",north=" + along + ",south=" + along + ",waterlogged=false,west=" + !along + "]";
    }

    private void decor(Room room) {
        b.patches(r, 0.72, 120, "abyss_moss");
        sideCells();
        for (int i = 0; i < 3; i++) {
            cabin(i, (i - 1) * STEP);
        }
        wayOut();
        cages();
        balcony();
        for (int s = -14; s <= 14; s += 28) {
            for (int f = -7; f <= 9; f += 8) {
                final int[] p = b.at(r, f, s);
                b.bigColumn(p[0], r.y + 1, p[1], top(f, s), 0.9, ABYSS);
                set(f, s + (s > 0 ? -1 : 1), 6, "abyss_dungeon_lamp");
            }
        }
        rock();
        b.stop("prison", "La prison", "The Prison", r.x, r.y + 1, r.z - 15, r.x, r.z + 10);
    }

    /** The island is thin here: uneven rock under the hall and around the stairs, so that nothing shows a flat slab from below. */
    private void rock() {
        for (int x = -75; x <= 24; x++) {
            for (int z = 62; z <= 142; z++) {
                int low = 99;
                for (int dx = -3; dx <= 3; dx += 3) {
                    for (int dz = -3; dz <= 3; dz += 3) {
                        for (int y = 4; y < 30; y++) {
                            if (b.c.air(x + dx, y, z + dz)) {
                                low = Math.min(low, y);
                                break;
                            }
                        }
                    }
                }
                if (low == 99) {
                    continue;
                }
                final double deep = low - 3 - 5 * b.noise(x, 0, z, 9, 122);
                for (int y = Math.max(0, (int) deep); y < low + 12; y++) {
                    if (b.c.cell(x, y, z) == AbyssCells.NONE) {
                        b.set(x, y, z, "abyss_stone");
                    }
                }
            }
        }
    }

    /** First full block above the floor at (f, s). */
    private int top(int f, int s) {
        final int[] p = b.at(r, f, s);
        int y = r.y + 1;
        while (y < r.y + 40 && b.c.open(p[0], y, p[1])) {
            y++;
        }
        return y;
    }

    // ------------------------------------------------------------------ the three cabins
    private void cabin(int index, int mid) {
        // the flesh that holds it: thick lids around an eye-shaped opening
        for (int f = 14; f <= 26; f++) {
            for (int s = -7; s <= 7; s++) {
                for (int u = 0; u <= 10; u++) {
                    final double q = Math.hypot(s / 5.1, (u - 3.2) / 4.3);
                    final double grip = 1.42 - Math.max(0, 16 - f) * 0.16 + 0.12 * b.noise(f, u, s + mid, 3, 121);
                    if (q >= 1 && q < grip || f > 17 && q < 1.5) {
                        if (u > 0 || f > 14) {
                            set(f, mid + s, u, q < 1.16 && f == 15 ? "abyss_eyelid_rim" : "abyss_eyelid");
                        }
                    }
                }
            }
        }
        // the cabin itself: floor, walls and canvas roof, torn on the side of the room
        for (int f = 16; f <= 23; f++) {
            for (int s = -4; s <= 4; s++) {
                for (int u = 0; u <= 7; u++) {
                    final boolean in = Math.abs(s) < 4 && u > 0 && u < 6 + (Math.abs(s) < 3 ? 1 : 0) && f < 23;
                    final boolean shell = !in;
                    if (in) {
                        b.air(b.at(r, f, mid + s)[0], r.y + u, b.at(r, f, mid + s)[1]);
                    } else if (shell && (f > 17 || u == 0 || b.rnd(f, u, s + mid) < 0.55)) {
                        final boolean rib = f % 3 == 0;
                        set(f, mid + s, u, u == 0 ? f % 4 == 0 ? DARK : PLANKS : u >= 6 ? rib ? DARK : b.rnd(f, 3, s) < 0.6 ? "worn_airship_canvas" : "airship_canvas" : rib || u == 3 && f == 23 ? DARK : PLANKS);
                    }
                }
            }
        }
        // broken boards sticking out into the room
        for (int s = -3; s <= 3; s++) {
            final int out = 15 - (int) (b.rnd(s, 5, mid) * 2.4);
            for (int f = out; f <= 16; f++) {
                set(f, mid + s, 0, b.rnd(f, 6, s) < 0.3 ? DARK : PLANKS);
            }
        }
        // veins of the nerve run over the lids and across the floor to the middle
        for (int k = 0; k <= 9; k++) {
            set(14, mid + (k % 2 == 0 ? 6 : -6), k, k < 7 ? "abyss_nerve" : "abyss_eyelid");
        }
        for (int f = 2; f <= 13; f++) {
            final int s = (int) Math.round(mid * (f - 1) / 12.0 + Math.sin(f * 0.9 + index) * 0.8);
            set(f, s, 0, "abyss_nerve[axis=x]");
        }
        if (!free) {
            for (int s = -5; s <= 5; s++) {
                for (int u = 1; u <= 7; u++) {
                    if (isAir(16, mid + s, u)) {
                        set(16, mid + s, u, bars(true));
                    }
                }
            }
        }
        switch (index) {
            case 0 -> holt(mid);
            case 1 -> varga(mid);
            default -> mira(mid);
        }
        set(17, mid + 3, 1, "castaway_lamp[hanging=false]");
        final int[] p = b.at(r, 18, mid);
        b.c.held.add(new AbyssCells.Spot(HELD[index], HELD[index], HELD[index], p[0], r.y + 1, p[1], 180));
    }

    private void bunk(int f, int s, String kind) {
        set(f, s, 1, kind + "[facing=east,part=foot]");
        set(f + 1, s, 1, kind + "[facing=east,part=head]");
    }

    private void holt(int m) {
        set(22, m, 1, "castaway_workbench[facing=west]");
        set(22, m - 1, 1, "sawmill_blade[facing=west]");
        set(22, m + 1, 1, "castaway_crate");
        fill(20, m - 3, 1, 22, m - 3, 1, "mist_log[axis=x]");
        fill(20, m - 3, 2, 21, m - 3, 2, "mist_log[axis=x]");
        set(19, m - 2, 1, "sawdust");
        set(21, m, 1, "sawdust");
        set(20, m - 2, 1, "sawdust");
        // axe marks: bare wood where he tried to cut his way out
        for (int[] q : new int[][] {{19, 2}, {19, 3}, {20, 3}, {20, 4}, {21, 2}}) {
            set(q[0], m + 4, q[1], "bone_planks");
        }
        bunk(20, m + 3, "castaway_bunk");
        set(20, m, 6, "castaway_lamp[hanging=true]");
    }

    private void varga(int m) {
        set(22, m, 1, "chart_rack[facing=west]");
        set(21, m - 3, 1, "ship_wheel[broken=true,facing=west]");
        set(22, m - 2, 1, "castaway_shelf[facing=west]");
        set(22, m - 2, 2, "castaway_shelf[facing=west]");
        set(20, m - 2, 1, table(false, false, false, false));
        set(20, m - 2, 2, "castaway_lamp[hanging=false]");
        bunk(21, m + 3, "castaway_bunk_amber");
        bunk(21, m + 2, "castaway_bunk_amber");
        for (int f = 18; f <= 20; f++) {
            for (int s = -1; s <= 1; s++) {
                set(f, m + s, 1, "canvas_rug_violet[east=" + (f < 20) + ",north=" + (s > -1) + ",south=" + (s < 1) + ",west=" + (f > 18) + "]");
            }
        }
        set(20, m, 6, "castaway_lamp[hanging=true]");
    }

    private void mira(int m) {
        set(22, m - 1, 1, "castaway_stove[facing=west,lit=false]");
        set(22, m - 2, 1, "castaway_barrel[axis=y]");
        set(22, m, 1, "castaway_shelf[facing=west]");
        set(22, m, 2, "castaway_shelf[facing=west]");
        set(22, m + 1, 1, "castaway_counter[facing=west]");
        for (int f = 19; f <= 20; f++) {
            set(f, m - 2, 1, table(false, f < 20, false, f > 19));
            set(f, m - 1, 1, "castaway_stool");
            set(f, m - 3, 1, "castaway_stool");
        }
        bunk(20, m + 3, "castaway_bunk");
        set(21, m - 1, 6, "drying_herbs[facing=west,hang=ceiling]");
        set(21, m + 1, 6, "drying_herbs[facing=west,hang=ceiling]");
        set(20, m, 6, "castaway_lamp[hanging=true]");
    }

    private static String table(boolean north, boolean east, boolean south, boolean west) {
        return "castaway_table[east=" + east + ",north=" + north + ",south=" + south + ",west=" + west + "]";
    }

    // ------------------------------------------------------------------ empty cells, already open
    private void sideCells() {
        for (int side = -1; side <= 1; side += 2) {
            for (int f = -11; f <= 5; f += 8) {
                final int kind = (f + 11) / 8 + (side > 0 ? 3 : 0);
                for (int x = -3; x <= 3; x++) {
                    for (int d = 15; d <= 22; d++) {
                        for (int u = 0; u <= 7; u++) {
                            final boolean in = Math.abs(x) <= 2 && u > 0 && u <= (Math.abs(x) == 2 ? 4 : 5) && d < 21;
                            if (in) {
                                b.air(b.at(r, f + x, side * d)[0], r.y + u, b.at(r, f + x, side * d)[1]);
                            } else if (d > 16) {
                                set(f + x, side * d, u, d == 17 && u > 0 ? Math.abs(x) == 3 && u < 5 ? "abyss_dungeon_pillar" : "smooth_abyss_dungeon_stone" : b.wallOf(ABYSS, f + x, u, d * side, 0.5));
                            }
                        }
                    }
                }
                // what is left of the bars: bent open, or torn off from the inside
                for (int x = -2; x <= 2; x++) {
                    for (int u = 1; u <= 5; u++) {
                        final boolean left = kind % 2 == 0 ? Math.abs(x) == 2 : x < 0 && u > 2 - x || x == 2;
                        if (left && isAir(f + x, side * 17, u)) {
                            set(f + x, side * 17, u, bars(false));
                        }
                    }
                }
                leftovers(kind, f, side);
            }
        }
    }

    /** Someone was kept here before: one thing from each world. */
    private void leftovers(int kind, int f, int side) {
        final int d = side * 20;
        switch (kind) {
            case 0 -> {
                set(f - 1, d, 0, "reef_sand");
                set(f, d, 0, "reef_sand");
                set(f, d, 1, "amber_coral_block");
                set(f, d, 2, "amber_coral");
                set(f - 1, d, 1, "rose_coral");
            }
            case 1 -> {
                set(f + 1, d, 1, "bone_log[axis=y]");
                set(f + 1, d, 2, "bone_log[axis=y]");
                set(f, d, 1, "bone_log[axis=x]");
            }
            case 2 -> {
                set(f, d, 1, "petrified_log[axis=y]");
                set(f - 1, d, 0, "rift_ash");
                set(f - 1, d, 1, "ash_mushroom");
            }
            case 3 -> {
                set(f, d, 0, "geode_shell");
                set(f, d, 1, "cyan_crystal_block");
                set(f, d, 2, "cyan_crystal_cluster[facing=up,waterlogged=false]");
            }
            case 4 -> {
                set(f + 1, d, 1, "castaway_crate");
                set(f - 1, d, 1, "castaway_stool");
            }
            default -> {
                set(f - 1, d, 1, "swallowed_forest_bricks");
                set(f, d, 1, "swallowed_crystal_bricks");
                set(f, d, 2, "swallowed_reef_bricks");
            }
        }
        set(f, side * 20, 6, "abyss_dungeon_lamp");
    }

    // ------------------------------------------------------------------ the way out, the cages, the balcony
    private void wayOut() {
        final int[] p = b.at(r, 0, 0);
        b.ring(p[0], r.y, p[1], 3.4, 4.4, "abyss_dungeon_tiles");
        b.disc(p[0], r.y, p[1], 3.4, "smooth_abyss_dungeon_stone");
        b.ring(p[0], r.y, p[1], 1.4, 2.3, "abyss_nerve");
        if (free) {
            b.rift(p[0], r.y + 1, p[1], 0, 1, 1.6, 6, null);
        }
    }

    private void cages() {
        for (int[] q : new int[][] {{-5, -10, 7}, {6, 10, 8}, {-6, 11, 10}}) {
            final int top = top(q[0], q[1]) - r.y;
            final int low = q[2];
            if (top < low + 6) {
                continue;
            }
            for (int u = low + 5; u < top; u++) {
                set(q[0], q[1], u, "minecraft:chain[axis=y]");
            }
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    set(q[0] + x, q[1] + z, low, "smooth_abyss_dungeon_stone");
                    set(q[0] + x, q[1] + z, low + 4, x == 0 && z == 0 ? "chiseled_abyss_dungeon_bricks" : "smooth_abyss_dungeon_stone_slab[type=bottom]");
                    for (int u = low + 1; u < low + 4; u++) {
                        if (x != 0 || z != 0) {
                            if (x == -1 && z == 0) {
                                continue; // left open
                            }
                            set(q[0] + x, q[1] + z, u, "abyss_bars[east=" + (z != 0 && x < 1) + ",north=" + (x != 0 && z > -1 && !(x == -1 && z == 1)) + ",south=" + (x != 0 && z < 1 && !(x == -1 && z == -1)) + ",waterlogged=false,west=" + (z != 0 && x > -1)
                                    + "]");
                        }
                    }
                }
            }
        }
    }

    /** From the nerve, a barred bay above the prison: the captives are seen before the arena, out of reach. */
    private void balcony() {
        for (int f = -22; f <= 3; f++) {
            for (int s = -5; s <= 5; s++) {
                final int off = Math.abs(s);
                final double ceil = 24 - Math.max(0, f + 10) * 0.55;
                for (int u = 5; u <= 26; u++) {
                    final boolean bay = f <= EDGE && off <= 4 && u >= 18;
                    if (bay && off <= 3 && u > 18 && u <= 23 - (off == 3 ? 1 : 0)) {
                        set(f, s, u, null);
                    } else if (f > -22 && u > 15 && u < 18 && f <= EDGE + 2 - (18 - u) * 3 && off <= 4) {
                        set(f, s, u, u == 17 ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_bricks"); // corbels
                    } else if (bay && f > -22 && !(isAir(f, s, u) && u > 24)) {
                        set(f, s, u, u == 18 ? f >= EDGE - 1 && off < 3 ? "rift_glass" : "abyss_dungeon_tiles" : f == EDGE && off == 4 && u < 23 ? "abyss_dungeon_pillar"
                                : f == EDGE ? "smooth_abyss_dungeon_stone" : b.wallOf(ABYSS, f, u, s, 0.5));
                    } else if (f > -19 && off <= 4 && u < ceil && u > 7) {
                        set(f, s, u, null);
                    } else if (f > -21 && (off == 5 && u < ceil + 1 && u > 7 && !isAir(f, s, u) || off <= 4 && u >= ceil && u < ceil + 2)) {
                        set(f, s, u, b.wallOf(ABYSS, f, u, s, 0.6));
                    }
                }
            }
        }
        for (int s = -3; s <= 3; s++) {
            for (int u = 19; u <= 23; u++) {
                if (isAir(EDGE, s, u)) {
                    set(EDGE, s, u, bars(true));
                }
            }
        }
        final int[] p = b.at(r, EDGE - 3, 0);
        b.stop("prison_view", "Le balcon au-dessus de la prison", "Balcony over the Prison", p[0], r.y + 19, p[1], p[0], p[1] + 20);
    }
}
