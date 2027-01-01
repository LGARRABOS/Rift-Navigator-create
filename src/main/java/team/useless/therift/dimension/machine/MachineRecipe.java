package team.useless.therift.dimension.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.dimension.content.MachineContent;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Recipe of a rift machine, shapeless. {@code energy} in mCU (in CU in the JSON), {@code duration} in ticks. Create's
 * recipes are translated into this type ({@code team.useless.therift.create.CreateRecipes}).
 */
public record MachineRecipe(MachineKind kind, List<SizedIngredient> ingredients, Optional<SizedFluidIngredient> fluid,
                            List<Result> results, FluidStack fluidResult, int energy, int duration) implements Recipe<RecipeInput> {

    /** Each item of the stack has the chance {@code chance} of coming out. */
    public record Result(ItemStack stack, float chance) {
        static final Codec<Result> CODEC = RecordCodecBuilder.create(i -> i.group(
                MapCodec.assumeMapUnsafe(ItemStack.CODEC).forGetter(Result::stack),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Result::chance)).apply(i, Result::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Result> STREAM_CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Result::stack, ByteBufCodecs.FLOAT, Result::chance, Result::new);
    }

    /**
     * Items to take from each input for this recipe, or null if some are missing. Each unit looks for its place by
     * moving the others if needed (matching): the result does not depend on the order of the slots.
     * @param strict all filled inputs must be used (workshop)
     */
    @Nullable
    public int[] match(IItemHandler items, int slots, boolean strict) {
        return match(ingredients, items, slots, strict);
    }

    /** The same search for any list of materials (also used by the benches). */
    @Nullable
    public static int[] match(List<SizedIngredient> ingredients, IItemHandler items, int slots, boolean strict) {
        final int units = ingredients.stream().mapToInt(SizedIngredient::count).sum();
        final SizedIngredient[] unit = new SizedIngredient[units];
        int n = 0;
        for (SizedIngredient ingredient : ingredients) {
            for (int i = 0; i < ingredient.count(); i++) {
                unit[n++] = ingredient;
            }
        }
        final int[] slotOf = new int[units];
        java.util.Arrays.fill(slotOf, -1);
        final int[] used = new int[slots];
        for (int u = 0; u < units; u++) {
            if (!place(u, unit, slotOf, used, items, new boolean[slots])) {
                return null;
            }
        }
        if (strict) {
            for (int s = 0; s < slots; s++) {
                if (used[s] == 0 && !items.getStackInSlot(s).isEmpty()) {
                    return null;
                }
            }
        }
        return used;
    }

    private static boolean place(int u, SizedIngredient[] unit, int[] slotOf, int[] used, IItemHandler items, boolean[] seen) {
        // first the slots not used yet: a strict recipe must take them all
        for (int pass = 0; pass < 2; pass++) {
            for (int s = 0; s < used.length; s++) {
                final ItemStack stack = items.getStackInSlot(s);
                if ((pass == 0) == (used[s] == 0) && used[s] < stack.getCount() && unit[u].ingredient().test(stack)) {
                    slotOf[u] = s;
                    used[s]++;
                    return true;
                }
            }
        }
        for (int s = 0; s < used.length; s++) {
            if (seen[s] || used[s] == 0 || !unit[u].ingredient().test(items.getStackInSlot(s))) {
                continue;
            }
            seen[s] = true;
            for (int other = 0; other < u; other++) {
                if (slotOf[other] == s) {
                    used[s]--;
                    slotOf[other] = -1;
                    if (place(other, unit, slotOf, used, items, seen) && used[s] < items.getStackInSlot(s).getCount()) {
                        slotOf[u] = s;
                        used[s]++;
                        return true;
                    }
                    if (slotOf[other] >= 0) {
                        used[slotOf[other]]--;
                    }
                    slotOf[other] = s;
                    used[s]++;
                }
            }
        }
        return false;
    }

    // --- vanilla recipe: only for loading, the lookup goes through MachineRecipes --------------------------

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return getResultItem(registries).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return results.isEmpty() ? ItemStack.EMPTY : results.getFirst().stack();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MachineContent.RECIPE_SERIALIZERS.get(kind).get();
    }

    @Override
    public RecipeType<?> getType() {
        return MachineContent.RECIPE_TYPES.get(kind).get();
    }

    public static final class Serializer implements RecipeSerializer<MachineRecipe> {
        private final MapCodec<MachineRecipe> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec;

        public Serializer(MachineKind kind) {
            codec = RecordCodecBuilder.<MachineRecipe>mapCodec(i -> i.group(
                    SizedIngredient.FLAT_CODEC.listOf().fieldOf("ingredients").forGetter(MachineRecipe::ingredients),
                    SizedFluidIngredient.FLAT_CODEC.optionalFieldOf("fluid").forGetter(MachineRecipe::fluid),
                    Result.CODEC.listOf().fieldOf("results").forGetter(MachineRecipe::results),
                    FluidStack.CODEC.optionalFieldOf("fluid_result", FluidStack.EMPTY).forGetter(MachineRecipe::fluidResult),
                    ExtraCodecs.POSITIVE_FLOAT.xmap(uc -> Math.round(uc * 1000), muc -> muc / 1000f).fieldOf("energy")
                            .forGetter(MachineRecipe::energy),
                    ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(MachineRecipe::duration)
            ).apply(i, (in, fluid, out, fluidOut, energy, duration) ->
                    new MachineRecipe(kind, in, fluid, out, fluidOut, energy, duration))).validate(r ->
                    r.results().size() > kind.outputs || r.ingredients().size() > kind.inputs
                            ? com.mojang.serialization.DataResult.error(() -> "Too many ingredients or results for " + kind)
                            : com.mojang.serialization.DataResult.success(r));
            streamCodec = StreamCodec.of((buf, r) -> {
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.ingredients());
                ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC).encode(buf, r.fluid());
                Result.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.results());
                FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, r.fluidResult());
                buf.writeVarInt(r.energy());
                buf.writeVarInt(r.duration());
            }, buf -> new MachineRecipe(kind, SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC).decode(buf),
                    Result.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), FluidStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readVarInt(), buf.readVarInt()));
        }

        @Override
        public MapCodec<MachineRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec() {
            return streamCodec;
        }
    }
}
