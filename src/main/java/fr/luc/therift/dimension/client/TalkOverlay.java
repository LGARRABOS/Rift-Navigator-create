package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.network.TalkPayload;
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

import javax.annotation.Nullable;
import java.util.List;

/** Un habitant parle : son portrait, son nom et sa phrase, au-dessus de la barre d'objets. Le jeu continue. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class TalkOverlay {
    private static final ResourceLocation TITLE = TheRift.id("title");
    private static final int WRAP = 230, LINE = 10, FACE = 48, FADE = 200, LETTER = 22;
    private static final int GOLD = 0xFFD678, PALE = 0xE2D4F6, DARK = 0x180A2C;
    @Nullable
    private static TalkPayload said;
    private static long since, until;

    private TalkOverlay() {
    }

    public static ResourceLocation portrait(String folk) {
        return TheRift.id("textures/gui/town/portrait/" + folk + ".png");
    }

    public static void show(TalkPayload payload) {
        said = payload;
        since = Util.getMillis();
        until = since + 2600 + 60L * payload.line().getString().length();
    }

    @SubscribeEvent
    static void layers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, TheRift.id("talk"), (graphics, delta) -> draw(graphics));
    }

    private static void draw(GuiGraphics g) {
        final Minecraft mc = Minecraft.getInstance();
        final long now = Util.getMillis();
        if (said == null || now >= until || mc.level == null) {
            said = null;
            return;
        }
        if (mc.options.hideGui) {
            return;
        }
        final float alpha = Math.min(Mth.clamp((now - since) / (float) FADE, 0, 1), Mth.clamp((until - now) / (float) FADE, 0, 1));
        final int a = (int) (alpha * 255) << 24;
        if (a >>> 24 < 8) {
            return;
        }
        final Font font = mc.font;
        final List<FormattedCharSequence> lines = font.split(said.line(), Math.min(WRAP, g.guiWidth() - FACE - 50));
        final int w = FACE + 26 + Math.min(WRAP, g.guiWidth() - FACE - 50), h = Math.max(FACE + 12, 28 + lines.size() * LINE), x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 62 - h;
        RenderSystem.enableBlend();
        g.fill(x, y, x + w, y + h, a | 0x0E061E);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, a | 0x4A2E78);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, (int) (alpha * 235) << 24 | 0x1B0E34);
        for (int i = 0; i < 4; i++) {
            final int cx = (i & 1) == 0 ? x : x + w - 6, cy = i < 2 ? y : y + h - 1;
            g.fill(cx, cy, cx + 6, cy + 1, a | 0xE4B763);
            g.fill((i & 1) == 0 ? x : x + w - 1, i < 2 ? y : y + h - 6, (i & 1) == 0 ? x + 1 : x + w, i < 2 ? y + 6 : y + h, a | 0xE4B763);
        }
        g.setColor(1, 1, 1, alpha);
        g.blit(portrait(said.folk()), x + 6, y + 6, FACE, FACE, 0, 0, 96, 96, 96, 96);
        g.setColor(1, 1, 1, 1);
        g.drawString(font, Component.translatable("resident.therift." + said.folk()).withStyle(style -> style.withFont(TITLE)), x + FACE + 14, y + 11, a | GOLD, false);
        // les lettres arrivent une a une, comme une voix
        int left = (int) ((now - since) / LETTER);
        for (int i = 0; i < lines.size() && left > 0; i++) {
            final int[] count = {left};
            final FormattedCharSequence line = lines.get(i);
            final FormattedCharSequence shown = sink -> {
                final int[] seen = {0};
                line.accept((index, style, code) -> seen[0]++ < count[0] && sink.accept(index, style, code));
                return true;
            };
            final int[] size = {0};
            line.accept((index, style, code) -> {
                size[0]++;
                return true;
            });
            g.drawString(font, shown, x + FACE + 15, y + 25 + i * LINE, a | DARK, false);
            g.drawString(font, shown, x + FACE + 14, y + 24 + i * LINE, a | PALE, false);
            left -= size[0];
        }
        RenderSystem.disableBlend();
    }
}
