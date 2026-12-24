package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.GearEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Effet de chaque serie, sous le nom de l'objet. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class GearTooltips {
    private GearTooltips() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        final ItemStack stack = event.getItemStack();
        final String key = stack.is(GearEffects.CRYSTAL_GEAR) ? "rift_crystal_gear"
                : stack.is(GearEffects.BARK_WEAPONS) ? "petrified_bark_weapon"
                : stack.is(GearEffects.BARK_ARMOR) ? "petrified_bark_armor" : null;
        if (key != null) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                    Component.translatable("tooltip.therift." + key).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
