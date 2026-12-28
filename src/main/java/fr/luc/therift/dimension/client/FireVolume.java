package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Grand feu en volume (Luc, 28 decembre 2026) : vingt formes de petits cubes d'un quart de bloc, lues dans les tranches de
 * {@code blockbench/temple/foyer/hearth_fire.bbmodel}, montees une seule fois sur la carte graphique puis dessinees telles quelles. La forme est
 * fixe dans le monde : on peut en faire le tour ou la regarder d'en haut.
 */
final class FireVolume {
    /** Cotes et hauteur d'une forme, tranches par ligne de l'image. */
    private static final int N = 40, H = 56, COLUMNS = 8, FRAMES = 20;
    /** Opacite par chaleur, du bord rouge au coeur blanc. */
    private static final int[] ALPHA = {0, 150, 190, 228, 255};
    private static final VertexBuffer[] SHAPES = new VertexBuffer[FRAMES];
    private static final CompletableFuture<?>[] PENDING = new CompletableFuture<?>[FRAMES];

    private FireVolume() {
    }

    /** @param time en ticks ; une image dure deux ticks */
    static void draw(Matrix4f pose, float time) {
        final int frame = Math.floorMod((int) (time / 2), FRAMES);
        for (int i = 0; i < FRAMES; i++) {
            load(i);
        }
        VertexBuffer shape = SHAPES[frame];
        for (int k = 1; shape == null && k < FRAMES; k++) {
            // pas encore toutes pretes : la plus proche d'avant
            shape = SHAPES[Math.floorMod(frame - k, FRAMES)];
        }
        if (shape == null) {
            return;
        }
        // du coeur vers le bord, avec profondeur : le bord laisse voir ce qui est plus chaud derriere lui
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        shape.bind();
        shape.drawWithShader(pose, RenderSystem.getProjectionMatrix(), GameRenderer.getPositionColorShader());
        VertexBuffer.unbind();
    }

    private static void load(int i) {
        if (PENDING[i] != null) {
            return;
        }
        PENDING[i] = CompletableFuture.supplyAsync(() -> read(i), Util.backgroundExecutor()).thenAcceptAsync(heat -> {
            try (ByteBufferBuilder memory = new ByteBufferBuilder(1 << 20)) {
                final MeshData mesh = mesh(heat, memory);
                if (mesh != null) {
                    final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                    buffer.bind();
                    buffer.upload(mesh);
                    VertexBuffer.unbind();
                    SHAPES[i] = buffer;
                }
            }
        }, Minecraft.getInstance()).exceptionally(e -> {
            TheRift.LOGGER.warn("Grand feu du temple, image {} illisible", i, e);
            return null;
        });
    }

    /** Couleurs de l'image, tranche par tranche ; 0 : rien. */
    private static int[] read(int i) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(TheRift.id("textures/effect/hearth_fire_" + i + ".png")); NativeImage image = NativeImage.read(in)) {
            final int[] out = new int[N * N * H];
            for (int y = 0; y < H; y++) {
                for (int z = 0; z < N; z++) {
                    for (int x = 0; x < N; x++) {
                        final int abgr = image.getPixelRGBA(y % COLUMNS * N + x, y / COLUMNS * N + z);
                        out[(y * N + z) * N + x] = (abgr >>> 24) < 128 ? 0 : abgr;
                    }
                }
            }
            return out;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Chaleur d'une couleur, de 1 (rouge) a 4 (blanc), d'apres son vert. */
    private static int heat(int abgr) {
        final int green = abgr >> 8 & 255;
        return abgr == 0 ? 0 : green > 220 ? 4 : green > 155 ? 3 : green > 85 ? 2 : 1;
    }

    private static int at(int[] v, int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= N || y >= H || z >= N ? 0 : heat(v[(y * N + z) * N + x]);
    }

    private static MeshData mesh(int[] v, ByteBufferBuilder memory) {
        final BufferBuilder b = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int level = 4; level > 0; level--) {
            for (int y = 0; y < H; y++) {
                for (int z = 0; z < N; z++) {
                    for (int x = 0; x < N; x++) {
                        if (at(v, x, y, z) != level) {
                            continue;
                        }
                        final int c = v[(y * N + z) * N + x];
                        final float x0 = (x - N / 2) / 4f, y0 = y / 4f, z0 = (z - N / 2) / 4f, x1 = x0 + 0.25f, y1 = y0 + 0.25f, z1 = z0 + 0.25f;
                        // une face seulement la ou il fait moins chaud a cote
                        if (at(v, x, y + 1, z) < level) {
                            quad(b, c, level, 1, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
                        }
                        if (y > 0 && at(v, x, y - 1, z) < level) {
                            quad(b, c, level, 0.86f, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
                        }
                        if (at(v, x, y, z - 1) < level) {
                            quad(b, c, level, 0.96f, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
                        }
                        if (at(v, x, y, z + 1) < level) {
                            quad(b, c, level, 0.96f, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
                        }
                        if (at(v, x - 1, y, z) < level) {
                            quad(b, c, level, 0.91f, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
                        }
                        if (at(v, x + 1, y, z) < level) {
                            quad(b, c, level, 0.91f, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
                        }
                    }
                }
            }
        }
        return b.build();
    }

    private static void quad(BufferBuilder b, int abgr, int level, float light, float... p) {
        final int red = (int) ((abgr & 255) * light), green = (int) ((abgr >> 8 & 255) * light), blue = (int) ((abgr >> 16 & 255) * light);
        for (int i = 0; i < 12; i += 3) {
            b.addVertex(p[i], p[i + 1], p[i + 2]).setColor(red, green, blue, ALPHA[level]);
        }
    }
}
