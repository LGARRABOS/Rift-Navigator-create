package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.TempleContent;
import team.useless.therift.dimension.temple.EmberForgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Ember forge, in the style of the machines: one row per item, to click. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class EmberForgeScreen extends AbstractContainerScreen<EmberForgeMenu> {
    private static final int ROW_X = 7, ROW_Y = 20, ROW_W = 162, ROW_H = 36;

    public EmberForgeScreen(EmberForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 190;
        titleLabelY = 4;
    }

    @SubscribeEvent
    static void screens(RegisterMenuScreensEvent event) {
        event.register(TempleContent.FORGE_MENU.get(), EmberForgeScreen::new);
    }

    private int row(double mouseX, double mouseY) {
        for (int i = 0; i < EmberForgeMenu.WORKS.size(); i++) {
            if (isHovering(ROW_X, ROW_Y + i * (ROW_H + 2), ROW_W, ROW_H - 1, mouseX, mouseY)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        final int row = row(mouseX, mouseY);
        if (row >= 0 && menu.affordable(EmberForgeMenu.WORKS.get(row))) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        final int row = row(mouseX, mouseY);
        if (row < 0) {
            return;
        }
        final EmberForgeMenu.Work work = EmberForgeMenu.WORKS.get(row);
        final int y = ROW_Y + row * (ROW_H + 2);
        for (int i = 0; i < work.costs().size(); i++) {
            if (isHovering(ROW_X + 26 + i * 44, y + 15, 40, 18, mouseX, mouseY)) {
                g.renderTooltip(font, new ItemStack(work.costs().get(i).icon().get()), mouseX, mouseY);
                return;
            }
        }
        g.renderTooltip(font, new ItemStack(work.result().get()), mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        MachineScreen.window(g, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            MachineScreen.slot(g, leftPos + slot.x - 1, topPos + slot.y - 1, 0xFFFFFFFF);
        }
        final int hovered = row(mouseX, mouseY);
        for (int i = 0; i < EmberForgeMenu.WORKS.size(); i++) {
            final EmberForgeMenu.Work work = EmberForgeMenu.WORKS.get(i);
            final int x = leftPos + ROW_X, y = topPos + ROW_Y + i * (ROW_H + 2);
            final boolean can = menu.affordable(work);
            g.fill(x, y, x + ROW_W, y + ROW_H, 0xFF000000);
            g.fill(x + 1, y + 1, x + ROW_W - 1, y + ROW_H - 1, can && hovered == i ? 0xFF8A5A2A : 0xFF353434);
            g.fill(x + 1, y + 1, x + 3, y + ROW_H - 1, can ? 0xFFFF9A4D : 0xFF575757);
            final ItemStack result = new ItemStack(work.result().get());
            g.renderItem(result, x + 7, y + 10);
            g.drawString(font, result.getHoverName(), x + 28, y + 4, can ? 0xFFFFEB8C : 0xFFB0B0B0, false);
            for (int k = 0; k < work.costs().size(); k++) {
                final EmberForgeMenu.Cost cost = work.costs().get(k);
                final int cx = x + 26 + k * 44, have = menu.owned(cost);
                g.renderItem(new ItemStack(cost.icon().get()), cx, y + 16);
                g.drawString(font, Math.min(have, 99) + "/" + cost.count(), cx + 17, y + 21, have >= cost.count() ? 0xFF7BE07B : 0xFFFFC24A, false);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFF592424, false);
    }
}
