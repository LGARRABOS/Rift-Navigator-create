package team.useless.therift.navigation.compat.jei;

import team.useless.therift.dimension.content.CrystalContent;

import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorKeyData;
import team.useless.therift.dimension.content.EnergyContent;
import team.useless.therift.navigation.content.RiftContent;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * JEI compat (optional). JEI finds this plugin by itself thanks to the annotation, and only if it is installed: no
 * other class of the mod references JEI.
 * <p> JEI already shows the crafting table recipes (except special ones) and Create its own (crushing, mixing,
 * mechanical crafting, sequenced assembly). This plugin adds what is missing: the cell charger, an example of copying
 * an anchor key (special recipe, which JEI ignores), information pages for items whose use is not obvious, and hides
 * the {@code incomplete_*} items of sequenced assembly.
 */
@JeiPlugin
public class RiftJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = TheRift.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new CellChargingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(RiftContent.CELL_CHARGER_ITEM.get(), CellChargingCategory.TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(CellChargingCategory.TYPE, CellChargingRecipe.all());
        registration.addRecipes(RecipeTypes.CRAFTING, List.of(keyCopyExample()));
        addInfo(registration);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        // Unfinished items exist only in the middle of a sequenced assembly: Create shows them in its recipes, no need
        // to see them in the list.
        final List<ItemStack> hidden = Stream.of(RiftContent.INCOMPLETE_RIFT_CELL, RiftContent.INCOMPLETE_RIFT_CELL_REINFORCED,
                        RiftContent.INCOMPLETE_RIFT_GENERATOR, RiftContent.INCOMPLETE_ANCHOR, RiftContent.INCOMPLETE_EMITTER)
                .map(item -> new ItemStack(item.get()))
                .toList();
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
    }

    /**
     * Example of copying a key: an engraved key + two blank ones = two engraved keys (the original key stays in the
     * grid, as the key's information page says). Recipe only displayed, never registered in the game.
     */
    private static RecipeHolder<CraftingRecipe> keyCopyExample() {
        final ItemStack engraved = new ItemStack(RiftContent.ANCHOR_KEY.get());
        engraved.set(RiftContent.ANCHOR_KEY_DATA.get(), new AnchorKeyData(new UUID(0L, 0L), "RFT-0000",
                Component.translatable("jei.therift.anchor_key_copy.example").getString(), 1));
        final ItemStack blank = new ItemStack(RiftContent.ANCHOR_KEY.get());
        final NonNullList<Ingredient> ingredients = NonNullList.of(Ingredient.EMPTY,
                Ingredient.of(engraved), Ingredient.of(blank), Ingredient.of(blank));
        final ShapelessRecipe recipe = new ShapelessRecipe("", CraftingBookCategory.MISC, engraved.copyWithCount(2),
                ingredients);
        return new RecipeHolder<>(TheRift.id("jei/anchor_key_copy"), recipe);
    }

    private static void addInfo(IRecipeRegistration registration) {
        info(registration, "dimensional_anchor", RiftContent.ANCHOR_T1_ITEM.get());
        info(registration, "dimensional_anchor_t2", RiftContent.ANCHOR_T2_ITEM.get());
        info(registration, "mothership_anchor", RiftContent.MOTHERSHIP_ANCHOR_ITEM.get());
        info(registration, "connector_anchor", RiftContent.CONNECTOR_ANCHOR_ITEM.get());
        info(registration, "rift_connector", RiftContent.RIFT_CONNECTOR_ITEM.get());
        info(registration, "anchor_key", RiftContent.ANCHOR_KEY.get());
        info(registration, "rift_cell", EnergyContent.RIFT_CELL.get());
        info(registration, "rift_cell_reinforced", EnergyContent.RIFT_CELL_REINFORCED.get());
        info(registration, "rift_generator", RiftContent.GENERATOR_ITEM.get());
        info(registration, "rift_console", RiftContent.CONSOLE_ITEM.get());
        info(registration, "rift_emitter", RiftContent.EMITTER_ITEM.get());
        info(registration, "rift_emitter_t2", RiftContent.EMITTER_T2_ITEM.get());
        info(registration, "rift_emitter_t3", RiftContent.EMITTER_T3_ITEM.get());
        info(registration, "flywheel_bearing", RiftContent.FLYWHEEL_BEARING_ITEM.get());
        info(registration, "flywheel_mass", RiftContent.FLYWHEEL_MASS_ITEM.get());
        info(registration, "rift_ore", RiftContent.RIFT_ORE_ITEM.get());
        info(registration, "rift_dust", CrystalContent.RIFT_DUST.get());
        info(registration, "cell_charger", RiftContent.CELL_CHARGER_ITEM.get());
    }

    private static void info(IRecipeRegistration registration, String key, ItemLike item) {
        registration.addIngredientInfo(item, Component.translatable("jei.therift.info." + key));
    }
}
