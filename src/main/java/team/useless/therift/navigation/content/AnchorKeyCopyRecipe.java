package team.useless.therift.navigation.content;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Copying an anchor key, shapeless at the crafting table: one engraved key + N blank keys give N engraved keys, and the
 * original key stays in the grid (like copying a written book).
 */
public class AnchorKeyCopyRecipe extends CustomRecipe {

    public AnchorKeyCopyRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !assemble(input, level.registryAccess()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack original = ItemStack.EMPTY;
        int blanks = 0;
        for (int i = 0; i < input.size(); i++) {
            final ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(RiftContent.ANCHOR_KEY.get())) {
                return ItemStack.EMPTY;
            }
            if (AnchorKeyItem.data(stack) != null) {
                if (!original.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                original = stack;
            } else {
                blanks++;
            }
        }
        if (original.isEmpty() || blanks == 0) {
            return ItemStack.EMPTY;
        }
        return original.copyWithCount(blanks);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        final NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            final ItemStack stack = input.getItem(i);
            if (stack.is(RiftContent.ANCHOR_KEY.get()) && AnchorKeyItem.data(stack) != null) {
                remaining.set(i, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RiftContent.ANCHOR_KEY_COPY.get();
    }
}
