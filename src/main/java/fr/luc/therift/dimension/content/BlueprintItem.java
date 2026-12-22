package fr.luc.therift.dimension.content;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Plan : un seul modele, la machine dessinee est dans le data component {@link ItemContent#BLUEPRINT_MACHINE}
 * (identifiant de l'objet de la machine). Demande dans la recette de la machine, et rendu apres.
 */
public class BlueprintItem extends Item {
    public BlueprintItem(Properties properties) {
        super(properties);
    }

    /** Un plan de la machine donnee. */
    public static ItemStack of(ResourceLocation machine) {
        ItemStack stack = new ItemStack(ItemContent.BLUEPRINT.get());
        stack.set(ItemContent.BLUEPRINT_MACHINE.get(), machine);
        return stack;
    }

    /** Un plan sert autant de fois qu'on veut : il reste dans la grille. */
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
            Item item = BuiltInRegistries.ITEM.get(machine);
            Component name = BuiltInRegistries.ITEM.containsKey(machine) ? item.getDescription()
                    : Component.literal(machine.toString());
            tooltip.add(Component.translatable("item.therift.blueprint.machine", name).withStyle(ChatFormatting.GRAY));
        }
    }
}
