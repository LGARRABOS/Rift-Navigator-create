package fr.luc.therift.dimension.content;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

/** Arc des series de The Rift : temps pour le tendre a fond et degats propres a chaque serie ; toute fleche convient. */
public class RiftBowItem extends BowItem {
    private final Tier tier;
    /** Ticks pour tendre l'arc a fond (20 pour celui de Minecraft). */
    private final int drawTicks;
    private final double damage;

    public RiftBowItem(Tier tier, int drawTicks, double damage, Properties properties) {
        super(properties);
        this.tier = tier;
        this.drawTicks = drawTicks;
        this.damage = damage;
    }

    /** Part de la course de la corde, de 0 a 1, pour le modele tenu. */
    public float pull(int usedTicks) {
        return Math.min(1, usedTicks / (float) drawTicks);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        // Minecraft compte sur 20 ticks : le temps passe est ramene a cette echelle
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
