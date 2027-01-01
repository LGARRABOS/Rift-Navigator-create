package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

/** Small amber jellyfish of the seas, harmless: one push at each beat, then it drifts. */
public class LanternJelly extends WaterAnimal {
    /** One full beat, like its animation. */
    public static final int PULSE = 40;
    private Vec3 heading = Vec3.ZERO;

    public LanternJelly(EntityType<? extends LanternJelly> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isInWater() {
        return super.isInWater() || ReefCreature.wet(this);
    }

    @Override
    public boolean isEyeInFluid(TagKey<Fluid> tag) {
        return super.isEyeInFluid(tag) || ReefCreature.eyesWet(this, tag);
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!isInWater()) {
            return;
        }
        final int beat = tickCount % PULSE;
        if (beat == 0) {
            if (random.nextInt(4) == 0 || horizontalCollision) {
                final double angle = random.nextDouble() * Math.PI * 2;
                heading = new Vec3(Math.cos(angle), random.nextDouble() * 1.4 - 0.7, Math.sin(angle));
            }
            // never out of the water, never resting on the bottom
            if (!level().getFluidState(BlockPos.containing(getX(), getY() + 3, getZ())).is(FluidTags.WATER)) {
                heading = new Vec3(heading.x, -0.6, heading.z);
            } else if (onGround() || !level().getFluidState(BlockPos.containing(getX(), getY() - 2, getZ())).is(FluidTags.WATER)) {
                heading = new Vec3(heading.x, 0.8, heading.z);
            }
        }
        if (beat < 10) {
            setDeltaMovement(getDeltaMovement().add(heading.scale(0.009)));
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (!isInWater()) {
            super.travel(input);
            return;
        }
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.94));
        }
        calculateEntityAnimation(true);
    }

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
        return 0.4f;
    }
}
