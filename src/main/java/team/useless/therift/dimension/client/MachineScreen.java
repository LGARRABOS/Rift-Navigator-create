package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.machine.MachineKind;
import team.useless.therift.dimension.machine.MachineMenu;
import team.useless.therift.dimension.machine.ProcessorBlockEntity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/**
 * Shared screen of the rift machines, in the spirit of Create like the console: brass header, grey panel, light footer for
 * the inventory. Palette of navigation.client.CreateStyle, copied because the dimension does not import the navigation.
 */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int OUTLINE = 0xFF000000, BRASS_LIGHT = 0xFFFFEB8C, BRASS = 0xFFE4B763, BRASS_SHADOW = 0xFF592424;
    private static final int PANEL = 0xFF575757, PANEL_LIGHT = 0xFF6F6F6F, PANEL_DARK = 0xFF393939, DARK = 0xFF353434;
    private static final int SLOT = 0xFF8B8B8B, SLOT_SHADOW = 0xFF373737, SLOT_EDGE = 0xFF7A7A7A;
    private static final int FOOTER = 0xFFC6C6C6, FOOTER_LIGHT = 0xFFFFFFFF, FOOTER_SHADOW = 0xFF555555;
    private static final int RIFT = 0xFFC58BFF, RIFT_DARK = 0xFF8A4FD0, PROGRESS = 0xFFFFD166, FIRE = 0xFFFF9A4D;
    private static final int GOOD = 0xFF7BE07B, WARN = 0xFFFFC24A, DIM = 0xFFB0B0B0;
    private static final ResourceLocation GEM = TheRift.id("textures/block/machine/port_violet.png");
    /** Bottom of the machine's panel, top of the footer holding the inventory. */
    private static final int PANEL_BOTTOM = 97, FOOTER_TOP = 98;
    private static final int GAUGE_Y = 20, GAUGE_H = 60, BAR_X = 8, BAR_W = 12, TANK_X = 112, TANK_W = 14;
    private static final int STATUS_X = 26, STATUS_Y = 83;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 190;
        titleLabelY = 4;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (isHovering(BAR_X, GAUGE_Y, BAR_W, GAUGE_H, mouseX, mouseY)) {
            g.renderTooltip(font, Component.translatable("machine.therift.energy", uc(menu.energy()), uc(menu.capacity())), mouseX, mouseY);
        } else if (menu.kind() == MachineKind.MIXER && isHovering(TANK_X, GAUGE_Y, TANK_W, GAUGE_H, mouseX, mouseY)) {
            final Component fluid = menu.fluidAmount() == 0 ? Component.translatable("machine.therift.tank.empty")
                    : menu.fluid().getFluidType().getDescription();
            g.renderTooltip(font, List.of(fluid, Component.literal(menu.fluidAmount() + " / " + ProcessorBlockEntity.TANK + " mB")),
                    Optional.empty(), mouseX, mouseY);
        } else if (overModel(mouseX, mouseY)) {
            final ItemStack model = menu.model();
            g.renderTooltip(font, font.split(model.isEmpty() ? Component.translatable("machine.therift.model.none")
                    : Component.translatable("machine.therift.model", model.getHoverName()), 190), mouseX, mouseY);
        }
    }

    private boolean overModel(double mouseX, double mouseY) {
        return menu.kind() == MachineKind.WORKSHOP && isHovering(MachineMenu.MODEL_X, MachineMenu.MODEL_Y, 16, 16, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!overModel(mouseX, mouseY)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        return true;
    }

    private static String uc(int milli) {
        return String.format(Locale.ROOT, "%.2f", milli / 1000f);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        final int x = leftPos, y = topPos;
        window(g, x, y, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            slot(g, x + slot.x - 1, y + slot.y - 1, slot.y > FOOTER_TOP ? FOOTER_LIGHT : SLOT_EDGE);
        }
        gauge(g, x + BAR_X, y + GAUGE_Y, BAR_W);
        final int filled = menu.capacity() == 0 ? 0 : (int) ((long) (GAUGE_H - 2) * menu.energy() / menu.capacity());
        final int bottom = y + GAUGE_Y + GAUGE_H - 1;
        g.fill(x + BAR_X + 2, bottom - filled, x + BAR_X + BAR_W - 2, bottom, RIFT);
        for (int mark = 6; mark <= filled; mark += 6) {
            g.fill(x + BAR_X + 2, bottom - mark, x + BAR_X + BAR_W - 2, bottom - mark + 1, RIFT_DARK);
        }
        final MachineKind kind = menu.kind();
        if (kind.arrowX > 0) {
            arrow(g, x + kind.arrowX, y + 41, menu.progress());
        } else if (kind == MachineKind.DRILL) {
            bar(g, x + 26, y + 46, 30, menu.progress(), PROGRESS);
        } else if (kind == MachineKind.CONDENSER) {
            bar(g, x + 79, y + 62, 18, menu.burning(), FIRE);
        }
        if (kind == MachineKind.WORKSHOP) {
            slot(g, x + MachineMenu.MODEL_X - 1, y + MachineMenu.MODEL_Y - 1, BRASS_LIGHT);
            g.fill(x + MachineMenu.MODEL_X, y + MachineMenu.MODEL_Y, x + MachineMenu.MODEL_X + 16, y + MachineMenu.MODEL_Y + 16, DARK);
            g.renderItem(menu.model(), x + MachineMenu.MODEL_X, y + MachineMenu.MODEL_Y);
        }
        if (kind == MachineKind.MIXER) {
            tank(g, x + TANK_X, y + GAUGE_Y);
        }
    }

    static void window(GuiGraphics g, int x, int y, int imageWidth, int imageHeight) {
        window(g, x, y, imageWidth, imageHeight, PANEL_BOTTOM);
    }

    static void window(GuiGraphics g, int x, int y, int imageWidth, int imageHeight, int panel) {
        final int right = x + imageWidth, end = y + imageHeight;
        g.fill(x, y, right, y + panel, OUTLINE);
        g.fill(x + 1, y + 1, right - 1, y + 15, BRASS);
        g.fill(x + 1, y + 1, right - 1, y + 2, BRASS_LIGHT);
        g.fill(x + 1, y + 14, right - 1, y + 15, BRASS_SHADOW);
        g.blit(GEM, right - 19, y, 0, 0, 16, 16, 16, 16);
        g.fill(x + 1, y + 16, right - 1, y + panel - 1, PANEL_DARK);
        g.fill(x + 1, y + 16, right - 2, y + panel - 2, PANEL_LIGHT);
        g.fill(x + 2, y + 17, right - 2, y + panel - 2, PANEL);
        g.fill(x, y + panel, right, end, OUTLINE);
        g.fill(x + 1, y + panel + 2, right - 1, end - 1, FOOTER);
        g.fill(x + 1, y + panel + 2, right - 1, y + panel + 3, FOOTER_LIGHT);
        g.fill(x + 1, end - 2, right - 1, end - 1, FOOTER_SHADOW);
    }

    static void slot(GuiGraphics g, int x, int y, int edge) {
        g.fill(x, y, x + 18, y + 18, edge);
        g.fill(x, y, x + 17, y + 17, SLOT_SHADOW);
        g.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
    }

    /** Empty tube ringed with brass. */
    private static void gauge(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + GAUGE_H, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + GAUGE_H - 1, DARK);
        g.fill(x, y, x + w, y + 1, BRASS);
        g.fill(x, y + GAUGE_H - 1, x + w, y + GAUGE_H, BRASS);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float value, int color) {
        g.fill(x, y, x + w, y + 6, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + 5, DARK);
        g.fill(x + 1, y + 1, x + 1 + Math.round((w - 2) * value), y + 5, color);
    }

    /** Arrow of 22 x 16, filled from left to right. */
    private static void arrow(GuiGraphics g, int x, int y, float progress) {
        final int width = 22;
        for (int i = 0; i < width; i++) {
            final int half = arrowHalf(i);
            g.fill(x + i - 1, y + 7 - half, x + i + 2, y + 9 + half, OUTLINE);
        }
        for (int i = 0; i < width; i++) {
            final int half = arrowHalf(i);
            g.fill(x + i, y + 8 - half, x + i + 1, y + 8 + half, i < progress * width ? PROGRESS : DARK);
        }
    }

    private static int arrowHalf(int column) {
        return column < 13 ? 2 : Math.max(1, 21 - column);
    }

    private void tank(GuiGraphics g, int x, int y) {
        gauge(g, x, y, TANK_W);
        if (menu.fluidAmount() <= 0) {
            return;
        }
        final Fluid fluid = menu.fluid();
        final IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(fluid);
        final TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(look.getStillTexture());
        final int tint = look.getTintColor();
        final int height = Math.max(1, (GAUGE_H - 2) * menu.fluidAmount() / ProcessorBlockEntity.TANK);
        final int bottom = y + GAUGE_H - 1;
        g.enableScissor(x + 1, bottom - height, x + TANK_W - 1, bottom);
        for (int dy = 16; dy < height + 16; dy += 16) {
            g.blit(x + 1, bottom - dy, 0, 16, 16, sprite, (tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, 1f);
        }
        g.disableScissor();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, BRASS_SHADOW, false);
        final int color = switch (menu.status()) {
            case WORKING, AMBIENT, FULL -> GOOD;
            case NO_ENERGY, OUTPUT_FULL, BLOCKED, BROKEN -> WARN;
            case IDLE, NO_RECIPE, NO_FLOW -> DIM;
        };
        g.drawString(font, menu.status().text(), STATUS_X, STATUS_Y, color, false);
    }
}
