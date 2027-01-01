package team.useless.therift.dimension.content;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

/** Bow of The Rift's sets: drawing time and damage specific to each set; any arrow will do. */
public class RiftBowItem extends BowItem {
    private final Tier tier;
    /** Ticks to fully draw the bow (20 for Minecraft's). */
    private final int drawTicks;
    private final double damage;

    public RiftBowItem(Tier tier, int drawTicks, double damage, Properties properties) {
        super(properties);
        this.tier = tier;
        this.drawTicks = drawTicks;
        this.damage = damage;
    }

    /** Share of the string's travel, from 0 to 1, for the held model. */
    public float pull(int usedTicks) {
        return Math.min(1, usedTicks / (float) drawTicks);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        // Minecraft counts over 20 ticks: the elapsed time is brought back to that scale
        final int total = getUseDuration(stack, shooter);
        super.releaseUsing(stack, level, shooter, total - (total - timeLeft) * MAX_DRAW_DURATION / drawTicks);
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack ammo, ItemStack weapon) {
        arrow.setBaseDamage(arrow.getBaseDamage() * damage);
        return arrow;
    }

    @Override
    public int getEnchantmentValue() {
        return tier.getEnchantmentValue();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return tier.getRepairIngredient().test(material);
    }
}
