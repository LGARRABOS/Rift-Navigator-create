package fr.luc.therift.dimension.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Rodeur de l'abime : silencieux et presque transparent de loin (seuls ses yeux brillent) ; il se tapit, puis bondit. */
public class AbyssProwler extends RiftMonster {
    private static final int CROUCH_TICKS = 14, LEAP_REST = 80;
    private static final EntityDataAccessor<Boolean> CROUCHED =
            SynchedEntityData.defineId(AbyssProwler.class, EntityDataSerializers.BOOLEAN);

    private int rest;

    public AbyssProwler(EntityType<? extends AbyssProwler> type, Level level) {
        super(type, level, new Voice(null, SoundEvents.ZOGLIN_HURT, SoundEvents.ZOGLIN_DEATH, 0.7f));
        xpReward = 8;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CROUCHED, false);
    }

    public boolean crouched() {
        return entityData.get(CROUCHED);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new Leap());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        walkerGoals();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        rest--;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    private final class Leap extends Goal {
        private int ticks;
        private boolean struck;

        Leap() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            final LivingEntity target = getTarget();
            if (rest > 0 || target == null || !onGround()) {
                return false;
            }
            final double d = distanceToSqr(target);
            return d > 12 && d < 81 && Math.abs(target.getY() - getY()) < 3 && getSensing().hasLineOfSight(target)
                    && FloatingMonster.groundUnder(target, 3);
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() != null && ticks < 60 && (ticks <= CROUCH_TICKS + 2 || !onGround());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            struck = false;
            getNavigation().stop();
            entityData.set(CROUCHED, true);
            playSound(SoundEvents.WOLF_GROWL, 1.2f, 0.5f);
        }

        @Override
        public void tick() {
            final LivingEntity target = getTarget();
            ticks++;
            if (target == null) {
                // cible perdue entre deux controles de canContinueToUse (l'oeil qui parle la lui retire)
                return;
            }
            getLookControl().setLookAt(target, 30f, 30f);
            if (ticks == CROUCH_TICKS) {
                entityData.set(CROUCHED, false);
                final Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
                // frottement de l'air 0,91 par tick : la distance parcourue vaut environ 9 fois la vitesse de depart
                final double speed = Math.min(1.1, to.length() / 8.5);
                final Vec3 way = to.normalize().scale(speed);
                setDeltaMovement(way.x, 0.42, way.z);
                setOnGround(false);
                hasImpulse = true;
                playSound(SoundEvents.ZOGLIN_ANGRY, 1f, 0.8f);
            } else if (ticks > CROUCH_TICKS && !struck && getBoundingBox().inflate(0.3).intersects(target.getBoundingBox())) {
                struck = doHurtTarget(target);
            }
        }

        @Override
        public void stop() {
            entityData.set(CROUCHED, false);
            rest = LEAP_REST;
        }
    }
}
