package team.useless.therift.navigation.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Connector anchor (separate tier, "4"): a rift connector that is also an anchor (RFT code, key, access), which can face 6
 * directions, on the ground or on a mothership. A ship jumping to it arrives turned and placed so that its rift connector
 * touches its front face, then docks ({@link team.useless.therift.navigation.jump.ConnectorDocking}). Right click: anchor settings
 * (to undock a ship, right click on its connector). Its record is erased only if a player breaks it ({@link
 * team.useless.therift.navigation.anchor.AnchorProtection}): when a ship is assembled, Sable removes the block from the world and
 * places it again in the plot with the same identifier.
 */
public class ConnectorAnchorBlock extends RiftConnectorBlock {

    public static final MapCodec<ConnectorAnchorBlock> CODEC = simpleCodec(ConnectorAnchorBlock::new);

    public ConnectorAnchorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConnectorAnchorBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        DimensionalAnchorBlock.placed(level, pos, placer, stack);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return DimensionalAnchorBlock.engrave(stack, level, pos, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return DimensionalAnchorBlock.interact(level, pos, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.therift.connector_anchor.hint").withStyle(ChatFormatting.GRAY));
    }
}
