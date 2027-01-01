package team.useless.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import team.useless.therift.dimension.machine.CondenserBlockEntity;
import team.useless.therift.dimension.machine.DrillBlockEntity;
import team.useless.therift.dimension.machine.MachineBehavior;
import team.useless.therift.dimension.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Machine of Rift Create (models of the Blockbench thread, facing north), turned towards the player when placed. The
 * animated parts (wheels, head, whisk, hologram) are drawn by {@code dimension/client/MachineRenderer}. Variants: {@link
 * Condenser} (broken state), {@link Battery} (gauge 0 to 4) and {@link Drill} (six directions). How it works is in {@code
 * dimension/machine}, plugged in by {@link MachineBehavior}.
 */
public class RiftMachineBlock extends HorizontalDirectionalBlock implements MachineBehavior {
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

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return open(level, pos, player);
    }
    
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        removed(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        // bucket: fills or empties the mixer's tank
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.tank() != null
                && FluidUtil.getFluidHandler(stack).isPresent()) {
            if (!level.isClientSide) {
                FluidUtil.interactWithFluidHandler(player, hand, machine.tank());
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Rift condenser: {@code broken} for the one in the village warehouse, to be repaired. */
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

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (!state.getValue(BROKEN)) {
                return super.useItemOn(stack, state, level, pos, player, hand, hit);
            }
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof CondenserBlockEntity condenser) {
                condenser.repair(player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** Rift battery: gauge from 0 (empty) to 4 (full). */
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

    /** Drill: turned in all six directions (the bit points forwards). */
    public static class Drill extends net.minecraft.world.level.block.DirectionalBlock implements MachineBehavior {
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

        @Override
        protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return open(level, pos, player);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            removed(state, level, pos, newState);
            super.onRemove(state, level, pos, newState, moved);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (placer instanceof Player player && level.getBlockEntity(pos) instanceof DrillBlockEntity drill) {
                drill.setOwner(player);
            }
        }
    }
}
