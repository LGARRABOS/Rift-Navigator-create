package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.RiftPulse;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Rift firefly: in swarms just above the islands, mostly during the dark phase of the pulse. */
public class RiftFirefly extends SkyCreature {

    public RiftFirefly(EntityType<? extends RiftFirefly> type, Level level) {
        super(type, level, 25f, 0.2);
    }

    @Override
    protected Vec3 nextTarget() {
        // light phase: resting low in the grass; dark phase: the swarm rises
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
    protected SoundEvent getAmbientSound() {
        return SoundContent.FIREFLY.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.FIREFLY.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.FIREFLY.death().get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.2f;
    }
}
