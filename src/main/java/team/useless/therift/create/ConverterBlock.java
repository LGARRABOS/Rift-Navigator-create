package team.useless.therift.create;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Converter: energy flange at the front, Create shaft at the back. */
abstract class ConverterBlock<T extends KineticBlockEntity> extends HorizontalKineticBlock implements IBE<T> {
    ConverterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    static final class ToRift extends ConverterBlock<RotationToRiftBlockEntity> {
        ToRift(Properties properties) {
            super(properties);
        }

        @Override
        public Class<RotationToRiftBlockEntity> getBlockEntityClass() {
            return RotationToRiftBlockEntity.class;
        }

        @Override
        public BlockEntityType<? extends RotationToRiftBlockEntity> getBlockEntityType() {
            return RiftCreate.TO_RIFT_BE.get();
        }
    }

    static final class ToRotation extends ConverterBlock<RiftToRotationBlockEntity> {
        ToRotation(Properties properties) {
            super(properties);
        }

        @Override
        public Class<RiftToRotationBlockEntity> getBlockEntityClass() {
            return RiftToRotationBlockEntity.class;
        }

        @Override
        public BlockEntityType<? extends RiftToRotationBlockEntity> getBlockEntityType() {
            return RiftCreate.TO_ROTATION_BE.get();
        }
    }
}
