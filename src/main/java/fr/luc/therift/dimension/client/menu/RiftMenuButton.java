package fr.luc.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.luc.therift.TheRift;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Bouton de verre violet a coins de laiton : une image par taille, etat normal en haut, survole en bas. */
final class RiftMenuButton extends Button {
    private static final ResourceLocation TITLE = TheRift.id("title");
    private final ResourceLocation texture;
    /** Texte dessine, null pour un bouton a icone. Le message reste celui de Minecraft, pour la narration et les autres mods. */
    private final Component label;
    /** Debut du texte, ou -1 pour le centrer. */
    private int textX = -1;

    RiftMenuButton(int x, int y, int width, int height, String texture, Component message, Component label, OnPress press) {
        super(x, y, width, height, message, press, DEFAULT_NARRATION);
        this.texture = TheRift.id("textures/gui/title/button_" + texture + ".png");
        this.label = label == null ? null : label.copy().withStyle(style -> style.withFont(TITLE));
    }

    RiftMenuButton textAt(int x) {
        textX = x;
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (alpha < 0.02f) {
            return;
        }
        final boolean lit = active && isHoveredOrFocused();
        final float shade = active ? 1 : 0.55f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(shade, shade, shade, alpha);
        g.blit(texture, getX(), getY(), 0, lit ? height : 0, width, height, width, height * 2);
        g.setColor(1, 1, 1, 1);
        if (label != null) {
            final Font font = Minecraft.getInstance().font;
            final int start = textX < 0 ? 5 : textX, wide = font.width(label) - 1, room = width - start - 5;
            final float scale = Math.min(1, room / (float) wide);
            final float x = textX < 0 ? (int) ((width - wide * scale) / 2) : start;
            g.pose().pushPose();
            g.pose().translate(getX() + x, getY() + height / 2f - 2 * scale - (scale == 1 ? 0.5f : 0), 0);
            g.pose().scale(scale, scale, 1);
            text(g, font, label, 0, 0, active ? lit ? 0xFFF4FF : 0xEEDCFF : 0x9A8CAE, 0x180A2C, alpha);
            g.pose().popPose();
        }
        RenderSystem.disableBlend();
    }

    /** Texte cerne, comme les noms des boss. */
    static void text(GuiGraphics g, Font font, Component text, int x, int y, int color, int edge, float alpha) {
        final int a = Mth.clamp((int) (alpha * 255), 5, 255) << 24;
        for (int[] side : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}}) {
            g.drawString(font, text, x + side[0], y + side[1], a | edge, false);
        }
        g.drawString(font, text, x, y, a | color, false);
    }
}
