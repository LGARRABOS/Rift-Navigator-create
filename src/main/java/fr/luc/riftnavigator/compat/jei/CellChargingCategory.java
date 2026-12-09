package fr.luc.riftnavigator.compat.jei;

import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.content.RiftContent;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Categorie JEI « Chargeur de cellules » : cellule vide + poussiere de faille -> cellule pleine, avec la duree et le
 * stress a la vitesse de reference. Le bloc du chargeur est le catalyseur (enregistre dans {@link RiftJeiPlugin}).
 */
public class CellChargingCategory implements IRecipeCategory<CellChargingRecipe> {

    public static final RecipeType<CellChargingRecipe> TYPE =
            RecipeType.create(RiftNavigator.MOD_ID, "cell_charging", CellChargingRecipe.class);

    private static final int WIDTH = 150;
    private static final int HEIGHT = 50;
    private static final int TEXT_COLOR = 0xFF404040;

    private final IDrawable icon;

    public CellChargingCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(RiftContent.CELL_CHARGER_ITEM.get());
    }

    @Override
    public RecipeType<CellChargingRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.riftnavigator.category.cell_charging");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CellChargingRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(20, 4).setStandardSlotBackground().addItemStack(recipe.emptyCell());
        builder.addInputSlot(40, 4).setStandardSlotBackground().addItemStack(recipe.dust());
        builder.addOutputSlot(110, 4).setOutputSlotBackground().addItemStack(recipe.fullCell());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CellChargingRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(72, 4);
        builder.addText(List.of(
                        Component.translatable("jei.riftnavigator.cell_charging.units", recipe.units()),
                        Component.translatable("jei.riftnavigator.cell_charging.time",
                                format(recipe.seconds()), CellChargingRecipe.REFERENCE_RPM),
                        Component.translatable("jei.riftnavigator.cell_charging.stress", format(recipe.stress()))),
                        WIDTH, 26)
                .setPosition(0, 25)
                .setColor(TEXT_COLOR)
                .setTextAlignment(HorizontalAlignment.CENTER);
    }

    /** Nombre sans decimales inutiles (10 ; 1,25 ; 40). */
    private static String format(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return String.format(java.util.Locale.ROOT, "%.2f", value).replaceAll("0+$", "");
    }
}
