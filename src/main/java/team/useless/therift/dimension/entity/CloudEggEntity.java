package team.useless.therift.dimension.entity;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Thrown cloud bird egg: sometimes hatches (one time in eight), like the chicken's. */
public class CloudEggEntity extends ThrowableItemProjectile {

    public CloudEggEntity(EntityType<? extends CloudEggEntity> type, Level level) {
        super(type, level);
    }

    CloudEggEntity(Level level, LivingEntity shooter) {
        super(RiftCreatures.CLOUD_EGG_ENTITY.get(), shooter, level);
    }

    CloudEggEntity(Level level, double x, double y, double z) {
        super(RiftCreatures.CLOUD_EGG_ENTITY.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return RiftCreatures.CLOUD_EGG.get();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            for (int i = 0; i < 8; i++) {
                level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                        (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        result.getEntity().hurt(damageSources().thrown(this, getOwner()), 0f);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) {
            return;
        }
        if (random.nextInt(8) == 0) {
            final CloudBird chick = RiftCreatures.CLOUD_BIRD.get().create(level());
            if (chick != null) {
                chick.setAge(-24000);
                chick.moveTo(getX(), getY(), getZ(), getYRot(), 0f);
                if (chick.fudgePositionAfterSizeChange(EntityDimensions.fixed(0f, 0f))) {
                    level().addFreshEntity(chick);
                }
            }
        }
        level().broadcastEntityEvent(this, (byte) 3);
        discard();
    }
}
