package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.ParticleContent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Spitting jar: it does not move, swells for a second, then lobs a ball of water to where the player was. */
public final class SpittingJar extends RiftMonster {
    /** Ticks left before the shot; 0: at rest. */
    private static final EntityDataAccessor<Boolean> SWOLLEN = SynchedEntityData.defineId(SpittingJar.class, EntityDataSerializers.BOOLEAN);
    private static final int CHARGE = 20, PAUSE = 60;
    private static final double RANGE = 18;

    private int next = 40;

    public SpittingJar(EntityType<? extends SpittingJar> type, Level level) {
        super(type, level, new Voice(null, SoundEvents.DECORATED_POT_HIT, SoundEvents.DECORATED_POT_SHATTER, 0.9f));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SWOLLEN, false);
    }

    private static final byte SPIT = 70;
    private int spitAt = -100;

    /** Ticks since the last shot, as seen by the client. */
    public int sinceSpit() {
        return tickCount - spitAt;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SPIT) {
            spitAt = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    public boolean swollen() {
        return entityData.get(SWOLLEN);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        final LivingEntity prey = getTarget();
        if (prey == null || !prey.isAlive() || distanceToSqr(prey) > RANGE * RANGE || !hasLineOfSight(prey)) {
            entityData.set(SWOLLEN, false);
            next = Math.max(next, CHARGE);
            return;
        }
        getLookControl().setLookAt(prey);
        next--;
        if (next == CHARGE) {
            entityData.set(SWOLLEN, true);
            playSound(SoundEvents.DECORATED_POT_INSERT, 1f, 0.7f);
        }
        if (next <= 0) {
            next = PAUSE + random.nextInt(20);
            entityData.set(SWOLLEN, false);
            final Vec3 from = position().add(0, 1.5, 0);
            WaterBall.spit(this, from, prey.position(), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            level().broadcastEntityEvent(this, SPIT);
            playSound(SoundEvents.LLAMA_SPIT, 1.2f, 0.7f);
            ((ServerLevel) level()).sendParticles(ParticleContent.RIFT_DROP.get(), from.x, from.y, from.z, 20, 0.2, 0.2, 0.2, 0.2);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }
}
