package team.useless.therift.dimension.bench;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.dimension.content.BenchContent;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * Recipe of a specialised bench: materials taken from the player's inventory, without a grid. {@code blueprint}: machine whose blueprint must be pinned on the bench, or carried; it is
 * never used up. {@code level}: level the bench must have. {@code data/therift/recipe/bench}, written through {@code tools/bench.py}.
 */
public record BenchRecipe(Bench bench, String tab, List<SizedIngredient> ingredients, Optional<ResourceLocation> blueprint, int level, ItemStack result) implements Recipe<RecipeInput> {
    /** Rows that fit in the screen. */
    public static final int MAX_INGREDIENTS = 6;

    private static final MapCodec<BenchRecipe> CODEC = RecordCodecBuilder.<BenchRecipe>mapCodec(i -> i.group(
            Bench.CODEC.fieldOf("bench").forGetter(BenchRecipe::bench),
            Codec.STRING.fieldOf("tab").forGetter(BenchRecipe::tab),
            SizedIngredient.FLAT_CODEC.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(BenchRecipe::ingredients),
            ResourceLocation.CODEC.optionalFieldOf("blueprint").forGetter(BenchRecipe::blueprint),
            Codec.intRange(1, BenchBlock.MAX_LEVEL).optionalFieldOf("level", 1).forGetter(BenchRecipe::level),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(BenchRecipe::result)).apply(i, BenchRecipe::new))
            .validate(r -> r.bench.tabs.contains(r.tab) ? DataResult.success(r) : DataResult.error(() -> "Unknown tab " + r.tab + " for " + r.bench));
    private static final StreamCodec<RegistryFriendlyByteBuf, BenchRecipe> STREAM_CODEC = StreamCodec.composite(
            Bench.STREAM_CODEC, BenchRecipe::bench, ByteBufCodecs.STRING_UTF8, BenchRecipe::tab,
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), BenchRecipe::ingredients,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), BenchRecipe::blueprint, ByteBufCodecs.VAR_INT, BenchRecipe::level, ItemStack.STREAM_CODEC, BenchRecipe::result, BenchRecipe::new);

    /** Recipes of a bench, in the order of its tabs, then by name. */
    public static List<RecipeHolder<BenchRecipe>> of(Level level, Bench bench) {
        return level.getRecipeManager().getAllRecipesFor(BenchContent.RECIPE.get()).stream().filter(r -> r.value().bench == bench)
                .sorted(Comparator.<RecipeHolder<BenchRecipe>>comparingInt(r -> bench.tabs.indexOf(r.value().tab)).thenComparing(r -> r.id().toString())).toList();
    }

    // --- Minecraft's recipe: only for loading, the benches look in the inventory themselves ------------------

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BenchContent.SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return BenchContent.RECIPE.get();
    }

    public static final class Serializer implements RecipeSerializer<BenchRecipe> {
        @Override
        public MapCodec<BenchRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BenchRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
