package team.useless.therift.dimension.compat;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.bench.Bench;
import team.useless.therift.dimension.bench.BenchBlock;
import team.useless.therift.dimension.bench.BenchRecipe;
import team.useless.therift.dimension.client.menu.BenchScreen;
import team.useless.therift.dimension.content.BlueprintItem;
import team.useless.therift.dimension.content.CrystalContent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.MachineContent;
import team.useless.therift.dimension.content.RiggingContent;
import team.useless.therift.dimension.machine.MachineKind;
import team.useless.therift.dimension.machine.MachineRecipe;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;

/**
 * JEI (optional) for the rift machines: one category per machine with recipes, the machines as catalysts of the Create
 * categories they can read, a distinct blueprint per machine.
 */
@JeiPlugin
public final class DimensionJei implements IModPlugin {
    private static final List<MachineKind> KINDS = Arrays.stream(MachineKind.values()).filter(MachineKind::hasRecipes).toList();

    @Override
    public ResourceLocation getPluginUid() {
        return TheRift.id("dimension_jei_plugin");
    }

    private static RecipeType<MachineRecipe> type(MachineKind kind) {
        return RecipeType.create(TheRift.MOD_ID, "machine_" + kind.name().toLowerCase(Locale.ROOT), MachineRecipe.class);
    }

    private static RecipeType<BenchRecipe> type(Bench bench) {
        return RecipeType.create(TheRift.MOD_ID, "bench_" + bench.getSerializedName(), BenchRecipe.class);
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ItemContent.BLUEPRINT.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return stack.get(ItemContent.BLUEPRINT_MACHINE.get());
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return String.valueOf(stack.get(ItemContent.BLUEPRINT_MACHINE.get()));
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        for (Bench bench : Bench.values()) {
            registration.addRecipeCategories(new BenchCategory(bench, registration.getJeiHelpers().getGuiHelper()));
        }
        KINDS.forEach(kind -> registration.addRecipeCategories(new Category(kind, registration.getJeiHelpers().getGuiHelper())));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (Bench bench : Bench.values()) {
            registration.addRecipeCatalyst(RiggingContent.bench(bench), type(bench));
        }
        KINDS.forEach(kind -> registration.addRecipeCatalyst(MachineContent.blockOf(kind), type(kind)));
        create(registration, MachineKind.CRUSHER, "crushing", "milling");
        create(registration, MachineKind.PRESS, "pressing", "automatic_packing");
        create(registration, MachineKind.MIXER, "mixing");
        create(registration, MachineKind.WORKSHOP, "mechanical_crafting", "sequenced_assembly");
    }

    private static void create(IRecipeCatalystRegistration registration, MachineKind kind, String... names) {
        for (String name : names) {
            registration.getJeiHelpers().getRecipeType(ResourceLocation.fromNamespaceAndPath("create", name))
                    .ifPresent(type -> registration.addRecipeCatalyst(MachineContent.blockOf(kind), type));
        }
    }

    /** JEI's keys on the items of the benches, whose screen has no slots. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(BenchScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory, BenchScreen screen, double mouseX, double mouseY) {
                final ItemStack item = screen.hovered();
                return item.isEmpty() ? Optional.empty() : factory.createBuilder(item).buildWithArea((int) mouseX, (int) mouseY, 1, 1);
            }
        });
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level != null) {
            for (Bench bench : Bench.values()) {
                registration.addRecipes(type(bench), BenchRecipe.of(Minecraft.getInstance().level, bench).stream().map(RecipeHolder::value).toList());
            }
            // our recipes only: Create's already have their category
            KINDS.forEach(kind -> registration.addRecipes(type(kind), Minecraft.getInstance().level.getRecipeManager()
                    .getAllRecipesFor(MachineContent.RECIPE_TYPES.get(kind).get()).stream().map(RecipeHolder::value).toList()));
        }
        registration.addIngredientInfo(RiggingContent.WORKBENCH.get(), Component.translatable("jei.therift.info.castaway_workbench"));
        registration.addIngredientInfo(RiggingContent.FORGE.get(), Component.translatable("jei.therift.info.castaway_anvil"));
        registration.addIngredientInfo(RiggingContent.NAVIGATION.get(), Component.translatable("jei.therift.info.navigation_table"));
        registration.addIngredientInfo(RiggingContent.MECHANIC.get(), Component.translatable("jei.therift.info.mechanic_bench"));
        info(registration, "condenser", MachineContent.RIFT_CONDENSER.get(), CrystalContent.RIFT_DUST.get(), ItemContent.RIFT_CRYSTAL.get());
        info(registration, "battery", MachineContent.RIFT_BATTERY.get());
        info(registration, "conduit", MachineContent.RIFT_CONDUIT_T1.get(), MachineContent.RIFT_CONDUIT_T2.get(), MachineContent.RIFT_CONDUIT_T3.get());
        info(registration, "press", MachineContent.blockOf(MachineKind.PRESS));
        info(registration, "workshop", MachineContent.blockOf(MachineKind.WORKSHOP));
        info(registration, "drill", MachineContent.RIFT_DRILL.get());
        info(registration, "converter", MachineContent.ROTATION_TO_RIFT_CONVERTER.get(), MachineContent.RIFT_TO_ROTATION_CONVERTER.get());
        registration.addIngredientInfo(ItemContent.RIFT_GLIDER.get(), Component.translatable("jei.therift.info.rift_glider"));
        registration.addIngredientInfo(ItemContent.RIFT_GRAPPLE.get(), Component.translatable("jei.therift.info.rift_grapple"));
        registration.addIngredientInfo(MachineContent.BLUEPRINTS.stream()
                .map(id -> BlueprintItem.of(TheRift.id(id))).toList(), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.therift.info.blueprint"));
    }

    private static void info(IRecipeRegistration registration, String key, ItemLike... items) {
        for (ItemLike item : items) {
            registration.addIngredientInfo(item, Component.translatable("jei.therift.info.machine." + key));
        }
    }

    private static final class BenchCategory implements IRecipeCategory<BenchRecipe> {
        private final Bench bench;
        private final IDrawable icon;

        BenchCategory(Bench bench, IGuiHelper helper) {
            this.bench = bench;
            this.icon = helper.createDrawableItemLike(RiggingContent.bench(bench));
        }

        @Override
        public RecipeType<BenchRecipe> getRecipeType() {
            return type(bench);
        }

        @Override
        public Component getTitle() {
            return RiggingContent.bench(bench).getName();
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return 160;
        }

        @Override
        public int getHeight() {
            // room for the level under the materials
            return bench == Bench.FORGE || bench == Bench.MECHANIC ? 33 : 22;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, BenchRecipe recipe, IFocusGroup focuses) {
            for (int i = 0; i < recipe.ingredients().size(); i++) {
                builder.addInputSlot(2 + i * 18, 3).setStandardSlotBackground().addItemStacks(List.of(recipe.ingredients().get(i).getItems()));
            }
            recipe.blueprint().ifPresent(machine -> builder.addInputSlot(2 + recipe.ingredients().size() * 18, 3).setStandardSlotBackground()
                    .addItemStack(BlueprintItem.of(machine)));
            builder.addOutputSlot(140, 3).setStandardSlotBackground().addItemStack(recipe.result());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, BenchRecipe recipe, IFocusGroup focuses) {
            builder.addRecipeArrow().setPosition(113, 3);
            if (recipe.level() > 1) {
                builder.addText(BenchBlock.levelName(recipe.level()), 60, 10).setPosition(2, 23);
            }
        }
    }

    private static final class Category implements IRecipeCategory<MachineRecipe> {
        private final MachineKind kind;
        private final IDrawable icon;

        Category(MachineKind kind, IGuiHelper helper) {
            this.kind = kind;
            this.icon = helper.createDrawableItemLike(MachineContent.blockOf(kind));
        }

        @Override
        public RecipeType<MachineRecipe> getRecipeType() {
            return type(kind);
        }

        @Override
        public Component getTitle() {
            return MachineContent.blockOf(kind).getName();
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return 160;
        }

        @Override
        public int getHeight() {
            return kind == MachineKind.WORKSHOP ? 66 : 50;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, MachineRecipe recipe, IFocusGroup focuses) {
            final int columns = kind == MachineKind.WORKSHOP ? 4 : 3;
            for (int i = 0; i < recipe.ingredients().size(); i++) {
                builder.addInputSlot(2 + i % columns * 18, 2 + i / columns * 18).setStandardSlotBackground()
                        .addItemStacks(List.of(recipe.ingredients().get(i).getItems()));
            }
            recipe.fluid().ifPresent(fluid -> builder.addInputSlot(58, 2).setStandardSlotBackground()
                    .setFluidRenderer(fluid.amount(), true, 16, 16)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(fluid.getFluids())));
            int i = 0;
            for (MachineRecipe.Result result : recipe.results()) {
                final var slot = builder.addOutputSlot(112 + i % 2 * 20, 2 + i / 2 * 18).setStandardSlotBackground().addItemStack(result.stack());
                if (result.chance() < 1) {
                    slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("machine.therift.chance", Math.round(result.chance() * 100))));
                }
                i++;
            }
            if (!recipe.fluidResult().isEmpty()) {
                builder.addOutputSlot(112 + i % 2 * 20, 2 + i / 2 * 18).setStandardSlotBackground()
                        .setFluidRenderer(recipe.fluidResult().getAmount(), true, 16, 16)
                        .addIngredient(NeoForgeTypes.FLUID_STACK, recipe.fluidResult());
            }
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, MachineRecipe recipe, IFocusGroup focuses) {
            builder.addRecipeArrow().setPosition(82, 3);
            builder.addText(Component.translatable("machine.therift.recipe", String.format(Locale.ROOT, "%.2f", recipe.energy() / 1000f),
                            recipe.duration() / 20), 160, 10)
                    .setPosition(0, getHeight() - 10).setColor(0xFF404040).setTextAlignment(HorizontalAlignment.CENTER);
        }
    }
}
