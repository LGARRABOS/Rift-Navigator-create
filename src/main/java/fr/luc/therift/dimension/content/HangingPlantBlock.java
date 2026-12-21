package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.NetherVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bout d'une plante pendante de The Rift (racines pendantes des recifs, vrilles de l'abime) : pousse vers le bas comme
 * les lianes pleureuses. Le corps est {@link HangingPlantBodyBlock}.
 */
public class HangingPlantBlock extends GrowingPlantHeadBlock {
    public static final VoxelShape SHAPE = Block.box(4, 9, 4, 12, 16, 12);
    public static final MapCodec<HangingPlantBlock> CODEC = simpleCodec(p -> new HangingPlantBlock(p, null));

    private final Supplier<? extends Block> body;

    public HangingPlantBlock(Properties properties, Supplier<? extends Block> body) {
        super(properties, Direction.DOWN, SHAPE, false, 0.1);
        this.body = body;
    }

    @Override
    public MapCodec<? extends GrowingPlantHeadBlock> codec() {
        return CODEC;
    }

    @Override
    protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
        return NetherVines.getBlocksToGrowWhenBonemealed(random);
    }

    @Override
    protected boolean canGrowInto(BlockState state) {
        return NetherVines.isValidGrowthState(state);
    }

    @Override
    protected Block getBodyBlock() {
        return body.get();
    }
}
