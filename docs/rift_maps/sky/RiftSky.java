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
 * Ciel de The Rift (effets {@code therift:rift} du type de dimension) : pas de soleil, de lune, de nuages vanilla ni de
 * pluie. Tout bouge (demande de Luc du 21 decembre 2026 : l'ancien ciel semblait peint) :
 * <ul>
 * <li>voute violette avec une nebuleuse qui tourne (un tour en ~10 min) et se deforme, une bande lumineuse et des
 * filaments sombres ({@link RiftSkyModel#sky}) ;</li>
 * <li>mer de nuages sous les iles qui defile au vent, voiles hauts qui derivent dans l'autre sens
 * ({@link RiftSkyModel#clouds}) ;</li>
 * <li>la faille du ciel, spirale qui tourne, plus vite et plus vive pendant la phase sombre ({@link RiftSkyModel#vortex}) ;</li>
 * <li>trainees lentes, eclats qui scintillent, meteores de temps en temps, eclairs pendant la phase sombre.</li>
 * </ul>
 * Voute et nuages sont calcules une fois par tick et interpoles entre deux ticks ; la faille a chaque image. A la place
 * du jour et de la nuit, la faille pulse ({@link RiftPulse} : 30 s de calme, 10 s de phase sombre) : ciel, brouillard et
 * lumiere du ciel s'assombrissent pendant la phase sombre. Brouillard epais dans l'abime.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftSky extends DimensionSpecialEffects {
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
        final long tick = level.getGameTime();
        final float seconds = (tick + partialTick) / 20f;
        final float dark = darkness(level, partialTick);
        final float glow = 1f - 0.5f * dark;
        CACHE.update(level, tick);

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        CACHE.dome(buffer, m, partialTick);
        draw(buffer);

        // Faille du ciel, trainees, eclats, meteores, eclairs : melange additif
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        vortex(buffer, m, seconds, dark);
        for (int k = 0; k < STREAKS; k++) {
            streak(buffer, m, k, seconds, glow);
        }
        sparkles(buffer, m, seconds, glow);
        for (int k = 0; k < METEORS; k++) {
            meteor(buffer, m, k, seconds, glow);
        }
        final float flash = flash(seconds, dark);
        if (flash > 0f) {
            CACHE.flash(buffer, m, flash);
        }
        draw(buffer);

        // Nuages par-dessus le reste
        RenderSystem.defaultBlendFunc();
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        CACHE.clouds(buffer, m, partialTick);
        draw(buffer);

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

    // --- Voute et nuages : couleurs calculees une fois par tick (RiftSkyModel), interpolees entre deux ticks ---

    private static final SkyCache CACHE = new SkyCache();

    private static final class SkyCache {
        static final int DOME_RINGS = 40, CLOUD_RINGS = 36, SEGMENTS = 112;
        static final float CLOUD_MIN = -1.05f, CLOUD_MAX = 1.3f;
        final float[][] domePos = grid(DOME_RINGS, -Mth.HALF_PI, Mth.HALF_PI, RADIUS);
        final float[][] cloudPos = grid(CLOUD_RINGS, CLOUD_MIN, CLOUD_MAX, RADIUS * 0.95f);
        float[] domePrev = new float[domePos.length * 3], domeCur = new float[domePos.length * 3];
        float[] cloudPrev = new float[cloudPos.length * 4], cloudCur = new float[cloudPos.length * 4];
        long lastTick = Long.MIN_VALUE;
        @Nullable ClientLevel lastLevel;

        /** Sommets d'une grille en latitude (min..max) x longitude : position sur la sphere puis direction unitaire. */
        static float[][] grid(int rings, float min, float max, float radius) {
            final float[][] out = new float[(rings + 1) * (SEGMENTS + 1)][];
            for (int i = 0; i <= rings; i++) {
                final float lat = min + (max - min) * i / rings;
                for (int j = 0; j <= SEGMENTS; j++) {
                    final float lon = Mth.TWO_PI * j / SEGMENTS;
                    final float x = Mth.cos(lat) * Mth.cos(lon), y = Mth.sin(lat), z = Mth.cos(lat) * Mth.sin(lon);
                    out[i * (SEGMENTS + 1) + j] = new float[]{x * radius, y * radius, z * radius, x, y, z};
                }
            }
            return out;
        }

        void update(ClientLevel level, long tick) {
            if (tick == lastTick && level == lastLevel) {
                return;
            }
            final boolean fresh = level != lastLevel || Math.abs(tick - lastTick) > 1;
            lastLevel = level;
            lastTick = tick;
            float[] swap = domePrev;
            domePrev = domeCur;
            domeCur = swap;
            swap = cloudPrev;
            cloudPrev = cloudCur;
            cloudCur = swap;
            final float seconds = tick / 20f;
            final float glow = glow(level, 0f);
            final float[] c = new float[4];
            for (int i = 0; i < domePos.length; i++) {
                final float[] p = domePos[i];
                RiftSkyModel.sky(p[3], p[4], p[5], seconds, glow, 0f, c);
                domeCur[i * 3] = c[0];
                domeCur[i * 3 + 1] = c[1];
                domeCur[i * 3 + 2] = c[2];
            }
            for (int i = 0; i < cloudPos.length; i++) {
                final float[] p = cloudPos[i];
                RiftSkyModel.clouds(p[3], p[4], p[5], seconds, glow, 0f, c);
                System.arraycopy(c, 0, cloudCur, i * 4, 4);
            }
            if (fresh) {
                System.arraycopy(domeCur, 0, domePrev, 0, domeCur.length);
                System.arraycopy(cloudCur, 0, cloudPrev, 0, cloudCur.length);
            }
        }

        void dome(BufferBuilder buffer, Matrix4f m, float partial) {
            for (int i = 0; i < DOME_RINGS; i++) {
                for (int j = 0; j < SEGMENTS; j++) {
                    final int a = i * (SEGMENTS + 1) + j, b = a + SEGMENTS + 1;
                    domeVertex(buffer, m, a, partial);
                    domeVertex(buffer, m, b, partial);
                    domeVertex(buffer, m, b + 1, partial);
                    domeVertex(buffer, m, a, partial);
                    domeVertex(buffer, m, b + 1, partial);
                    domeVertex(buffer, m, a + 1, partial);
                }
            }
        }

        private void domeVertex(BufferBuilder buffer, Matrix4f m, int k, float partial) {
            final float[] p = domePos[k];
            buffer.addVertex(m, p[0], p[1], p[2]).setColor(Mth.lerp(partial, domePrev[k * 3], domeCur[k * 3]),
                    Mth.lerp(partial, domePrev[k * 3 + 1], domeCur[k * 3 + 1]),
                    Mth.lerp(partial, domePrev[k * 3 + 2], domeCur[k * 3 + 2]), 1f);
        }

        /** Eclair : le haut de la voute s'eclaircit (melange additif). */
        void flash(BufferBuilder buffer, Matrix4f m, float flash) {
            for (int i = DOME_RINGS / 3; i < DOME_RINGS; i++) {
                for (int j = 0; j < SEGMENTS; j++) {
                    final int a = i * (SEGMENTS + 1) + j, b = a + SEGMENTS + 1;
                    for (int k : new int[]{a, b, b + 1, a, b + 1, a + 1}) {
                        final float[] p = domePos[k];
                        buffer.addVertex(m, p[0], p[1], p[2]).setColor(0.75f, 0.6f, 1f, 0.45f * flash * Math.max(0f, p[4] + 0.3f));
                    }
                }
            }
        }

        void clouds(BufferBuilder buffer, Matrix4f m, float partial) {
            for (int i = 0; i < CLOUD_RINGS; i++) {
                for (int j = 0; j < SEGMENTS; j++) {
                    final int a = i * (SEGMENTS + 1) + j, b = a + SEGMENTS + 1;
                    final int[] quad = {a, b, b + 1, a + 1};
                    float total = 0f;
                    for (int k : quad) {
                        total += cloudCur[k * 4 + 3] + cloudPrev[k * 4 + 3];
                    }
                    if (total <= 0.001f) {
                        continue;
                    }
                    for (int k : new int[]{a, b, b + 1, a, b + 1, a + 1}) {
                        final float[] p = cloudPos[k];
                        final int o = k * 4;
                        buffer.addVertex(m, p[0], p[1], p[2]).setColor(Mth.lerp(partial, cloudPrev[o], cloudCur[o]),
                                Mth.lerp(partial, cloudPrev[o + 1], cloudCur[o + 1]),
                                Mth.lerp(partial, cloudPrev[o + 2], cloudCur[o + 2]),
                                Mth.lerp(partial, cloudPrev[o + 3], cloudCur[o + 3]));
                    }
                }
            }
        }
    }

    // --- Faille du ciel (calculee a chaque image : elle tourne vite) ---

    private static final int VORTEX_RINGS = 22, VORTEX_SEGMENTS = 96;

    private static void vortex(BufferBuilder buffer, Matrix4f m, float seconds, float dark) {
        final float[] c = RiftSkyModel.VORTEX_CENTER, u = RiftSkyModel.vortexU(), v = RiftSkyModel.vortexV();
        float[][] ring0 = new float[VORTEX_SEGMENTS + 1][], ring1 = new float[VORTEX_SEGMENTS + 1][];
        final float[] col = new float[4];
        for (int j = 0; j <= VORTEX_SEGMENTS; j++) {
            ring1[j] = vortexVertex(c, u, v, 0f, j, seconds, dark, col);
        }
        for (int i = 0; i < VORTEX_RINGS; i++) {
            final float[][] swap = ring0;
            ring0 = ring1;
            ring1 = swap;
            for (int j = 0; j <= VORTEX_SEGMENTS; j++) {
                ring1[j] = vortexVertex(c, u, v, RiftSkyModel.VORTEX_RADIUS * (i + 1) / VORTEX_RINGS, j, seconds, dark, col);
            }
            for (int j = 0; j < VORTEX_SEGMENTS; j++) {
                for (float[] p : new float[][]{ring0[j], ring1[j], ring1[j + 1], ring0[j], ring1[j + 1], ring0[j + 1]}) {
                    buffer.addVertex(m, p[0], p[1], p[2]).setColor(p[3], p[4], p[5], p[6]);
                }
            }
        }
    }

    private static float[] vortexVertex(float[] c, float[] u, float[] v, float rad, int j, float seconds, float dark, float[] col) {
        final float theta = Mth.TWO_PI * j / VORTEX_SEGMENTS;
        final float s = Mth.sin(rad), co = Mth.cos(rad), ct = Mth.cos(theta), st = Mth.sin(theta);
        final float x = c[0] * co + (u[0] * ct + v[0] * st) * s;
        final float y = c[1] * co + (u[1] * ct + v[1] * st) * s;
        final float z = c[2] * co + (u[2] * ct + v[2] * st) * s;
        RiftSkyModel.vortex(rad, theta, seconds, dark, col);
        final float r = RADIUS * 0.985f;
        return new float[]{x * r, y * r, z * r, col[0], col[1], col[2], col[3]};
    }

    // --- Eclairs de la phase sombre ---

    /** Pendant la phase sombre, environ un creneau de 1,7 s sur trois donne un double eclair bref. */
    private static float flash(float seconds, float dark) {
        if (dark < 0.6f) {
            return 0f;
        }
        final int slot = Mth.floor(seconds / 1.7f);
        if (hash(slot, 41) > 0.35f) {
            return 0f;
        }
        final float p = seconds - slot * 1.7f - hash(slot, 42) * 0.8f;
        if (p < 0f || p > 0.45f) {
            return 0f;
        }
        final float first = Math.max(0f, 1f - Math.abs(p - 0.05f) / 0.06f);
        final float second = 0.7f * Math.max(0f, 1f - Math.abs(p - 0.24f) / 0.1f);
        return (first + second) * (dark - 0.6f) / 0.4f;
    }

    // --- Meteores : une trainee qui traverse le ciel de temps en temps ---

    private static final int METEORS = 4;

    private static void meteor(BufferBuilder buffer, Matrix4f m, int k, float seconds, float glow) {
        final float period = 7f + 7f * hash(k, 51);
        final float shifted = seconds + hash(k, 52) * period;
        final int cycle = Mth.floor(shifted / period);
        final float life = 1.3f;
        final float p = (shifted - cycle * period) / life;
        if (p >= 1f || hash(cycle * 7 + k, 53) > 0.75f) {
            return;
        }
        final int seed = cycle * 31 + k;
        final float elev = 0.25f + 0.55f * hash(seed, 54), lon = hash(seed, 55) * Mth.TWO_PI;
        final Vector3f start = new Vector3f(Mth.cos(elev) * Mth.cos(lon), Mth.sin(elev), Mth.cos(elev) * Mth.sin(lon));
        final Vector3f dir = new Vector3f(hash(seed, 56) - 0.5f, -0.35f - 0.3f * hash(seed, 57), hash(seed, 58) - 0.5f);
        final Vector3f axis = new Vector3f(start).cross(dir);
        if (axis.lengthSquared() < 1.0e-4f) {
            return;
        }
        axis.normalize();
        final Vector3f u = new Vector3f(start), v = new Vector3f(axis).cross(start).normalize();
        final float travel = 0.55f, tail = 0.28f;
        final float head = travel * p;
        final float fade = Mth.sin(Mth.PI * p);
        final int steps = 16;
        final Vector3f a = new Vector3f(), b = new Vector3f(), c2 = new Vector3f(), d = new Vector3f();
        for (int s = 0; s < steps; s++) {
            final float t0 = (float) s / steps, t1 = (float) (s + 1) / steps;
            final float w0 = 0.004f + 0.012f * t0, w1 = 0.004f + 0.012f * t1;
            arcPoint(u, v, axis, head - tail * (1f - t0), w0, a, b);
            arcPoint(u, v, axis, head - tail * (1f - t1), w1, d, c2);
            quad(buffer, m, a, b, c2, d, 1f, 0.82f, 1f, 0.9f * glow * fade * t0 * t0, 0.9f * glow * fade * t1 * t1);
        }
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
