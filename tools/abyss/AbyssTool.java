package team.useless.therift.dimension.abyss;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/**
 * Draws and checks the abyss dungeon without Minecraft. Instructions: tools/abyss/voir.sh. Textures: the top and the side of each block,
 * read from the mod's resources. View: "name x y z targetX targetY targetZ fov [cutAxis cutValue]".
 */
public final class AbyssTool {
    static AbyssCells c;
    static AbyssDraw draw;
    static int[][][] tex;
    static Path assets;
    static final Map<String, String> PROXY = new HashMap<>();

    public static void main(String[] a) throws Exception {
        assets = Path.of(a[0]);
        final File out = new File(a[1]);
        long t = System.nanoTime();
        c = new AbyssCells();
        draw = new AbyssDraw(c, a.length > 2 ? Long.parseLong(a[2]) : 2026);
        draw.run();
        System.out.printf("dessin %.1f s, palette %d%n", (System.nanoTime() - t) / 1e9, c.paletteSize());
        check();
        loose();
        textures();
        for (String line : Files.readAllLines(Path.of(a[3]))) {
            if (line.startsWith("SALLES")) {
                rooms(line.substring(6).trim(), out);
                continue;
            }
            if (line.startsWith("POINTS")) {
                for (AbyssCells.Spot s : c.spots) {
                    final double r = Math.toRadians(s.yaw());
                    view(new String[] {"p_" + s.id(), "" + (s.x() + 0.5), "" + (s.y() + 1.6), "" + (s.z() + 0.5), "" + (s.x() + 0.5 - Math.sin(r) * 10), "" + (s.y() + 1.9), "" + (s.z() + 0.5 + Math.cos(r) * 10), "80"}, out);
                }
                continue;
            }
            if (!line.isBlank() && !line.startsWith("#")) {
                view(line.trim().split("\\s+"), out);
            }
        }
    }

    /** One image per room, from the entrance, slightly raised. */
    static void rooms(String prefix, File out) throws Exception {
        for (AbyssBuild.Room r : draw.build.rooms) {
            if (!r.id.startsWith(prefix)) {
                continue;
            }
            final double side = r.ex != 0 ? r.rx : r.rz;
            double back = side * 0.8;
            int up = Math.max(4, r.low);
            int[] p = draw.build.at(r, -back, 1);
            while (back > 2 && !c.air(p[0], r.y + up, p[1])) {
                back -= 1;
                p = draw.build.at(r, -back, 1);
            }
            view(new String[] {"s_" + r.id, "" + (p[0] + 0.5), "" + (r.y + up + 0.5), "" + (p[1] + 0.5), "" + r.x, "" + (r.y + 2.5), "" + r.z, "95"}, out);
        }
    }

    static void check() {
        final AbyssBuild b = draw.build;
        long solid = 0;
        final Map<String, Integer> count = new TreeMap<>();
        for (short s : c.raw()) {
            if (s > 1) {
                solid++;
                count.merge(c.base(s), 1, Integer::sum);
            }
        }
        System.out.println("blocs " + solid + ", lampes ajoutees " + draw.finish.lamps + ", miettes " + draw.finish.crumbs + ", coffres " + c.chestCells.size());
        System.out.println(count);
        // rooms that touch
        for (AbyssBuild.Room p : b.rooms) {
            for (AbyssBuild.Room q : b.rooms) {
                if (p.id.compareTo(q.id) < 0 && p.y - 2 <= q.y + q.h + 2 && q.y - 2 <= p.y + p.h + 2) {
                    final double far = Math.hypot(p.x - q.x, p.z - q.z);
                    double best = 99;
                    for (int x = p.x - p.rx; x <= p.x + p.rx; x++) {
                        for (int z = p.z - p.rz; z <= p.z + p.rz; z++) {
                            if (b.dist(p, x, z, 0) < 1 && b.dist(q, x, z, 1.5) < 1) {
                                best = 0;
                            }
                        }
                    }
                    if (best == 0) {
                        System.out.println("SALLES SUPERPOSEES " + p.id + " " + q.id + " " + (int) far);
                    }
                }
            }
        }
        // holes: inside air touching the outside, apart from the shaft
        int leaks = 0;
        int[] ex = null;
        for (int y = 1; y < 122; y++) {
            for (int z = -204; z < 204; z++) {
                for (int x = -234; x < 234; x++) {
                    if (c.air(x, y, z) && (c.cell(x + 1, y, z) == 0 || c.cell(x - 1, y, z) == 0 || c.cell(x, y, z + 1) == 0 || c.cell(x, y, z - 1) == 0 || c.cell(x, y - 1, z) == 0)) {
                        leaks++;
                        ex = new int[] {x, y, z};
                    }
                }
            }
        }
        System.out.println("fuites " + leaks + (ex == null ? "" : " ex " + ex[0] + " " + ex[1] + " " + ex[2]));
        // on foot from the path: one-block steps, free fall
        final byte[] seen = new byte[c.raw().length];
        final Map<Long, int[]> from = new HashMap<>();
        final ArrayDeque<int[]> queue = new ArrayDeque<>();
        final AbyssCells.Spot s0 = c.spots.get(0);
        queue.add(new int[] {s0.x(), s0.y(), s0.z()});
        seen[(int) AbyssCells.key(s0.x(), s0.y(), s0.z())] = 1;
        // the hole under the central eye will open later: we start again from there
        queue.add(new int[] {6, 71, 0});
        while (!queue.isEmpty()) {
            final int[] q = queue.poll();
            for (int i = 0; i < 4; i++) {
                final int x = q[0] + (i == 0 ? 1 : i == 1 ? -1 : 0);
                final int z = q[2] + (i == 2 ? 1 : i == 3 ? -1 : 0);
                for (int y = q[1] + 1; y >= Math.max(1, q[1] - 12); y--) {
                    if (!free(x, y, z) || !free(x, y + 1, z) || y > q[1] && !free(q[0], q[1] + 2, q[2])) {
                        if (y <= q[1]) {
                            break;
                        }
                        continue;
                    }
                    if (!free(x, y - 1, z)) {
                        final int k = (int) AbyssCells.key(x, y, z);
                        if (AbyssCells.in(x, y, z) && seen[k] == 0) {
                            seen[k] = 1;
                            from.put((long) k, q);
                            queue.add(new int[] {x, y, z});
                        }
                        if (y <= q[1]) {
                            break;
                        }
                    }
                }
            }
        }
        final StringBuilder miss = new StringBuilder();
        for (AbyssBuild.Room r : b.rooms) {
            int n = 0;
            for (int x = r.x - r.rx; x <= r.x + r.rx; x++) {
                for (int z = r.z - r.rz; z <= r.z + r.rz; z++) {
                    for (int y = r.y - 10; y < r.y + r.h; y++) {
                        if (AbyssCells.in(x, y, z) && seen[(int) AbyssCells.key(x, y, z)] != 0) {
                            n++;
                        }
                    }
                }
            }
            if (n < 20) {
                miss.append(' ').append(r.id);
            }
        }
        if (System.getProperty("trace") != null) {
            final String[] t = System.getProperty("trace").split(",");
            for (AbyssBuild.Room r : b.rooms) {
                if (r.id.equals(t[0])) {
                    for (int i = 0; i < seen.length; i++) {
                        final int[] q = AbyssCells.unkey(i);
                        if (seen[i] != 0 && Math.abs(q[0] - r.x) < 5 && Math.abs(q[2] - r.z) < 5 && Math.abs(q[1] - r.y - 1) < 2) {
                            int[] p = q;
                            int n = 0;
                            while (p != null) {
                                if (n++ % 6 == 0) {
                                    System.out.print(p[0] + "," + p[1] + "," + p[2] + " ");
                                }
                                p = from.get(AbyssCells.key(p[0], p[1], p[2]));
                            }
                            System.out.println();
                            break;
                        }
                    }
                }
            }
        }
        if (System.getProperty("marche") != null) { // where a corridor stops being walkable: -Dmarche=x,z of its start
            for (AbyssBuild.Path p : b.paths) {
                if (!(p.points.get(0)[0] + "," + p.points.get(0)[2]).equals(System.getProperty("marche"))) {
                    continue;
                }
                for (double[] q : p.points) {
                    final int x = (int) Math.round(q[0]);
                    final int z = (int) Math.round(q[2]);
                    final int y = (int) Math.floor(q[1] + 0.01);
                    System.out.print(x + "," + y + "," + z + (seen[(int) AbyssCells.key(x, y + 1, z)] + seen[(int) AbyssCells.key(x, y + 2, z)] > 0 ? "+ " : "- "));
                }
                System.out.println();
            }
        }
        System.out.println("salles pas atteintes a pied depuis le sentier :" + miss);
        // can each corridor be walked through?
        for (AbyssBuild.Path p : b.paths) {
            int blocked = 0;
            double[] w = null;
            for (double[] q : p.points) {
                final int x = (int) Math.round(q[0]);
                final int z = (int) Math.round(q[2]);
                final int y = (int) Math.floor(q[1] + 0.01) + 1;
                if (!free(x, y + 1, z) || !free(x, y + 2, z)) {
                    blocked++;
                    w = q;
                }
            }
            if (blocked > 0) {
                System.out.printf("COULOIR BOUCHE %d points, vers %.0f %.0f %.0f%n", blocked, w[0], w[1], w[2]);
            }
        }
        for (AbyssCells.Spot s : c.spots) {
            if (!free(s.x(), s.y(), s.z()) || !free(s.x(), s.y() + 1, s.z()) || free(s.x(), s.y() - 1, s.z())) {
                System.out.println("POINT DE VISITE MAL POSE " + s);
            }
        }
        final StringBuilder heights = new StringBuilder(); // a visit place that lands one storey too low shows here
        c.spots.forEach(s -> heights.append(' ').append(s.id()).append('=').append(s.y()));
        System.out.println(c.spots.size() + " points de visite :" + heights);
        if (System.getProperty("colonne") != null) { // what stands in one column: -Dcolonne=x,z
            final String[] q = System.getProperty("colonne").split(",");
            String last = "";
            for (int y = 179; y >= 0; y--) {
                final String n = c.name(c.cell(Integer.parseInt(q[0]), y, Integer.parseInt(q[1])));
                if (!n.equals(last)) {
                    System.out.println("  " + y + " " + n);
                }
                last = n;
            }
        }
    }

    /** Small pieces that touch nothing (six faces), then floors without any light. */
    static void loose() {
        final short[] raw = c.raw();
        final boolean[] mark = new boolean[raw.length];
        int pieces = 0;
        int dark = 0;
        for (int i = 0; i < raw.length; i++) {
            final int[] p = AbyssCells.unkey(i);
            if (c.air(p[0], p[1], p[2]) && c.air(p[0], p[1] + 1, p[2]) && c.kind(c.cell(p[0], p[1] - 1, p[2])) == 1 && draw.finish.lightAt(p[0], p[1], p[2]) == 0 && !sky(p[0], p[1], p[2])) {
                if (dark++ < 12) {
                    System.out.println("sans lumiere " + p[0] + " " + p[1] + " " + p[2] + " sur " + c.base(c.cell(p[0], p[1] - 1, p[2])));
                }
            }
            if (raw[i] <= 1 || mark[i]) {
                continue;
            }
            final ArrayDeque<int[]> queue = new ArrayDeque<>();
            queue.add(p);
            mark[i] = true;
            int n = 0;
            final Map<String, Integer> what = new TreeMap<>();
            while (!queue.isEmpty()) {
                final int[] q = queue.poll();
                n++;
                if (n < 400) {
                    what.merge(c.base(c.cell(q[0], q[1], q[2])), 1, Integer::sum);
                }
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    final int[] o = {q[0] + d[0], q[1] + d[1], q[2] + d[2]};
                    if (c.cell(o[0], o[1], o[2]) > 1 && !mark[(int) AbyssCells.key(o[0], o[1], o[2])]) {
                        mark[(int) AbyssCells.key(o[0], o[1], o[2])] = true;
                        queue.add(o);
                    }
                }
            }
            if (n < 400) {
                pieces++;
                System.out.println("morceau " + p[0] + " " + p[1] + " " + p[2] + " : " + what);
            }
        }
        System.out.println(pieces + " morceaux, " + dark + " cases sans lumiere");
    }

    static boolean free(int x, int y, int z) {
        final int id = c.cell(x, y, z);
        if (id <= 1) {
            return true;
        }
        final String n = c.base(id);
        if (n.equals("rift_glass") || n.equals("gaze_walkway") || n.equals("rift_edge") || n.equals("reef_glass") || n.equals("vat_glass") || n.equals("vat_liquid") || n.endsWith("_stairs") || n.endsWith("_wall") || n.equals("chest") || n.equals("reef_grille")
                || n.contains("_pane")) {
            return false;
        }
        return c.kind(id) != 1;
    }

    // ------------------------------------------------------------------ textures
    static int[] load(String name) throws Exception {
        final File f = assets.resolve("textures/block/" + name + ".png").toFile();
        if (!f.exists()) {
            return null;
        }
        final BufferedImage im = ImageIO.read(f);
        final int[] out = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                out[y * 16 + x] = im.getRGB(x * im.getWidth() / 16, y * im.getWidth() / 16);
            }
        }
        return out;
    }

    static void textures() throws Exception {
        tex = new int[c.paletteSize()][][];
        for (int i = 2; i < tex.length; i++) {
            final String n = c.base(i);
            String m = n;
            for (String[] r : new String[][] {{"_brick_slab", "_bricks"}, {"_brick_wall", "_bricks"}, {"_brick_stairs", "_bricks"}, {"_tile_slab", "_tiles"}, {"_stone_slab", "_stone"},
                {"_stone_stairs", "_stone"}, {"_moss_carpet", "_moss"}, {"mist_slab", "mist_planks"}, {"rift_ash_layer", "rift_ash"}, {"rift_water", "rift_water_still"}, {"grille", "bronze"}, {"petrified_wood", "petrified_log"}, {"dusk_wood", "dusk_log"}, {"specimen_socket", "abyss_nerve"}}) {
                m = m.replace(r[0], r[1]);
            }
            for (String[] r : new String[][] {{"airship_canvas", "_0"}, {"castaway_table", "_0"}, {"canvas_rug_violet", "_0"}, {"castaway_bunk", "_blanket"}, {"castaway_bunk_amber", "_blanket"}, {"castaway_crate", "_planks"}, {"castaway_shelf", "castaway_books"},
                {"castaway_lamp", "_glow"}, {"castaway_stool", "castaway_table_1"}, {"castaway_workbench", "castaway_table_2"}, {"castaway_counter", "_front"}, {"castaway_stove", "castaway_iron"}, {"ship_wheel", "castaway_table_1"}, {"chart_rack", "castaway_books"}, {"sawdust", "castaway_table_0"}, {"drying_herbs", "black_fern"}}) {
                m = m.equals(r[0]) || m.endsWith("_" + r[0]) ? r[1].startsWith("_") ? m + r[1] : r[1] : m;
            }
            int[] side = load(m + "_side");
            if (side == null) {
                side = load(m);
            }
            int[] top = load(m + "_top");
            if (side == null) {
                side = top;
            }
            if (side == null) {
                side = new int[256];
                final int col = n.equals("chest") ? 0xFFB0803A : n.equals("chain") ? 0xFF555566 : n.contains("water") ? 0xFF5A48C8 : 0xFFFF00FF;
                java.util.Arrays.fill(side, col);
                if (col == 0xFFFF00FF) {
                    System.out.println("sans texture : " + n);
                }
            }
            tex[i] = new int[][] {side, top == null ? side : top};
        }
    }

    /** Box of the block: bottom and top height, margin; null = cube. */
    static double[] shape(int id) {
        final String n = c.name(id);
        if (n.contains("type=bottom") || n.contains("_layer")) {
            return new double[] {0, 0.5, 0};
        }
        if (n.contains("type=top")) {
            return new double[] {0.5, 1, 0};
        }
        if (n.contains("_carpet")) {
            return new double[] {0, 0.07, 0};
        }
        if (n.contains("abyss_bars")) {
            return n.contains("north=true") || n.contains("south=true") ? new double[] {0, 1, 0.44, 0} : new double[] {0, 1, 0, 0.44};
        }
        if (n.contains("_rug") || n.contains("sawdust")) {
            return new double[] {0, 0.07, 0};
        }
        if (n.contains("_bunk") || n.contains("_stool")) {
            return new double[] {0, 0.5, 0.05};
        }
        if (n.contains("castaway_lamp")) {
            return new double[] {0.2, 0.8, 0.3};
        }
        if (n.contains("castaway_") || n.contains("chart_")) {
            return new double[] {0, 1, 0.02};
        }
        if (n.contains("_wall")) {
            return new double[] {0, 1, 0.25};
        }
        if (n.contains("chest")) {
            return new double[] {0, 0.87, 0.06};
        }
        return c.kind(id) == 2 && !n.contains("stairs") && !n.contains("rift_edge") && !n.contains("rift_depth") && !n.contains("glass") && !n.contains("walkway") && !n.contains("water") && !n.contains("liquid")
                && !n.contains("grille") ? new double[] {0, 0.9, 0.3} : null;
    }

    static void view(String[] v, File out) throws Exception {
        final double ox = Double.parseDouble(v[1]);
        final double oy = Double.parseDouble(v[2]);
        final double oz = Double.parseDouble(v[3]);
        double fx = Double.parseDouble(v[4]) - ox;
        double fy = Double.parseDouble(v[5]) - oy;
        double fz = Double.parseDouble(v[6]) - oz;
        final double len = Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= len;
        fy /= len;
        fz /= len;
        final double fov = Math.tan(Math.toRadians(Double.parseDouble(v[7]) / 2));
        final int w = Integer.getInteger("w", 960);
        final int h = w * 9 / 16;
        // cut: only what lies beyond the plane axis=value is seen (x>, x<, y<, z>, z<)
        final String cut = v.length > 8 ? v[8] : "";
        final double at = v.length > 9 ? Double.parseDouble(v[9]) : 0;
        double rx = -fz;
        double rz = fx;
        final double rl = Math.hypot(rx, rz);
        rx = rl < 1e-6 ? 1 : rx / rl;
        rz = rl < 1e-6 ? 0 : rz / rl;
        final double ux = -rz * fy;
        final double uy = rz * fx - rx * fz;
        final double uz = rx * fy;
        final int[] shapes = new int[0];
        final double[][] box = new double[c.paletteSize()][];
        for (int i = 2; i < box.length; i++) {
            box[i] = shape(i);
        }
        final BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        final double ffx = fx;
        final double ffy = fy;
        final double ffz = fz;
        final double rrx = rx;
        final double rrz = rz;
        IntStream.range(0, h).parallel().forEach(py -> {
            for (int px = 0; px < w; px++) {
                double r = 0;
                double g = 0;
                double bl = 0;
                for (int s = 0; s < 2; s++) {
                    final double a = ((px + 0.25 + s * 0.5) / w * 2 - 1) * fov;
                    final double e = (1 - (py + 0.25 + (1 - s) * 0.5) / h * 2) * fov * h / w;
                    final double[] col = ray(ox, oy, oz, ffx + rrx * a + ux * e, ffy + uy * e, ffz + rrz * a + uz * e, box, cut, at);
                    r += col[0] / 2;
                    g += col[1] / 2;
                    bl += col[2] / 2;
                }
                im.setRGB(px, py, tone(r) << 16 | tone(g) << 8 | tone(bl));
            }
        });
        ImageIO.write(im, "png", new File(out, v[0] + ".png"));
    }

    static int tone(double v) {
        return (int) Math.max(0, Math.min(255, Math.pow(Math.max(0, v), 0.8) * 255));
    }

    static double[] ray(double ox, double oy, double oz, double dx, double dy, double dz, double[][] box, String cut, double at) {
        final double n = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= n;
        dy /= n;
        dz /= n;
        double t = 0;
        if (!cut.isEmpty()) {
            final double o = cut.charAt(0) == 'x' ? ox : cut.charAt(0) == 'y' ? oy : oz;
            final double d = cut.charAt(0) == 'x' ? dx : cut.charAt(0) == 'y' ? dy : dz;
            final double k = (at - o) / d;
            if (k > 0) {
                t = k + 1e-4;
            } else if (cut.charAt(1) == '>' ? o < at : o > at) {
                return new double[] {0.05, 0.03, 0.09};
            }
        }
        final double start = t;
        double x = ox + dx * t;
        double y = oy + dy * t;
        double z = oz + dz * t;
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        final int sx = dx > 0 ? 1 : -1;
        final int sy = dy > 0 ? 1 : -1;
        final int sz = dz > 0 ? 1 : -1;
        double tx = ((dx > 0 ? ix + 1 : ix) - ox) / dx;
        double ty = ((dy > 0 ? iy + 1 : iy) - oy) / dy;
        double tz = ((dz > 0 ? iz + 1 : iz) - oz) / dz;
        int face = cut.isEmpty() ? 1 : cut.charAt(0) == 'x' ? 0 : cut.charAt(0) == 'y' ? 1 : 2;
        int lx = ix;
        int ly = iy;
        int lz = iz;
        double addR = 0;
        double addG = 0;
        double addB = 0;
        double keep = 1;
        for (int i = 0; i < 1400; i++) {
            final int id = c.cell(ix, iy, iz);
            if (id > 1) {
                double hit = t;
                int hf = face;
                boolean ok = true;
                if (box[id] != null) {
                    final double[] q = box[id];
                    double lo = 0;
                    double hi = 1e9;
                    final double[] o = {ox, oy, oz};
                    final double[] d = {dx, dy, dz};
                    final double[] mn = {ix + q[2], iy + q[0], iz + q[q.length - 1 == 3 ? 3 : 2]};
                    final double[] mx = {ix + 1 - q[2], iy + q[1], iz + 1 - q[q.length - 1 == 3 ? 3 : 2]};
                    for (int k = 0; k < 3; k++) {
                        double a = (mn[k] - o[k]) / d[k];
                        double b = (mx[k] - o[k]) / d[k];
                        if (a > b) {
                            final double m = a;
                            a = b;
                            b = m;
                        }
                        if (a > lo) {
                            lo = a;
                            hf = k;
                        }
                        hi = Math.min(hi, b);
                    }
                    ok = lo < hi && hi > start;
                    hit = Math.max(lo, start);
                }
                if (ok) {
                    final double hx = ox + dx * hit;
                    final double hy = oy + dy * hit;
                    final double hz = oz + dz * hit;
                    final double u = hf == 0 ? hz : hx;
                    final double v = hf == 1 ? hz : -hy;
                    final int[] tx0 = tex[id][hf == 1 ? 1 : 0];
                    final int col = tx0[((int) Math.floor(v * 16) & 15) * 16 + ((int) Math.floor(u * 16) & 15)];
                    final String nm = c.base(id);
                    double alpha = (col >>> 24) / 255.0;
                    if (nm.contains("glass") || nm.contains("water") || nm.contains("liquid")) {
                        alpha = Math.max(alpha * 0.8, 0.35);
                    }
                    if (alpha > 0.05) {
                        double li = Math.max(draw.finish.lightAt(lx, ly, lz), box[id] != null ? draw.finish.lightAt(ix, iy, iz) : 0);
                        final int own = c.light(id);
                        li = Math.max(li, own);
                        double b = 0.05 + 0.95 * Math.pow(li / 15.0, 1.5);
                        // The Rift's sky lights what is in the open
                        if (hf == 1 && sky(lx, ly, lz) || hf != 1 && ly > 78 && sky(lx, ly, lz)) {
                            b = Math.max(b, 0.42);
                        }
                        b *= own > 6 ? 1 : hf == 1 ? dy < 0 ? 1 : 0.55 : hf == 0 ? 0.66 : 0.82;
                        final double fog = Math.min(0.7, Math.max(0, hit - 140) / 900);
                        final double k = keep * alpha;
                        addR += k * ((col >> 16 & 255) / 255.0 * b * (1 - fog) + 0.12 * fog);
                        addG += k * ((col >> 8 & 255) / 255.0 * b * (1 - fog) + 0.06 * fog);
                        addB += k * ((col & 255) / 255.0 * b * (1 - fog) + 0.2 * fog);
                        keep *= 1 - alpha;
                        if (keep < 0.03) {
                            return new double[] {addR, addG, addB};
                        }
                    }
                }
            } else {
                lx = ix;
                ly = iy;
                lz = iz;
            }
            if (tx < ty && tx < tz) {
                t = tx;
                tx += sx / dx;
                ix += sx;
                face = 0;
            } else if (ty < tz) {
                t = ty;
                ty += sy / dy;
                iy += sy;
                face = 1;
            } else {
                t = tz;
                tz += sz / dz;
                iz += sz;
                face = 2;
            }
            if (t > 1100) {
                break;
            }
        }
        final double up = Math.max(0, dy);
        return new double[] {addR + keep * (0.07 + 0.1 * (1 - up)), addG + keep * (0.03 + 0.03 * (1 - up)), addB + keep * (0.13 + 0.14 * (1 - up))};
    }

    static boolean sky(int x, int y, int z) {
        for (int k = y; k < AbyssCells.SIZE_Y; k++) {
            if (c.kind(c.cell(x, k, z)) == 1) {
                return false;
            }
        }
        return true;
    }
}
