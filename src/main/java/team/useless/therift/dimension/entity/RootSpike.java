package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Root of the Sylvan Guardian: the ground trembles for a second, then it pierces, hurts and holds for a second and a
 * half.
 */
public final class RootSpike extends Entity {
    public static final int WARN = 20, LIFE = 30, HOLD = 30;
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(RootSpike.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BLUE = SynchedEntityData.defineId(RootSpike.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private LivingEntity owner;
    private float damage;

    public RootSpike(EntityType<? extends RootSpike> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param delay ticks before the first tremor */
    static void grow(SylvanGuardian owner, double x, double y, double z, int delay, float damage) {
        final RootSpike spike = new RootSpike(RiftCreatures.ROOT_SPIKE.get(), owner.level());
        spike.owner = owner;
        spike.damage = damage;
        spike.entityData.set(DELAY, delay);
        spike.entityData.set(BLUE, owner.awakened());
        spike.moveTo(x, y, z, owner.getRandom().nextFloat() * 360, 0);
        owner.level().addFreshEntity(spike);
    }

    /** Root of the Reactivated Guardian. */
    public boolean isBlue() {
        return entityData.get(BLUE);
    }

    /** Ticks since the root broke through, negative before. */
    public float out(float partial) {
        return tickCount - entityData.get(DELAY) - WARN + partial;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DELAY, 0);
        builder.define(BLUE, false);
    }

    @Override
    public void tick() {
        super.tick();
        final int out = (int) out(0);
        if (level().isClientSide) {
            final BlockState ground = level().getBlockState(getOnPosLegacy());
            if (out < 0 && out >= -WARN && !ground.isAir()) {
                for (int i = 0; i < 3; i++) {
                    level().addParticle(ParticleContent.BARK_CHIP.get(), getX() + (random.nextDouble() - 0.5) * 1.2,
                            getY() + 0.1, getZ() + (random.nextDouble() - 0.5) * 1.2, 0, 0.2, 0);
                }
                // the mark on the ground is drawn with the root (GuardianClient)
                level().addParticle(ParticleContent.RIFT_DUST_PUFF.get(), getX() + (random.nextDouble() - 0.5), getY() + 0.2, getZ() + (random.nextDouble() - 0.5), 0, 0.02, 0);
            }
            return;
        }
        if (owner != null && !owner.isAlive() && out < 0 || out > LIFE) {
            discard();
        } else if (out == 0) {
            playSound(SoundContent.GUARDIAN_ROOTS.get(), 0.6f, 0.8f + random.nextFloat() * 0.3f);
        }
        if (out >= 0 && out < 4) {
            for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.2, 0, 0.2),
                    e -> e.isAlive() && (!(e instanceof RiftMonster) || BossBlow.isMinion(e)))) {
                if (BossBlow.hurt(victim, owner == null ? damageSources().magic() : damageSources().mobAttack(owner), damage)) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HOLD, 9, false, false, true), owner);
                }
            }
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
