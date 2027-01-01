package fr.luc.therift.dimension.content;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Barre de dirigeable, decorative ; {@code broken} : la roue est tombee contre son fut. */
public class ShipWheelBlock extends FurnitureBlock {
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");

    public ShipWheelBlock(Properties properties) {
        super(properties, Block.box(1, 0, 2, 15, 16, 15.5));
        registerDefaultState(defaultBlockState().setValue(BROKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BROKEN);
    }
}
