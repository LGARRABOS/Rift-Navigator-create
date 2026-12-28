package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Apparition au sol, couches de cendre comprises. Minecraft refuse une couche de plus d'une epaisseur : la foret petrifiee, couverte de
 * dunes, se serait videe. La creature apparait dans la case au-dessus de la couche et s'y pose.
 */
final class AshGround implements SpawnPlacementType {
    static final AshGround INSTANCE = new AshGround();

    private AshGround() {
    }

    private static boolean deep(BlockState state) {
        return state.getBlock() instanceof SnowLayerBlock && state.getValue(SnowLayerBlock.LAYERS) > 1;
    }

    @Override
    public boolean isSpawnPositionOk(LevelReader level, BlockPos pos, EntityType<?> type) {
        if (type == null || !level.getWorldBorder().isWithinBounds(pos) || !deep(level.getBlockState(pos.below()))) {
            return SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type);
        }
        final BlockPos above = pos.above();
        final BlockState feet = level.getBlockState(pos), head = level.getBlockState(above);
        return NaturalSpawner.isValidEmptySpawnBlock(level, pos, feet, feet.getFluidState(), type)
                && NaturalSpawner.isValidEmptySpawnBlock(level, above, head, head.getFluidState(), type);
    }

    @Override
    public BlockPos adjustSpawnPosition(LevelReader level, BlockPos pos) {
        return deep(level.getBlockState(pos)) ? pos.above() : SpawnPlacementTypes.ON_GROUND.adjustSpawnPosition(level, pos);
    }
}
