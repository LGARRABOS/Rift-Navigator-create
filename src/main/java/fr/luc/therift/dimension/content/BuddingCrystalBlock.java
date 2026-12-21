package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

/**
 * Cristal bourgeonnant des champs de cristaux : comme l'amethyste bourgeonnante, fait pousser au hasard une grappe de
 * cristal magenta sur une de ses faces libres (une seule taille de grappe).
 */
public class BuddingCrystalBlock extends Block {
    public static final MapCodec<BuddingCrystalBlock> CODEC = simpleCodec(p -> new BuddingCrystalBlock(p, null));
    private static final Direction[] DIRECTIONS = Direction.values();

    private final Supplier<? extends AmethystClusterBlock> cluster;

    public BuddingCrystalBlock(Properties properties, Supplier<? extends AmethystClusterBlock> cluster) {
        super(properties);
        this.cluster = cluster;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) {
            return;
        }
        Direction direction = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
        BlockPos target = pos.relative(direction);
        BlockState there = level.getBlockState(target);
        boolean water = there.is(net.minecraft.world.level.block.Blocks.WATER) && there.getFluidState().getAmount() == 8;
        if (there.isAir() || water) {
            level.setBlockAndUpdate(target, cluster.get().defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, direction)
                    .setValue(BlockStateProperties.WATERLOGGED, there.getFluidState().getType() == Fluids.WATER));
        }
    }
}
