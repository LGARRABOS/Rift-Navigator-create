package fr.luc.therift.navigation.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.network.BannerPayload;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Annonce au milieu de l'ecran, a la place et a la taille des sous-titres de Minecraft. Ceux-ci ne reviennent pas a la
 * ligne : un nom de vaisseau un peu long etait coupe des deux cotes. Ici le texte va a la ligne, puis se reduit s'il
 * faut plus de deux lignes.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftBanner {
    private static final int FADE_IN = 200, FADE_OUT = 400;

    private static Component text;
    private static long start, end;

    private RiftBanner() {
    }

    public static void show(BannerPayload payload) {
        final long now = Util.getMillis();
        // Compte a rebours : la ligne suivante remplace la precedente sans refaire le fondu.
        start = text != null && now < end ? now - FADE_IN : now;
        text = payload.text();
        end = now + payload.ticks() * 50L + FADE_OUT;
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.TITLE, TheRift.id("banner"), RiftBanner::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        final Minecraft mc = Minecraft.getInstance();
        final long now = Util.getMillis();
        if (text == null || mc.options.hideGui) {
            return;
        }
        if (now >= end || mc.level == null) {
            text = null;
            return;
        }
        final float shown = Math.min((now - start) / (float) FADE_IN, (end - now) / (float) FADE_OUT);
        final int alpha = Mth.clamp((int) (shown * 255), 0, 255);
        if (alpha < 8) {
            return;
        }
        final int room = graphics.guiWidth() - 24;
        float scale = 2.0f;
        List<FormattedCharSequence> lines = mc.font.split(text, (int) (room / scale));
        while (lines.size() > 2 && scale > 1.0f) {
            scale -= 0.25f;
            lines = mc.font.split(text, (int) (room / scale));
        }
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2.0f, graphics.guiHeight() / 2.0f + 10, 0);
        graphics.pose().scale(scale, scale, 1.0f);
        int y = 0;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(mc.font, line, -mc.font.width(line) / 2, y, alpha << 24 | 0xFFFFFF, true);
            y += mc.font.lineHeight + 1;
        }
        graphics.pose().popPose();
    }
}
