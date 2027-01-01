package team.useless.therift.dimension.invasion;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Bulb at the end of a growth ({@link Growths}): the light of a captured quarter, in the colour of whoever holds it.
 */
public class BulbBlock extends Block {
    public static final MapCodec<BulbBlock> CODEC = simpleCodec(BulbBlock::new);

    public BulbBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(GraftBlock.KIND, Attacker.REEF));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GraftBlock.KIND);
    }
}
