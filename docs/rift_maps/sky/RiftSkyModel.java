package fr.luc.therift.dimension.client;

/**
 * Couleurs du ciel de The Rift, calculees par direction (vecteur unitaire, y en haut) et par temps (secondes). Sans
 * classe de Minecraft : {@link RiftSky} echantillonne ces fonctions aux sommets de ses maillages, et un apercu hors du
 * jeu peut les echantillonner par pixel.
 * <ul>
 * <li>{@link #sky} : voute (violet, lueur rose a l'horizon), nebuleuse qui tourne et se deforme, bande lumineuse,
 * eclair de la phase sombre ;</li>
 * <li>{@link #clouds} : mer de nuages sous les iles (projetee sur un plan, d'ou la parallaxe) et voiles hauts qui
 * derivent dans l'autre sens ;</li>
 * <li>{@link #vortex} : la faille du ciel, spirale a trois bras qui tourne, plus vive pendant la phase sombre.</li>
 * </ul>
 */
public final class RiftSkyModel {
    /** Centre de la faille du ciel (direction), et rayon angulaire. */
    public static final float[] VORTEX_CENTER = normalize(0.38f, 0.82f, -0.42f);
    public static final float VORTEX_RADIUS = 0.5f;
    private static final float[] VORTEX_U, VORTEX_V;
    /** Normale du grand cercle de la bande lumineuse. */
    private static final float[] BAND = normalize(0.55f, 0.35f, 0.76f);

    static {
        final float[] c = VORTEX_CENTER;
        VORTEX_U = normalize(c[2], 0f, -c[0]);
        VORTEX_V = cross(c, VORTEX_U);
    }

    private RiftSkyModel() {
    }

    // --- Outils ---

    public static float[] normalize(float x, float y, float z) {
        final float l = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / l, y / l, z / l};
    }

    private static float[] cross(float[] a, float[] b) {
        return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    public static float[] vortexU() {
        return VORTEX_U;
    }

    public static float[] vortexV() {
        return VORTEX_V;
    }

    private static float hash3(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xffffff) / (float) 0x1000000;
    }

    private static float fade(float t) {
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    /** Bruit de valeurs 3D lisse, 0..1. */
    public static float noise(float x, float y, float z) {
        final int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        final float u = fade(x - xi), v = fade(y - yi), w = fade(z - zi);
        final float x00 = lerp(u, hash3(xi, yi, zi), hash3(xi + 1, yi, zi));
        final float x10 = lerp(u, hash3(xi, yi + 1, zi), hash3(xi + 1, yi + 1, zi));
        final float x01 = lerp(u, hash3(xi, yi, zi + 1), hash3(xi + 1, yi, zi + 1));
        final float x11 = lerp(u, hash3(xi, yi + 1, zi + 1), hash3(xi + 1, yi + 1, zi + 1));
        return lerp(w, lerp(v, x00, x10), lerp(v, x01, x11));
    }

    public static float fbm(float x, float y, float z, int octaves) {
        float sum = 0f, amp = 0.5f, norm = 0f;
        for (int o = 0; o < octaves; o++) {
            sum += amp * noise(x, y, z);
            norm += amp;
            x = x * 2.03f + 17.1f;
            y = y * 2.03f + 5.3f;
            z = z * 2.03f + 31.7f;
            amp *= 0.5f;
        }
        return sum / norm;
    }

    public static float smoothstep(float a, float b, float x) {
        final float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
        return t * t * (3f - 2f * t);
    }

    // --- Voute et nebuleuse ---

    /**
     * Couleur de la voute dans la direction (x, y, z), en 0..1 dans out. glow : 1 au calme, 0,5 au plus noir de la
     * phase sombre ; flash : eclair (0 a 1).
     */
    public static void sky(float x, float y, float z, float t, float glow, float flash, float[] out) {
        float r, g, b;
        if (y >= 0f) {
            final float k = (float) Math.pow(y, 0.55);
            r = lerp(k, 0.50f, 0.10f);
            g = lerp(k, 0.24f, 0.04f);
            b = lerp(k, 0.60f, 0.24f);
        } else {
            final float k = (float) Math.pow(-y, 0.5);
            r = lerp(k, 0.50f, 0.05f);
            g = lerp(k, 0.24f, 0.02f);
            b = lerp(k, 0.60f, 0.12f);
        }
        // Lueur rose qui respire a l'horizon
        final float horizon = (float) Math.exp(-y * y * 28f) * (0.75f + 0.25f * (float) Math.sin(t * 0.35f));
        r += 0.22f * horizon;
        g += 0.06f * horizon;
        b += 0.14f * horizon;

        // Nebuleuse : la voute tourne autour de l'axe vertical (une rotation en ~10 min) et le bruit derive
        final float a = t * 0.0105f;
        final float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        final float px = x * ca - z * sa, pz = x * sa + z * ca, py = y;
        final float drift = t * 0.02f;
        final float wx = fbm(px * 1.4f + drift, py * 1.4f, pz * 1.4f, 3);
        final float wz = fbm(px * 1.4f, py * 1.4f + 7.3f, pz * 1.4f - drift, 3);
        final float n = fbm(px * 2.6f + wx * 1.6f, py * 2.6f + drift * 0.5f, pz * 2.6f + wz * 1.6f, 5);
        final float tint = fbm(px * 1.1f + 40f, py * 1.1f, pz * 1.1f + drift * 0.7f, 2);
        final float bandD = px * BAND[0] + py * BAND[1] + pz * BAND[2];
        final float band = (float) Math.exp(-bandD * bandD / 0.05f);
        final float above = smoothstep(-0.55f, -0.05f, y);
        final float cloud = smoothstep(0.42f, 0.78f, n + band * 0.12f) * above;
        final float wisps = smoothstep(0.55f, 0.9f, n) * above;
        // Magenta <-> cyan selon une deuxieme nappe de bruit
        final float m = smoothstep(0.35f, 0.65f, tint);
        final float nr = lerp(m, 0.95f, 0.30f), ng = lerp(m, 0.30f, 0.62f), nb = lerp(m, 0.85f, 1.0f);
        final float neb = 0.42f * cloud + 0.35f * wisps + 0.18f * band * above;
        r += nr * neb;
        g += ng * neb;
        b += nb * neb;
        // Sombres filaments de poussiere qui decoupent la nebuleuse
        final float dust = smoothstep(0.5f, 0.7f, fbm(px * 4.5f - drift, py * 4.5f, pz * 4.5f + 3f, 3)) * cloud;
        final float dk = 1f - 0.45f * dust;

        final float k = glow * dk;
        r = r * k + flash * 0.30f;
        g = g * k + flash * 0.22f;
        b = b * k + flash * 0.45f;
        out[0] = Math.min(1f, r);
        out[1] = Math.min(1f, g);
        out[2] = Math.min(1f, b);
    }

    // --- Nuages ---

    /**
     * Nuages dans la direction (x, y, z) : couleur et opacite (rgba, 0..1). En dessous de l'horizon, une mer de nuages
     * projetee sur un plan (le vent la fait defiler, plus vite pres de soi) ; au-dessus, de fins voiles hauts.
     */
    public static void clouds(float x, float y, float z, float t, float glow, float flash, float[] out) {
        float alpha = 0f, r = 0f, g = 0f, b = 0f;
        if (y < -0.02f) {
            final float d = 1f / -y;
            final float qx = x * d * 0.9f + t * 0.055f, qz = z * d * 0.9f + t * 0.02f;
            final float n = fbm(qx, t * 0.01f, qz, 5);
            final float cover = smoothstep(0.38f, 0.66f, n);
            final float horizonFade = smoothstep(0.02f, 0.14f, -y);
            alpha = cover * horizonFade * 0.92f;
            // Dessus eclaire par la voute, creux plus sombres et violets
            final float light = smoothstep(0.4f, 0.85f, n);
            r = lerp(light, 0.30f, 0.66f);
            g = lerp(light, 0.20f, 0.52f);
            b = lerp(light, 0.45f, 0.80f);
        } else if (y > 0.04f) {
            final float d = 1f / y;
            final float qx = x * d * 0.5f - t * 0.03f, qz = z * d * 0.5f + t * 0.012f;
            final float n = fbm(qx * 1.7f, 3.1f + t * 0.008f, qz * 0.8f, 4);
            final float cover = smoothstep(0.52f, 0.78f, n);
            final float horizonFade = smoothstep(0.04f, 0.25f, y) * (1f - smoothstep(0.75f, 0.98f, y));
            alpha = cover * horizonFade * 0.38f;
            r = 0.78f;
            g = 0.62f;
            b = 0.92f;
        }
        out[0] = Math.min(1f, r * glow + flash * 0.4f);
        out[1] = Math.min(1f, g * glow + flash * 0.3f);
        out[2] = Math.min(1f, b * glow + flash * 0.5f);
        out[3] = alpha;
    }

    // --- Faille du ciel ---

    /**
     * Faille du ciel a la distance angulaire rad (0..VORTEX_RADIUS) de son centre et a l'angle theta autour : couleur
     * et intensite (melange additif). dark : 0 au calme, 1 au plus noir de la phase sombre (la faille s'avive).
     */
    public static void vortex(float rad, float theta, float t, float dark, float[] out) {
        final float rn = rad / VORTEX_RADIUS;
        if (rn >= 1f) {
            out[0] = out[1] = out[2] = out[3] = 0f;
            return;
        }
        final float spin = t * (0.22f + 0.25f * dark);
        final float arms = 0.5f + 0.5f * (float) Math.cos(3f * (theta + spin) + (float) Math.log(rn + 0.03f) * 4.2f);
        final float sharp = (float) Math.pow(arms, 3.0);
        final float turb = fbm(rn * 6f - t * 0.3f, theta * 1.5f, t * 0.05f, 3);
        final float falloff = (1f - smoothstep(0.35f, 1f, rn));
        final float core = (float) Math.exp(-rn * rn * 60f);
        final float halo = (float) Math.exp(-rn * rn * 6f) * 0.35f;
        final float boost = 1f + 0.8f * dark;
        final float i = Math.min(1f, (sharp * (0.45f + 0.4f * turb) * falloff + halo * falloff + core) * boost);
        // Blanc rose au coeur, violet sur les bras
        final float w = Math.min(1f, core * 1.5f + 0.2f);
        out[0] = lerp(w, 0.85f, 1f);
        out[1] = lerp(w, 0.40f, 0.92f);
        out[2] = lerp(w, 1.0f, 1f);
        out[3] = i;
    }
}
