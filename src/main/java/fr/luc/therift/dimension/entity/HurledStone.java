package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.dungeon.ForestArena;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
 * Rocher lance en cloche par le Gardien sylvestre : le cercle ou il va tomber est marque au sol pendant tout le vol, puis il eclate
 * et blesse a {@link #RADIUS} blocs. Un pilier l'arrete.
 */
public final class HurledStone extends ThrowableItemProjectile {
    /** Duree du vol, en ticks : le temps de sortir du cercle. */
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
        // chute et frottement de Minecraft, additionnes sur la duree du vol
        double reach = 0, drop = 0, speed = 1, fall = 0;
        for (int i = 0; i < FLIGHT; i++) {
            reach += speed;
            drop += fall;
            speed *= DRAG;
            fall = fall * DRAG + GRAVITY;
        }
        stone.setDeltaMovement((goal.x - from.x) / reach, (goal.y - from.y + drop) / reach, (goal.z - from.z) / reach);
        owner.level().addFreshEntity(stone);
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
            if (tickCount % 4 == 1) {
                SylvanGuardian.ring(server, goal, RADIUS);
            }
            if (tickCount > FLIGHT * 3) {
                discard();
            }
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
                e -> e.isAlive() && !(e instanceof RiftMonster) && Math.hypot(e.getX() - at.x, e.getZ() - at.z) <= RADIUS)) {
            if (victim.hurt(damageSources().mobProjectile(this, owner), damage)) {
                final Vec3 away = new Vec3(victim.getX() - at.x, 0, victim.getZ() - at.z).normalize().scale(0.6);
                victim.setDeltaMovement(away.x, 0.4, away.z);
                victim.hurtMarked = true;
            }
        }
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ForestArena.rubble()), at.x, at.y + 0.3, at.z, 80, 1.4, 0.4, 1.4, 0.15);
        playSound(SoundContent.GUARDIAN_SLAM.get(), 1.2f, 1.4f);
        discard();
    }
}
