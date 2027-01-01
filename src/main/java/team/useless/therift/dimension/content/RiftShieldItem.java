package team.useless.therift.dimension.content;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.Tier;

/** Shield of The Rift's sets: raised like Minecraft's, repaired with its set's material. */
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
