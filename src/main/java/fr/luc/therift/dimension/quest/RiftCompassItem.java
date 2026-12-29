package fr.luc.therift.dimension.quest;

import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Boussole de faille : elle pointe vers la prochaine etape de celui qui la porte ({@link Guide}). Donnee par la malle du refuge
 * ({@code village/CastawayTrunk}), qui en rend une a qui a perdu la sienne. Un clic droit dit ou elle mene et a quelle distance.
 */
public final class RiftCompassItem extends Item {
    private static final int PERIOD = 20;
    /** Plus pres, a plat : on y est (les salles d'un donjon s'etendent autour de son entree). */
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
        // le composant ne change qu'avec l'etape : rien a renvoyer au client le reste du temps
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
