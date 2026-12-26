package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocs de l'atelier oublie (demande de Luc du 25 decembre 2026 : plus de paratonnerre, de levier ni de cuivre de Minecraft) : bobine
 * de 2 x 2 blocs en onze etages, pupitre et levier a trois positions, metal du sol et des murs. Modeles et textures :
 * {@code blockbench/dungeons/atelier.py} ; ressources : {@code tools/make_workshop.py} ; pose et etats : {@code dungeon/CryptArena}.
 */
public final class WorkshopContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    /** Place d'un bloc dans le carre de 2 x 2, dans le sens des aiguilles d'une montre. */
    public enum Corner implements StringRepresentable {
        NORTH_WEST, NORTH_EAST, SOUTH_EAST, SOUTH_WEST;

        public static Corner of(boolean east, boolean south) {
            return south ? east ? SOUTH_EAST : SOUTH_WEST : east ? NORTH_EAST : NORTH_WEST;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Eteinte, en train de recharger la machine (rouge), rallumee par un joueur (bleu), brisee. */
    public enum CoilState implements StringRepresentable {
        OFF, CHARGING, LIT, BROKEN;

        public boolean powered() {
            return this == CHARGING || this == LIT;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Corner> CORNER = EnumProperty.create("corner", Corner.class);
    public static final EnumProperty<CoilState> COIL = EnumProperty.create("state", CoilState.class, CoilState.OFF, CoilState.CHARGING, CoilState.LIT);
    public static final EnumProperty<CoilState> SWITCH = EnumProperty.create("state", CoilState.class);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final IntegerProperty POSITION = IntegerProperty.create("position", 0, 2);

    public static final DeferredBlock<CoilBlock> COIL_BASE = block("forest_coil_base", CoilBlock::new, metal().noOcclusion());
    public static final DeferredBlock<CoilBlock> COIL_SWITCH = block("forest_coil_switch", CoilSwitchBlock::new,
            metal().noOcclusion().lightLevel(s -> s.getValue(SWITCH).powered() ? 10 : 0));
    public static final DeferredBlock<CoilBlock> COIL_COLLAR = part("forest_coil_collar", 10);
    public static final DeferredBlock<CoilBlock> COIL_WINDING = part("forest_coil_winding", 0);
    public static final DeferredBlock<CoilBlock> COIL_CROWN = part("forest_coil_crown", 10);
    public static final DeferredBlock<DeskBlock> LEVER_DESK = block("forest_lever_desk", DeskBlock::new, metal());
    public static final DeferredBlock<ReactivationLeverBlock> REACTIVATION_LEVER = block("forest_reactivation_lever", ReactivationLeverBlock::new,
            metal().noOcclusion().lightLevel(s -> new int[]{0, 4, 7}[s.getValue(POSITION)]));
    public static final DeferredBlock<Block> PLATE = block("forest_workshop_plate", Block::new, metal());
    public static final DeferredBlock<ConduitBlock> CONDUIT = block("forest_workshop_conduit", ConduitBlock::new,
            metal().lightLevel(s -> s.getValue(POWERED) ? 7 : 0));
    public static final DeferredBlock<Block> GRATE = block("forest_workshop_grate", Block::new,
            metal().sound(SoundType.COPPER_GRATE).noOcclusion().isViewBlocking((s, l, p) -> false));
    public static final DeferredBlock<AntennaBlock> ANTENNA = block("forest_scrap_antenna", AntennaBlock::new, metal().noOcclusion());

    private WorkshopContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(WorkshopContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(3.0f, 6.0f).sound(SoundType.COPPER);
    }

    private static DeferredBlock<CoilBlock> part(String name, int light) {
        final ToIntFunction<BlockState> glow = s -> s.getValue(COIL).powered() ? light : 0;
        return block(name, CoilPartBlock::new, metal().noOcclusion().lightLevel(glow));
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, ? extends B> factory, BlockBehaviour.Properties properties) {
        final DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    /** Un quart d'etage de bobine ; pose a la main, il se range avec ses voisins d'apres les coordonnees. */
    public static class CoilBlock extends Block {
        public CoilBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(CORNER, Corner.NORTH_WEST));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CORNER);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            final BlockPos pos = context.getClickedPos();
            return defaultBlockState().setValue(CORNER, Corner.of((pos.getX() & 1) == 1, (pos.getZ() & 1) == 1));
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(CORNER, Corner.values()[state.getValue(CORNER).ordinal() + rotation.ordinal() & 3]);
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            final Corner c = state.getValue(CORNER);
            final boolean east = c == Corner.NORTH_EAST || c == Corner.SOUTH_EAST, south = c == Corner.SOUTH_EAST || c == Corner.SOUTH_WEST;
            return state.setValue(CORNER, Corner.of(east != (mirror == Mirror.FRONT_BACK), south != (mirror == Mirror.LEFT_RIGHT)));
        }
    }

    public static class CoilPartBlock extends CoilBlock {
        public CoilPartBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(COIL, CoilState.OFF));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CORNER, COIL);
        }
    }

    public static class CoilSwitchBlock extends CoilBlock {
        public CoilSwitchBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(SWITCH, CoilState.OFF));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CORNER, SWITCH);
        }
    }

    /** Pupitre : son avant regarde le joueur. */
    public static class DeskBlock extends HorizontalDirectionalBlock {
        private static final MapCodec<DeskBlock> CODEC = simpleCodec(DeskBlock::new);

        public DeskBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
    }

    /** Levier de la machine : au repos, premier coup (il retombe seul), machine reveillee. */
    public static class ReactivationLeverBlock extends DeskBlock {
        private static final MapCodec<ReactivationLeverBlock> CODEC = simpleCodec(ReactivationLeverBlock::new);
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 13, 15);

        public ReactivationLeverBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(POSITION, 0));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, POSITION);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(POSITION) == 1) {
                level.setBlock(pos, state.setValue(POSITION, 0), Block.UPDATE_ALL);
            }
        }
    }

    /** Ligne du sol, allumee pendant que les dalles se dechargent. */
    public static class ConduitBlock extends Block {
        public ConduitBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(POWERED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(POWERED);
        }
    }

    public static class AntennaBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

        public AntennaBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }
}
