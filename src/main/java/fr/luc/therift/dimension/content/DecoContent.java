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
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Gamme decorative (demande de Luc, 8 decembre 2026) : pierre de faille, laiton, cristal et lumiere.
 * <p>
 * Registres a part de {@code RiftContent} (un autre chantier modifie ce fichier) ; les objets sont ajoutes a
 * l'onglet creatif « The Rift » par {@link BuildCreativeModeTabContentsEvent}, dans l'ordre d'enregistrement.
 * Ressources generees par {@code tools/make_deco.py}.
 */
public final class DecoContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    // --- Pierre de faille ---

    public static final DeferredBlock<Block> RIFTSTONE = block("riftstone", Block::new, stone(1.5f));
    public static final DeferredBlock<SlabBlock> RIFTSTONE_SLAB = slab("riftstone_slab", stone(1.5f));
    public static final DeferredBlock<StairBlock> RIFTSTONE_STAIRS = stairs("riftstone_stairs", RIFTSTONE, stone(1.5f));
    public static final DeferredBlock<WallBlock> RIFTSTONE_WALL = wall("riftstone_wall", stone(1.5f));

    public static final DeferredBlock<Block> POLISHED_RIFTSTONE = block("polished_riftstone", Block::new, polished());
    public static final DeferredBlock<SlabBlock> POLISHED_RIFTSTONE_SLAB = slab("polished_riftstone_slab", polished());
    public static final DeferredBlock<StairBlock> POLISHED_RIFTSTONE_STAIRS =
            stairs("polished_riftstone_stairs", POLISHED_RIFTSTONE, polished());

    public static final DeferredBlock<Block> RIFTSTONE_BRICKS = block("riftstone_bricks", Block::new, bricks());
    public static final DeferredBlock<SlabBlock> RIFTSTONE_BRICK_SLAB = slab("riftstone_brick_slab", bricks());
    public static final DeferredBlock<StairBlock> RIFTSTONE_BRICK_STAIRS =
            stairs("riftstone_brick_stairs", RIFTSTONE_BRICKS, bricks());
    public static final DeferredBlock<WallBlock> RIFTSTONE_BRICK_WALL = wall("riftstone_brick_wall", bricks());

    public static final DeferredBlock<Block> SMALL_RIFTSTONE_BRICKS = block("small_riftstone_bricks", Block::new, bricks());
    public static final DeferredBlock<SlabBlock> SMALL_RIFTSTONE_BRICK_SLAB = slab("small_riftstone_brick_slab", bricks());
    public static final DeferredBlock<StairBlock> SMALL_RIFTSTONE_BRICK_STAIRS =
            stairs("small_riftstone_brick_stairs", SMALL_RIFTSTONE_BRICKS, bricks());
    public static final DeferredBlock<WallBlock> SMALL_RIFTSTONE_BRICK_WALL = wall("small_riftstone_brick_wall", bricks());

    public static final DeferredBlock<Block> CHISELED_RIFTSTONE =
            block("chiseled_riftstone", Block::new, polished().lightLevel(s -> 4));
    public static final DeferredBlock<RotatedPillarBlock> RIFTSTONE_PILLAR =
            block("riftstone_pillar", RotatedPillarBlock::new, polished());
    public static final DeferredBlock<Block> VEINED_RIFTSTONE_BRICKS =
            block("veined_riftstone_bricks", Block::new, bricks().lightLevel(s -> 4));

    // --- Laiton ---

    public static final DeferredBlock<Block> BRASS_HULL_PLATING = block("brass_hull_plating", Block::new, brass());
    public static final DeferredBlock<SlabBlock> BRASS_HULL_PLATING_SLAB = slab("brass_hull_plating_slab", brass());
    public static final DeferredBlock<StairBlock> BRASS_HULL_PLATING_STAIRS =
            stairs("brass_hull_plating_stairs", BRASS_HULL_PLATING, brass());
    public static final DeferredBlock<Block> ENGRAVED_BRASS =
            block("engraved_brass", Block::new, brass().lightLevel(s -> 4));
    public static final DeferredBlock<RotatedPillarBlock> BRASS_CRYSTAL_PILLAR =
            block("brass_crystal_pillar", RotatedPillarBlock::new, brass().lightLevel(s -> 6));
    public static final DeferredBlock<TransparentBlock> BRASS_GRATE =
            block("brass_grate", TransparentBlock::new, grate());
    public static final DeferredBlock<SlabBlock> BRASS_GRATE_SLAB = slab("brass_grate_slab", grate());

    // --- Cristal et lumiere ---

    public static final DeferredBlock<Block> RIFT_CRYSTAL_BLOCK = block("rift_crystal_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5f)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(s -> 10));
    public static final DeferredBlock<TransparentBlock> RIFT_GLASS = block("rift_glass", TransparentBlock::new, glass());
    public static final DeferredBlock<IronBarsBlock> RIFT_GLASS_PANE = block("rift_glass_pane", IronBarsBlock::new, glass());
    public static final DeferredBlock<RedstoneLampBlock> RIFT_LAMP = block("rift_lamp", RedstoneLampBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.3f).sound(SoundType.GLASS)
                    .lightLevel(s -> s.getValue(RedstoneLampBlock.LIT) ? 15 : 0)
                    .isValidSpawn((s, l, p, e) -> true));
    public static final DeferredBlock<LanternBlock> RIFT_LANTERN = block("rift_lantern", LanternBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().requiresCorrectToolForDrops()
                    .strength(3.5f).sound(SoundType.LANTERN).lightLevel(s -> 12).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));

    private DecoContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(DecoContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    // --- Proprietes ---

    private static BlockBehaviour.Properties stone(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE)
                .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(hardness, 6.0f).sound(SoundType.DEEPSLATE);
    }

    private static BlockBehaviour.Properties polished() {
        return stone(2.0f).sound(SoundType.POLISHED_DEEPSLATE);
    }

    private static BlockBehaviour.Properties bricks() {
        return stone(2.0f).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static BlockBehaviour.Properties brass() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_YELLOW).requiresCorrectToolForDrops()
                .strength(3.0f, 6.0f).sound(SoundType.COPPER);
    }

    private static BlockBehaviour.Properties grate() {
        return brass().sound(SoundType.COPPER_GRATE).noOcclusion()
                .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                .isValidSpawn((s, l, p, e) -> false);
    }

    private static BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.3f).sound(SoundType.GLASS)
                .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                .isRedstoneConductor((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false);
    }

    // --- Enregistrement ---

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static DeferredBlock<SlabBlock> slab(String name, BlockBehaviour.Properties properties) {
        return block(name, SlabBlock::new, properties);
    }

    private static DeferredBlock<WallBlock> wall(String name, BlockBehaviour.Properties properties) {
        return block(name, WallBlock::new, properties.forceSolidOn());
    }

    private static DeferredBlock<StairBlock> stairs(String name, DeferredBlock<? extends Block> base,
                                                    BlockBehaviour.Properties properties) {
        DeferredBlock<StairBlock> block = BLOCKS.register(name,
                () -> new StairBlock(base.get().defaultBlockState(), properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }
}
