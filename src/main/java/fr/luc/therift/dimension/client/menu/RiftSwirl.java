package fr.luc.therift.dimension.client.menu;

import com.mojang.blaze3d.platform.NativeImage;
import fr.luc.therift.TheRift;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Faille de l'ecran titre, en gros pixels : meme fuseau que les vraies failles ({@code RiftShape}), dedans une spirale qui tourne. Une petite
 * image recalculee vingt fois par seconde ; la grande faille en fait environ 9 000 pixels.
 */
final class RiftSwirl {
    private static final int BORDER = 0xFFECFF;
    final int width, height;
    private final ResourceLocation id;
    private final int[] palette;
    /** Pour chaque pixel : 0 dehors, 1 dedans, 2 pres du bord, 3 bord. */
    private final byte[] zone;
    private final float[] turn, wind, near, cos, sin;
    /** Bords gauche et droit de chaque ligne, depuis l'axe. */
    final float[] left, right;
    private DynamicTexture texture;
    private long drawn = Long.MIN_VALUE;

    RiftSwirl(String name, int wide, int height, int seed, int... palette) {
        this.id = TheRift.id("dynamic/title_" + name);
        this.width = wide * 3 / 2 / 2 * 2;
        this.height = height;
        this.palette = palette;
        left = new float[height];
        right = new float[height];
        double drift = 0;
        for (int y = 0; y < height; y++) {
            final double v = (y + 0.5) / height * 2 - 1, noise = hash(y, seed) - 0.5;
            drift = drift * 0.8 + noise * 0.09;
            final double half = profile(-v) * (1 + drift + noise * 0.03) * wide / 2, center = Math.sin(v * 2.1 + seed) * wide * 0.05;
            left[y] = (float) (center - half);
            right[y] = (float) (center + half);
        }
        final int n = width * height;
        zone = new byte[n];
        turn = new float[n];
        wind = new float[n];
        near = new float[n];
        cos = new float[n];
        sin = new float[n];
        for (int y = 0; y < height; y++) {
            for (int i = 0; i < width; i++) {
                final int x = i - width / 2, k = y * width + i;
                if (!inside(x, y)) {
                    continue;
                }
                zone[k] = (byte) (ring(x, y, 1) ? 3 : ring(x, y, 3) ? 2 : 1);
                final double u = x / (wide / 2.0), v = (y - height / 2.0) / (height / 2.0), r = Math.hypot(u * 1.15, v), a = Math.atan2(v, u);
                turn[k] = (float) (a * 2 + Math.log(r + 0.05) * 6.5 + noise(x / 9.0, y / 9.0) * 2.4);
                wind[k] = (float) r;
                near[k] = (float) (Math.pow(Math.max(0, 1 - r), 4) * 1.5);
                cos[k] = (float) Math.cos(a);
                sin[k] = (float) Math.sin(a);
            }
        }
    }

    private boolean inside(int x, int y) {
        return y >= 0 && y < height && x >= left[y] && x <= right[y];
    }

    private boolean ring(int x, int y, int d) {
        return !inside(x - d, y) || !inside(x + d, y) || !inside(x, y - d) || !inside(x, y + d);
    }

    /** Image a cet instant (secondes). */
    ResourceLocation at(double seconds) {
        final long step = (long) (seconds * 20);
        if (texture == null) {
            texture = new DynamicTexture(width, height, true);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            drawn = Long.MIN_VALUE;
        }
        if (step != drawn) {
            drawn = step;
            paint(texture.getPixels(), step / 20.0);
            texture.upload();
        }
        return id;
    }

    void paint(NativeImage image, double t) {
        for (int k = 0; k < zone.length; k++) {
            int rgb = 0;
            if (zone[k] == 3) {
                rgb = BORDER;
            } else if (zone[k] != 0) {
                final double r = wind[k], spiral = Math.sin(turn[k] + t * 1.3) * 0.5 + 0.5;
                final double cloud = clouds(cos[k] * 1.9 + r * 4 + 20, sin[k] * 1.9 + r * 7 + t * 0.35);
                double light = clamp(0.02 + spiral * 0.42 + cloud * 0.42 + near[k] * (1 + 0.08 * Math.sin(t * 1.7)));
                light = Math.round(light * 7) / 7.0;
                rgb = light < 0.33 ? mix(palette[0], palette[1], light / 0.33)
                        : light < 0.72 ? mix(palette[1], palette[2], (light - 0.33) / 0.39) : mix(palette[2], palette[3], (light - 0.72) / 0.28);
                if (zone[k] == 2) {
                    rgb = mix(rgb, 0xFFAAFF, 0.55);
                }
            }
            image.setPixelRGBA(k % width, k / width, zone[k] == 0 ? 0 : 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255);
        }
    }

    private static double profile(double v) {
        return Math.pow(Math.max(0, Math.sin(Math.PI * Math.pow(clamp((v + 1) / 2), 0.85))), 1.3);
    }

    private static double clamp(double v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }

    private static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            final int c = a >> shift & 255;
            out |= (int) (c + ((b >> shift & 255) - c) * t) << shift;
        }
        return out;
    }

    static double hash(int x, int y) {
        int h = (x * 374761393 + y * 668265263) * 1274126177;
        h ^= h >>> 15;
        return (h & 0xFFFFFFFFL) / 4294967296.0;
    }

    private static double noise(double x, double y) {
        final int i = (int) Math.floor(x), j = (int) Math.floor(y);
        double u = x - i, v = y - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return (hash(i, j) * (1 - u) + hash(i + 1, j) * u) * (1 - v) + (hash(i, j + 1) * (1 - u) + hash(i + 1, j + 1) * u) * v;
    }

    private static double clouds(double x, double y) {
        return noise(x, y) * 0.5 + noise(x * 2.1 + 9, y * 2.1) * 0.28 + noise(x * 4.3, y * 4.3 + 4) * 0.15 + noise(x * 9, y * 9 + 7) * 0.07;
    }
}
