package team.useless.therift.dimension.town;

import com.mojang.serialization.MapCodec;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.invasion.Invasion;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A crate, a log or a roll of canvas of the warehouse; the drawings of {@code kind} are in {@code tools/make_town.py}. */
public final class StockBlock extends Block {
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 14);
    /** Drawings per resource. */
    static final int LOOKS = 3;

    public StockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, 0));
    }

    @Override
    protected MapCodec<StockBlock> codec() {
        return simpleCodec(StockBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer user && !user.isSpectator() && RiftWorld.isRift(level)) {
            final String quarter = TownPlan.piles().entrySet().stream().filter(e -> e.getValue().box().isInside(pos)).map(java.util.Map.Entry::getKey).findFirst().orElse(null);
            if (quarter != null) {
                Town.collect(user, quarter);
            } else if (Invasion.isFree(user.serverLevel(), Town.WAREHOUSE)) {
                TownView.openStore(user, stack);
            } else {
                NoticePayload.show(user, "quarter_taken", Component.translatable("quarter.therift." + Town.WAREHOUSE));
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
