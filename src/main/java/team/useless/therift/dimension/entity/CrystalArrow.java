package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.ItemContent;
import javax.annotation.Nullable;
import net.minecraft.core.Position;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Crystal arrow: the damage of Minecraft's, a fall twice as slow and a glowing trail. */
public class CrystalArrow extends AbstractArrow {
    private static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(0.63f, 0.94f, 0.98f), 0.7f);

    public CrystalArrow(EntityType<? extends CrystalArrow> type, Level level) {
        super(type, level);
    }

    public CrystalArrow(Level level, LivingEntity shooter, ItemStack ammo, @Nullable ItemStack weapon) {
        super(RiftCreatures.CRYSTAL_ARROW.get(), shooter, level, ammo, weapon);
    }

    public CrystalArrow(Level level, Position at, ItemStack ammo) {
        super(RiftCreatures.CRYSTAL_ARROW.get(), at.x(), at.y(), at.z(), level, ammo, null);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ItemContent.CRYSTAL_ARROW.get());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.025;
    }

    @Override
    public void tick() {
        final Vec3 from = position();
        super.tick();
        if (level().isClientSide && !inGround) {
            final Vec3 step = position().subtract(from);
            for (int i = 0; i < 3; i++) {
                final Vec3 at = from.add(step.scale(i / 3.0));
                level().addParticle(TRAIL, at.x, at.y, at.z, 0, 0, 0);
            }
        }
    }
}
