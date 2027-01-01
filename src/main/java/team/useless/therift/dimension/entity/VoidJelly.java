package team.useless.therift.dimension.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Void jelly: drifts slowly towards its prey. Its touch hurts and lifts by two or three blocks; a slow fall always
 * follows, and nothing lifts a prey already above the void.
 */
public class VoidJelly extends FloatingMonster {
    private int rest;

    public VoidJelly(EntityType<? extends VoidJelly> type, Level level) {
        super(type, level, new Voice(SoundEvents.GLOW_SQUID_AMBIENT, SoundEvents.GLOW_SQUID_HURT, SoundEvents.GLOW_SQUID_DEATH, 0.6f), 0.05);
    }

    @Override
    protected void fight(LivingEntity target) {
        pace = getAttributeValue(Attributes.FLYING_SPEED);
        if (rest > 0) {
            rest--;
            return;
        }
        goal = target.position();
        if (touches(target, 0.15) && doHurtTarget(target)) {
            if (groundUnder(target, 3)) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0), this);
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 1), this);
            }
            rest = 80;
            goal = beside(target, 6, 3);
        }
    }
}
