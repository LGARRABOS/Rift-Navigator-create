package team.useless.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Spawning on the ground, ash layers included. Minecraft refuses a layer more than one level thick: the petrified forest, covered in
 * dunes, would have emptied. The creature spawns in the cell above the layer and settles on it.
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
