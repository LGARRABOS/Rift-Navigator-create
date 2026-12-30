package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;

/**
 * Terrain de The Rift (jalon 6a ; textures validees par Luc le 20 decembre 2026, {@code blockbench/terrain}).
 * <p>
 * Registres a part, comme {@link DecoContent} ; objets ajoutes a l'onglet « The Rift » apres la deco.
 * Ressources generees par {@code tools/make_terrain.py}. Rendu et brouillard de l'eau : {@code client/TerrainClient}.
 */
public final class TerrainContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, TheRift.MOD_ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    // --- Sol ---

    public static final DeferredBlock<Block> ABYSS_STONE = block("abyss_stone", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(3.0f, 6.0f).sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> RIFT_DIRT = block("rift_dirt", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.5f).sound(SoundType.GRAVEL));
    public static final DeferredBlock<RiftGrassBlock> RIFT_GRASS_BLOCK = block("rift_grass_block", RiftGrassBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_NYLIUM).randomTicks().strength(0.6f)
                    .sound(SoundType.GRASS));

    // --- Eau de faille ---

    public static final DeferredHolder<FluidType, FluidType> RIFT_WATER_TYPE = FLUID_TYPES.register("rift_water",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("block.therift.rift_water")
                    .fallDistanceModifier(0f).canExtinguish(true).canConvertToSource(true).supportsBoating(true)
                    .canHydrate(true).canSwim(true).canDrown(true).canPushEntity(true)
                    .pathType(PathType.WATER).adjacentPathType(PathType.WATER_BORDER)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH)
                    .lightLevel(2)));

    public static final DeferredHolder<Fluid, FlowingFluid> RIFT_WATER =
            FLUIDS.register("rift_water", () -> new BaseFlowingFluid.Source(waterProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_RIFT_WATER =
            FLUIDS.register("flowing_rift_water", () -> new BaseFlowingFluid.Flowing(waterProperties()) {
                @Override
                public void tick(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.material.FluidState state) {
                    if (!fr.luc.therift.dimension.reef.ReefWorks.holds(level, pos)) {
                        super.tick(level, pos, state);
                    }
                }
            });

    public static final DeferredBlock<LiquidBlock> RIFT_WATER_BLOCK = BLOCKS.register("rift_water",
            () -> new LiquidBlock(RIFT_WATER.get(), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .replaceable().noCollission().strength(100.0f).pushReaction(PushReaction.DESTROY).noLootTable()
                    .liquid().lightLevel(s -> 2)));
    public static final DeferredItem<BucketItem> RIFT_WATER_BUCKET = tab(ITEMS.register("rift_water_bucket",
            () -> new BucketItem(RIFT_WATER.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1))));

    private TerrainContent() {
    }

    private static BaseFlowingFluid.Properties waterProperties() {
        return new BaseFlowingFluid.Properties(RIFT_WATER_TYPE, RIFT_WATER, FLOWING_RIFT_WATER)
                .bucket(RIFT_WATER_BUCKET).block(RIFT_WATER_BLOCK)
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(5).explosionResistance(100f);
    }

    public static void register(IEventBus modBus) {
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(TerrainContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    // --- Enregistrement ---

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
