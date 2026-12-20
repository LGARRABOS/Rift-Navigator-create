package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Machine du Rift Create (modeles du fil Blockbench, face au nord), tournee vers le joueur a la pose. Les parties animees
 * (roues, tete, fouet, hologramme, cristal) sont dessinees fixes par le blockstate en attendant leur rendu anime.
 * Variantes : {@link Condenser} (etat en panne) et {@link Battery} (jauge 0 a 4). Le fonctionnement (energie de faille en
 * UC, recettes, conduits) viendra plus tard.
 */
public class RiftMachineBlock extends HorizontalDirectionalBlock {
    public RiftMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaults(stateDefinition.any().setValue(FACING, Direction.NORTH)));
    }

    protected BlockState defaults(BlockState state) {
        return state;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(RiftMachineBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** Condensateur de faille : {@code broken} pour celui de l'entrepot du village, a reparer. */
    public static class Condenser extends RiftMachineBlock {
        public static final BooleanProperty BROKEN = BooleanProperty.create("broken");

        public Condenser(Properties properties) {
            super(properties);
        }

        @Override
        protected BlockState defaults(BlockState state) {
            return state.setValue(BROKEN, false);
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return simpleCodec(Condenser::new);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, BROKEN);
        }
    }

    /** Batterie de faille : jauge de 0 (vide) a 4 (pleine). */
    public static class Battery extends RiftMachineBlock {
        public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 4);

        public Battery(Properties properties) {
            super(properties);
        }

        @Override
        protected BlockState defaults(BlockState state) {
            return state.setValue(LEVEL, 0);
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return simpleCodec(Battery::new);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, LEVEL);
        }
    }

    /** Foreuse : tournee dans les six directions (le foret pointe vers l'avant). */
    public static class Drill extends net.minecraft.world.level.block.DirectionalBlock {
        public Drill(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends net.minecraft.world.level.block.DirectionalBlock> codec() {
            return simpleCodec(Drill::new);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
        }
    }

}
