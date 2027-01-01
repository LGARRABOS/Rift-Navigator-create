package team.useless.therift.navigation.client;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;
import team.useless.therift.navigation.content.GeneratorMenu;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Screen of the rift generator in the style of Create: brass banner, state of the charge, 12 cell slots, light footer
 * with the reserve and the close button, Create's player inventory and 3D preview of the block. Navigation (anchors,
 * jump) is done at the console.
 */
public class GeneratorScreen extends AbstractSimiContainerScreen<GeneratorMenu> {

    private static final int WIDTH = GeneratorMenu.WIDTH;
    private static final int WINDOW_H = GeneratorMenu.WINDOW_H;
    private static final int FOOTER_Y = WINDOW_H - CreateStyle.FOOTER_H;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        setWindowSize(WIDTH, GeneratorMenu.HEIGHT);
        setWindowOffset(-20, 0);
        super.init();
        clearWidgets();
        final IconButton close = new IconButton(leftPos + WIDTH - 28, topPos + FOOTER_Y + 4, AllIcons.I_CONFIRM);
        close.withCallback(this::onClose);
        close.setToolTip(Component.translatable("gui.therift.close"));
        addRenderableWidget(close);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        final int x = leftPos;
        final int y = topPos;
        CreateStyle.window(graphics, font, x, y, WIDTH, WINDOW_H, title);
        CreateStyle.rail(graphics, x + 3, y + CreateStyle.HEADER_H + 2, x + 9, y + FOOTER_Y - 2);
        CreateStyle.rail(graphics, x + WIDTH - 9, y + CreateStyle.HEADER_H + 2, x + WIDTH - 3, y + FOOTER_Y - 2);

        // State of the charge.
        final Component state;
        final int color;
        if (menu.charging()) {
            final int percent = (int) (menu.chargeProgress() * 100);
            if (menu.overstressed()) {
                state = Component.translatable("status.therift.charge_overstressed", percent);
                color = CreateStyle.BAD;
            } else if (menu.speed() == 0) {
                state = Component.translatable("status.therift.charge_no_rotation", percent);
                color = CreateStyle.WARN;
            } else {
                state = Component.translatable("status.therift.charging", percent, menu.speed());
                color = CreateStyle.RIFT;
            }
        } else if (menu.speed() == 0) {
            state = Component.translatable("gui.therift.generator.idle_no_rotation");
            color = CreateStyle.WARN;
        } else {
            state = Component.translatable("gui.therift.generator.idle", menu.speed());
            color = CreateStyle.GOOD;
        }
        CreateStyle.fitted(graphics, font, state, x + 14, y + 20, WIDTH - 28, 1, color, 1f);
        CreateStyle.progress(graphics, x + 14, y + 30, x + WIDTH - 14, y + 36,
                menu.charging() ? menu.chargeProgress() : 0f, CreateStyle.RIFT);

        // Cell slots.
        for (int i = 0; i < RiftGeneratorBlockEntity.CELL_SLOTS; i++) {
            CreateStyle.slot(graphics, x + GeneratorMenu.CELLS_X + i * 18 - 1, y + GeneratorMenu.CELLS_Y - 1, true);
        }

        // Footer: reserve of the cells.
        graphics.drawString(font, Component.translatable("gui.therift.generator.cells", menu.clientCharge()),
                x + 10, y + FOOTER_Y + 9, CreateStyle.TEXT_ON_LIGHT, false);

        // Create's player inventory (its texture starts 8 to the left of and 18 above the first slot).
        renderPlayerInventory(graphics, x + GeneratorMenu.INVENTORY_X - 8, y + GeneratorMenu.INVENTORY_Y - 18);

        BlockState block = Minecraft.getInstance().level == null ? null
                : Minecraft.getInstance().level.getBlockState(menu.pos());
        if (block == null || !block.is(RiftContent.GENERATOR.get())) {
            block = RiftContent.GENERATOR.get().defaultBlockState();
        }
        CreateStyle.blockPreview(graphics, block, x + WIDTH + 6, y + WINDOW_H - 10, 40f);
    }
}
