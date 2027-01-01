package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.dungeon.ForestArena;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Rock lobbed by the Sylvan Guardian: the circle where it will fall is marked on the ground throughout its flight, then it shatters
 * and hurts within {@link #RADIUS} blocks. A pillar stops it.
 */
public final class HurledStone extends ThrowableItemProjectile {
    /** Flight time, in ticks: time to leave the circle. */
    static final int FLIGHT = 28;
    static final double RADIUS = 3.2;
    private static final double GRAVITY = 0.05, DRAG = 0.99;

    private float damage;
    private Vec3 goal = Vec3.ZERO;

    public HurledStone(EntityType<? extends HurledStone> type, Level level) {
        super(type, level);
    }

    static void hurl(SylvanGuardian owner, Vec3 from, Vec3 goal, float damage) {
        final HurledStone stone = new HurledStone(RiftCreatures.HURLED_STONE.get(), owner.level());
        stone.setOwner(owner);
        stone.setPos(from);
        stone.damage = damage;
        stone.goal = goal;
        // Minecraft's fall and friction, summed over the flight time
        double reach = 0, drop = 0, speed = 1, fall = 0;
        for (int i = 0; i < FLIGHT; i++) {
            reach += speed;
            drop += fall;
            speed *= DRAG;
            fall = fall * DRAG + GRAVITY;
        }
        stone.setDeltaMovement((goal.x - from.x) / reach, (goal.y - from.y + drop) / reach, (goal.z - from.z) / reach);
        owner.level().addFreshEntity(stone);
        if (owner.level() instanceof ServerLevel server) {
            new Telegraph(server, owner, goal, 64).circle(goal, RADIUS, FLIGHT);
        }
    }

    @Override
    protected Item getDefaultItem() {
        return ForestArena.rubble().getBlock().asItem();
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
            server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), getX(), getY() + 0.4, getZ(), 1, 0.3, 0.3, 0.3, 0.01);
            server.sendParticles(ParticleContent.BARK_CHIP.get(), getX(), getY() + 0.4, getZ(), 1, 0.4, 0.4, 0.4, 0.05);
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
        final LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS, 2.5, RADIUS),
                e -> e.isAlive() && (!(e instanceof RiftMonster) || BossBlow.isMinion(e)) && Math.hypot(e.getX() - at.x, e.getZ() - at.z) <= RADIUS)) {
            if (BossBlow.hurt(victim, damageSources().mobProjectile(this, owner), damage)) {
                final Vec3 away = new Vec3(victim.getX() - at.x, 0, victim.getZ() - at.z).normalize().scale(0.6);
                victim.setDeltaMovement(away.x, 0.4, away.z);
                victim.hurtMarked = true;
            }
        }
        for (int i = 0; i < 24; i++) {
            final double a = i * Math.PI / 12;
            server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.x + Math.cos(a), at.y + 0.3, at.z + Math.sin(a), 0, Math.cos(a), 0.25, Math.sin(a), 0.16);
        }
        server.sendParticles(ParticleContent.BARK_CHIP.get(), at.x, at.y + 0.4, at.z, 40, 0.8, 0.3, 0.8, 0.35);
        server.sendParticles(ParticleContent.shard(owner instanceof SylvanGuardian guardian && guardian.awakened()), at.x, at.y + 0.4, at.z, 24, 0.6, 0.3, 0.6, 0.4);
        playSound(SoundContent.GUARDIAN_SLAM.get(), 1.2f, 1.4f);
        discard();
    }
}
