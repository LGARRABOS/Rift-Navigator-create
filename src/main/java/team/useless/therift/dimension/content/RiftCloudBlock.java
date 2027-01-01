package team.useless.therift.dimension.content;

import team.useless.therift.dimension.travel.RiftGrappleHook;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rift cloud: translucent; solid only for what arrives from above (you pass through it going up), you bounce on it as soon as you fall from higher than a jump,
 * without fall damage. The grapple's hook sticks into it from every side. Crouching, you land without bouncing.
 */
public class RiftCloudBlock extends HalfTransparentBlock {
    /**
     * Falling speed, in blocks per tick, below which you land (walking, jumping on the spot), and from which you bounce back as high as the fall allows. The
     * slime block returns even the momentum of a step: you were never settled on it, and every other jump failed to go off (the team, 28 December 2026).
     */
    private static final double SETTLE = 0.5, FULL = 0.7;

    public RiftCloudBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() != null
                && (entityContext.getEntity() instanceof RiftGrappleHook || context.isAbove(Shapes.block(), pos, true))) {
            return Shapes.block();
        }
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.causeFallDamage(fallDistance, 0.0f, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        final Vec3 motion = entity.getDeltaMovement();
        if (entity.isSuppressingBounce() || motion.y > -SETTLE) {
            super.updateEntityAfterFallOn(level, entity);
        } else {
            final double soft = Math.min(1, (-motion.y - SETTLE) / (FULL - SETTLE));
            final double factor = (entity instanceof LivingEntity ? 1.0 : 0.8) * (0.75 + 0.25 * soft);
            entity.setDeltaMovement(motion.x, -motion.y * factor, motion.z);
            // jump key held: still "on ground", the player would jump on the next tick, and that small jump would
            // replace the bounce
            entity.setOnGround(false);
        }
    }
}
