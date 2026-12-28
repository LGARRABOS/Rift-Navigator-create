package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.ParticleContent;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Eclat tire par le tireur de cristal : file tout droit, ignore les autres hostiles, disparait au bout de 3 s. */
public class CrystalSpike extends ThrowableItemProjectile {
    private float damage = 4;
    private final java.util.Set<Integer> pierced = new java.util.HashSet<>();

    public CrystalSpike(EntityType<? extends CrystalSpike> type, Level level) {
        super(type, level);
    }

    CrystalSpike(Level level, LivingEntity owner, float damage) {
        super(RiftCreatures.CRYSTAL_SPIKE.get(), owner, level);
        this.damage = damage;
    }

    @Override
    protected Item getDefaultItem() {
        return ItemContent.CRYSTAL_SHARD.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public void tick() {
        // ceux d'un boss traversent les petits monstres en les blessant : aucun ne sert de bouclier a un joueur
        if (!level().isClientSide && getOwner() instanceof SylvanGuardian guardian) {
            for (net.minecraft.world.entity.Mob minion : BossBlow.minions(level(), getBoundingBox().expandTowards(getDeltaMovement()))) {
                if (pierced.add(minion.getId())) {
                    BossBlow.hurt(minion, damageSources().mobProjectile(this, guardian), damage);
                }
            }
        }
        super.tick();
        if (!level().isClientSide && tickCount > 60) {
            discard();
        }
        // ceux du gardien se voient de loin, dans la brume de l'arene
        if (level() instanceof ServerLevel server && getOwner() instanceof SylvanGuardian guardian) {
            server.sendParticles(ParticleContent.sap(guardian.awakened()), getX(), getY() + 0.1, getZ(), 2, 0.08, 0.08, 0.08, 0.005);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof RiftMonster);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        final LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
        hit.getEntity().hurt(damageSources().mobProjectile(this, owner), damage);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) {
            level().broadcastEntityEvent(this, (byte) 3);
            playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 0.8f, 1.5f);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            final ParticleOptions bit = getOwner() instanceof SylvanGuardian guardian ? ParticleContent.shard(guardian.awakened())
                    : new ItemParticleOption(ParticleTypes.ITEM, getItem());
            for (int i = 0; i < 6; i++) {
                level().addParticle(bit, getX(), getY(), getZ(),
                        (random.nextDouble() - 0.5) * 0.2, random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.2);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }
}
