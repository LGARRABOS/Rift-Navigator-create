package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Greement et mobilier des naufrages (31 decembre 2026) : toiles teintes, dalles et escaliers de toile, cordage, linge,
 * fanions, tonneau, caisse, echelle de corde, couchettes et hamac (de vrais lits), tuyaux de moteur, meubles. Ressources generees par {@code tools/make_rigging.py}.
 */
public final class RiggingContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);
    private static final List<Supplier<? extends Block>> BUNKS = new ArrayList<>();
    static final Supplier<BlockEntityType<BlockEntity>> BUNK = ENTITIES.register("bunk", RiggingContent::bunks);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<DeferredItem<? extends BlockItem>> TAB_ORDER = new ArrayList<>();
    private static final List<DeferredBlock<? extends Block>> CLOTH = new ArrayList<>();
    private static final List<DeferredBlock<? extends Block>> TIMBER = new ArrayList<>();
    private static final List<DeferredBlock<? extends Block>> METAL = new ArrayList<>();

    static {
        for (final String dye : List.of("dyed", "amber", "teal", "violet")) {
            final MapColor color = color(dye);
            final DeferredBlock<Block> canvas = add(CLOTH, dye + "_airship_canvas", Block::new, cloth(color));
            cuts(dye + "_airship_canvas", canvas, color);
        }
        cuts("airship_canvas", VillageContent.AIRSHIP_CANVAS, MapColor.SAND);
        cuts("worn_airship_canvas", VillageContent.WORN_AIRSHIP_CANVAS, MapColor.TERRACOTTA_WHITE);
        add(CLOTH, "rigging_rope", ChainBlock::new, cloth(MapColor.WOOD).noOcclusion());
        for (final String dye : List.of("cream", "violet", "amber", "teal")) {
            add(CLOTH, "hung_laundry_" + dye, HungClothBlock::new, hung(color(dye)));
        }
        for (final String dye : List.of("cream", "violet", "amber", "teal")) {
            add(CLOTH, "pennants_" + dye, HungClothBlock::new, hung(color(dye)));
        }
        add(TIMBER, "castaway_barrel", RotatedPillarBlock::new, timber().strength(1.5f));
        // couchettes : de vrais lits, sans entite de bloc
        bunk("castaway_bunk", DyeColor.PURPLE);
        bunk("castaway_bunk_amber", DyeColor.ORANGE);
        add(METAL, "engine_pipe", EnginePipeBlock::new, metal());
        add(METAL, "engine_pipe_elbow", EnginePipeElbowBlock::new, metal());
        add(METAL, "engine_pipe_cap", EnginePipeCapBlock::new, metal());
        // mobilier
        add(TIMBER, "castaway_stool", p -> new ShapedBlock(p, Block.box(2.5, 0, 2.5, 13.5, 10, 13.5)), timber().strength(1));
        add(TIMBER, "castaway_table", p -> new JoinedBlock(p, Block.box(0, 0, 0, 16, 15.5, 16), false), timber().strength(1.5f));
        add(TIMBER, "castaway_shelf", p -> new FurnitureBlock(p, Block.box(0.5, 0, 9, 15.5, 16, 16)), timber().strength(1));
        add(TIMBER, "castaway_counter", p -> new FurnitureBlock(p, Block.box(0, 0, 0.5, 16, 16, 16)) {
            /** On y expose des cristaux, des lampes. */
            @Override
            protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
                return Shapes.block();
            }
        }, timber().strength(1.5f));
        for (final String name : List.of("canvas_rug", "canvas_rug_violet", "canvas_rug_amber")) {
            add(CLOTH, name, p -> new JoinedBlock(p, Block.box(0, 0, 0, 16, 1, 16), true),
                    cloth(name.equals("canvas_rug") ? MapColor.SAND : color(name.substring(11))).strength(0.1f).noOcclusion());
        }
        add(CLOTH, "canvas_curtain", CanvasCurtainBlock::new, cloth(MapColor.SAND).strength(0.2f).noCollission().noOcclusion());
        add(METAL, "castaway_stove", CastawayStoveBlock::new, metal().lightLevel(s -> s.getValue(CastawayStoveBlock.LIT) ? 13 : 0));
        add(METAL, "castaway_lamp", Propped.Lamp::new, metal().strength(1).sound(SoundType.LANTERN).lightLevel(s -> 14).pushReaction(PushReaction.DESTROY));
        // interieurs : atre, hamac, barre, cartes, instruments, etabli
        add(METAL, "castaway_hearth", CastawayHearthBlock::new, metal().sound(SoundType.STONE).lightLevel(s -> s.getValue(CastawayHearthBlock.LIT) ? 15 : 0));
        bunk("castaway_hammock", DyeColor.PURPLE);
        add(TIMBER, "ship_wheel", ShipWheelBlock::new, timber().strength(1.5f));
        add(TIMBER, "chart_rack", p -> new FurnitureBlock(p, Block.box(0, 0, 1, 16, 16, 16)), timber().strength(1.5f));
        add(METAL, "brass_instrument", p -> new FurnitureBlock(p, Block.box(3, 0, 3, 13, 12, 13)), metal().strength(0.6f).pushReaction(PushReaction.DESTROY));
        add(TIMBER, "castaway_workbench", p -> new FurnitureBlock(p, Block.box(0, 0, 0.7, 16, 14, 16)), timber().strength(1.5f));
        add(METAL, "castaway_scale", p -> new FurnitureBlock(p, Block.box(1, 0, 5, 15, 14.5, 12.5)), metal().strength(0.6f).pushReaction(PushReaction.DESTROY));
        add(CLOTH, "drying_herbs", HungClothBlock::new, hung(MapColor.PLANT).sound(SoundType.GRASS).strength(0.1f));
        add(TIMBER, "castaway_bench", p -> new RowFurnitureBlock(p, Block.box(0, 0, 3.5, 16, 8.6, 12.5)), timber().strength(1));
        // guet et observatoire
        add(METAL, "signal_lamp", SignalLampBlock::new, metal().lightLevel(s -> s.getValue(SignalLampBlock.LIT) ? 15 : 0).pushReaction(PushReaction.DESTROY));
        add(METAL, "telescope_tube", RotatedPillarBlock::new, metal());
        add(METAL, "telescope_lens", TelescopeLensBlock::new, metal());
        add(METAL, "armillary_sphere", p -> new TallFurnitureBlock(p, Block.box(1.5, 0, 1.5, 14.5, 16, 14.5), Block.box(0, 0, 0, 16, 14, 16)),
                metal().lightLevel(s -> 7).pushReaction(PushReaction.DESTROY));
        add(METAL, "propeller_gong", PropellerGongBlock::new, metal().pushReaction(PushReaction.DESTROY));
        add(METAL, "weather_vane", p -> new FurnitureBlock(p, Shapes.or(Block.box(4.6, 0, 4.6, 11.4, 2.2, 11.4), Block.box(6.5, 2.2, 6.5, 9.5, 16, 9.5))), metal().strength(1));
        add(TIMBER, "castaway_target", p -> new FurnitureBlock(p, Block.box(0, 0, 5, 16, 16, 14)), timber().strength(1));
        add(TIMBER, "training_dummy", p -> new TallFurnitureBlock(p, Block.box(3, 0, 3, 13, 16, 13), Block.box(3, 0, 3, 13, 14, 13)),
                timber().strength(1).pushReaction(PushReaction.DESTROY));
        // artisans et port
        for (final String trade : List.of("blacksmith", "carpenter", "sailmaker", "lampmaker", "potter", "tanner")) {
            add(TIMBER, trade + "_sign", TradeSignBlock::new, timber().strength(0.6f).noCollission().pushReaction(PushReaction.DESTROY));
        }
        add(METAL, "castaway_anvil", p -> new FurnitureBlock(p, Shapes.or(Block.box(2, 0, 2, 14, 5, 14), Block.box(3, 5, 4.4, 13, 10.4, 11.6), Block.box(1, 10.4, 4.6, 16, 13.6, 11.4))),
                metal().strength(3, 6).sound(SoundType.ANVIL));
        add(METAL, "castaway_grindstone", p -> new FurnitureBlock(p, Block.box(1.5, 0, 2, 14.5, 16, 13)), metal().sound(SoundType.STONE));
        add(TIMBER, "potters_wheel", p -> new FurnitureBlock(p, Shapes.or(Block.box(0, 0, 0.8, 16, 9.6, 16), Block.box(4, 9.6, 4, 12, 16, 12))), timber().strength(1.5f));
        add(TIMBER, "quay_winch", p -> new FurnitureBlock(p, Block.box(0, 0, 0.6, 16, 14, 15.4)), timber().strength(1.5f));
        add(CLOTH, "rope_coil", p -> new FurnitureBlock(p, Block.box(0.8, 0, 0.8, 15.2, 8, 15.2)), cloth(MapColor.WOOD).strength(0.4f).noOcclusion());
        add(TIMBER, "arrivals_board", p -> new RowFurnitureBlock(p, Block.box(0, 0, 12, 16, 16, 16)), timber().strength(1));
        // scierie : le dessin de la lame couvre trois blocs sur trois, seul le bloc du centre existe
        add(METAL, "sawmill_blade", p -> new FurnitureBlock(p, Block.box(0, 0, 6, 16, 16, 10)), metal());
        add(CLOTH, "sawdust", CarpetBlock::new, Properties.of().mapColor(MapColor.WOOD).strength(0.1f).sound(SoundType.SAND).ignitedByLava()
                .noCollission().noOcclusion().pushReaction(PushReaction.DESTROY));
        add(TIMBER, "castaway_crate", Block::new, timber().strength(1.5f));
        add(TIMBER, "rope_ladder", Propped.RopeLadder::new, timber().strength(0.4f).sound(SoundType.LADDER).pushReaction(PushReaction.DESTROY));
    }

    private RiggingContent() {
    }

    private static MapColor color(String dye) {
        return switch (dye) {
            case "dyed", "violet" -> MapColor.COLOR_PURPLE;
            case "amber" -> MapColor.COLOR_ORANGE;
            case "teal" -> MapColor.COLOR_CYAN;
            default -> MapColor.SAND;
        };
    }

    private static Properties cloth(MapColor color) {
        return Properties.of().mapColor(color).strength(0.8f).sound(SoundType.WOOL).ignitedByLava();
    }

    private static Properties hung(MapColor color) {
        return cloth(color).strength(0.2f).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static Properties timber() {
        return Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).ignitedByLava().noOcclusion();
    }

    private static Properties metal() {
        return Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2, 6).sound(SoundType.COPPER).noOcclusion();
    }

    private static BlockEntityType<BlockEntity> bunks() {
        return BlockEntityType.Builder.<BlockEntity>of((pos, state) -> ((BunkBlock) state.getBlock()).newBlockEntity(pos, state), BUNKS.stream().map(Supplier::get).toArray(Block[]::new)).build(null);
    }

    private static void bunk(String name, DyeColor color) {
        final DeferredBlock<BunkBlock> block = BLOCKS.registerBlock(name, p -> new BunkBlock(color, p),
                timber().strength(0.2f).pushReaction(PushReaction.DESTROY));
        TIMBER.add(block);
        BUNKS.add(block);
        TAB_ORDER.add(ITEMS.registerItem(name, p -> new BedItem(block.get(), p), new Item.Properties().stacksTo(1)));
    }

    private static void cuts(String base, Supplier<Block> canvas, MapColor color) {
        add(CLOTH, base + "_slab", SlabBlock::new, cloth(color));
        add(CLOTH, base + "_stairs", p -> new StairBlock(canvas.get().defaultBlockState(), p), cloth(color));
    }

    private static <B extends Block> DeferredBlock<B> add(List<DeferredBlock<? extends Block>> kind, String name,
            Function<Properties, B> make, Properties properties) {
        final DeferredBlock<B> block = BLOCKS.registerBlock(name, make, properties);
        kind.add(block);
        TAB_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    /** Bloc sans orientation dont la forme n'est pas un cube. */
    private static final class ShapedBlock extends Block {
        private final VoxelShape shape;

        ShapedBlock(Properties properties, VoxelShape shape) {
            super(properties);
            this.shape = shape;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(RiggingContent::fillTab);
        modBus.addListener(RiggingContent::commonSetup);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(event::accept);
        }
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            final FireBlock fire = (FireBlock) Blocks.FIRE;
            CLOTH.forEach(b -> fire.setFlammable(b.get(), 30, 60));
            TIMBER.forEach(b -> fire.setFlammable(b.get(), 5, 20));
        });
    }
}
