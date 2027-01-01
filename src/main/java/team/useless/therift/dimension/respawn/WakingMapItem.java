package team.useless.therift.dimension.respawn;

import team.useless.therift.dimension.content.WakingStoneContent;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Waking map: shows the known waking stones ({@link WakingAtlas}) and leads to them ({@link WakingTrip}). Given by the trunk of the refuge. */
public final class WakingMapItem extends Item {
    /** Map carried in a slot of another mod, or empty; store it there if it is free. Connected by the Curios compat. */
    public static Function<LivingEntity, ItemStack> extraSlot = entity -> ItemStack.EMPTY;
    public static BiPredicate<LivingEntity, ItemStack> wear = (entity, map) -> false;
    /** Name of the key that opens it. Connected by the client. */
    public static Supplier<Component> key = Component::empty;

    public WakingMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        if (user instanceof ServerPlayer player) {
            open(player);
        }
        return InteractionResultHolder.sidedSuccess(user.getItemInHand(hand), level.isClientSide);
    }

    static void open(ServerPlayer player) {
        WakingAtlas.show(player, true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 0.9f);
    }

    /** In the inventory, in its slot or on the cursor. */
    public static boolean carries(Player player) {
        return player.getInventory().contains(stack -> stack.is(WakingStoneContent.MAP)) || extraSlot.apply(player).is(WakingStoneContent.MAP)
                || player.containerMenu.getCarried().is(WakingStoneContent.MAP);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.therift.waking_map.hint").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.therift.waking_map.key", key.get()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
