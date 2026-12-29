package fr.luc.therift.dimension.client.menu;

import fr.luc.therift.dimension.respawn.WakingChart;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.MapColor;

/**
 * Dessin d'une feuille de terrain de la carte des eveils, un pixel par case de 8 blocs : iles vues de biais avec leur dessous de roche, ondes dans le
 * vide, arbres et coraux. Deux dessins (choix de Luc, 29 decembre 2026) : encre sur toile, ou lumiere sur fond de nuit. Tout depend de la place dans le
 * monde, jamais de la feuille : les feuilles se raccordent. Tourne hors du fil principal.
 */
final class WakingChartArt {
    private static final int SHEET = WakingChart.SHEET, EDGE = 32, N = SHEET + 2 * EDGE, WIDE = 26, FAR = 20;
    /** Base, ombre et lumiere par biome, dans l'ordre de {@link WakingChart#BIOMES}. */
    private static final int[][] DAY = {{0x6AA88F, 0x4A8878, 0x93C7A4}, {0x5AA79A, 0x3F8580, 0x86C4AE}, {0xDCAE4E, 0xB98634, 0xF0CF7C},
            {0xA9A1AB, 0x857C8E, 0xCBC3C6}, {0xD79AD6, 0xB173BB, 0xEFC4E8}, {0x5D4A78, 0x463660, 0x7D679A}};
    private static final int[][] NIGHT = {{0x3A8A9E, 0x255F7A, 0x62CDD0}, {0x2F8F9A, 0x1F6276, 0x59D3C8}, {0xC9892F, 0x8F5A2C, 0xFFC75E},
            {0x7D78A6, 0x54507C, 0xB5B2DC}, {0xB85AD0, 0x7D3AA0, 0xF0A0FF}, {0x4A2F80, 0x331F5E, 0x7A55C0}};

    private static final String[] TREE = {"..kkk..", ".kaaak.", "kabaabk", "kaabaak", ".kaaak.", "..ktk..", "..ktk.."};
    private static final String[] PINE = {"..k..", ".kak.", ".kak.", "kabak", ".kak.", "kabak", ".ktk."};
    private static final String[] DEAD = {"k...k", ".k.k.", ".kkk.", "..k.k", "..kk.", "..k.."};
    private static final String[] CORAL = {".k.k.k.", "kakakak", "kaakaak", ".kaaak.", "..kak..", "..kak.."};
    private static final String[] SHROOM = {".kkkk.", "kabaak", "kkkkkk", "..tk..", "..tk.."};
    private static final String[] SHARD = {"..k..", ".kbk.", ".kak.", "kbaak", "kaaak", ".kkk."};

    /** Dessin et couleurs a, b. */
    private record Plant(String[] rows, int a, int b) {
    }

    private static final Plant MAUVE = new Plant(TREE, 0xB46AC6, 0xD79BE2);
    private static final Plant[][] PLANTS = {
            {new Plant(TREE, 0x8A5CC0, 0xB58AE0), new Plant(SHROOM, 0xC86AB0, 0xF0B0DC)},
            {MAUVE, new Plant(TREE, 0x4C9AA8, 0x86CDD0), new Plant(PINE, 0xC4D8DC, 0xEEF6F2)},
            {new Plant(CORAL, 0xE07A4A, 0), new Plant(CORAL, 0x3FA3AE, 0), new Plant(CORAL, 0xD96A98, 0), MAUVE},
            {new Plant(DEAD, 0, 0), new Plant(DEAD, 0, 0), new Plant(SHARD, 0x8AB8E0, 0xE0F4FF)},
            {new Plant(SHARD, 0xE070D8, 0xFFD0FA), new Plant(SHARD, 0x58B8D8, 0xD0F6FF)},
            {new Plant(SHROOM, 0xB83A58, 0xF07A90), new Plant(DEAD, 0, 0)}};
    private static final Plant[] ELSEWHERE = {new Plant(TREE, 0x5C9A4C, 0x8CC470), new Plant(PINE, 0x3F7A58, 0x6AA880)};

    private final boolean night;
    /** Case du monde du coin de la fenetre. */
    private final int x0, z0;
    private final int[] high = new int[N * N], kind = new int[N * N], out = new int[N * N];
    private final boolean[] seen = new boolean[N * N], land = new boolean[N * N], body = new boolean[N * N];

    private WakingChartArt(byte[][] around, int sheetX, int sheetZ, boolean night) {
        this.night = night;
        x0 = sheetX * SHEET - EDGE;
        z0 = sheetZ * SHEET - EDGE;
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                final int a = x + SHEET - EDGE, b = z + SHEET - EDGE;
                final byte[] cells = around[b / SHEET * 3 + a / SHEET];
                final int at = (b % SHEET * SHEET + a % SHEET) * 2;
                high[z * N + x] = cells == null ? 0 : cells[at] & 0xFF;
                kind[z * N + x] = cells == null ? 255 : cells[at + 1] & 0xFF;
            }
        }
    }

    static int[] paint(byte[][] around, int sheetX, int sheetZ, boolean night) {
        final WakingChartArt art = new WakingChartArt(around, sheetX, sheetZ, night);
        art.explored();
        art.ground();
        art.below();
        art.waves();
        art.plants();
        final int[] inner = new int[SHEET * SHEET];
        for (int z = 0; z < SHEET; z++) {
            System.arraycopy(art.out, (z + EDGE) * N + EDGE, inner, z * SHEET, SHEET);
        }
        return inner;
    }

    // --- outils ------------------------------------------------------------------------------------------------------

    private static int hash(int x, int z, int salt) {
        int h = x * 0x2C1B3C6D ^ z * 0x297A2D39 ^ salt * 0x1B873593;
        h = (h ^ h >>> 15) * 0x85EBCA6B;
        h = (h ^ h >>> 13) * 0xC2B2AE35;
        return h ^ h >>> 16;
    }

    private static float unit(int x, int z, int salt) {
        return (hash(x, z, salt) & 0xFFFF) / 65535f;
    }

    /** Bruit doux, 0 a 1, d'apres la case du monde. */
    private float noise(int x, int z, int scale, int salt) {
        final int a = x + x0, b = z + z0, i = Math.floorDiv(a, scale), j = Math.floorDiv(b, scale);
        float u = Math.floorMod(a, scale) / (float) scale, v = Math.floorMod(b, scale) / (float) scale;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return Mth.lerp(v, Mth.lerp(u, unit(i, j, salt), unit(i + 1, j, salt)), Mth.lerp(u, unit(i, j + 1, salt), unit(i + 1, j + 1, salt)));
    }

    private static boolean at(boolean[] map, int x, int z) {
        return x >= 0 && z >= 0 && x < N && z < N && map[z * N + x];
    }

    private static boolean beside(boolean[] map, int x, int z) {
        return at(map, x - 1, z) || at(map, x + 1, z) || at(map, x, z - 1) || at(map, x, z + 1);
    }

    private static int mix(int a, int b, float t) {
        return FrameScreen.mix(a, b, t);
    }

    private static int solid(int rgb) {
        return 0xFF000000 | rgb;
    }

    /** Pose une couleur transparente sur ce qui est deja la. */
    private void over(int at, int rgb, float alpha) {
        final float below = (out[at] >>> 24) / 255f, all = alpha + below * (1 - alpha);
        out[at] = all <= 0 ? 0 : Math.round(all * 255) << 24 | mix(out[at] & 0xFFFFFF, rgb, alpha / all);
    }

    // --- dessin ------------------------------------------------------------------------------------------------------

    /** Bord de l'explore ronge par un bruit, au lieu des carres des tronçons. */
    private void explored() {
        final int[] far = new int[N * N];
        for (int i = 0; i < N * N; i++) {
            far[i] = kind[i] == 255 ? 0 : 12;
        }
        for (int step = 1; step < 12; step++) {
            for (int z = 0; z < N; z++) {
                for (int x = 0; x < N; x++) {
                    if (far[z * N + x] == 12 && (x > 0 && far[z * N + x - 1] == step - 1 || x < N - 1 && far[z * N + x + 1] == step - 1
                            || z > 0 && far[(z - 1) * N + x] == step - 1 || z < N - 1 && far[(z + 1) * N + x] == step - 1)) {
                        far[z * N + x] = step;
                    }
                }
            }
        }
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                seen[z * N + x] = far[z * N + x] > 0.5f + 7.5f * noise(x, z, 11, 8) + 2 * noise(x, z, 4, 9);
            }
        }
    }

    private void ground() {
        final boolean[] raw = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            raw[i] = high[i] > 0 && seen[i];
        }
        for (int z = 1; z < N - 1; z++) {
            for (int x = 1; x < N - 1; x++) {
                int count = 0, from = -1;
                for (int i = 0; i < 9; i++) {
                    final int o = (z + i / 3 - 1) * N + x + i % 3 - 1;
                    if (i != 4 && raw[o]) {
                        count++;
                        from = o;
                    }
                }
                final int at = z * N + x;
                land[at] = raw[at] ? count >= 3 : count >= 6 && seen[at];
                if (land[at] && !raw[at]) {
                    high[at] = high[from];
                    kind[at] = kind[from];
                }
            }
        }
        for (int z = 1; z < N - 1; z++) {
            for (int x = 1; x < N - 1; x++) {
                final int at = z * N + x;
                if (!land[at]) {
                    continue;
                }
                if ((kind[at] & WakingChart.WATER) != 0) {
                    boolean shore = false;
                    for (int i = 0; i < 9; i++) {
                        final int o = (z + i / 3 - 1) * N + x + i % 3 - 1;
                        shore |= land[o] && (kind[o] & WakingChart.WATER) == 0;
                    }
                    final boolean rift = (kind[at] & WakingChart.COLOR) == 0;
                    out[at] = solid(rift ? night ? shore ? 0xC9A4FF : 0x7A4CF0 : shore ? 0xB9AEE6 : 0x8A78C8
                            : night ? shore ? 0x7CB0FF : 0x3A62D8 : shore ? 0xB4D2E0 : 0x7FA9C8);
                    continue;
                }
                final int[] tones = tones(kind[at]);
                // lumiere d'en haut a gauche ; le vide compte comme tres bas
                final float slope = high[at + N + 1] * (land[at + N + 1] ? 1 : 0) - high[at - N - 1] * (land[at - N - 1] ? 1 : 0) + (noise(x, z, 3, 5) - 0.5f) * 5;
                out[at] = solid(slope > 9 ? tones[2] : slope < -26 ? mix(0, tones[1], 0.82f) : slope < -9 ? tones[1] : tones[0]);
            }
        }
    }

    private int[] tones(int kind) {
        final int biome = kind & 0x7F;
        if (biome < WakingChart.COLOR) {
            return (night ? NIGHT : DAY)[Math.min(biome, DAY.length - 1)];
        }
        final int col = MapColor.byId(biome & 0x3F).col, base = night ? mix(col, 0x2A1A5E, 0.45f) : mix(col, 0xE6D9BD, 0.38f);
        return new int[]{base, mix(base, night ? 0x0B0618 : 0x3A2338, 0.26f), mix(base, 0xFFFFFF, 0.24f)};
    }

    /** Roche sous les iles, puis trait autour du tout. */
    private void below() {
        final int[] rock = night ? new int[]{0x4B3490, 0x362470, 0x241750} : new int[]{0x6B4C62, 0x54394F, 0x3F2A40};
        final int line = night ? 0xD6B8FF : 0x4A2C44;
        System.arraycopy(land, 0, body, 0, body.length);
        for (int x = 0; x < N; x++) {
            int run = 0;
            for (int z = 1; z < N; z++) {
                if (land[z * N + x]) {
                    run++;
                    continue;
                }
                if (run >= 2) {
                    int left = 1, right = 1;
                    while (left < WIDE && at(land, x - left, z - 1)) {
                        left++;
                    }
                    while (right < WIDE && at(land, x + right, z - 1)) {
                        right++;
                    }
                    final float rough = 0.35f + noise(x, z, 6, 21) * 0.7f + noise(x, z, 2, 22) * 0.5f;
                    final int deep = (int) (Math.min(3 + Math.min(left, right) * 0.62f, 15) * rough * Math.min(1, 0.5f + run / 14f));
                    for (int k = 0; k < deep && z + k < N && !land[(z + k) * N + x]; k++) {
                        if (seen[(z + k) * N + x]) {
                            body[(z + k) * N + x] = true;
                            out[(z + k) * N + x] = solid(rock[Math.min(2, k * 3 / Math.max(3, deep))]);
                        }
                    }
                }
                run = 0;
            }
        }
        for (int z = 1; z < N - 1; z++) {
            for (int x = 1; x < N - 1; x++) {
                final int at = z * N + x;
                if (!body[at] && seen[at] && beside(body, x, z)) {
                    over(at, line, night ? 0.7f : 1);
                } else if (land[at] && body[at + N] && !land[at + N]) {
                    out[at] = solid(night ? 0xB48CFF : mix(out[at] & 0xFFFFFF, line, 0.45f));
                }
            }
        }
    }

    private void waves() {
        final int[] far = new int[N * N];
        boolean[] now = body.clone();
        for (int d = 1; d <= FAR; d++) {
            final boolean[] next = now.clone();
            for (int z = 1; z < N - 1; z++) {
                for (int x = 1; x < N - 1; x++) {
                    final int at = z * N + x;
                    if (!now[at] && (now[at - 1] || now[at + 1] || now[at - N] || now[at + N]
                            || d % 2 == 1 && (now[at - N - 1] || now[at - N + 1] || now[at + N - 1] || now[at + N + 1]))) {
                        next[at] = true;
                        far[at] = d;
                    }
                }
            }
            now = next;
        }
        final boolean[] blank = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            blank[i] = !seen[i];
        }
        final int wash = night ? 0x5A35B0 : 0xA98FC4, ring = night ? 0xB18CFF : 0x7C5C96;
        for (int z = 1; z < N - 1; z++) {
            for (int x = 1; x < N - 1; x++) {
                final int at = z * N + x;
                if (!seen[at]) {
                    continue;
                }
                if (body[at]) {
                    if (beside(blank, x, z)) {
                        out[at] = out[at] & 0xFFFFFF | 0x73000000; // la terre s'efface la ou l'on n'est pas alle
                    }
                    continue;
                }
                final int d = far[at];
                if (d > 1) {
                    over(at, wash, Math.max(0.12f, Math.round((1 - d / 15f) * 4) / 4f * 0.44f));
                    final float strong = d == 6 ? 0.55f : d == 12 ? 0.36f : d == 19 ? 0.22f : 0;
                    if (strong > 0 && noise(x, z, 9, 30 + d) > 0.36f) {
                        over(at, ring, strong);
                    }
                } else if (d == 0) {
                    over(at, wash, 0.12f);
                }
                if ((!seen[at - 1] || !seen[at + 1] || !seen[at - N] || !seen[at + N]) && Math.floorMod(x + x0 + z + z0, 5) < 3) {
                    over(at, night ? 0x8A6AE0 : 0x8A6A78, 0.7f);
                }
            }
        }
    }

    /** Un dessin au plus par carreau, a une place tiree de sa place dans le monde. */
    private void plants() {
        final int w = 12, h = 10;
        for (int j = Math.floorDiv(z0, h); j <= Math.floorDiv(z0 + N, h); j++) {
            for (int i = Math.floorDiv(x0, w); i <= Math.floorDiv(x0 + N, w); i++) {
                final int x = i * w + 2 + (hash(i, j, 41) >>> 4) % (w - 4) - x0, z = j * h + 2 + (hash(i, j, 42) >>> 4) % (h - 3) - z0;
                if (unit(i, j, 43) > 0.8f || !room(x, z)) {
                    continue;
                }
                final int biome = kind[z * N + x] & 0x7F;
                final Plant[] list;
                if (biome < WakingChart.COLOR) {
                    list = PLANTS[Math.min(biome, PLANTS.length - 1)];
                } else if ((biome & 0x3F) == MapColor.GRASS.id) {
                    list = ELSEWHERE;
                } else {
                    continue;
                }
                stamp(list[(hash(i, j, 44) >>> 4) % list.length], x, z);
            }
        }
    }

    private boolean room(int x, int z) {
        for (int b = z - 4; b <= z + 1; b++) {
            for (int a = x - 3; a <= x + 3; a++) {
                if (!at(land, a, b) || (kind[b * N + a] & WakingChart.WATER) != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private void stamp(Plant plant, int x, int z) {
        final int wide = plant.rows()[0].length(), tall = plant.rows().length;
        for (int b = 0; b < tall; b++) {
            for (int a = 0; a < wide; a++) {
                final int px = x - wide / 2 + a, pz = z - tall + 1 + b;
                final int color = switch (plant.rows()[b].charAt(a)) {
                    case 'k' -> night ? 0xE2CCFF : 0x4A2C44;
                    case 'a' -> plant.a();
                    case 'b' -> plant.b();
                    case 't' -> 0x7A5A4A;
                    default -> -1;
                };
                if (color >= 0 && px >= 0 && pz >= 0 && px < N && pz < N) {
                    out[pz * N + px] = solid(color);
                }
            }
        }
    }
}
