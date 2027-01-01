package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.bench.BenchMenu;
import team.useless.therift.dimension.bench.BenchRecipe;
import team.useless.therift.dimension.bench.BenchStart;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menu and recipe type of the specialised benches; their blocks are with the furniture of the castaways ({@link RiggingContent}). */
public final class BenchContent {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, TheRift.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, TheRift.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<BenchMenu>> MENU = MENUS.register("bench", () -> IMenuTypeExtension.create(BenchMenu::new));
    public static final DeferredHolder<RecipeType<?>, RecipeType<BenchRecipe>> RECIPE = TYPES.register("bench", () -> RecipeType.simple(TheRift.id("bench")));
    public static final DeferredHolder<RecipeSerializer<?>, BenchRecipe.Serializer> SERIALIZER = SERIALIZERS.register("bench", BenchRecipe.Serializer::new);

    private BenchContent() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
        TYPES.register(modBus);
        SERIALIZERS.register(modBus);
        BenchStart.register();
    }
}
