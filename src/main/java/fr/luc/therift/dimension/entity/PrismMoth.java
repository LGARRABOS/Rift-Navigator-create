package fr.luc.therift.dimension.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Phalene prismatique : petites nuees qui papillonnent et s'ecartent des joueurs. */
public class PrismMoth extends SkyCreature {

    public PrismMoth(EntityType<? extends PrismMoth> type, Level level) {
        super(type, level, 18f, 0.15);
    }

    @Override
    protected Vec3 nextTarget() {
        final Vec3 away = flee(4);
        return away != null ? away : Flight.pick(this, home(), 12, 2, 9);
    }

    @Override
    protected int restTicks() {
        return 10;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 6;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.2f;
    }
}
