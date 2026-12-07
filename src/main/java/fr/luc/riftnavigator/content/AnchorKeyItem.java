package fr.luc.riftnavigator.content;

import fr.luc.riftnavigator.anchor.AnchorKeyData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Cle d'ancre. Vierge, elle se grave d'un clic droit sur une ancre. Gravee, un clic droit sur un generateur
 * de faille lui apprend l'ancre ; la cle reste en main et peut servir a d'autres vaisseaux.
 */
public class AnchorKeyItem extends Item {

    public AnchorKeyItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static AnchorKeyData data(ItemStack stack) {
        return stack.get(RiftContent.ANCHOR_KEY_DATA.get());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return data(stack) != null || super.isFoil(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return data(stack) != null
                ? Component.translatable("item.riftnavigator.anchor_key.engraved")
                : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        final AnchorKeyData data = data(stack);
        if (data == null) {
            tooltip.add(Component.translatable("item.riftnavigator.anchor_key.blank_hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.literal(data.name()).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.riftnavigator.anchor_key.code", data.code(), data.tier())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.riftnavigator.anchor_key.engraved_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
