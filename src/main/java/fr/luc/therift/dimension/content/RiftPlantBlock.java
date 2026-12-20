package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Petite plante de The Rift (herbe, bulbe de brume) : sur le sol de The Rift seulement. L'herbe se change en grande
 * herbe a la poudre d'os, comme l'herbe vanilla.
 */
public class RiftPlantBlock extends BushBlock implements BonemealableBlock {
    public static final VoxelShape GRASS_SHAPE = box(2, 0, 2, 14, 13, 14);
    public static final VoxelShape BULB_SHAPE = box(4, 0, 4, 12, 10, 12);
    public static final MapCodec<RiftPlantBlock> CODEC = simpleCodec(p -> new RiftPlantBlock(p, GRASS_SHAPE, true));

    private final VoxelShape shape;
    private final boolean grows;

    public RiftPlantBlock(Properties properties, VoxelShape shape, boolean grows) {
        super(properties);
        this.shape = shape;
        this.grows = grows;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(RiftSaplingBlock.RIFT_SOIL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return shape.move(offset.x, offset.y, offset.z);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return grows && level.getBlockState(pos.above()).isAir();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockState tall = FloraContent.TALL_RIFT_GRASS.get().defaultBlockState();
        if (tall.canSurvive(level, pos)) {
            DoublePlantBlock.placeAt(level, tall, pos, 2);
        }
    }
}
