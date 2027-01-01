package team.useless.therift.dimension.crystal;

import java.util.ArrayList;
import java.util.List;

/** Last pass over the plan: detached pieces, walls connected, then light of at least {@link #WANTED} everywhere people walk. */
final class CrystalFinish {
    static final int WANTED = 8;
    private static final int X = CrystalPlan.SIZE_X, Z = CrystalPlan.SIZE_Z, LAYER = X * Z;
    private static final int[] STEPS = {1, -1, X, -X, LAYER, -LAYER};
    private final CrystalBrush b;
    private final CrystalPlan plan;
    private final short[] cells;
    static int removed, dark, lamps;

    CrystalFinish(CrystalBrush brush) {
        this.b = brush;
        this.plan = brush.plan;
        this.cells = plan.cells();
    }

    void run() {
        loose();
        light();
        walls();
        frame();
    }

    // ------------------------------------------------------------------ properties of blocks, from their name
    static int glow(short c) {
        final String n = CrystalPlan.name(c);
        return n.contains("lamp") ? 15 : n.contains("white_crystal") ? 13 : n.contains("light_bridge") ? 11 : n.contains("magenta_crystal_block") || n.contains("amber_crystal_block") || n.contains("rift_crystal_block") ? 10
                : n.contains("light_veil") ? 9 : n.contains("magenta_crystal_cluster") ? 6 : n.contains("crystal_glass") && !n.endsWith(":crystal_glass") ? 5 : n.contains("large_rift_crystal") ? 5
                : n.contains("cyan_crystal") ? 4 : n.contains("dull") || n.contains("mirror") || n.contains("sprouts") ? 3 : 0;
    }

    static boolean lets(short c) {
        final String n = CrystalPlan.name(c);
        return c <= 1 || n.contains("glass") || n.contains("light_") || n.contains("cluster") || n.contains("sprouts") || n.contains("wall") || n.contains("slab") || n.contains("stairs") || n.contains("chest");
    }

    /** You can stand on it. */
    static boolean stands(short c) {
        final String n = CrystalPlan.name(c);
        return c > 1 && !n.contains("light_veil") && !n.contains("cluster") && !n.contains("sprouts") && !n.contains("wall");
    }

    static boolean passes(short c) {
        final String n = CrystalPlan.name(c);
        return c <= 1 || n.contains("light_veil") || n.contains("cluster") || n.contains("sprouts");
    }

    // ------------------------------------------------------------------ detached pieces
    /** Removes everything not attached to the mountain by a face; the light bridges float on purpose. */
    private void loose() {
        final int[] stack = new int[cells.length];
        final boolean[] held = new boolean[cells.length];
        int n = 0;
        final int start = CrystalPlan.index(80, 60, 80);
        stack[n++] = start;
        held[start] = true;
        while (n > 0) {
            final int i = stack[--n];
            for (int d : STEPS) {
                final int j = i + d;
                if (j >= 0 && j < cells.length && !held[j] && cells[j] > 1) {
                    held[j] = true;
                    stack[n++] = j;
                }
            }
        }
        removed = 0;
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] > 1 && !held[i] && !CrystalPlan.name(cells[i]).contains("light_")) {
                final int y = i / LAYER + CrystalPlan.MIN_Y;
                cells[i] = y > 110 ? CrystalPlan.NOTHING : CrystalPlan.AIR;
                removed++;
            }
        }
        // plants and clusters that have lost their soil
        for (int i = LAYER; i < cells.length - LAYER; i++) {
            final String name = cells[i] > 1 ? CrystalPlan.name(cells[i]) : "";
            if ((name.contains("sprouts") || name.contains("facing=up")) && !name.contains("chest") && lets(cells[i - LAYER]) || name.contains("facing=down") && lets(cells[i + LAYER])) {
                cells[i] = CrystalPlan.AIR;
            }
        }
    }

    // ------------------------------------------------------------------ light
    private void light() {
        final int codes = CrystalPlan.codes();
        final int[] glow = new int[codes];
        final boolean[] lets = new boolean[codes], stands = new boolean[codes], passes = new boolean[codes];
        for (short c = 0; c < codes; c++) {
            glow[c] = glow(c);
            lets[c] = lets(c);
            stands[c] = stands(c) && !CrystalPlan.name(c).contains("crystal_block");
            passes[c] = passes(c);
        }
        final byte[] level = new byte[cells.length];
        final int[] queue = new int[cells.length];
        int tail = 0;
        for (int i = 0; i < cells.length; i++) {
            if (glow[cells[i]] > 0) {
                level[i] = (byte) glow[cells[i]];
                queue[tail++] = i;
            }
        }
        spread(level, queue, tail, lets);
        final boolean[] inside = inside(lets);
        lamps = 0;
        for (int gap : new int[]{6, 4, 3}) {
            for (int i = LAYER; i < cells.length - 2 * LAYER; i++) {
                if (level[i] >= WANTED || !inside[i] || !passes[cells[i]] || !passes[cells[i + LAYER]] || !stands[cells[i - LAYER]]) {
                    continue;
                }
                final int at = niche(i, gap);
                if (at >= 0) {
                    cells[at] = CrystalBrush.LAMP;
                    level[at] = 15;
                    queue[0] = at;
                    spread(level, queue, 1, lets);
                    lamps++;
                }
            }
        }
        dark = 0;
        for (int i = LAYER; i < cells.length - 2 * LAYER; i++) {
            if (level[i] < WANTED && inside[i] && passes[cells[i]] && passes[cells[i + LAYER]] && stands[cells[i - LAYER]]) {
                dark++;
            }
        }
    }

    private void spread(byte[] level, int[] queue, int tail, boolean[] lets) {
        // queue by decreasing levels, restarted as long as a cell gains light
        final List<int[]> later = new ArrayList<>();
        int head = 0;
        int[] q = queue;
        int size = tail;
        while (true) {
            final int[] next = new int[Math.max(64, size * 6)];
            int n = 0;
            for (head = 0; head < size; head++) {
                final int i = q[head], v = level[i] - 1;
                if (v <= 0) {
                    continue;
                }
                for (int d : STEPS) {
                    final int j = i + d;
                    if (j >= 0 && j < cells.length && level[j] < v && lets[cells[j]]) {
                        level[j] = (byte) v;
                        next[n++] = j;
                    }
                }
            }
            if (n == 0) {
                return;
            }
            q = next;
            size = n;
        }
    }

    /** Cells dug under a roof: the mountain outside has sky light. */
    private boolean[] inside(boolean[] lets) {
        final boolean[] in = new boolean[cells.length];
        for (int c = 0; c < LAYER; c++) {
            boolean roof = false;
            for (int i = cells.length - LAYER + c; i >= 0; i -= LAYER) {
                if (cells[i] > 1) {
                    roof |= !lets[cells[i]] || CrystalPlan.name(cells[i]).contains("glass");
                } else if (roof && cells[i] == CrystalPlan.AIR) {
                    in[i] = true;
                }
                if (roof && passes(cells[i]) && cells[i] > 1) {
                    in[i] = true;
                }
            }
        }
        return in;
    }

    /**
     * Wall block, three blocks above the floor, or floor block failing that, in which to set a lamp near cell {@code
     * i}.
     */
    private int niche(int i, int gap) {
        int best = -1;
        double distance = 1e9;
        final int y = i / LAYER, z = i / X % Z, x = i % X;
        for (int dy = 3; dy >= -1; dy -= dy == 3 ? 1 : dy == 2 ? 3 : 1) {
            for (int dz = -gap; dz <= gap; dz++) {
                for (int dx = -gap; dx <= gap; dx++) {
                    if (x + dx < 1 || z + dz < 1 || x + dx >= X - 1 || z + dz >= Z - 1 || y + dy < 1) {
                        continue;
                    }
                    final int j = i + dx + dz * X + dy * LAYER;
                    final short c = cells[j];
                    final boolean wall = c == CrystalBrush.BRICK || c == CrystalBrush.CRACKED || c == CrystalBrush.SHELL || c == CrystalBrush.PANEL, floor = dy == -1 && (c == CrystalBrush.TILES || c == CrystalBrush.SHELL || c == CrystalBrush.PAVING || c == CrystalBrush.SAND && gap < 6 || c == CrystalBrush.SMOOTH && gap < 5);
                    if (!(dy == -1 ? floor : wall) || !(dy == -1 ? cells[j + LAYER] == CrystalPlan.AIR : cells[j + 1] == CrystalPlan.AIR || cells[j - 1] == CrystalPlan.AIR || cells[j + X] == CrystalPlan.AIR || cells[j - X] == CrystalPlan.AIR)) {
                        continue;
                    }
                    // the lamp is placed ahead, towards the cells not lit yet: half as many are needed
                    final double d = Math.abs(Math.abs(dx) + Math.abs(dz) + Math.abs(dy) - 5) * 3 - (dx + dz) + (dy == -1 ? c == CrystalBrush.TILES ? 2 : 4 : 0);
                    if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy) > 7) {
                        continue;
                    }
                    if (d < distance) {
                        distance = d;
                        best = j;
                    }
                }
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ walls
    private void walls() {
        final String base = "smooth_crystal_dungeon_stone_wall";
        final String[] sides = {"north", "south", "east", "west"};
        final int[] way = {-X, X, 1, -1};
        final short[] copy = cells.clone();
        for (int i = LAYER; i < cells.length - LAYER; i++) {
            if (copy[i] != CrystalBrush.WALL) {
                continue;
            }
            final boolean above = copy[i + LAYER] > 1;
            final StringBuilder s = new StringBuilder(base).append('[');
            final boolean[] on = new boolean[4];
            for (int k = 0; k < 4; k++) {
                final short c = copy[i + way[k]];
                on[k] = c == CrystalBrush.WALL || c > 1 && !lets(c);
                s.append(sides[k]).append('=').append(!on[k] ? "none" : above && copy[i + way[k] + LAYER] > 1 && !lets(copy[i + LAYER]) ? "tall" : "low").append(',');
            }
            final boolean line = on[0] && on[1] && !on[2] && !on[3] || on[2] && on[3] && !on[0] && !on[1];
            cells[i] = CrystalPlan.code(s.append("up=").append(!line || above).append(']').toString());
        }
    }

    /** Nothing sticks out of the plan's frame. */
    private void frame() {
        if (b.plan.get(0, CrystalPlan.MIN_Y, 0) > 1) {
            throw new IllegalStateException("Le plan des cristaux touche le bas de son cadre");
        }
    }
}
