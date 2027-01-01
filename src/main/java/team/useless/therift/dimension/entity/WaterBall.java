package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.ParticleContent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Water ball of the jars: the circle where it falls is marked throughout the flight. */
public final class WaterBall extends ThrowableItemProjectile {
    static final int FLIGHT = 22;
    static final double RADIUS = 1.8;
    private static final double GRAVITY = 0.05, DRAG = 0.99;

    private float damage = 3;

    public WaterBall(EntityType<? extends WaterBall> type, Level level) {
        super(type, level);
    }

    static void spit(LivingEntity owner, Vec3 from, Vec3 goal, float damage) {
        final WaterBall ball = new WaterBall(ReefCreatures.WATER_BALL.get(), owner.level());
        ball.setOwner(owner);
        ball.setPos(from);
        ball.damage = damage;
        double reach = 0, drop = 0, speed = 1, fall = 0;
        for (int i = 0; i < FLIGHT; i++) {
            reach += speed;
            drop += fall;
            speed *= DRAG;
            fall = fall * DRAG + GRAVITY;
        }
        ball.setDeltaMovement((goal.x - from.x) / reach, (goal.y - from.y + drop) / reach, (goal.z - from.z) / reach);
        owner.level().addFreshEntity(ball);
        if (owner.level() instanceof ServerLevel server) {
            new Telegraph(server, owner, goal, 64).circle(goal, RADIUS, FLIGHT);
        }
    }

    @Override
    protected Item getDefaultItem() {
        return net.minecraft.world.item.Items.BLUE_STAINED_GLASS;
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (tickCount > FLIGHT * 3) {
                discard();
            }
            server.sendParticles(ParticleContent.RIFT_DROP.get(), getX(), getY() + 0.2, getZ(), 4, 0.2, 0.2, 0.2, 0);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof RiftMonster);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        final Vec3 at = hit.getLocation();
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS, 2, RADIUS),
                e -> e.isAlive() && !(e instanceof RiftMonster) && Math.hypot(e.getX() - at.x, e.getZ() - at.z) <= RADIUS)) {
            if (victim.hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), damage)) {
                final Vec3 away = new Vec3(victim.getX() - at.x, 0, victim.getZ() - at.z).normalize().scale(0.5);
                victim.setDeltaMovement(away.x, 0.35, away.z);
                victim.hurtMarked = true;
            }
        }
        server.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y + 0.2, at.z, 60, 0.8, 0.2, 0.8, 0.3);
        server.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 6, 0.5, 0.1, 0.5, 0.05);
        playSound(SoundEvents.GENERIC_SPLASH, 0.8f, 1.2f);
        discard();
    }
}
