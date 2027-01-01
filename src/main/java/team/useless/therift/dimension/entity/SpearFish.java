package team.useless.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Spear fish: it takes position, aims at a player in the water, then darts straight ahead. If it misses and hits a wall, it stays stuck there,
 * defenceless.
 */
public final class SpearFish extends RiftMonster {
    /** Gestures, in the order of an attack. */
    public static final int SWIM = 0, AIM = 1, CHARGE = 2, STUCK = 3;
    private static final int AIM_TICKS = 26, LOCKED = 8, CHARGE_TICKS = 18, STUCK_TICKS = 70;
    private static final double SEES = 18, FROM = 9, SPEED = 0.95;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(SpearFish.class, EntityDataSerializers.INT);

    private int since, rest = 20, dry;
    private Vec3 way = Vec3.ZERO;
    @Nullable
    private Vec3 goal;

    public SpearFish(EntityType<? extends SpearFish> type, Level level) {
        super(type, level, new Voice(null, SoundEvents.PUFFER_FISH_HURT, SoundEvents.PUFFER_FISH_DEATH, 0.7f));
        // it orients itself: the game's look would level its head again
        lookControl = new LookControl(this) {
            @Override
            public void tick() {
            }
        };
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
            }
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, SWIM);
    }

    public int action() {
        return entityData.get(ACTION);
    }

    private void act(int action) {
        entityData.set(ACTION, action);
        since = 0;
    }

    private boolean wet(Vec3 at) {
        final BlockPos pos = BlockPos.containing(at);
        return level().getFluidState(pos).is(FluidTags.WATER);
    }

    /** Only one at a time darts at the same prey: each line of bubbles must be readable. */
    private boolean alone(LivingEntity prey) {
        return level().getEntitiesOfClass(SpearFish.class, prey.getBoundingBox().inflate(SEES), f -> f != this && f.getTarget() == prey && (f.action() == AIM || f.action() == CHARGE)).isEmpty();
    }

    private boolean swims() {
        return wet(position().add(0, getBbHeight() / 2, 0));
    }

    private void face(Vec3 to) {
        final Vec3 d = to.normalize();
        setYRot((float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90);
        setXRot((float) -Math.toDegrees(Math.asin(d.y)));
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        since++;
        if (!swims()) {
            // empty lake: it jumps in place and ends up drying out
            if (action() != SWIM) {
                act(SWIM);
            }
            if (onGround() && random.nextInt(12) == 0) {
                setDeltaMovement((random.nextDouble() - 0.5) * 0.3, 0.35, (random.nextDouble() - 0.5) * 0.3);
            }
            if (++dry > 100 && dry % 20 == 0) {
                hurt(damageSources().dryOut(), 2);
            }
            return;
        }
        dry = 0;
        final LivingEntity prey = getTarget();
        final boolean seen = prey != null && prey.isAlive() && prey.isInWater() | wet(prey.position()) && distanceToSqr(prey) < SEES * SEES && hasLineOfSight(prey);
        final Vec3 here = position().add(0, getBbHeight() / 2, 0), aim = seen ? prey.position().add(0, prey.getBbHeight() * 0.55, 0).subtract(here) : way;
        switch (action()) {
            case AIM -> {
                setDeltaMovement(getDeltaMovement().scale(0.7));
                if (since < AIM_TICKS - LOCKED && seen) {
                    way = aim.normalize();
                }
                face(way);
                if (since % 2 == 0 && level() instanceof ServerLevel server) {
                    // the trajectory shows: a line of bubbles
                    for (double d = 1.2; d < 14; d += 1.2) {
                        final Vec3 at = here.add(way.scale(d));
                        if (!wet(at)) {
                            break;
                        }
                        server.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
                    }
                }
                if (since >= AIM_TICKS) {
                    act(CHARGE);
                    playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7f, 1.5f);
                } else if (!seen && since < AIM_TICKS - LOCKED && prey == null) {
                    act(SWIM);
                }
            }
            case CHARGE -> {
                setDeltaMovement(way.scale(SPEED));
                face(way);
                for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35),
                        e -> e != this && !(e instanceof RiftMonster) && canAttack(e))) {
                    if (doHurtTarget(hit)) {
                        hit.push(way.x * 0.8, 0.15, way.z * 0.8);
                        rest = 50;
                        act(SWIM);
                        return;
                    }
                }
                if ((horizontalCollision || verticalCollision) && since > 1) {
                    setDeltaMovement(Vec3.ZERO);
                    act(STUCK);
                    playSound(SoundEvents.TRIDENT_HIT_GROUND, 1f, 0.9f);
                } else if (since > CHARGE_TICKS || !wet(here.add(way.scale(0.8)))) {
                    rest = 50;
                    act(SWIM);
                }
            }
            case STUCK -> {
                setDeltaMovement(Vec3.ZERO);
                face(way);
                if (since > STUCK_TICKS) {
                    rest = 40;
                    setDeltaMovement(way.scale(-0.3));
                    act(SWIM);
                }
            }
            default -> {
                rest--;
                if (seen && rest <= 0 && aim.length() < FROM + 2 && alone(prey)) {
                    way = aim.normalize();
                    act(AIM);
                    playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 0.8f, 1.5f);
                    return;
                }
                Vec3 to = null;
                if (seen) {
                    // it circles its prey, at run-up distance
                    final Vec3 off = here.subtract(prey.position().add(0, prey.getBbHeight() * 0.55, 0));
                    final double turn = (getId() % 2 == 0 ? 1 : -1) * 0.5, c = Math.cos(turn), s = Math.sin(turn);
                    to = prey.position().add(new Vec3(off.x * c - off.z * s, 0, off.x * s + off.z * c).normalize().scale(FROM * 0.75)).add(0, 1, 0);
                } else {
                    if (goal == null || goal.distanceToSqr(here) < 1.5 || since % 100 == 0 || horizontalCollision) {
                        goal = here.add((random.nextDouble() - 0.5) * 14, (random.nextDouble() - 0.5) * 5, (random.nextDouble() - 0.5) * 14);
                    }
                    to = goal;
                }
                final Vec3 push = to.subtract(here).normalize().scale(seen ? 0.035 : 0.014);
                Vec3 speed = getDeltaMovement().add(push);
                if (!wet(here.add(speed.normalize().scale(1.2)))) {
                    speed = new Vec3(speed.x, Math.min(speed.y, -0.02), speed.z);
                    goal = null;
                }
                setDeltaMovement(speed);
                if (speed.lengthSqr() > 1e-4) {
                    face(speed);
                }
            }
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (!swims()) {
            super.travel(input);
            return;
        }
        if (isControlledByLocalInstance() || isEffectiveAi()) {
            move(MoverType.SELF, getDeltaMovement());
            if (action() == SWIM) {
                setDeltaMovement(getDeltaMovement().scale(0.9));
            }
        }
    }

    /** Stuck in a wall, it takes twice as much damage. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, action() == STUCK ? amount * 2 : amount);
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (action() != STUCK) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public boolean isPushedByFluid(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
    }
}
