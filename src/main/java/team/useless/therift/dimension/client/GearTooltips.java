package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.GearEffects;
import team.useless.therift.dimension.content.ItemContent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Effect of each set, under the item's name. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class GearTooltips {
    private GearTooltips() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        final ItemStack stack = event.getItemStack();
        final String key = stack.is(GearEffects.CRYSTAL_GEAR) ? "rift_crystal_gear"
                : stack.is(ItemContent.HERMIT_SHIELD.get()) ? "hermit_shield"
                : stack.is(GearEffects.BARK_WEAPONS) || stack.is(GearEffects.BARK_BOWS) ? "petrified_bark_weapon"
                : stack.is(GearEffects.BARK_SHIELDS) ? "petrified_bark_shield"
                : stack.is(GearEffects.BARK_ARMOR) ? "petrified_bark_armor" : null;
        if (stack.is(ItemContent.CRYSTAL_ARROW.get())) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                    Component.translatable("item.therift.crystal_arrow.hint").withStyle(ChatFormatting.GRAY));
        }
        if (key != null) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                    Component.translatable("tooltip.therift." + key).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
