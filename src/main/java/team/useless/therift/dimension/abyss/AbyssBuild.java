package team.useless.therift.dimension.abyss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/** Drawing tools for the abyss dungeon: rooms, corridors, vaults, pillars, eyes, rifts. Pure Java, see {@link AbyssCells}. */
class AbyssBuild {
    enum Shape { ROUND, OCTAGON, HALL, CAVE, ALMOND }

    interface Decor {
        void draw(Room r);
    }

    /**
     * A room: floor at height {@code y} (floor block), vault of {@code h} blocks at its highest, straight walls over {@code low}
     * blocks.
     */
    static final class Room {
        final String id;
        final String fr;
        final String en;
        final int x;
        final int y;
        final int z;
        final int rx;
        final int rz;
        final int h;
        int low = 5;
        int ribs = 8;
        double turn;
        /** Walls more or less eaten by the rock, from 0 to 1. */
        double rough = 0.35;
        final AbyssStyle style;
        final Shape shape;
        final Decor decor;
        /** Direction (dx, dz) of the entrance: used to orient the decor and the visit. */
        double ex = 0;
        double ez = 1;

        Room(String id, String fr, String en, int x, int y, int z, int rx, int rz, int h, AbyssStyle style, Shape shape, Decor decor) {
            this.id = id;
            this.fr = fr;
            this.en = en;
            this.x = x;
            this.y = y;
            this.z = z;
            this.rx = rx;
            this.rz = rz;
            this.h = h;
            this.style = style;
            this.shape = shape;
            this.decor = decor;
        }

        Room low(int v) {
            low = v;
            return this;
        }

        Room ribs(int v) {
            ribs = v;
            return this;
        }

        Room rough(double v) {
            rough = v;
            return this;
        }
    }

    /** A corridor: smoothed broken line, slab floor. */
    static final class Path {
        final List<double[]> points;
        final int width;
        final int height;
        final AbyssStyle style;
        final Map<Long, double[]> columns = new HashMap<>();
        double length;

        Path(List<double[]> points, int width, int height, AbyssStyle style) {
            this.points = points;
            this.width = width;
            this.height = height;
            this.style = style;
        }
    }

    final AbyssCells c;
    final long seed;
    final SplittableRandom random;
    final List<Room> rooms = new ArrayList<>();
    final List<Path> paths = new ArrayList<>();
    private final Map<AbyssStyle, int[]> mats = new HashMap<>();

    AbyssBuild(AbyssCells cells, long seed) {
        this.c = cells;
        this.seed = seed;
        this.random = new SplittableRandom(seed);
    }

    // ------------------------------------------------------------------ fixed randomness
    static double hash(long seed, int x, int y, int z) {
        long h = seed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    double rnd(int x, int y, int z) {
        return hash(seed, x, y, z);
    }

    /** Soft noise from 0 to 1; {@code s} = size of the patches. */
    double noise(double x, double y, double z, double s, int salt) {
        x /= s;
        y /= s;
        z /= s;
        final int ix = (int) Math.floor(x);
        final int iy = (int) Math.floor(y);
        final int iz = (int) Math.floor(z);
        final double fx = smooth(x - ix);
        final double fy = smooth(y - iy);
        final double fz = smooth(z - iz);
        double v = 0;
        for (int i = 0; i < 8; i++) {
            final int dx = i & 1;
            final int dy = i >> 1 & 1;
            final int dz = i >> 2;
            v += hash(seed + salt * 7919L, ix + dx, iy + dy, iz + dz) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        }
        return v;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ------------------------------------------------------------------ simple placing
    void set(int x, int y, int z, String block) {
        c.cell(x, y, z, block == null ? AbyssCells.AIR : c.id(block));
    }

    void air(int x, int y, int z) {
        c.cell(x, y, z, AbyssCells.AIR);
    }

    /** Places only into empty cells. */
    void put(int x, int y, int z, String block) {
        if (c.open(x, y, z)) {
            set(x, y, z, block);
        }
    }

    /** Replaces only a full cube. */
    void swap(int x, int y, int z, String block) {
        if (c.full(x, y, z)) {
            set(x, y, z, block);
        }
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
                    set(x, y, z, block);
                }
            }
        }
    }

    void disc(double cx, int y, double cz, double r, String block) {
        for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
            for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) {
                if (Math.hypot(x - cx, z - cz) <= r) {
                    set(x, y, z, block);
                }
            }
        }
    }

    void ring(double cx, int y, double cz, double r0, double r1, String block) {
        for (int x = (int) Math.floor(cx - r1); x <= cx + r1; x++) {
            for (int z = (int) Math.floor(cz - r1); z <= cz + r1; z++) {
                final double d = Math.hypot(x - cx, z - cz);
                if (d > r0 && d <= r1) {
                    set(x, y, z, block);
                }
            }
        }
    }

    void blob(double cx, double cy, double cz, double rx, double ry, double rz, String... blocks) {
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) {
            for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++) {
                for (int z = (int) Math.floor(cz - rz); z <= cz + rz; z++) {
                    final double d = Math.sqrt(sq((x - cx) / rx) + sq((y - cy) / ry) + sq((z - cz) / rz));
                    if (d + (noise(x, y, z, 2.5, 5) - 0.5) * 0.3 <= 1) {
                        set(x, y, z, blocks[(int) (noise(x, y, z, 2, 6) * 0.999 * blocks.length)]);
                    }
                }
            }
        }
    }

    static double sq(double v) {
        return v * v;
    }

    // ------------------------------------------------------------------ materials
    /** Wall: bricks, flows of raw stone breaking through them, cracks, eroded corners. */
    String wallOf(AbyssStyle s, int x, int y, int z, double rough) {
        final double rock = noise(x, y, z, 7, 1);
        if (rock > 0.86 - rough * 0.55) {
            return rnd(x, y, z) < 0.3 ? s.rough : s.rock;
        }
        final double eaten = noise(x, y * 0.6, z, 5, 2);
        if (s != AbyssStyle.ABYSS && eaten > 0.62) {
            return s.eaten;
        }
        if (s == AbyssStyle.ABYSS && eaten > 0.76) {
            return s.eaten;
        }
        if (s == AbyssStyle.NERVE && eaten < 0.42) {
            return "abyss_eyelid";
        }
        final double r = rnd(x, y, z);
        if (r < 0.1) {
            return s.cracked;
        }
        return s != AbyssStyle.ABYSS && noise(x, y, z, 4, 3) > 0.66 ? s.second : s.bricks;
    }

    /** Floor: paving in the middle, a ring of tiles, smooth edge, a pattern every six blocks. */
    String floorOf(AbyssStyle s, int x, int y, int z, double d) {
        final double r = rnd(x, y, z);
        if (d > 0.9) {
            return s.smooth;
        }
        if (d > 0.8) {
            return s.tiles;
        }
        if (noise(x, y, z, 6, 4) > 0.8) {
            return r < 0.35 ? s.rough : s.rock;
        }
        if (d > 0.44 && d < 0.5) {
            return s.tiles;
        }
        return r < 0.04 ? s.cracked : s.paving;
    }

    String ceilOf(AbyssStyle s, int x, int y, int z, double rough) {
        return noise(x, y, z, 6, 8) > 0.72 - rough * 0.3 ? s.rock : noise(x, y, z, 4, 9) > 0.7 ? s.bricks : s.ceiling;
    }

    // ------------------------------------------------------------------ rooms
    double dist(Room r, double x, double z, double grow) {
        final double a = (x - r.x) / (r.rx + grow);
        final double b = (z - r.z) / (r.rz + grow);
        return switch (r.shape) {
            case ROUND -> Math.hypot(a, b);
            case OCTAGON -> Math.max(Math.max(Math.abs(a), Math.abs(b)), (Math.abs(a) + Math.abs(b)) / 1.42);
            case HALL -> Math.pow(Math.pow(Math.abs(a), 5) + Math.pow(Math.abs(b), 5), 0.2);
            case ALMOND -> r.rx >= r.rz ? Math.max(Math.abs(a), Math.abs(b) / Math.pow(Math.max(0.02, 1 - a * a), 0.8)) : Math.max(Math.abs(b), Math.abs(a) / Math.pow(Math.max(0.02, 1 - b * b), 0.8));
            case CAVE -> Math.hypot(a, b) * (0.9 + 0.24 * noise(x, r.y, z, 9, 11));
        };
    }

    /** Free height above the floor at distance {@code d} from the middle. */
    double vault(Room r, double d, double x, double z) {
        if (d >= 1) {
            return 0;
        }
        final double top = r.low + (r.h - r.low) * Math.pow(1 - Math.pow(d, 2.4), 0.55);
        return r.shape == Shape.CAVE ? top - 2.2 * noise(x, 3, z, 4, 12) : top;
    }

    boolean inside(Room r, int x, int y, int z) {
        final double d = dist(r, x, z, 0);
        return d < 1 && y > r.y && y <= r.y + vault(r, d, x, z);
    }

    private void shell(Room r) {
        for (int x = r.x - r.rx - 6; x <= r.x + r.rx + 6; x++) {
            for (int z = r.z - r.rz - 6; z <= r.z + r.rz + 6; z++) {
                final double d = dist(r, x, z, 3);
                if (d >= 1) {
                    continue;
                }
                final double inner = dist(r, x, z, 0);
                final double top = r.y + Math.max(r.low + 2, vault(r, Math.min(0.999, inner), x, z) + 3);
                for (int y = r.y - 3; y <= top; y++) {
                    if (c.air(x, y, z)) {
                        continue; // the well is already dug
                    }
                    set(x, y, z, y > r.y + r.low + 1 && inner < 0.98 ? ceilOf(r.style, x, y, z, r.rough) : y == r.y + 1 ? r.style.smooth : wallOf(r.style, x, y, z, r.rough));
                }
            }
        }
    }

    private void carve(Room r) {
        for (int x = r.x - r.rx - 3; x <= r.x + r.rx + 3; x++) {
            for (int z = r.z - r.rz - 3; z <= r.z + r.rz + 3; z++) {
                final double d = dist(r, x, z, 0);
                if (d >= 1) {
                    continue;
                }
                set(x, r.y, z, floorOf(r.style, x, r.y, z, d));
                for (int y = r.y + 1; y <= r.y + vault(r, d, x, z); y++) {
                    air(x, y, z);
                }
            }
        }
    }

    /** Engaged columns and ribs rising to the keystone. */
    private void ribs(Room r) {
        if (r.shape == Shape.CAVE || r.ribs == 0) {
            return;
        }
        for (int i = 0; i < r.ribs; i++) {
            final double a = 2 * Math.PI * (i + 0.5) / r.ribs + r.turn;
            final double dx = Math.cos(a);
            final double dz = Math.sin(a);
            double edge = 1;
            while (dist(r, r.x + dx * edge, r.z + dz * edge, 0) < 1) {
                edge += 0.25;
            }
            edge -= 1.2;
            final int px = (int) Math.round(r.x + dx * edge);
            final int pz = (int) Math.round(r.z + dz * edge);
            if (nearPath(px, r.y + 1, pz, 2.6)) {
                continue;
            }
            column(px, r.y + 1, pz, r.y + r.low, r.style);
            final int lampY = r.y + r.low + 1;
            int last = -1;
            for (double t = edge; t > edge * 0.12; t -= 0.25) {
                final int x = (int) Math.round(r.x + dx * t);
                final int z = (int) Math.round(r.z + dz * t);
                final int top = r.y + (int) vault(r, dist(r, x, z, 0), x, z);
                final int from = last < 0 ? r.y + r.low : Math.min(last, top);
                for (int y = Math.max(r.y + r.low, from); y <= top; y++) {
                    if (c.air(x, y, z)) {
                        set(x, y, z, r.style.smooth);
                    }
                }
                last = top;
            }
            // and under each rib, halfway up the vault
            for (double at : r.h > 25 ? new double[] {0.85, 0.65, 0.4} : new double[] {0.6}) {
                final int x = (int) Math.round(r.x + dx * edge * at);
                final int z = (int) Math.round(r.z + dz * edge * at);
                final int top = r.y + (int) vault(r, dist(r, x, z, 0), x, z);
                for (int y = r.y + r.low; y <= top + 1; y++) {
                    if (c.full(x, y, z)) {
                        set(x, y, z, r.style.lamp);
                        break;
                    }
                }
            }
            // a lamp above each capital: the vault is no longer black
            if (c.full(px, lampY, pz)) {
                set(px, lampY, pz, r.style.lamp);
            }
        }
        set(r.x, r.y + (int) vault(r, dist(r, r.x, r.z, 0), r.x, r.z), r.z, r.style.chiseled);
    }

    boolean nearPath(int x, int y, int z, double margin) {
        for (Path p : paths) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    final double[] v = p.columns.get(AbyssCells.key(x + dx, 0, z + dz));
                    if (v != null && v[0] < p.width / 2.0 && Math.hypot(dx, dz) < margin && y >= v[1] - 2 && y <= v[1] + p.height) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Pillar with base and capital, from {@code y0} to {@code y1} inclusive. */
    void column(int x, int y0, int z, int y1, AbyssStyle s) {
        for (int y = y0; y <= y1; y++) {
            set(x, y, z, y == y0 ? s.base : y == y1 ? s.capital : s.pillar);
        }
    }

    /** Thick round pillar of radius {@code r}, flared at the top and bottom. */
    void bigColumn(double x, int y0, double z, int y1, double r, AbyssStyle s) {
        for (int y = y0; y <= y1; y++) {
            final int e = Math.min(y - y0, y1 - y);
            if (e == 0) {
                disc(x, y, z, r + 1, s.smooth);
            } else {
                disc(x, y, z, r, e == 1 ? s.tiles : s.pillar);
            }
        }
    }

    // ------------------------------------------------------------------ corridors
    /** Points (x, floor y, z). */
    Path path(int width, int height, AbyssStyle style, double... xyz) {
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i < xyz.length; i += 3) {
            pts.add(new double[] {xyz[i], xyz[i + 1], xyz[i + 2]});
        }
        for (int k = 0; k < 3 && pts.size() > 2; k++) {
            final List<double[]> out = new ArrayList<>();
            out.add(pts.get(0));
            for (int i = 0; i + 1 < pts.size(); i++) {
                final double[] a = pts.get(i);
                final double[] b = pts.get(i + 1);
                if (i > 0) {
                    out.add(mix(a, b, 0.25));
                }
                if (i + 2 < pts.size()) {
                    out.add(mix(a, b, 0.75));
                }
            }
            out.add(pts.get(pts.size() - 1));
            pts = out;
        }
        final Path p = new Path(pts, width, height, style);
        for (int i = 0; i + 1 < pts.size(); i++) {
            final double[] a = pts.get(i);
            final double[] b = pts.get(i + 1);
            final double len = Math.hypot(b[0] - a[0], b[2] - a[2]);
            final int n = Math.max(1, (int) Math.ceil(len * 2));
            for (int k = 0; k <= n; k++) {
                final double[] q = mix(a, b, (double) k / n);
                final double along = p.length + len * k / n;
                final int reach = width / 2 + 5;
                for (int x = (int) Math.round(q[0]) - reach; x <= q[0] + reach; x++) {
                    for (int z = (int) Math.round(q[2]) - reach; z <= q[2] + reach; z++) {
                        final double d = Math.hypot(x - q[0], z - q[2]);
                        if (d > reach) {
                            continue;
                        }
                        final double[] old = p.columns.get(AbyssCells.key(x, 0, z));
                        if (old == null || d < old[0]) {
                            p.columns.put(AbyssCells.key(x, 0, z), new double[] {d, q[1], along});
                        }
                    }
                }
            }
            p.length += len;
        }
        paths.add(p);
        return p;
    }

    private static double[] mix(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    private void shell(Path p) {
        p.columns.forEach((k, v) -> {
            final int[] q = AbyssCells.unkey(k);
            if (v[0] > p.width / 2.0 + 2.6) {
                return;
            }
            final int floor = (int) Math.floor(v[1]);
            for (int y = floor - 2; y <= floor + p.height + 3; y++) {
                if (c.air(q[0], y, q[2])) {
                    continue;
                }
                set(q[0], y, q[2], y > floor + p.height ? ceilOf(p.style, q[0], y, q[2], 0.3) : wallOf(p.style, q[0], y, q[2], 0.45));
            }
        });
    }

    private void carve(Path p) {
        final double half = p.width / 2.0;
        p.columns.forEach((k, v) -> {
            if (v[0] > half) {
                return;
            }
            final int[] q = AbyssCells.unkey(k);
            final int x = q[0];
            final int z = q[2];
            final int halves = (int) Math.round(v[1] * 2);
            final int floor = Math.floorDiv(halves, 2);
            final boolean slab = Math.floorMod(halves, 2) == 1;
            final double d = v[0] / half;
            final String block = d > 0.72 ? p.style.tiles : rnd(x, floor, z) < 0.12 ? p.style.cracked : p.style.paving;
            set(x, floor, z, block);
            final int top = floor + (int) Math.round(p.height - 2.6 * d * d);
            for (int y = floor + 1; y <= top; y++) {
                air(x, y, z);
            }
            if (slab) {
                set(x, floor + 1, z, (d > 0.72 ? p.style.tileSlab : p.style.smoothSlab) + "[type=bottom]");
            }
        });
    }

    /** Corridor arches: two posts and an arch, every nine blocks. */
    private void frames(Path p) {
        final double half = p.width / 2.0;
        p.columns.forEach((k, v) -> {
            final int[] q = AbyssCells.unkey(k);
            final double m = v[2] % 9;
            if (m > 1.2 || v[2] < 3 || v[2] > p.length - 3) {
                return;
            }
            final int floor = (int) Math.floor(v[1]);
            for (int y = floor + 1; y <= floor + p.height + 1; y++) {
                final double d = v[0] / half;
                if (v[0] > half - 1 && v[0] <= half + 0.9 && (y <= floor + p.height - 2) && inRoom(q[0], y, q[2]) == null) {
                    set(q[0], y, q[2], y == floor + 1 ? p.style.base : y == floor + p.height - 2 ? p.style.capital : p.style.pillar);
                } else if (y > floor + Math.round(p.height - 2.6 * d * d) - 1 && v[0] <= half && c.air(q[0], y, q[2]) && inRoom(q[0], y, q[2]) == null) {
                    set(q[0], y, q[2], v[0] < 0.8 ? p.style.chiseled : p.style.smooth);
                }
            }
        });
    }

    Room inRoom(int x, int y, int z) {
        for (Room r : rooms) {
            if (Math.abs(x - r.x) <= r.rx + 2 && Math.abs(z - r.z) <= r.rz + 2 && y >= r.y && y <= r.y + r.h && inside(r, x, Math.max(y, r.y + 1), z)) {
                return r;
            }
        }
        return null;
    }

    /** Frames the opening of a corridor where it enters a room. */
    private void portals(Path p) {
        for (int end = 0; end < 2; end++) {
            final int n = p.points.size();
            final double[] a = p.points.get(end == 0 ? 0 : n - 1);
            final double[] b = p.points.get(end == 0 ? 1 : n - 2);
            final double len = Math.max(0.01, Math.hypot(b[0] - a[0], b[2] - a[2]));
            portal(a[0], a[1], a[2], (b[0] - a[0]) / len, (b[2] - a[2]) / len, p.width, p.height, p.style);
        }
    }

    /** Portal in a wall already dug: only the full blocks touching the air of the opening change. */
    void portal(double x0, double y0, double z0, double dx, double dz, int width, int height, AbyssStyle s) {
        final double half = width / 2.0;
        final int floor = (int) Math.round(y0);
        for (int x = (int) x0 - width - 4; x <= x0 + width + 4; x++) {
            for (int z = (int) z0 - width - 4; z <= z0 + width + 4; z++) {
                final double along = (x - x0) * dx + (z - z0) * dz;
                final double side = Math.abs(-(x - x0) * dz + (z - z0) * dx);
                if (along < -1 || along > 4 || side > half + 2.4) {
                    continue;
                }
                for (int y = floor + 1; y <= floor + height + 2; y++) {
                    final double up = y - floor - height + 2.6 * sq(Math.min(1, side / half));
                    if (!c.full(x, y, z) || !(nextToAir(x, y, z))) {
                        continue;
                    }
                    if (side > half - 0.3 && y < floor + height - 1) {
                        set(x, y, z, y == floor + 1 ? s.base : y == floor + height - 2 ? s.capital : s.pillar);
                    } else if (up > 0 && side <= half + 1.6) {
                        set(x, y, z, side < 0.8 ? s.chiseled : s.smooth);
                    }
                }
            }
        }
    }

    boolean nextToAir(int x, int y, int z) {
        return c.air(x + 1, y, z) || c.air(x - 1, y, z) || c.air(x, y, z + 1) || c.air(x, y, z - 1) || c.air(x, y - 1, z) || c.air(x, y + 1, z);
    }

    /** Digs and dresses everything that was declared, then the decor of each room. */
    void build() {
        rooms.forEach(this::shell);
        paths.forEach(this::shell);
        paths.forEach(this::carve);
        rooms.forEach(this::carve);
        rooms.forEach(this::ribs);
        paths.forEach(this::frames);
        paths.forEach(this::portals);
        for (Room r : rooms) {
            r.decor.draw(r);
        }
        paths.forEach(this::clear);
    }

    /** Nothing blocks a corridor or its first three blocks into the room. */
    private void clear(Path p) {
        p.columns.forEach((k, v) -> {
            if (v[0] > p.width / 2.0 - 0.8) {
                return;
            }
            final int[] q = AbyssCells.unkey(k);
            final int floor = Math.floorDiv((int) Math.round(v[1] * 2), 2);
            for (int y = floor + 1; y <= floor + 4; y++) {
                final int id = c.cell(q[0], y, q[2]);
                if (id > AbyssCells.AIR && !(y == floor + 1 && c.base(id).endsWith("_slab"))) {
                    air(q[0], y, q[2]);
                }
            }
        });
    }

    // ------------------------------------------------------------------ room-relative coordinates
    /** Column {@code f} blocks towards the back and {@code s} blocks to the right, starting from the middle. */
    int[] at(Room r, double f, double s) {
        return new int[] {(int) Math.round(r.x - r.ex * f + r.ez * s), (int) Math.round(r.z - r.ez * f - r.ex * s)};
    }

    /** Angle (degrees) of the wall seen from the entrance: 0 = the back, 90 = to the right. */
    double angle(Room r, double degrees) {
        final int[] p = at(r, 1000 * Math.cos(Math.toRadians(degrees)), 1000 * Math.sin(Math.toRadians(degrees)));
        return Math.toDegrees(Math.atan2(p[1] - r.z, p[0] - r.x));
    }

    /** Box to draw in the room's coordinates; heights above the floor. */
    void box(Room r, int f0, int s0, int up0, int f1, int s1, int up1, String block) {
        final int[] a = at(r, f0, s0);
        final int[] b = at(r, f1, s1);
        for (int y = r.y + up0; y <= r.y + up1; y++) {
            for (int x = Math.min(a[0], b[0]); x <= Math.max(a[0], b[0]); x++) {
                for (int z = Math.min(a[1], b[1]); z <= Math.max(a[1], b[1]); z++) {
                    if (dist(r, x, z, 0) < 1.02 && (block != null || inside(r, x, y, z))) {
                        if (block != null || y != r.y) {
                            set(x, y, z, block);
                        }
                    }
                }
            }
        }
    }

    /** Wall across the room, from floor to vault, pierced by a door (width 0 = none). */
    void screen(Room r, int f, int thick, int doorAt, int doorWidth, int doorHeight) {
        for (int s = -r.rx - r.rz; s <= r.rx + r.rz; s++) {
            for (int t = 0; t < thick; t++) {
                final int[] p = at(r, f + t, s);
                final double d = dist(r, p[0], p[1], 0);
                if (d >= 1.02) {
                    continue;
                }
                final int off = Math.abs(s - doorAt);
                for (int y = r.y + 1; y <= r.y + vault(r, Math.min(d, 0.999), p[0], p[1]) + 1; y++) {
                    final int up = y - r.y;
                    if (doorWidth > 0 && off <= doorWidth / 2 && up <= doorHeight - (off == doorWidth / 2 ? 1 : 0)) {
                        continue;
                    }
                    final boolean frame = doorWidth > 0 && off <= doorWidth / 2 + 1 && up <= doorHeight + 1;
                    set(p[0], y, p[1], frame ? off == 0 ? r.style.chiseled : off > doorWidth / 2 ? r.style.pillar : r.style.smooth : up == 1 ? r.style.smooth : wallOf(r.style, p[0], y, p[1], 0.3));
                }
            }
        }
    }

    /** Low base with a block on top. */
    void pedestal(int x, int y, int z, AbyssStyle s, String on) {
        set(x, y, z, s.base);
        set(x, y + 1, z, s.capital);
        if (on != null) {
            set(x, y + 2, z, on);
        }
    }

    /** Straight corridor between two neighbouring rooms, going three blocks into each. */
    Path link(Room a, Room b, int width, int height, AbyssStyle style) {
        final double len = Math.hypot(b.x - a.x, b.z - a.z);
        final double dx = (b.x - a.x) / len;
        final double dz = (b.z - a.z) / len;
        final double ta = reach(a, dx, dz, 1) - 2;
        final double tb = reach(b, -dx, -dz, 1) - 2;
        final double run = len - ta - tb;
        final double slope = (b.y - a.y) / Math.max(1, run - 6);
        return path(width, height, style, a.x + dx * ta, a.y, a.z + dz * ta, a.x + dx * (ta + 3), a.y, a.z + dz * (ta + 3), b.x - dx * (tb + 3), a.y + slope * (run - 6), b.z - dz * (tb + 3),
                b.x - dx * tb, b.y, b.z - dz * tb);
    }

    /**
     * Like {@link #link}, but the corridor starts {@code fa} blocks towards the back of {@code a}: after the trial, not
     * before.
     */
    Path linkFrom(Room a, double fa, Room b, int width, int height, AbyssStyle style) {
        final int[] o = at(a, fa, 0);
        final double len = Math.hypot(b.x - a.x, b.z - a.z);
        final double dx = Math.round((b.x - a.x) / len);
        final double dz = Math.round((b.z - a.z) / len);
        double t = 0;
        while (inside(a, (int) Math.round(o[0] + dx * t), a.y + 1, (int) Math.round(o[1] + dz * t))) {
            t += 0.5;
        }
        final double tb = reach(b, -dx, -dz, 1) - 2;
        return path(width, height, style, o[0] + dx * (t - 2), a.y, o[1] + dz * (t - 2), o[0] + dx * (t + 3), a.y, o[1] + dz * (t + 3), b.x - dx * (tb + 4), b.y, b.z - dz * (tb + 4), b.x - dx * tb, b.y,
                b.z - dz * tb);
    }

    /** From the well (or a corridor) to the edge of a room: {@code xyz} = points before the room. */
    Path enter(Room r, int width, int height, AbyssStyle style, double... xyz) {
        final int n = xyz.length;
        final double dx = xyz[n - 3] - r.x;
        final double dz = xyz[n - 1] - r.z;
        final double len = Math.hypot(dx, dz);
        final double t = reach(r, dx / len, dz / len, 1);
        final double[] all = java.util.Arrays.copyOf(xyz, n + 6);
        for (int i = 0; i < 2; i++) {
            final double q = i == 0 ? t + 1 : t - 2;
            all[n + 3 * i] = r.x + dx / len * q;
            all[n + 3 * i + 1] = r.y;
            all[n + 3 * i + 2] = r.z + dz / len * q;
        }
        return path(width, height, style, all);
    }

    void stop(String id, String fr, String en, double x, int y, double z, double lookX, double lookZ) {
        final float yaw = (float) Math.toDegrees(Math.atan2(-(lookX - x), lookZ - z));
        c.spots.add(new AbyssCells.Spot(id, fr, en, (int) Math.floor(x), y, (int) Math.floor(z), yaw));
    }

    // ------------------------------------------------------------------ dungeon elements
    /**
     * Pit in the floor of a room: {@code who} says which columns drop (coordinates relative to the middle). Sides and bottom are dressed.
     */
    void pit(Room r, int depth, String bottom, java.util.function.BiPredicate<Integer, Integer> who) {
        for (int pass = 0; pass < 2; pass++) {
            for (int dx = -r.rx - 1; dx <= r.rx + 1; dx++) {
                for (int dz = -r.rz - 1; dz <= r.rz + 1; dz++) {
                    final int x = r.x + dx;
                    final int z = r.z + dz;
                    if (!who.test(dx, dz) || dist(r, x, z, 0) >= 1) {
                        continue;
                    }
                    if (pass == 1) {
                        set(x, r.y - depth, z, bottom);
                        for (int y = r.y; y > r.y - depth; y--) {
                            air(x, y, z);
                        }
                        continue;
                    }
                    for (int ox = -2; ox <= 2; ox++) {
                        for (int oz = -2; oz <= 2; oz++) {
                            for (int y = r.y - depth - 2; y < r.y; y++) {
                                if (!c.air(x + ox, y, z + oz)) {
                                    set(x + ox, y, z + oz, ox == 0 && oz == 0 && y == r.y - depth ? bottom : wallOf(r.style, x + ox, y, z + oz, 0.7));
                                }
                            }
                        }
                    }
                    set(x, r.y - depth, z, bottom);
                }
            }
        }
        for (int dx = -r.rx - 1; dx <= r.rx + 1; dx++) {
            for (int dz = -r.rz - 1; dz <= r.rz + 1; dz++) {
                if (who.test(dx, dz)) {
                    continue;
                }
                if ((who.test(dx + 1, dz) || who.test(dx - 1, dz) || who.test(dx, dz + 1) || who.test(dx, dz - 1)) && c.full(r.x + dx, r.y, r.z + dz) && c.air(r.x + dx, r.y + 1, r.z + dz)) {
                    set(r.x + dx, r.y, r.z + dz, r.style.smooth);
                }
            }
        }
    }

    /** Moves back from the middle in direction (dx, dz) to the wall; returns the free distance at height {@code up}. */
    double reach(Room r, double dx, double dz, int up) {
        double t = 0;
        while (t < 80 && inside(r, (int) Math.round(r.x + dx * t), r.y + up, (int) Math.round(r.z + dz * t))) {
            t += 0.5;
        }
        return t;
    }

    /**
     * Eye with eyelids set in a wall: centre, direction of the look (horizontal), radius. {@code open} from 0 (closed) to 1.
     */
    void eye(double cx, double cy, double cz, double dx, double dz, double r, double open) {
        if (r < 2.2) {
            // too small for drawn eyelids: five blocks wide, three high
            for (int s = -2; s <= 2; s++) {
                for (int k = -1; k <= 1; k++) {
                    if (Math.abs(k) == 1 && Math.abs(s) == 2) {
                        continue;
                    }
                    final String m = k != 0 || open < 0.2 ? "abyss_eyelid_rim" : s == 0 ? "abyss_eye_pupil" : Math.abs(s) == 1 ? "abyss_eye_iris_light" : "abyss_eye_white";
                    final int x = (int) Math.round(cx - dz * s);
                    final int z = (int) Math.round(cz + dx * s);
                    set(x, (int) Math.round(cy) + k, z, m);
                    put((int) Math.round(cx - dz * s - dx), (int) Math.round(cy) + k, (int) Math.round(cz + dx * s - dz), "abyss_eyelid");
                }
            }
            return;
        }
        final int n = (int) Math.ceil(r * 1.6) + 2;
        for (int x = (int) cx - n; x <= cx + n; x++) {
            for (int z = (int) cz - n; z <= cz + n; z++) {
                for (int y = (int) (cy - n); y <= cy + n; y++) {
                    final double f = (x - cx) * dx + (z - cz) * dz;
                    final double u = (-(x - cx) * dz + (z - cz) * dx) / (r * 1.5);
                    final double v = (y - cy) / r;
                    final double q = Math.hypot(u, v);
                    if (q > 1.12 || f < -3 || f > Math.max(0, 2.2 * (1 - q * q)) * Math.max(1, r / 5) + 0.3) {
                        continue;
                    }
                    final double lid = open * 0.78 * Math.pow(Math.max(0, 1 - u * u), 0.9);
                    if (q > 0.98 && f > 0.6) {
                        continue;
                    }
                    if (Math.abs(v) > lid) {
                        set(x, y, z, Math.abs(v) - lid < 1.15 / r && q < 1 ? "abyss_eyelid_rim" : "abyss_eyelid");
                    } else {
                        final double p = Math.hypot(u * 1.5, v);
                        set(x, y, z, p < 0.17 + 0.1 / r ? "abyss_eye_pupil" : p < 0.36 ? "abyss_eye_iris_light" : p < 0.56 ? "abyss_eye_iris" : "abyss_eye_white");
                    }
                }
            }
        }
    }

    /** Eye on the wall of a room, turned towards the middle; {@code a} in degrees (0 = east, 90 = south). */
    void wallEye(Room r, double a, int up, double size, double open) {
        final double dx = Math.cos(Math.toRadians(a));
        final double dz = Math.sin(Math.toRadians(a));
        final double t = reach(r, dx, dz, up) - 0.5;
        eye(r.x + dx * t, r.y + up, r.z + dz * t, -dx, -dz, size, open);
    }

    /**
     * Standing rift: bright spindle, light edge, broken posts. Plane perpendicular to (dx, dz); {@code y} = floor (first air cell).
     */
    void rift(double cx, int y, double cz, double dx, double dz, double half, int height, AbyssStyle s) {
        final int n = (int) Math.ceil(half) + 3;
        for (int x = (int) Math.round(cx) - n; x <= cx + n; x++) {
            for (int z = (int) Math.round(cz) - n; z <= cz + n; z++) {
                final double f = (x - cx) * dx + (z - cz) * dz;
                final double u = -(x - cx) * dz + (z - cz) * dx;
                if (Math.abs(f) > 0.5) {
                    continue;
                }
                for (int k = 0; k < height; k++) {
                    final double t = (k + 0.5) / height * 2 - 1;
                    final double w = height > 20 ? half * Math.pow(1 - t * t, 0.6) : half * Math.pow(1 - Math.pow(Math.abs(t), 1.35), 0.95);
                    final double a = Math.abs(u);
                    if (a <= w - 0.6 || a < 0.5 && k > 0 && k < height - 1) {
                        set(x, y + k, z, "rift_depth");
                    } else if (a <= w + 0.5) {
                        set(x, y + k, z, "rift_edge");
                    }
                }
                if (s != null && Math.abs(Math.abs(u) - half - 1.5) < 0.8) {
                    final int top = (int) (height * (u < 0 ? 0.75 : 0.5) - rnd(x, 1, z) * 1.5);
                    for (int k = 0; k <= top; k++) {
                        put(x, y + k, z, k == 0 ? s.base : k == top ? s.capital : s.pillar);
                    }
                }
            }
        }
    }

    /** Rift on the wall of a room; {@code a} in degrees. */
    void wallRift(Room r, double a, int up, double half, int height) {
        final double dx = Math.cos(Math.toRadians(a));
        final double dz = Math.sin(Math.toRadians(a));
        final double t = reach(r, dx, dz, up + 1) - 2;
        rift(r.x + dx * t, r.y + up, r.z + dz * t, dx, dz, half, height, up == 1 ? r.style : null);
        if (up > 1) {
            // stone ledge under a raised rift, attached to the wall
            for (double k = -half - 1; k <= half + 1; k += 0.5) {
                for (double f = -1.5; f <= 2.5; f += 0.5) {
                    final int x = (int) Math.round(r.x + dx * (t + f) - dz * k);
                    final int z = (int) Math.round(r.z + dz * (t + f) + dx * k);
                    put(x, r.y + up - 1, z, r.style.smooth);
                    if (f > -0.6) {
                        put(x, r.y + up - 2, z, r.style.bricks);
                    }
                    if (f > 0.6) {
                        put(x, r.y + up - 3, z, r.style.rock);
                    }
                }
            }
        }
    }

    /** Rift lying on the floor. */
    void floorRift(double cx, int y, double cz, double half) {
        for (int x = (int) Math.floor(cx - half - 1); x <= cx + half + 1; x++) {
            for (int z = (int) Math.floor(cz - half - 1); z <= cz + half + 1; z++) {
                final double d = Math.hypot((x - cx), (z - cz) / 0.72);
                if (d < half - 0.7) {
                    set(x, y, z, "rift_depth");
                    swap(x, y - 1, z, "abyss_eye_pupil");
                } else if (d < half + 0.6) {
                    set(x, y, z, "rift_edge");
                }
            }
        }
    }

    /** Chest facing {@code facing}, on whatever is below. */
    void chest(int x, int y, int z, String facing, String loot) {
        set(x, y, z, "minecraft:chest[facing=" + facing + "]");
        c.chestCells.put(AbyssCells.key(x, y, z), loot);
    }

    static String toward(double dx, double dz) {
        return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? "east" : "west" : dz > 0 ? "south" : "north";
    }

    /** Giant crimson mushroom. */
    void mushroom(int x, int y, int z, int height, double cap) {
        for (int k = 0; k < height; k++) {
            set(x, y + k, z, "pulse_mushroom_stem");
            if (height > 12 && k < height / 2) {
                set(x + 1, y + k, z, "pulse_mushroom_stem");
                set(x, y + k, z + 1, "pulse_mushroom_stem");
                set(x + 1, y + k, z + 1, "pulse_mushroom_stem");
            }
        }
        final int flat = Math.max(2, (int) (cap * 0.42));
        for (int dy = -1; dy <= flat; dy++) {
            final double w = cap * Math.sqrt(Math.max(0, 1 - sq((dy + 0.2) / (flat + 0.6))));
            for (int dx = (int) -cap - 1; dx <= cap + 1; dx++) {
                for (int dz = (int) -cap - 1; dz <= cap + 1; dz++) {
                    final double d = Math.hypot(dx, dz);
                    if (d <= w && (dy > 0 || d > w - 1.6 || dy == 0)) {
                        set(x + dx, y + height + dy, z + dz, "crimson_pulse_mushroom_block");
                    }
                }
            }
        }
    }

    /** Standing stone, pointed, leaning towards (lx, lz) over its whole height. */
    void spike(double x, int y, double z, double r, int height, double lx, double lz, String... blocks) {
        for (int k = -4; k < height; k++) {
            final double t = Math.max(0, (double) k / height);
            final double w = Math.max(0.55, r * Math.pow(1 - t, 0.75));
            final double cx = x + lx * t * t;
            final double cz = z + lz * t * t;
            for (int px = (int) Math.floor(cx - w); px <= cx + w; px++) {
                for (int pz = (int) Math.floor(cz - w); pz <= cz + w; pz++) {
                    if (Math.hypot(px - cx, pz - cz) <= w) {
                        set(px, y + k, pz, blocks[(int) (noise(px, y + k, pz, 3, 21) * 0.999 * blocks.length)]);
                    }
                }
            }
        }
    }

    /** Leaning crystal. */
    void crystal(double x, int y, double z, double r, int height, double lx, double lz, String block) {
        spike(x, y, z, r, height, lx, lz, block);
    }

    private static final java.util.regex.Pattern PLANT = java.util.regex.Pattern.compile("fern|bulb|tendrils|sprouts|_carpet|flower|ash_mushroom");

    /** First air cell (or plant) above the floor, going down from {@code from}. */
    int ground(int x, int from, int z) {
        for (int y = from; y > 1; y--) {
            if (c.full(x, y - 1, z) && (c.open(x, y, z) || PLANT.matcher(c.base(c.cell(x, y, z))).find())) {
                return y;
            }
        }
        return -1;
    }

    /** Column hanging from the ceiling; returns true if a ceiling was found. */
    boolean hang(int x, int y, int z, int length, String body, String tip) {
        int top = y;
        while (top < y + 60 && c.open(x, top, z)) {
            top++;
        }
        if (!c.full(x, top, z)) {
            return false;
        }
        for (int k = 1; k <= length; k++) {
            if (!c.air(x, top - k, z)) {
                return k > 1;
            }
            set(x, top - k, z, k == length || !c.air(x, top - k - 1, z) ? tip : body);
        }
        return true;
    }

    /** Chandelier: chain and ring of lamps. */
    void chandelier(int x, int y, int z, int drop, AbyssStyle s) {
        int top = y;
        while (top < y + 60 && c.open(x, top, z)) {
            top++;
        }
        final int low = Math.max(y + 4, top - drop);
        for (int k = low; k < top; k++) {
            set(x, k, z, "minecraft:chain[axis=y]");
        }
        set(x, low, z, s.smooth);
        for (int[] o : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            put(x + o[0], low, z + o[1], s.smoothSlab + "[type=top]");
            put(x + o[0] * 2, low, z + o[1] * 2, s.lamp);
        }
        put(x, low - 1, z, s.lamp);
    }

    /** Random decor on the floor of a room: {@code share} of the free cells receives one of the blocks. */
    void scatter(Room r, double share, int salt, String... blocks) {
        for (int x = r.x - r.rx; x <= r.x + r.rx; x++) {
            for (int z = r.z - r.rz; z <= r.z + r.rz; z++) {
                if (dist(r, x, z, 0) < 0.97 && rnd(x, salt, z) < share * 2 * noise(x, salt, z, 5, 31) && c.air(x, r.y + 1, z) && c.full(x, r.y, z)) {
                    set(x, r.y + 1, z, blocks[(int) (rnd(x, salt + 1, z) * blocks.length)]);
                }
            }
        }
    }

    /** Replaces the floor of a room in patches. */
    void patches(Room r, double level, int salt, String block) {
        for (int x = r.x - r.rx; x <= r.x + r.rx; x++) {
            for (int z = r.z - r.rz; z <= r.z + r.rz; z++) {
                if (dist(r, x, z, 0) < 1 && noise(x, salt, z, 6, salt) > level && c.full(x, r.y, z)) {
                    set(x, r.y, z, block);
                }
            }
        }
    }
}
