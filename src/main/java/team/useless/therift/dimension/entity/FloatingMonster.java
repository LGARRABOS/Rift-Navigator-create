package team.useless.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Floating hostiles: without gravity, they go in a straight line to a point and pass over walls. */
abstract class FloatingMonster extends RiftMonster {
    private final double inertia;
    @Nullable
    protected Vec3 goal;
    protected double pace;

    protected FloatingMonster(EntityType<? extends FloatingMonster> type, Level level, Voice voice, double inertia) {
        super(type, level, voice);
        this.inertia = inertia;
        setNoGravity(true);
    }

    @Override
    public boolean flyTo(Vec3 to) {
        goal = to;
        pace = 0.3;
        return true;
    }

    /** Chooses {@link #goal} and {@link #pace} during a fight. */
    protected abstract void fight(LivingEntity target);

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        final LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            fight(target);
        } else if (goal == null) {
            if (random.nextInt(60) == 0) {
                goal = Flight.pick(this, position(), 12, 1.5, 4);
                pace = getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED) * 0.4;
            }
        } else if (goal.distanceToSqr(position()) < 1 || horizontalCollision) {
            goal = null;
        }
        if (Flight.thrownBack(this)) {
            return;
        }
        Vec3 wanted = Vec3.ZERO;
        if (goal != null) {
            final Vec3 to = goal.subtract(position());
            wanted = to.normalize().scale(Math.min(pace, to.length() * 0.2));
            if (horizontalCollision) {
                wanted = wanted.add(0, 0.15, 0);
            }
        }
        setDeltaMovement(getDeltaMovement().lerp(wanted, inertia));
        final Vec3 facing = target != null ? target.position().subtract(position()) : getDeltaMovement();
        if (facing.horizontalDistanceSqr() > 1e-3) {
            final float yaw = (float) (Mth.atan2(facing.z, facing.x) * Mth.RAD_TO_DEG) - 90f;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 12f));
            yBodyRot = yHeadRot = getYRot();
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
        }
        calculateEntityAnimation(true);
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    protected boolean touches(LivingEntity target, double reach) {
        return getBoundingBox().inflate(reach).intersects(target.getBoundingBox());
    }

    /** At this horizontal distance from the target, on the creature's side. */
    protected Vec3 beside(LivingEntity target, double distance, double height) {
        Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : away.normalize();
        return target.position().add(away.x * distance, height, away.z * distance);
    }

    static boolean groundUnder(LivingEntity entity, int depth) {
        final BlockPos pos = entity.blockPosition();
        return Flight.floor(entity.level(), pos.getX(), entity.getY(), pos.getZ(), depth) != Flight.NONE;
    }
}
