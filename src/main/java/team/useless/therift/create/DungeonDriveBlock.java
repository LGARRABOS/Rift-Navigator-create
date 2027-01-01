package team.useless.therift.create;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Engine hidden in the walls of a dungeon: its cogwheels turn as soon as the mechanism is powered. Inert anywhere else.
 */
public class DungeonDriveBlock extends RotatedPillarKineticBlock implements IBE<DungeonDriveBlockEntity> {
    DungeonDriveBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Class<DungeonDriveBlockEntity> getBlockEntityClass() {
        return DungeonDriveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DungeonDriveBlockEntity> getBlockEntityType() {
        return RiftCreate.DRIVE_BE.get();
    }
}
