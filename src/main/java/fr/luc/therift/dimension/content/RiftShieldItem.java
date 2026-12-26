package fr.luc.therift.dimension.content;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.Tier;

/** Bouclier des series de The Rift : se leve comme celui de Minecraft, se repare avec la matiere de sa serie. */
public class RiftShieldItem extends ShieldItem {
    private final Tier tier;

    public RiftShieldItem(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return tier.getRepairIngredient().test(material);
    }
}
