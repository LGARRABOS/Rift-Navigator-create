package fr.luc.therift.create;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.machine.MachineKind;
import fr.luc.therift.dimension.machine.MachineRecipe;
import fr.luc.therift.dimension.machine.MachineRecipes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Recettes de Create (et de ses addons, par type) traduites pour les machines de faille : concassage puis mouture au
 * broyeur, pressage et compactage a la presse, melange (chauffe : cout double, surchauffe : triple), fabrication mecanique
 * jusqu'a 12 objets et assemblage sequence a l'atelier, sans la forme ni les etapes. Une recette trop grande pour la machine
 * (emplacements, plus d'un fluide, fluide sans cuve) est laissee de cote.
 */
final class CreateRecipes {
    static final List<MachineRecipes.Source> SOURCES = List.of(
            source(MachineKind.CRUSHER, AllRecipeTypes.CRUSHING, 250, 100),
            source(MachineKind.CRUSHER, AllRecipeTypes.MILLING, 250, 100),
            source(MachineKind.PRESS, AllRecipeTypes.PRESSING, 150, 40),
            source(MachineKind.PRESS, AllRecipeTypes.COMPACTING, 150, 40),
            (kind, level) -> kind == MachineKind.PRESS ? packing(level, 150, 40) : List.of(),
            source(MachineKind.MIXER, AllRecipeTypes.MIXING, 500, 100),
            source(MachineKind.WORKSHOP, AllRecipeTypes.MECHANICAL_CRAFTING, 1000, 200),
            source(MachineKind.WORKSHOP, AllRecipeTypes.SEQUENCED_ASSEMBLY, 1000, 200));

    private CreateRecipes() {
    }

    private static MachineRecipes.Source source(MachineKind of, AllRecipeTypes type, int energy, int duration) {
        return (kind, level) -> kind == of ? convert(kind, level, type.getType(), energy, duration) : List.of();
    }

    private static int cost(int energy) {
        return Math.max(1, (int) Math.round(energy * DimensionConfig.CREATE_ENERGY.get()));
    }

    /**
     * Compactage : recettes d'etabli de 4 ou 9 objets identiques, comme la presse de Create sur un bassin. Un objet qui a
     * une recette de pressage (lingots) n'est jamais compacte : la presse ne saurait pas laquelle choisir.
     */
    private static List<RecipeHolder<MachineRecipe>> packing(Level level, int energy, int duration) {
        final Set<Item> pressed = new HashSet<>();
        MachineRecipes.own(MachineKind.PRESS, level).forEach(r -> r.value().ingredients().forEach(i -> add(pressed, i.ingredient())));
        for (RecipeHolder<MachineRecipe> r : convert(MachineKind.PRESS, level, AllRecipeTypes.PRESSING.getType(), energy, duration)) {
            r.value().ingredients().forEach(i -> add(pressed, i.ingredient()));
        }
        final List<RecipeHolder<MachineRecipe>> out = new ArrayList<>();
        for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!MechanicalPressBlockEntity.canCompress(holder.value()) || AllRecipeTypes.shouldIgnoreInAutomation(holder)) {
                continue;
            }
            final Ingredient ingredient = holder.value().getIngredients().get(0);
            final ItemStack result = holder.value().getResultItem(level.registryAccess());
            if (result.isEmpty() || Arrays.stream(ingredient.getItems())
                    .anyMatch(s -> pressed.contains(s.getItem()) || s.hasCraftingRemainingItem())) {
                continue;
            }
            out.add(new RecipeHolder<>(holder.id(), new MachineRecipe(MachineKind.PRESS,
                    List.of(new SizedIngredient(ingredient, holder.value().getIngredients().size())), Optional.empty(),
                    List.of(new MachineRecipe.Result(result.copy(), 1f)), FluidStack.EMPTY, cost(energy), duration)));
        }
        return out;
    }

    private static void add(Set<Item> items, Ingredient ingredient) {
        for (ItemStack stack : ingredient.getItems()) {
            items.add(stack.getItem());
        }
    }

    /**
     * Assemblage sequence : tout d'un coup, l'objet de depart et ce que chaque etape pose, autant de fois que de tours. Le
     * resultat principal garde sa chance de reussite ; les rebuts sont perdus.
     */
    @Nullable
    private static MachineRecipe sequence(MachineKind kind, SequencedAssemblyRecipe recipe, int energy, int duration) {
        final List<Ingredient> all = new ArrayList<>(List.of(recipe.getIngredient()));
        for (SequencedRecipe<?> step : recipe.getSequence()) {
            if (!step.getRecipe().getFluidIngredients().isEmpty()) {
                return null;
            }
            if (step.getRecipe() instanceof ItemApplicationRecipe application) {
                if (application.shouldKeepHeldItem()) {
                    return null;
                }
                all.addAll(Collections.nCopies(recipe.getLoops(), application.getRequiredHeldItem()));
            }
        }
        if (recipe.resultPool.isEmpty() || recipe.resultPool.get(0).getStack().isEmpty()) {
            return null;
        }
        final List<SizedIngredient> in = group(all);
        final List<MachineRecipe.Result> out =
                List.of(new MachineRecipe.Result(recipe.resultPool.get(0).getStack().copy(), recipe.getOutputChance()));
        return fits(kind, in, out) ? new MachineRecipe(kind, in, Optional.empty(), out, FluidStack.EMPTY, energy, duration) : null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<RecipeHolder<MachineRecipe>> convert(MachineKind kind, Level level, RecipeType type, int energy, int duration) {
        final List<RecipeHolder<MachineRecipe>> out = new ArrayList<>();
        for (RecipeHolder<?> holder : (List<RecipeHolder<?>>) level.getRecipeManager().getAllRecipesFor(type)) {
            try {
                final MachineRecipe recipe = convert(kind, level, holder.value(),
                        cost(energy), duration);
                if (recipe != null) {
                    out.add(new RecipeHolder<>(holder.id(), recipe));
                }
            } catch (RuntimeException e) {
                TheRift.LOGGER.warn("Recette {} illisible pour les machines de faille", holder.id(), e);
            }
        }
        return out;
    }

    @Nullable
    private static MachineRecipe convert(MachineKind kind, Level level, Recipe<?> recipe, int energy, int duration) {
        if (recipe instanceof SequencedAssemblyRecipe r) {
            return sequence(kind, r, energy, duration);
        }
        final List<SizedIngredient> in = group(recipe.getIngredients());
        final List<MachineRecipe.Result> out = new ArrayList<>();
        if (recipe instanceof ProcessingRecipe<?, ?> r) {
            r.getRollableResults().forEach(o -> {
                if (!o.getStack().isEmpty()) {
                    out.add(new MachineRecipe.Result(o.getStack().copy(), o.getChance()));
                }
            });
            final int factor = r.getRequiredHeat() == HeatCondition.SUPERHEATED ? 3 : r.getRequiredHeat() == HeatCondition.HEATED ? 2 : 1;
            if (kind != MachineKind.MIXER && !(r.getFluidIngredients().isEmpty() && r.getFluidResults().isEmpty())) {
                return null;
            }
            if (r.getFluidIngredients().size() > 1 || r.getFluidResults().size() > 1 || !fits(kind, in, out)
                    || in.isEmpty() && r.getFluidIngredients().isEmpty()) {
                return null;
            }
            return new MachineRecipe(kind, in, r.getFluidIngredients().stream().findFirst(), out,
                    r.getFluidResults().stream().findFirst().map(FluidStack::copy).orElse(FluidStack.EMPTY), energy * factor, duration);
        }
        if (recipe instanceof MechanicalCraftingRecipe r) {
            final ItemStack result = r.getResultItem(level.registryAccess());
            if (r.getWidth() * r.getHeight() > 12 || Math.max(r.getWidth(), r.getHeight()) > 4 || result.isEmpty()) {
                return null;
            }
            out.add(new MachineRecipe.Result(result.copy(), 1f));
            return new MachineRecipe(kind, in, Optional.empty(), out, FluidStack.EMPTY, energy, duration);
        }
        return null;
    }

    private static boolean fits(MachineKind kind, List<SizedIngredient> in, List<MachineRecipe.Result> out) {
        return in.size() <= kind.inputs && out.stream().map(r -> r.stack().getItem()).distinct().count() <= kind.outputs;
    }

    /** Ingredients identiques reunis en un seul, avec leur nombre. */
    private static List<SizedIngredient> group(List<Ingredient> ingredients) {
        final Map<Ingredient, Integer> counts = new LinkedHashMap<>();
        for (Ingredient ingredient : ingredients) {
            if (!ingredient.isEmpty()) {
                counts.merge(ingredient, 1, Integer::sum);
            }
        }
        final List<SizedIngredient> out = new ArrayList<>();
        counts.forEach((ingredient, count) -> out.add(new SizedIngredient(ingredient, count)));
        return out;
    }
}
