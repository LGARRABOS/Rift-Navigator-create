package fr.luc.riftnavigator.content;

import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.anchor.AnchorKeyData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import fr.luc.riftnavigator.rift.RiftEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Enregistrement de tout le contenu du mod : blocs, objets, entites de bloc, data components et onglet creatif.
 */
public final class RiftContent {

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RiftNavigator.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RiftNavigator.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RiftNavigator.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RiftNavigator.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, RiftNavigator.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, RiftNavigator.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, RiftNavigator.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RiftNavigator.MOD_ID);

    // --- Blocs ---

    public static final DeferredBlock<DimensionalAnchorBlock> ANCHOR_T1 = BLOCKS.register("dimensional_anchor",
            () -> new DimensionalAnchorBlock(1, machine(MapColor.COLOR_PURPLE).noOcclusion()));
    public static final DeferredBlock<DimensionalAnchorBlock> ANCHOR_T2 = BLOCKS.register("dimensional_anchor_t2",
            () -> new DimensionalAnchorBlock(2, machine(MapColor.COLOR_MAGENTA).lightLevel(s -> 7).noOcclusion()));
    /** Ancre de vaisseau-mere (tier 3) : posee sur un vaisseau, le portail d'arrivee s'ouvre au-dessus de lui. */
    public static final DeferredBlock<DimensionalAnchorBlock> MOTHERSHIP_ANCHOR = BLOCKS.register("mothership_anchor",
            () -> new DimensionalAnchorBlock(3, machine(MapColor.COLOR_PURPLE).lightLevel(s -> 9).noOcclusion()));
    /** Ancre connecteur (tier a part) : connecteur de faille et ancre a la fois. */
    public static final DeferredBlock<ConnectorAnchorBlock> CONNECTOR_ANCHOR = BLOCKS.register("connector_anchor",
            () -> new ConnectorAnchorBlock(machine(MapColor.COLOR_ORANGE).lightLevel(s -> 7).noOcclusion()));
    /** Connecteur de faille : amarrage automatique sans redstone, coque contre coque. */
    public static final DeferredBlock<RiftConnectorBlock> RIFT_CONNECTOR = BLOCKS.register("rift_connector",
            () -> new RiftConnectorBlock(machine(MapColor.COLOR_ORANGE).lightLevel(s -> 4).noOcclusion()));
    public static final DeferredBlock<RiftGeneratorBlock> GENERATOR = BLOCKS.register("rift_generator",
            () -> new RiftGeneratorBlock(machine(MapColor.COLOR_YELLOW).noOcclusion()));
    public static final DeferredBlock<RiftConsoleBlock> CONSOLE = BLOCKS.register("rift_console",
            () -> new RiftConsoleBlock(machine(MapColor.COLOR_YELLOW).lightLevel(s -> 4).noOcclusion()));
    public static final DeferredBlock<RiftEmitterBlock> EMITTER = BLOCKS.register("rift_emitter",
            () -> new RiftEmitterBlock(machine(MapColor.COLOR_YELLOW).lightLevel(s -> 5).noOcclusion(), 1));
    /** Emetteur tier 2 : necessaire pour changer de dimension. */
    public static final DeferredBlock<RiftEmitterBlock> EMITTER_T2 = BLOCKS.register("rift_emitter_t2",
            () -> new RiftEmitterBlock(machine(MapColor.COLOR_ORANGE).lightLevel(s -> 7).noOcclusion(), 2));
    /** Emetteur tier 3 : en plus, les passagers debout traversent la faille sans mourir. */
    public static final DeferredBlock<RiftEmitterBlock> EMITTER_T3 = BLOCKS.register("rift_emitter_t3",
            () -> new RiftEmitterBlock(machine(MapColor.COLOR_PURPLE).lightLevel(s -> 9).noOcclusion(), 3));
    public static final DeferredBlock<FlywheelBearingBlock> FLYWHEEL_BEARING = BLOCKS.register("flywheel_bearing",
            () -> new FlywheelBearingBlock(machine(MapColor.METAL).noOcclusion()));
    /** Masse de volant : bloc simple, compte par le palier voisin. */
    public static final DeferredBlock<Block> FLYWHEEL_MASS = BLOCKS.register("flywheel_mass",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.NETHERITE_BLOCK)
                    // Faces en retrait d un pixel sous le cadre : sans noOcclusion, les voisins masquaient leurs faces
                    .noOcclusion()));
    /** Minerai de faille, dans la pierre de l'End (voir data/riftnavigator/worldgen). */
    public static final DeferredBlock<DropExperienceBlock> RIFT_ORE = BLOCKS.register("rift_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 5), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(3.0f, 9.0f)
                    .requiresCorrectToolForDrops()
                    .lightLevel(s -> 3)
                    .sound(SoundType.STONE)));

    /** Chargeur de cellules : machine cinetique, arbre horizontal traversant. */
    public static final DeferredBlock<CellChargerBlock> CELL_CHARGER = BLOCKS.register("cell_charger",
            () -> new CellChargerBlock(machine(MapColor.COLOR_ORANGE).lightLevel(s -> 3).noOcclusion()));

    // --- Objets ---

    public static final DeferredItem<AnchorBlockItem> ANCHOR_T1_ITEM = ITEMS.registerItem("dimensional_anchor",
            p -> new AnchorBlockItem(ANCHOR_T1.get(), 1, p));
    public static final DeferredItem<AnchorBlockItem> ANCHOR_T2_ITEM = ITEMS.registerItem("dimensional_anchor_t2",
            p -> new AnchorBlockItem(ANCHOR_T2.get(), 2, p));
    public static final DeferredItem<BlockItem> MOTHERSHIP_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem(MOTHERSHIP_ANCHOR);
    public static final DeferredItem<BlockItem> CONNECTOR_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem(CONNECTOR_ANCHOR);
    public static final DeferredItem<BlockItem> RIFT_CONNECTOR_ITEM = ITEMS.registerSimpleBlockItem(RIFT_CONNECTOR);
    public static final DeferredItem<BlockItem> GENERATOR_ITEM = ITEMS.registerSimpleBlockItem(GENERATOR);
    public static final DeferredItem<BlockItem> CONSOLE_ITEM = ITEMS.registerSimpleBlockItem(CONSOLE);
    public static final DeferredItem<BlockItem> EMITTER_ITEM = ITEMS.registerSimpleBlockItem(EMITTER);
    public static final DeferredItem<BlockItem> EMITTER_T2_ITEM = ITEMS.registerSimpleBlockItem(EMITTER_T2);
    public static final DeferredItem<BlockItem> EMITTER_T3_ITEM = ITEMS.registerSimpleBlockItem(EMITTER_T3);
    public static final DeferredItem<BlockItem> FLYWHEEL_BEARING_ITEM = ITEMS.registerSimpleBlockItem(FLYWHEEL_BEARING);
    public static final DeferredItem<BlockItem> FLYWHEEL_MASS_ITEM = ITEMS.registerSimpleBlockItem(FLYWHEEL_MASS);
    public static final DeferredItem<BlockItem> RIFT_ORE_ITEM = ITEMS.registerSimpleBlockItem(RIFT_ORE);
    public static final DeferredItem<Item> RAW_RIFT = ITEMS.registerSimpleItem("raw_rift");
    public static final DeferredItem<RiftCellItem> RIFT_CELL = ITEMS.registerItem("rift_cell",
            p -> new RiftCellItem(RiftCellItem.CAPACITY, p), new Item.Properties().stacksTo(16));
    public static final DeferredItem<RiftCellItem> RIFT_CELL_REINFORCED = ITEMS.registerItem("rift_cell_reinforced",
            p -> new RiftCellItem(RiftCellItem.REINFORCED_CAPACITY, p), new Item.Properties().stacksTo(16));
    /** Poussiere de faille : concassage du fragment brut ou du chorus eclate. Recharge les cellules. */
    public static final DeferredItem<Item> RIFT_DUST = ITEMS.registerSimpleItem("rift_dust");
    /** Noyau de faille : mixage chauffe, ingredient de toutes les machines. */
    public static final DeferredItem<Item> RIFT_CORE = ITEMS.registerSimpleItem("rift_core");
    public static final DeferredItem<BlockItem> CELL_CHARGER_ITEM = ITEMS.registerSimpleBlockItem(CELL_CHARGER);

    // Objets en cours d'assemblage sequence (Create)
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_RIFT_CELL = incomplete("incomplete_rift_cell");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_RIFT_CELL_REINFORCED =
            incomplete("incomplete_rift_cell_reinforced");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_RIFT_GENERATOR =
            incomplete("incomplete_rift_generator");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_ANCHOR = incomplete("incomplete_anchor");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_EMITTER = incomplete("incomplete_emitter");

    public static final DeferredItem<AnchorKeyItem> ANCHOR_KEY = ITEMS.registerItem("anchor_key",
            AnchorKeyItem::new, new Item.Properties().stacksTo(16));

    // --- Entites de bloc ---

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DimensionalAnchorBlockEntity>> ANCHOR_BE =
            BLOCK_ENTITIES.register("dimensional_anchor", () -> BlockEntityType.Builder.of(
                    DimensionalAnchorBlockEntity::new, ANCHOR_T1.get(), ANCHOR_T2.get(), MOTHERSHIP_ANCHOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftGeneratorBlockEntity>> GENERATOR_BE =
            BLOCK_ENTITIES.register("rift_generator", () -> BlockEntityType.Builder.of(
                    RiftGeneratorBlockEntity::new, GENERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftConsoleBlockEntity>> CONSOLE_BE =
            BLOCK_ENTITIES.register("rift_console", () -> BlockEntityType.Builder.of(
                    RiftConsoleBlockEntity::new, CONSOLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftEmitterBlockEntity>> EMITTER_BE =
            BLOCK_ENTITIES.register("rift_emitter", () -> BlockEntityType.Builder.of(
                    RiftEmitterBlockEntity::new, EMITTER.get(), EMITTER_T2.get(), EMITTER_T3.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FlywheelBearingBlockEntity>> FLYWHEEL_BEARING_BE =
            BLOCK_ENTITIES.register("flywheel_bearing", () -> BlockEntityType.Builder.of(
                    FlywheelBearingBlockEntity::new, FLYWHEEL_BEARING.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConnectorAnchorBlockEntity>> CONNECTOR_ANCHOR_BE =
            BLOCK_ENTITIES.register("connector_anchor", () -> BlockEntityType.Builder.of(
                    ConnectorAnchorBlockEntity::new, CONNECTOR_ANCHOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftConnectorBlockEntity>> RIFT_CONNECTOR_BE =
            BLOCK_ENTITIES.register("rift_connector", () -> BlockEntityType.Builder.of(
                    RiftConnectorBlockEntity::new, RIFT_CONNECTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CellChargerBlockEntity>> CELL_CHARGER_BE =
            BLOCK_ENTITIES.register("cell_charger", () -> BlockEntityType.Builder.of(
                    CellChargerBlockEntity::new, CELL_CHARGER.get()).build(null));

    // --- Recettes ---

    /** Copie d'une cle d'ancre gravee sur des cles vierges. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AnchorKeyCopyRecipe>> ANCHOR_KEY_COPY =
            RECIPE_SERIALIZERS.register("anchor_key_copy",
                    () -> new SimpleCraftingRecipeSerializer<>(AnchorKeyCopyRecipe::new));

    // --- Entites ---

    /** Faille (depart ou arrivee) : visuelle, sans collision, non sauvegardee. */
    public static final DeferredHolder<EntityType<?>, EntityType<RiftEntity>> RIFT = ENTITIES.register("rift",
            () -> EntityType.Builder.<RiftEntity>of(RiftEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .noSave()
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(10)
                    .build("rift"));

    // --- Data components ---

    /** Present sur une cle d'ancre gravee. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AnchorKeyData>> ANCHOR_KEY_DATA =
            COMPONENTS.registerComponentType("anchor_key", b -> b
                    .persistent(AnchorKeyData.CODEC)
                    .networkSynchronized(AnchorKeyData.STREAM_CODEC));

    /** Charge d'une cellule d'energie, en unites de charge (UC). Absent : cellule vide. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CELL_CHARGE =
            COMPONENTS.registerComponentType("cell_charge", b -> b
                    .persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    // --- Menus ---

    public static final DeferredHolder<MenuType<?>, MenuType<GeneratorMenu>> GENERATOR_MENU =
            MENUS.register("rift_generator", () -> IMenuTypeExtension.create(GeneratorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<ConsoleMenu>> CONSOLE_MENU =
            MENUS.register("rift_console", () -> IMenuTypeExtension.create(ConsoleMenu::new));

    // --- Onglet creatif dedie ---

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.riftnavigator"))
                    .icon(() -> new ItemStack(CONSOLE_ITEM.get()))
                    .displayItems((params, output) -> {
                        output.accept(CONSOLE_ITEM.get());
                        output.accept(GENERATOR_ITEM.get());
                        output.accept(EMITTER_ITEM.get());
                        output.accept(EMITTER_T2_ITEM.get());
                        output.accept(EMITTER_T3_ITEM.get());
                        output.accept(FLYWHEEL_BEARING_ITEM.get());
                        output.accept(FLYWHEEL_MASS_ITEM.get());
                        output.accept(CELL_CHARGER_ITEM.get());
                        output.accept(ANCHOR_T1_ITEM.get());
                        output.accept(ANCHOR_T2_ITEM.get());
                        output.accept(MOTHERSHIP_ANCHOR_ITEM.get());
                        output.accept(CONNECTOR_ANCHOR_ITEM.get());
                        output.accept(RIFT_CONNECTOR_ITEM.get());
                        output.accept(ANCHOR_KEY.get());
                        output.accept(RiftCellItem.full(RIFT_CELL.get()));
                        output.accept(RIFT_CELL.get());
                        output.accept(RiftCellItem.full(RIFT_CELL_REINFORCED.get()));
                        output.accept(RIFT_CELL_REINFORCED.get());
                        output.accept(RIFT_CORE.get());
                        output.accept(RIFT_DUST.get());
                        output.accept(RAW_RIFT.get());
                        output.accept(RIFT_ORE_ITEM.get());
                    })
                    .build());

    private RiftContent() {
    }

    private static DeferredItem<SequencedAssemblyItem> incomplete(String name) {
        return ITEMS.registerItem(name, SequencedAssemblyItem::new, new Item.Properties().stacksTo(1));
    }

    private static BlockBehaviour.Properties machine(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(3.5f, 6.0f)
                .sound(SoundType.NETHERITE_BLOCK);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        ENTITIES.register(modBus);
        TABS.register(modBus);
    }
}
