package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.ItemContent;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
        super.tick();
        if (!level().isClientSide && tickCount > 60) {
            discard();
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
            for (int i = 0; i < 6; i++) {
                level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                        (random.nextDouble() - 0.5) * 0.2, random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.2);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }
}
