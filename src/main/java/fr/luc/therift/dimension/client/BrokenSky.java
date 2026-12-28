package fr.luc.therift.dimension.client;

import net.minecraft.util.Mth;

/**
 * La vitre qui casse, dans le style des failles ({@link RiftMesh}) : fissures par a-coups, morceaux du milieu qui tombent et laissent un trou
 * noir, puis eclats projetes. Autour de l'oeil du regard ({@link GazeClient}) et de celui de la voix ({@link RiftVoiceOverlay}), tout depend de
 * l'age de l'oeil : quand il se defait, les morceaux reviennent et la vitre se referme. Sert aussi au vortex d'un naufrage
 * ({@link RiftPassage}) et aux eclairs de tempete ({@link RiftStormClient}), qui donnent eux-memes l'etendue des fissures.
 */
class BrokenSky {
    /** Pose un point de couleur ; x vers la droite, y vers le haut, l'oeil faisant 100 de large. */
    interface Painter {
        void point(float x, float y, int rgb, float alpha);
    }

    private static final int SECTORS = 19;
    /** Rayon des anneaux, en tailles d'oeil ; le trou s'arrete au deuxieme. */
    private static final float[] RINGS = {0, 0.6f, 1.16f, 1.6f, 2.1f, 2.7f};
    private static final int HOLE = 2;
    /** Moments ou les fissures avancent d'un coup, et de combien. */
    private static final float[] JOLTS = {0, 9, 21, GazeClient.WIDE - 1}, STEPS = {0.75f, 0.75f, 0.6f, 1.1f};
    private static final int RIM = 0xFFF0FF, HOT = 0xE79BFF, VOID = 0x0A0412, SKY = 0x7A55A8;

    private final Painter painter;
    private final float age, time, spread;
    /** Force de tout le dessin, couleur de la lueur des fissures et des morceaux detaches. */
    float strength = 1;
    int hot = HOT, pane = SKY;
    /** Trou noir derriere les morceaux tombes ; faux : on voit ce qu'il y a derriere la vitre. */
    boolean hollow = true;

    BrokenSky(Painter painter, float age, float time) {
        this(painter, age, time, spread(age));
    }

    /** @param spread rayon atteint par les fissures, en tailles d'oeil */
    BrokenSky(Painter painter, float age, float time, float spread) {
        this.painter = painter;
        this.age = age;
        this.time = time;
        this.spread = spread;
    }

    private static float spread(float age) {
        float reached = 0;
        for (int i = 0; i < JOLTS.length; i++) {
            reached += STEPS[i] * GazeClient.smooth((age - JOLTS[i]) / 5);
        }
        return reached;
    }

    /** Trou et vitre fissuree, derriere l'oeil. */
    void behind() {
        for (int j = 0; j < SECTORS; j++) {
            for (int k = 0; k < HOLE; k++) {
                final float gone = GazeClient.smooth(away(j, k) * 6);
                if (gone > 0) {
                    final float[][] c = cell(j, k);
                    if (hollow) {
                        quad(c, VOID, 0.9f * gone, 0.9f * gone);
                    }
                    if (hollow && k == HOLE - 1) {
                        // lueur sur la cassure
                        final float[] a = mid(c[3], c[0], 0.3f), b = mid(c[2], c[1], 0.3f);
                        quad(new float[][]{c[3], c[2], b, a}, hot, 0.45f * gone, 0);
                    }
                }
            }
        }
        for (int j = 0; j < SECTORS; j++) {
            for (int k = 0; k < RINGS.length - 1; k++) {
                final float[][] c = cell(j, k);
                final float shown = shown(c), gone = away(j, k);
                if (shown <= 0.02f) {
                    continue;
                }
                if (gone <= 0) {
                    final float tone = RiftSky.hash(j * 7 + k, 71), alpha = (0.03f + 0.2f * Math.max(0, tone - 0.35f)) * shown;
                    quad(c, RIM, alpha, alpha);
                    reflection(c, tone, 0.12f * shown);
                }
                // une fissure disparait seulement si les deux morceaux qu'elle separe sont tombes
                final float side = 1 - Math.min(gap(j, k), gap(j - 1, k)), arc = k == 0 ? 0 : 1 - Math.min(gap(j, k), gap(j, k - 1));
                seam(c[0], c[3], shown * side);
                if (k > 0) {
                    seam(c[0], c[1], shown * arc);
                }
            }
        }
    }

    /** Morceaux detaches, devant l'oeil. */
    void front() {
        for (int j = 0; j < SECTORS; j++) {
            for (int k = 0; k < RINGS.length - 1; k++) {
                final float u = away(j, k);
                final boolean stays = floats(j, k);
                final float life = u <= 0 ? 0 : stays ? 1 : 1 - GazeClient.smooth((u - 0.45f) / 0.55f);
                if (life <= 0.01f) {
                    continue;
                }
                final float[][] c = cell(j, k);
                final float cx = (c[0][0] + c[1][0] + c[2][0] + c[3][0]) / 4, cy = (c[0][1] + c[1][1] + c[2][1] + c[3][1]) / 4;
                final float[] at = place(j, k, u, cx, cy);
                final float px = at[0], py = at[1];
                final float turn = u * (2.4f * RiftSky.hash(j * 7 + k, 74) - 1.2f) + 0.12f * u * Mth.sin(time * 0.02f + j);
                final float flat = Mth.cos(u * 1.15f * RiftSky.hash(j * 7 + k, 75)), size = at[2];
                final float[][] p = new float[4][];
                for (int i = 0; i < 4; i++) {
                    final float x = (c[i][0] - cx) * size * flat, y = (c[i][1] - cy) * size;
                    p[i] = new float[]{px + x * Mth.cos(turn) - y * Mth.sin(turn), py + x * Mth.sin(turn) + y * Mth.cos(turn)};
                }
                quad(p, pane, 0.7f * life, 0.45f * life);
                reflection(p, RiftSky.hash(j * 7 + k, 76), 0.4f * life);
                for (int i = 0; i < 4; i++) {
                    line(p[i], p[(i + 1) % 4], 0.4f, RIM, 0.95f * life, 0.95f * life);
                }
            }
        }
    }

    /** Un morceau detache reste-t-il a flotter (sinon il s'efface en chemin) ? */
    boolean floats(int j, int k) {
        return k >= HOLE || RiftSky.hash(j * 7 + k, 72) < 0.35f;
    }

    /** Position (x, y) et taille d'un morceau parti de {@code cx}, {@code cy}, a la fraction {@code u} de son chemin. */
    float[] place(int j, int k, float u, float cx, float cy) {
        final float angle = (float) Mth.atan2(cy / 28, cx / 50), far = (k < HOLE ? 1.35f : 1.25f + 0.2f * k) + 0.45f * RiftSky.hash(j * 7 + k, 73);
        return new float[]{Mth.lerp(u, cx, 50 * far * Mth.cos(angle)),
                Mth.lerp(u, cy, tall(far) * Mth.sin(angle)) + 1.6f * u * Mth.sin(time * 0.045f + j * 2 + k), 1 - (k < HOLE ? 0.6f : 0.42f) * u};
    }

    private static float tall(float r) {
        return 26 * r * (1 + 0.3f * Math.max(0, r - 1));
    }

    private static float[] node(int j, int k) {
        j = Math.floorMod(j, SECTORS);
        final float angle = Mth.TWO_PI * (j + 0.6f * (RiftSky.hash(j, 81) - 0.5f)) / SECTORS + (k > 1 ? 0.12f * (RiftSky.hash(j, 82 + k) - 0.5f) : 0);
        final float r = RINGS[k] * (1 + 0.24f * (RiftSky.hash(j, 90 + k) - 0.5f));
        return new float[]{50 * r * Mth.cos(angle), 2 + tall(r) * Mth.sin(angle)};
    }

    /** Quatre coins : deux vers le centre, deux vers l'exterieur. */
    private static float[][] cell(int j, int k) {
        return new float[][]{node(j, k), node(j + 1, k), node(j + 1, k + 1), node(j, k + 1)};
    }

    /** Chemin parcouru par un morceau : 0 en place, 1 flottant. */
    float away(int j, int k) {
        final float chance = RiftSky.hash(j * 7 + k, 77);
        if (k < HOLE) {
            return GazeClient.smooth((age - 20 - 10 * k - 12 * chance) / 26);
        }
        return chance < (k == HOLE ? 0.5f : k == HOLE + 1 ? 0.22f : 0) ? GazeClient.smooth((age - GazeClient.WIDE - 5 * chance) / 24) : 0;
    }

    private float gap(int j, int k) {
        return away(Math.floorMod(j, SECTORS), k) > 0 ? 1 : 0;
    }

    private float shown(float[][] c) {
        final float x = (c[0][0] + c[1][0] + c[2][0] + c[3][0]) / 4, y = (c[0][1] + c[1][1] + c[2][1] + c[3][1]) / 4 - 2;
        final float r = Mth.sqrt(x * x / 2500 + y * y / (34 * 34));
        return Mth.clamp((spread - r) * 3, 0, 1) * Mth.clamp(1.35f - 0.3f * r, 0.3f, 1);
    }

    private void seam(float[] p, float[] q, float alpha) {
        if (alpha <= 0.02f) {
            return;
        }
        line(p, q, 1.5f, hot, 0.28f * alpha, 0.28f * alpha);
        line(p, q, 0.42f, RIM, alpha, 0.85f * alpha);
    }

    private void line(float[] p, float[] q, float half, int rgb, float a0, float a1) {
        final float dx = q[0] - p[0], dy = q[1] - p[1], d = Mth.sqrt(dx * dx + dy * dy);
        if (d < 0.01f) {
            return;
        }
        final float nx = -dy / d * half, ny = dx / d * half;
        quad(new float[][]{{p[0] + nx, p[1] + ny}, {p[0] - nx, p[1] - ny}, {q[0] - nx, q[1] - ny}, {q[0] + nx, q[1] + ny}}, rgb, a0, a1);
    }

    /** Bande claire en travers d'un morceau. */
    private void reflection(float[][] c, float tone, float alpha) {
        final float u = 0.15f + 0.45f * tone, v = u + 0.2f;
        quad(new float[][]{mid(c[0], c[1], u), mid(c[0], c[1], v), mid(c[3], c[2], v), mid(c[3], c[2], u)}, RIM, alpha, alpha);
    }

    private void quad(float[][] c, int rgb, float a0, float a1) {
        for (int i = 0; i < 4; i++) {
            painter.point(c[i][0], c[i][1], rgb, strength * (i < 2 ? a0 : a1));
        }
    }

    private static float[] mid(float[] p, float[] q, float t) {
        return new float[]{Mth.lerp(t, p[0], q[0]), Mth.lerp(t, p[1], q[1])};
    }
}
