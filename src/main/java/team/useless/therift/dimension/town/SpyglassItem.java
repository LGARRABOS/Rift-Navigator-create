package team.useless.therift.dimension.town;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;

/** The captain's spyglass: an ordinary one everywhere, except in front of a wall that hides something ({@link HiddenRooms}). */
public final class SpyglassItem extends net.minecraft.world.item.SpyglassItem {
    public SpyglassItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.SPYGLASS_SCOPE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (user instanceof ServerPlayer player) {
            HiddenRooms.look(player);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.therift.captain_spyglass.hint").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
