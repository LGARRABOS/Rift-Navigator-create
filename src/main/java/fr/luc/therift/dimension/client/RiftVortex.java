package fr.luc.therift.dimension.client;

import net.minecraft.util.Mth;

/**
 * Dessin du vortex d'un passage ({@link RiftPassage}) : le tunnel de fumee bleu-gris d'avant, aux bords sombres, avec ses nuages violets et
 * roses vers le fond et ses eclairs, mais dessine avec de vraies images de nuages, lisses, au lieu d'un degrade entre
 * quelques points (qui faisait des dents de scie et des facettes). Demande de Luc, 28 decembre 2026 : « garder l'idee, en plus propre ».
 * Le monde ou l'on va est le fond meme du tunnel, visible des le depart et pris dans les nuages (Luc, 31 decembre 2026 : « l'interieur
 * directement incruste dans le fond ») ; avant, une faille s'ouvrait au bout.
 *
 * <p>La profondeur {@code l} est un logarithme : le rayon vaut {@code reach * exp(-l)}. Les nuages gardent ainsi la meme finesse du bord au
 * fond. Les images sont calculees une fois ({@link #image}) ; cette classe ne touche pas au moteur de rendu, {@link Canvas} recoit des
 * carres.
 */
final class RiftVortex {

    /** Recoit des carres, quatre points a la suite ; les autres methodes commencent une couche. */
    interface Canvas {
        /** @param light ajoutee a ce qui est derriere */
        void clouds(int image, boolean light);

        /** Nuages qui assombrissent ce qui est derriere, d'autant plus qu'ils sont clairs. */
        void shade(int image);

        /** Image du decor d'arrivee ({@code textures/misc/rift}). */
        void decor(String image);

        void color();

        void point(float x, float y, float u, float v, int rgb, float alpha);
    }

    /**
     * Le bout du tunnel.
     *
     * @param world monde que l'on y voit : {@code rift}, {@code overworld}, {@code nether} ou {@code end}
     * @param seen  0 : seulement une lueur (monde pas encore connu) ; 1 : le monde se voit
     * @param near  chemin parcouru, de 0 a 1 : il grandit peu a peu
     * @param rush  derniers instants, de 0 a 1 : on entre dedans
     */
    record Exit(String world, float seen, float near, float rush) {
    }

    /** Images : la fumee, les nuages violets du fond, le rouge d'un saut devie. */
    static final int SMOKE = 0, VIOLET = 1, RED = 2;
    /** Cote des images, qui se repetent sans couture. */
    static final int SIZE = 512;

    private static final float START = -0.16f, END = 3.5f;
    /** Profondeur ou le serpentin est le plus large. */
    private static final float BEND = 2.2f;
    /** Le monde du fond va jusque sous les nuages les plus epais : son bord ne se voit jamais. En rayons de {@link #mouth}. */
    private static final float FULL = 4.3f;
    private static final int RINGS = 64, SIDES = 96;
    /** Un creneau d'eclair toutes les 1,8 s, dont une partie seulement s'allume. */
    private static final float BOLT_SLOT = 1.8f, BOLT_TIME = 0.38f;

    private final Canvas out;
    private final float w, h, t, red, reach;
    private final Exit exit;
    /** Rayon du fond, et grossissement de tout le tunnel quand on y entre. */
    private final float mouth, zoom;
    private final boolean home;

    RiftVortex(Canvas out, float w, float h, float seconds, float red, Exit exit) {
        this.out = out;
        this.w = w;
        this.h = h;
        this.t = seconds;
        this.red = red;
        this.exit = exit;
        reach = (float) Math.hypot(w, h) / 2 * 1.06f;
        zoom = 1 + 7 * exit.rush * exit.rush;
        mouth = h * (0.27f + 0.09f * exit.near) * zoom;
        home = exit.world.equals("overworld");
    }

    void draw() {
        // fond opaque : les nuages rouges et violets s'ajoutent a ce qui est derriere, et laisseraient voir le monde
        out.color();
        out.point(-w, -h, 0, 0, 0, 1);
        out.point(-w, 2 * h, 0, 0, 0, 1);
        out.point(2 * w, 2 * h, 0, 0, 0, 1);
        out.point(2 * w, -h, 0, 0, 0, 1);
        world();
        // la fumee cache le monde vers les bords, en volutes
        shade();
        // deux nappes de fumee qui tournent a des vitesses differentes : le melange change sans cesse
        for (int image = SMOKE; image <= RED; image++) {
            if (image == RED ? red > 0 : red < 1) {
                skin(image, 1, 0.07f, 0.022f, 0.33f, 0, 0.74f, false);
                skin(image, 2, 0.13f, 0.035f, 0.47f, 0.37f, 0.36f, false);
            }
        }
        // le jour de l'arrivee eclaire les nuages du fond
        skin(SMOKE, 2, 0.1f, 0.03f, 0.4f, 0.61f, 0.6f, true);
        skin(SMOKE, 3, 0.16f, 0.045f, 0.6f, 0.13f, 0.4f, true);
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
    private void skin(int image, int turns, float twist, float spin, float speed, float shift, float strength, boolean lit) {
        out.clouds(image, true);
        final float step = (END - START) / RINGS;
        float[][] near = null;
        for (int k = 0; k <= RINGS; k++) {
            final float l = START + k * step, cx = middleX(l), cy = middleY(l);
            // les nuages se tassent vers le fond : c'est ce qui donne la longueur du tunnel
            final float far = 1.7f * ((float) Math.exp(0.6f * l) - 1);
            // part de violet a cette profondeur, comme avant : fumee au bord, nuages violets vers le fond
            final float violet = smooth((l - 0.65f) / 0.9f);
            final float part = image == RED ? red : (1 - red) * (image == VIOLET ? violet : 1 - violet);
            final int hue = image == RED ? 0xFFFFFF : mix(0xFFFFFF, light(), (home ? 0.5f : 1) * smooth((l - 0.95f) / 0.9f));
            final float day = smooth((l - 0.65f) / 1.1f);
            final float[][] ring = new float[SIDES + 1][];
            for (int j = 0; j <= SIDES; j++) {
                final float a = j * Mth.TWO_PI / SIDES;
                // les nuages ondulent en avancant
                final float along = far + t * speed;
                final float bend = 0.035f * Mth.sin(2 * a + 1.3f * along + 0.5f * t + shift * 9) + 0.02f * Mth.sin(3 * a - 2.1f * along + shift * 5);
                final float thick = thick(l, a);
                final int tint = lit ? mix(0, light(), strength * day * (0.25f + 0.75f * thick) * thick) : mix(0, hue, strength * part * thick);
                final float r = radius(l);
                ring[j] = new float[]{cx + r * Mth.cos(a), cy + r * Mth.sin(a), turns * (a / Mth.TWO_PI + twist * l - spin * t) + bend + shift,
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

    /** Rayon de la paroi : elle s'enfonce jusque devant le monde du fond, ou les nuages s'effilochent. */
    private float radius(float l) {
        return reach * (float) Math.exp(-0.75f * l) * zoom;
    }

    /** Epaisseur des nuages, de 1 sur la paroi a 0 au milieu : des bras de fumee en spirale, qui tournent avec eux, avancent sur le monde. */
    private float thick(float l, float a) {
        final float turn = a - 0.16f * t - 0.9f * l;
        final float wave = 0.24f * Mth.sin(2 * turn + 0.5f) + 0.17f * Mth.sin(3 * turn - 0.21f * t + 2) + 0.1f * Mth.sin(5 * turn + 0.3f * t + 1.2f * l)
                + 0.05f * Mth.sin(9 * turn - 0.4f * t);
        return (1 - smooth((l - 1.15f + 0.45f * exit.near - wave) / 1.35f)) * (1 - 0.85f * exit.rush);
    }

    private void put(float[] p) {
        out.point(p[0], p[1], p[2], p[3], (int) p[4], 1);
    }

    /** Lumiere qui vient du monde d'arrivee. */
    private int light() {
        final int day = switch (exit.world) {
            case "overworld" -> 0xB4D4FF;
            case "nether" -> 0xFF8E5A;
            case "end" -> 0xC4F0CC;
            default -> 0xC08CFF;
        };
        return mix(mix(0xB9A8FF, 0xFF5A40, red), day, exit.seen);
    }

    /**
     * Le monde d'arrivee : ciel, iles lointaines, iles proches. Plus c'est proche, plus ca glisse quand le tunnel serpente et plus ca
     * grandit quand on avance. Le ciel tourne avec les nuages ; pas celui du monde normal, qui a un horizon.
     */
    private void world() {
        final float cx = middleX(END), cy = middleY(END);
        if (exit.seen > 0) {
            layer(exit.world + "_sky", cx, cy, 0.25f, home ? 0.245f : 0.27f, home ? 0.4f : 0.53f, 0.2f, 0.4f, 0, !home);
            layer(exit.world + "_far", cx, cy, 0.5f, home ? 0.66f : 0.5f, home ? 0.8f : 1.6f, 0.45f, 0.8f, 0.25f, false);
            layer(exit.world + "_near", cx, cy, 0.5f, home ? 0.6f : 0.56f, home ? 0.8f : 1.55f, 0.9f, 1.1f, 0.6f, false);
        }
        // une lueur tant qu'on ne sait pas ou l'on va, et toujours un peu de clarte au milieu
        out.color();
        final int core = mix(mix(0xF0EAFF, 0xFF9A78, red), light(), exit.seen), rest = mix(0x2C2068, 0x2A0406, red);
        final float hide = 1 - exit.seen;
        final int rings = 30;
        for (int k = 0; k < rings; k++) {
            for (int j = 0; j < SIDES; j++) {
                for (int c = 0; c < 4; c++) {
                    final float m = (k + (c < 2 ? 0 : 1)) / (float) rings, a = (c == 0 || c == 3 ? j : j + 1) * Mth.TWO_PI / SIDES;
                    final float r = m * FULL * mouth, lit = (float) Math.exp(-59 * m * m);
                    out.point(cx + r * Mth.cos(a), cy + r * Mth.sin(a), 0, 0, mix(rest, core, lit), Math.max(hide, 0.22f * lit));
                }
            }
        }
    }

    /**
     * Une image du decor, sur un disque au bout du tunnel.
     *
     * @param span  part de l'image vue sur une hauteur d'ecran
     * @param grow  ce qu'elle grandit pendant le trajet
     * @param dive  ce qu'elle grandit quand on y entre
     * @param slide glissement quand le tunnel serpente
     * @param whirl elle tourne, de plus en plus tordue vers les nuages
     */
    private void layer(String image, float cx, float cy, float u, float v, float span, float grow, float dive, float slide, boolean whirl) {
        out.decor(image);
        final float scale = span / h / ((1 + grow * exit.near) * (float) Math.pow(zoom, dive));
        final float dx = (w / 2 - cx) * slide, dy = (h / 2 - cy) * slide;
        final int rings = 30;
        for (int k = 0; k < rings; k++) {
            for (int j = 0; j < SIDES; j++) {
                for (int c = 0; c < 4; c++) {
                    final float m = (k + (c < 2 ? 0 : 1)) / (float) rings, a = (c == 0 || c == 3 ? j : j + 1) * Mth.TWO_PI / SIDES, r = m * FULL * mouth;
                    final float x = r * Mth.cos(a), y = r * Mth.sin(a);
                    final float b = whirl ? a - 0.1f * t - 0.9f * Math.min(1, 8 * m * m) : a, q = whirl ? r : 0;
                    final float down = v + (whirl ? q * Mth.sin(b) : y + dy) * scale;
                    // le sol du monde normal ne doit pas se repeter dans le ciel
                    out.point(cx + x, cy + y, u + (whirl ? q * Mth.cos(b) : x + dx) * scale, home ? Mth.clamp(down, 0.002f, 0.998f) : down, 0xFFFFFF, 1);
                }
            }
        }
    }

    /** Ce qui cache le monde : noir derriere la paroi, volutes sombres devant le bord. */
    private void shade() {
        out.color();
        wall(0, 0, 0, 0, false);
        out.shade(SMOKE);
        wall(1, 0.07f, 0.022f, 0.33f, true);
        out.shade(SMOKE);
        wall(2, 0.13f, 0.035f, 0.47f, true);
    }

    private void wall(int turns, float twist, float spin, float speed, boolean smoke) {
        final float step = (END - START) / RINGS;
        for (int k = 0; k < RINGS; k++) {
            for (int j = 0; j < SIDES; j++) {
                for (int c = 0; c < 4; c++) {
                    final float l = START + (k + (c < 2 ? 0 : 1)) * step, a = (c == 0 || c == 3 ? j : j + 1) * Mth.TWO_PI / SIDES, r = radius(l);
                    final float along = 1.7f * ((float) Math.exp(0.6f * l) - 1) + t * speed, thick = thick(l, a);
                    // les volutes vont un peu plus loin que la paroi
                    final float power = smoke ? (float) Math.sqrt(thick) : smooth(thick * 1.15f);
                    final int grey = (int) (255 * power);
                    out.point(middleX(l) + r * Mth.cos(a), middleY(l) + r * Mth.sin(a), turns * (a / Mth.TWO_PI + twist * l - spin * t),
                            turns * along / Mth.TWO_PI * 1.25f, smoke ? grey << 16 | grey << 8 | grey : 0, smoke ? 1 : power);
                }
            }
        }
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
