package team.useless.therift.dimension.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Large volumetric fire (the team, 28 December 2026): twenty shapes of small cubes, read from the slices of {@code blockbench/temple/foyer/hearth_fire.bbmodel}
 * (nave) and {@code autel/altar_fire.bbmodel} (summit), uploaded to the graphics card once, then drawn as they are. The shape is fixed in the world: you can
 * walk around it or look at it from above.
 */
final class FireVolume {
    static final FireVolume HEARTH = new FireVolume("hearth_fire", 40, 56, 4, 0, 150, 190, 228, 255);
    static final FireVolume ALTAR = new FireVolume("altar_fire", 32, 96, 8, 0, 205, 225, 242, 255);
    /** Slices per row of the image. */
    private static final int COLUMNS = 8, FRAMES = 20;

    private final String name;
    /** Sides and height of a shape, in cubes; cubes per block. */
    private final int side, tall, perBlock;
    /** Opacity by heat, from the red edge to the white core. */
    private final int[] alpha;
    private final VertexBuffer[] shapes = new VertexBuffer[FRAMES];
    private final CompletableFuture<?>[] pending = new CompletableFuture<?>[FRAMES];

    private FireVolume(String name, int side, int tall, int perBlock, int... alpha) {
        this.name = name;
        this.side = side;
        this.tall = tall;
        this.perBlock = perBlock;
        this.alpha = alpha;
    }

    /** @param time in ticks; a frame lasts two ticks */
    void draw(Matrix4f pose, float time) {
        final int frame = Math.floorMod((int) (time / 2), FRAMES);
        for (int i = 0; i < FRAMES; i++) {
            load(i);
        }
        VertexBuffer shape = shapes[frame];
        for (int k = 1; shape == null && k < FRAMES; k++) {
            // not all ready yet: the nearest earlier one
            shape = shapes[Math.floorMod(frame - k, FRAMES)];
        }
        if (shape == null) {
            return;
        }
        // from the core to the edge, with depth: the edge lets you see what is hotter behind it
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        shape.bind();
        shape.drawWithShader(pose, RenderSystem.getProjectionMatrix(), GameRenderer.getPositionColorShader());
        VertexBuffer.unbind();
    }

    private void load(int i) {
        if (pending[i] != null) {
            return;
        }
        pending[i] = CompletableFuture.supplyAsync(() -> read(i), Util.backgroundExecutor()).thenAcceptAsync(heat -> {
            try (ByteBufferBuilder memory = new ByteBufferBuilder(1 << 20)) {
                final MeshData mesh = mesh(heat, memory);
                if (mesh != null) {
                    final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                    buffer.bind();
                    buffer.upload(mesh);
                    VertexBuffer.unbind();
                    shapes[i] = buffer;
                }
            }
        }, Minecraft.getInstance()).exceptionally(e -> {
            TheRift.LOGGER.warn("Grand feu du temple, image {} {} illisible", name, i, e);
            return null;
        });
    }

    /** Colours of the image, slice by slice; 0: nothing. */
    private int[] read(int i) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(TheRift.id("textures/effect/" + name + "_" + i + ".png")); NativeImage image = NativeImage.read(in)) {
            final int[] out = new int[side * side * tall];
            for (int y = 0; y < tall; y++) {
                for (int z = 0; z < side; z++) {
                    for (int x = 0; x < side; x++) {
                        final int abgr = image.getPixelRGBA(y % COLUMNS * side + x, y / COLUMNS * side + z);
                        out[(y * side + z) * side + x] = (abgr >>> 24) < 128 ? 0 : abgr;
                    }
                }
            }
            return out;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Heat of a colour, from 1 (red) to 4 (white), judged by its green. */
    private static int heat(int abgr) {
        final int green = abgr >> 8 & 255;
        return abgr == 0 ? 0 : green > 220 ? 4 : green > 155 ? 3 : green > 85 ? 2 : 1;
    }

    private int at(int[] v, int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= side || y >= tall || z >= side ? 0 : heat(v[(y * side + z) * side + x]);
    }

    private MeshData mesh(int[] v, ByteBufferBuilder memory) {
        final BufferBuilder b = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int level = 4; level > 0; level--) {
            for (int y = 0; y < tall; y++) {
                for (int z = 0; z < side; z++) {
                    for (int x = 0; x < side; x++) {
                        if (at(v, x, y, z) != level) {
                            continue;
                        }
                        final int c = v[(y * side + z) * side + x];
                        final float cube = 1f / perBlock, x0 = (x - side / 2) * cube, y0 = y * cube, z0 = (z - side / 2) * cube, x1 = x0 + cube, y1 = y0 + cube, z1 = z0 + cube;
                        // a face only where it is cooler next to it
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

    private void quad(BufferBuilder b, int abgr, int level, float light, float... p) {
        final int red = (int) ((abgr & 255) * light), green = (int) ((abgr >> 8 & 255) * light), blue = (int) ((abgr >> 16 & 255) * light);
        for (int i = 0; i < 12; i += 3) {
            b.addVertex(p[i], p[i + 1], p[i + 2]).setColor(red, green, blue, alpha[level]);
        }
    }
}
