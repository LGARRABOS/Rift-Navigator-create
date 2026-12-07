package fr.luc.riftnavigator.client;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;
import fr.luc.riftnavigator.content.GeneratorMenu;
import fr.luc.riftnavigator.content.RiftContent;
import fr.luc.riftnavigator.content.RiftGeneratorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ecran du generateur de faille au style de Create : bandeau laiton, etat de la charge, 12 logements de cellules,
 * pied clair avec la reserve et le bouton de fermeture, inventaire du joueur de Create et apercu 3D du bloc.
 * La navigation (ancres, saut) se fait a la console.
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
        close.setToolTip(Component.translatable("gui.riftnavigator.close"));
        addRenderableWidget(close);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        final int x = leftPos;
        final int y = topPos;
        CreateStyle.window(graphics, font, x, y, WIDTH, WINDOW_H, title);
        CreateStyle.rail(graphics, x + 3, y + CreateStyle.HEADER_H + 2, x + 9, y + FOOTER_Y - 2);
        CreateStyle.rail(graphics, x + WIDTH - 9, y + CreateStyle.HEADER_H + 2, x + WIDTH - 3, y + FOOTER_Y - 2);

        // Etat de la charge.
        final Component state;
        final int color;
        if (menu.charging()) {
            final int percent = (int) (menu.chargeProgress() * 100);
            if (menu.overstressed()) {
                state = Component.translatable("status.riftnavigator.charge_overstressed", percent);
                color = CreateStyle.BAD;
            } else if (menu.speed() == 0) {
                state = Component.translatable("status.riftnavigator.charge_no_rotation", percent);
                color = CreateStyle.WARN;
            } else {
                state = Component.translatable("status.riftnavigator.charging", percent, menu.speed());
                color = CreateStyle.RIFT;
            }
        } else if (menu.speed() == 0) {
            state = Component.translatable("gui.riftnavigator.generator.idle_no_rotation");
            color = CreateStyle.WARN;
        } else {
            state = Component.translatable("gui.riftnavigator.generator.idle", menu.speed());
            color = CreateStyle.GOOD;
        }
        graphics.drawString(font, state, x + 14, y + 20, color, true);
        CreateStyle.progress(graphics, x + 14, y + 30, x + WIDTH - 14, y + 36,
                menu.charging() ? menu.chargeProgress() : 0f, CreateStyle.RIFT);

        // Logements de cellules.
        for (int i = 0; i < RiftGeneratorBlockEntity.CELL_SLOTS; i++) {
            CreateStyle.slot(graphics, x + GeneratorMenu.CELLS_X + i * 18 - 1, y + GeneratorMenu.CELLS_Y - 1, true);
        }

        // Pied : reserve des cellules.
        graphics.drawString(font, Component.translatable("gui.riftnavigator.generator.cells", menu.clientCharge()),
                x + 10, y + FOOTER_Y + 9, CreateStyle.TEXT_ON_LIGHT, false);

        // Inventaire du joueur de Create (sa texture commence 8 a gauche et 18 au-dessus du premier emplacement).
        renderPlayerInventory(graphics, x + GeneratorMenu.INVENTORY_X - 8, y + GeneratorMenu.INVENTORY_Y - 18);

        BlockState block = Minecraft.getInstance().level == null ? null
                : Minecraft.getInstance().level.getBlockState(menu.pos());
        if (block == null || !block.is(RiftContent.GENERATOR.get())) {
            block = RiftContent.GENERATOR.get().defaultBlockState();
        }
        CreateStyle.blockPreview(graphics, block, x + WIDTH + 6, y + WINDOW_H - 10, 40f);
    }
}
