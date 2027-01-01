package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.dimension.abyss.SpecimenBlock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocks specific to the abyss dungeon (structure of 30 December 2026): flesh and matter of the eye, nerve, crust to burn, walkway,
 * crystal tie, rifts and eaten bricks from the three other dungeons. No mechanism for now. The stone range is in {@link
 * DungeonContent}. Resources: {@code tools/make_abyss_dungeon.py}.
 */
public final class AbyssDungeonContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();
    /** For {@code /rift blocks}. */
    public static final Set<String> NAMES = new LinkedHashSet<>();

    public static final DeferredBlock<Block> PILLAR_BASE = block("abyss_pillar_base", Block::new, stone());
    public static final DeferredBlock<Block> PILLAR_CAPITAL = block("abyss_pillar_capital", Block::new, stone());
    public static final DeferredBlock<Block> EYELID = block("abyss_eyelid", Block::new, flesh());
    public static final DeferredBlock<Block> EYELID_RIM = block("abyss_eyelid_rim", Block::new, flesh().lightLevel(s -> 4));
    public static final DeferredBlock<Block> EYE_WHITE = block("abyss_eye_white", Block::new, flesh().lightLevel(s -> 10));
    public static final DeferredBlock<Block> EYE_IRIS = block("abyss_eye_iris", Block::new, flesh().lightLevel(s -> 10));
    public static final DeferredBlock<Block> EYE_IRIS_LIGHT = block("abyss_eye_iris_light", Block::new, flesh().lightLevel(s -> 12));
    public static final DeferredBlock<Block> EYE_PUPIL = block("abyss_eye_pupil", Block::new, flesh());
    public static final DeferredBlock<RotatedPillarBlock> NERVE = block("abyss_nerve", RotatedPillarBlock::new, flesh().lightLevel(s -> 7));
    public static final DeferredBlock<Block> BLACK_CRUST = block("black_crust", Block::new, stone().sound(SoundType.BASALT).lightLevel(s -> 2));
    /** Bars of the prison. */
    public static final DeferredBlock<IronBarsBlock> BARS = block("abyss_bars", IronBarsBlock::new, stone().sound(SoundType.BASALT).noOcclusion());
    /** Walkway that will only be solid when looked at; full in the meantime. */
    public static final DeferredBlock<Block> GAZE_WALKWAY = block("gaze_walkway", TransparentBlock::new, clear().lightLevel(s -> 9));
    public static final DeferredBlock<Block> VAT_GLASS = block("vat_glass", TransparentBlock::new, clear().sound(SoundType.GLASS));
    /** Looks like a liquid, never flows. */
    public static final DeferredBlock<Block> VAT_LIQUID = block("vat_liquid", TransparentBlock::new, clear().sound(SoundType.SLIME_BLOCK).lightLevel(s -> 9));
    public static final DeferredBlock<Block> RIFT_BINDING = block("rift_binding", Block::new, stone().sound(SoundType.AMETHYST).lightLevel(s -> 13));
    public static final DeferredBlock<Block> RIFT_EDGE = block("rift_edge", Block::new, clear().lightLevel(s -> 14));
    /** Inside of a rift: you pass through it. */
    public static final DeferredBlock<Block> RIFT_DEPTH = block("rift_depth", Block::new, clear().noCollission().lightLevel(s -> 11));
    public static final DeferredBlock<Block> SWALLOWED_REEF = block("swallowed_reef_bricks", Block::new, stone());
    public static final DeferredBlock<Block> SWALLOWED_FOREST = block("swallowed_forest_bricks", Block::new, stone());
    public static final DeferredBlock<Block> SWALLOWED_CRYSTAL = block("swallowed_crystal_bricks", Block::new, stone());

    /** Socket of the factory, with a creature being copied drawn on it. */
    public static final DeferredBlock<SpecimenBlock> SOCKET = block("specimen_socket", SpecimenBlock::new, flesh().lightLevel(s -> 7));
    public static final Supplier<BlockEntityType<SpecimenBlock.Socket>> SOCKET_BE = ENTITIES.register("specimen_socket",
            () -> BlockEntityType.Builder.of(SpecimenBlock.Socket::new, SOCKET.get()).build(null));

    private AbyssDungeonContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                TAB_ORDER.forEach(item -> event.accept(item.get()));
            }
        });
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(2.5f, 6.0f).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static BlockBehaviour.Properties flesh() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_STEM).strength(2.0f, 6.0f).sound(SoundType.SCULK);
    }

    private static BlockBehaviour.Properties clear() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(1.5f, 6.0f).sound(SoundType.AMETHYST).noOcclusion()
                .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false);
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
        final DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        NAMES.add(name);
        return block;
    }
}
