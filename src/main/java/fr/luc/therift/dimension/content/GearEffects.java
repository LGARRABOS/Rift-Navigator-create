package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.entity.SylvanGuardian;
import fr.luc.therift.dimension.world.RiftWeather;
import fr.luc.therift.dimension.world.RiftWorld;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Outils et armures dans The Rift (plan : un effet par serie, et les outils de Minecraft s'usent plus vite).
 * <ul>
 *     <li>cristal de faille : l'energie de la dimension le repare peu a peu, plus vite pendant une tempete ;</li>
 *     <li>ecorce petrifiee : l'armure alourdit (resistance au recul, dans le materiau d'armure), les armes, les fleches
 *     de l'arc et les coups pares par le bouclier ralentissent ;</li>
 *     <li>outils de Minecraft : usure multipliee, appliquee par {@code mixin/ItemStackWearMixin}.</li>
 * </ul>
 */
public final class GearEffects {
    public static final TagKey<Item> CRYSTAL_GEAR = tag("rift_crystal_gear");
    public static final TagKey<Item> BARK_WEAPONS = tag("petrified_bark_weapons");
    public static final TagKey<Item> BARK_ARMOR = tag("petrified_bark_armor");
    public static final TagKey<Item> BARK_BOWS = tag("petrified_bark_bows");
    public static final TagKey<Item> BARK_SHIELDS = tag("petrified_bark_shields");
    public static final TagKey<Item> WORN = tag("worn_by_the_rift");

    private static final int STORM_FACTOR = 4;
    private static final int SLOW_TICKS = 60;
    /** Une armure de cristal portee ne se repare pas pendant un combat, comme l'arme en main : jusqu'a 20 s apres le dernier coup recu. */
    private static final int FIGHT_TICKS = 400;

    private GearEffects() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, TheRift.id(name));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                mend(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(GearEffects::onHit);
        NeoForge.EVENT_BUS.addListener(GearEffects::onShieldBlock);
    }

    /** Usure d'un objet dans ce monde. */
    public static int wear(int damage, ItemStack stack, ServerLevel level) {
        if (damage <= 0 || !RiftWorld.isRift(level) || !stack.is(WORN)) {
            return damage;
        }
        return scale(damage, DimensionConfig.VANILLA_WEAR.get(), level.random);
    }

    private static int scale(int damage, double factor, RandomSource random) {
        final double exact = damage * factor;
        final int whole = (int) exact;
        return whole + (random.nextDouble() < exact - whole ? 1 : 0);
    }

    private static void mend(ServerPlayer player) {
        final double seconds = DimensionConfig.CRYSTAL_MEND_SECONDS.get();
        if (seconds <= 0 || !player.isAlive() || !RiftWorld.isRift(player.level())) {
            return;
        }
        final double period = seconds * 20 / (RiftWeather.stormActive(player.serverLevel()) ? STORM_FACTOR : 1);
        if (player.tickCount % Math.max(1, Math.round(period)) != 0) {
            return;
        }
        final Inventory inventory = player.getInventory();
        final int since = player.tickCount - player.getLastHurtByMobTimestamp();
        final boolean fighting = player.getLastHurtByMobTimestamp() > 0 && since >= 0 && since < FIGHT_TICKS;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (fighting && inventory.armor.contains(stack)) {
                continue;
            }
            // pas dans les mains : l'objet tressauterait a chaque point rendu
            if (stack.isDamaged() && stack.is(CRYSTAL_GEAR) && stack != player.getMainHandItem() && stack != player.getOffhandItem()) {
                stack.setDamageValue(stack.getDamageValue() - 1);
            }
        }
    }

    private static void onHit(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0) {
            return;
        }
        final Entity direct = event.getSource().getDirectEntity();
        if (direct instanceof LivingEntity attacker && attacker.getMainHandItem().is(BARK_WEAPONS) && attacker != event.getEntity()) {
            slow(event.getEntity(), attacker);
        } else if (direct instanceof AbstractArrow arrow && arrow.getWeaponItem() != null && arrow.getWeaponItem().is(BARK_BOWS)) {
            slow(event.getEntity(), arrow.getOwner());
        }
    }

    /** Le bouclier d'ecorce alourdit celui qui le frappe au corps a corps ; les gros coups du Gardien font tomber n'importe quel bouclier. */
    private static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getBlocked() && event.getDamageSource().getDirectEntity() instanceof SylvanGuardian guardian) {
            guardian.onBlockedBy(event.getEntity());
        }
        if (event.getBlocked() && event.getDamageSource().getDirectEntity() instanceof fr.luc.therift.dimension.entity.HermitBoss hermit) {
            hermit.onBlockedBy(event.getEntity());
        }
        // bouclier de l'Ermite : l'attaquant est repousse
        if (event.getBlocked() && event.getEntity().getUseItem().is(ItemContent.HERMIT_SHIELD)
                && event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker && !attacker.level().isClientSide) {
            attacker.knockback(1.3, event.getEntity().getX() - attacker.getX(), event.getEntity().getZ() - attacker.getZ());
            attacker.hurtMarked = true;
        }
        if (event.getBlocked() && event.getEntity().getUseItem().is(BARK_SHIELDS)
                && event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker && !attacker.level().isClientSide) {
            slow(attacker, event.getEntity());
        }
    }

    private static void slow(LivingEntity victim, @Nullable Entity by) {
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1), by);
    }
}
