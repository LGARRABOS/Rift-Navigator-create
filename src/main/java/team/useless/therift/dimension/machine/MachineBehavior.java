package team.useless.therift.dimension.machine;

import team.useless.therift.dimension.content.MachineContent;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Connects a block to its {@link MachineBlockEntity}, chosen by {@link MachineContent#createEntity}. */
public interface MachineBehavior extends EntityBlock {
    @Nullable
    @Override
    default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return MachineContent.createEntity(pos, state);
    }

    @Nullable
    @Override
    default <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, p, s, entity) -> {
            if (entity instanceof MachineBlockEntity machine) {
                if (l.isClientSide) {
                    MachineBlockEntity.clientTick(l, p, s, machine);
                } else {
                    MachineBlockEntity.serverTick(l, p, s, machine);
                }
            }
        };
    }

    default InteractionResult open(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.openMenu(machine, buf -> buf.writeEnum(machine.kind()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    default void removed(BlockState state, Level level, BlockPos pos, BlockState newState) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            machine.dropContents();
        }
    }
}
