package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Small fish that swims in the air: the school follows its eldest and keeps away from players. */
public class AirMinnow extends SkyCreature {
    @Nullable
    private AirMinnow leader;

    public AirMinnow(EntityType<? extends AirMinnow> type, Level level) {
        super(type, level, 25f, 0.25);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if ((tickCount + getId()) % 40 == 0) {
            leader = null;
            for (AirMinnow other : level().getEntitiesOfClass(AirMinnow.class, getBoundingBox().inflate(14))) {
                if (other.getId() < (leader == null ? getId() : leader.getId())) {
                    leader = other;
                }
            }
        }
        if ((tickCount + getId()) % 5 == 0) {
            final Vec3 away = flee(4);
            if (away != null) {
                moveControl.setWantedPosition(away.x, away.y, away.z, 1.8);
            }
        }
    }

    @Override
    protected Vec3 nextTarget() {
        if (leader != null && leader.isAlive()) {
            final Vec3 ahead = leader.position().add(leader.getDeltaMovement().scale(12))
                    .add(random.nextGaussian() * 1.2, random.nextGaussian() * 0.7, random.nextGaussian() * 1.2);
            return Flight.clear(this, ahead) ? ahead : null;
        }
        return Flight.pick(this, home(), 16, 1.5, 6);
    }

    @Override
    protected int restTicks() {
        return 3;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 9;
    }

    // provisional sounds
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.RIFT_FISH.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.RIFT_FISH.death().get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.2f;
    }
}
