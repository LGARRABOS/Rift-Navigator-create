package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Prismatic moth: small swarms that flutter and keep away from players. */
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
    protected SoundEvent getAmbientSound() {
        return SoundContent.PRISM_MOTH.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.PRISM_MOTH.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.PRISM_MOTH.death().get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.2f;
    }
}
