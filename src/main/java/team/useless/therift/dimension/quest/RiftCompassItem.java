package team.useless.therift.dimension.quest;

import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Rift compass: it points to the next step of whoever carries it ({@link Guide}). Given by the trunk of the refuge ({@code
 * village/CastawayTrunk}), which gives another to anyone who has lost theirs. A right click says where it leads and how far.
 */
public final class RiftCompassItem extends Item {
    private static final int PERIOD = 20;
    /** Nearer, flat distance: one is there (the rooms of a dungeon spread around its entrance). */
    private static final int HERE = 24;

    public RiftCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayer player && player.tickCount % PERIOD == 0) {
            aim(stack, player);
        }
    }

    private static void aim(ItemStack stack, ServerPlayer player) {
        final CompassGoal goal = Guide.next(player);
        // the component changes only with the step: nothing to send the client again the rest of the time
        if (goal == null) {
            stack.remove(ItemContent.COMPASS_GOAL);
        } else if (!goal.equals(stack.get(ItemContent.COMPASS_GOAL))) {
            stack.set(ItemContent.COMPASS_GOAL, goal);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        final ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer player) {
            aim(stack, player);
            final CompassGoal goal = stack.get(ItemContent.COMPASS_GOAL);
            if (goal == null) {
                NoticePayload.show(player, RiftWorld.isRift(level) ? "compass.done" : "compass.lost");
            } else {
                final int blocks = (int) Math.round(Guide.flat(player, goal.pos()));
                NoticePayload.show(player, blocks < HERE ? "compass.here" : "compass.far", goal.title(), blocks);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.5f, 1.3f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || !from.is(to.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        final CompassGoal goal = stack.get(ItemContent.COMPASS_GOAL);
        if (goal != null) {
            lines.add(goal.title().copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Component.translatable("item.therift.rift_compass.hint").withStyle(ChatFormatting.GRAY));
    }
}
