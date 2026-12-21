package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocs des biomes de The Rift (planche {@code planche_biomes_v4} validee par Luc le 21 decembre 2026,
 * {@code blockbench/biomes}) : recifs de faille, foret petrifiee, champs de cristaux, abime, plus les dalles, escaliers
 * et murets des pierres taillees. La generation dans le monde se branche dans l'etape 6a. Ressources generees par
 * {@code tools/make_biomes.py}.
 */
public final class BiomeContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();
    /** Identifiant -> famille, pour {@code /rift blocks}. */
    public static final Map<String, String> FAMILY = new LinkedHashMap<>();
    private static String family = "Rift Reefs";

    // ------------------------------------------------------------------ Recifs de faille

    public static final DeferredBlock<Block> GOLDEN_MOSS_BLOCK = block("golden_moss_block", Block::new,
            soft(MapColor.GOLD, SoundType.MOSS, 0.6f));
    public static final DeferredBlock<CarpetBlock> GOLDEN_MOSS_CARPET = block("golden_moss_carpet", CarpetBlock::new,
            carpet(MapColor.GOLD));
    public static final DeferredBlock<BiomePlantBlock> GOLDEN_GRASS = plant("golden_grass", BiomePlantBlock.GRASS,
            MapColor.GOLD, 0, true);
    public static final DeferredBlock<Block> MOSSY_RIFTSTONE = block("mossy_riftstone", Block::new,
            stone(MapColor.COLOR_PURPLE, 1.5f));
    public static final DeferredBlock<Block> COBBLED_RIFTSTONE = block("cobbled_riftstone", Block::new,
            stone(MapColor.COLOR_PURPLE, 2.0f));
    public static final DeferredBlock<Block> RIFT_MOSS_BLOCK = block("rift_moss_block", Block::new,
            soft(MapColor.COLOR_GREEN, SoundType.MOSS, 0.1f));
    public static final DeferredBlock<CarpetBlock> RIFT_MOSS_CARPET = block("rift_moss_carpet", CarpetBlock::new,
            carpet(MapColor.COLOR_GREEN));
    public static final DeferredBlock<VineBlock> RIFT_IVY = block("rift_ivy", VineBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).replaceable().noCollission().randomTicks()
                    .strength(0.2f).sound(SoundType.VINE).ignitedByLava().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<HangingPlantBodyBlock> HANGING_ROOTS_PLANT = BLOCKS.register("hanging_roots_plant",
            () -> new HangingPlantBodyBlock(hanging(MapColor.DIRT, 0), BiomeContent::hangingRoots));
    static {
        FAMILY.put("hanging_roots_plant", family);
    }

    public static final DeferredBlock<HangingPlantBlock> HANGING_ROOTS = block("hanging_roots",
            p -> new HangingPlantBlock(p, HANGING_ROOTS_PLANT), hanging(MapColor.DIRT, 0).randomTicks());
    public static final DeferredBlock<BiomePlantBlock> GOLDEN_REEF_FLOWER = plant("golden_reef_flower",
            BiomePlantBlock.FLOWER, MapColor.GOLD, 0, true);
    public static final DeferredBlock<BiomePlantBlock> BLUE_REEF_FLOWER = plant("blue_reef_flower",
            BiomePlantBlock.FLOWER, MapColor.COLOR_LIGHT_BLUE, 0, true);
    public static final DeferredBlock<BiomePlantBlock> GOLDEN_LANTERN_FLOWER = plant("golden_lantern_flower",
            BiomePlantBlock.FLOWER, MapColor.GOLD, 10, true);

    // ------------------------------------------------------------------ Foret petrifiee

    static {
        family = "Petrified Forest Biome";
    }

    public static final DeferredBlock<Block> RIFT_ASH = block("rift_ash", Block::new,
            soft(MapColor.COLOR_LIGHT_GRAY, SoundType.SAND, 0.5f));
    public static final DeferredBlock<SnowLayerBlock> RIFT_ASH_LAYER = block("rift_ash_layer", SnowLayerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).replaceable().forceSolidOff()
                    .strength(0.1f).sound(SoundType.SAND).isViewBlocking((s, l, p) -> s.getValue(SnowLayerBlock.LAYERS) >= 8)
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<ColoredFallingBlock> ASH_GRAVEL = block("ash_gravel",
            p -> new ColoredFallingBlock(new ColorRGBA(0x8a8784), p),
            soft(MapColor.STONE, SoundType.GRAVEL, 0.6f));
    public static final DeferredBlock<RotatedPillarBlock> RIFT_SLATE = block("rift_slate", RotatedPillarBlock::new,
            stone(MapColor.DEEPSLATE, 3.0f).sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> COBBLED_RIFT_SLATE = block("cobbled_rift_slate", Block::new,
            stone(MapColor.DEEPSLATE, 3.5f).sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> POLISHED_RIFT_SLATE = block("polished_rift_slate", Block::new,
            stone(MapColor.DEEPSLATE, 3.5f).sound(SoundType.POLISHED_DEEPSLATE));
    public static final DeferredBlock<Block> RIFT_SLATE_BRICKS = block("rift_slate_bricks", Block::new,
            stone(MapColor.DEEPSLATE, 3.5f).sound(SoundType.DEEPSLATE_BRICKS));
    public static final DeferredBlock<RotatedPillarBlock> BONE_LOG = block("bone_log", RotatedPillarBlock::new,
            stone(MapColor.SAND, 2.0f).sound(SoundType.BONE_BLOCK));
    public static final DeferredBlock<Block> BONE_PLANKS = block("bone_planks", Block::new,
            stone(MapColor.SAND, 2.0f).sound(SoundType.BONE_BLOCK));
    public static final DeferredBlock<BiomePlantBlock> DEAD_RIFT_BUSH = plant("dead_rift_bush", BiomePlantBlock.GRASS,
            MapColor.WOOD, 0, false);
    public static final DeferredBlock<GlowLichenBlock> PALE_LICHEN = block("pale_lichen", GlowLichenBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GLOW_LICHEN).replaceable().noCollission().strength(0.2f)
                    .sound(SoundType.GLOW_LICHEN).lightLevel(GlowLichenBlock.emission(7)).ignitedByLava()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BiomePlantBlock> ASH_MUSHROOM = plant("ash_mushroom", BiomePlantBlock.SMALL,
            MapColor.COLOR_LIGHT_GRAY, 6, false);

    // ------------------------------------------------------------------ Champs de cristaux

    static {
        family = "Crystal Fields";
    }

    public static final DeferredBlock<ColoredFallingBlock> CRYSTAL_SAND = block("crystal_sand",
            p -> new ColoredFallingBlock(new ColorRGBA(0xe6d2e6), p),
            soft(MapColor.COLOR_PINK, SoundType.SAND, 0.5f));
    public static final DeferredBlock<Block> CRYSTAL_SANDSTONE = block("crystal_sandstone", Block::new,
            stone(MapColor.COLOR_PINK, 0.8f));
    public static final DeferredBlock<Block> BANDED_STONE = block("banded_stone", Block::new,
            stone(MapColor.COLOR_PINK, 1.5f));
    public static final DeferredBlock<Block> PINK_BANDED_STONE = block("pink_banded_stone", Block::new,
            stone(MapColor.COLOR_PINK, 1.5f));
    public static final DeferredBlock<Block> WHITE_BANDED_STONE = block("white_banded_stone", Block::new,
            stone(MapColor.SNOW, 1.5f));
    public static final DeferredBlock<Block> MAUVE_BANDED_STONE = block("mauve_banded_stone", Block::new,
            stone(MapColor.COLOR_PURPLE, 1.5f));
    public static final DeferredBlock<Block> CYAN_CRYSTAL_BLOCK = block("cyan_crystal_block", Block::new,
            crystal(MapColor.COLOR_CYAN, 4));
    public static final DeferredBlock<Block> MAGENTA_CRYSTAL_BLOCK = block("magenta_crystal_block", Block::new,
            crystal(MapColor.COLOR_MAGENTA, 10));
    public static final DeferredBlock<Block> GEODE_SHELL = block("geode_shell", Block::new,
            stone(MapColor.COLOR_LIGHT_GRAY, 2.0f).sound(SoundType.CALCITE));
    public static final DeferredBlock<AmethystClusterBlock> CYAN_CRYSTAL_CLUSTER = cluster("cyan_crystal_cluster",
            MapColor.COLOR_CYAN, 4);
    public static final DeferredBlock<AmethystClusterBlock> MAGENTA_CRYSTAL_CLUSTER = cluster("magenta_crystal_cluster",
            MapColor.COLOR_MAGENTA, 6);
    public static final DeferredBlock<BuddingCrystalBlock> BUDDING_MAGENTA_CRYSTAL = block("budding_magenta_crystal",
            p -> new BuddingCrystalBlock(p, MAGENTA_CRYSTAL_CLUSTER),
            crystal(MapColor.COLOR_MAGENTA, 6).randomTicks().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BiomePlantBlock> CRYSTAL_SPROUTS = plant("crystal_sprouts", BiomePlantBlock.SMALL,
            MapColor.COLOR_MAGENTA, 3, false);

    // ------------------------------------------------------------------ Abime

    static {
        family = "The Abyss";
    }

    public static final DeferredBlock<Block> ABYSS_MOSS = block("abyss_moss", Block::new,
            stone(MapColor.COLOR_BLACK, 1.5f).sound(SoundType.NYLIUM));
    public static final DeferredBlock<Block> VEINED_ABYSS_MOSS = block("veined_abyss_moss", Block::new,
            stone(MapColor.COLOR_BLACK, 1.5f).sound(SoundType.NYLIUM).lightLevel(s -> 4));
    public static final DeferredBlock<CarpetBlock> ABYSS_MOSS_CARPET = block("abyss_moss_carpet", CarpetBlock::new,
            carpet(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> COBBLED_ABYSS_STONE = block("cobbled_abyss_stone", Block::new,
            stone(MapColor.COLOR_BLACK, 2.0f));
    public static final DeferredBlock<Block> CRACKED_ABYSS_STONE = block("cracked_abyss_stone", Block::new,
            stone(MapColor.COLOR_BLACK, 1.5f).lightLevel(s -> 6));
    public static final DeferredBlock<Block> CRIMSON_PULSE_MUSHROOM_BLOCK = block("crimson_pulse_mushroom_block",
            Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_HYPHAE).instrument(NoteBlockInstrument.BASS)
                    .strength(0.2f).sound(SoundType.WART_BLOCK).lightLevel(s -> 10).ignitedByLava());
    public static final DeferredBlock<HangingPlantBodyBlock> ABYSS_TENDRILS_PLANT = BLOCKS.register("abyss_tendrils_plant",
            () -> new HangingPlantBodyBlock(hanging(MapColor.CRIMSON_STEM, 0), BiomeContent::abyssTendrils));
    static {
        FAMILY.put("abyss_tendrils_plant", family);
    }

    public static final DeferredBlock<HangingPlantBlock> ABYSS_TENDRILS = block("abyss_tendrils",
            p -> new HangingPlantBlock(p, ABYSS_TENDRILS_PLANT), hanging(MapColor.CRIMSON_STEM, 5).randomTicks());
    public static final DeferredBlock<BiomePlantBlock> BLACK_FERN = plant("black_fern", BiomePlantBlock.GRASS,
            MapColor.COLOR_BLACK, 0, true);
    public static final DeferredBlock<BiomePlantBlock> RED_BULB = plant("red_bulb", BiomePlantBlock.FLOWER,
            MapColor.COLOR_RED, 8, false);

    // ------------------------------------------------------------------ Dalles, escaliers, murets

    static {
        family = "Biome Stone Cuts";
    }

    /** Bases taillables : identifiant de la base -> {dalle, escalier, muret}. */
    public static final Map<String, List<DeferredBlock<? extends Block>>> CUTS = new LinkedHashMap<>();

    static {
        cuts("cobbled_riftstone", COBBLED_RIFTSTONE, () -> stone(MapColor.COLOR_PURPLE, 2.0f));
        cuts("cobbled_rift_slate", COBBLED_RIFT_SLATE, () -> stone(MapColor.DEEPSLATE, 3.5f).sound(SoundType.DEEPSLATE));
        cuts("polished_rift_slate", POLISHED_RIFT_SLATE, () ->
                stone(MapColor.DEEPSLATE, 3.5f).sound(SoundType.POLISHED_DEEPSLATE));
        cuts("rift_slate_brick", RIFT_SLATE_BRICKS, () -> stone(MapColor.DEEPSLATE, 3.5f).sound(SoundType.DEEPSLATE_BRICKS));
        cuts("banded_stone", BANDED_STONE, () -> stone(MapColor.COLOR_PINK, 1.5f));
        cuts("crystal_sandstone", CRYSTAL_SANDSTONE, () -> stone(MapColor.COLOR_PINK, 0.8f));
        cuts("bone_plank", BONE_PLANKS, () -> stone(MapColor.SAND, 2.0f).sound(SoundType.BONE_BLOCK));
        cuts("cobbled_abyss_stone", COBBLED_ABYSS_STONE, () -> stone(MapColor.COLOR_BLACK, 2.0f));
    }

    private BiomeContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(BiomeContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    private static HangingPlantBlock hangingRoots() {
        return HANGING_ROOTS.get();
    }

    private static HangingPlantBlock abyssTendrils() {
        return ABYSS_TENDRILS.get();
    }

    // ------------------------------------------------------------------ Proprietes

    private static BlockBehaviour.Properties stone(MapColor color, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(hardness, 6.0f);
    }

    private static BlockBehaviour.Properties soft(MapColor color, SoundType sound, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(hardness).sound(sound);
    }

    private static BlockBehaviour.Properties carpet(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.1f).sound(SoundType.MOSS_CARPET)
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties crystal(MapColor color, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.5f).sound(SoundType.AMETHYST)
                .requiresCorrectToolForDrops().lightLevel(s -> light);
    }

    private static BlockBehaviour.Properties hanging(MapColor color, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak().sound(SoundType.HANGING_ROOTS)
                .lightLevel(s -> light).pushReaction(PushReaction.DESTROY);
    }

    // ------------------------------------------------------------------ Enregistrement

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        FAMILY.put(name, family);
        return block;
    }

    private static DeferredBlock<BiomePlantBlock> plant(String name, VoxelShape shape, MapColor color, int light,
                                                        boolean offset) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(color).replaceable()
                .noCollission().instabreak().sound(SoundType.GRASS).lightLevel(s -> light).ignitedByLava()
                .pushReaction(PushReaction.DESTROY);
        if (offset) {
            properties.offsetType(BlockBehaviour.OffsetType.XZ);
        }
        return block(name, p -> new BiomePlantBlock(p, shape), properties);
    }

    private static DeferredBlock<AmethystClusterBlock> cluster(String name, MapColor color, int light) {
        return block(name, p -> new AmethystClusterBlock(7, 3, p), BlockBehaviour.Properties.of().mapColor(color)
                .forceSolidOn().noOcclusion().sound(SoundType.AMETHYST_CLUSTER).strength(1.5f)
                .lightLevel(s -> light).pushReaction(PushReaction.DESTROY));
    }

    private static void cuts(String prefix, DeferredBlock<? extends Block> base,
                             Supplier<BlockBehaviour.Properties> properties) {
        DeferredBlock<SlabBlock> slab = block(prefix + "_slab", SlabBlock::new, properties.get());
        DeferredBlock<StairBlock> stairs = block(prefix + "_stairs",
                p -> new StairBlock(base.get().defaultBlockState(), p), properties.get());
        DeferredBlock<WallBlock> wall = block(prefix + "_wall", WallBlock::new, properties.get().forceSolidOn());
        CUTS.put(prefix, List.of(slab, stairs, wall));
    }
}
