package fr.luc.therift.dimension.client;
import net.minecraft.util.Mth;
class OldTunnel {
    private static final int RINGS = 48;
    private static final int SEGMENTS = 96;
    private static final float NEAR = 1.0f;
    private static final float STEP = 0.16f;
    /** Anneaux traverses par seconde. */
    private static final float SPEED = 6.0f;
    /** Eclairs : un creneau toutes les 1,8 s, dont une partie seulement s'allume ; chaque eclair dure 0,3 s. */
    private static final float BOLT_SLOT = 1.8f;
    private static final float BOLT_TIME = 0.3f;
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIN = new float[SEGMENTS + 1];

    static {
        for (int j = 0; j <= SEGMENTS; j++) {
            final float a = j * Mth.TWO_PI / SEGMENTS;
            COS[j] = Mth.cos(a);
            SIN[j] = Mth.sin(a);
        }
    }

    /**
     * Tunnel de nuages en perspective (d'apres la video envoyee par Luc le 19 decembre 2026) : fumee bleu-gris qui
     * tourbillonne et vient vers la camera, bords sombres, nuages violets et reflets roses vers le fond, trou violet
     * au centre, eclairs de temps en temps.
     */
    static void drawTunnel(float w0, float h0, java.util.function.Consumer<float[]> buffer, float seconds, float red) {
        final int w = (int) w0; final int h = (int) h0; final Object m = null;
        final float cx = w / 2f;
        final float cy = h / 2f;
        final float reach = (float) Math.hypot(w, h) / 2f * 1.15f;
        // Le fond du tunnel se deplace lentement : il serpente.
        final float ox = Mth.sin(seconds * 0.7f) * w * 0.07f;
        final float oy = Mth.cos(seconds * 0.5f) * h * 0.05f;
        final float travel = seconds * SPEED;
        final int first = Mth.floor(travel);
        final float frac = travel - first;

        final float[] px = new float[(SEGMENTS + 1) * 2];
        final float[] py = new float[(SEGMENTS + 1) * 2];
        final int[] col = new int[(SEGMENTS + 1) * 2];
        ring(0, first, frac, seconds, red, cx, cy, ox, oy, reach, px, py, col, 0);
        for (int k = 0; k < RINGS; k++) {
            final int a = (k & 1) * (SEGMENTS + 1);
            final int b = ((k + 1) & 1) * (SEGMENTS + 1);
            ring(k + 1, first, frac, seconds, red, cx, cy, ox, oy, reach, px, py, col, b);
            for (int j = 0; j < SEGMENTS; j++) {
                vertex(buffer, m, px[a + j], py[a + j], col[a + j]);
                vertex(buffer, m, px[b + j], py[b + j], col[b + j]);
                vertex(buffer, m, px[a + j + 1], py[a + j + 1], col[a + j + 1]);
                vertex(buffer, m, px[a + j + 1], py[a + j + 1], col[a + j + 1]);
                vertex(buffer, m, px[b + j], py[b + j], col[b + j]);
                vertex(buffer, m, px[b + j + 1], py[b + j + 1], col[b + j + 1]);
            }
        }
        // Fond : le trou violet, qui reprend les couleurs du dernier anneau.
        final int last = (RINGS & 1) * (SEGMENTS + 1);
        final int hole = 0xFF000000 | mix(0x281E5F, 0x50060C, red);
        for (int j = 0; j < SEGMENTS; j++) {
            vertex(buffer, m, cx + ox, cy + oy, hole);
            vertex(buffer, m, px[last + j], py[last + j], col[last + j]);
            vertex(buffer, m, px[last + j + 1], py[last + j + 1], col[last + j + 1]);
        }
        // Eclair du creneau en cours, s'il y en a un.
        final int slot = Mth.floor(seconds / BOLT_SLOT);
        final float boltAge = seconds - slot * BOLT_SLOT - hash(slot, 1) * (BOLT_SLOT - BOLT_TIME);
        float boltFlash = 0f;
        if (slot > 0 && hash(slot, 0) < 0.6f && boltAge >= 0f && boltAge < BOLT_TIME) {
            // Scintille : deux ou trois battements pendant sa courte vie.
            final float life = 1f - boltAge / BOLT_TIME;
            final float flicker = 0.55f + 0.45f * Mth.sin(boltAge * 90f);
            boltFlash = life * flicker;
            bolt(buffer, m, slot, cx + ox * 0.3f, cy + oy * 0.3f, reach, boltFlash, red);
        }
        if (boltFlash > 0f) {
            // L'eclair eclaire tout le tunnel un instant.
            final int alpha = (int) (70 * boltFlash);
            { final int f = (alpha << 24) | mix(0xC8D8FF, 0xFFB0A0, red); vertex(buffer,m,0,0,f);vertex(buffer,m,w,0,f);vertex(buffer,m,w,h,f);vertex(buffer,m,0,0,f);vertex(buffer,m,w,h,f);vertex(buffer,m,0,h,f); }
        }
    }

    /** Points et couleurs de l'anneau {@code k} (0 = le plus proche), ecrits a partir de {@code offset}. */
    private static void ring(int k, int first, float frac, float seconds, float red, float cx, float cy, float ox, float oy,
                             float reach, float[] px, float[] py, int[] col, int offset) {
        final float z = NEAR + (k - frac) * STEP;
        final float radius = reach * NEAR / z;
        final float depth = Mth.clamp((k - frac) / RINGS, 0f, 1f);
        final float bend = depth * depth;
        final float centerX = cx + ox * bend;
        final float centerY = cy + oy * bend;
        // Position le long du tunnel : les nuages restent attaches a l'anneau qui avance.
        final float along = first + k;
        // Vers le fond : nuages violets ; tout au fond : le trou ; au bord de l'ecran : l'ombre.
        final float violetMix = smooth((depth - 0.3f) / 0.5f) * 0.85f;
        final float pinkZone = violetMix * Mth.clamp((1f - depth) * 3f, 0f, 1f);
        final float holeMix = Mth.clamp((depth - 0.8f) / 0.2f, 0f, 1f);
        final float vignette = 0.25f + 0.75f * Mth.clamp(depth / 0.22f, 0f, 1f);
        for (int j = 0; j <= SEGMENTS; j++) {
            final float theta = j * Mth.TWO_PI / SEGMENTS;
            // Le tourbillon : l'angle tourne avec le temps et le long du tunnel, puis il est deforme par un bruit.
            final float swirl = theta - 0.06f * along + 0.25f * seconds;
            final float bent = swirl + 0.45f * cloud(swirl + 3.1f, along * 0.7f + 5f, seconds);
            final float a = cloud(bent, along, seconds) * 0.6f + cloud(2f * bent + 0.4f, along * 2.1f + 3f, seconds) * 0.4f;
            final float b = cloud(bent + 1.7f, along * 1.3f + 11f, seconds);
            final float density = smooth(0.5f + 0.75f * (a * 0.8f + b * 0.35f));
            // Fumee : bleu nuit -> bleu-gris -> presque blanc sur les crêtes.
            float r = Mth.lerp(density, 8f, 105f);
            float g = Mth.lerp(density, 12f, 126f);
            float bl = Mth.lerp(density, 24f, 155f);
            final float crest = (float) Math.pow(Mth.clamp((density - 0.72f) / 0.28f, 0f, 1f), 1.5);
            r = Mth.lerp(crest, r, 175f);
            g = Mth.lerp(crest, g, 190f);
            bl = Mth.lerp(crest, bl, 215f);
            final float shade = 0.45f + 0.75f * density;
            r = Mth.lerp(violetMix, r, 92f * shade);
            g = Mth.lerp(violetMix, g, 78f * shade);
            bl = Mth.lerp(violetMix, bl, Math.min(255f, 205f * shade));
            final float pink = Mth.clamp((b - 0.45f) / 0.4f, 0f, 1f) * pinkZone * 0.7f;
            r = Mth.lerp(pink, r, 200f);
            g = Mth.lerp(pink, g, 110f);
            bl = Mth.lerp(pink, bl, 205f);
            final float holeHere = holeMix * (0.55f + 0.45f * (1f - density));
            r = Mth.lerp(holeHere, r, 40f) * vignette;
            g = Mth.lerp(holeHere, g, 30f) * vignette;
            bl = Mth.lerp(holeHere, bl, 95f) * vignette;
            if (red > 0f) {
                // La fumee garde son relief, sa couleur passe au rouge sang.
                final float light = Math.max(r, Math.max(g, bl));
                r = Mth.lerp(red, r, Math.min(255f, light * 1.15f));
                g = Mth.lerp(red, g, light * light / 255f * 0.42f);
                bl = Mth.lerp(red, bl, light * light / 255f * 0.38f);
            }
            px[offset + j] = centerX + COS[j] * radius;
            py[offset + j] = centerY + SIN[j] * radius;
            col[offset + j] = 0xFF000000 | (channel(r) << 16) | (channel(g) << 8) | channel(bl);
        }
    }

    /**
     * Bruit de nuage entre -1 et 1 : somme de sinus dont les frequences en angle sont entieres (le tour se referme
     * sans couture), qui derivent le long du tunnel et avec le temps.
     */
    private static float cloud(float theta, float along, float t) {
        final float s = 0.50f * Mth.sin(2f * theta + 0.21f * along + 0.9f * t + 0.3f)
                + 0.35f * Mth.sin(3f * theta - 0.33f * along + 1.7f)
                + 0.30f * Mth.sin(5f * theta + 0.47f * along - 0.6f * t + 4.1f)
                + 0.18f * Mth.sin(7f * theta - 0.71f * along + 0.8f * t + 2.2f)
                + 0.12f * Mth.sin(11f * theta + 1.13f * along + 5.3f)
                + 0.08f * Mth.sin(17f * theta - 1.57f * along + 1.1f * t);
        return s / 1.53f;
    }

    /** Eclair en zigzag qui part du fond vers le bord de l'ecran, avec un halo. */
    private static void bolt(java.util.function.Consumer<float[]> buffer, Object m, int slot, float cx, float cy, float reach,
                             float intensity, float red) {
        final java.util.Random random = new java.util.Random(slot * 0x9E3779B97F4A7C15L);
        final float angle = random.nextFloat() * Mth.TWO_PI;
        float x = cx + Mth.cos(angle) * reach * 0.12f;
        float y = cy + Mth.sin(angle) * reach * 0.12f;
        final int pieces = 9;
        final float length = reach * (0.45f + random.nextFloat() * 0.35f) / pieces;
        final int core = ((int) (255 * intensity) << 24) | 0xEEF4FF;
        final int glow = ((int) (70 * intensity) << 24) | mix(0xA9C4FF, 0xFF6048, red);
        float heading = angle;
        for (int i = 0; i < pieces; i++) {
            heading += (random.nextFloat() - 0.5f) * 1.1f;
            final float nx = x + Mth.cos(heading) * length;
            final float ny = y + Mth.sin(heading) * length;
            final float thin = 1f - i / (float) pieces;
            line(buffer, m, x, y, nx, ny, 7f * thin + 2f, glow);
            line(buffer, m, x, y, nx, ny, 1.6f * thin + 0.6f, core);
            x = nx;
            y = ny;
        }
    }

    private static void line(java.util.function.Consumer<float[]> buffer, Object m, float x0, float y0, float x1, float y1, float width,
                             int argb) {
        final float dx = x1 - x0;
        final float dy = y1 - y0;
        final float len = Math.max(0.001f, Mth.sqrt(dx * dx + dy * dy));
        final float nx = -dy / len * width / 2f;
        final float ny = dx / len * width / 2f;
        vertex(buffer, m, x0 + nx, y0 + ny, argb);
        vertex(buffer, m, x0 - nx, y0 - ny, argb);
        vertex(buffer, m, x1 + nx, y1 + ny, argb);
        vertex(buffer, m, x1 + nx, y1 + ny, argb);
        vertex(buffer, m, x0 - nx, y0 - ny, argb);
        vertex(buffer, m, x1 - nx, y1 - ny, argb);
    }

    /** Nombre pseudo-aleatoire stable entre 0 et 1 pour un creneau d'eclair. */
    private static float hash(int slot, int salt) {
        int x = slot * 0x27D4EB2D + salt * 0x165667B1;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        return (x & 0xFFFFFF) / (float) 0x1000000;
    }

    private static int mix(int a, int b, float t) {
        return (channel(Mth.lerp(t, a >> 16 & 0xFF, b >> 16 & 0xFF)) << 16) | (channel(Mth.lerp(t, a >> 8 & 0xFF, b >> 8 & 0xFF)) << 8)
                | channel(Mth.lerp(t, a & 0xFF, b & 0xFF));
    }

    private static float smooth(float v) {
        final float c = Mth.clamp(v, 0f, 1f);
        return c * c * (3f - 2f * c);
    }

    private static int channel(float v) {
        return Mth.clamp((int) v, 0, 255);
    }

    private static void vertex(java.util.function.Consumer<float[]> buffer, Object m, float x, float y, int argb) {
        buffer.accept(new float[]{x, y, (argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, argb >>> 24});
    }

}
