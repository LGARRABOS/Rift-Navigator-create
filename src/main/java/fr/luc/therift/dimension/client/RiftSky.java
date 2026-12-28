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
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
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
 * Le ciel vit et bouge (demande de Luc : le premier semblait peint) : voute violette qui ondule, mer de nuages qui
 * defile sous les iles et couche de nuages au-dessus (texture suivant les coordonnees du monde, donc vrai effet de
 * profondeur), grand tourbillon de faille qui tourne au zenith avec des eclairs, aurores qui ondulent, trainees de
 * lumiere et eclats qui scintillent. A la place du jour et de la nuit, la faille pulse
 * ({@link RiftPulse} : 30 s de calme, 10 s de phase sombre) : ciel, brouillard et lumiere du ciel s'assombrissent
 * pendant la phase sombre. Brouillard epais dans l'abime.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftSky extends DimensionSpecialEffects {
    private static final int RINGS = 18;
    private static final int SEGMENTS = 48;
    private static final float RADIUS = 100f;
    private static final int STREAKS = 12;
    private static final int SPARKLES = 260;
    private static final int AURORAS = 4;
    private static final int CLOUD_RINGS = 18;
    private static final int CLOUD_SEGMENTS = 40;
    /** Rayon des plans de nuages, en blocs (fondus avant le bord). */
    private static final float CLOUD_RADIUS = 700f;
    /** Mer de nuages sous les iles (le vide commence vers Y 40) et couche au-dessus des petites iles. */
    private static final float LOW_CLOUDS_Y = 12f;
    private static final float HIGH_CLOUDS_Y = 232f;
    private static final int VORTEX_RINGS = 16;
    private static final int VORTEX_SEGMENTS = 64;
    /** Demi-ouverture du tourbillon autour du zenith, en radians (~55 degres). */
    private static final float VORTEX_ANGLE = 0.96f;
    /** Montee et descente de la phase sombre, en ticks. */
    private static final float RAMP = 300f; // 15 s (2 s quand le cycle durait 40 s)

    /** Part du noir gardee pendant une cinematique : au plus sombre, le ciel et le village qu'elle montre ne se voyaient pas. */
    private static final float IN_SCENE = 0.35f;

    private static long lastFrame;
    private static float stormClock;

    public RiftSky() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(TheRift.id("rift"), new RiftSky());
    }

    /** 0 pendant le calme, 1 au plus noir de la phase sombre, avec des rampes de {@link #RAMP} ticks. */
    public static float darkness(Level level, float partialTick) {
        return Math.max(Math.max(pulse(level, partialTick), 0.85f * GazeClient.dread(partialTick)), 0.75f * fr.luc.therift.dimension.world.RiftWeather.storm(level, partialTick) * (SceneCamera.shows() ? IN_SCENE : 1f));
    }

    /** La meme, pour le brouillard autour de la camera : une tempete n'assombrit pas un souterrain. */
    static float felt(Level level, float partialTick) {
        return Math.max(Math.max(pulse(level, partialTick), 0.85f * GazeClient.dread(partialTick)), 0.75f * RiftStormClient.felt(level, partialTick));
    }

    /** Phase sombre seule, sans la tempete ; rien dans un donjon. */
    static float pulse(Level level, float partialTick) {
        return cycle(level, partialTick) * (1f - PulseCalm.amount(partialTick)) * (SceneCamera.shows() ? IN_SCENE : 1f);
    }

    private static float cycle(Level level, float partialTick) {
        final float p = Math.floorMod(RiftPulse.time(level), RiftPulse.PERIOD) + partialTick;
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

    /**
     * Voute et brouillard : presque noirs au plus sombre (Luc, 23 decembre 2026 : « on ne voit pas vraiment de
     * difference entre le jour et la nuit » ; avant, 0,5).
     */
    private static float glow(Level level, float partialTick) {
        return 1f - 0.8f * darkness(level, partialTick);
    }

    /** Aurores, trainees, eclats et eclairs du tourbillon : plus lumineux dans la phase sombre, par contraste. */
    private static float shine(Level level, float partialTick) {
        return 1f + 0.9f * darkness(level, partialTick);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        final ClientLevel level = Minecraft.getInstance().level;
        final float g = level == null ? 1f : 1f - 0.8f * felt(level, 0f);
        final Vec3 color = fogColor.scale(g);
        // eclair de tempete : le brouillard blanchit un instant (pas sous terre)
        return level != null && level.getSkyFlashTime() > 0 ? color.lerp(new Vec3(0.85, 0.8, 1.0), 0.55 * RiftStormClient.felt(level, 0f)) : color;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        // brouillard par biome dans RiftFog
        return false;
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
        // Lumiere du ciel teintee de violet, tres baissee pendant la phase sombre (8 % au plus noir avant le gamma, environ 20 % a l'ecran, pas le noir
        // total) ; la ou la lumiere des blocs domine, presque rien ne change : lanternes, champignons et cristaux ressortent.
        final float sky = pixelY / 15f, block = pixelX / 15f;
        final float dim = 1f - 0.92f * darkness(level, partialTicks) * sky * (1f - 0.9f * block);
        final float tint = 1f - 0.12f * sky;
        colors.set(Mth.clamp(colors.x() * dim, 0f, 1f), Mth.clamp(colors.y() * dim * tint, 0f, 1f),
                Mth.clamp(colors.z() * dim, 0f, 1f));
        ReefLight.lightmap(colors, sky, ReefLight.amount(partialTicks, darkness(level, partialTicks)));
        ReefUnderwater.lightmap(level, partialTicks, sky, colors);
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
                             Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        final PoseStack pose = new PoseStack();
        pose.mulPose(modelViewMatrix);
        final Matrix4f m = pose.last().pose();
        // pendant une tempete, le ciel s'agite : son horloge avance plus vite (temps ajoute, sans saut)
        final long now = System.nanoTime();
        final float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        stormClock += dt * 2.5f * fr.luc.therift.dimension.world.RiftWeather.storm(level, partialTick);
        final float seconds = (level.getGameTime() + partialTick) / 20f + stormClock;
        final float glow = glow(level, partialTick);
        final float shine = shine(level, partialTick);
        final float dark = darkness(level, partialTick);
        final Vec3 cam = camera.getPosition();
        SkyTextures.init();
        final Vec3 sky = level.getSkyColor(cam, partialTick);
        final float lum = Mth.clamp((float) (sky.x + sky.y + sky.z) / 3f / 0.55f, 0.2f, 1f);
        // phase sombre : la voute vire au violet profond
        tintR = Mth.lerp(dark, (float) sky.x, 0.42f);
        tintG = Mth.lerp(dark, (float) sky.y, 0.16f);
        tintB = Mth.lerp(dark, (float) sky.z, 0.62f);
        reefs = ReefLight.amount(partialTick, dark);

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        dome(buffer, m, seconds, glow);
        draw(buffer);

        // Aurores, trainees et eclats : melange additif
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < AURORAS; k++) {
            aurora(buffer, m, k, seconds, shine * lum);
        }
        for (int k = 0; k < STREAKS; k++) {
            streak(buffer, m, k, seconds, shine);
        }
        sparkles(buffer, m, seconds, shine * (1f + 0.6f * dark));
        draw(buffer);

        // Couches texturees : tourbillon au zenith, mer de nuages dessous, nuages au-dessus (du plus loin au plus pres)
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        final float flash = flash(seconds);
        RenderSystem.setShaderTexture(0, SkyTextures.SWIRL);
        vortex(m, seconds, Mth.lerp(dark, 1f, 0.8f) * lum, Math.min(1f, flash * shine));
        RenderSystem.setShaderTexture(0, SkyTextures.CLOUDS);
        cloudLayer(m, cam, LOW_CLOUDS_Y, seconds, glow * lum, 0.85f + 0.15f * dark, 900f, -0.004f, 0.0025f,
                new float[]{0.55f, 0.32f, 0.85f}, new float[]{0.30f, 0.12f, 0.45f});
        cloudLayer(m, cam, HIGH_CLOUDS_Y, seconds, glow * lum, 0.6f, 520f, 0.009f, 0.004f,
                new float[]{0.75f, 0.45f, 0.95f}, new float[]{0.22f, 0.10f, 0.32f});

        RenderSystem.defaultBlendFunc();
        horizonVeil(m, pulse(level, partialTick), 0f, 0.45f);
        // brume des biomes, meme defaut en plein jour : la foret garde le haut du ciel, l'abime (vue bien plus courte) ne garde rien
        horizonVeil(m, RiftFog.forest, 0.52f, 1.05f);
        veil(m, RiftFog.abyss);
        veil(m, Mth.clamp(RiftStormClient.felt(level, partialTick) * 2.5f, 0f, 1f));
        RiftStormClient.cracks(m, cam, level, partialTick);
        // l'oeil apres tous les voiles : on ne doit jamais etre rejete sans l'avoir vu, meme en pleine tempete
        GazeClient.sky(m, cam, partialTick);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        return true;
    }

    /**
     * Tempete, abime, scene de la voix : le ciel disparait derriere la couleur du brouillard. Sans ce voile, une ile noyee dans le brouillard se
     * decoupait en silhouette grise sur le ciel, qui, lui, est dessine sans brouillard : on la voyait a travers la tempete.
     */
    static void veil(Matrix4f m, float cover) {
        if (cover < 0.004f) {
            return;
        }
        final float[] fog = RenderSystem.getShaderFogColor();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        final float r = 50f;
        // les six faces d'un cube autour de la camera
        for (int face = 0; face < 6; face++) {
            for (int corner = 0; corner < 4; corner++) {
                final float a = corner == 1 || corner == 2 ? r : -r, b = corner >= 2 ? r : -r, c = face % 2 == 0 ? r : -r;
                final int axis = face / 2;
                buffer.addVertex(m, axis == 0 ? c : a, axis == 1 ? c : axis == 0 ? a : b, axis == 2 ? c : b)
                        .setColor(fog[0], fog[1], fog[2], cover);
            }
        }
        draw(buffer);
    }

    /**
     * Phase sombre : meme probleme que pendant une tempete (iles lointaines en silhouettes claires sur le ciel noir), mais le
     * ciel de nuit doit rester visible : le voile couvre tout sous l'horizon, puis se fond
     * au-dessus (aurores, trainees et eclats gardes). Sert aussi a la brume de la foret petrifiee, plus haut sur l'horizon.
     *
     * @param full  hauteur jusqu'ou le ciel est entierement cache, en radians
     * @param clear hauteur a partir de laquelle il est entierement visible
     */
    private static void horizonVeil(Matrix4f m, float strength, float full, float clear) {
        if (strength < 0.004f) {
            return;
        }
        final float[] fog = RenderSystem.getShaderFogColor();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < RINGS; i++) {
            final float a0 = -Mth.HALF_PI + Mth.PI * i / RINGS, a1 = -Mth.HALF_PI + Mth.PI * (i + 1) / RINGS;
            final float c0 = strength * cover(a0, full, clear), c1 = strength * cover(a1, full, clear);
            if (c0 <= 0f && c1 <= 0f) {
                break;
            }
            for (int j = 0; j < SEGMENTS; j++) {
                final float l0 = Mth.TWO_PI * j / SEGMENTS, l1 = Mth.TWO_PI * (j + 1) / SEGMENTS;
                veilVertex(buffer, m, a0, l0, fog, c0);
                veilVertex(buffer, m, a1, l0, fog, c1);
                veilVertex(buffer, m, a1, l1, fog, c1);
                veilVertex(buffer, m, a0, l1, fog, c0);
            }
        }
        draw(buffer);
    }

    /** Part du ciel cachee a cette hauteur (radians) ; la nuit, tout sous l'horizon puis fondu jusqu'a 26 degres. */
    private static float cover(float lat, float full, float clear) {
        return 1f - (float) Mth.smoothstep(Mth.clamp((lat - full) / (clear - full), 0f, 1f));
    }

    private static void veilVertex(BufferBuilder buffer, Matrix4f m, float lat, float lon, float[] fog, float cover) {
        final float r = 50f, h = r * Mth.cos(lat);
        buffer.addVertex(m, h * Mth.cos(lon), r * Mth.sin(lat), h * Mth.sin(lon)).setColor(fog[0], fog[1], fog[2], cover);
    }

    private static void draw(BufferBuilder buffer) {
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    /** Eclair dans le tourbillon : creneaux de 1,8 s, un sur trois environ, eclat bref qui retombe. */
    private static float flash(float seconds) {
        final float slot = seconds / 1.8f;
        final int i = (int) Math.floor(slot);
        if (hash(i, 40) > 0.33f) {
            return 0f;
        }
        final float t = (slot - i) * 1.8f - hash(i, 41) * 1.2f;
        if (t < 0f || t > 0.45f) {
            return 0f;
        }
        // deux battements, comme un eclair
        return (t < 0.08f ? 1f : t < 0.16f ? 0.3f : t < 0.24f ? 0.8f : 1f - (t - 0.24f) / 0.21f) * (0.6f + 0.4f * hash(i, 42));
    }

    // --- Couches texturees ---

    /** Deux passes sur le meme maillage : assombrissement (corps des nuages), puis lumiere additive decalee (bords). */
    private static void texturedPasses(Matrix4f m, float[] xyz, float[] uv, float[] fade, int count, float offU, float offV,
                                       float[] dark, float[] light) {
        // dst * (1 - src) : le nuage cache le ciel derriere lui
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < count; i++) {
            final float f = fade[i];
            buffer.addVertex(m, xyz[3 * i], xyz[3 * i + 1], xyz[3 * i + 2]).setUv(uv[2 * i], uv[2 * i + 1])
                    .setColor(dark[0] * f, dark[1] * f, dark[2] * f, 1f);
        }
        draw(buffer);
        // dst + src : lumiere de la faille dans les nuages
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < count; i++) {
            final float f = fade[i];
            buffer.addVertex(m, xyz[3 * i], xyz[3 * i + 1], xyz[3 * i + 2]).setUv(uv[2 * i] + offU, uv[2 * i + 1] + offV)
                    .setColor(light[0] * f, light[1] * f, light[2] * f, 1f);
        }
        draw(buffer);
    }

    /**
     * Plan de nuages a l'altitude {@code worldY}, centre sur la camera : la texture suit les coordonnees du monde
     * (vrai effet de profondeur quand on se deplace) et defile avec le temps. Le plan est reduit autour de la camera
     * pour tenir dans la voute (meme image, rien n'est coupe par le plan lointain).
     */
    private static void cloudLayer(Matrix4f m, Vec3 cam, float worldY, float seconds, float glow, float strength,
                                   float scale, float speedU, float speedV, float[] lightColor, float[] darkColor) {
        final float h = (float) (worldY - cam.y);
        final float near = Mth.clamp((Math.abs(h) - 4f) / 40f, 0f, 1f);
        if (near <= 0f) {
            return;
        }
        final float baseU = Mth.frac((float) (cam.x / scale) + seconds * speedU);
        final float baseV = Mth.frac((float) (cam.z / scale) + seconds * speedV);
        final int count = CLOUD_RINGS * CLOUD_SEGMENTS * 6;
        final float[] xyz = new float[count * 3], uv = new float[count * 2], fade = new float[count];
        final float shrink = 90f / CLOUD_RADIUS;
        int n = 0;
        for (int i = 0; i < CLOUD_RINGS; i++) {
            for (int j = 0; j < CLOUD_SEGMENTS; j++) {
                final int[][] corners = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j}, {i + 1, j + 1}, {i, j + 1}};
                for (int[] c : corners) {
                    final float t = (float) c[0] / CLOUD_RINGS;
                    final float r = CLOUD_RADIUS * t * t;
                    final float a = Mth.TWO_PI * c[1] / CLOUD_SEGMENTS;
                    final float x = r * Mth.cos(a), z = r * Mth.sin(a);
                    xyz[3 * n] = x * shrink;
                    xyz[3 * n + 1] = h * shrink;
                    xyz[3 * n + 2] = z * shrink;
                    uv[2 * n] = baseU + x / scale;
                    uv[2 * n + 1] = baseV + z / scale;
                    final float d = 1f - t * t;
                    fade[n] = d * d * near * strength * glow;
                    n++;
                }
            }
        }
        // recifs : nuages plus legers, ils assombrissaient le ciel clair
        final float body = 0.85f * (1f - 0.7f * reefs), share = 1f - 0.7f * reefs;
        final float[] dark = {body - darkColor[0] * share, body - darkColor[1] * share, body - darkColor[2] * share};
        lightColor = new float[]{lightColor[0] * (1f - 0.55f * reefs), lightColor[1] * (1f - 0.55f * reefs), lightColor[2] * (1f - 0.55f * reefs)};
        texturedPasses(m, xyz, uv, fade, n, 0.012f, 0.008f, dark, lightColor);
    }

    /** Grand tourbillon de la faille au zenith : bras en spirale qui tournent et s'enroulent vers un trou violet. */
    private static void vortex(Matrix4f m, float seconds, float glow, float flash) {
        final int count = VORTEX_RINGS * VORTEX_SEGMENTS * 6;
        final float[] xyz = new float[count * 3], uv = new float[count * 2], fade = new float[count];
        final float spin = seconds * 0.025f;
        final float inflow = seconds * 0.04f;
        int n = 0;
        for (int i = 0; i < VORTEX_RINGS; i++) {
            for (int j = 0; j < VORTEX_SEGMENTS; j++) {
                final int[][] corners = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j}, {i + 1, j + 1}, {i, j + 1}};
                for (int[] c : corners) {
                    final float t = (float) c[0] / VORTEX_RINGS;
                    final float polar = VORTEX_ANGLE * t;
                    final float a = Mth.TWO_PI * c[1] / VORTEX_SEGMENTS;
                    final float s = Mth.sin(polar);
                    xyz[3 * n] = RADIUS * 0.96f * s * Mth.cos(a);
                    xyz[3 * n + 1] = RADIUS * 0.96f * Mth.cos(polar);
                    xyz[3 * n + 2] = RADIUS * 0.96f * s * Mth.sin(a);
                    // trois bras : u fait 3 tours de texture par tour, decale par le rayon (spirale)
                    uv[2 * n] = 3f * c[1] / VORTEX_SEGMENTS + 1.6f * t - spin;
                    uv[2 * n + 1] = 1.2f * t + inflow;
                    final float edge = 1f - t;
                    final float eye = Mth.clamp((t - 0.06f) / 0.22f, 0f, 1f);
                    fade[n] = edge * Mth.sqrt(edge) * eye * glow;
                    n++;
                }
            }
        }
        final float boost = 1f + 1.8f * flash;
        texturedPasses(m, xyz, uv, fade, n, 0.015f, -0.01f, new float[]{0.55f, 0.6f, 0.4f},
                new float[]{0.55f * boost, 0.30f * boost, Math.min(1f, 0.80f * boost)});

        // trou violet au centre, et halo d'eclair
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        final float pulse = 0.75f + 0.25f * Mth.sin(seconds * 1.3f);
        final float core = (0.45f * pulse + 0.6f * flash) * glow;
        final float rim = VORTEX_ANGLE * 0.3f;
        for (int j = 0; j < VORTEX_SEGMENTS; j++) {
            final float a0 = Mth.TWO_PI * j / VORTEX_SEGMENTS, a1 = Mth.TWO_PI * (j + 1) / VORTEX_SEGMENTS;
            final float y = RADIUS * 0.95f;
            buffer.addVertex(m, 0f, y, 0f).setColor(0.75f, 0.45f, 1f, core);
            buffer.addVertex(m, y * Mth.sin(rim) * Mth.cos(a0), y * Mth.cos(rim), y * Mth.sin(rim) * Mth.sin(a0))
                    .setColor(0.5f, 0.2f, 0.9f, 0f);
            buffer.addVertex(m, y * Mth.sin(rim) * Mth.cos(a1), y * Mth.cos(rim), y * Mth.sin(rim) * Mth.sin(a1))
                    .setColor(0.5f, 0.2f, 0.9f, 0f);
        }
        draw(buffer);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
    }

    // --- Aurores ---

    /** Rideau qui ondule au-dessus de l'horizon : base qui serpente, plis lumineux qui courent le long du rideau. */
    private static void aurora(BufferBuilder buffer, Matrix4f m, int k, float seconds, float glow) {
        final float start = hash(k, 30) * Mth.TWO_PI + seconds * 0.012f * (k % 2 == 0 ? 1f : -1f);
        final float span = 1.4f + hash(k, 31) * 1.2f;
        final float baseLat = 0.22f + hash(k, 32) * 0.25f;
        final float r = 0.25f + 0.5f * hash(k, 33), g = 0.75f + 0.25f * hash(k, 34), b = 0.85f;
        final int steps = 72;
        for (int s = 0; s < steps; s++) {
            final float t0 = (float) s / steps, t1 = (float) (s + 1) / steps;
            final Vector3f[] lo = new Vector3f[2], hi = new Vector3f[2];
            final float[] al = new float[2];
            final float[] ts = {t0, t1};
            for (int q = 0; q < 2; q++) {
                final float t = ts[q];
                final float lon = start + span * t;
                final float lat = baseLat + 0.05f * Mth.sin(lon * 3f + seconds * 0.35f + k)
                        + 0.03f * Mth.sin(lon * 7f - seconds * 0.6f);
                final float height = 0.14f + 0.07f * Mth.sin(lon * 5f + seconds * 0.5f + k * 2f);
                final float folds = 0.55f + 0.45f * Mth.sin(lon * 14f - seconds * 1.6f + k);
                al[q] = 0.30f * glow * Mth.sin(Mth.PI * t) * folds;
                lo[q] = sphere(lat, lon + 0.02f * Mth.sin(seconds * 0.8f + t * 9f));
                hi[q] = sphere(lat + height, lon);
            }
            buffer.addVertex(m, lo[0].x, lo[0].y, lo[0].z).setColor(r, g, b, al[0]);
            buffer.addVertex(m, hi[0].x, hi[0].y, hi[0].z).setColor(r * 1.3f, g * 0.4f, b, 0f);
            buffer.addVertex(m, hi[1].x, hi[1].y, hi[1].z).setColor(r * 1.3f, g * 0.4f, b, 0f);
            buffer.addVertex(m, lo[0].x, lo[0].y, lo[0].z).setColor(r, g, b, al[0]);
            buffer.addVertex(m, hi[1].x, hi[1].y, hi[1].z).setColor(r * 1.3f, g * 0.4f, b, 0f);
            buffer.addVertex(m, lo[1].x, lo[1].y, lo[1].z).setColor(r, g, b, al[1]);
        }
    }

    private static Vector3f sphere(float lat, float lon) {
        final float c = Mth.cos(lat);
        return new Vector3f(c * Mth.cos(lon), Mth.sin(lat), c * Mth.sin(lon)).mul(RADIUS * 0.985f);
    }

    // --- Voute ---

    /** Teinte du ciel du biome sous la camera (couleur de ciel des biomes), relue a chaque image. */
    private static float tintR = 0.75f, tintG = 0.54f, tintB = 0.85f;
    /** Part de la lumiere claire des recifs (voir {@link ReefLight}), relue a chaque image. */
    private static float reefs;

    /** Couleur de la voute selon la hauteur e (-1 en bas, 1 au zenith), en 0..1 : teinte du biome, plus sombre en haut et en bas. */
    private static void skyColor(float e, float lon, float seconds, float glow, float[] out) {
        final float wave = 1f + 0.07f * Mth.sin(lon * 3f + seconds * 0.15f) + 0.05f * Mth.sin(lon * 7f - seconds * 0.25f);
        final float k = e >= 0f ? Mth.lerp((float) Math.pow(e, 0.6), 0.72f, 0.26f) : Mth.lerp((float) Math.pow(-e, 0.5), 0.72f, 0.06f);
        final float g = glow * wave * k;
        out[0] = Math.min(1f, tintR * g);
        out[1] = Math.min(1f, tintG * g);
        out[2] = Math.min(1f, tintB * g);
        if (reefs > 0f) {
            ReefLight.sky(out, e, wave, reefs);
        }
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

    static float hash(int i, int salt) {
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
        final float start = hash(k, 5) * Mth.TWO_PI + seconds * (0.04f + hash(k, 6) * 0.08f) * (k % 2 == 0 ? 1f : -1f);
        final float width = 0.012f + hash(k, 7) * 0.02f;
        final float breathe = 0.6f + 0.4f * Mth.sin(seconds * (0.4f + hash(k, 8) * 0.5f) + k);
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
            final float twinkle = 0.5f + 0.5f * Mth.sin(seconds * (1.2f + hash(i, 13) * 4f) + hash(i, 14) * 20f);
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
