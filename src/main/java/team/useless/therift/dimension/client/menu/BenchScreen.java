package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.bench.Bench;
import team.useless.therift.dimension.bench.BenchBlock;
import team.useless.therift.dimension.bench.BenchMenu;
import team.useless.therift.dimension.bench.BenchRecipe;
import team.useless.therift.dimension.content.BenchContent;
import team.useless.therift.dimension.content.BlueprintItem;
import team.useless.therift.dimension.content.RiggingContent;
import team.useless.therift.dimension.network.BenchCraftPayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * Screen of the specialised benches, over the whole window (the team's choice, 1 January 2027): large cards on the left, the chosen item and its materials on the
 * right, The Rift's sky behind. The variants of one item (species of wood, colours of canvas) share a single card, and what can be made comes first.
 * Everything is placed in a frame of {@link #W} x {@link #H} enlarged by a whole number of real pixels, whatever the interface size.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    private static final int GOLD = 0xFFFFD678, BRASS = 0xFFE4B763, BRASS_LIGHT = 0xFFFFEB8C, BRASS_DARK = 0xFFA06E34, BROWN = 0xFF592424, OUTLINE = 0xFF0E061E;
    private static final int PALE = 0xFFE2D4F6, SOFT = 0xFFBEAAE0, FAINT = 0xFF8274A0, PINK = 0xFFEC9CFF, GOOD = 0xFF8CEC96, WARN = 0xFFFF9A7A;
    private static final int GLASS = 0xCD180A2C, EDGE = 0x78BEAAE0, CARD = 0xE14A2E78, CARD_EDGE = 0x96EC9CFF, CARD_OFF = 0xBE180A2C, CARD_OFF_EDGE = 0x5A7864A0;
    private static final int W = 424, H = 236;
    private static final int COLUMNS = 3, ROWS = 3, CARD_W = 86, CARD_H = 58, GAP = 6, GRID_Y = 30, TABS_X = 138, TAB_H = 22;
    private static final int GRID_W = COLUMNS * (CARD_W + GAP) - GAP, GRID_H = ROWS * (CARD_H + GAP) - GAP, BAR_X = GRID_W + 5;
    private static final int SIDE_X = 288, SIDE_W = W - SIDE_X, FOOT_Y = GRID_Y + GRID_H + 5, FOOT_H = 14, SEARCH_W = 120, READY_X = SEARCH_W + 8;
    private static final int BUTTON_H = 22, BUTTON_Y = GRID_Y + GRID_H - 8 - BUTTON_H, STEP_W = 15, VARIANT = 20;

    /** Words that only tell the variants of an item apart. */
    private static final Set<String> SPECIES = Set.of("rift", "dusk", "mist", "crystal", "petrified", "bone"), COLORS = Set.of("amber", "teal", "violet", "dyed", "worn", "cream"),
            TRADES = Set.of("blacksmith", "carpenter", "lampmaker", "potter", "sailmaker", "tanner");

    private static final Map<String, String> TAB_ICONS = Map.ofEntries(
            Map.entry("wood", "rift_planks"), Map.entry("blocks", "riftstone_bricks"), Map.entry("canvas", "violet_airship_canvas"),
            Map.entry("furniture", "castaway_stool"), Map.entry("supplies", "fruit_platter"), Map.entry("materials", "rift_alloy_ingot"),
            Map.entry("tools", "rift_crystal_pickaxe"), Map.entry("armor", "rift_crystal_chestplate"), Map.entry("travel", "dimensional_anchor"),
            Map.entry("ship", "rift_console"), Map.entry("machines", "rift_press"), Map.entry("parts", "rotation_to_rift_converter"));

    /** An improved bench also shows its look as an item. */
    @SubscribeEvent
    public static void looks(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Bench bench : Bench.values()) {
                ItemProperties.register(RiggingContent.bench(bench).asItem(), TheRift.id("bench_level"), (stack, level, holder, seed) -> (BenchBlock.levelOf(stack) - 1) / 2F);
            }
        });
    }

    /** The variants of one item, and the one on the card. */
    private record Card(List<RecipeHolder<BenchRecipe>> variants, RecipeHolder<BenchRecipe> front) {
    }

    private record Row(ItemStack icon, Component name, String count, boolean good, @Nullable Component help) {
    }

    private final List<RecipeHolder<BenchRecipe>> all;
    private final Set<RecipeHolder<BenchRecipe>> ready = new HashSet<>();
    private List<Card> cards = List.of();
    @Nullable
    private RecipeHolder<BenchRecipe> chosen;
    private int tab = -1, scroll, seen = -1, age;
    /** Items made by one click, from level 3 on. */
    private int batch = 1, lastLevel;
    private Object lastStock;
    private boolean onlyReady, dragging;
    private EditBox search;
    /** Place and size of the frame, in interface pixels; then the mouse in the frame. */
    private float left, top, zoom = 1;
    private int mx, my;

    public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        all = BenchRecipe.of(inventory.player.level(), menu.bench());
    }

    @SubscribeEvent
    static void onScreens(RegisterMenuScreensEvent event) {
        event.register(BenchContent.MENU.get(), BenchScreen::new);
    }

    @Override
    protected void init() {
        // the whole window: JEI leaves its place
        imageWidth = width;
        imageHeight = height;
        super.init();
        final float gui = (float) minecraft.getWindow().getGuiScale(), ww = minecraft.getWindow().getWidth(), wh = minecraft.getWindow().getHeight();
        final float whole = Math.max(1, Mth.floor(Math.min(ww / (W + 2), wh / (H + 2))));
        zoom = whole / gui;
        left = Math.round((ww - W * whole) / 2) / gui;
        top = Math.round((wh - H * whole) / 2) / gui;
        final String typed = search == null ? "" : search.getValue();
        search = new EditBox(font, 5, FOOT_Y + 3, SEARCH_W - 10, 10, Component.translatable("bench.therift.search"));
        search.setBordered(false);
        search.setHint(Component.translatable("bench.therift.search").withStyle(s -> s.withColor(FAINT)));
        search.setValue(typed);
        search.setResponder(text -> {
            scroll = 0;
            filter();
        });
        count();
        if (tab < 0) {
            // opens on the first page where something can be made
            tab = Math.max(0, menu.bench().tabs.indexOf(all.stream().filter(ready::contains).map(r -> r.value().tab()).findFirst().orElse("")));
        }
        filter();
    }

    private void count() {
        ready.clear();
        all.stream().filter(r -> menu.affordable(r.value())).forEach(ready::add);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        final int now = minecraft.player.getInventory().getTimesChanged();
        // the counter does not see everything (creative, other mods): also looked at twice a second
        if (now != seen || menu.stock() != lastStock || menu.benchLevel() != lastLevel || ++age % 10 == 0) {
            final boolean chests = menu.stock() != lastStock;
            seen = now;
            lastStock = menu.stock();
            lastLevel = menu.benchLevel();
            final Set<RecipeHolder<BenchRecipe>> before = Set.copyOf(ready);
            count();
            // the cards keep their place while one is making things
            if (!before.equals(ready) && (onlyReady || chests && chosen == null && scroll == 0)) {
                filter();
            }
        }
    }

    /** Same key for the variants of an item. */
    private static String family(RecipeHolder<BenchRecipe> recipe) {
        final String id = BuiltInRegistries.ITEM.getKey(recipe.value().result().getItem()).getPath();
        final Set<String> words = switch (recipe.value().tab()) {
            case "wood" -> SPECIES;
            case "canvas", "furniture" -> COLORS;
            default -> Set.of();
        };
        final List<String> kept = new ArrayList<>(List.of(id.split("_")));
        kept.removeIf(words::contains);
        if (id.endsWith("_sign") && TRADES.contains(kept.getFirst())) {
            kept.removeFirst();
        }
        return String.join("_", kept);
    }

    private void filter() {
        final String wanted = search.getValue().strip().toLowerCase(Locale.ROOT);
        final Map<String, List<RecipeHolder<BenchRecipe>>> families = new LinkedHashMap<>();
        // a search looks in all the pages
        all.stream().filter(r -> wanted.isEmpty() ? r.value().tab().equals(menu.bench().tabs.get(tab)) : r.value().result().getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted))
                .filter(r -> !onlyReady || ready.contains(r)).forEach(r -> families.computeIfAbsent(r.value().tab() + family(r), k -> new ArrayList<>()).add(r));
        final List<Card> first = new ArrayList<>(), last = new ArrayList<>();
        for (List<RecipeHolder<BenchRecipe>> variants : families.values()) {
            final RecipeHolder<BenchRecipe> can = variants.stream().filter(ready::contains).findFirst().orElse(null);
            (can != null ? first : last).add(new Card(variants, variants.contains(chosen) ? chosen : can != null ? can : variants.getFirst()));
        }
        first.addAll(last);
        cards = first;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private void choose(RecipeHolder<BenchRecipe> recipe) {
        chosen = recipe;
        cards = cards.stream().map(c -> c.variants.contains(recipe) ? new Card(c.variants, recipe) : c).toList();
    }

    private int maxScroll() {
        return Math.max(0, Mth.positiveCeilDiv(cards.size(), COLUMNS) - ROWS);
    }

    private ItemStack tabIcon(int index) {
        final ResourceLocation id = TheRift.id(TAB_ICONS.getOrDefault(menu.bench().tabs.get(index), ""));
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    private static Component tabName(String tab) {
        return Component.translatable("bench.therift.tab." + tab);
    }

    /** Only the open page shows its name. */
    private int tabWidth(int index) {
        return index == tab ? 29 + font.width(tabName(menu.bench().tabs.get(index))) : TAB_H + 2;
    }

    // --- drawing ------------------------------------------------------------------------------------------

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int edge) {
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.renderOutline(x, y, w, h, edge);
    }

    private static void item(GuiGraphics g, ItemStack stack, int x, int y, int scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    /** Over the items, which stand in front of the rest. */
    private static void above(GuiGraphics g, Runnable drawing) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        drawing.run();
        g.pose().popPose();
    }

    private void centered(GuiGraphics g, FormattedCharSequence text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text) / 2, y, color);
    }

    private List<FormattedCharSequence> lines(Component text, int w) {
        final List<FormattedCharSequence> lines = font.split(text, w);
        return lines.size() > 2 ? lines.subList(0, 2) : lines;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        mx = Mth.floor((mouseX - left) / zoom);
        my = Mth.floor((mouseY - top) / zoom);
        sky(g);
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(zoom, zoom, 1);
        header(g);
        grid(g);
        side(g);
        box(g, 0, FOOT_Y, SEARCH_W, FOOT_H, GLASS, search.isFocused() ? BRASS : EDGE);
        search.render(g, mx, my, partialTick);
        box(g, READY_X, FOOT_Y, FOOT_H, FOOT_H, GLASS, onlyReady || overReady() ? BRASS : EDGE);
        if (onlyReady) {
            g.fill(READY_X + 4, FOOT_Y + 4, READY_X + FOOT_H - 4, FOOT_Y + FOOT_H - 4, GOOD);
        }
        g.drawString(font, Component.translatable("bench.therift.ready"), READY_X + FOOT_H + 4, FOOT_Y + 3, onlyReady || overReady() ? PALE : SOFT);
        g.pose().popPose();
        tooltips(g, mouseX, mouseY);
    }

    private boolean overReady() {
        return over(READY_X, FOOT_Y, FOOT_H + 6 + font.width(Component.translatable("bench.therift.ready")), FOOT_H);
    }

    private void sky(GuiGraphics g) {
        final Matrix4f m = g.pose().last().pose();
        FrameScreen.state();
        final float k = Math.max(width / FrameScreen.W, height / FrameScreen.H), w = 2016 * k, h = 1134 * k;
        RenderSystem.setShaderTexture(0, JourneyArt.SKY);
        JourneyArt.quad(m, (width - w) / 2, (height - h) / 2, w, h, 0, 0, 1, 1, 0, 0.56f, 0.56f, 0.56f, 1);
        g.pose().pushPose();
        g.pose().translate((width - FrameScreen.W * k) / 2, (height - FrameScreen.H * k) / 2, 0);
        g.pose().scale(k, k, 1);
        RiftBackdrop.stars(g.pose().last().pose(), Util.getMillis() / 1000.0, 0, 0);
        g.pose().popPose();
        JourneyArt.shade(m, JourneyArt.VIGNETTE, 0, 0, width, height);
        ends();
    }

    private static void ends() {
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private void header(GuiGraphics g) {
        g.drawString(font, FrameScreen.title(title), 0, 4, GOLD);
        g.drawString(font, BenchBlock.levelName(menu.benchLevel()), 0, 15, over(0, 0, TABS_X - 6, 25) ? PALE : SOFT);
        final boolean searching = !search.getValue().isBlank();
        int x = TABS_X;
        for (int i = 0; i < menu.bench().tabs.size(); i++) {
            final int w = tabWidth(i);
            final boolean on = i == tab && !searching;
            box(g, x, 0, w, TAB_H, on ? BRASS : GLASS, on ? BRASS_LIGHT : over(x, 0, w, TAB_H) ? BRASS : EDGE);
            g.renderItem(tabIcon(i), x + 4, 3);
            if (i == tab) {
                g.drawString(font, tabName(menu.bench().tabs.get(i)), x + 24, 7, on ? BROWN : PALE, !on);
            }
            x += w + 4;
        }
    }

    private void grid(GuiGraphics g) {
        for (int i = 0; i < ROWS * COLUMNS && scroll * COLUMNS + i < cards.size(); i++) {
            final Card card = cards.get(scroll * COLUMNS + i);
            final BenchRecipe recipe = card.front.value();
            final int x = i % COLUMNS * (CARD_W + GAP), y = GRID_Y + i / COLUMNS * (CARD_H + GAP);
            final boolean can = ready.contains(card.front), picked = card.variants.contains(chosen);
            box(g, x, y, CARD_W, CARD_H, can ? CARD : CARD_OFF, picked ? BRASS_LIGHT : over(x, y, CARD_W, CARD_H) ? BRASS : can ? CARD_EDGE : CARD_OFF_EDGE);
            if (picked) {
                g.renderOutline(x + 1, y + 1, CARD_W - 2, CARD_H - 2, BRASS);
            }
            if (!can) {
                g.setColor(0.55f, 0.5f, 0.62f, 1);
            }
            item(g, recipe.result(), x + CARD_W / 2 - 16, y + 3, 2);
            g.setColor(1, 1, 1, 1);
            above(g, () -> {
                if (recipe.result().getCount() > 1) {
                    g.drawString(font, "x" + recipe.result().getCount(), x + CARD_W / 2 + 18, y + 26, can ? PALE : FAINT);
                }
                if (recipe.level() > menu.benchLevel()) {
                    final Component level = Component.translatable("bench.therift.level." + recipe.level());
                    g.drawString(font, level, x + CARD_W - 5 - font.width(level), y + 5, PINK);
                }
                // one dot per variant
                for (int dot = 0; card.variants.size() > 1 && dot < card.variants.size(); dot++) {
                    g.fill(x + 5 + dot % 3 * 4, y + 5 + dot / 3 * 4, x + 8 + dot % 3 * 4, y + 8 + dot / 3 * 4, card.variants.get(dot).equals(card.front) ? BRASS_LIGHT : SOFT);
                }
            });
            final List<FormattedCharSequence> name = lines(recipe.result().getHoverName(), CARD_W - 4);
            for (int line = 0; line < name.size(); line++) {
                centered(g, name.get(line), x + CARD_W / 2, y + (name.size() == 1 ? 42 : 37) + line * 10, can ? PALE : FAINT);
            }
        }
        if (cards.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("bench.therift.none"), GRID_W / 2, GRID_Y + GRID_H / 2 - 4, SOFT);
        }
        final int max = maxScroll();
        if (max > 0) {
            final int grip = Math.max(16, GRID_H * ROWS / (ROWS + max)), at = GRID_Y + (GRID_H - grip) * scroll / max;
            g.fill(BAR_X, GRID_Y, BAR_X + 4, GRID_Y + GRID_H, GLASS);
            g.fill(BAR_X, at, BAR_X + 4, at + grip, dragging ? BRASS_LIGHT : BRASS);
        }
    }

    /** Variants of the chosen item, as they are on its card. */
    private List<RecipeHolder<BenchRecipe>> variants() {
        return cards.stream().map(Card::variants).filter(v -> v.size() > 1 && v.contains(chosen)).findFirst().orElse(List.of());
    }

    private List<Row> rows(BenchRecipe recipe) {
        final boolean free = minecraft.player.hasInfiniteMaterials();
        final List<Row> rows = new ArrayList<>();
        for (SizedIngredient cost : recipe.ingredients()) {
            final int owned = menu.owned(cost), needed = cost.count() * times();
            final ItemStack icon = icon(cost);
            rows.add(new Row(icon, icon.getHoverName(), (owned > 999 ? "999+" : owned) + "/" + needed, free || owned >= needed, null));
        }
        recipe.blueprint().ifPresent(machine -> {
            final boolean known = menu.knows(recipe);
            rows.add(new Row(BlueprintItem.of(machine), Component.translatable("bench.therift.blueprint"), "", free || known, Component.translatable("bench.therift.blueprint." + (known ? "known" : "needed"))));
        });
        if (recipe.level() > 1) {
            final boolean reached = menu.benchLevel() >= recipe.level();
            rows.add(new Row(BenchBlock.price(recipe.level()), BenchBlock.levelName(recipe.level()), "", free || reached, reached ? null : Component.translatable("bench.therift.level.help." + (recipe.level() - 1))));
        }
        return rows;
    }

    /** Where the right part puts things, according to how much there is to show. */
    private record Layout(int scale, List<FormattedCharSequence> name, int nameY, int variantsY, int rowsY, int step, int columns) {
        int column(int i) {
            return SIDE_X + 7 + i % columns * ((SIDE_W - 14) / columns + (columns > 1 ? 1 : 0));
        }

        int row(int i) {
            return rowsY + i / columns * step;
        }

        int width() {
            return columns > 1 ? (SIDE_W - 14) / 2 - 1 : SIDE_W - 14;
        }
    }

    private Layout layout(BenchRecipe recipe, int rows, int variants) {
        final List<FormattedCharSequence> name = lines(FrameScreen.title(recipe.result().getHoverName()), SIDE_W - 10);
        final int columns = rows > 4 ? 2 : 1, high = Mth.positiveCeilDiv(rows, columns), fixed = 5 + name.size() * 12 + (variants > 0 ? VARIANT + 3 : 0);
        final int room = BUTTON_Y - 4 - GRID_Y - fixed;
        int scale = 4;
        while (scale > 1 && room - 16 * scale < high * 19) {
            scale--;
        }
        final int step = Math.min(22, (room - 16 * scale) / high), nameY = GRID_Y + 5 + 16 * scale + 5;
        return new Layout(scale, name, nameY, nameY + name.size() * 12 - 2, nameY + name.size() * 12 - 2 + (variants > 0 ? VARIANT + 3 : 0), step, columns);
    }

    private void side(GuiGraphics g) {
        box(g, SIDE_X, GRID_Y, SIDE_W, GRID_H, GLASS, EDGE);
        for (int i = 0; i < 4; i++) {
            final int x = (i & 1) == 0 ? SIDE_X - 1 : W - 3, y = i < 2 ? GRID_Y - 1 : GRID_Y + GRID_H - 3;
            g.fill(x, y, x + 4, y + 4, BRASS);
            g.fill(x, y, x + 4, y + 1, BRASS_LIGHT);
        }
        final int middle = SIDE_X + SIDE_W / 2;
        if (chosen == null) {
            g.drawCenteredString(font, Component.translatable("bench.therift.pick"), middle, GRID_Y + GRID_H / 2 - 4, SOFT);
            return;
        }
        final BenchRecipe recipe = chosen.value();
        final List<RecipeHolder<BenchRecipe>> variants = variants();
        final List<Row> rows = rows(recipe);
        final Layout layout = layout(recipe, rows.size(), variants.size());
        g.flush();
        FrameScreen.state();
        JourneyArt.glow(g.pose().last().pose(), middle, GRID_Y + 5 + 8 * layout.scale, 13 * layout.scale, 0xB46EFF, 0.75f);
        ends();
        item(g, recipe.result(), middle - 8 * layout.scale, GRID_Y + 5, layout.scale);
        if (recipe.result().getCount() > 1) {
            above(g, () -> g.drawString(font, "x" + recipe.result().getCount(), middle + 8 * layout.scale + 2, GRID_Y + 16 * layout.scale - 5, PALE));
        }
        for (int i = 0; i < layout.name.size(); i++) {
            centered(g, layout.name.get(i), middle, layout.nameY + i * 12, GOLD);
        }
        for (int i = 0; i < variants.size(); i++) {
            final int x = variantX(i, variants.size());
            final boolean on = variants.get(i).equals(chosen);
            box(g, x, layout.variantsY, VARIANT - 1, VARIANT - 1, on ? BRASS : CARD, on ? BRASS_LIGHT : over(x, layout.variantsY, VARIANT - 1, VARIANT - 1) ? BRASS : EDGE);
            g.renderItem(variantIcon(variants, i), x + 1, layout.variantsY + 1);
        }
        for (int i = 0; i < rows.size(); i++) {
            final Row row = rows.get(i);
            final int x = layout.column(i), y = layout.row(i), w = layout.width(), color = row.good ? GOOD : WARN;
            g.fill(x, y, x + w, y + layout.step - 2, 0x964A2E78);
            g.renderItem(row.icon, x + 2, y + (layout.step - 18) / 2);
            final int line = y + (layout.step - 2) / 2 - 4, right = x + w - 4 - font.width(row.count);
            g.drawString(font, row.count, right, line, color);
            if (layout.columns == 1 || row.count.isEmpty()) {
                final int room = (row.count.isEmpty() ? x + w - 2 : right - 3) - x - 21;
                final int ink = row.count.isEmpty() ? color : PALE;
                if (font.width(row.name) > room && layout.step >= 20) {
                    final List<FormattedCharSequence> name = lines(row.name, room);
                    for (int l = 0; l < name.size(); l++) {
                        g.drawString(font, name.get(l), x + 21, line + 1 + (name.size() == 1 ? 0 : l * 9 - 5), ink);
                    }
                } else {
                    final String name = row.name.getString();
                    g.drawString(font, font.width(name) <= room ? name : font.plainSubstrByWidth(name, room - 5) + "..", x + 21, line, ink);
                }
            }
        }
        final boolean can = ready.contains(chosen);
        final Component plain = Component.translatable("bench.therift.craft").append(times() > 1 ? " x" + batch : ""), large = FrameScreen.title(plain);
        final int wide = W - 8 - buttonX() - (batches() ? STEP_W + 1 : 0);
        if (batches()) {
            button(g, SIDE_X + 8, STEP_W, Component.literal("-"), batch > 1, overStep() < 0);
            button(g, W - 8 - STEP_W, STEP_W, Component.literal("+"), batch < BenchMenu.MAX_BATCH, overStep() > 0);
        }
        button(g, buttonX(), wide, font.width(large) > wide - 4 ? plain : large, can, overButton());
    }

    private int buttonX() {
        return SIDE_X + 8 + (batches() ? STEP_W + 1 : 0);
    }

    /** Two ways to make the same item: told apart by their first material. */
    private ItemStack variantIcon(List<RecipeHolder<BenchRecipe>> variants, int index) {
        final BenchRecipe recipe = variants.get(index).value();
        final boolean same = variants.stream().filter(v -> v.value().result().is(recipe.result().getItem())).count() > 1;
        return same ? icon(recipe.ingredients().getFirst()) : recipe.result();
    }

    private static int variantX(int index, int count) {
        return SIDE_X + (SIDE_W - count * VARIANT + 1) / 2 + index * VARIANT;
    }

    private void button(GuiGraphics g, int x, int w, Component label, boolean can, boolean over) {
        g.fill(x, BUTTON_Y, x + w, BUTTON_Y + BUTTON_H, OUTLINE);
        g.fill(x + 1, BUTTON_Y + 1, x + w - 1, BUTTON_Y + BUTTON_H - 1, can ? over ? BRASS_LIGHT : BRASS : 0xFF35254F);
        if (can) {
            g.fill(x + 1, BUTTON_Y + 1, x + w - 1, BUTTON_Y + 2, BRASS_LIGHT);
            g.fill(x + 1, BUTTON_Y + BUTTON_H - 2, x + w - 1, BUTTON_Y + BUTTON_H - 1, BRASS_DARK);
        }
        g.drawString(font, label, x + (w - font.width(label) + 1) / 2, BUTTON_Y + 8, can ? BROWN : FAINT, false);
    }

    private boolean batches() {
        return menu.benchLevel() >= BenchBlock.BATCH_LEVEL;
    }

    private int times() {
        return batches() ? batch : 1;
    }

    /** The accepted item the player carries, otherwise another one every second. */
    private ItemStack icon(SizedIngredient cost) {
        for (ItemStack stack : minecraft.player.getInventory().items) {
            if (!stack.isEmpty() && cost.ingredient().test(stack)) {
                return stack.copyWithCount(1);
            }
        }
        final ItemStack[] items = cost.ingredient().getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[(int) (Util.getMillis() / 1000 % items.length)];
    }

    /** Item under the mouse, for the tooltips and JEI. */
    public ItemStack hovered() {
        final Card card = overCard();
        if (card != null) {
            return card.front.value().result();
        }
        if (chosen == null) {
            return ItemStack.EMPTY;
        }
        final List<Row> rows = rows(chosen.value());
        final List<RecipeHolder<BenchRecipe>> variants = variants();
        final Layout layout = layout(chosen.value(), rows.size(), variants.size());
        if (over(SIDE_X + SIDE_W / 2 - 8 * layout.scale, GRID_Y + 5, 16 * layout.scale, 16 * layout.scale)) {
            return chosen.value().result();
        }
        for (int i = 0; i < variants.size(); i++) {
            if (over(variantX(i, variants.size()), layout.variantsY, VARIANT - 1, VARIANT - 1)) {
                return variantIcon(variants, i);
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).help == null && over(layout.column(i), layout.row(i), layout.width(), layout.step - 2)) {
                return rows.get(i).icon;
            }
        }
        return ItemStack.EMPTY;
    }

    private void tooltips(GuiGraphics g, int mouseX, int mouseY) {
        // a card already has its name: the details are on the right
        final ItemStack item = overCard() == null ? hovered() : ItemStack.EMPTY;
        final int tab = overTab();
        if (!item.isEmpty()) {
            g.renderTooltip(font, item, mouseX, mouseY);
        } else if (tab >= 0 && tab != this.tab) {
            g.renderTooltip(font, tabName(menu.bench().tabs.get(tab)), mouseX, mouseY);
        } else if (over(0, 0, TABS_X - 6, 25)) {
            g.renderTooltip(font, font.split(Component.translatable("bench.therift.level.help." + menu.benchLevel()), 190), mouseX, mouseY);
        } else if (chosen != null) {
            final List<Row> rows = rows(chosen.value());
            final Layout layout = layout(chosen.value(), rows.size(), variants().size());
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).help != null && over(layout.column(i), layout.row(i), layout.width(), layout.step - 2)) {
                    g.renderTooltip(font, font.split(rows.get(i).help, 190), mouseX, mouseY);
                }
            }
            if (overButton() && !ready.contains(chosen)) {
                g.renderTooltip(font, Component.translatable("bench.therift.missing"), mouseX, mouseY);
            } else if (overStep() != 0) {
                g.renderTooltip(font, Component.translatable("bench.therift.batch"), mouseX, mouseY);
            }
        }
    }

    // --- mouse and keyboard -------------------------------------------------------------------------------

    private boolean overButton() {
        return over(buttonX(), BUTTON_Y, W - 8 - buttonX() - (batches() ? STEP_W + 1 : 0), BUTTON_H);
    }

    /** -1 or 1 over the buttons that change the size of the batch, 0 elsewhere. */
    private int overStep() {
        return !batches() ? 0 : over(SIDE_X + 8, BUTTON_Y, STEP_W, BUTTON_H) ? -1 : over(W - 8 - STEP_W, BUTTON_Y, STEP_W, BUTTON_H) ? 1 : 0;
    }

    private void step(int by) {
        batch = Mth.clamp(hasShiftDown() ? batch == 1 && by > 0 ? 10 : batch + 10 * by : batch + by, 1, BenchMenu.MAX_BATCH);
    }

    private int overTab() {
        int x = TABS_X;
        for (int i = 0; i < menu.bench().tabs.size(); i++) {
            if (over(x, 0, tabWidth(i), TAB_H)) {
                return i;
            }
            x += tabWidth(i) + 4;
        }
        return -1;
    }

    @Nullable
    private Card overCard() {
        for (int i = 0; i < ROWS * COLUMNS && scroll * COLUMNS + i < cards.size(); i++) {
            if (over(i % COLUMNS * (CARD_W + GAP), GRID_Y + i / COLUMNS * (CARD_H + GAP), CARD_W, CARD_H)) {
                return cards.get(scroll * COLUMNS + i);
            }
        }
        return null;
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    private void craft() {
        if (chosen != null && ready.contains(chosen)) {
            PacketDistributor.sendToServer(new BenchCraftPayload(menu.containerId, chosen.id(), times()));
            click();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        mx = Mth.floor((mouseX - left) / zoom);
        my = Mth.floor((mouseY - top) / zoom);
        final boolean typing = over(0, FOOT_Y, SEARCH_W, FOOT_H);
        search.setFocused(typing);
        setFocused(null);
        if (typing) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                search.setValue("");
            } else {
                search.mouseClicked((mouseX - left) / zoom, (mouseY - top) / zoom, button);
            }
            return true;
        }
        final int over = overTab();
        final Card card = overCard();
        if (over >= 0) {
            tab = over;
            scroll = 0;
            search.setValue("");
            filter();
            click();
        } else if (card != null) {
            choose(card.front);
            click();
        } else if (overReady()) {
            onlyReady = !onlyReady;
            filter();
            click();
        } else if (maxScroll() > 0 && over(BAR_X - 2, GRID_Y, 8, GRID_H)) {
            dragging = true;
            drag();
        } else if (chosen != null && overButton()) {
            craft();
        } else if (chosen != null && overStep() != 0) {
            step(overStep());
            click();
        } else if (chosen != null) {
            final List<RecipeHolder<BenchRecipe>> variants = variants();
            final int y = layout(chosen.value(), rows(chosen.value()).size(), variants.size()).variantsY;
            for (int i = 0; i < variants.size(); i++) {
                if (over(variantX(i, variants.size()), y, VARIANT - 1, VARIANT - 1)) {
                    choose(variants.get(i));
                    click();
                    break;
                }
            }
        }
        return true;
    }

    private void drag() {
        scroll = Mth.clamp(Math.round((my - GRID_Y - 8) / (float) (GRID_H - 16) * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            my = Mth.floor((mouseY - top) / zoom);
            drag();
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        mx = Mth.floor((mouseX - left) / zoom);
        my = Mth.floor((mouseY - top) / zoom);
        if (chosen != null && batches() && over(SIDE_X, BUTTON_Y, SIDE_W, BUTTON_H)) {
            step((int) Math.signum(dy));
        } else {
            scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, maxScroll());
        }
        return true;
    }

    @Override
    public boolean charTyped(char code, int modifiers) {
        return search.isFocused() && search.charTyped(code, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // the inventory key is a letter while one is typing
        if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            search.keyPressed(key, scan, modifiers);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            craft();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
