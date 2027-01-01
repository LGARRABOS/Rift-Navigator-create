package team.useless.therift.dimension.content;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Blueprint: a single model, the machine drawn is in the data component {@link ItemContent#BLUEPRINT_MACHINE}
 * (identifier of the machine's item). Pinned on the mechanic's bench ({@code bench/MechanicBenchBlock}), or only carried, to build the machine.
 */
public class BlueprintItem extends Item {
    public BlueprintItem(Properties properties) {
        super(properties);
    }

    /** A blueprint of the given machine. */
    public static ItemStack of(ResourceLocation machine) {
        ItemStack stack = new ItemStack(ItemContent.BLUEPRINT.get());
        stack.set(ItemContent.BLUEPRINT_MACHINE.get(), machine);
        return stack;
    }

    public static Component machineName(ResourceLocation machine) {
        return BuiltInRegistries.ITEM.containsKey(machine) ? BuiltInRegistries.ITEM.get(machine).getDescription() : Component.literal(machine.toString());
    }

    /** A blueprint can be used as often as wanted: it is given back. */
    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return stack.copyWithCount(1);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResourceLocation machine = stack.get(ItemContent.BLUEPRINT_MACHINE.get());
        if (machine == null) {
            tooltip.add(Component.translatable("item.therift.blueprint.blank").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.therift.blueprint.machine", machineName(machine)).withStyle(ChatFormatting.GRAY));
        }
    }
}
