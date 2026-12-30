package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Blocs propres au donjon des cristaux ({@code dimension/crystal}), en plus de la famille {@code crystal} de {@link DungeonContent}. Bati seulement :
 * miroirs, voiles et ponts de lumiere ne font encore rien. Ressources : {@code tools/make_crystal_dungeon.py}.
 */
public final class CrystalDungeonContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();
    /** Pour {@code /rift blocks}. */
    public static final Set<String> NAMES = new LinkedHashSet<>();

    static {
        for (String name : new String[]{"crystal_pillar_base", "crystal_pillar_capital", "crystal_panel", "crystal_medallion", "crystal_ceiling"}) {
            block(name, Block::new, stone());
        }
        block("crystal_silver", Block::new, stone().sound(SoundType.COPPER));
        block("crystal_silver_trim", RotatedPillarBlock::new, stone().sound(SoundType.COPPER));
        block("queen_mirror", Block::new, stone().sound(SoundType.GLASS).lightLevel(s -> 3));
        block("crystal_glass", TransparentBlock::new, glass(0));
        block("crystal_floor_glass", TransparentBlock::new, glass(0));
        for (String color : new String[]{"amber", "dull", "white"}) {
            block(color + "_crystal_block", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5f)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(s -> color.equals("dull") ? 3 : color.equals("amber") ? 10 : 13));
        }
        for (String color : new String[]{"cyan", "magenta", "amber"}) {
            block(color + "_crystal_glass", TransparentBlock::new, glass(5));
        }
        for (String color : new String[]{"cyan", "magenta", "amber"}) {
            block(color + "_light_bridge", LightBridgeBlock::new, glass(11).noLootTable());
        }
        for (String color : new String[]{"cyan", "magenta"}) {
            block(color + "_light_veil", LightVeilBlock::new, glass(9).noCollission().noLootTable());
        }
    }

    private CrystalDungeonContent() {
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
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(2.5f, 6.0f).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static BlockBehaviour.Properties glass(int light) {
        return stone().sound(SoundType.GLASS).strength(1.0f, 6.0f).noOcclusion().lightLevel(s -> light).isViewBlocking((s, l, p) -> false)
                .isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false);
    }

    private static <B extends Block> void block(String name, Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
        final DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        NAMES.add(name);
    }

    /** Pont de lumiere : on marche dessus, il ne fait que trois pixels d'epaisseur. */
    public static class LightBridgeBlock extends TransparentBlock {
        private static final VoxelShape SHAPE = Block.box(0, 13, 0, 16, 16, 16);

        public LightBridgeBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** Voile de lumiere : un rideau que l'on traverse. */
    public static class LightVeilBlock extends TransparentBlock {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape ALONG_X = Block.box(0, 0, 7, 16, 16, 9), ALONG_Z = Block.box(7, 0, 0, 9, 16, 16);

        public LightVeilBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
                    ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
        }
    }
}
