package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocs propres au donjon de l'abime (bati du 30 decembre 2026) : chair et matieres de l'oeil, nerf, croute a bruler, passerelle,
 * attache de cristal, failles et briques rongees des trois autres donjons. Aucun mecanisme pour l'instant. La gamme de pierre est dans
 * {@link DungeonContent}. Ressources : {@code tools/make_abyss_dungeon.py}.
 */
public final class AbyssDungeonContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();
    /** Pour {@code /rift blocks}. */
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
    /** Passerelle qui ne sera solide que si on la regarde ; pleine en attendant. */
    public static final DeferredBlock<Block> GAZE_WALKWAY = block("gaze_walkway", TransparentBlock::new, clear().lightLevel(s -> 9));
    public static final DeferredBlock<Block> RIFT_BINDING = block("rift_binding", Block::new, stone().sound(SoundType.AMETHYST).lightLevel(s -> 13));
    public static final DeferredBlock<Block> RIFT_EDGE = block("rift_edge", Block::new, clear().lightLevel(s -> 14));
    /** Interieur d'une faille : on passe au travers. */
    public static final DeferredBlock<Block> RIFT_DEPTH = block("rift_depth", Block::new, clear().noCollission().lightLevel(s -> 11));
    public static final DeferredBlock<Block> SWALLOWED_REEF = block("swallowed_reef_bricks", Block::new, stone());
    public static final DeferredBlock<Block> SWALLOWED_FOREST = block("swallowed_forest_bricks", Block::new, stone());
    public static final DeferredBlock<Block> SWALLOWED_CRYSTAL = block("swallowed_crystal_bricks", Block::new, stone());

    private AbyssDungeonContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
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
