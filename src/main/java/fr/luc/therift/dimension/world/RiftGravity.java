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
 * dans la dimension, retires quand elles en sortent. Gravite x 0,6 (sauts plus hauts, chutes plus lentes), degats de
 * chute x 0,6, et chute sans degats jusqu'a 5 blocs au lieu de 3 : on saute plus haut, donc sans cela un saut blessait
 * plus vite que dans l'Overworld. Les vaisseaux Sable ne sont pas des entites vivantes : leur physique n'est pas
 * touchee. Les attributs sont synchronises au client du joueur, qui calcule son propre mouvement.
 */
public final class RiftGravity {
    private static final ResourceLocation ID = TheRift.id("rift_gravity");
    public static final double GRAVITY = -0.4;
    public static final double FALL_DAMAGE = -0.4;
    /** Suit la gravite : a gravite x 0,6, il faut tomber de 1 / 0,6 fois plus haut pour toucher le sol aussi vite. */
    public static final double SAFE_FALL = 1.0 / (1.0 + GRAVITY) - 1.0;

    private RiftGravity() {
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        final boolean rift = RiftWorld.isRift(event.getLevel());
        apply(living, Attributes.GRAVITY, rift ? GRAVITY : 0.0);
        apply(living, Attributes.FALL_DAMAGE_MULTIPLIER, rift ? FALL_DAMAGE : 0.0);
        apply(living, Attributes.SAFE_FALL_DISTANCE, rift ? SAFE_FALL : 0.0);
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
