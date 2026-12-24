package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Planeur des iles : plane d'ile en ile, au-dessus du vide entre deux. */
public class IsleGlider extends SkyCreature {

    public IsleGlider(EntityType<? extends IsleGlider> type, Level level) {
        super(type, level, 4f, 0.08);
    }

    @Override
    protected Vec3 nextTarget() {
        // une autre ile, droit devant de preference : le but doit etre au-dessus d'un sol, le trajet peut passer sur le vide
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
        // plus rien autour : retour au point d'apparition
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
