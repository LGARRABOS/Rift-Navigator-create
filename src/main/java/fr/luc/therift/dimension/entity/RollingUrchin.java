package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Oursin roulant : il roule vers sa proie, gonfle, tire ses piquants tout autour de lui, puis reste nu et fuit le temps qu'ils repoussent. */
public final class RollingUrchin extends RiftMonster {
    public static final int ROLL = 0, SWELL = 1, FIRE = 2, BARE = 3;
    private static final int SWELL_TICKS = 22, FIRE_TICKS = 8, BARE_TICKS = 90, SPIKES = 14;
    private static final double SEES = 20, NEAR = 5;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(RollingUrchin.class, EntityDataSerializers.INT);

    private int since, rest, touched;
    /** Client : debut du geste en cours. */
    private int began;

    public RollingUrchin(EntityType<? extends RollingUrchin> type, Level level) {
        super(type, level, new Voice(null, SoundEvents.PUFFER_FISH_HURT, SoundEvents.PUFFER_FISH_DEATH, 0.9f));
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        walkerGoals();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, ROLL);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            began = tickCount;
        }
    }

    public int action() {
        return entityData.get(ACTION);
    }

    public float since(float partial) {
        return tickCount - began + partial;
    }

    private void act(int action) {
        entityData.set(ACTION, action);
        since = 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        since++;
        rest--;
        touched--;
        final LivingEntity prey = getTarget();
        final boolean seen = prey != null && prey.isAlive() && distanceToSqr(prey) < SEES * SEES;
        switch (action()) {
            case SWELL -> {
                getNavigation().stop();
                if (since >= SWELL_TICKS) {
                    act(FIRE);
                    playSound(SoundEvents.PUFFER_FISH_STING, 1.4f, 0.6f);
                    playSound(SoundEvents.CROSSBOW_SHOOT, 1f, 0.7f);
                    final float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
                    for (int ring = 0; ring < 2; ring++) {
                        for (int i = 0; i < SPIKES; i++) {
                            final double turn = (i + ring * 0.5) * 2 * Math.PI / SPIKES;
                            final CrystalSpike spike = new CrystalSpike(level(), this, damage);
                            spike.setPos(getX() + Math.cos(turn) * 0.5, getY() + 0.5 + ring * 0.25, getZ() + Math.sin(turn) * 0.5);
                            spike.shoot(Math.cos(turn), ring * 0.35, Math.sin(turn), 0.75f, 0);
                            level().addFreshEntity(spike);
                        }
                    }
                }
            }
            case FIRE -> {
                if (since >= FIRE_TICKS) {
                    act(BARE);
                }
            }
            case BARE -> {
                if (seen && since % 10 == 0) {
                    // il recule, sans jamais filer plus vite qu'un joueur qui marche
                    final var away = position().subtract(prey.position()).normalize().scale(6).add(position());
                    getNavigation().moveTo(away.x, away.y, away.z, 0.8);
                }
                if (since >= BARE_TICKS) {
                    rest = 30;
                    act(ROLL);
                    playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 0.8f, 1.4f);
                }
            }
            default -> {
                if (!seen) {
                    return;
                }
                if (rest <= 0 && distanceToSqr(prey) < NEAR * NEAR && hasLineOfSight(prey)) {
                    act(SWELL);
                    playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.2f, 0.7f);
                    if (level() instanceof ServerLevel server) {
                        new Telegraph(server, this, position(), 32).circle(position(), NEAR + 1, SWELL_TICKS);
                    }
                    return;
                }
                if (since % 8 == 0) {
                    getNavigation().moveTo(prey, 1.25);
                }
                if (touched <= 0 && getBoundingBox().inflate(0.25).intersects(prey.getBoundingBox()) && doHurtTarget(prey)) {
                    touched = 20;
                }
            }
        }
    }

    /** Sans ses piquants, il encaisse deux fois plus. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, action() == BARE ? amount * 2 : amount);
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CANDLE_STEP, 0.4f, 0.7f);
    }
}
