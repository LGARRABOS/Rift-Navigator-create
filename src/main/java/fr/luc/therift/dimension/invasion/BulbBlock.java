package fr.luc.therift.dimension.invasion;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Bulbe au bout d'une pousse ({@link Growths}) : la lumiere d'un quartier pris, a la couleur de celui qui le tient. */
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
