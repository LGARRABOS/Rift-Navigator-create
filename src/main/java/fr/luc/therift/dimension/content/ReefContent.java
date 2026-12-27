package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocs de l'ancien fond marin des recifs (planche validee par Luc le 27 decembre 2026,
 * {@code blockbench/biomes/proposition_recifs}). Ressources generees par {@code tools/make_reefs.py}.
 */
public final class ReefContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();
    private static final String FAMILY = "Rift Reefs";

    public static final DeferredBlock<ColoredFallingBlock> REEF_SAND = block("reef_sand",
            p -> new ColoredFallingBlock(new ColorRGBA(0xdebe94), p), soft(MapColor.SAND, SoundType.SAND, 0.5f));
    public static final DeferredBlock<ColoredFallingBlock> SHELL_GRAVEL = block("shell_gravel",
            p -> new ColoredFallingBlock(new ColorRGBA(0xcaac94), p), soft(MapColor.SAND, SoundType.GRAVEL, 0.6f));
    public static final DeferredBlock<Block> REEF_SANDSTONE = block("reef_sandstone", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(0.8f));
    public static final DeferredBlock<Block> ROSE_CORAL_BLOCK = coralBlock("rose_coral_block", MapColor.COLOR_PINK);
    public static final DeferredBlock<Block> AMBER_CORAL_BLOCK = coralBlock("amber_coral_block", MapColor.COLOR_ORANGE);
    public static final DeferredBlock<Block> TURQUOISE_CORAL_BLOCK = coralBlock("turquoise_coral_block", MapColor.COLOR_CYAN);
    public static final DeferredBlock<Block> BLEACHED_CORAL_BLOCK = coralBlock("bleached_coral_block", MapColor.TERRACOTTA_WHITE);
    public static final DeferredBlock<ReefPlantBlock> ROSE_CORAL = plant("rose_coral", MapColor.COLOR_PINK, 0);
    public static final DeferredBlock<ReefPlantBlock> AMBER_CORAL = plant("amber_coral", MapColor.COLOR_ORANGE, 0);
    public static final DeferredBlock<ReefPlantBlock> TURQUOISE_CORAL = plant("turquoise_coral", MapColor.COLOR_CYAN, 0);
    public static final DeferredBlock<ReefPlantBlock> BLEACHED_CORAL = plant("bleached_coral", MapColor.TERRACOTTA_WHITE, 0);
    public static final DeferredBlock<ReefPlantBlock> SEA_ANEMONE = plant("sea_anemone", MapColor.COLOR_MAGENTA, 5);
    public static final DeferredBlock<ReefPlantBlock> TUBE_SPONGE = plant("tube_sponge", MapColor.COLOR_YELLOW, 0);
    public static final DeferredBlock<GiantKelpBlock> GIANT_KELP = block("giant_kelp", GiantKelpBlock::new,
            plantProperties(MapColor.PLANT).lightLevel(s -> s.getValue(GiantKelpBlock.PART) == GiantKelpBlock.Part.BULB ? 11 : 2));
    public static final DeferredBlock<Block> BARNACLED_PLANKS = block("barnacled_planks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.0f, 3.0f)
                    .sound(SoundType.WOOD).ignitedByLava());

    private ReefContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(ReefContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    private static BlockBehaviour.Properties soft(MapColor color, SoundType sound, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(hardness).sound(sound);
    }

    private static BlockBehaviour.Properties plantProperties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak().sound(SoundType.WET_GRASS)
                .pushReaction(PushReaction.DESTROY);
    }

    private static DeferredBlock<Block> coralBlock(String name, MapColor color) {
        return block(name, Block::new, BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(1.5f, 6.0f).sound(SoundType.CORAL_BLOCK));
    }

    private static DeferredBlock<ReefPlantBlock> plant(String name, MapColor color, int light) {
        // meme eclairement que l'eau (2) au moins quand elle est dans l'eau
        return block(name, p -> new ReefPlantBlock(p, BiomePlantBlock.GRASS), plantProperties(color)
                .lightLevel(s -> Math.max(light, s.getValue(ReefPlantBlock.SUBMERGED) ? 2 : 0)));
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        final DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        BiomeContent.FAMILY.put(name, FAMILY);
        return block;
    }
}
