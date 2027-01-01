package team.useless.therift.dimension.client.menu;

import team.useless.therift.dimension.respawn.WakingChart;
import team.useless.therift.dimension.respawn.WakingDetail;
import team.useless.therift.dimension.respawn.WakingMatter;
import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

/**
 * Drawing of a tile of the waking map seen up close, one pixel per block, in the manner of {@code tools/make_waking_chart.js} (the starting island): trees,
 * ruins, shores. Where the terrain has not been surveyed block by block (the explorer's places), the 8-block cells of {@link WakingChart} are smoothed, with
 * trees placed at random. Everything depends on the place in the world: the tiles join up. Runs off the main thread.
 */
final class WakingDetailArt {
    private static final int PLATE = WakingDetail.PLATE, CELL = WakingChart.CELL, SHEET = WakingChart.SHEET;
    /** Margin around the tile, in blocks: shadows and edge rock. */
    private static final int EDGE = 24, N = PLATE + 2 * EDGE;
    /** Margin around the tile, in cells: ripples in the void, edge of the explored area. */
    private static final int FAR = 24, C = PLATE / CELL + 2 * FAR;
    private static final int UNKNOWN = 255;
    /**
     * Ground of a biome where only the cells are known, in the order of {@link WakingChart#BIOMES}, and what grows
     * there.
     */
    private static final int[] GROUND = codes("rift_grass", "rift_grass", "golden_moss", "rift_ash", "crystal_sand", "abyss_moss");
    private static final int[][] GROWS = {codes("rift_leaves", "rift_leaves", "pulse_mushroom_block"), codes("rift_leaves", "mist_leaves", "dusk_leaves", "crystal_leaves"),
            codes("amber_coral", "turquoise_coral", "rose_coral", "rift_leaves"), codes("petrified_log"), codes("magenta_crystal", "cyan_crystal"), codes("crimson")};
    /** Radius and percentage of these plants. */
    private static final int[] SIZE = {3, 3, 2, 1, 1, 2}, MANY = {34, 38, 30, 22, 22, 24};

    private final boolean night;
    /** Block and world cell of the corner of both windows. */
    private final int x0, z0, cx0, cz0;
    private final int[] code = new int[N * N], high = new int[N * N], kind = new int[C * C], top = new int[C * C];
    private final float[] unknown = new float[C * C], shore = new float[C * C];
    private final boolean[] seen = new boolean[N * N];

    private static int[] codes(String... names) {
        return Arrays.stream(names).mapToInt(WakingMatter::named).toArray();
    }

    private WakingDetailArt(byte[][] plates, byte[][] sheets, int px, int pz, boolean night) {
        this.night = night;
        x0 = px * PLATE - EDGE;
        z0 = pz * PLATE - EDGE;
        cx0 = px * PLATE / CELL - FAR;
        cz0 = pz * PLATE / CELL - FAR;
        final int sx = Math.floorDiv(px * PLATE, SHEET * CELL) - 1, sz = Math.floorDiv(pz * PLATE, SHEET * CELL) - 1;
        for (int z = 0; z < C; z++) {
            for (int x = 0; x < C; x++) {
                final int a = cx0 + x - sx * SHEET, b = cz0 + z - sz * SHEET;
                final byte[] cells = sheets[b / SHEET * 3 + a / SHEET];
                final int at = (b % SHEET * SHEET + a % SHEET) * 2;
                kind[z * C + x] = cells == null ? UNKNOWN : cells[at + 1] & 0xFF;
                top[z * C + x] = cells == null ? 0 : cells[at] & 0xFF;
            }
        }
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                final int a = x + PLATE - EDGE, b = z + PLATE - EDGE, at = b % PLATE * PLATE + a % PLATE;
                final byte[] columns = plates[b / PLATE * 3 + a / PLATE];
                if (columns != null) {
                    code[z * N + x] = columns[at] & 0xFF;
                    high[z * N + x] = columns[WakingDetail.AREA + at] & 0xFF;
                }
            }
        }
    }

    /** @return {@code null} if nothing is known there */
    @Nullable
    static int[] paint(byte[][] plates, byte[][] sheets, int px, int pz, boolean night) {
        final WakingDetailArt art = new WakingDetailArt(plates, sheets, px, pz, night);
        boolean any = false;
        for (int z = FAR; z < C - FAR; z++) {
            for (int x = FAR; x < C - FAR; x++) {
                any |= art.kind[z * C + x] != UNKNOWN;
            }
        }
        return any ? art.draw() : null;
    }

    // --- tools ------------------------------------------------------------------------------------------------------

    /** Same noise as {@link WakingChartArt}, between two cells as well. */
    private static float noise(float x, float z, int scale, int salt) {
        final float a = x / scale, b = z / scale;
        final int i = Mth.floor(a), j = Mth.floor(b);
        float u = a - i, v = b - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return Mth.lerp(v, Mth.lerp(u, WakingChartArt.unit(i, j, salt), WakingChartArt.unit(i + 1, j, salt)),
                Mth.lerp(u, WakingChartArt.unit(i, j + 1, salt), WakingChartArt.unit(i + 1, j + 1, salt)));
    }

    /** Distance in cells, in two passes; {@code far} is 0 on the starting points. */
    private static void spread(float[] far, float diagonal) {
        for (int turn = 0; turn < 2; turn++) {
            final int way = turn == 0 ? 1 : -1;
            for (int k = 0; k < C * C; k++) {
                final int i = turn == 0 ? k : C * C - 1 - k, x = i % C, z = i / C;
                final boolean side = turn == 0 ? x > 0 : x < C - 1, other = turn == 0 ? x < C - 1 : x > 0, line = turn == 0 ? z > 0 : z < C - 1;
                float d = far[i];
                if (side) {
                    d = Math.min(d, far[i - way] + 1);
                }
                if (line) {
                    d = Math.min(d, far[i - way * C] + 1);
                    if (side) {
                        d = Math.min(d, far[i - way * C - way] + diagonal);
                    }
                    if (other) {
                        d = Math.min(d, far[i - way * C + way] + diagonal);
                    }
                }
                far[i] = d;
            }
        }
    }

    /** Value between cells, at a place given in world cells. */
    private float between(float[] map, float cx, float cz) {
        final float a = cx - cx0, b = cz - cz0;
        final int i = Mth.clamp(Mth.floor(a), 0, C - 2), j = Mth.clamp(Mth.floor(b), 0, C - 2), at = j * C + i;
        return Mth.lerp(b - j, Mth.lerp(a - i, map[at], map[at + 1]), Mth.lerp(a - i, map[at + C], map[at + C + 1]));
    }

    private static int mix(int a, int b, float t) {
        return FrameScreen.mix(a, b, t);
    }

    private static int solid(int rgb) {
        return 0xFF000000 | rgb;
    }

    private static int over(int below, int rgb, float alpha) {
        final float under = (below >>> 24) / 255f, all = alpha + under * (1 - alpha);
        return Math.round(all * 255) << 24 | mix(below & 0xFFFFFF, rgb, alpha / all);
    }

    // --- drawing
    // ------------------------------------------------------------------------------------------------------

    private int[] draw() {
        for (int i = 0; i < C * C; i++) {
            unknown[i] = kind[i] == UNKNOWN ? 0 : 12;
            shore[i] = kind[i] != UNKNOWN && top[i] > 0 ? 0 : 99;
        }
        spread(unknown, 2);
        spread(shore, Mth.SQRT_OF_TWO);
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                final float cx = (x0 + x + 0.5f) / CELL - 0.5f, cz = (z0 + z + 0.5f) / CELL - 0.5f;
                seen[z * N + x] = between(unknown, cx, cz) > 0.5f + 7.5f * noise(cx, cz, 11, 8) + 2 * noise(cx, cz, 4, 9);
                if (code[z * N + x] == 0) {
                    guess(x, z, cx, cz);
                }
            }
        }
        final boolean[] real = grow();
        final int[] all = new int[N * N], inner = new int[PLATE * PLATE];
        rock(all);
        for (int z = 1; z < N - 1; z++) {
            for (int x = 1; x < N - 1; x++) {
                final int at = z * N + x;
                if (!seen[at]) {
                    all[at] = 0;
                    continue;
                }
                if (code[at] > WakingMatter.VOID) {
                    all[at] = solid(ground(x, z, real[at]));
                } else if (all[at] == 0) {
                    all[at] = waves(x, z);
                }
                if ((!seen[at - 1] || !seen[at + 1] || !seen[at - N] || !seen[at + N]) && Math.floorMod(x + x0 + z + z0, 12) < 7) {
                    all[at] = over(all[at], night ? 0x8A6AE0 : 0x8A6A78, 0.7f);
                }
            }
        }
        for (int z = 0; z < PLATE; z++) {
            System.arraycopy(all, (z + EDGE) * N + EDGE, inner, z * PLATE, PLATE);
        }
        return inner;
    }

    /** Column not surveyed: from the four neighbouring cells, with the coast smoothed. */
    private void guess(int x, int z, float cx, float cz) {
        final int i = Mth.floor(cx) - cx0, j = Mth.floor(cz) - cz0, at = z * N + x;
        final float u = cx - Mth.floor(cx), v = cz - Mth.floor(cz);
        float land = 0, tall = 0, best = 0;
        int main = -1;
        for (int k = 0; k < 4; k++) {
            final int o = (j + k / 2) * C + i + k % 2;
            final float weight = (k % 2 == 0 ? 1 - u : u) * (k / 2 == 0 ? 1 - v : v);
            if (kind[o] == UNKNOWN || top[o] == 0) {
                continue;
            }
            land += weight;
            tall += weight * top[o];
            final float pull = weight * (0.7f + 0.6f * noise(x0 + x, z0 + z, 5, 61 + k));
            if (pull > best) {
                best = pull;
                main = kind[o];
            }
        }
        if (main < 0 || land + (noise(x0 + x, z0 + z, 6, 60) - 0.5f) * 0.4f < 0.5f) {
            code[at] = kind[(j + (v > 0.5f ? 1 : 0)) * C + i + (u > 0.5f ? 1 : 0)] == UNKNOWN ? 0 : WakingMatter.VOID;
            return;
        }
        final int biome = main & 0x7F;
        code[at] = (main & WakingChart.WATER) != 0 ? biome < WakingChart.COLOR ? WakingMatter.FIRST + 1 : WakingMatter.COLOR | MapColor.WATER.id
                : biome < WakingChart.COLOR ? GROUND[Math.min(biome, GROUND.length - 1)] : biome;
        high[at] = Math.max(1, Math.round(tall / land));
        guessed[at] = true;
    }

    private final boolean[] guessed = new boolean[N * N];

    /** Trees, corals and crystals where only the cells are known. @return the columns really surveyed */
    private boolean[] grow() {
        final int step = 7;
        for (int j = Math.floorDiv(z0 - 4, step); j <= Math.floorDiv(z0 + N + 4, step); j++) {
            for (int i = Math.floorDiv(x0 - 4, step); i <= Math.floorDiv(x0 + N + 4, step); i++) {
                final int x = i * step + (WakingChartArt.hash(i, j, 71) >>> 4) % step, z = j * step + (WakingChartArt.hash(i, j, 72) >>> 4) % step;
                final int c = (Math.floorDiv(z, CELL) - cz0) * C + Math.floorDiv(x, CELL) - cx0;
                // the grove is decided from the cell, the same in every tile that sees it
                if (kind[c] >= WakingChart.COLOR || top[c] == 0 || kind[c] >= GROWS.length || WakingChartArt.unit(i, j, 73) * 100 > MANY[kind[c]] * 2 * noise(x, z, 40, 74)) {
                    continue;
                }
                final int[] list = GROWS[kind[c]];
                final int plant = list[(WakingChartArt.hash(i, j, 75) >>> 4) % list.length];
                final float wide = SIZE[kind[c]] + WakingChartArt.unit(i, j, 76) * 0.9f - 0.2f;
                for (int b = -4; b <= 4; b++) {
                    for (int a = -4; a <= 4; a++) {
                        final int px = x + a - x0, pz = z + b - z0;
                        if (px < 0 || pz < 0 || px >= N || pz >= N || a * a + b * b > wide * wide + WakingChartArt.unit(x + a, z + b, 77) * 2 - 1) {
                            continue;
                        }
                        final int at = pz * N + px;
                        if (guessed[at] && WakingMatter.kind(code[at]) != WakingMatter.Kind.WATER) {
                            code[at] = plant;
                            high[at] = Math.min(255, top[c] + 7 - (int) ((a * a + b * b) / 2.5f));
                        }
                    }
                }
            }
        }
        final boolean[] real = new boolean[N * N];
        for (int i = 0; i < real.length; i++) {
            real[i] = !guessed[i];
        }
        return real;
    }

    private int height(int x, int z) {
        return x < 0 || z < 0 || x >= N || z >= N || code[z * N + x] <= WakingMatter.VOID ? -1 : high[z * N + x];
    }

    private int[] tones(int code) {
        if (code < WakingMatter.COLOR) {
            final WakingMatter matter = WakingMatter.ALL.get(Math.min(code - WakingMatter.FIRST, WakingMatter.ALL.size() - 1));
            return night ? matter.night() : matter.day();
        }
        if ((code & 0x3F) == MapColor.WATER.id) {
            return night ? new int[]{0x3A62D8, 0x2C4CB0, 0x7CB0FF} : new int[]{0x7FA9C8, 0x6890B4, 0xB4D2E0};
        }
        final int col = MapColor.byId(code & 0x3F).col, base = night ? mix(col, 0x2A1A5E, 0.45f) : mix(col, 0xE6D9BD, 0.38f);
        return new int[]{base, mix(base, night ? 0x0B0618 : 0x3A2338, 0.26f), mix(base, 0xFFFFFF, 0.24f)};
    }

    private int ground(int x, int z, boolean real) {
        final int at = z * N + x, y = high[at], line = night ? 0x120A2C : 0x42263E, wx = x0 + x, wz = z0 + z;
        final WakingMatter.Kind what = WakingMatter.kind(code[at]);
        final int[] tones = tones(code[at]);
        final int slope = height(x + 1, z + 1) - height(x - 1, z - 1), step = what == WakingMatter.Kind.BUILT ? 1 : real ? 2 : 1;
        int c = what == WakingMatter.Kind.WATER ? WakingChartArt.unit(wx >> 2, wz, 7) > 0.86f ? tones[2] : tones[0] : slope >= step ? tones[2] : slope <= -step ? tones[1] : tones[0];
        if (what == WakingMatter.Kind.GRASS && slope == 0 && WakingChartArt.unit(wx >> 1, wz, 3) > 0.95f) {
            c = mix(c, tones[1], 0.4f);
        }
        // cast shadow, light from the top left
        for (int k = 1; k <= 14; k++) {
            if (height(x - k, z - k) > y + k * 1.3 + 1) {
                c = mix(c, line, what == WakingMatter.Kind.TREE ? 0.22f : 0.36f);
                break;
            }
        }
        // line at the foot of everything that stands up
        final int wall = Math.max(Math.max(height(x - 1, z), height(x + 1, z)), Math.max(height(x, z - 1), height(x, z + 1))) - y;
        return wall >= 3 ? mix(c, line, wall >= 5 && what != WakingMatter.Kind.TREE ? 0.72f : 0.42f) : c;
    }

    /** Rock around the islands: wide at the edge of a large one, a mere trim around a pebble. */
    private void rock(int[] all) {
        final int[] tones = night ? new int[]{0x4B3490, 0x362470, 0x241750} : new int[]{0x6B4C62, 0x54394F, 0x3F2A40};
        final int near = 8, wide = N + 1;
        final int[] sum = new int[wide * wide], from = new int[N * N];
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                sum[(z + 1) * wide + x + 1] = sum[z * wide + x + 1] + sum[(z + 1) * wide + x] - sum[z * wide + x] + (code[z * N + x] > WakingMatter.VOID ? 1 : 0);
            }
        }
        // land around each coast block: width of its rock; each void block keeps the coast it is proportionally nearest to
        final float[] reach = new float[N * N], far = new float[N * N];
        for (int i = 0; i < N * N; i++) {
            from[i] = -1;
            far[i] = 1;
            if (code[i] > WakingMatter.VOID) {
                final int x = i % N, z = i / N, x1 = Math.max(0, x - near), z1 = Math.max(0, z - near), x2 = Math.min(N, x + near + 1), z2 = Math.min(N, z + near + 1);
                reach[i] = Mth.clamp((sum[z2 * wide + x2] - sum[z1 * wide + x2] - sum[z2 * wide + x1] + sum[z1 * wide + x1]) / 9f, 3, 14);
                from[i] = i;
                far[i] = 0;
            }
        }
        for (int turn = 0; turn < 4; turn++) {
            for (int k = 0; k < N * N; k++) {
                final int i = turn % 2 == 0 ? k : N * N - 1 - k, x = i % N, z = i / N;
                for (int side = 0; side < 9 && far[i] > 0; side++) {
                    final int a = x + side % 3 - 1, b = z + side / 3 - 1, o = b * N + a;
                    if (a < 0 || b < 0 || a >= N || b >= N || from[o] < 0) {
                        continue;
                    }
                    final int source = from[o];
                    final float d = Mth.sqrt(Mth.square(source % N - x) + Mth.square(source / N - z)) / reach[source];
                    if (d < far[i]) {
                        far[i] = d;
                        from[i] = source;
                    }
                }
            }
        }
        for (int i = 0; i < N * N; i++) {
            if (from[i] < 0 || far[i] == 0) {
                continue;
            }
            final int x = i % N, z = i / N;
            final float d = far[i] * reach[from[i]], rough = far[i] + (WakingChartArt.unit(x0 + x >> 1, z0 + z >> 1, 5) - 0.5f) * 0.24f;
            if (d < 1.2f) {
                all[i] = solid(night ? 0xB48CFF : 0x42263E);
            } else if (rough < 0.95f) {
                all[i] = solid(tones[rough < 0.32f ? 0 : rough < 0.62f ? 1 : 2]);
            }
        }
    }

    /** Void around the islands: a wash that lightens, and three ripples. */
    private int waves(int x, int z) {
        final float cx = (x0 + x + 0.5f) / CELL - 0.5f, cz = (z0 + z + 0.5f) / CELL - 0.5f, d = between(shore, cx, cz) + (noise(cx, cz, 5, 35) - 0.5f) * 1.2f;
        final int wash = night ? 0x5A35B0 : 0xA98FC4, line = night ? 0xB18CFF : 0x7C5C96;
        int c = over(0, wash, Math.max(0.12f, Math.round((1 - d / 15) * 4) / 4f * 0.44f));
        for (int k = 0; k < 3; k++) {
            final int at = k == 0 ? 6 : k == 1 ? 12 : 19;
            if (Math.abs(d - at) < 0.17f && noise(cx, cz, 9, 30 + at) > 0.36f) {
                c = over(c, line, k == 0 ? 0.55f : k == 1 ? 0.36f : 0.22f);
            }
        }
        return c;
    }
}
