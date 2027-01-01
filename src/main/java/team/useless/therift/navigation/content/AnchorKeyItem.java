package team.useless.therift.navigation.content;

import team.useless.therift.navigation.anchor.AnchorKeyData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Anchor key. Blank, it is engraved with a right click on an anchor. Engraved, a right click on a rift generator
 * teaches it the anchor; the key stays in hand and can serve other ships.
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
                ? Component.translatable("item.therift.anchor_key.engraved")
                : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        final AnchorKeyData data = data(stack);
        if (data == null) {
            tooltip.add(Component.translatable("item.therift.anchor_key.blank_hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.literal(data.name()).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.therift.anchor_key.code", data.code(), data.tier())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.therift.anchor_key.engraved_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
