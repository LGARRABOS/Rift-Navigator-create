package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.luc.therift.TheRift;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

/** Plaque de pierre sertie de deux cristaux, au-dessus de la barre d'objets : les messages des donjons. Meme style que {@link BossBars}. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NoticeOverlay {
    private static final ResourceLocation TITLE = TheRift.id("title");
    private static final int WRAP = 260, LINE = 13, FADE_IN = 180, FADE_OUT = 500;
    private static final int EDGE = 0x100B16, BACK = 0x1A1424, STONE = 0x5B6470, PALE = 0x8A95A0, DARK = 0x3A414B;
    private static final int CRYSTAL = 0x2FB4DA, GLOW = 0xBDF6FF, TEXT = 0xD6F0EE;
    @Nullable
    private static Component text;
    private static long since, until;

    private static final List<Component> LATER = new ArrayList<>();

    private NoticeOverlay() {
    }

    /** Une cinematique commence : la plaque en cours reviendra apres. */
    static void hold() {
        if (text != null && Util.getMillis() < until && !LATER.contains(text)) {
            LATER.addFirst(text);
        }
        text = null;
        until = 0;
    }

    public static void show(Component message) {
        final long now = Util.getMillis();
        if (SceneHold.active()) {
            // pendant une cinematique, personne ne la lirait : elle attend la fin
            if (LATER.size() < 6 && !LATER.contains(message)) {
                LATER.add(message);
            }
            return;
        }
        // le meme message, ou un autre a la suite : la plaque reste, sans clignoter
        if (now >= until) {
            since = now;
        }
        text = message.copy().withStyle(style -> style.withFont(TITLE));
        until = now + 1800 + 45L * message.getString().length() + FADE_OUT;
    }

    @SubscribeEvent
    public static void layers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, TheRift.id("notice"), (graphics, delta) -> draw(graphics));
    }

    private static void draw(GuiGraphics g) {
        final Minecraft mc = Minecraft.getInstance();
        final long now = Util.getMillis();
        if (mc.level == null) {
            LATER.clear();
        } else if (!LATER.isEmpty() && now >= until && !SceneHold.active()) {
            show(LATER.removeFirst());
        }
        if (text == null || now >= until || mc.level == null) {
            text = null;
            return;
        }
        if (mc.options.hideGui) {
            return;
        }
        final float alpha = Math.min(Mth.clamp((now - since) / (float) FADE_IN, 0, 1), Mth.clamp((until - now) / (float) FADE_OUT, 0, 1));
        final int a = (int) (alpha * 255) << 24;
        // sous une opacite de 4, le texte serait dessine plein
        if (a >>> 24 < 8) {
            return;
        }
        // les lettres de cette police montent de quatre pixels au-dessus de leur ligne
        final Font font = mc.font;
        final List<FormattedCharSequence> lines = font.split(text, Math.min(WRAP, g.guiWidth() - 60));
        int widest = 40;
        for (FormattedCharSequence line : lines) {
            widest = Math.max(widest, font.width(line));
        }
        final int w = widest + 32, h = lines.size() * LINE + 10, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 66 - h;
        RenderSystem.enableBlend();
        plate(g, x, y, w, h, a);
        for (int i = 0; i < lines.size(); i++) {
            final int tx = x + (w - font.width(lines.get(i))) / 2, ty = y + 10 + i * LINE;
            for (int[] side : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                g.drawString(font, lines.get(i), tx + side[0], ty + side[1], a | EDGE, false);
            }
            g.drawString(font, lines.get(i), tx, ty, a | TEXT, false);
        }
        RenderSystem.disableBlend();
    }

    private static void plate(GuiGraphics g, int x, int y, int w, int h, int a) {
        // contour, pierre biseautee, fond ; les coins sont rognes d'un pixel
        g.fill(x + 1, y, x + w - 1, y + h, a | EDGE);
        g.fill(x, y + 1, x + 1, y + h - 1, a | EDGE);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, a | EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, a | STONE);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, a | PALE);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, a | DARK);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, a | EDGE);
        g.fill(x + 4, y + 4, x + w - 4, y + h - 4, a | BACK);
        for (int k = x + 24; k < x + w - 14; k += 22) {
            // joints des pierres
            g.fill(k, y + 1, k + 1, y + 3, a | DARK);
            g.fill(k - 9, y + h - 3, k - 8, y + h - 1, a | EDGE);
        }
        gem(g, x + 1, y + h / 2, a);
        gem(g, x + w - 2, y + h / 2, a);
    }

    /** Losange de cristal de 9 pixels sur 13, a cheval sur le bord. */
    private static void gem(GuiGraphics g, int cx, int cy, int a) {
        for (int dy = -6; dy <= 6; dy++) {
            final int half = (6 - Math.abs(dy)) * 2 / 3;
            g.fill(cx - half - 1, cy + dy, cx + half + 2, cy + dy + 1, a | EDGE);
            if (Math.abs(dy) < 6) {
                g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, a | (dy > 1 ? 0x1B7FA6 : CRYSTAL));
            }
        }
        g.fill(cx - 1, cy - 3, cx + 1, cy, a | GLOW);
    }
}
