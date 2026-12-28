package fr.luc.therift.dimension.client;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Dessin du vortex d'un passage ({@link RiftPassage}) : le tunnel de fumee bleu-gris d'avant, aux bords sombres, avec ses nuages violets et
 * roses vers le fond et ses eclairs, mais dessine avec de vraies images de nuages, lisses, au lieu d'un degrade entre
 * quelques points (qui faisait des dents de scie et des facettes). Demande de Luc, 28 decembre 2026 : « garder l'idee, en plus propre ».
 * Au bout, la vraie faille du mod ({@link RiftMesh}), ouverte sur le monde ou l'on va, remplace l'ancien rond violet (Luc, meme jour).
 *
 * <p>La profondeur {@code l} est un logarithme : le rayon vaut {@code reach * exp(-l)}. Les nuages gardent ainsi la meme finesse du bord au
 * fond. Les images sont calculees une fois ({@link #image}) ; cette classe ne touche pas au moteur de rendu, {@link Canvas} recoit des
 * carres.
 */
final class RiftVortex {

    /** Recoit des carres, quatre points a la suite ; {@code clouds} et {@code color} commencent une couche. */
    interface Canvas {
        /** @param light ajoutee a ce qui est derriere */
        void clouds(int image, boolean light);

        void color();

        void point(float x, float y, float u, float v, int rgb, float alpha);

        /** La faille du bout, centree en x, y ; {@code scale} : taille d'une unite de la faille. */
        void rift(RiftMesh.Look look, float x, float y, float scale);
    }

    /**
     * La sortie du tunnel.
     *
     * @param home    elle montre le monde normal ; sinon son decor suit sa couleur
     * @param open    ouverture de la faille, comme dans le jeu ({@link #SLIT} : une fente)
     * @param closing fermeture
     * @param near    chemin parcouru, de 0 a 1 : elle grandit peu a peu
     * @param rush    derniers instants, de 0 a 1 : elle fonce sur le joueur, qui passe dedans
     */
    record Exit(int color, boolean home, float open, float closing, float near, float rush) {
    }

    /** Ouverture d'une faille qui n'est encore qu'une fente : on ne voit rien dedans. */
    static final float SLIT = 0.36f;

    /** Images : la fumee, les nuages violets du fond, le rouge d'un saut devie. */
    static final int SMOKE = 0, VIOLET = 1, RED = 2;
    /** Cote des images, qui se repetent sans couture. */
    static final int SIZE = 512;

    private static final float START = -0.12f, END = 2.6f;
    /** Profondeur ou le serpentin est le plus large. */
    private static final float BEND = 2.2f;
    /** Faille du bout, dans ses propres unites. */
    private static final float RIFT_HIGH = 10, RIFT_WIDE = 4.8f;
    private static final int RINGS = 56, SIDES = 96;
    /** Un creneau d'eclair toutes les 1,8 s, dont une partie seulement s'allume. */
    private static final float BOLT_SLOT = 1.8f, BOLT_TIME = 0.38f;

    private final Canvas out;
    private final float w, h, t, red, reach;
    private final Exit exit;
    /** Taille de la faille du bout, largeur de son ouverture (0 a 1) et grossissement de tout le tunnel quand on fonce dedans. */
    private final float high, wide, zoom;
    private final RiftMesh.Look look;
    /** Bords de la faille, de bas en haut, et largeur vue quand elle pivote. */
    private final float[][] outline;
    private final float facing;

    RiftVortex(Canvas out, float w, float h, float seconds, float red, Exit exit) {
        this.out = out;
        this.w = w;
        this.h = h;
        this.t = seconds;
        this.red = red;
        this.exit = exit;
        reach = (float) Math.hypot(w, h) / 2 * 1.06f;
        zoom = 1 + 7 * exit.rush * exit.rush;
        // meme calcul que RiftMesh
        wide = (0.03f + 0.97f * smooth(((exit.open - 0.2f) / 0.5f - 0.35f) / 0.5f)) * (1 - 0.985f * smooth(exit.closing));
        // elle arrive du fond du tunnel : petite et fine, puis large
        high = h * (0.36f + 0.2f * exit.near) * (0.3f + 0.7f * smooth(t / 1.6f)) * zoom;
        // elle se balance un peu et le decor glisse dedans
        final float turn = 0.22f * Mth.sin(t * 0.45f) * (1 - exit.rush);
        final Vec3 eye = new Vec3(3.2f * Mth.sin(t * 0.33f + 1), 1.4f * Mth.sin(t * 0.41f), RIFT_HIGH * 1.5f);
        look = new RiftMesh.Look(RIFT_WIDE, RIFT_HIGH, exit.color, new Vec3(Mth.sin(turn), 0, Mth.cos(turn)), 7, exit.open, exit.closing, false, t, eye,
                true, exit.home);
        outline = RiftMesh.outline(look, 64);
        // sans ses petites dents, qui plisseraient les nuages
        for (int pass = 0; pass < 6; pass++) {
            for (int side = 0; side < 2; side++) {
                float before = outline[0][side];
                for (int i = 1; i + 1 < outline.length; i++) {
                    final float here = outline[i][side];
                    outline[i][side] = (before + 2 * here + outline[i + 1][side]) / 4;
                    before = here;
                }
            }
        }
        facing = Mth.cos(turn);
    }

    void draw() {
        // fond opaque : les nuages rouges et violets s'ajoutent a ce qui est derriere, et laisseraient voir le monde
        out.color();
        out.point(-w, -h, 0, 0, 0, 1);
        out.point(-w, 2 * h, 0, 0, 0, 1);
        out.point(2 * w, 2 * h, 0, 0, 0, 1);
        out.point(2 * w, -h, 0, 0, 0, 1);
        // deux nappes de fumee qui tournent a des vitesses differentes : le melange change sans cesse
        for (int image = SMOKE; image <= RED; image++) {
            if (image == RED ? red > 0 : red < 1) {
                skin(image, image > SMOKE, 1, 0.07f, 0.022f, 0.33f, 0, 0.74f, false);
                skin(image, true, 2, 0.13f, 0.035f, 0.47f, 0.37f, 0.36f, false);
            }
        }
        glow();
        rift();
        mist();
        // l'ombre des bords
        out.color();
        disc(w / 2, h / 2, reach * 0.3f, reach * 1.08f, mix(0x04060E, 0x080002, red), 0, 0.88f * (1 - exit.rush));
        bolt();
    }

    /** Le fond du tunnel se deplace lentement : il serpente. */
    private float middleX(float l) {
        final float k = smooth(l / BEND);
        return w / 2 + (1 - exit.rush) * k * w * 0.065f * Mth.sin(t * 0.7f - 0.35f * (BEND - l));
    }

    private float middleY(float l) {
        final float k = smooth(l / BEND);
        return h / 2 + (1 - exit.rush) * k * h * 0.05f * Mth.cos(t * 0.5f - 0.35f * (BEND - l));
    }

    /**
     * Une nappe de nuages sur la paroi.
     *
     * @param turns nombre d'images par tour
     * @param twist vrille, en tours par unite de profondeur
     * @param spin  rotation, en tours par seconde
     * @param speed avance, en unites de profondeur par seconde
     */
    private void skin(int image, boolean light, int turns, float twist, float spin, float speed, float shift, float strength, boolean lit) {
        out.clouds(image, light);
        final float step = (END - START) / RINGS;
        float[][] near = null;
        for (int k = 0; k <= RINGS; k++) {
            final float l = START + k * step, cx = middleX(l), cy = middleY(l);
            // les nuages se tassent vers le fond : c'est ce qui donne la longueur du tunnel
            final float far = 1.7f * ((float) Math.exp(0.6f * l) - 1);
            // part de violet a cette profondeur, comme avant : fumee au bord, nuages violets vers le fond
            final float violet = smooth((l - 0.85f) / 0.85f);
            final float part = image == RED ? red : (1 - red) * (image == VIOLET ? violet : 1 - violet);
            final int grey = (int) (255 * Mth.clamp(strength * part, 0, 1));
            final int tint = lit ? mix(0, light(), strength * (float) Math.pow(join(l), 1.4)) : grey << 16 | grey << 8 | grey;
            final float[][] ring = new float[SIDES + 1][];
            for (int j = 0; j <= SIDES; j++) {
                final float a = j * Mth.TWO_PI / SIDES;
                // les nuages ondulent en avancant
                final float along = far + t * speed;
                final float bend = 0.035f * Mth.sin(2 * a + 1.3f * along + 0.5f * t + shift * 9) + 0.02f * Mth.sin(3 * a - 2.1f * along + shift * 5);
                ring[j] = new float[]{x(l, a, cx), y(l, a, cy), turns * (a / Mth.TWO_PI + twist * l - spin * t) + bend + shift,
                        turns * along / Mth.TWO_PI * 1.25f + 0.03f * Mth.sin(a + 0.4f * t) + shift, tint};
            }
            for (int j = 0; near != null && j < SIDES; j++) {
                put(near[j]);
                put(near[j + 1]);
                put(ring[j + 1]);
                put(ring[j]);
            }
            near = ring;
        }
    }

    /** Part de la faille dans la forme de la paroi : ronde pres du joueur, elle rejoint exactement le bord de la faille au bout. */
    private static float join(float l) {
        return smooth((l - 0.7f) / (END - 0.7f));
    }

    private float x(float l, float a, float cx) {
        return cx + Mth.lerp(join(l), reach * (float) Math.exp(-l) * zoom * Mth.cos(a), rim(a));
    }

    private float y(float l, float a, float cy) {
        return cy + Mth.lerp(join(l), reach * (float) Math.exp(-l) * zoom, high * 0.5f) * Mth.sin(a);
    }

    /** Bord de la faille dans la direction {@code a}, a la hauteur {@code sin(a)} ; l'ecran compte les hauteurs vers le bas. */
    private float rim(float a) {
        final float v = (1 - Mth.sin(a)) / 2 * (outline.length - 1);
        final int i = Mth.clamp((int) v, 0, outline.length - 2), side = Mth.cos(a) < 0 ? 0 : 1;
        return Mth.lerp(v - i, outline[i][side], outline[i + 1][side]) * high / RIFT_HIGH * facing;
    }

    private void put(float[] p) {
        out.point(p[0], p[1], p[2], p[3], (int) p[4], 1);
    }

    /** Lumiere qui vient du monde d'arrivee. */
    private int light() {
        return exit.home ? 0xBFDCFF : mix(exit.color, 0xFFFFFF, 0.35f);
    }

    /** Le jour qui entre par la faille : il eclaire les nuages du fond, de plus en plus quand elle s'ouvre. */
    private void glow() {
        final float power = 0.3f + 0.7f * wide;
        skin(SMOKE, true, 2, 0.1f, 0.03f, 0.4f, 0.61f, 0.7f * power, true);
        skin(SMOKE, true, 3, 0.16f, 0.045f, 0.6f, 0.13f, 0.45f * power, true);
    }

    /** Brume lumineuse devant le bord de la faille : elle deborde dessus et s'effiloche vers l'interieur. */
    private void mist() {
        out.clouds(SMOKE, true);
        final float cx = middleX(END), cy = middleY(END), ry = high * 0.5f, soft = 0.13f * high;
        final int steps = 14;
        final float fade = 1 - exit.rush;
        for (int layer = 0; layer < 2; layer++) {
            for (int k = 0; k < steps; k++) {
                for (int j = 0; j < SIDES; j++) {
                    for (int c = 0; c < 4; c++) {
                        final float m = (k + (c < 2 ? 0 : 1)) / (float) steps, a = (c == 0 || c == 3 ? j : j + 1) * Mth.TWO_PI / SIDES;
                        final float cos = Mth.cos(a), sin = Mth.sin(a), off = soft * (-1 + 3.4f * m);
                        final float x = rim(a) + off * cos, y = ry * sin + off * 0.8f * sin;
                        // au plus fort sur le bord meme
                        final float power = smooth(m / 0.3f) * (float) Math.pow(1 - smooth((m - 0.3f) / 0.7f), 1.3) * fade;
                        out.point(cx + x, cy + y, (layer + 1) * (a / Mth.TWO_PI) + (layer == 0 ? 0.05f : -0.04f) * t + 0.2f * m,
                                0.45f * m - 0.09f * t * (layer + 1) + 0.4f * layer, mix(0, light(), 0.55f * power), 1);
                    }
                }
            }
        }
    }

    /** La sortie : la faille du jeu, sans vitre brisee, posee au bout du tunnel. */
    private void rift() {
        out.rift(look, middleX(END), middleY(END), high / RIFT_HIGH);
    }

    /** Couronne en degrade doux entre deux rayons. */
    private void disc(float cx, float cy, float r0, float r1, int rgb, float a0, float a1) {
        final int rings = 12;
        for (int k = 0; k < rings; k++) {
            final float p = k / (float) rings, q = (k + 1f) / rings;
            for (int j = 0; j < SIDES; j++) {
                for (int c = 0; c < 4; c++) {
                    final float m = c < 2 ? p : q, a = (c == 0 || c == 3 ? j : j + 1) * Mth.TWO_PI / SIDES, r = Mth.lerp(m, r0, r1);
                    out.point(cx + r * Mth.cos(a), cy + r * Mth.sin(a), 0, 0, rgb, Mth.lerp(smooth(m), a0, a1));
                }
            }
        }
    }

    // --- eclairs ----------------------------------------------------------------------------------------------------

    private void bolt() {
        final int slot = Mth.floor(t / BOLT_SLOT);
        final float age = t - slot * BOLT_SLOT - hash(slot, 1) * (BOLT_SLOT - BOLT_TIME);
        if (slot < 1 || hash(slot, 0) >= 0.6f || age < 0 || age >= BOLT_TIME) {
            return;
        }
        // s'allume d'un coup, bat une fois, s'eteint en douceur
        final float life = age / BOLT_TIME, power = (1 - life) * (1 - life) * (0.75f + 0.25f * Mth.cos(life * 20));
        final int glow = mix(0xA9C4FF, 0xFF6048, red);
        out.color();
        // il eclaire tout le tunnel
        out.point(0, 0, 0, 0, glow, 0.2f * power);
        out.point(w, 0, 0, 0, glow, 0.2f * power);
        out.point(w, h, 0, 0, glow, 0.2f * power);
        out.point(0, h, 0, 0, glow, 0.2f * power);
        branch(slot * 53, hash(slot, 2) * Mth.TWO_PI, 1.95f, 30, 1, power, glow);
    }

    /** Un trait continu le long de la paroi, du fond vers le bord, et ses ramifications. */
    private void branch(int id, float angle, float l, int pieces, float size, float power, int glow) {
        final float[] x = new float[pieces + 1], y = new float[pieces + 1], half = new float[pieces + 1];
        for (int i = 0; i <= pieces; i++) {
            final float r = 0.92f * reach * (float) Math.exp(-l);
            x[i] = middleX(l) + r * Mth.cos(angle);
            y[i] = middleY(l) + r * Mth.sin(angle);
            half[i] = h * 0.0046f * size * (1.2f - 0.9f * i / pieces) * Mth.clamp(1.5f - 0.45f * l, 0.5f, 1.4f);
            if (size == 1 && i > 4 && hash(id + i, 5) < 0.16f) {
                branch(id + 200 + i, angle, l, 9, 0.55f, power * 0.75f, glow);
            }
            angle += (hash(id + i, 3) - 0.5f) * 0.3f + (size < 1 ? 0.07f * (hash(id, 6) < 0.5f ? 1 : -1) : 0);
            l -= 0.02f + 0.085f * hash(id + i, 4);
        }
        ribbon(x, y, half, 7, 0, glow, 0.5f * power);
        ribbon(x, y, half, 2.6f, 0, glow, 0.85f * power);
        ribbon(x, y, half, 1, 0.45f, 0xF2F6FF, power);
    }

    /** Ruban sans raccord visible : plein jusqu'a {@code core} de sa largeur, puis fondu jusqu'au bord. */
    private void ribbon(float[] x, float[] y, float[] half, float wide, float core, int rgb, float alpha) {
        final int n = x.length;
        final float[] nx = new float[n], ny = new float[n];
        for (int i = 0; i < n; i++) {
            final int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            final float dx = x[b] - x[a], dy = y[b] - y[a], d = Math.max(0.001f, Mth.sqrt(dx * dx + dy * dy));
            nx[i] = -dy / d * half[i] * wide;
            ny[i] = dx / d * half[i] * wide;
        }
        for (int i = 0; i + 1 < n; i++) {
            final float a0 = alpha * ends(i, n), a1 = alpha * ends(i + 1, n);
            for (int side = -1; side <= 1; side += 2) {
                final float in = core * side;
                if (core > 0) {
                    out.point(x[i], y[i], 0, 0, rgb, a0);
                    out.point(x[i + 1], y[i + 1], 0, 0, rgb, a1);
                    out.point(x[i + 1] + nx[i + 1] * in, y[i + 1] + ny[i + 1] * in, 0, 0, rgb, a1);
                    out.point(x[i] + nx[i] * in, y[i] + ny[i] * in, 0, 0, rgb, a0);
                }
                out.point(x[i] + nx[i] * in, y[i] + ny[i] * in, 0, 0, rgb, a0);
                out.point(x[i + 1] + nx[i + 1] * in, y[i + 1] + ny[i + 1] * in, 0, 0, rgb, a1);
                out.point(x[i + 1] + nx[i + 1] * side, y[i + 1] + ny[i + 1] * side, 0, 0, rgb, 0);
                out.point(x[i] + nx[i] * side, y[i] + ny[i] * side, 0, 0, rgb, 0);
            }
        }
    }

    private static float ends(int i, int n) {
        return Mth.clamp(i / 3f, 0, 1) * Mth.clamp((n - 1 - i) / 4f, 0, 1);
    }

    // --- images de nuages -------------------------------------------------------------------------------------------

    /** Les trois images (0xRRGGBB), calculees depuis le meme relief : on passe de l'une a l'autre sans que la fumee change de forme. */
    static int[][] images() {
        final int[][] images = new int[3][SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                final float u = x / (float) SIZE, v = y / (float) SIZE;
                // le relief est deforme par un autre bruit : volutes au lieu de taches
                final float a = fbm(u, v, 3, 4, 11), b = fbm(u, v, 3, 4, 47);
                final float p = u + 0.16f * a, q = v + 0.16f * b;
                final float c = fbm(p, q, 3, 6, 5), d = fbm(p + 0.10f * c, q - 0.10f * c, 5, 5, 83);
                final float density = smooth(0.46f + 0.95f * (0.7f * c + 0.45f * d));
                final float crest = (float) Math.pow(Mth.clamp((density - 0.62f) / 0.38f, 0, 1), 1.6), rose = smooth((b * 0.7f + d * 0.6f + 0.02f) / 0.4f);
                final int smoke = mix(mix(0x060A14, 0x586B89, density), 0xC3D2EC, crest);
                final int violet = mix(mix(mix(0x130C34, 0x6A55CC, density), 0xC96EDC, 0.55f * rose * density), 0xE2D2FF, 0.8f * crest);
                final int i = y * SIZE + x;
                images[SMOKE][i] = smoke;
                images[VIOLET][i] = violet;
                images[RED][i] = mix(mix(0x0E0103, 0x981612, density), 0xF06A50, crest);
            }
        }
        return images;
    }

    /** Somme de bruits de plus en plus fins, entre -1 et 1 environ ; se repete tous les 1 en u et en v. */
    private static float fbm(float u, float v, int cells, int octaves, int salt) {
        float sum = 0, size = 0.62f;
        for (int i = 0; i < octaves; i++) {
            sum += size * gradient(u * cells, v * cells, cells, salt + i);
            cells *= 2;
            size *= 0.5f;
        }
        return sum * 1.5f;
    }

    private static float gradient(float x, float y, int cells, int salt) {
        final int i = Mth.floor(x), j = Mth.floor(y);
        final float a = x - i, b = y - j, s = a * a * a * (a * (a * 6 - 15) + 10), r = b * b * b * (b * (b * 6 - 15) + 10);
        return Mth.lerp(r, Mth.lerp(s, slope(i, j, a, b, cells, salt), slope(i + 1, j, a - 1, b, cells, salt)),
                Mth.lerp(s, slope(i, j + 1, a, b - 1, cells, salt), slope(i + 1, j + 1, a - 1, b - 1, cells, salt)));
    }

    private static float slope(int i, int j, float a, float b, int cells, int salt) {
        final float turn = Mth.TWO_PI * hash(Math.floorMod(i, cells) * 8191 + Math.floorMod(j, cells), salt);
        return a * Mth.cos(turn) + b * Mth.sin(turn);
    }

    // --- outils -----------------------------------------------------------------------------------------------------

    private static int mix(int a, int b, float m) {
        final float k = Mth.clamp(m, 0, 1);
        return Math.round(Mth.lerp(k, a >> 16 & 255, b >> 16 & 255)) << 16 | Math.round(Mth.lerp(k, a >> 8 & 255, b >> 8 & 255)) << 8
                | Math.round(Mth.lerp(k, a & 255, b & 255));
    }

    private static float smooth(float v) {
        final float c = Mth.clamp(v, 0, 1);
        return c * c * (3 - 2 * c);
    }

    /** Nombre pseudo-aleatoire stable entre 0 et 1. */
    private static float hash(int i, int salt) {
        int x = i * 0x27D4EB2D + salt * 0x165667B1;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        return (x & 0xFFFFFF) / (float) 0x1000000;
    }
}
