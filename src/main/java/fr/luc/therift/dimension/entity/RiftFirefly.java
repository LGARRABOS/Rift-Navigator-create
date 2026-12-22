package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.RiftPulse;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Luciole de faille : en nuees au ras des iles, surtout pendant la phase sombre de la pulsation. */
public class RiftFirefly extends SkyCreature {

    public RiftFirefly(EntityType<? extends RiftFirefly> type, Level level) {
        super(type, level, 25f, 0.2);
    }

    @Override
    protected Vec3 nextTarget() {
        // phase claire : posee bas dans l'herbe ; phase sombre : la nuee monte
        return RiftPulse.lit(level()) ? Flight.pick(this, home(), 5, 0.3, 1.5) : Flight.pick(this, home(), 8, 1, 6);
    }

    @Override
    protected int restTicks() {
        return RiftPulse.lit(level()) ? 60 : 8;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 8;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BEE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEE_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.2f;
    }
}
