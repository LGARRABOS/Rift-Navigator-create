package team.useless.therift.dimension.world;

import team.useless.therift.TheRift;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Weaker gravity in The Rift (plan, change of scenery): transient modifiers on living entities entering the dimension,
 * removed when they leave it. Gravity x 0.6 (higher jumps, slower falls), fall damage x 0.6, and falls without damage
 * up to 5 blocks instead of 3: one jumps higher, so without this a jump hurt sooner than in the Overworld. Sable ships
 * are not living entities: their physics is not touched. The attributes are synchronised to the player's client, which
 * computes its own movement.
 */
public final class RiftGravity {
    private static final ResourceLocation ID = TheRift.id("rift_gravity");
    public static final double GRAVITY = -0.4;
    public static final double FALL_DAMAGE = -0.4;
    /** Follows gravity: at gravity x 0.6, one must fall from 1 / 0.6 times higher to hit the ground as fast. */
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
