package team.useless.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Body of a hanging plant of The Rift (see {@link HangingPlantBlock}). */
public class HangingPlantBodyBlock extends GrowingPlantBodyBlock {
    public static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);
    public static final MapCodec<HangingPlantBodyBlock> CODEC = simpleCodec(p -> new HangingPlantBodyBlock(p, null));

    private final Supplier<? extends GrowingPlantHeadBlock> head;

    public HangingPlantBodyBlock(Properties properties, Supplier<? extends GrowingPlantHeadBlock> head) {
        super(properties, Direction.DOWN, SHAPE, false);
        this.head = head;
    }

    @Override
    public MapCodec<? extends GrowingPlantBodyBlock> codec() {
        return CODEC;
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return head.get();
    }
}
