package team.useless.therift.navigation.compat.jei;

import team.useless.therift.TheRift;
import team.useless.therift.navigation.content.RiftContent;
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
 * JEI category "Cell charger": empty cell + rift dust -> full cell, with the time and the stress at the reference
 * speed. The charger's block is the catalyst (registered in {@link RiftJeiPlugin}).
 */
public class CellChargingCategory implements IRecipeCategory<CellChargingRecipe> {

    public static final RecipeType<CellChargingRecipe> TYPE =
            RecipeType.create(TheRift.MOD_ID, "cell_charging", CellChargingRecipe.class);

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
        return Component.translatable("jei.therift.category.cell_charging");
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
                        Component.translatable("jei.therift.cell_charging.units", recipe.units()),
                        Component.translatable("jei.therift.cell_charging.time",
                                format(recipe.seconds()), CellChargingRecipe.REFERENCE_RPM),
                        Component.translatable("jei.therift.cell_charging.stress", format(recipe.stress()))),
                        WIDTH, 26)
                .setPosition(0, 25)
                .setColor(TEXT_COLOR)
                .setTextAlignment(HorizontalAlignment.CENTER);
    }

    /** Number without needless decimals (10 ; 1.25 ; 40). */
    private static String format(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return String.format(java.util.Locale.ROOT, "%.2f", value).replaceAll("0+$", "");
    }
}
