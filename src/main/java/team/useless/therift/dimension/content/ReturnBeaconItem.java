package team.useless.therift.dimension.content;

import team.useless.therift.dimension.rift.RiftTravel;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Return beacon: held for 5 s in The Rift, it takes the player back to where they entered ({@link RiftTravel#returnHome}).
 * Consumed only if the return succeeds. Its recipe will come with the rift workshop.
 */
public class ReturnBeaconItem extends Item {
    public static final int USE_TICKS = 100;

    public ReturnBeaconItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        if (!RiftWorld.isRift(level)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.therift.return.not_here").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (team.useless.therift.dimension.dungeon.ForestArena.isLocked(level, player.blockPosition())) {
            team.useless.therift.dimension.dungeon.ForestArena.refuse(player);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (level.isClientSide) {
            // ring of particles tightening around the player
            final float progress = 1f - remaining / (float) USE_TICKS;
            final double radius = 2.2 - 1.6 * progress;
            for (int i = 0; i < 2 + 5 * progress; i++) {
                final double a = user.tickCount * 0.35 + i * Math.PI * 2 / 5 + level.random.nextDouble() * 0.3;
                level.addParticle(ParticleTypes.REVERSE_PORTAL, user.getX() + Math.cos(a) * radius,
                        user.getY() + 0.2 + 1.8 * level.random.nextDouble(), user.getZ() + Math.sin(a) * radius, 0, 0.05, 0);
            }
        } else if (remaining == USE_TICKS) {
            level.playSound(null, user.blockPosition(), SoundContent.RIFT_WARNING.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.3f);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            if (RiftTravel.returnHome(player)) {
                stack.consume(1, player);
            } else {
                player.displayClientMessage(Component.translatable("message.therift.return.failed").withStyle(ChatFormatting.RED), true);
            }
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.therift.return_beacon.hint").withStyle(ChatFormatting.GRAY));
    }
}
