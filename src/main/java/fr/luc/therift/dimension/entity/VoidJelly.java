package fr.luc.therift.dimension.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Meduse du vide : derive lentement vers sa proie. Son contact blesse et souleve de deux ou trois blocs ; une chute lente
 * suit toujours, et rien ne souleve une proie deja au-dessus du vide.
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
