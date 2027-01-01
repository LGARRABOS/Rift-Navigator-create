package team.useless.therift.dimension.bench;

import team.useless.therift.dimension.content.FurnitureBlock;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.network.NoticePayload;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Piece of furniture of the castaways where one works. Clicked with what a boss gives, it goes up one level, for everyone who works there, and keeps it when it is broken (state copied to
 * the item by its loot table). Level 2 also takes the materials from the chests nearby, level 3 makes several items at once.
 */
public class BenchBlock extends FurnitureBlock {
    public static final int MAX_LEVEL = 3, CHESTS_LEVEL = 2, BATCH_LEVEL = 3;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 1, MAX_LEVEL);
    private final Bench bench;

    public BenchBlock(Properties properties, VoxelShape north, Bench bench) {
        super(properties, north);
        this.bench = bench;
        registerDefaultState(defaultBlockState().setValue(LEVEL, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LEVEL));
    }

    public Bench bench() {
        return bench;
    }

    /** What brings a bench to this level, or {@code null} if nothing does. */
    @Nullable
    public static ItemStack price(int level) {
        return switch (level) {
            case 2 -> new ItemStack(ItemContent.CARAPACE_PLATE.get(), 3);
            case 3 -> new ItemStack(ItemContent.PETRIFIED_BARK.get(), 4);
            default -> null;
        };
    }

    public static Component levelName(int level) {
        return Component.translatable("bench.therift.level", Component.translatable("bench.therift.level." + level));
    }

    /** Level written in an item, 1 if it has none. */
    public static int levelOf(ItemStack stack) {
        final Integer level = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(LEVEL);
        return level == null ? 1 : level;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        final int now = state.getValue(LEVEL);
        int wanted = 0;
        for (int next = MAX_LEVEL; next > now; next--) {
            wanted = stack.is(price(next).getItem()) ? next : wanted;
        }
        if (wanted == 0 || !player.mayBuild()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            final ItemStack price = price(now + 1);
            if (wanted > now + 1 || !player.hasInfiniteMaterials() && stack.getCount() < price.getCount()) {
                NoticePayload.show(player, "bench_price", price.getCount(), price.getHoverName());
            } else if (improve(server, state, pos, player)) {
                stack.consume(price.getCount(), player);
                NoticePayload.show(player, levelName(now + 1));
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean improve(ServerLevel level, BlockState state, BlockPos pos, Player player) {
        final BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, state.cycle(LEVEL), Block.UPDATE_ALL);
        // claims, spawn and the starting island decide, as for a block that is placed
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            before.restore(Block.UPDATE_ALL);
            return false;
        }
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 0.8f);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.8f);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.4, 0.2, 0.4, 0.03);
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BenchMenu(id, inventory, bench, pos), getName()), data -> {
                Bench.STREAM_CODEC.encode(data, bench);
                data.writeBlockPos(pos);
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        final ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (state.getValue(LEVEL) > 1) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(LEVEL, state));
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (levelOf(stack) > 1) {
            tooltip.add(levelName(levelOf(stack)).copy().withStyle(ChatFormatting.GOLD));
        }
    }
}
