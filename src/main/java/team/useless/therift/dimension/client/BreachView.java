package team.useless.therift.dimension.client;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.invasion.Attacker;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What is seen in the maw of a breach: the invaders' biome, in three images (sky, far, near) shifted according to the look, as in the rifts
 * ({@link RiftMesh}). Images from {@code blockbench/invasion/breach_views.bbmodel}. Coordinates: the plane of the maw, facing -z.
 */
final class BreachView extends RenderType {
    /** Opening, in blocks; it reaches a little behind the first ring, which draws its edge. */
    private static final float WIDE = 2.3f, HIGH = 2.62f;
    private static final int SIDES = 40;
    /** Distance of each image behind the maw, and side of the image seen from the front, in blocks. */
    private static final float[] DEPTH = {6.5f, 3.2f, 1.1f};
    /** Look for which the three images overlap as in the real landscape. */
    private static final float EYE = 9, SPAN = 6.6f;

    private record Look(RenderType[] images, float[] glow) {
    }

    private static final Map<Attacker, Look> LOOKS = new EnumMap<>(Attacker.class);
    private static final RenderType GLOW = create("therift_breach_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    static {
        final float[][] glow = {{0.35f, 0.9f, 0.8f}, {0.64f, 0.45f, 0.95f}, {1f, 0.5f, 0.88f}};
        for (Attacker each : Attacker.values()) {
            final String name = each.getSerializedName();
            LOOKS.put(each, new Look(new RenderType[]{image(name, "sky", true), image(name, "far", false), image(name, "near", false)}, glow[each.ordinal()]));
        }
    }

    private BreachView(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static RenderType image(String kind, String layer, boolean solid) {
        final ResourceLocation id = TheRift.id("textures/misc/breach/" + kind + "_" + layer + ".png");
        return create("therift_breach_" + kind + "_" + layer, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
                CompositeState.builder().setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new EmptyTextureStateShard(() -> {
                            // from an angle you see wider than the image: it folds back on the sides, and its top and
                            // bottom edges stretch
                            Minecraft.getInstance().getTextureManager().getTexture(id).setFilter(false, false);
                            RenderSystem.texParameter(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_S, 0x8370);
                            RenderSystem.texParameter(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_T, GlConst.GL_CLAMP_TO_EDGE);
                            RenderSystem.setShaderTexture(0, id);
                        }, () -> {
                        }))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        // only the sky, opaque, keeps the depth; the others are in the same plane
                        .setWriteMaskState(solid ? COLOR_DEPTH_WRITE : COLOR_WRITE).createCompositeState(false));
    }

    static void draw(Attacker kind, PoseStack.Pose at, MultiBufferSource buffers, float seconds) {
        final Matrix4f matrix = at.pose();
        // the camera is at the origin of the drawing
        final Vector3f eye = matrix.invert(new Matrix4f()).transformPosition(new Vector3f());
        if (eye.z > -0.05f) {
            return;
        }
        final Look look = LOOKS.get(kind);
        final float reach = Math.max(-eye.z, Math.max(0.3f * eye.length(), 0.6f));
        for (int i = 0; i < 3; i++) {
            final float k = DEPTH[i] / reach, side = SPAN * (1 + DEPTH[i] / EYE);
            final VertexConsumer out = buffers.getBuffer(look.images[i]);
            for (int n = 0; n < SIDES; n += 2) {
                for (int c = 0; c < 4; c++) {
                    final float x = c == 0 ? 0 : x(n + c - 1), y = c == 0 ? 0 : y(n + c - 1);
                    // seen from the front, the left of the landscape is on the +x side
                    out.addVertex(matrix, x, y, 0).setUv(0.5f - (x + (x - eye.x) * k) / side, 0.5f - (y + (y - eye.y) * k) / side).setColor(1f, 1f, 1f, 1f);
                }
            }
        }
        final float beat = 0.5f + 0.1f * Mth.sin(seconds * 2.4f);
        final VertexConsumer out = buffers.getBuffer(GLOW);
        ring(out, matrix, look.glow, 1, beat, 0.86f, beat * 0.45f);
        ring(out, matrix, look.glow, 0.86f, beat * 0.45f, 0.6f, 0);
    }

    private static void ring(VertexConsumer out, Matrix4f matrix, float[] color, float from, float strong, float to, float weak) {
        for (int n = 0; n < SIDES; n++) {
            for (int c = 0; c < 4; c++) {
                final boolean outer = c == 0 || c == 3;
                final int m = n + (c < 2 ? 0 : 1);
                final float r = outer ? from : to;
                out.addVertex(matrix, x(m) * r, y(m) * r, -0.002f).setColor(color[0], color[1], color[2], outer ? strong : weak);
            }
        }
    }

    /** Torn edge: every other tooth goes in a little. */
    private static float ragged(int n) {
        return 1 - 0.05f * (n % SIDES * 7 % 5) / 4;
    }

    private static float x(int n) {
        return Mth.cos(n * Mth.TWO_PI / SIDES) * WIDE * ragged(n);
    }

    private static float y(int n) {
        return Mth.sin(n * Mth.TWO_PI / SIDES) * HIGH * ragged(n);
    }
}
