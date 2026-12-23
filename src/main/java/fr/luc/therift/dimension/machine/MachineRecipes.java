package fr.luc.therift.dimension.machine;

import fr.luc.therift.dimension.content.MachineContent;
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
 * Recettes de chaque machine, relues a chaque rechargement des donnees : les notres d'abord, puis celles qu'un autre
 * module traduit ({@link #EXTRA}, Create). La recette aux ingredients les plus nombreux passe devant.
 */
public final class MachineRecipes {
    /** Recettes d'un autre mod, traduites. */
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

    /** Client : ses recettes changent sans que leur gestionnaire change. */
    public static void clear() {
        CACHE.clear();
    }

    public static List<RecipeHolder<MachineRecipe>> all(MachineKind kind, Level level) {
        return CACHE.computeIfAbsent(level.getRecipeManager(), manager -> Collections.synchronizedMap(new EnumMap<>(MachineKind.class)))
                .computeIfAbsent(kind, k -> load(k, level));
    }

    /** Nos recettes seulement, sans celles d'un autre mod. */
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

    /** Cet objet sert-il dans une recette de cette machine ? */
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
