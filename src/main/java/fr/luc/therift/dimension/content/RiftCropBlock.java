package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Culture de The Rift : 4 stades (comme la betterave), seulement sur la terre de faille labouree ; les cultures vanilla
 * n'y poussent pas (elles exigent la terre labouree vanilla).
 */
public class RiftCropBlock extends CropBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final int MAX_AGE = 3;
    public static final MapCodec<RiftCropBlock> CODEC = simpleCodec(p -> new RiftCropBlock(p, () -> Items.AIR));
    private static final VoxelShape[] SHAPES = {box(0, 0, 0, 16, 2, 16), box(0, 0, 0, 16, 5, 16),
            box(0, 0, 0, 16, 10, 16), box(0, 0, 0, 16, 14, 16)};

    private final Supplier<? extends Item> seeds;

    public RiftCropBlock(Properties properties, Supplier<? extends Item> seeds) {
        super(properties);
        this.seeds = seeds;
    }

    @Override
    public MapCodec<? extends CropBlock> codec() {
        return CODEC;
    }

    @Override
    protected IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return MAX_AGE;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(FloraContent.RIFT_FARMLAND.get());
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return super.getBonemealAgeIncrease(level) / 3;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[getAge(state)];
    }
}
