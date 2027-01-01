package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Isle glider: glides from island to island, above the void between two. */
public class IsleGlider extends SkyCreature {

    public IsleGlider(EntityType<? extends IsleGlider> type, Level level) {
        super(type, level, 4f, 0.08);
    }

    @Override
    protected Vec3 nextTarget() {
        // another island, preferably straight ahead: the goal must be above ground, the path may cross the void
        for (int i = 0; i < 10; i++) {
            final double angle = (getYRot() + 90 + (random.nextDouble() - 0.5) * (60 + 30 * i)) * Mth.DEG_TO_RAD;
            final double d = 40 + random.nextDouble() * 60;
            final double x = getX() + Math.cos(angle) * d;
            final double z = getZ() + Math.sin(angle) * d;
            final int floor = Flight.floor(level(), x, getY() + 20, z, 70);
            if (floor == Flight.NONE) {
                continue;
            }
            final Vec3 to = new Vec3(x, Math.min(floor + 10 + random.nextDouble() * 12, level().getMaxBuildHeight() - 12), z);
            if (Flight.clear(this, to)) {
                return to;
            }
        }
        final Vec3 near = Flight.pick(this, position(), 30, 8, 18);
        // nothing left around: back to the spawn point
        return near != null || distanceToSqr(home()) < 400 ? near : home();
    }

    @Override
    protected int restTicks() {
        return 2;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.ISLE_GLIDER.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.ISLE_GLIDER.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.ISLE_GLIDER.death().get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }
}
