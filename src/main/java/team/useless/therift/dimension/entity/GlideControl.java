package team.useless.therift.dimension.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/**
 * Flight without gravity: the creature turns towards its goal and moves along its heading, without turning round on the
 * spot.
 */
final class GlideControl extends MoveControl {
    private final float turn;
    private final double inertia;

    /**
     * @param turn    degrees of turn per tick
     * @param inertia share of the new speed taken each tick (small: heavy)
     */
    GlideControl(Mob mob, float turn, double inertia) {
        super(mob);
        this.turn = turn;
        this.inertia = inertia;
    }

    void stop() {
        operation = Operation.WAIT;
    }

    @Override
    public void tick() {
        if (mob.isVehicle()) {
            stop();
            return;
        }
        if (Flight.thrownBack(mob)) {
            return;
        }
        if (operation != Operation.MOVE_TO) {
            mob.setDeltaMovement(mob.getDeltaMovement().scale(0.9));
            mob.setXRot(mob.getXRot() * 0.9f);
            return;
        }
        final Vec3 to = new Vec3(wantedX - mob.getX(), wantedY - mob.getY(), wantedZ - mob.getZ());
        final double distance = to.length();
        if (distance < Math.max(0.6, mob.getBbWidth() * 0.6) || mob.horizontalCollision && !mob.noPhysics) {
            stop();
            return;
        }
        final double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        if (flat > 0.3) {
            final float wanted = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f;
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), wanted, turn));
            mob.yBodyRot = mob.getYRot();
            mob.yHeadRot = mob.getYRot();
        }
        mob.setXRot(Mth.approach(mob.getXRot(), (float) -(Mth.atan2(to.y, Math.max(flat, 1)) * Mth.RAD_TO_DEG), 3f));
        // slows down near the goal, and when the goal is to the side (otherwise it circles around it forever)
        final Vec3 heading = Vec3.directionFromRotation(0, mob.getYRot());
        final double facing = flat < 0.3 ? 0 : Mth.clamp((heading.x * to.x + heading.z * to.z) / flat, 0.15, 1);
        final double speed = speedModifier * mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED);
        final double flatSpeed = Math.min(speed, distance * 0.2) * facing;
        final double rise = Mth.clamp(to.y / Math.max(distance, 1e-3), -0.7, 0.7) * Math.min(speed, distance * 0.2);
        mob.setDeltaMovement(mob.getDeltaMovement().lerp(new Vec3(heading.x * flatSpeed, rise, heading.z * flatSpeed), inertia));
    }
}
