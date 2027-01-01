package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.bench.BenchMenu;
import team.useless.therift.dimension.bench.BenchRecipe;
import team.useless.therift.dimension.content.BenchContent;
import team.useless.therift.dimension.content.BlueprintItem;
import team.useless.therift.dimension.network.BenchCraftPayload;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Screen of the specialised benches: the items on the left (tabs, search, what can be made), the chosen one with its materials on the right, the inventory
 * below. Same look as the machines.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    private static final int BRASS = 0xFFE4B763, BRASS_LIGHT = 0xFFFFEB8C, BRASS_SHADOW = 0xFF592424, OUTLINE = 0xFF000000;
    private static final int PANEL = 0xFF575757, PANEL_LIGHT = 0xFF6F6F6F, DARK = 0xFF353434, SLOT_EDGE = 0xFF7A7A7A;
    private static final int GOOD = 0xFF7BE07B, WARN = 0xFFFF9A7A, DIM = 0xFFB0B0B0, WHITE = 0xFFFFFFFF, VEIL = 0xA0484848;
    private static final int PANEL_BOTTOM = 130, COLUMNS = 9, ROWS = 4, CELL = 18;
    private static final int LIST_X = 7, LIST_Y = 54, TAB_Y = 19, SEARCH_Y = 40, READY_X = 157, BAR_X = 172;
    /** Right part, over the whole height of the window. */
    private static final int SIDE_X = 182, SIDE_W = 88, BUTTON_H = 18, COST_Y = 58;

    private static final Map<String, String> TAB_ICONS = Map.ofEntries(
            Map.entry("wood", "rift_planks"), Map.entry("blocks", "riftstone_bricks"), Map.entry("canvas", "violet_airship_canvas"),
            Map.entry("furniture", "castaway_stool"), Map.entry("supplies", "fruit_platter"), Map.entry("materials", "rift_alloy_ingot"),
            Map.entry("tools", "rift_crystal_pickaxe"), Map.entry("armor", "rift_crystal_chestplate"), Map.entry("travel", "dimensional_anchor"),
            Map.entry("ship", "rift_console"), Map.entry("machines", "rift_press"), Map.entry("parts", "rotation_to_rift_converter"));

    private final List<RecipeHolder<BenchRecipe>> all;
    private final Set<RecipeHolder<BenchRecipe>> ready = new HashSet<>();
    private List<RecipeHolder<BenchRecipe>> shown = List.of();
    @Nullable
    private RecipeHolder<BenchRecipe> chosen;
    /** -1: all the tabs. */
    private int tab = -1, scroll, seen = -1, age;
    private boolean onlyReady, dragging;
    private EditBox search;

    public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 276;
        imageHeight = BenchMenu.INVENTORY_Y + 82;
        titleLabelY = 4;
        all = BenchRecipe.of(inventory.player.level(), menu.bench());
    }

    @SubscribeEvent
    static void onScreens(RegisterMenuScreensEvent event) {
        event.register(BenchContent.MENU.get(), BenchScreen::new);
    }

    @Override
    protected void init() {
        super.init();
        final String typed = search == null ? "" : search.getValue();
        search = new EditBox(font, leftPos + LIST_X + 4, topPos + SEARCH_Y + 2, READY_X - LIST_X - 10, 10, Component.translatable("bench.therift.search"));
        search.setBordered(false);
        search.setHint(Component.translatable("bench.therift.search").withStyle(s -> s.withColor(DIM)));
        search.setValue(typed);
        search.setResponder(text -> {
            scroll = 0;
            filter();
        });
        addRenderableWidget(search);
        filter();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        final int now = minecraft.player.getInventory().getTimesChanged();
        // the counter does not see everything (creative, other mods): also looked at twice a second
        if (now != seen || ++age % 10 == 0) {
            seen = now;
            final Set<RecipeHolder<BenchRecipe>> before = Set.copyOf(ready);
            ready.clear();
            all.stream().filter(r -> menu.affordable(r.value())).forEach(ready::add);
            if (onlyReady && !before.equals(ready)) {
                filter();
            }
        }
    }

    private void filter() {
        final String wanted = search.getValue().strip().toLowerCase(Locale.ROOT);
        shown = all.stream().filter(r -> (tab < 0 || r.value().tab().equals(menu.bench().tabs.get(tab))) && (!onlyReady || ready.contains(r))
                && (wanted.isEmpty() || r.value().result().getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted))).toList();
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private int maxScroll() {
        return Math.max(0, Mth.positiveCeilDiv(shown.size(), COLUMNS) - ROWS);
    }

    private ItemStack tabIcon(int index) {
        final ResourceLocation id = TheRift.id(TAB_ICONS.getOrDefault(menu.bench().tabs.get(index), ""));
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    // --- drawing ------------------------------------------------------------------------------------------

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        final int x = leftPos, y = topPos;
        MachineScreen.window(g, x, y, imageWidth, imageHeight, PANEL_BOTTOM);
        for (Slot slot : menu.slots) {
            MachineScreen.slot(g, x + slot.x - 1, y + slot.y - 1, WHITE);
        }
        for (int i = -1; i < menu.bench().tabs.size(); i++) {
            final int tx = x + LIST_X + (i + 1) * 21;
            g.fill(tx, y + TAB_Y, tx + 20, y + TAB_Y + 19, i == tab ? BRASS_LIGHT : OUTLINE);
            g.fill(tx + 1, y + TAB_Y + 1, tx + 19, y + TAB_Y + 18, i == tab ? BRASS : PANEL_LIGHT);
            if (i < 0) {
                for (int dot = 0; dot < 9; dot++) {
                    final int dx = tx + 4 + dot % 3 * 5, dy = y + TAB_Y + 4 + dot / 3 * 4;
                    g.fill(dx, dy, dx + 3, dy + 3, i == tab ? BRASS_SHADOW : WHITE);
                }
            } else {
                g.renderItem(tabIcon(i), tx + 2, y + TAB_Y + 2);
            }
        }
        g.fill(x + LIST_X, y + SEARCH_Y, x + READY_X - 4, y + SEARCH_Y + 12, OUTLINE);
        g.fill(x + LIST_X + 1, y + SEARCH_Y + 1, x + READY_X - 5, y + SEARCH_Y + 11, DARK);
        g.fill(x + READY_X, y + SEARCH_Y, x + READY_X + 12, y + SEARCH_Y + 12, OUTLINE);
        g.fill(x + READY_X + 1, y + SEARCH_Y + 1, x + READY_X + 11, y + SEARCH_Y + 11, DARK);
        if (onlyReady) {
            g.fill(x + READY_X + 3, y + SEARCH_Y + 3, x + READY_X + 9, y + SEARCH_Y + 9, GOOD);
        }
        for (int i = 0; i < ROWS * COLUMNS; i++) {
            final int cx = x + LIST_X + i % COLUMNS * CELL, cy = y + LIST_Y + i / COLUMNS * CELL, index = scroll * COLUMNS + i;
            MachineScreen.slot(g, cx, cy, SLOT_EDGE);
            if (index < shown.size()) {
                final RecipeHolder<BenchRecipe> recipe = shown.get(index);
                if (recipe.equals(chosen)) {
                    g.fill(cx, cy, cx + CELL, cy + CELL, BRASS_LIGHT);
                    g.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, BRASS);
                }
                g.renderItem(recipe.value().result(), cx + 1, cy + 1);
                g.renderItemDecorations(font, recipe.value().result(), cx + 1, cy + 1);
                if (!ready.contains(recipe)) {
                    veil(g, cx + 1, cy + 1, VEIL);
                }
            }
        }
        if (shown.isEmpty()) {
            final Component none = Component.translatable("bench.therift.none");
            final int w = font.width(none), cx = x + LIST_X + COLUMNS * CELL / 2;
            g.fill(cx - w / 2 - 4, y + LIST_Y + 29, cx + w / 2 + 4, y + LIST_Y + 43, DARK);
            g.drawCenteredString(font, none, cx, y + LIST_Y + 32, DIM);
        }
        g.fill(x + BAR_X, y + LIST_Y, x + BAR_X + 6, y + LIST_Y + ROWS * CELL, DARK);
        final int max = maxScroll(), grip = max == 0 ? ROWS * CELL : Math.max(10, ROWS * CELL * ROWS / (ROWS + max));
        final int top = y + LIST_Y + (max == 0 ? 0 : (ROWS * CELL - grip) * scroll / max);
        g.fill(x + BAR_X + 1, top + 1, x + BAR_X + 5, top + grip - 1, max == 0 ? PANEL : BRASS);
        side(g, x + SIDE_X, y + TAB_Y, mouseX, mouseY);
    }

    private void side(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        final int bottom = topPos + imageHeight - 7;
        g.fill(x, y, x + SIDE_W, bottom, OUTLINE);
        g.fill(x + 1, y + 1, x + SIDE_W - 1, bottom - 1, DARK);
        if (chosen == null) {
            int line = y + 40;
            for (FormattedCharSequence part : font.split(Component.translatable("bench.therift.pick"), SIDE_W - 12)) {
                g.drawCenteredString(font, part, x + SIDE_W / 2, line, DIM);
                line += 10;
            }
            return;
        }
        final BenchRecipe recipe = chosen.value();
        final ItemStack result = recipe.result();
        g.pose().pushPose();
        g.pose().translate(x + SIDE_W / 2f - 16, y + 4, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(result, 0, 0);
        g.pose().popPose();
        if (result.getCount() > 1) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.drawString(font, "x" + result.getCount(), x + SIDE_W / 2 + 18, y + 27, WHITE);
            g.pose().popPose();
        }
        final List<FormattedCharSequence> name = font.split(result.getHoverName(), SIDE_W - 6);
        for (int i = 0; i < Math.min(2, name.size()); i++) {
            g.drawCenteredString(font, name.get(i), x + SIDE_W / 2, y + 38 + i * 9, BRASS_LIGHT);
        }
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            final SizedIngredient cost = recipe.ingredients().get(i);
            final int owned = menu.owned(cost), cy = y + COST_Y + i * CELL;
            MachineScreen.slot(g, x + 5, cy, SLOT_EDGE);
            g.renderItem(icon(cost), x + 6, cy + 1);
            g.drawString(font, (owned > 999 ? "999+" : owned) + " / " + cost.count(), x + 28, cy + 5,
                    owned >= cost.count() || minecraft.player.hasInfiniteMaterials() ? GOOD : WARN, false);
        }
        if (recipe.blueprint().isPresent()) {
            final int cy = y + COST_Y + recipe.ingredients().size() * CELL;
            final boolean known = menu.knows(recipe);
            MachineScreen.slot(g, x + 5, cy, SLOT_EDGE);
            g.renderItem(BlueprintItem.of(recipe.blueprint().get()), x + 6, cy + 1);
            g.drawString(font, Component.translatable("bench.therift.blueprint"), x + 28, cy + 5, known || minecraft.player.hasInfiniteMaterials() ? GOOD : WARN, false);
        }
        final boolean can = ready.contains(chosen), over = overButton(mouseX, mouseY);
        final int by = bottom - BUTTON_H - 4;
        g.fill(x + 4, by, x + SIDE_W - 4, by + BUTTON_H, OUTLINE);
        g.fill(x + 5, by + 1, x + SIDE_W - 5, by + BUTTON_H - 1, can ? over ? BRASS_LIGHT : BRASS : PANEL);
        final Component label = Component.translatable("bench.therift.craft");
        g.drawString(font, label, x + (SIDE_W - font.width(label)) / 2, by + 5, can ? BRASS_SHADOW : DIM, false);
    }

    /** One of the items accepted, another every second. */
    private static ItemStack icon(SizedIngredient cost) {
        final ItemStack[] items = cost.ingredient().getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[(int) (Util.getMillis() / 1000 % items.length)];
    }

    private static void veil(GuiGraphics g, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        g.fill(x, y, x + 16, y + 16, color);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, BRASS_SHADOW, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        final int over = overTab(mouseX, mouseY);
        final RecipeHolder<BenchRecipe> cell = overCell(mouseX, mouseY);
        if (over >= 0) {
            g.renderTooltip(font, Component.translatable("bench.therift.tab." + menu.bench().tabs.get(over)), mouseX, mouseY);
        } else if (cell != null) {
            g.renderTooltip(font, cell.value().result(), mouseX, mouseY);
        } else if (isHovering(READY_X, SEARCH_Y, 12, 12, mouseX, mouseY)) {
            g.renderTooltip(font, Component.translatable("bench.therift.ready"), mouseX, mouseY);
        } else if (chosen != null) {
            if (isHovering(SIDE_X + SIDE_W / 2 - 16, TAB_Y + 4, 32, 32, mouseX, mouseY)) {
                g.renderTooltip(font, chosen.value().result(), mouseX, mouseY);
            } else if (overButton(mouseX, mouseY) && !ready.contains(chosen)) {
                g.renderTooltip(font, Component.translatable("bench.therift.missing"), mouseX, mouseY);
            }
            if (chosen.value().blueprint().isPresent() && isHovering(SIDE_X + 6, TAB_Y + COST_Y + 1 + chosen.value().ingredients().size() * CELL, SIDE_W - 12, 16, mouseX, mouseY)) {
                g.renderTooltip(font, font.split(Component.translatable("bench.therift.blueprint." + (menu.knows(chosen.value()) ? "known" : "needed")), 180), mouseX, mouseY);
            }
            for (int i = 0; i < chosen.value().ingredients().size(); i++) {
                if (isHovering(SIDE_X + 6, TAB_Y + COST_Y + 1 + i * CELL, 16, 16, mouseX, mouseY)) {
                    g.renderTooltip(font, icon(chosen.value().ingredients().get(i)), mouseX, mouseY);
                }
            }
        }
    }

    // --- mouse and keyboard -------------------------------------------------------------------------------

    private boolean overButton(double mouseX, double mouseY) {
        return isHovering(SIDE_X + 4, imageHeight - 11 - BUTTON_H, SIDE_W - 8, BUTTON_H, mouseX, mouseY);
    }

    /** Tab under the mouse, -1 for the one that shows everything, -2 for none. */
    private int overTab(double mouseX, double mouseY) {
        for (int i = -1; i < menu.bench().tabs.size(); i++) {
            if (isHovering(LIST_X + (i + 1) * 21, TAB_Y, 20, 19, mouseX, mouseY)) {
                return i;
            }
        }
        return -2;
    }

    @Nullable
    private RecipeHolder<BenchRecipe> overCell(double mouseX, double mouseY) {
        final int column = Mth.floor((mouseX - leftPos - LIST_X) / CELL), row = Mth.floor((mouseY - topPos - LIST_Y) / CELL);
        final int index = (scroll + row) * COLUMNS + column;
        return column < 0 || column >= COLUMNS || row < 0 || row >= ROWS || index >= shown.size() ? null : shown.get(index);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        final int over = overTab(mouseX, mouseY);
        final RecipeHolder<BenchRecipe> cell = overCell(mouseX, mouseY);
        if (over > -2) {
            tab = over;
            scroll = 0;
            filter();
            click();
        } else if (cell != null) {
            chosen = cell;
            click();
        } else if (isHovering(READY_X, SEARCH_Y, 12, 12, mouseX, mouseY)) {
            onlyReady = !onlyReady;
            filter();
            click();
        } else if (isHovering(BAR_X, LIST_Y, 6, ROWS * CELL, mouseX, mouseY)) {
            dragging = true;
            drag(mouseY);
        } else if (chosen != null && overButton(mouseX, mouseY)) {
            if (ready.contains(chosen)) {
                PacketDistributor.sendToServer(new BenchCraftPayload(menu.containerId, chosen.id()));
                click();
            }
        } else {
            if (!search.isMouseOver(mouseX, mouseY)) {
                setFocused(null);
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        setFocused(null);
        return true;
    }

    private void drag(double mouseY) {
        scroll = Mth.clamp((int) Math.round((mouseY - topPos - LIST_Y - 8) / (ROWS * CELL - 16) * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            drag(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        if (isHovering(LIST_X, LIST_Y, BAR_X + 6 - LIST_X, ROWS * CELL, mouseX, mouseY)) {
            scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // the inventory key is a letter while one is typing
        if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            search.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
