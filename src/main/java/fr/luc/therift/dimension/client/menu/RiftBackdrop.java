package fr.luc.therift.dimension.client.menu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.client.RiftMesh;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Decor de l'ecran titre : un dirigeable entre dans une grande faille, entre les iles (maquette validee par Luc, 27 decembre 2026). Le decor
 * est une pile d'images transparentes placees dans un cadre de 1920 x 1080, qui glissent avec la souris et flottent. La vitesse suit l'option
 * de Minecraft « Vitesse de defilement du panorama » : a zero, rien ne bouge.
 */
public final class RiftBackdrop {
    private static final float W = 1920, H = 1080, RX = 1330, RY = 470;

    /** x, y, taille dans le cadre ; glissement avec la souris, flottement (pixels, secondes, decalage), balancement (degres). */
    private record Sprite(ResourceLocation id, int x, int y, int w, int h, float slide, float bob, float period, float shift, float sway) {
        Sprite(String name, int x, int y, int w, int h, float slide, float bob, float period, float shift, float sway) {
            this(texture(name), x, y, w, h, slide, bob, period, shift, sway);
        }
    }

    private static final Sprite[] FAR = {
            new Sprite("far_1", 557, 390, 112, 117, 8, 2, 11, 0, 0),
            new Sprite("far_2", 799, 468, 89, 100, 8, 2, 13, 2, 0),
            new Sprite("far_3", 1723, 275, 126, 105, 8, 3, 12, 4, 0),
            new Sprite("far_4", 987, 267, 69, 92, 8, 2, 10, 1, 0),
            new Sprite("far_5", 1555, 546, 81, 97, 8, 2, 12, 5, 0),
            new Sprite("far_6", 168, 514, 133, 120, 7, 2, 14, 3, 0)
    };
    private static final Sprite[] CLOSE = {
            new Sprite("mid_1", 1619, 637, 421, 399, 20, 4, 15, 1, 0),
            new Sprite("mid_2", 1073, 725, 185, 244, 17, 5, 12, 3, 0),
            new Sprite("whale", 1527, 108, 291, 150, 13, 12, 9, 2, 2.2f),
            new Sprite("airship", 696, 358, 532, 266, 16, 7, 8, 0, 0.8f),
            new Sprite("near_1", 732, 903, 1074, 267, 36, 0, 10, 0, 0),
            new Sprite("near_2", 1613, 946, 427, 224, 40, 0, 10, 0, 0)
    };
    /** Etoiles sur une grille de 480 x 270 : x | y << 9. */
    private static final int[] STARS = {
            3951, 5954, 6302, 6953, 9304, 9955, 10606, 12957, 15959, 16610, 17261, 18260, 18911, 19612, 20611, 21913, 23613, 25566, 27266, 28568,
            29567, 30268, 31570, 31918, 32569, 33220, 33921, 36222, 37922, 39224, 40874, 42877, 43225, 43876, 44577, 45228, 46878, 47529, 50531, 51232,
            52181, 52231, 54184, 55183, 57186, 58836, 58886, 60536, 61838, 62539, 64189, 64840, 65491, 66490, 67191, 68493, 70844, 72494, 73145, 73846,
            76147, 76848, 79800, 80799, 81500, 82151, 82802, 83150, 83801, 84502, 86803, 87454, 88155, 89154, 89805, 90456, 91157, 93458, 94109, 95108,
            95809, 96460, 97111, 98110, 98761, 100461, 101112, 101763, 103463, 104114, 104765, 105416, 106415, 107116, 107767, 108418, 109417, 110118, 111768, 112419,
            113070, 114770, 116072, 116773, 117722, 117772, 118423, 119074, 119725, 120724, 121425, 122727, 123726, 124377, 124427, 126077, 126728, 127379, 128080, 129079,
            129730, 130381, 131032, 133383, 134034, 134382, 135033, 135734, 136385, 138035
    };
    private static final ResourceLocation SKY = texture("sky"), RAYS = texture("rays"), HALO = texture("halo"), SHADE = texture("shade");
    /** Faille : le vrai dessin du jeu, un peu de biais. Taille en blocs, taille d'un bloc a l'ecran, tour (radians), forme, couleur. */
    private static final float RIFT_WIDE = 25, RIFT_HIGH = 58, RIFT_SCALE = 13.2f, RIFT_TURN = -0.42f;
    private static final int RIFT_SEED = 3, RIFT_COLOR = 0xB44CFF;

    private static double time;
    private static float slideX, slideY;
    private static long last;

    private RiftBackdrop() {
    }

    static ResourceLocation texture(String name) {
        return TheRift.id("textures/gui/title/" + name + ".png");
    }

    /** Heure du decor, en secondes. */
    static double time() {
        return time;
    }

    public static void draw(GuiGraphics g, int width, int height) {
        final Minecraft mc = Minecraft.getInstance();
        final double speed = mc.options.panoramaSpeed().get();
        final long now = Util.getMillis();
        final float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        final float mx = (float) Mth.clamp(mc.mouseHandler.xpos() / Math.max(1, mc.getWindow().getScreenWidth()) * 2 - 1, -1, 1);
        final float my = (float) Mth.clamp(mc.mouseHandler.ypos() / Math.max(1, mc.getWindow().getScreenHeight()) * 2 - 1, -1, 1);
        final float ease = 1 - (float) Math.exp(-dt * 3), reach = (float) Math.min(1, speed);
        slideX += (mx * reach - slideX) * ease;
        slideY += (my * reach - slideY) * ease;
        time += dt * speed;
        paint(g, width, height, time, slideX, slideY);
    }

    /** Dessine le decor a cette heure, la souris etant en (mx, my), de -1 a 1. */
    static void paint(GuiGraphics g, int width, int height, double t, float mx, float my) {
        g.flush();
        final float s = Math.max(width / W, height / H);
        // ecran plus etroit que 16:9 : on coupe surtout a gauche, pour garder la faille
        final float x0 = Mth.clamp(width * RX / W - RX * s, width - W * s, 0), y0 = (height - H * s) / 2;
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().scale(s, s, 1);
        final Matrix4f m = g.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        quad(m, SKY, -48 - mx * 6, -27 - my * 4, 2016, 1134, 0, 1);
        stars(m, t, -mx * 6, -my * 4);
        final float rx = -mx * 10, ry = -my * 7;
        glow(m, RAYS, RX - 918 + rx, RY - 918 + ry, 1836, 1836, (float) (t * 1.2 % 360), 1);
        for (Sprite sprite : FAR) {
            sprite(m, sprite, t, mx, my);
        }
        glow(m, HALO, RX - 430 + rx, RY - 540 + ry, 860, 1080, 0, 0.93f + 0.07f * Mth.cos((float) (t * 1.7 % Mth.TWO_PI)));
        rift(g, m, t, RX + rx, RY + 20 + ry, RIFT_SCALE, mx, my);
        for (Sprite sprite : CLOSE) {
            sprite(m, sprite, t, mx, my);
        }
        g.pose().popPose();
        // assombrit a gauche et en bas pour lire les textes ; multiplie, car le shader jette ce qui est presque transparent
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        quad(g.pose().last().pose(), SHADE, 0, 0, width, height, 0, 1);
        RenderSystem.defaultBlendFunc();

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    /** Lumiere ajoutee, moins forte la ou c'est deja clair : fond + image x (1 - 0,8 fond), en deux passes. */
    private static void glow(Matrix4f m, ResourceLocation id, float x, float y, float w, float h, float degrees, float light) {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE);
        quad(m, id, x, y, w, h, degrees, light);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ONE);
        quad(m, id, x, y, w, h, degrees, light * 0.2f);
        RenderSystem.defaultBlendFunc();
    }

    private static void sprite(Matrix4f m, Sprite s, double t, float mx, float my) {
        final float wave = Mth.sin((float) ((t / s.period + s.shift / 6) % 1 * Mth.TWO_PI));
        final float lean = Mth.sin((float) ((t / s.period / 1.7 + s.shift / 6) % 1 * Mth.TWO_PI));
        quad(m, s.id, s.x - mx * s.slide, s.y - my * s.slide * 0.6f + wave * s.bob, s.w, s.h, lean * s.sway, 1);
    }

    static void stars(Matrix4f m, double t, float dx, float dy) {
        final BufferBuilder buffer = colors();
        for (int i = 0; i < STARS.length; i++) {
            final int x = (STARS[i] & 511) * 4, y = (STARS[i] >> 9) * 4;
            final float blink = 0.75f + 0.25f * Mth.sin((float) (t * (0.6 + RiftSwirl.hash(i, 3)) % Mth.TWO_PI) + i);
            square(buffer, m, x + dx, y + dy, 4, 0xFFEBFF, 0.7f * (1 - y / H) * blink);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** La faille du jeu, ouverte sur le monde normal et posee a plat. La souris deplace le regard : le paysage glisse dans l'ouverture. */
    static void rift(GuiGraphics g, Matrix4f m, double t, float x, float y, float scale, float mx, float my) {
        final Vec3 normal = new Vec3(Mth.sin(RIFT_TURN), 0, Mth.cos(RIFT_TURN));
        final Vec3 eye = new Vec3(16 + mx * 12, 4 - my * 9, RIFT_HIGH * 1.5);
        // epaisseur ecrasee, et derriere le reste de l'interface : la faille ecrit sa profondeur
        final Matrix4f place = new Matrix4f(m).translate(x, y, -40).scale(scale, -scale, 0.5f * scale / RIFT_SCALE);
        RiftMesh.draw(new RiftMesh.Look(RIFT_WIDE, RIFT_HIGH, RIFT_COLOR, normal, RIFT_SEED, 1, 0, false, (float) t, eye, true, true), place,
                g.bufferSource(), Glow.TYPE);
        g.flush();
        // etat attendu par la suite du decor
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** Lueur des bords de la faille, en addition. */
    private static final class Glow extends RenderType {
        static final RenderType TYPE = create("therift_title_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setCullState(NO_CULL).setLightmapState(NO_LIGHTMAP).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Glow(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup,
                     Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }

    private static BufferBuilder colors() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    private static void square(BufferBuilder buffer, Matrix4f m, float x, float y, float size, int rgb, float alpha) {
        final int color = Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb;
        buffer.addVertex(m, x, y, 0).setColor(color);
        buffer.addVertex(m, x, y + size, 0).setColor(color);
        buffer.addVertex(m, x + size, y + size, 0).setColor(color);
        buffer.addVertex(m, x + size, y, 0).setColor(color);
    }

    /** Image entiere, tournee autour de son milieu ; {@code light} multiplie sa couleur. */
    private static void quad(Matrix4f m, ResourceLocation id, float x, float y, float w, float h, float degrees, float light) {
        RenderSystem.setShaderTexture(0, id);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        final float cos = Mth.cos(degrees * Mth.DEG_TO_RAD), sin = Mth.sin(degrees * Mth.DEG_TO_RAD), cx = x + w / 2, cy = y + h / 2;
        for (int i = 0; i < 4; i++) {
            final float u = i < 2 ? 0 : 1, v = i == 1 || i == 2 ? 1 : 0, px = (u - 0.5f) * w, py = (v - 0.5f) * h;
            buffer.addVertex(m, cx + px * cos - py * sin, cy + px * sin + py * cos, 0).setUv(u, v).setColor(light, light, light, 1);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
