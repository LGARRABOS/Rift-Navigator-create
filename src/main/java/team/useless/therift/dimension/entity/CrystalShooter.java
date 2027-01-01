package team.useless.therift.dimension.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Crystal shooter: floats at a distance, opens and draws a line to its target, then fires three shards along that line. It
 * freezes briefly before firing: it can be dodged.
 */
public class CrystalShooter extends FloatingMonster {
    public static final int AIM_TICKS = 32;
    /** Last aiming ticks, when the line no longer follows the target. */
    private static final int LOCKED = 10;
    private static final int RELOAD = 50;
    private static final double RANGE = 20;
    private static final EntityDataAccessor<Integer> AIM = SynchedEntityData.defineId(CrystalShooter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> AT = SynchedEntityData.defineId(CrystalShooter.class, EntityDataSerializers.VECTOR3);

    private int reload = RELOAD;

    public CrystalShooter(EntityType<? extends CrystalShooter> type, Level level) {
        super(type, level, new Voice(SoundEvents.SHULKER_AMBIENT, SoundEvents.SHULKER_HURT, SoundEvents.SHULKER_DEATH, 1.3f), 0.08);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AIM, 0);
        builder.define(AT, new Vector3f());
    }

    /** Ticks before the shot, 0 when not aiming. */
    public int aim() {
        return entityData.get(AIM);
    }

    public Vec3 muzzle() {
        return position().add(0, 1.1, 0);
    }

    @Override
    protected void customServerAiStep() {
        if (getTarget() == null && aim() > 0) {
            entityData.set(AIM, 0);
        }
        super.customServerAiStep();
    }

    @Override
    protected void fight(LivingEntity target) {
        final boolean sees = getSensing().hasLineOfSight(target);
        if (aim() > 0) {
            goal = null;
            final int left = aim() - 1;
            if (left >= LOCKED) {
                if (!sees) {
                    entityData.set(AIM, 0);
                    reload = 20;
                    return;
                }
                entityData.set(AT, target.position().add(0, target.getBbHeight() * 0.6, 0).toVector3f());
            }
            entityData.set(AIM, left);
            if (left == 0) {
                shoot(new Vec3(entityData.get(AT)));
                reload = RELOAD;
            }
            return;
        }
        pace = getAttributeValue(Attributes.FLYING_SPEED);
        goal = beside(target, sees ? 10 : 4, 2.5);
        if (--reload <= 0 && sees && distanceToSqr(target) < RANGE * RANGE) {
            entityData.set(AT, target.getEyePosition().toVector3f());
            entityData.set(AIM, AIM_TICKS);
            playSound(SoundEvents.SHULKER_OPEN, 1.2f, 1.5f);
        }
    }

    private void shoot(Vec3 at) {
        final Vec3 way = at.subtract(muzzle()).normalize();
        for (int i = 0; i < 3; i++) {
            final CrystalSpike spike = new CrystalSpike(level(), this, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            spike.setPos(muzzle());
            spike.shoot(way.x, way.y, way.z, 1.1f + i * 0.12f, i * 1.5f);
            level().addFreshEntity(spike);
        }
        playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5f, 1.4f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && aim() > 0) {
            final Vec3 from = muzzle(), to = new Vec3(entityData.get(AT));
            final Vec3 way = to.subtract(from);
            final float heat = 1f - aim() / (float) AIM_TICKS;
            final var dust = new DustParticleOptions(new Vector3f(1f, 0.35f + 0.6f * heat, 0.9f), 0.5f + heat * 0.5f);
            for (double d = random.nextDouble() * 0.6; d < way.length() + 1; d += 0.6) {
                final Vec3 p = from.add(way.normalize().scale(d));
                level().addAlwaysVisibleParticle(dust, true, p.x, p.y, p.z, 0, 0, 0);
            }
        }
    }
}
