package fr.luc.therift.dimension.content;

import fr.luc.therift.dimension.travel.RiftGrappleHook;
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
 * Nuage de faille : translucide ; solide seulement pour ce qui arrive par le dessus (on le traverse en montant), on y
 * rebondit des que l'on tombe de plus haut qu'un saut, sans degats de chute. Le crochet du grappin s'y plante de tous les cotes. Accroupi, on s'y pose sans rebondir.
 */
public class RiftCloudBlock extends HalfTransparentBlock {
    /**
     * Vitesse de chute, en blocs par tick, sous laquelle on se pose (marcher, sauter sur place), et a partir de laquelle on repart aussi haut que
     * la chute le permet. Le bloc de slime renvoie meme l'elan d'un pas : on n'y etait jamais pose, et un saut sur deux ne partait pas (Luc, 28 decembre 2026).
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
            // touche saut maintenue : encore "au sol", le joueur sauterait au tick suivant, et ce petit saut remplacerait le rebond
            entity.setOnGround(false);
        }
    }
}
