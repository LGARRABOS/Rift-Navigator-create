package team.useless.therift.dimension.machine;

import team.useless.therift.dimension.bench.BenchRecipe;
import team.useless.therift.dimension.content.BenchContent;
import team.useless.therift.dimension.content.BlueprintItem;
import team.useless.therift.dimension.content.MachineContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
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

    /** Recipe of a bench made by the workshop: mCU and ticks. */
    private static final int BENCH_ENERGY = 250, BENCH_TICKS = 60;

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

    /** Recipes of the workshop that give this item: its own, and those of the benches, which it makes without a player. */
    public static List<RecipeHolder<MachineRecipe>> giving(Level level, Item wanted) {
        final List<RecipeHolder<MachineRecipe>> list = new ArrayList<>();
        for (RecipeHolder<MachineRecipe> own : all(MachineKind.WORKSHOP, level)) {
            if (own.value().results().getFirst().stack().is(wanted)) {
                list.add(own);
            }
        }
        for (RecipeHolder<BenchRecipe> holder : level.getRecipeManager().getAllRecipesFor(BenchContent.RECIPE.get())) {
            final BenchRecipe bench = holder.value();
            if (bench.result().is(wanted)) {
                final List<SizedIngredient> in = new ArrayList<>(bench.ingredients());
                // given back with the result, like everywhere else
                bench.blueprint().ifPresent(machine -> in.add(new SizedIngredient(DataComponentIngredient.of(false, BlueprintItem.of(machine)), 1)));
                list.add(new RecipeHolder<>(holder.id(), new MachineRecipe(MachineKind.WORKSHOP, in, Optional.empty(), List.of(new MachineRecipe.Result(bench.result(), 1)),
                        FluidStack.EMPTY, BENCH_ENERGY, BENCH_TICKS)));
            }
        }
        return list;
    }

    /** First of these recipes that can be made; the slots it does not use do not matter. */
    @Nullable
    public static Found find(List<RecipeHolder<MachineRecipe>> recipes, IItemHandler items) {
        for (RecipeHolder<MachineRecipe> holder : recipes) {
            final int[] used = holder.value().match(items, MachineKind.WORKSHOP.inputs, false);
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
