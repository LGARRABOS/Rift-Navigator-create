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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocs a mecanique de The Rift (jalon 6 ; planche {@code planche_mecanique_v1} validee par Luc le 20 decembre 2026,
 * {@code blockbench/mechanics}) : nuage de faille, cristal flottant, champignon pulsant (chapeau et pied), coeur de
 * derive. Registres a part, objets ajoutes a l'onglet apres la flore. Ressources generees par
 * {@code tools/make_mechanics.py}.
 */
public final class MechanicsContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    public static final DeferredBlock<RiftCloudBlock> RIFT_CLOUD = block("rift_cloud", RiftCloudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.3f).sound(SoundType.WOOL)
                    .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isRedstoneConductor((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false));
    public static final DeferredBlock<FloatingCrystalBlock> FLOATING_CRYSTAL = block("floating_crystal",
            FloatingCrystalBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(1.5f)
                    .sound(SoundType.AMETHYST).lightLevel(s -> 6).requiresCorrectToolForDrops());
    public static final DeferredBlock<PulseMushroomBlock> PULSE_MUSHROOM_BLOCK = block("pulse_mushroom_block",
            PulseMushroomBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .instrument(NoteBlockInstrument.BASS).strength(0.2f).sound(SoundType.WOOD)
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 12 : 2));
    public static final DeferredBlock<Block> PULSE_MUSHROOM_STEM = block("pulse_mushroom_stem", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).instrument(NoteBlockInstrument.BASS).strength(0.2f)
                    .sound(SoundType.WOOD));
    /** Coeur de derive : sous les iles derivantes, qu'il fait flotter et avancer ({@link DriftCoreBlock}). */
    public static final DeferredBlock<DriftCoreBlock> DRIFT_CORE = block("drift_core", DriftCoreBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(5.0f, 1200.0f).sound(SoundType.AMETHYST).lightLevel(s -> 8));

    private MechanicsContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(MechanicsContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }
}
