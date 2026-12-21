package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.RiftPulse;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Ciel de The Rift (effets {@code therift:rift} du type de dimension) : pas de soleil, de lune, de nuages ni de pluie.
 * Une voute violette (lueur rose a l'horizon, vide sombre en dessous), des trainees de lumiere lentes, comme le
 * sous-espace retire au jalon 3, et des eclats qui scintillent. A la place du jour et de la nuit, la faille pulse
 * ({@link RiftPulse} : 30 s de calme, 10 s de phase sombre) : ciel, brouillard et lumiere du ciel s'assombrissent
 * pendant la phase sombre. Brouillard epais dans l'abime.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftSky extends DimensionSpecialEffects {
    private static final int RINGS = 18;
    private static final int SEGMENTS = 48;
    private static final float RADIUS = 100f;
    private static final int STREAKS = 9;
    private static final int SPARKLES = 260;
    /** Montee et descente de la phase sombre, en ticks. */
    private static final float RAMP = 40f;

    public RiftSky() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(TheRift.id("rift"), new RiftSky());
    }

    /** 0 pendant le calme, 1 au plus noir de la phase sombre, avec des rampes de {@link #RAMP} ticks. */
    public static float darkness(Level level, float partialTick) {
        final float p = (level.getGameTime() % RiftPulse.PERIOD) + partialTick;
        final float start = RiftPulse.PERIOD - RiftPulse.DARK;
        if (p < start - RAMP) {
            return 0f;
        }
        if (p < start) {
            return (p - (start - RAMP)) / RAMP;
        }
        if (p < RiftPulse.PERIOD - RAMP) {
            return 1f;
        }
        return Math.max(0f, (RiftPulse.PERIOD - p) / RAMP);
    }

    private static float glow(Level level, float partialTick) {
        return 1f - 0.5f * darkness(level, partialTick);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        final ClientLevel level = Minecraft.getInstance().level;
        final float g = level == null ? 1f : glow(level, 0f);
        return fogColor.scale(g);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        }
        final int y = (int) mc.gameRenderer.getMainCamera().getPosition().y;
        return mc.level.getBiome(new BlockPos(x, y, z)).is(RiftWorld.ABYSS);
    }

    @Override
    public @Nullable float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX,
                                double camY, double camZ, Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        return true;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture lightTexture,
                                     double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
        return true;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker,
                                     float skyLight, int pixelX, int pixelY, Vector3f colors) {
        // Lumiere du ciel teintee de violet, plus faible pendant la phase sombre ; la lumiere des blocs reste.
        final float sky = pixelY / 15f;
        final float dim = 1f - 0.45f * darkness(level, partialTicks) * sky;
        final float tint = 1f - 0.12f * sky;
        colors.set(Mth.clamp(colors.x() * dim, 0f, 1f), Mth.clamp(colors.y() * dim * tint, 0f, 1f),
                Mth.clamp(colors.z() * dim, 0f, 1f));
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
                             Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        final PoseStack pose = new PoseStack();
        pose.mulPose(modelViewMatrix);
        final Matrix4f m = pose.last().pose();
        final float seconds = (level.getGameTime() + partialTick) / 20f;
        final float glow = glow(level, partialTick);

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        dome(buffer, m, seconds, glow);
        draw(buffer);

        // Trainees et eclats : melange additif
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < STREAKS; k++) {
            streak(buffer, m, k, seconds, glow);
        }
        sparkles(buffer, m, seconds, glow);
        draw(buffer);

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        return true;
    }

    private static void draw(BufferBuilder buffer) {
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    // --- Voute ---

    /** Couleur de la voute selon la hauteur e (-1 en bas, 1 au zenith), en 0..1. */
    private static void skyColor(float e, float lon, float seconds, float glow, float[] out) {
        final float wave = 1f + 0.07f * Mth.sin(lon * 3f + seconds * 0.05f) + 0.05f * Mth.sin(lon * 7f - seconds * 0.08f);
        float r, g, b;
        if (e >= 0f) {
            final float t = (float) Math.pow(e, 0.6);
            r = Mth.lerp(t, 0.47f, 0.13f);
            g = Mth.lerp(t, 0.22f, 0.05f);
            b = Mth.lerp(t, 0.58f, 0.27f);
        } else {
            final float t = (float) Math.pow(-e, 0.5);
            r = Mth.lerp(t, 0.47f, 0.04f);
            g = Mth.lerp(t, 0.22f, 0.015f);
            b = Mth.lerp(t, 0.58f, 0.10f);
        }
        final float k = glow * wave;
        out[0] = Math.min(1f, r * k);
        out[1] = Math.min(1f, g * k);
        out[2] = Math.min(1f, b * k);
    }

    private static void dome(BufferBuilder buffer, Matrix4f m, float seconds, float glow) {
        final float[] c = new float[3];
        for (int i = 0; i < RINGS; i++) {
            final float a0 = -Mth.HALF_PI + Mth.PI * i / RINGS;
            final float a1 = -Mth.HALF_PI + Mth.PI * (i + 1) / RINGS;
            for (int j = 0; j < SEGMENTS; j++) {
                final float l0 = Mth.TWO_PI * j / SEGMENTS;
                final float l1 = Mth.TWO_PI * (j + 1) / SEGMENTS;
                domeVertex(buffer, m, a0, l0, seconds, glow, c);
                domeVertex(buffer, m, a1, l0, seconds, glow, c);
                domeVertex(buffer, m, a1, l1, seconds, glow, c);
                domeVertex(buffer, m, a0, l0, seconds, glow, c);
                domeVertex(buffer, m, a1, l1, seconds, glow, c);
                domeVertex(buffer, m, a0, l1, seconds, glow, c);
            }
        }
    }

    private static void domeVertex(BufferBuilder buffer, Matrix4f m, float lat, float lon, float seconds, float glow, float[] c) {
        final float e = Mth.sin(lat);
        final float h = Mth.cos(lat);
        skyColor(e, lon, seconds, glow, c);
        buffer.addVertex(m, RADIUS * h * Mth.cos(lon), RADIUS * e, RADIUS * h * Mth.sin(lon)).setColor(c[0], c[1], c[2], 1f);
    }

    // --- Trainees de lumiere ---

    private static float hash(int i, int salt) {
        int h = i * 374761393 + salt * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xffffff) / (float) 0x1000000;
    }

    /** Arc d'un grand cercle, incline au hasard, qui glisse lentement ; fondu aux deux bouts. */
    private static void streak(BufferBuilder buffer, Matrix4f m, int k, float seconds, float glow) {
        final Vector3f axis = new Vector3f(hash(k, 1) - 0.5f, hash(k, 2) * 0.6f + 0.2f, hash(k, 3) - 0.5f).normalize();
        final Vector3f u = new Vector3f(axis).cross(0f, 1f, 0f);
        if (u.lengthSquared() < 1.0e-4f) {
            u.set(1f, 0f, 0f);
        }
        u.normalize();
        final Vector3f v = new Vector3f(axis).cross(u).normalize();
        final float length = 0.9f + hash(k, 4) * 1.4f;
        final float start = hash(k, 5) * Mth.TWO_PI + seconds * (0.008f + hash(k, 6) * 0.02f) * (k % 2 == 0 ? 1f : -1f);
        final float width = 0.012f + hash(k, 7) * 0.02f;
        final float breathe = 0.6f + 0.4f * Mth.sin(seconds * (0.15f + hash(k, 8) * 0.2f) + k);
        final float alpha = 0.32f * glow * breathe;
        final float r = 0.75f + 0.25f * hash(k, 9), g = 0.45f + 0.3f * hash(k, 10), b = 1f;
        final int steps = 40;
        final Vector3f p = new Vector3f(), q = new Vector3f(), p2 = new Vector3f(), q2 = new Vector3f();
        for (int s = 0; s < steps; s++) {
            final float t0 = (float) s / steps, t1 = (float) (s + 1) / steps;
            final float f0 = Mth.sin(Mth.PI * t0), f1 = Mth.sin(Mth.PI * t1);
            arcPoint(u, v, axis, start + length * t0, width * f0, p, q);
            arcPoint(u, v, axis, start + length * t1, width * f1, p2, q2);
            quad(buffer, m, p, q, q2, p2, r, g, b, alpha * f0, alpha * f1);
        }
    }

    private static void arcPoint(Vector3f u, Vector3f v, Vector3f axis, float angle, float width, Vector3f a, Vector3f b) {
        final float c = Mth.cos(angle), s = Mth.sin(angle);
        final Vector3f dir = new Vector3f(u).mul(c).add(new Vector3f(v).mul(s));
        a.set(dir).add(new Vector3f(axis).mul(width)).normalize().mul(RADIUS * 0.98f);
        b.set(dir).sub(new Vector3f(axis).mul(width)).normalize().mul(RADIUS * 0.98f);
    }

    private static void quad(BufferBuilder buffer, Matrix4f m, Vector3f a, Vector3f b, Vector3f c, Vector3f d,
                             float r, float g, float bl, float alphaAB, float alphaCD) {
        buffer.addVertex(m, a.x, a.y, a.z).setColor(r, g, bl, alphaAB);
        buffer.addVertex(m, b.x, b.y, b.z).setColor(r, g, bl, alphaAB);
        buffer.addVertex(m, c.x, c.y, c.z).setColor(r, g, bl, alphaCD);
        buffer.addVertex(m, a.x, a.y, a.z).setColor(r, g, bl, alphaAB);
        buffer.addVertex(m, c.x, c.y, c.z).setColor(r, g, bl, alphaCD);
        buffer.addVertex(m, d.x, d.y, d.z).setColor(r, g, bl, alphaCD);
    }

    // --- Eclats ---

    private static void sparkles(BufferBuilder buffer, Matrix4f m, float seconds, float glow) {
        final Vector3f dir = new Vector3f(), u = new Vector3f(), v = new Vector3f();
        final Vector3f a = new Vector3f(), b = new Vector3f(), c = new Vector3f(), d = new Vector3f();
        for (int i = 0; i < SPARKLES; i++) {
            final float y = hash(i, 11) * 1.6f - 0.6f;
            final float lon = hash(i, 12) * Mth.TWO_PI;
            final float h = Mth.sqrt(Math.max(0f, 1f - y * y));
            dir.set(h * Mth.cos(lon), y, h * Mth.sin(lon)).normalize();
            u.set(dir).cross(0f, 1f, 0f).normalize();
            v.set(dir).cross(u).normalize();
            final float twinkle = 0.5f + 0.5f * Mth.sin(seconds * (0.6f + hash(i, 13) * 2.4f) + hash(i, 14) * 20f);
            final float size = 0.25f + hash(i, 15) * 0.45f;
            final float alpha = glow * twinkle * (0.35f + 0.5f * hash(i, 16));
            final float r = 0.8f + 0.2f * hash(i, 17), g = 0.6f + 0.35f * hash(i, 18);
            dir.mul(RADIUS * 0.97f);
            a.set(dir).add(new Vector3f(u).mul(size));
            b.set(dir).add(new Vector3f(v).mul(size));
            c.set(dir).sub(new Vector3f(u).mul(size));
            d.set(dir).sub(new Vector3f(v).mul(size));
            quad(buffer, m, a, b, c, d, r, g, 1f, alpha, alpha);
        }
    }
}
