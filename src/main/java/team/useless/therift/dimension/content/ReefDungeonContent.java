package team.useless.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.dimension.reef.TideFountain;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mechanic blocks of the reef dungeon (step 6f, first dungeon; proposal approved by the team on 27 December 2026): valve,
 * grate, water wheel, bell, gong, giant shell, fountain of tides. How they work in the dungeon is in {@code
 * dimension/reef}. Resources: {@code tools/make_reef_dungeon.py}.
 */
public final class ReefDungeonContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();
    /** For {@code /rift blocks}. */
    public static final Set<String> MECHANISMS = new LinkedHashSet<>();

    public static final DeferredBlock<Block> MOSSY_BRICKS = block("mossy_reef_dungeon_bricks", Block::new, stone());
    public static final DeferredBlock<Block> BRONZE = block("reef_bronze", Block::new, bronze());
    public static final DeferredBlock<Block> GRILLE = block("reef_grille", Block::new, bronze().noOcclusion()
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false));
    /**
     * Second version of the blocks (29 December 2026): column pieces, earthenware for niches and ceilings, wrought bronze, door leaves and
     * glass.
     */
    public static final DeferredBlock<Block> PILLAR_BASE = block("reef_pillar_base", Block::new, stone());
    public static final DeferredBlock<Block> PILLAR_CAPITAL = block("reef_pillar_capital", Block::new, stone());
    public static final DeferredBlock<Block> PANEL = block("reef_panel", Block::new, stone());
    public static final DeferredBlock<Block> MEDALLION = block("reef_medallion", Block::new, stone());
    public static final DeferredBlock<Block> CEILING = block("reef_ceiling", Block::new, stone());
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> TRIM =
            block("reef_bronze_trim", net.minecraft.world.level.block.RotatedPillarBlock::new, bronze());
    public static final DeferredBlock<Block> SLUICE = block("reef_sluice", SluiceBlock::new, bronze());

    /** Bronze sluice. The shell pattern is a state, not a random pick by the client: a rising block ({@code ReefGates}) thus keeps its drawing. */
    public static class SluiceBlock extends Block {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty SHELL =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("shell");

        public SluiceBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(SHELL, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(SHELL);
        }
    }

    public static final DeferredBlock<Block> GLASS = block("reef_glass", net.minecraft.world.level.block.TransparentBlock::new,
            stone().sound(SoundType.GLASS).strength(1.0f, 6.0f).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isValidSpawn((s, l, p, e) -> false));
    public static final DeferredBlock<ValveBlock> VALVE = block("reef_valve", ValveBlock::new, bronze().noOcclusion());
    public static final DeferredBlock<WheelBlock> WHEEL = block("reef_wheel", WheelBlock::new, bronze().noOcclusion());
    /** Wheel area (31 December 2026): cogwheel, water jar used as a weight, bronze rod. */
    public static final DeferredBlock<GearBlock> GEAR = block("reef_gear", GearBlock::new, bronze().noOcclusion());
    public static final DeferredBlock<Block> AMPHORA = block("reef_amphora", AmphoraBlock::new, bronze().sound(SoundType.DECORATED_POT).noOcclusion());
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> ROD = block("reef_rod", RodBlock::new, bronze().noOcclusion());
    /**
     * Statue to push in the canal room (31 December 2026): two blocks per side; one of the eight carries the whole
     * drawing.
     */
    public static final DeferredBlock<StatueBlock> STATUE = block("reef_statue", StatueBlock::new, stone().noOcclusion());
    public static final DeferredBlock<BellBlock> BELL = block("tide_bell", BellBlock::new,
            bronze().noOcclusion().lightLevel(s -> s.getValue(BellBlock.READY) ? 12 : 2));
    public static final DeferredBlock<GongBlock> GONG = block("reef_gong", GongBlock::new, bronze().noOcclusion());
    public static final DeferredBlock<ShellBlock> SHELL = block("giant_shell", ShellBlock::new,
            stone().sound(SoundType.CALCITE).noOcclusion().lightLevel(s -> s.getValue(ShellBlock.OPEN) ? 9 : 0));
    public static final DeferredBlock<FountainBlock> FOUNTAIN = block("tide_fountain", FountainBlock::new,
            stone().noOcclusion().lightLevel(s -> 8));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WheelEntity>> WHEEL_BE = ENTITIES.register("reef_wheel",
            () -> BlockEntityType.Builder.of(WheelEntity::new, WHEEL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GearEntity>> GEAR_BE = ENTITIES.register("reef_gear",
            () -> BlockEntityType.Builder.of(GearEntity::new, GEAR.get()).build(null));

    private ReefDungeonContent() {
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
        return BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(2.5f, 6.0f).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static BlockBehaviour.Properties bronze() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.BELL)
                .requiresCorrectToolForDrops().strength(3.0f, 6.0f).sound(SoundType.COPPER);
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        final DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        MECHANISMS.add(name);
        return block;
    }

    /** Block turned towards whoever places it. */
    private abstract static class Facing extends HorizontalDirectionalBlock {
        Facing(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            throw new UnsupportedOperationException(); // never read: these blocks do not come from data
        }
    }

    /** Block drowned in rift water during a flood; Minecraft's waterlogged only knows its own water. */
    public static final BooleanProperty WET = BooleanProperty.create("wet");

    private static FluidState soaked(BlockState state) {
        return state.getValue(WET) ? TerrainContent.RIFT_WATER.get().getSource(false) : Fluids.EMPTY.defaultFluidState();
    }

    /** Valve: a large bronze wheel; each click turns it by one notch. */
    public static class ValveBlock extends Facing {
        public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 3);

        public ValveBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(TURN, 0).setValue(WET, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TURN, WET);
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return soaked(state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            level.setBlock(pos, state.cycle(TURN), Block.UPDATE_ALL);
            player.playSound(SoundContent.PUZZLE_TURN.get());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** Hub of a water wheel; the wheel itself is drawn around it ({@code client/ReefWheelRenderer}). */
    public static class WheelBlock extends Facing implements EntityBlock {
        public static final BooleanProperty TURNING = BooleanProperty.create("turning");
        /** Radius of the wheel, in blocks. */
        public static final IntegerProperty SIZE = IntegerProperty.create("size", 2, 11);

        public WheelBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(TURNING, true).setValue(SIZE, 3));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TURNING, SIZE);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new WheelEntity(pos, state);
        }
    }

    public static class WheelEntity extends BlockEntity {
        public WheelEntity(BlockPos pos, BlockState state) {
            super(WHEEL_BE.get(), pos, state);
        }
    }

    /** Axle of a gear wall and the cogwheel it carries; drawn by {@code client/ReefGearRenderer}. */
    public static class GearBlock extends Facing implements EntityBlock {
        /** Radius of the wheel; 0, bare axle. */
        public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 4);
        /** 0, stopped; 1 and 2, one direction and the other; 3, jammed: it strains. */
        public static final IntegerProperty SPIN = IntegerProperty.create("spin", 0, 3);

        public GearBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(SIZE, 3).setValue(SPIN, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(SIZE, SPIN);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GearEntity(pos, state);
        }
    }

    public static class GearEntity extends BlockEntity {
        public GearEntity(BlockPos pos, BlockState state) {
            super(GEAR_BE.get(), pos, state);
        }
    }

    public static class StatueBlock extends Block {
        public static final BooleanProperty MAIN = BooleanProperty.create("main");

        public StatueBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(MAIN, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(MAIN);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return state.getValue(MAIN) ? RenderShape.MODEL : RenderShape.INVISIBLE;
        }
    }

    public static class AmphoraBlock extends Block {
        private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

        public AmphoraBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    public static class RodBlock extends net.minecraft.world.level.block.RotatedPillarBlock {
        private static final VoxelShape X = box(0, 6, 6, 16, 10, 10), Y = box(6, 0, 6, 10, 16, 10), Z = box(6, 6, 0, 10, 10, 16);

        public RodBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(AXIS)) {
                case X -> X;
                case Y -> Y;
                default -> Z;
            };
        }
    }

    /** Clapper of a large bell: bright when it can ring. */
    public static class BellBlock extends Block {
        public static final BooleanProperty READY = BooleanProperty.create("ready");

        public BellBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(READY, true).setValue(WET, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(READY, WET);
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return soaked(state);
        }
    }

    public static class GongBlock extends Facing {
        public GongBlock(Properties properties) {
            super(properties);
        }
    }

    /** Giant shell of the mother-of-pearl garden: open, it gives a pearl of loot, then closes again for a few days. */
    public static class ShellBlock extends Facing {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 10, 15);

        public ShellBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(OPEN, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(OPEN);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** Fountain of tides: repairs the held item in exchange for shell plates or crystals ({@link TideFountain}). */
    public static class FountainBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

        public FountainBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            return TideFountain.dip(stack, level, pos, player);
        }
    }
}
