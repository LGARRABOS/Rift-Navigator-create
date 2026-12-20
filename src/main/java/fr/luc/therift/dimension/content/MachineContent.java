package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Machines du Rift Create (modeles du fil Blockbench valides par Luc le 20 decembre 2026, {@code blockbench/machines} :
 * {@code PARTS.md} decrit les parties animees). Blocs et etats seulement : l'energie de faille (UC, conduits, batterie),
 * les recettes et les convertisseurs vers la rotation de Create viendront plus tard. Pas d'import de Create ici : les
 * convertisseurs ne sont que des blocs, leur lien avec la rotation sera fait cote navigation / compat. Ressources par
 * {@code tools/make_machines.py}.
 */
public final class MachineContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    public static final DeferredBlock<RiftMachineBlock.Condenser> RIFT_CONDENSER = block("rift_condenser",
            RiftMachineBlock.Condenser::new, machine().lightLevel(s -> s.getValue(RiftMachineBlock.Condenser.BROKEN) ? 0 : 7));
    public static final DeferredBlock<RiftMachineBlock.Battery> RIFT_BATTERY = block("rift_battery",
            RiftMachineBlock.Battery::new, machine().lightLevel(s -> s.getValue(RiftMachineBlock.Battery.LEVEL) * 2));
    public static final DeferredBlock<RiftConduitBlock> RIFT_CONDUIT_T1 = block("rift_conduit_t1",
            p -> new RiftConduitBlock(3 / 16f, p), conduit());
    public static final DeferredBlock<RiftConduitBlock> RIFT_CONDUIT_T2 = block("rift_conduit_t2",
            p -> new RiftConduitBlock(4 / 16f, p), conduit());
    public static final DeferredBlock<RiftConduitBlock> RIFT_CONDUIT_T3 = block("rift_conduit_t3",
            p -> new RiftConduitBlock(5 / 16f, p), conduit());
    public static final DeferredBlock<RiftMachineBlock> RIFT_CRUSHER = block("rift_crusher", RiftMachineBlock::new, machine());
    public static final DeferredBlock<RiftMachineBlock> RIFT_PRESS = block("rift_press", RiftMachineBlock::new, machine());
    public static final DeferredBlock<RiftMachineBlock> RIFT_MIXER = block("rift_mixer", RiftMachineBlock::new, machine());
    public static final DeferredBlock<RiftMachineBlock.Drill> RIFT_DRILL = block("rift_drill", RiftMachineBlock.Drill::new,
            machine());
    public static final DeferredBlock<RiftMachineBlock> RIFT_WORKSHOP = block("rift_workshop", RiftMachineBlock::new,
            machine().lightLevel(s -> 5));
    public static final DeferredBlock<RiftMachineBlock> RIFT_PROTECTOR = block("rift_protector", RiftMachineBlock::new,
            machine().lightLevel(s -> 9));
    public static final DeferredBlock<RiftMachineBlock> ROTATION_TO_RIFT_CONVERTER = block("rotation_to_rift_converter",
            RiftMachineBlock::new, machine());
    public static final DeferredBlock<RiftMachineBlock> RIFT_TO_ROTATION_CONVERTER = block("rift_to_rotation_converter",
            RiftMachineBlock::new, machine());
    /** Ancre de The Rift (modele du fil Blockbench ; role a definir avec la version independante). */
    public static final DeferredBlock<RiftMachineBlock> THE_RIFT_ANCHOR = block("the_rift_anchor", RiftMachineBlock::new,
            machine().lightLevel(s -> 8));

    private MachineContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(MachineContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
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
