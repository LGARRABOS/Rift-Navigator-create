package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocs de donjon de The Rift (jalon 6 ; planches {@code planche_donjons_v1} et {@code v2} validees par Luc le
 * 20 decembre 2026, {@code blockbench/dungeons}). Une famille de 19 blocs par type de donjon ({@link Theme} : foret
 * petrifiee, champs de cristaux, abime) et les blocs communs : mecanisme (casse, repare, alimente), porte finale
 * (scellee, ouverte) et generateur de creatures. Leur fonctionnement est dans
 * {@code dimension/dungeon}. Ressources generees par
 * {@code tools/make_dungeons.py}.
 */
public final class DungeonContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    /** Type de donjon : prefixe des identifiants, nom des briques speciales, couleur de carte. */
    public enum Theme {
        REEF("reef", "rooted", MapColor.SAND),
        FOREST("forest", "rooted", MapColor.COLOR_GRAY),
        CRYSTAL("crystal", "inlaid", MapColor.COLOR_LIGHT_GRAY),
        ABYSS("abyss", "oozing", MapColor.COLOR_BLACK);

        public final String id;
        public final String special;
        final MapColor color;

        Theme(String id, String special, MapColor color) {
            this.id = id;
            this.special = special;
            this.color = color;
        }
    }

    /** Les blocs d'un type de donjon. */
    public record Family(DeferredBlock<Block> bricks, DeferredBlock<Block> crackedBricks,
                         DeferredBlock<Block> specialBricks, DeferredBlock<Block> chiseledBricks,
                         DeferredBlock<RotatedPillarBlock> pillar, DeferredBlock<Block> tiles,
                         DeferredBlock<Block> paving, DeferredBlock<Block> smoothStone, DeferredBlock<Block> lamp,
                         DeferredBlock<SlabBlock> brickSlab, DeferredBlock<StairBlock> brickStairs,
                         DeferredBlock<WallBlock> brickWall, DeferredBlock<SlabBlock> tileSlab,
                         DeferredBlock<StairBlock> tileStairs, DeferredBlock<WallBlock> tileWall,
                         DeferredBlock<SlabBlock> smoothSlab, DeferredBlock<StairBlock> smoothStairs,
                         DeferredBlock<WallBlock> smoothWall) {
    }

    public static final Map<Theme, Family> FAMILIES = new EnumMap<>(Theme.class);

    static {
        for (Theme theme : Theme.values()) {
            FAMILIES.put(theme, family(theme));
        }
    }

    public static final DeferredBlock<DungeonMechanismBlock> DUNGEON_MECHANISM = block("dungeon_mechanism",
            DungeonMechanismBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(3.0f, 6.0f)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .lightLevel(s -> s.getValue(DungeonMechanismBlock.STATE) == DungeonMechanismBlock.State.POWERED ? 10 : 0));
    public static final DeferredBlock<FinalDungeonDoorBlock> FINAL_DUNGEON_DOOR = block("final_dungeon_door",
            FinalDungeonDoorBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(50.0f, 1200.0f)
                    .sound(SoundType.DEEPSLATE_TILES).noOcclusion().isRedstoneConductor((s, l, p) -> false)
                    .isValidSpawn((s, l, p, e) -> false)
                    .isViewBlocking((s, l, p) -> !s.getValue(FinalDungeonDoorBlock.OPEN))
                    .isSuffocating((s, l, p) -> !s.getValue(FinalDungeonDoorBlock.OPEN))
                    .lightLevel(s -> 6));
    /** Generateur de creatures : cage comme le generateur de monstres vanilla. */
    public static final DeferredBlock<Block> CREATURE_GENERATOR = block("creature_generator",
            fr.luc.therift.dimension.dungeon.CreatureGeneratorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(5.0f).sound(SoundType.METAL).noOcclusion()
                    .isRedstoneConductor((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)
                    .lightLevel(s -> 4));

    private static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<fr.luc.therift.dimension.dungeon.CreatureGeneratorBlockEntity>>
            CREATURE_GENERATOR_BE = ENTITIES.register("creature_generator",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    fr.luc.therift.dimension.dungeon.CreatureGeneratorBlockEntity::new, CREATURE_GENERATOR.get()).build(null));

    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<fr.luc.therift.dimension.dungeon.DungeonMechanismBlockEntity>>
            DUNGEON_MECHANISM_BE = ENTITIES.register("dungeon_mechanism",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    fr.luc.therift.dimension.dungeon.DungeonMechanismBlockEntity::new, DUNGEON_MECHANISM.get()).build(null));
    private DungeonContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(DungeonContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    private static Family family(Theme theme) {
        String t = theme.id;
        DeferredBlock<Block> bricks = block(t + "_dungeon_bricks", Block::new, stone(theme, SoundType.DEEPSLATE_BRICKS));
        DeferredBlock<Block> cracked = block("cracked_" + t + "_dungeon_bricks", Block::new,
                stone(theme, SoundType.DEEPSLATE_BRICKS));
        DeferredBlock<Block> special = block(theme.special + "_" + t + "_dungeon_bricks", Block::new,
                stone(theme, SoundType.DEEPSLATE_BRICKS));
        DeferredBlock<Block> chiseled = block("chiseled_" + t + "_dungeon_bricks", Block::new,
                stone(theme, SoundType.DEEPSLATE_BRICKS));
        DeferredBlock<RotatedPillarBlock> pillar = block(t + "_dungeon_pillar", RotatedPillarBlock::new,
                stone(theme, SoundType.POLISHED_DEEPSLATE));
        DeferredBlock<Block> tiles = block(t + "_dungeon_tiles", Block::new, stone(theme, SoundType.DEEPSLATE_TILES));
        DeferredBlock<Block> paving = block(t + "_dungeon_paving", Block::new, stone(theme, SoundType.DEEPSLATE_TILES));
        DeferredBlock<Block> smooth = block("smooth_" + t + "_dungeon_stone", Block::new,
                stone(theme, SoundType.POLISHED_DEEPSLATE));
        DeferredBlock<Block> lamp = block(t + "_dungeon_lamp", Block::new,
                stone(theme, SoundType.GLASS).strength(1.5f, 6.0f).lightLevel(s -> 15));
        return new Family(bricks, cracked, special, chiseled, pillar, tiles, paving, smooth, lamp,
                slab(t + "_dungeon_brick_slab", theme), stairs(t + "_dungeon_brick_stairs", bricks, theme),
                wall(t + "_dungeon_brick_wall", theme),
                slab(t + "_dungeon_tile_slab", theme), stairs(t + "_dungeon_tile_stairs", tiles, theme),
                wall(t + "_dungeon_tile_wall", theme),
                slab("smooth_" + t + "_dungeon_stone_slab", theme),
                stairs("smooth_" + t + "_dungeon_stone_stairs", smooth, theme),
                wall("smooth_" + t + "_dungeon_stone_wall", theme));
    }

    // --- Proprietes ---

    private static BlockBehaviour.Properties stone(Theme theme, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(theme.color).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(2.5f, 6.0f).sound(sound);
    }

    // --- Enregistrement ---

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static DeferredBlock<SlabBlock> slab(String name, Theme theme) {
        return block(name, SlabBlock::new, stone(theme, SoundType.DEEPSLATE_BRICKS));
    }

    private static DeferredBlock<WallBlock> wall(String name, Theme theme) {
        return block(name, WallBlock::new, stone(theme, SoundType.DEEPSLATE_BRICKS).forceSolidOn());
    }

    private static DeferredBlock<StairBlock> stairs(String name, DeferredBlock<? extends Block> base, Theme theme) {
        BlockBehaviour.Properties properties = stone(theme, SoundType.DEEPSLATE_BRICKS);
        DeferredBlock<StairBlock> block = BLOCKS.register(name,
                () -> new StairBlock(base.get().defaultBlockState(), properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }
}
