package team.useless.therift.dimension.abyss;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Last pass: walls connected, crumbs removed, light on every path. */
final class AbyssFinish {
    private static final int[][] SIX = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private final AbyssBuild b;
    private final AbyssCells c;
    final byte[] light = new byte[AbyssCells.SIZE_X * AbyssCells.SIZE_Y * AbyssCells.SIZE_Z];
    int lamps;
    int crumbs;

    AbyssFinish(AbyssBuild build) {
        b = build;
        c = build.c;
    }

    void run() {
        crumbs();
        pits();
        light();
        plants();
        walls();
    }

    /** A cloud under the island may float alone, but never as a few stray blocks. */
    private static final int CLOUD = 40;

    /** Pieces of fewer than 400 blocks touching nothing; the real clouds stay. */
    private void crumbs() {
        final short[] raw = c.raw();
        final int[] mark = new int[raw.length];
        final int sx = AbyssCells.SIZE_X;
        final int sxz = sx * AbyssCells.SIZE_Z;
        int[] queue = new int[1 << 16];
        int next = 1;
        for (int i = 0; i < raw.length; i++) {
            if (raw[i] <= AbyssCells.AIR || mark[i] != 0) {
                continue;
            }
            int head = 0;
            int tail = 0;
            queue[tail++] = i;
            mark[i] = next;
            while (head < tail) {
                final int p = queue[head++];
                for (int d : new int[] {1, -1, sx, -sx, sxz, -sxz}) {
                    final int q = p + d;
                    if (q >= 0 && q < raw.length && mark[q] == 0 && raw[q] > AbyssCells.AIR) {
                        mark[q] = next;
                        if (tail == queue.length) {
                            queue = Arrays.copyOf(queue, tail * 2);
                        }
                        queue[tail++] = q;
                    }
                }
            }
            final boolean cloud = c.base(raw[i]).equals("rift_cloud");
            if (tail < (cloud ? CLOUD : 400)) {
                crumbs += tail;
                for (int k = 0; k < tail; k++) {
                    raw[queue[k]] = (short) (cloud ? AbyssCells.NONE : AbyssCells.AIR);
                    c.chestCells.remove((long) queue[k]);
                }
            }
            next++;
        }
    }

    /** Soils the mod's plants grow on (tag {@code therift:biome_soil}). */
    private static final Set<String> SOIL = Set.of("rift_ash", "ash_gravel", "crystal_sand", "crystal_sandstone", "banded_stone", "pink_banded_stone", "white_banded_stone", "mauve_banded_stone", "geode_shell", "abyss_stone", "cobbled_abyss_stone", "cracked_abyss_stone", "mossy_riftstone", "riftstone", "rift_slate", "rift_dirt", "rift_grass_block", "golden_moss_block", "rift_moss_block", "abyss_moss", "veined_abyss_moss");
    private static final Set<String> PLANTS = Set.of("black_fern", "red_bulb", "crystal_sprouts", "golden_reef_flower", "blue_reef_flower");

    /** A plant on stone would fall at the first block touched next to it: it is removed. */
    private void plants() {
        for (int y = 1; y < AbyssCells.SIZE_Y; y++) {
            for (int z = AbyssCells.MIN_Z; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z; z++) {
                for (int x = AbyssCells.MIN_X; x < AbyssCells.MIN_X + AbyssCells.SIZE_X; x++) {
                    final int id = c.cell(x, y, z);
                    if (id <= AbyssCells.AIR) {
                        continue;
                    }
                    final String n = c.base(id);
                    if (PLANTS.contains(n) && !SOIL.contains(c.base(c.cell(x, y - 1, z)))) {
                        b.air(x, y, z);
                    } else if (n.equals("abyss_tendrils_plant") && !c.base(c.cell(x, y - 1, z)).startsWith("abyss_tendrils")) {
                        b.set(x, y, z, "abyss_tendrils");
                    }
                }
            }
        }
    }

    /** Bottom of the black pits: a faint rim along the walls and a few veins, so that whoever falls in still sees something. */
    private void pits() {
        for (int y = 1; y < AbyssWell.SURFACE; y++) {
            for (int z = AbyssCells.MIN_Z + 1; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z - 1; z++) {
                for (int x = AbyssCells.MIN_X + 1; x < AbyssCells.MIN_X + AbyssCells.SIZE_X - 1; x++) {
                    if (c.cell(x, y, z) <= AbyssCells.AIR || !c.base(c.cell(x, y, z)).equals("abyss_eye_pupil") || !c.air(x, y + 1, z) || !c.air(x, y + 2, z)) {
                        continue;
                    }
                    if (c.full(x + 1, y + 1, z) || c.full(x - 1, y + 1, z) || c.full(x, y + 1, z + 1) || c.full(x, y + 1, z - 1)) {
                        b.set(x, y, z, "abyss_eyelid_rim");
                    } else if (Math.abs(b.noise(x, y, z, 7, 123) - 0.5) < 0.035) {
                        b.set(x, y, z, "abyss_nerve");
                    }
                }
            }
        }
    }

    private void spread(ArrayDeque<int[]> queue) {
        while (!queue.isEmpty()) {
            final int[] q = queue.poll();
            final int level = light[(int) AbyssCells.key(q[0], q[1], q[2])] - 1;
            if (level <= 0) {
                continue;
            }
            for (int[] d : SIX) {
                final int x = q[0] + d[0];
                final int y = q[1] + d[1];
                final int z = q[2] + d[2];
                if (!AbyssCells.in(x, y, z) || c.kind(c.cell(x, y, z)) == 1) {
                    continue;
                }
                final int k = (int) AbyssCells.key(x, y, z);
                if (light[k] < level) {
                    light[k] = (byte) level;
                    queue.add(new int[] {x, y, z});
                }
            }
        }
    }

    private void source(ArrayDeque<int[]> queue, int x, int y, int z) {
        final int l = c.light(c.cell(x, y, z));
        if (l > 0) {
            light[(int) AbyssCells.key(x, y, z)] = (byte) l;
            queue.add(new int[] {x, y, z});
        }
    }

    int lightAt(int x, int y, int z) {
        return AbyssCells.in(x, y, z) ? light[(int) AbyssCells.key(x, y, z)] : 0;
    }

    private void light() {
        final ArrayDeque<int[]> queue = new ArrayDeque<>();
        final List<int[]> dark = new ArrayList<>();
        for (int y = 0; y < AbyssCells.SIZE_Y; y++) {
            for (int z = AbyssCells.MIN_Z; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z; z++) {
                for (int x = AbyssCells.MIN_X; x < AbyssCells.MIN_X + AbyssCells.SIZE_X; x++) {
                    source(queue, x, y, z);
                    if (c.air(x, y, z) && c.air(x, y + 1, z) && c.kind(c.cell(x, y - 1, z)) != 0 && y < AbyssWell.SURFACE + 1 && !tooFar(x, y, z)) {
                        dark.add(new int[] {x, y, z});
                    }
                }
            }
        }
        spread(queue);
        for (int[] q : dark) {
            if (lightAt(q[0], q[1], q[2]) >= DIM) {
                continue;
            }
            final int[] spot = lampSpot(q[0], q[1], q[2]);
            if (spot == null) {
                continue;
            }
            b.set(spot[0], spot[1], spot[2], lampOf(spot));
            lamps++;
            source(queue, spot[0], spot[1], spot[2]);
            spread(queue);
        }
    }

    /** Below light level {@code DIM}, a path gets a lamp. */
    private static final int DIM = 6;

    /** Outside, or the intended darkness at the bottom of a void. */
    private boolean tooFar(int x, int y, int z) {
        if (c.base(c.cell(x, y - 1, z)).equals("abyss_eye_pupil")) {
            return true;
        }
        for (int k = y; k < AbyssCells.SIZE_Y; k++) {
            if (c.cell(x, k, z) > AbyssCells.AIR && c.kind(c.cell(x, k, z)) == 1) {
                return false;
            }
        }
        return Math.abs(z) > 84 || Math.abs(x) > 124 || AbyssWell.almond(x, z) > 1.02;
    }

    /** Lamp in a wall three or four blocks above the floor, otherwise in the ceiling, otherwise in the paving. */
    private int[] lampSpot(int x, int y, int z) {
        int[] best = null;
        double score = 1e9;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                for (int up = 3; up <= 4; up++) {
                    final int px = x + dx;
                    final int pz = z + dz;
                    final double far = Math.hypot(dx, dz);
                    // one lamp every five blocks of wall rather than in clusters
                    final double rank = far + (up == 3 ? 0 : 0.5) + (Math.floorMod(c.open(px + 1, y + up, pz) || c.open(px - 1, y + up, pz) ? pz : px, 5) == 0 ? 0 : 4);
                    if (Math.abs(dx) + Math.abs(dz) + up > 9 || rank >= score || !lampable(px, y + up, pz)) {
                        continue;
                    }
                    for (int[] d : SIX) {
                        // never on furniture: three blocks of stone behind the lamp
                        if (d[1] == 0 && c.full(px - d[0], y + up, pz - d[2]) && c.full(px - 2 * d[0], y + up, pz - 2 * d[2]) && c.full(px - 3 * d[0], y + up, pz - 3 * d[2]) && c.air(px + d[0], y + up, pz + d[2]) && c.air(px + d[0], y + up - 1, pz + d[2]) && sees(px + d[0], y + up, pz + d[2], x, y + 1, z)) {
                            score = rank;
                            best = new int[] {px, y + up, pz};
                        }
                    }
                }
            }
        }
        if (best != null) {
            return best;
        }
        for (int up = 2; up <= 7; up++) {
            if (!c.air(x, y + up, z)) {
                return lampable(x, y + up, z) && c.full(x, y + up + 1, z) ? new int[] {x, y + up, z} : null;
            }
        }
        // on the floor, following the paving grid
        for (int r = 0; r <= 5; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) < 9 && Math.floorMod(x + dx, 8) == 0 && Math.floorMod(z + dz + (Math.floorMod(x + dx, 16) == 0 ? 0 : 4), 8) == 0 && lampable(x + dx, y - 1, z + dz) && c.full(x + dx, y - 2, z + dz) && c.air(x + dx, y, z + dz)) {
                        return new int[] {x + dx, y - 1, z + dz};
                    }
                }
            }
        }
        return lampable(x, y - 1, z) && c.full(x, y - 2, z) && c.full(x + 1, y - 1, z) && c.full(x - 1, y - 1, z) && c.full(x, y - 1, z + 1) && c.full(x, y - 1, z - 1) ? new int[] {x, y - 1, z} : null;
    }

    private boolean lampable(int x, int y, int z) {
        final int id = c.cell(x, y, z);
        if (c.kind(id) != 1) {
            return false;
        }
        final String n = c.base(id);
        return n.contains("dungeon_bricks") || n.contains("dungeon_tiles") || n.contains("dungeon_paving") || n.contains("dungeon_stone") || n.endsWith("abyss_stone") || n.startsWith("swallowed")
                || n.equals("rift_slate") || n.endsWith("sandstone") || n.equals("geode_shell") || n.equals("cobbled_rift_slate") || n.equals("reef_ceiling") || n.equals("bleached_coral_block")
                || n.equals("abyss_eyelid") || n.endsWith("_sand") || n.equals("rift_ash") || n.equals("golden_moss_block") || n.equals("shell_gravel") || n.equals("ash_gravel");
    }

    private boolean sees(double x0, double y0, double z0, double x1, double y1, double z1) {
        final double n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0))) * 1.5);
        for (int i = 1; i < n; i++) {
            final double t = i / n;
            if (c.full((int) Math.round(x0 + (x1 - x0) * t), (int) Math.round(y0 + (y1 - y0) * t), (int) Math.round(z0 + (z1 - z0) * t))) {
                return false;
            }
        }
        return true;
    }

    /** Lamp matching the stone it replaces. */
    private String lampOf(int[] p) {
        final AbyssBuild.Room r = b.rooms.stream().filter(o -> Math.abs(p[0] - o.x) <= o.rx + 4 && Math.abs(p[2] - o.z) <= o.rz + 4 && p[1] >= o.y - 12 && p[1] <= o.y + o.h + 3).findFirst().orElse(null);
        if (r != null) {
            return r.style.lamp;
        }
        for (AbyssBuild.Path q : b.paths) {
            final double[] v = q.columns.get(AbyssCells.key(p[0], 0, p[2]));
            if (v != null && p[1] >= v[1] - 3 && p[1] <= v[1] + q.height + 3) {
                return q.style.lamp;
            }
        }
        return "abyss_dungeon_lamp";
    }

    // ------------------------------------------------------------------ walls
    private boolean joins(int x, int y, int z) {
        final int id = c.cell(x, y, z);
        return c.kind(id) == 1 || id > AbyssCells.AIR && (c.base(id).endsWith("_wall") || c.base(id).equals("abyss_bars"));
    }

    private void walls() {
        final List<int[]> found = new ArrayList<>();
        for (int y = 0; y < AbyssCells.SIZE_Y; y++) {
            for (int z = AbyssCells.MIN_Z; z < AbyssCells.MIN_Z + AbyssCells.SIZE_Z; z++) {
                for (int x = AbyssCells.MIN_X; x < AbyssCells.MIN_X + AbyssCells.SIZE_X; x++) {
                    final int id = c.cell(x, y, z);
                    if (id > AbyssCells.AIR && (c.base(id).endsWith("_wall") || c.base(id).equals("abyss_bars"))) {
                        found.add(new int[] {x, y, z, id});
                    }
                }
            }
        }
        final List<String> done = new ArrayList<>();
        for (int[] q : found) {
            final boolean n = joins(q[0], q[1], q[2] - 1);
            final boolean s = joins(q[0], q[1], q[2] + 1);
            final boolean e = joins(q[0] + 1, q[1], q[2]);
            final boolean w = joins(q[0] - 1, q[1], q[2]);
            if (c.base(q[3]).equals("abyss_bars")) {
                done.add("abyss_bars[east=" + e + ",north=" + n + ",south=" + s + ",waterlogged=false,west=" + w + "]");
                continue;
            }
            final int over = c.cell(q[0], q[1] + 1, q[2]);
            final boolean covered = c.kind(over) == 1;
            final boolean straight = n && s && !e && !w || e && w && !n && !s;
            final String on = covered ? "tall" : "low";
            done.add(c.base(q[3]) + "[east=" + (e ? on : "none") + ",north=" + (n ? on : "none") + ",south=" + (s ? on : "none") + ",up=" + (!straight || over > AbyssCells.AIR && !covered)
                    + ",waterlogged=false,west=" + (w ? on : "none") + "]");
        }
        for (int i = 0; i < found.size(); i++) {
            final int[] q = found.get(i);
            b.set(q[0], q[1], q[2], done.get(i));
        }
    }
}
