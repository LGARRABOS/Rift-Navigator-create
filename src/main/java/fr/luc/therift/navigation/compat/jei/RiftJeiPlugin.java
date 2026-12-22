package fr.luc.therift.navigation.compat.jei;

import fr.luc.therift.dimension.content.CrystalContent;

import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.anchor.AnchorKeyData;
import fr.luc.therift.dimension.content.EnergyContent;
import fr.luc.therift.navigation.content.RiftContent;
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
 * Compat JEI (optionnelle). JEI trouve ce plugin seul grace a l'annotation, et seulement s'il est installe : aucune
 * autre classe du mod ne reference JEI.
 * <p>
 * JEI affiche deja les recettes de l'etabli (sauf les speciales) et Create les siennes (concassage, melange,
 * fabrication mecanique, assemblage sequence). Ce plugin ajoute ce qui manque : le chargeur de cellules, un exemple
 * de copie de cle d'ancre (recette speciale, que JEI ignore), des pages d'information pour les objets dont l'usage
 * n'est pas evident, et masque les objets {@code incomplete_*} de l'assemblage sequence.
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
        // Les objets inacheves n'existent qu'au milieu d'un assemblage sequence : Create les montre dans ses
        // recettes, inutile de les voir dans la liste.
        final List<ItemStack> hidden = Stream.of(RiftContent.INCOMPLETE_RIFT_CELL, RiftContent.INCOMPLETE_RIFT_CELL_REINFORCED,
                        RiftContent.INCOMPLETE_RIFT_GENERATOR, RiftContent.INCOMPLETE_ANCHOR, RiftContent.INCOMPLETE_EMITTER)
                .map(item -> new ItemStack(item.get()))
                .toList();
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
    }

    /**
     * Exemple de la copie de cle : une cle gravee + deux vierges = deux cles gravees (la cle d'origine reste dans la
     * grille, ce que dit la page d'information de la cle). Recette affichee seulement, jamais enregistree dans le jeu.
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
