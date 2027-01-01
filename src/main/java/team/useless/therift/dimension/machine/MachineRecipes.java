package team.useless.therift.dimension.machine;

import team.useless.therift.dimension.content.MachineContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Recipes of each machine, read again at each data reload: ours first, then those another module translates ({@link
 * #EXTRA}, Create). The recipe with the most ingredients goes first.
 */
public final class MachineRecipes {
    /** Recipes from another mod, translated. */
    @FunctionalInterface
    public interface Source {
        List<RecipeHolder<MachineRecipe>> recipes(MachineKind kind, Level level);
    }

    public static final List<Source> EXTRA = new ArrayList<>();
    private static final Map<RecipeManager, Map<MachineKind, List<RecipeHolder<MachineRecipe>>>> CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    public record Found(RecipeHolder<MachineRecipe> recipe, int[] used) {
    }

    private MachineRecipes() {
    }

    /** Client: its recipes change without their manager changing. */
    public static void clear() {
        CACHE.clear();
    }

    public static List<RecipeHolder<MachineRecipe>> all(MachineKind kind, Level level) {
        return CACHE.computeIfAbsent(level.getRecipeManager(), manager -> Collections.synchronizedMap(new EnumMap<>(MachineKind.class)))
                .computeIfAbsent(kind, k -> load(k, level));
    }

    /** Our recipes only, without those of another mod. */
    public static List<RecipeHolder<MachineRecipe>> own(MachineKind kind, Level level) {
        return level.getRecipeManager().getAllRecipesFor(MachineContent.RECIPE_TYPES.get(kind).get());
    }

    private static List<RecipeHolder<MachineRecipe>> load(MachineKind kind, Level level) {
        final Comparator<RecipeHolder<MachineRecipe>> order = Comparator.<RecipeHolder<MachineRecipe>>comparingInt(
                r -> -r.value().ingredients().stream().mapToInt(net.neoforged.neoforge.common.crafting.SizedIngredient::count).sum())
                .thenComparing(r -> r.id().toString());
        final List<RecipeHolder<MachineRecipe>> list = new ArrayList<>(own(kind, level));
        list.sort(order);
        for (Source source : EXTRA) {
            final List<RecipeHolder<MachineRecipe>> extra = new ArrayList<>(source.recipes(kind, level));
            extra.sort(order);
            list.addAll(extra);
        }
        return list;
    }

    @Nullable
    public static Found find(MachineKind kind, Level level, IItemHandler items, FluidStack fluid) {
        for (RecipeHolder<MachineRecipe> holder : all(kind, level)) {
            final MachineRecipe recipe = holder.value();
            if (recipe.fluid().isPresent() && !recipe.fluid().get().test(fluid)) {
                continue;
            }
            final int[] used = recipe.match(items, kind.inputs, kind == MachineKind.WORKSHOP);
            if (used != null) {
                return new Found(holder, used);
            }
        }
        return null;
    }

    /** Is this item used in a recipe of this machine? */
    public static boolean uses(MachineKind kind, Level level, ItemStack stack) {
        for (RecipeHolder<MachineRecipe> holder : all(kind, level)) {
            for (var ingredient : holder.value().ingredients()) {
                if (ingredient.ingredient().test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }
}
