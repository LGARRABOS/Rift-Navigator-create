package team.useless.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Shared helpers for the flying and walking creatures of The Rift: find the ground, do not end up in the void. */
public final class Flight {
    /** No ground under this point, within the depth searched. */
    public static final int NONE = Integer.MIN_VALUE;

    private Flight() {
    }

    /**
     * Height of the top of the first solid block (or of the water) under the point, over {@code depth} blocks; {@link
     * #NONE} otherwise.
     */
    public static int floor(Level level, double x, double y, double z, int depth) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        // a chunk merely requested would count as present, and reading it would freeze the server until it is generated
        if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            return NONE;
        }
        final int bottom = Math.max(level.getMinBuildHeight(), pos.getY() - depth);
        for (int by = pos.getY(); by >= bottom; by--) {
            pos.setY(by);
            final var state = level.getBlockState(pos);
            if (!state.isAir() && (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty())) {
                return by + 1;
            }
        }
        return NONE;
    }

    /**
     * Knockback of flyers: right after a hit, the momentum received carries them away (it fades as in air) and they no
     * longer steer; otherwise their flight would cancel it at once.
     */
    static boolean thrownBack(Mob mob) {
        if (mob.hurtTime <= 2) {
            return false;
        }
        mob.setDeltaMovement(mob.getDeltaMovement().scale(0.88));
        return true;
    }

    /** Clear path, in a straight line, to this point? */
    public static boolean clear(Mob mob, Vec3 to) {
        final Vec3 from = mob.position().add(0, mob.getBbHeight() / 2, 0);
        return mob.level().clip(new ClipContext(from, to.add(0, mob.getBbHeight() / 2, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, mob)).getType() == HitResult.Type.MISS;
    }

    /**
     * Random flight goal: at most {@code range} blocks away, between {@code low} and {@code high} blocks above a
     * ground.
     * @param around centre of the draws (the swarm stays grouped around it)
     */
    @Nullable
    public static Vec3 pick(Mob mob, Vec3 around, double range, double low, double high) {
        for (int i = 0; i < 12; i++) {
            final double angle = mob.getRandom().nextDouble() * Math.PI * 2;
            final double d = range * (0.3 + 0.7 * mob.getRandom().nextDouble());
            final double x = around.x + Math.cos(angle) * d;
            final double z = around.z + Math.sin(angle) * d;
            final int floor = floor(mob.level(), x, mob.getY() + 12, z, 48);
            if (floor == NONE) {
                continue;
            }
            final double y = floor + low + (high - low) * mob.getRandom().nextDouble();
            final Vec3 to = new Vec3(x, Math.min(y, mob.level().getMaxBuildHeight() - 8), z);
            if (mob.level().getBlockState(BlockPos.containing(to)).isAir() && clear(mob, to)) {
                return to;
            }
        }
        return null;
    }

    /**
     * Edge guard for walkers: at the edge of a void more than {@code drop} blocks deep, movement is stopped, unless a
     * hit has just pushed the creature (a player can always knock it off).
     */
    static Vec3 holdEdge(Mob mob, Vec3 motion, int drop) {
        if (mob.level().isClientSide || !mob.onGround() || mob.hurtTime > 0 || motion.y > 0.05
                || motion.x == 0 && motion.z == 0) {
            return motion;
        }
        final double x = holds(mob, motion.x, 0, drop) ? motion.x : 0;
        final double z = holds(mob, x, motion.z, drop) ? motion.z : 0;
        return x == motion.x && z == motion.z ? motion : new Vec3(x, motion.y, z);
    }

    private static boolean holds(Mob mob, double dx, double dz, int drop) {
        // the centre must keep ground beneath it; half the body may overhang
        final double x = mob.getX() + dx * 2, z = mob.getZ() + dz * 2;
        return floor(mob.level(), x, mob.getY() + 0.2, z, drop + 1) != NONE
                || floor(mob.level(), mob.getX(), mob.getY() + 0.2, mob.getZ(), drop + 1) == NONE;
    }
}
