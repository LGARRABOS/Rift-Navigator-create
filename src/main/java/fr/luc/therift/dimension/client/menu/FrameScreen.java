package fr.luc.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Ecran plein cadre du mod ({@link JourneyScreen}, {@link WakingMapScreen}) : tout est place dans un cadre de 1920 x 1080 agrandi ou reduit a la
 * fenetre, en vrais pixels, donc la taille d'interface de Minecraft ne change rien. Ciel de The Rift, panneaux de verre violet et textes.
 */
abstract class FrameScreen extends Screen {
    protected static final ResourceLocation TITLE = TheRift.id("title");
    protected static final float W = 1920, H = 1080;
    protected static final int GOLD = 0xFFD678, BRASS = 0xE4B763, PALE = 0xE2D4F6, SOFT = 0xBEAAE0, DARK = 0x180A2C, PINK = 0xEC9CFF, PURPLE = 0x4A2E78;

    protected record Hit(float x, float y, float w, float h, Runnable action) {
        boolean at(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    /** Fenetre, en vrais pixels, et taille d'un pixel du cadre. */
    protected int ww, wh;
    protected float s;
    /** Secondes d'animation du decor. */
    protected double time;
    protected GuiGraphics g;
    protected Matrix4f m;

    protected FrameScreen(Component title) {
        super(title);
    }

    protected double mouseX() {
        return minecraft.mouseHandler.xpos() * ww / Math.max(1, minecraft.getWindow().getScreenWidth());
    }

    protected double mouseY() {
        return minecraft.mouseHandler.ypos() * wh / Math.max(1, minecraft.getWindow().getScreenHeight());
    }

    protected void measure() {
        ww = minecraft.getWindow().getWidth();
        wh = minecraft.getWindow().getHeight();
        s = Math.min(ww / W, wh / H);
    }

    protected void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
    }

    /** Debut du dessin, en vrais pixels ; {@link #end} ensuite. */
    protected void begin() {
        final float gui = (float) minecraft.getWindow().getGuiScale();
        g.pose().pushPose();
        g.pose().scale(1 / gui, 1 / gui, 1);
        m = g.pose().last().pose();
        state();
    }

    protected void end() {
        g.pose().popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    protected static void state() {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    protected float wave(double period, double shift) {
        return Mth.sin((float) ((time / period + shift) % 1 * Mth.TWO_PI));
    }

    /** Ciel de The Rift, decale d'autant de pixels du cadre. */
    protected void sky(float shiftX, float shiftY) {
        final float k = Math.max(ww / W, wh / H), dx = shiftX * k, dy = shiftY * k;
        RenderSystem.setShaderTexture(0, JourneyArt.SKY);
        final float w = 2016 * k, h = 1134 * k;
        JourneyArt.quad(m, (ww - w) / 2 + dx, (wh - h) / 2 + dy, w, h, 0, 0, 1, 1, 0, 0.62f, 0.62f, 0.62f, 1);
        g.pose().pushPose();
        g.pose().translate((ww - W * k) / 2 + dx, (wh - H * k) / 2 + dy, 0);
        g.pose().scale(k, k, 1);
        RiftBackdrop.stars(g.pose().last().pose(), time, 0, 0);
        g.pose().popPose();
        JourneyArt.shade(m, JourneyArt.VIGNETTE, 0, 0, ww, wh);
    }

    // ------------------------------------------------------------------ outils

    protected static int mix(int a, int b, float t) {
        int out = 0;
        for (int c = 0; c < 24; c += 8) {
            out |= (int) Mth.lerp(t, a >> c & 255, b >> c & 255) << c;
        }
        return out;
    }

    protected static BufferBuilder colors() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    protected void box(BufferBuilder buffer, float x, float y, float w, float h, int rgb, int alpha) {
        final int color = alpha << 24 | rgb;
        buffer.addVertex(m, x, y, 0).setColor(color);
        buffer.addVertex(m, x, y + h, 0).setColor(color);
        buffer.addVertex(m, x + w, y + h, 0).setColor(color);
        buffer.addVertex(m, x + w, y, 0).setColor(color);
    }

    protected void line(float x, float y, float w) {
        final BufferBuilder buffer = colors();
        box(buffer, x, Math.round(y), w, Math.max(1, Math.round(2 * s)), 0x6E4EA0, 255);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Verre violet a coins de laiton, comme les boutons du menu. */
    protected void panel(float x, float y, float w, float h, float alpha, int corner) {
        x = Math.round(x);
        y = Math.round(y);
        w = Math.round(w);
        h = Math.round(h);
        final float e = Math.max(1, Math.round(2 * s)), l = 7 * e;
        final BufferBuilder buffer = colors();
        box(buffer, x, y, w, h, 0x0E061E, (int) (255 * alpha));
        box(buffer, x + e, y + e, w - 2 * e, h - 2 * e, PURPLE, (int) (255 * alpha));
        box(buffer, x + 2 * e, y + 2 * e, w - 4 * e, h - 4 * e, 0x1B0E34, (int) (255 * alpha));
        for (int i = 0; i < 4; i++) {
            final boolean r = (i & 1) == 1, b = i > 1;
            box(buffer, r ? x + w - l : x, b ? y + h - e : y, l, e, corner, 255);
            box(buffer, r ? x + w - e : x, b ? y + h - l : y, e, l, corner, 255);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Taille d'un pixel de texte : un nombre entier de vrais pixels, jamais illisible. */
    protected float px(float size) {
        return size < 2 ? size * Math.max(2, Math.round(2 * s)) / 2f : Math.max(2, Math.round(size * s));
    }

    protected static Component title(Component text) {
        return text.copy().withStyle(style -> style.withFont(TITLE));
    }

    protected void text(Component text, float x, float y, float size, int color, int shadow, float align) {
        final boolean tall = TITLE.equals(text.getStyle().getFont());
        // la police des titres depasse de quatre pixels au-dessus de la ligne
        text(text.getVisualOrderText(), x, y + (tall ? 4 * px(size) : 0), size, color, shadow, align);
    }

    protected void text(String text, float x, float y, float size, int color, int shadow, float align, Object ignored) {
        text(Component.literal(text).getVisualOrderText(), x, y, size, color, shadow, align);
    }

    protected void text(FormattedCharSequence text, float x, float y, float size, int color, int shadow, float align) {
        final float k = px(size);
        g.pose().pushPose();
        g.pose().translate(Math.round(x - (font.width(text) - 1) * k * align), Math.round(y), 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, text, 1, 1, 0xFF000000 | shadow, false);
        g.drawString(font, text, 0, 0, 0xFF000000 | color, false);
        g.pose().popPose();
        g.flush();
        state();
    }
}
