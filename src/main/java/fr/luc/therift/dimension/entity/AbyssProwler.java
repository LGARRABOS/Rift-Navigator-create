package fr.luc.therift.dimension.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Rodeur de l'abime : presque transparent de loin ; attaque au sol avec anticipation et frappe differee. */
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
        // Le bond offensif reste desactive ; les clips crouch/leap sont conserves dans Blockbench.
        goalSelector.addGoal(2, new DelayedMelee());
        walkerGoals(1.0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        rest--;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    private final class DelayedMelee extends MeleeAttackGoal {
        private static final int CONTACT_TICKS = 3;
        private static final double STRIKE_ADVANCE_PER_TICK = 0.23;
        private final AttackWindup attack = new AttackWindup(ProwlerGait.ATTACK_IMPACT_TICKS,
                ProwlerGait.ATTACK_DURATION_TICKS, CONTACT_TICKS);
        private final ProwlerPursuit pursuit = new ProwlerPursuit();
        private double pursuitSpeed = 1.0;
        private LivingEntity victim;
        private float strikeYaw;
        private boolean advancing;

        DelayedMelee() {
            super(AbyssProwler.this, 1.0, true);
        }

        @Override
        public void start() {
            pursuit.reset();
            super.start();
            updatePursuitSpeed();
        }

        private void updatePursuitSpeed() {
            final LivingEntity target = getTarget();
            if (target == null) {
                pursuit.reset();
                pursuitSpeed = 1.0;
            } else {
                pursuitSpeed = pursuit.update(distanceToSqr(target));
            }
            // Change seulement la vitesse du chemin existant, sans recalcul supplementaire.
            // Apres super.tick(), car MeleeAttackGoal remet sa vitesse lors des recalculs.
            getNavigation().setSpeedModifier(pursuitSpeed);
        }

        @Override
        protected boolean canPerformAttack(LivingEntity target) {
            // Declenche a la portee de la patte, pas seulement au contact vanilla du corps.
            return isTimeToAttack() && canStrike(target, getYRot());
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (!attack.active() && canPerformAttack(target)) {
                victim = target;
                strikeYaw = getYRot();
                advancing = false;
                attack.start();
                resetAttackCooldown();
                swing(InteractionHand.MAIN_HAND);
                stopMoving();
            }
        }

        @Override
        public void tick() {
            final boolean continuing = attack.active();
            // Conserve la poursuite et le delai entre coups vanilla, sans degats immediats.
            super.tick();
            updatePursuitSpeed();
            if (!attack.active()) return;
            stopMoving();
            if (victim == null || !victim.isAlive() || victim.level() != level() || getTarget() != victim) {
                attack.cancel();
                stopAdvance();
                victim = null;
                return;
            }
            // Le tick qui declenche le swing est le temps zero de l'animation.
            if (!continuing) return;
            final int nextTick = attack.elapsedTicks() + 1;
            final int commitTick = ProwlerGait.ATTACK_IMPACT_TICKS - 3;
            if (nextTick <= commitTick) {
                final float toward = (float) Math.toDegrees(Math.atan2(victim.getZ() - getZ(), victim.getX() - getX())) - 90;
                strikeYaw = Mth.approachDegrees(strikeYaw, toward, 12);
            }
            // Oriente le corps pendant la preparation, puis engage le coup dans cette direction.
            setYRot(strikeYaw);
            yBodyRot = strikeYaw;
            if (nextTick >= commitTick) {
                final Vec3 direction = Vec3.directionFromRotation(0, strikeYaw);
                getLookControl().setLookAt(getX() + direction.x * 4, getEyeY(), getZ() + direction.z * 4);
                if (nextTick <= ProwlerGait.ATTACK_IMPACT_TICKS && onGround()) {
                    // Avance breve avec collisions et garde-fou des bords habituels ; aucune impulsion verticale.
                    setDeltaMovement(direction.x * STRIKE_ADVANCE_PER_TICK, getDeltaMovement().y,
                            direction.z * STRIKE_ADVANCE_PER_TICK);
                    advancing = true;
                } else {
                    stopAdvance();
                }
            }
            final var step = attack.tick(() -> canStrike(victim, strikeYaw));
            if (step == AttackWindup.Step.IMPACT) {
                doHurtTarget(victim);
            }
            if (step == AttackWindup.Step.FINISHED) {
                getNavigation().moveTo(victim, pursuitSpeed);
                victim = null;
            }
        }

        private boolean canStrike(LivingEntity target, float yaw) {
            return target.getBoundingBox().maxY > getBoundingBox().minY - 0.25
                    && target.getBoundingBox().minY < getBoundingBox().maxY + 0.25
                    && ProwlerStrike.contains(target.getX() - getX(), target.getZ() - getZ(),
                            target.getBbWidth() * 0.5, yaw)
                    && getSensing().hasLineOfSight(target);
        }

        private void stopAdvance() {
            if (advancing) {
                setDeltaMovement(0, getDeltaMovement().y, 0);
                advancing = false;
            }
        }

        private void stopMoving() {
            getNavigation().stop();
            setSpeed(0);
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        }

        @Override
        public void stop() {
            attack.cancel();
            stopAdvance();
            pursuit.reset();
            pursuitSpeed = 1.0;
            victim = null;
            super.stop();
        }
    }

    /** Ancien comportement garde en reference, volontairement non enregistre dans les objectifs. */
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
