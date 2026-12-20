package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Flore et cultures de The Rift (jalon 6 ; planche {@code planche_flore_v1}, noms provisoires en attente de Luc).
 * <p>
 * Registres a part, comme {@link TerrainContent} ; objets ajoutes a l'onglet apres les cristaux. Tout pousse sur le sol
 * de The Rift (tag {@code therift:rift_soil}), les cultures sur la terre de faille labouree (houe sur la terre ou
 * l'herbe de faille). Ressources generees par {@code tools/make_flora.py}. Rend aussi le bois de The Rift inflammable.
 */
public final class FloraContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    // --- Sol cultivable ---

    public static final DeferredBlock<RiftFarmlandBlock> RIFT_FARMLAND = block("rift_farmland", RiftFarmlandBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).randomTicks().strength(0.6f)
                    .sound(SoundType.GRAVEL).isViewBlocking((s, l, p) -> true).isSuffocating((s, l, p) -> true));

    // --- Flore ---

    public static final DeferredBlock<RiftPlantBlock> RIFT_SHORT_GRASS = block("rift_short_grass",
            p -> new RiftPlantBlock(p, RiftPlantBlock.GRASS_SHAPE, true), plant(MapColor.WARPED_NYLIUM).replaceable());
    public static final DeferredBlock<RiftTallGrassBlock> TALL_RIFT_GRASS = BLOCKS.register("tall_rift_grass",
            () -> new RiftTallGrassBlock(plant(MapColor.WARPED_NYLIUM).replaceable()));
    public static final DeferredBlock<GlowMushroomBlock> GLOW_MUSHROOM = block("glow_mushroom", GlowMushroomBlock::new,
            plant(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.FUNGUS)
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 12 : 3).emissiveRendering((s, l, p) ->
                            s.getValue(BlockStateProperties.LIT)));
    /** Buisson : planté par ses baies (comme les baies sucrées), sans épines. */
    public static final DeferredBlock<RiftBerryBushBlock> RIFT_BERRY_BUSH = BLOCKS.register("rift_berry_bush",
            () -> new RiftBerryBushBlock(plant(MapColor.WARPED_NYLIUM).randomTicks().sound(SoundType.SWEET_BERRY_BUSH)));
    /** Bulbe de brume : planté par le bulbe, qui se mange. */
    public static final DeferredBlock<RiftPlantBlock> MIST_BULB_PLANT = BLOCKS.register("mist_bulb_plant",
            () -> new RiftPlantBlock(plant(MapColor.COLOR_LIGHT_GRAY), RiftPlantBlock.BULB_SHAPE, false));

    // --- Cultures (4 stades) ---

    public static final DeferredBlock<RiftCropBlock> SHARD_WHEAT_CROP = crop("shard_wheat", 0);
    public static final DeferredBlock<RiftCropBlock> SHADOW_ROOT_CROP = crop("shadow_roots", 0);
    public static final DeferredBlock<RiftCropBlock> LANTERN_BERRY_CROP = crop("lantern_berries", 9);

    // --- Objets ---

    public static final DeferredItem<Item> TALL_RIFT_GRASS_ITEM = tab(ITEMS.register("tall_rift_grass",
            () -> new DoubleHighBlockItem(TALL_RIFT_GRASS.get(), new Item.Properties())));
    public static final DeferredItem<Item> RIFT_BERRIES = tab(ITEMS.register("rift_berries",
            () -> new ItemNameBlockItem(RIFT_BERRY_BUSH.get(), new Item.Properties().food(food(2, 0.1f)))));
    public static final DeferredItem<Item> MIST_BULB = tab(ITEMS.register("mist_bulb",
            () -> new ItemNameBlockItem(MIST_BULB_PLANT.get(), new Item.Properties().food(food(3, 0.4f)))));

    public static final DeferredItem<Item> SHARD_WHEAT_SEEDS = seeds("shard_wheat_seeds", SHARD_WHEAT_CROP);
    public static final DeferredItem<Item> SHADOW_ROOT_SEEDS = seeds("shadow_root_seeds", SHADOW_ROOT_CROP);
    public static final DeferredItem<Item> LANTERN_BERRY_SEEDS = seeds("lantern_berry_seeds", LANTERN_BERRY_CROP);
    public static final DeferredItem<Item> SHARD_WHEAT = tab(ITEMS.registerSimpleItem("shard_wheat"));
    public static final DeferredItem<Item> SHADOW_ROOT = tab(ITEMS.registerSimpleItem("shadow_root",
            new Item.Properties().food(food(3, 0.6f))));
    public static final DeferredItem<Item> LANTERN_BERRY = tab(ITEMS.registerSimpleItem("lantern_berry",
            new Item.Properties().food(food(4, 0.3f))));
    public static final DeferredItem<Item> SHARD_BREAD = tab(ITEMS.registerSimpleItem("shard_bread",
            new Item.Properties().food(food(5, 0.6f))));

    private FloraContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(FloraContent::fillTab);
        modBus.addListener(FloraContent::commonSetup);
        NeoForge.EVENT_BUS.addListener(FloraContent::till);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    /** Houe sur la terre ou l'herbe de faille, air au-dessus : terre de faille labouree. */
    private static void till(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.HOE_TILL) {
            return;
        }
        BlockState state = event.getState();
        if (!state.is(TerrainContent.RIFT_DIRT.get()) && !state.is(TerrainContent.RIFT_GRASS_BLOCK.get())) {
            return;
        }
        BlockPos pos = event.getPos();
        if (event.getContext().getClickedFace() != Direction.DOWN && event.getLevel().getBlockState(pos.above()).isAir()) {
            event.setFinalState(RIFT_FARMLAND.get().defaultBlockState());
        }
    }

    /** Bois et plantes inflammables (memes valeurs que le chene, les feuilles et l'herbe). La foret petrifiee ne brule pas. */
    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FireBlock fire = (FireBlock) Blocks.FIRE;
            for (WoodContent.Species s : List.of(WoodContent.RIFT, WoodContent.MIST, WoodContent.DUSK)) {
                for (DeferredBlock<? extends Block> b : List.of(s.planks, s.slab, s.stairs, s.fence, s.fenceGate)) {
                    fire.setFlammable(b.get(), 5, 20);
                }
                fire.setFlammable(s.log.get(), 5, 5);
                fire.setFlammable(s.wood.get(), 5, 5);
                fire.setFlammable(s.leaves.get(), 30, 60);
            }
            for (DeferredBlock<? extends Block> b : List.of(RIFT_SHORT_GRASS, TALL_RIFT_GRASS, RIFT_BERRY_BUSH)) {
                fire.setFlammable(b.get(), 60, 100);
            }
        });
    }

    // --- Enregistrement ---

    private static BlockBehaviour.Properties plant(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);
    }

    private static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    private static DeferredBlock<RiftCropBlock> crop(String name, int light) {
        return BLOCKS.register(name, () -> new RiftCropBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                .noCollission().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY)
                .lightLevel(s -> s.getValue(RiftCropBlock.AGE) == RiftCropBlock.MAX_AGE ? light : 0),
                () -> switch (name) {
                    case "shard_wheat" -> SHARD_WHEAT_SEEDS.get();
                    case "shadow_roots" -> SHADOW_ROOT_SEEDS.get();
                    default -> LANTERN_BERRY_SEEDS.get();
                }));
    }

    private static DeferredItem<Item> seeds(String name, DeferredBlock<RiftCropBlock> crop) {
        return tab(ITEMS.register(name, () -> new ItemNameBlockItem(crop.get(), new Item.Properties())));
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        tab(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static <I extends Item> DeferredItem<I> tab(DeferredItem<I> item) {
        TAB_ORDER.add(item);
        return item;
    }
}
