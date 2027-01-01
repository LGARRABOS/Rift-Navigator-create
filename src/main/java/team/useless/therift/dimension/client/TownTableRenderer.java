package team.useless.therift.dimension.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.town.TownContent;
import team.useless.therift.dimension.town.TownDesk;
import team.useless.therift.dimension.town.TownDeskEntity;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * The town in relief on the council table (the team, 31 December 2026): one cell = 2 x 2 blocks, uploaded once to the graphics card from {@code
 * textures/gui/town/relief_*.png} ({@code tools/village/relief.js}). The targeted quarter lights up, and a click opens it in the town screen.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class TownTableRenderer implements BlockEntityRenderer<TownDeskEntity> {
    /** Cells of the image, cut to fill the whole table; its corner in the world; height of the bottom, under the clouds. */
    private static final int W = 188, H = 110, X0 = 80, Z0 = -114, GROUND = 30, SHIP_X = 268, SHIP_Z = 1;
    /** One town block on the table, flat and in height; top of the table. */
    private static final float SIZE = 0.0128f, RISE = 0.0076f, TOP = 12.05f / 16;

    /** Relief drawn right now: heights for aiming, and its shape. */
    private static byte @Nullable [] heights;
    @Nullable
    private static VertexBuffer shape;
    @Nullable
    private static Map<String, Integer> asked;
    @Nullable
    private static String aimed;
    private static long aimedAt;

    private TownTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TownContent.DESK_ENTITY.get(), TownTableRenderer::new);
    }

    /** Quarter currently targeted on the table, or {@code null}. */
    @Nullable
    public static String aimed() {
        return Util.getMillis() - aimedAt < 1500 ? aimed : null;
    }

    @Override
    public void render(TownDeskEntity desk, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!desk.getBlockState().getValue(TownDesk.COUNCIL)) {
            return;
        }
        load(desk.levels());
        if (shape == null) {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        final Direction facing = desk.getBlockState().getValue(TownDesk.FACING);
        pose.pushPose();
        // coordinates of someone standing in front of the table: x to the right (the town's east), z towards them (the
        // south)
        pose.translate(0.5 - facing.getStepX(), TOP, 0.5 - facing.getStepZ());
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        final float glow = LightTexture.getBrightness(mc.level.dimensionType(), Math.max(LightTexture.block(light), LightTexture.sky(light) - 4)), lit = 0.5f + 0.5f * glow;
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(lit, lit, lit, 1);
        shape.bind();
        shape.drawWithShader(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose()), RenderSystem.getProjectionMatrix(), GameRenderer.getPositionColorShader());
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1, 1, 1, 1);

        final Vec3 centre = Vec3.atLowerCornerOf(desk.getBlockPos()).add(0.5 - facing.getStepX(), TOP, 0.5 - facing.getStepZ());
        final String aim = aim(mc, centre, facing, partial);
        if (aim != null) {
            aimed = aim;
            aimedAt = Util.getMillis();
        }
        final float time = (Util.getMillis() % 100000) / 1000f;
        for (Districts.District one : Districts.all()) {
            final boolean on = one.id.equals(aim), open = desk.levels().containsKey(one.id), danger = one.status().attacker() != null;
            if (on) {
                border(pose, buffers, one);
            }
            final float x = x(one.heart.getX() + 0.5), z = z(one.heart.getZ() + 0.5), size = on ? 0.2f : 0.13f;
            pose.pushPose();
            final float y = pin(one), foot = height(one.heart.getX(), one.heart.getZ());
            if (y > foot + 0.2) {
                final VertexConsumer stem = buffers.getBuffer(RenderType.lines());
                stem.addVertex(pose.last(), x, foot, z).setColor(0xFF000000 | one.color).setNormal(pose.last(), 0, 1, 0);
                stem.addVertex(pose.last(), x, y - size / 2, z).setColor(0xFF000000 | one.color).setNormal(pose.last(), 0, 1, 0);
            }
            pose.translate(x, y + (on ? 0.04 : 0), z);
            face(pose, facing, mc);
            final int rgb = danger ? Mth.sin(time * 6) > 0 ? 0xFF7A78 : one.stateColor() : open || on ? one.color : 0x9A90B4;
            sprite(pose, buffers, one, size, (danger || open || on ? 0xFF : 0xA0) << 24 | rgb);
            if (on) {
                name(mc, pose, buffers, one.name(), size / 2 + 0.05f);
            }
            pose.popPose();
        }
        if ("airship".equals(aim)) {
            pose.pushPose();
            pose.translate(x(SHIP_X), 0.67, z(SHIP_Z));
            face(pose, facing, mc);
            name(mc, pose, buffers, Component.translatable("quarter.therift.airship"), 0);
            pose.popPose();
        }
        pose.popPose();
    }

    private static float x(double world) {
        return (float) (world - X0 - W) * SIZE;
    }

    private static float z(double world) {
        return (float) (world - Z0 - H) * SIZE;
    }

    private static int high(double x, double z) {
        final int i = (int) Math.floor((x - X0) / 2), j = (int) Math.floor((z - Z0) / 2);
        return heights == null || i < 0 || j < 0 || i >= W || j >= H ? 0 : heights[j * W + i] & 255;
    }

    private static float height(double x, double z) {
        return Math.max(0, high(x, z) - GROUND) * RISE;
    }

    /** Height of the emblem: those the airship would hide rise on top of a stem. */
    private static float pin(Districts.District one) {
        return one.heart.getZ() < -30 && one.heart.getX() < 330 ? 0.69f : height(one.heart.getX(), one.heart.getZ()) + 0.2f;
    }

    /** Follows the look to an emblem, otherwise to the relief. */
    @Nullable
    private static String aim(Minecraft mc, Vec3 centre, Direction facing, float partial) {
        if (mc.player == null || mc.screen != null) {
            return null;
        }
        final float turn = facing.toYRot() * Mth.DEG_TO_RAD;
        final Vec3 eye = mc.player.getEyePosition(partial).subtract(centre).yRot(turn), look = mc.player.getViewVector(partial).yRot(turn);
        if (eye.horizontalDistance() > 6) {
            return null;
        }
        String pinned = null;
        double least = 0.09;
        for (Districts.District one : Districts.all()) {
            final Vec3 to = new Vec3(x(one.heart.getX() + 0.5), pin(one), z(one.heart.getZ() + 0.5)).subtract(eye);
            final double ahead = to.dot(look), off = Math.sqrt(Math.max(0, to.lengthSqr() - ahead * ahead));
            if (ahead > 0 && off < least) {
                least = off;
                pinned = one.id;
            }
        }
        if (pinned != null) {
            return pinned;
        }
        for (double far = 0.2; far < 5.5; far += 0.02) {
            final Vec3 at = eye.add(look.scale(far));
            final double x = at.x / SIZE + X0 + W, z = at.z / SIZE + Z0 + H;
            if (at.y > 1 || at.y > height(x, z) && at.y > 0) {
                continue;
            }
            if (high(x, z) == 0) {
                return null;
            }
            for (Districts.District one : Districts.all()) {
                if (one.inside(x, z)) {
                    return one.id;
                }
            }
            final double a = (x - SHIP_X) / 78, b = (z - SHIP_Z) / 36;
            return a * a + b * b < 1 ? "airship" : null;
        }
        return null;
    }

    private static void face(PoseStack pose, Direction facing, Minecraft mc) {
        pose.mulPose(Axis.YP.rotationDegrees(facing.toYRot()));
        pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
    }

    private static void sprite(PoseStack pose, MultiBufferSource buffers, Districts.District one, float size, int argb) {
        final VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(one.emblem()));
        final float h = size / 2;
        final float[][] corners = {{-h, -h, 0, 1}, {h, -h, 1, 1}, {h, h, 1, 0}, {-h, h, 0, 0}};
        for (float[] c : corners) {
            out.addVertex(pose.last(), c[0], c[1], 0).setColor(argb).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        }
    }

    private static void name(Minecraft mc, PoseStack pose, MultiBufferSource buffers, Component text, float up) {
        final Component title = text.copy().withStyle(style -> style.withFont(TheRift.id("title")));
        final float scale = 0.0075f, x = -mc.font.width(title) / 2f;
        pose.pushPose();
        pose.translate(0, up + 0.06, 0);
        pose.scale(scale, -scale, scale);
        mc.font.drawInBatch8xOutline(title.getVisualOrderText(), x, 0, 0xFFF4D9FF, 0xFF1A0E2C, pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void border(PoseStack pose, MultiBufferSource buffers, Districts.District one) {
        final VertexConsumer glow = buffers.getBuffer(DistrictLights.Glow.TYPE);
        for (Districts.Edge edge : one.edges) {
            final Direction out = edge.out, along = out.getClockWise();
            final double x = edge.x + 0.5 + out.getStepX() * 0.5, z = edge.z + 0.5 + out.getStepZ() * 0.5, ax = along.getStepX() * 0.5, az = along.getStepZ() * 0.5;
            final float y = height(edge.x, edge.z);
            for (int side = -1; side < 2; side += 2) {
                // from both sides
                DistrictLights.quad(pose.last().pose(), glow, x(x - ax * side), z(z - az * side), x(x + ax * side), z(z + az * side), y, y + 0.09, one.color, 0.4f, 0.05f);
            }
        }
    }

    // ------------------------------------------------------------------ assembly

    private record Relief(byte[] high, int[] rgb) {
    }

    private static void load(Map<String, Integer> levels) {
        if (levels.equals(asked)) {
            return;
        }
        final Map<String, Integer> wanted = asked = new TreeMap<>(levels);
        CompletableFuture.supplyAsync(() -> read(wanted), Util.backgroundExecutor()).thenAcceptAsync(relief -> {
            if (!wanted.equals(asked)) {
                return;
            }
            try (ByteBufferBuilder memory = new ByteBufferBuilder(1 << 22)) {
                final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                final BufferBuilder b = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                mesh(relief, b);
                buffer.bind();
                buffer.upload(b.buildOrThrow());
                VertexBuffer.unbind();
                if (shape != null) {
                    shape.close();
                }
                shape = buffer;
                heights = relief.high;
            }
        }, Minecraft.getInstance()).exceptionally(e -> {
            TheRift.LOGGER.warn("Relief de la ville illisible {}", wanted, e);
            return null;
        });
    }

    private static Relief read(Map<String, Integer> levels) {
        final Relief out = new Relief(new byte[W * H], new int[W * H]);
        lay(out, "ruin");
        levels.forEach((id, top) -> {
            for (int n = 1; n <= top; n++) {
                lay(out, id + "_" + n);
            }
        });
        return out;
    }

    private static void lay(Relief out, String name) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(TheRift.id("textures/gui/town/relief_" + name + ".png")); NativeImage image = NativeImage.read(in)) {
            for (int i = 0; i < W * H; i++) {
                final int abgr = image.getPixelRGBA(i % W, i / W);
                if (abgr >>> 24 != 0) {
                    out.high[i] = (byte) (abgr >>> 24);
                    out.rgb[i] = (abgr & 255) << 16 | abgr & 0xFF00 | abgr >> 16 & 255;
                }
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static float at(Relief r, int i, int j) {
        return i < 0 || j < 0 || i >= W || j >= H || r.high[j * W + i] == 0 ? 0 : Math.max(0.02f, ((r.high[j * W + i] & 255) - GROUND) * RISE);
    }

    private static void mesh(Relief r, BufferBuilder b) {
        for (int j = 0; j < H; j++) {
            for (int i = 0; i < W; i++) {
                final float y = at(r, i, j);
                if (y == 0) {
                    continue;
                }
                final int c = r.rgb[j * W + i];
                final float x0 = (i * 2 - W) * SIZE, x1 = x0 + 2 * SIZE, z0 = (j * 2 - H) * SIZE, z1 = z0 + 2 * SIZE;
                // the north-west in daylight, the foot of a wall in its neighbour's shadow
                final float shade = 1.02f + Mth.clamp((y - Math.max(at(r, i - 1, j), at(r, i, j - 1))) * 1.2f, -0.28f, 0.1f);
                quad(b, c, shade, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0);
                final float n = at(r, i, j - 1), s = at(r, i, j + 1), w = at(r, i - 1, j), e = at(r, i + 1, j);
                if (n < y) {
                    quad(b, c, 0.74f, x1, n, z0, x0, n, z0, x0, y, z0, x1, y, z0);
                }
                if (s < y) {
                    quad(b, c, 0.8f, x0, s, z1, x1, s, z1, x1, y, z1, x0, y, z1);
                }
                if (w < y) {
                    quad(b, c, 0.88f, x0, w, z0, x0, w, z1, x0, y, z1, x0, y, z0);
                }
                if (e < y) {
                    quad(b, c, 0.62f, x1, e, z1, x1, e, z0, x1, y, z0, x1, y, z1);
                }
            }
        }
    }

    private static void quad(BufferBuilder b, int rgb, float light, float... p) {
        final int red = shade(rgb >> 16, light), green = shade(rgb >> 8, light), blue = shade(rgb, light);
        for (int i = 0; i < 12; i += 3) {
            b.addVertex(p[i], p[i + 1], p[i + 2]).setColor(red, green, blue, 255);
        }
    }

    private static int shade(int v, float light) {
        return Math.min(255, (int) ((v & 255) * light));
    }

    @Override
    public AABB getRenderBoundingBox(TownDeskEntity desk) {
        return new AABB(desk.getBlockPos()).inflate(4, 1.5, 4);
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
