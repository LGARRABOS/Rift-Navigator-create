package fr.luc.therift.dimension.client;

import fr.luc.therift.dimension.machine.MachineKind;
import fr.luc.therift.dimension.machine.MachineMenu;
import fr.luc.therift.dimension.machine.ProcessorBlockEntity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/** Ecran commun des machines de faille : aplats violets, jauge d'energie a gauche, avancement, ligne d'etat. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int EDGE = 0xFF0E0916, PANEL = 0xFF2B2140, LIGHT = 0xFF4A3A6B, DARK = 0xFF1A1328;
    private static final int SLOT = 0xFF17111F, GLOW = 0xFFB37BFF, GLOW_DARK = 0xFF6A35B8, TEXT = 0xFFE9DEFF, SOFT = 0xFFA796C6;
    private static final int BAR_X = 8, BAR_Y = 18, BAR_W = 10, BAR_H = 54, TANK_X = 112;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 178;
        inventoryLabelY = 85;
        titleLabelY = 5;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (isHovering(BAR_X, BAR_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            g.renderTooltip(font, Component.translatable("machine.therift.energy", uc(menu.energy()), uc(menu.capacity())), mouseX, mouseY);
        } else if (menu.kind() == MachineKind.MIXER && isHovering(TANK_X, BAR_Y, 14, BAR_H, mouseX, mouseY)) {
            final Component fluid = menu.fluidAmount() == 0 ? Component.translatable("machine.therift.tank.empty")
                    : menu.fluid().getFluidType().getDescription();
            g.renderTooltip(font, List.of(fluid, Component.literal(menu.fluidAmount() + " / " + ProcessorBlockEntity.TANK + " mB")),
                    Optional.empty(), mouseX, mouseY);
        }
    }

    private static String uc(int milli) {
        return String.format(Locale.ROOT, "%.2f", milli / 1000f);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        final int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, EDGE);
        box(g, x + 1, y + 1, imageWidth - 2, imageHeight - 2, PANEL, LIGHT, DARK);
        g.fill(x + 3, y + 15, x + imageWidth - 3, y + 16, GLOW_DARK);
        for (Slot slot : menu.slots) {
            box(g, x + slot.x - 1, y + slot.y - 1, 18, 18, SLOT, DARK, LIGHT);
        }
        // energie
        box(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H, SLOT, DARK, LIGHT);
        final int filled = menu.capacity() == 0 ? 0 : (int) ((long) (BAR_H - 2) * menu.energy() / menu.capacity());
        g.fillGradient(x + BAR_X + 1, y + BAR_Y + BAR_H - 1 - filled, x + BAR_X + BAR_W - 1, y + BAR_Y + BAR_H - 1, GLOW, GLOW_DARK);
        final MachineKind kind = menu.kind();
        if (kind.arrowX > 0) {
            arrow(g, x + kind.arrowX, y + 40, menu.progress());
        } else if (kind == MachineKind.DRILL) {
            box(g, x + 26, y + 40, 30, 6, SLOT, DARK, LIGHT);
            g.fill(x + 27, y + 41, x + 27 + Math.round(28 * menu.progress()), y + 45, GLOW);
        } else if (kind == MachineKind.CONDENSER) {
            box(g, x + 79, y + 57, 18, 5, SLOT, DARK, LIGHT);
            g.fill(x + 80, y + 58, x + 80 + Math.round(16 * menu.burning()), y + 61, 0xFFFF9A4D);
        }
        if (kind == MachineKind.MIXER) {
            tank(g, x + TANK_X, y + BAR_Y);
        }
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int topLeft, int bottomRight) {
        g.fill(x, y, x + w, y + h, bottomRight);
        g.fill(x, y, x + w - 1, y + h - 1, topLeft);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private static void arrow(GuiGraphics g, int x, int y, float progress) {
        final int width = 22;
        for (int i = 0; i < width; i++) {
            final int half = i < 14 ? 1 : 7 - (i - 14);
            g.fill(x + i, y + 4 - half, x + i + 1, y + 4 + half, i < progress * width ? GLOW : DARK);
        }
    }

    private void tank(GuiGraphics g, int x, int y) {
        box(g, x, y, 14, BAR_H, SLOT, DARK, LIGHT);
        if (menu.fluidAmount() <= 0) {
            return;
        }
        final Fluid fluid = menu.fluid();
        final IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(fluid);
        final TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(look.getStillTexture());
        final int tint = look.getTintColor();
        final int height = Math.max(1, (BAR_H - 2) * menu.fluidAmount() / ProcessorBlockEntity.TANK);
        final int bottom = y + BAR_H - 1;
        g.enableScissor(x + 1, bottom - height, x + 13, bottom);
        for (int dy = 16; dy < height + 16; dy += 16) {
            g.blit(x + 1, bottom - dy, 0, 16, 16, sprite, (tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, 1f);
        }
        g.disableScissor();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SOFT, false);
        final Component status = menu.status().text();
        final int color = switch (menu.status()) {
            case WORKING, AMBIENT, FULL -> 0xFF9BE8B0;
            case NO_ENERGY, OUTPUT_FULL, BLOCKED, BROKEN -> 0xFFFFB074;
            case IDLE, NO_RECIPE, NO_FLOW -> SOFT;
        };
        final int room = imageWidth - 16 - font.width(playerInventoryTitle);
        final String line = font.plainSubstrByWidth(status.getString(), room - 6);
        g.drawString(font, line, imageWidth - 8 - font.width(line), inventoryLabelY, color, false);
    }
}
