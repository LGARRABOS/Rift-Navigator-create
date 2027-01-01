package team.useless.therift.create;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import team.useless.therift.dimension.dungeon.DungeonRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Slow rotation (12 rpm, direction depending on the place) while the dungeon mechanism is powered. Very little force: 4 SU.
 */
public class DungeonDriveBlockEntity extends GeneratingKineticBlockEntity {
    private boolean running;

    public DungeonDriveBlockEntity(BlockPos pos, BlockState state) {
        super(RiftCreate.DRIVE_BE.get(), pos, state);
    }

    @Override
    public float getGeneratedSpeed() {
        return !running ? 0 : (worldPosition.getY() & 1) == 0 ? 12 : -12;
    }

    @Override
    public float calculateAddedStressCapacity() {
        return lastCapacityProvided = running ? 4f / 12 : 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel server && (server.getGameTime() + worldPosition.asLong()) % 20 == 0
                && DungeonRules.isPowered(server, worldPosition) != running) {
            running = !running;
            updateGeneratedRotation();
            sendData();
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("running", running);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        running = tag.getBoolean("running");
    }
}
