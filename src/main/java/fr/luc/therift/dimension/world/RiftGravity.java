package fr.luc.therift.dimension.world;

import fr.luc.therift.TheRift;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Gravite plus faible dans The Rift (plan, depaysement) : modificateurs passagers sur les entites vivantes qui entrent
 * dans la dimension (gravite x 0,6 : sauts plus hauts, chutes plus lentes ; degats de chute x 0,6), retires quand
 * elles en sortent. Les vaisseaux Sable ne sont pas des entites vivantes : leur physique n'est pas touchee. Les
 * attributs sont synchronises au client du joueur, qui calcule son propre mouvement.
 */
public final class RiftGravity {
    private static final ResourceLocation ID = TheRift.id("rift_gravity");
    public static final double GRAVITY = -0.4;
    public static final double FALL_DAMAGE = -0.4;

    private RiftGravity() {
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        final boolean rift = RiftWorld.isRift(event.getLevel());
        apply(living, Attributes.GRAVITY, rift ? GRAVITY : 0.0);
        apply(living, Attributes.FALL_DAMAGE_MULTIPLIER, rift ? FALL_DAMAGE : 0.0);
    }

    private static void apply(LivingEntity living, Holder<Attribute> attribute, double amount) {
        final AttributeInstance instance = living.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(ID);
        if (amount != 0.0) {
            instance.addTransientModifier(new AttributeModifier(ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
