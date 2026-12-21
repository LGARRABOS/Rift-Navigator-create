package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.platform.NativeImage;
import fr.luc.therift.TheRift;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Textures du ciel de The Rift, calculees au premier rendu (pas de fichier) : bruit fractal periodique en niveaux de
 * gris, opaque (le shader POSITION_TEX_COLOR jette les pixels presque transparents : l'intensite est dans la couleur).
 * Repetees (GL_REPEAT, par defaut de {@link DynamicTexture}) et lissees.
 */
final class SkyTextures {
    static final ResourceLocation CLOUDS = TheRift.id("sky/clouds");
    static final ResourceLocation SWIRL = TheRift.id("sky/swirl");
    private static final int SIZE = 256;
    private static boolean ready;

    private SkyTextures() {
    }

    static void init() {
        if (ready) {
            return;
        }
        ready = true;
        final float[] clouds = fbm(4, 5, 11, true);
        register(CLOUDS, clouds, 0.42f, 0.80f);
        final float[] swirl = fbm(3, 5, 23, true);
        register(SWIRL, swirl, 0.30f, 0.85f);
    }

    private static void register(ResourceLocation id, float[] noise, float lo, float hi) {
        final NativeImage image = new NativeImage(NativeImage.Format.RGBA, SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float t = (noise[y * SIZE + x] - lo) / (hi - lo);
                t = t <= 0f ? 0f : t >= 1f ? 1f : t * t * (3f - 2f * t);
                final int v = Math.round(t * 255f);
                image.setPixelRGBA(x, y, 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
        final DynamicTexture texture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        texture.setFilter(true, false);
    }

    /** Bruit de valeur fractal periodique sur la texture, normalise de 0 a 1 ; deformation du domaine en option. */
    private static float[] fbm(int baseCells, int octaves, int seed, boolean warp) {
        final float[] out = new float[SIZE * SIZE];
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float u = (float) x / SIZE, v = (float) y / SIZE;
                if (warp) {
                    final float wu = layered(u, v, 2, 3, seed + 101) - 0.5f;
                    final float wv = layered(u, v, 2, 3, seed + 202) - 0.5f;
                    u += 0.18f * wu;
                    v += 0.18f * wv;
                }
                final float n = layered(u, v, baseCells, octaves, seed);
                out[y * SIZE + x] = n;
                min = Math.min(min, n);
                max = Math.max(max, n);
            }
        }
        final float range = Math.max(1.0e-6f, max - min);
        for (int i = 0; i < out.length; i++) {
            out[i] = (out[i] - min) / range;
        }
        return out;
    }

    private static float layered(float u, float v, int baseCells, int octaves, int seed) {
        float sum = 0f, amp = 1f, total = 0f;
        int cells = baseCells;
        for (int o = 0; o < octaves; o++) {
            sum += amp * value(u, v, cells, seed + o * 17);
            total += amp;
            amp *= 0.5f;
            cells *= 2;
        }
        return sum / total;
    }

    /** Bruit de valeur periodique de periode 1 sur une grille de {@code cells} cases. */
    private static float value(float u, float v, int cells, int seed) {
        final float x = u * cells, y = v * cells;
        final int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        final float fx = x - x0, fy = y - y0;
        final float sx = fx * fx * (3f - 2f * fx), sy = fy * fy * (3f - 2f * fy);
        final float a = cell(x0, y0, cells, seed), b = cell(x0 + 1, y0, cells, seed);
        final float c = cell(x0, y0 + 1, cells, seed), d = cell(x0 + 1, y0 + 1, cells, seed);
        return a + (b - a) * sx + (c - a) * sy + (a - b - c + d) * sx * sy;
    }

    private static float cell(int x, int y, int cells, int seed) {
        return RiftSky.hash(Math.floorMod(x, cells) * 7919 + Math.floorMod(y, cells), seed);
    }
}
