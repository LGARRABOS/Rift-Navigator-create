package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.dimension.machine.BatteryBlockEntity;
import team.useless.therift.dimension.machine.CondenserBlockEntity;
import team.useless.therift.dimension.machine.DrillBlockEntity;
import team.useless.therift.dimension.machine.MachineBlockEntity;
import team.useless.therift.dimension.machine.MachineKind;
import team.useless.therift.dimension.machine.MachineMenu;
import team.useless.therift.dimension.machine.MachineRecipe;
import team.useless.therift.dimension.machine.ProcessorBlockEntity;
import team.useless.therift.dimension.machine.RiftNetworks;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Rift machines (models of the Blockbench thread approved by the team on 20 December 2026, {@code blockbench/machines}; {@code
 * PARTS.md} describes the animated parts): blocks, block entities, recipe types, menu. How they work is in {@code
 * dimension/machine}. No Create import: the converters to rotation are simple blocks, replaced by {@code
 * team.useless.therift.create} ({@link #converters}) and hidden without it. Resources by {@code tools/make_machines.py}.
 */
public final class MachineContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, TheRift.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, TheRift.MOD_ID);

    /** Factory of the converters, given by the Create part before registration: (towards the rift?, properties). */
    public static BiFunction<Boolean, BlockBehaviour.Properties, Block> converters = (toRift, p) -> new RiftMachineBlock(p);

    public static final DeferredBlock<RiftMachineBlock.Condenser> RIFT_CONDENSER = block("rift_condenser",
            RiftMachineBlock.Condenser::new, machine().lightLevel(s -> s.getValue(RiftMachineBlock.Condenser.BROKEN) ? 0 : 7));
    public static final DeferredBlock<RiftMachineBlock.Battery> RIFT_BATTERY = block("rift_battery",
            RiftMachineBlock.Battery::new, machine().lightLevel(s -> s.getValue(RiftMachineBlock.Battery.LEVEL) * 2));
    public static final DeferredBlock<RiftConduitBlock> RIFT_CONDUIT_T1 = block("rift_conduit_t1",
            p -> new RiftConduitBlock(1, p), conduit());
    public static final DeferredBlock<RiftConduitBlock> RIFT_CONDUIT_T2 = block("rift_conduit_t2",
            p -> new RiftConduitBlock(2, p), conduit());
    public static final DeferredBlock<RiftConduitBlock> RIFT_CONDUIT_T3 = block("rift_conduit_t3",
            p -> new RiftConduitBlock(3, p), conduit());
    public static final DeferredBlock<RiftMachineBlock> RIFT_CRUSHER = block("rift_crusher", RiftMachineBlock::new, machine());
    public static final DeferredBlock<RiftMachineBlock> RIFT_PRESS = block("rift_press", RiftMachineBlock::new, machine());
    public static final DeferredBlock<RiftMachineBlock> RIFT_MIXER = block("rift_mixer", RiftMachineBlock::new, machine());
    public static final DeferredBlock<RiftMachineBlock.Drill> RIFT_DRILL = block("rift_drill", RiftMachineBlock.Drill::new,
            machine());
    public static final DeferredBlock<RiftMachineBlock> RIFT_WORKSHOP = block("rift_workshop", RiftMachineBlock::new,
            machine().lightLevel(s -> 5));
    public static final DeferredBlock<RiftMachineBlock> RIFT_PROTECTOR = block("rift_protector", RiftMachineBlock::new,
            machine().lightLevel(s -> 9));
    public static final DeferredBlock<Block> ROTATION_TO_RIFT_CONVERTER = block("rotation_to_rift_converter",
            p -> converters.apply(true, p), machine());
    public static final DeferredBlock<Block> RIFT_TO_ROTATION_CONVERTER = block("rift_to_rotation_converter",
            p -> converters.apply(false, p), machine());
    /** The Rift anchor (model of the Blockbench thread; role to be defined with the standalone version). */
    public static final DeferredBlock<RiftMachineBlock> THE_RIFT_ANCHOR = block("the_rift_anchor", RiftMachineBlock::new,
            machine().lightLevel(s -> 8));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CondenserBlockEntity>> CONDENSER_BE = ENTITIES.register(
            "rift_condenser", () -> BlockEntityType.Builder.of(CondenserBlockEntity::new, RIFT_CONDENSER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BatteryBlockEntity>> BATTERY_BE = ENTITIES.register(
            "rift_battery", () -> BlockEntityType.Builder.of(BatteryBlockEntity::new, RIFT_BATTERY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProcessorBlockEntity>> PROCESSOR_BE = ENTITIES.register(
            "rift_processor", () -> BlockEntityType.Builder.of(ProcessorBlockEntity::new, RIFT_CRUSHER.get(), RIFT_PRESS.get(),
                    RIFT_MIXER.get(), RIFT_WORKSHOP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrillBlockEntity>> DRILL_BE = ENTITIES.register(
            "rift_drill", () -> BlockEntityType.Builder.of(DrillBlockEntity::new, RIFT_DRILL.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> MACHINE_MENU = MENUS.register("machine",
            () -> IMenuTypeExtension.create(MachineMenu::new));

    /** Recipe types {@code therift:crushing}, {@code pressing}, {@code mixing} and {@code workshop}. */
    public static final Map<MachineKind, DeferredHolder<RecipeType<?>, RecipeType<MachineRecipe>>> RECIPE_TYPES = new EnumMap<>(MachineKind.class);
    public static final Map<MachineKind, DeferredHolder<RecipeSerializer<?>, MachineRecipe.Serializer>> RECIPE_SERIALIZERS = new EnumMap<>(MachineKind.class);

    static {
        Map.of(MachineKind.CRUSHER, "crushing", MachineKind.PRESS, "pressing", MachineKind.MIXER, "mixing", MachineKind.WORKSHOP, "workshop")
                .forEach((kind, name) -> {
                    RECIPE_TYPES.put(kind, TYPES.register(name, () -> RecipeType.simple(TheRift.id(name))));
                    RECIPE_SERIALIZERS.put(kind, SERIALIZERS.register(name, () -> new MachineRecipe.Serializer(kind)));
                });
    }

    /** Machines that require a blueprint, in the order of the creative tab. */
    public static final List<String> BLUEPRINTS = List.of("rift_condenser", "rift_conduit_t1", "rift_battery", "rift_press",
            "rift_drill", "rift_crusher", "rift_mixer", "rift_workshop");

    private MachineContent() {
    }

    public static MachineKind kindOf(BlockState state) {
        return state.is(RIFT_PRESS.get()) ? MachineKind.PRESS : state.is(RIFT_MIXER.get()) ? MachineKind.MIXER
                : state.is(RIFT_WORKSHOP.get()) ? MachineKind.WORKSHOP : MachineKind.CRUSHER;
    }

    /** One machine of each kind (JEI recipes). */
    public static Block blockOf(MachineKind kind) {
        return switch (kind) {
            case CONDENSER -> RIFT_CONDENSER.get();
            case BATTERY -> RIFT_BATTERY.get();
            case CRUSHER -> RIFT_CRUSHER.get();
            case PRESS -> RIFT_PRESS.get();
            case MIXER -> RIFT_MIXER.get();
            case DRILL -> RIFT_DRILL.get();
            case WORKSHOP -> RIFT_WORKSHOP.get();
        };
    }

    /** Entity of the block, or null for blocks that do nothing (protector, anchor). */
    @Nullable
    public static BlockEntity createEntity(BlockPos pos, BlockState state) {
        for (Supplier<? extends BlockEntityType<?>> type : List.<Supplier<? extends BlockEntityType<?>>>of(CONDENSER_BE, BATTERY_BE, PROCESSOR_BE, DRILL_BE)) {
            if (type.get().isValid(state)) {
                return type.get().create(pos, state);
            }
        }
        return null;
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        capabilities(event, CONDENSER_BE.get());
        capabilities(event, BATTERY_BE.get());
        capabilities(event, PROCESSOR_BE.get());
        capabilities(event, DRILL_BE.get());
    }

    private static <T extends MachineBlockEntity> void capabilities(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (machine, side) -> machine.automation(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (machine, side) -> machine.tank());
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        TYPES.register(modBus);
        SERIALIZERS.register(modBus);
        modBus.addListener(MachineContent::fillTab);
        modBus.addListener((RegisterCapabilitiesEvent event) -> capabilities(event));
        RiftNetworks.register();
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
            BLUEPRINTS.forEach(machine -> event.accept(BlueprintItem.of(TheRift.id(machine))));
        }
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(3.5f, 6.0f).sound(SoundType.NETHERITE_BLOCK).noOcclusion()
                .isRedstoneConductor((s, l, p) -> false);
    }

    private static BlockBehaviour.Properties conduit() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.0f).sound(SoundType.COPPER)
                .noOcclusion().lightLevel(s -> 3);
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }
}
