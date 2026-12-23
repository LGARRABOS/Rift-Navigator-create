package fr.luc.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Habillage des ecrans dans l'esprit de Create : bandeau laiton, panneau gris biseaute, rails en damier,
 * champs gris clair, pied clair, zone sombre et apercu 3D du bloc a cote de la fenetre. Tout est dessine en
 * aplats (aucune texture de Create n'est copiee) avec la palette relevee sur ses ecrans.
 */
public final class CreateStyle {

    public static final int OUTLINE = 0xFF000000;
    public static final int BRASS_LIGHT = 0xFFFFEB8C;
    public static final int BRASS = 0xFFE4B763;
    public static final int BRASS_SHADOW = 0xFF592424;
    /** Couleur des textes poses sur le laiton (titres). */
    public static final int TITLE = 0xFF592424;
    public static final int PANEL = 0xFF575757;
    public static final int PANEL_LIGHT = 0xFF6F6F6F;
    public static final int PANEL_DARK = 0xFF393939;
    public static final int RAIL_A = 0xFF492F17;
    public static final int RAIL_B = 0xFF3A2411;
    public static final int FIELD_SHADOW = 0xFF373737;
    public static final int FIELD = 0xFF8B8B8B;
    public static final int FIELD_STRIPE = 0xFFA3A3A3;
    public static final int FIELD_LIGHT = 0xFFFFFFFF;
    public static final int FOOTER = 0xFFC6C6C6;
    public static final int FOOTER_SHADOW = 0xFF555555;
    public static final int DARK = 0xFF353434;
    public static final int DARK_LINE = 0xFF4A4848;
    /** Textes. */
    public static final int TEXT = 0xFFEEEEEE;
    public static final int TEXT_DIM = 0xFFB0B0B0;
    public static final int TEXT_ON_LIGHT = 0xFF3F3F3F;
    public static final int GOOD = 0xFF7BE07B;
    public static final int BAD = 0xFFFF6E6E;
    public static final int WARN = 0xFFFFC24A;
    public static final int RIFT = 0xFFD9A2FF;

    /** Hauteur du bandeau de titre et du pied. */
    public static final int HEADER_H = 16;
    public static final int FOOTER_H = 26;

    private CreateStyle() {
    }

    /** Fenetre complete : bandeau laiton avec titre, panneau, pied clair. */
    public static void window(GuiGraphics g, Font font, int x, int y, int w, int h, Component title) {
        // Bandeau.
        g.fill(x, y, x + w, y + HEADER_H, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + HEADER_H - 1, BRASS);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, BRASS_LIGHT);
        g.fill(x + 1, y + HEADER_H - 2, x + w - 1, y + HEADER_H - 1, BRASS_SHADOW);
        g.drawString(font, title, x + (w - font.width(title)) / 2, y + 4, TITLE, false);
        // Corps.
        final int by = y + HEADER_H;
        final int fy = y + h - FOOTER_H;
        g.fill(x + 1, by, x + w - 1, fy, OUTLINE);
        bevel(g, x + 2, by, x + w - 2, fy, PANEL, PANEL_LIGHT, PANEL_DARK);
        // Pied.
        footer(g, x, fy, w);
    }

    /** Pied clair, comme la barre de validation des ecrans de Create. */
    public static void footer(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + FOOTER_H, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + FOOTER_H - 1, FOOTER);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, FIELD_LIGHT);
        g.fill(x + 1, y + FOOTER_H - 2, x + w - 1, y + FOOTER_H - 1, FOOTER_SHADOW);
    }

    /** Rectangle biseaute : clair en haut a gauche, sombre en bas a droite. */
    public static void bevel(GuiGraphics g, int x0, int y0, int x1, int y1, int body, int light, int dark) {
        g.fill(x0, y0, x1, y1, body);
        g.fill(x0, y0, x1, y0 + 1, light);
        g.fill(x0, y0, x0 + 1, y1, light);
        g.fill(x0, y1 - 1, x1, y1, dark);
        g.fill(x1 - 1, y0, x1, y1, dark);
    }

    /** Rail en damier brun, comme les bords des ecrans de Create. */
    public static void rail(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, RAIL_A);
        for (int y = y0; y < y1; y++) {
            for (int x = x0 + ((y - y0) & 1); x < x1; x += 2) {
                g.fill(x, y, x + 1, y + 1, RAIL_B);
            }
        }
    }

    /** Zone sombre en creux (radar, listes). */
    public static void inset(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, OUTLINE);
        bevel(g, x0, y0, x1, y1, DARK, PANEL_DARK, PANEL_LIGHT);
    }

    /** Champ gris clair (ligne de liste, valeur). */
    public static void field(GuiGraphics g, int x0, int y0, int x1, int y1, boolean highlighted) {
        g.fill(x0, y0, x1, y1, highlighted ? BRASS : FIELD);
        g.fill(x0, y0, x1, y0 + 1, FIELD_SHADOW);
        g.fill(x0, y0, x0 + 1, y1, FIELD_SHADOW);
        g.fill(x0 + 1, y0 + 1, x1, y0 + 2, highlighted ? BRASS_LIGHT : FIELD_STRIPE);
        g.fill(x0, y1 - 1, x1, y1, FIELD_LIGHT);
        g.fill(x1 - 1, y0, x1, y1, FIELD_LIGHT);
    }

    /** Barre de progression : creux sombre, remplissage colore avec un reflet. */
    public static void progress(GuiGraphics g, int x0, int y0, int x1, int y1, float value, int color) {
        g.fill(x0, y0, x1, y1, OUTLINE);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, DARK);
        final int fill = x0 + 1 + (int) ((x1 - x0 - 2) * Math.max(0f, Math.min(1f, value)));
        if (fill > x0 + 1) {
            g.fill(x0 + 1, y0 + 1, fill, y1 - 1, color);
            g.fill(x0 + 1, y0 + 1, fill, y0 + 2, 0x60FFFFFF);
        }
    }

    /** Emplacement d'objet (18 x 18, l'objet a +1, +1). */
    public static void slot(GuiGraphics g, int x, int y, boolean accent) {
        g.fill(x, y, x + 18, y + 18, accent ? 0xFF6B4A8A : FIELD_SHADOW);
        g.fill(x + 1, y + 1, x + 18, y + 18, FIELD_LIGHT);
        g.fill(x + 1, y + 1, x + 17, y + 17, accent ? 0xFF8E79A6 : FIELD);
    }

    /** Apercu 3D du bloc, a droite de la fenetre, comme les ecrans de gare de Create. */
    public static void blockPreview(GuiGraphics g, BlockState state, int x, int y, float scale) {
        final PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 100);
        pose.scale(scale, scale, scale);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-22));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(63));
        GuiGameElement.of(state).render(g);
        pose.popPose();
    }

    /**
     * Texte affiche en entier dans une largeur donnee : passe a la ligne, puis reduit l'echelle s'il depasse
     * {@code maxLines}.
     *
     * @return hauteur occupee, en pixels
     */
    public static int fitted(GuiGraphics g, Font font, Component text, int x, int y, int width, int maxLines, int color,
                             float maxScale) {
        float scale = maxScale;
        List<FormattedCharSequence> lines = font.split(text, (int) (width / scale));
        while (lines.size() > maxLines && scale > 0.5f) {
            scale -= 0.05f;
            lines = font.split(text, (int) (width / scale));
        }
        final int count = Math.min(maxLines, lines.size());
        final PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1f);
        for (int i = 0; i < count; i++) {
            g.drawString(font, lines.get(i), 0, i * 10, color, false);
        }
        pose.popPose();
        return Math.round(count * 10 * scale);
    }

    /** Texte reduit (etiquettes du radar). */
    public static void small(GuiGraphics g, Font font, Component text, int x, int y, int color, float scale) {
        final PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1f);
        g.drawString(font, text, 0, 0, color, false);
        pose.popPose();
    }
}
