package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import fr.luc.therift.dimension.temple.EmberForgeMenu;
import fr.luc.therift.dimension.temple.Temple;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Temple cache de l'ile de crash et forge du village (demande de Luc, 27 decembre 2026) ; ressources : {@code tools/make_temple.js}. */
public final class TempleContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    private static DeferredBlock<Block> keystone;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty HEART = BooleanProperty.create("heart");

    public static final DeferredBlock<LitBlock> EMBER_CHANNEL = block("ember_channel", () -> new LitBlock(stone().lightLevel(s -> s.getValue(LIT) ? 13 : 0)));
    public static final DeferredBlock<BrazierBlock> EMBER_BRAZIER = block("ember_brazier",
            () -> new BrazierBlock(stone().noOcclusion().lightLevel(s -> s.getValue(LIT) ? 15 : 0)));
    public static final DeferredBlock<StandBlock> TORCH_STAND = block("temple_torch_stand", () -> new StandBlock(stone().noOcclusion()));
    public static final DeferredBlock<PlinthBlock> HEART_PLINTH = block("heart_plinth", () -> new PlinthBlock(
            stone().strength(-1, 3600000).pushReaction(PushReaction.BLOCK).noOcclusion().lightLevel(s -> s.getValue(HEART) ? 14 : 0)));
    public static final DeferredBlock<ForgeBlock> EMBER_FORGE = block("ember_forge", () -> new ForgeBlock(
            stone().strength(-1, 3600000).pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(LIT) ? 14 : 0)));
    public static final DeferredItem<Item> EMBER_HEART = ITEMS.register("ember_heart",
            () -> new HeartItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE)));
    /** Prete par le temple : se prend eteint sur un support, s'allume a un feu ({@code temple/TempleFlame}), et disparait dehors. */
    public static final DeferredItem<Item> TEMPLE_TORCH = ITEMS.register("temple_torch", () -> new TorchItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<MenuType<?>, MenuType<EmberForgeMenu>> FORGE_MENU = MENUS.register("ember_forge",
            () -> IMenuTypeExtension.create((id, inventory, buf) -> new EmberForgeMenu(id, inventory, buf.readBlockPos())));

    // blocs de l'interieur ; ressources : tools/make_temple_blocks.js
    static {
        for (String name : new String[]{"temple_bricks", "cracked_temple_bricks", "mossy_temple_bricks", "temple_panel", "temple_pillar_base", "temple_pillar_capital",
                "temple_tiles", "temple_paving", "temple_medallion", "temple_ceiling"}) {
            block(name, () -> new Block(masonry()));
        }
        block("temple_pillar", () -> new RotatedPillarBlock(masonry()));
        final DeferredBlock<Block> stone = block("temple_stone", () -> new Block(masonry())), plate = block("temple_brass_plate", () -> new Block(brass()));
        block("temple_brass_trim", () -> new RotatedPillarBlock(brass()));
        block("temple_stone_slab", () -> new SlabBlock(masonry()));
        block("temple_stone_stairs", () -> new StairBlock(stone.get().defaultBlockState(), masonry()));
        block("temple_stone_wall", () -> new WallBlock(masonry().forceSolidOn()));
        block("temple_brass_trim_slab", () -> new SlabBlock(brass()));
        block("temple_brass_trim_stairs", () -> new StairBlock(plate.get().defaultBlockState(), brass()));
        keystone = block("temple_carved_brass", () -> new Block(brass()));
        block("temple_lamp", () -> new Block(brass().lightLevel(s -> 15)));
        block("temple_glass", () -> new TransparentBlock(brass().sound(SoundType.GLASS).noOcclusion().isValidSpawn((s, l, p, t) -> false)
                .isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    }

    private TempleContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        TAB_ORDER.add(EMBER_HEART);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                TAB_ORDER.forEach(item -> event.accept(item.get()));
            }
        });
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().strength(2.5f, 6f).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static BlockBehaviour.Properties masonry() {
        return stone().mapColor(MapColor.TERRACOTTA_GRAY).sound(SoundType.TUFF_BRICKS);
    }

    private static BlockBehaviour.Properties brass() {
        return stone().mapColor(MapColor.TERRACOTTA_YELLOW).sound(SoundType.COPPER);
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> factory) {
        final DeferredBlock<B> block = BLOCKS.register(name, factory);
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    /** Rigole de braise : froide, ou parcourue par le feu. */
    public static class LitBlock extends Block {
        public LitBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }
    }

    /** Support d'un flambeau eteint ; vide, il se regarnit au bout d'un moment. */
    public static class StandBlock extends Block {
        public static final BooleanProperty FILLED = BooleanProperty.create("filled");
        private static final VoxelShape SHAPE = box(3, 0, 3, 13, 16, 13);

        public StandBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FILLED, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FILLED);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            level.setBlock(pos, state.setValue(FILLED, true), UPDATE_CLIENTS);
        }
    }

    public static class BrazierBlock extends LitBlock {
        private static final VoxelShape SHAPE = box(1, 0, 1, 15, 9, 15);
        /** Allume, la flamme se vise aussi : un clic dessus passait a travers. On ne marche toujours que sur la coupelle. */
        private static final VoxelShape FLAME = net.minecraft.world.phys.shapes.Shapes.or(SHAPE, box(4, 9, 4, 12, 16, 12));

        public BrazierBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(LIT) ? FLAME : SHAPE;
        }
    }

    /** Socle du coeur de braise ; tout se passe dans {@link Temple}. */
    public static class PlinthBlock extends Block {
        private static final VoxelShape SHAPE = box(1, 0, 1, 15, 14, 15);

        public PlinthBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(HEART, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HEART);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    public static class ForgeBlock extends HorizontalDirectionalBlock {
        private static final MapCodec<ForgeBlock> CODEC = simpleCodec(ForgeBlock::new);

        public ForgeBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false).setValue(FACING, net.minecraft.core.Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, LIT);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server) {
                Temple.useForge(server, state, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class HeartItem extends Item {
        public HeartItem(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.therift.ember_heart.hint").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Flambeau du temple ; ce qui reste de sa flamme, sur 100, est dans {@code custom_model_data} (dessin et barre). */
    public static class TorchItem extends Item {
        public TorchItem(Properties properties) {
            super(properties);
        }

        private static int life(ItemStack stack) {
            final net.minecraft.world.item.component.CustomModelData data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            return data == null ? 0 : data.value();
        }

        @Override
        public boolean isBarVisible(ItemStack stack) {
            return life(stack) > 0;
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(1, Math.round(life(stack) * 13 / 100f));
        }

        @Override
        public int getBarColor(ItemStack stack) {
            return life(stack) > 30 ? 0xFFB040 : 0xE84820;
        }

        /** La flamme baisse sans que la main se releve a chaque fois. */
        @Override
        public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
            return slotChanged || !old.is(now.getItem());
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
            if (level instanceof net.minecraft.server.level.ServerLevel server && entity.tickCount % 20 == 0
                    && !(entity instanceof Player player && player.isCreative()) && !Temple.lends(server, entity.blockPosition())) {
                stack.shrink(1);
            } else if (life(stack) > 0 && entity instanceof ServerPlayer player && !fr.luc.therift.dimension.temple.Temple.burns(player)) {
                // reconnexion, mort, temple refait : la flamme n'existe plus que sur le dessin
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(0));
            }
        }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, net.minecraft.world.entity.item.ItemEntity entity) {
            if (!entity.level().isClientSide) {
                entity.discard();
            }
            return true;
        }
    }

    /** Laiton sculpte : la clef de voute de la grande porte. */
    public static Block keystone() {
        return keystone.get();
    }
}
