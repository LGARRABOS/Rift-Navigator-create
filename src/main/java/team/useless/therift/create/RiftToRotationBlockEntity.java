package team.useless.therift.create;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.machine.EnergyNode;
import team.useless.therift.dimension.machine.RiftNetworks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rift energy to rotation: 64 rpm, 1,024 SU at most. It only pays for the stress really supplied: 1 CU gives 1,280 SU
 * for one second, minus the loss (config). A loop with the other converter therefore always loses.
 */
public class RiftToRotationBlockEntity extends GeneratingKineticBlockEntity implements EnergyNode {
    private static final float SPEED = 64f;
    private static final float OUTPUT = 1024f;
    private static final int CAPACITY = 2000;
    private int energy;
    /** mCU owed, fraction included. */
    private double due;
    private boolean running;

    public RiftToRotationBlockEntity(BlockPos pos, BlockState state) {
        super(RiftCreate.TO_ROTATION_BE.get(), pos, state);
    }

    @Override
    public float getGeneratedSpeed() {
        return running ? SPEED : 0f;
    }

    @Override
    public float calculateAddedStressCapacity() {
        if (level != null && level.isClientSide) {
            return lastCapacityProvided;
        }
        return lastCapacityProvided = running ? OUTPUT / SPEED : 0f;
    }

    @Override
    public float calculateStressApplied() {
        return lastStressApplied = 0f;
    }

    /** mCU per SU supplied during one tick. */
    private static double price() {
        return 1000.0 / 20 / (DimensionConfig.CONVERTER_SU_SECONDS.get() * (1 - DimensionConfig.CONVERTER_LOSS.get()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        if (running && getSpeed() != 0 && capacity > 0) {
            // share of the network's stress carried by this converter
            due += Math.min(stress, capacity) * Math.min(1.0, OUTPUT / capacity) * price();
            final int whole = (int) due;
            energy -= whole;
            due -= whole;
            setChanged();
            // a mechanism really turns on this energy
            if (stress > 0 && level.getGameTime() % 20 == 0 && level instanceof net.minecraft.server.level.ServerLevel server) {
                team.useless.therift.dimension.progress.Milestones.awardAround(server, team.useless.therift.TheRift.worldPosition.apply(level,
                        worldPosition.getCenter()), 16, "life/converter");
            }
        }
        // enough for one tick at full load, otherwise stop; resumes at half reserve
        final int reserve = (int) Math.ceil(OUTPUT * price()) + 1;
        final boolean want = running ? energy >= reserve : energy >= CAPACITY / 2;
        if (want != running) {
            running = want;
            updateGeneratedRotation();
            sendData();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        RiftNetworks.changed(level, worldPosition);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (level != null) {
            RiftNetworks.changed(level, worldPosition);
        }
    }

    @Override
    public int supply() {
        return 0;
    }

    @Override
    public int demand() {
        return CAPACITY - energy;
    }

    @Override
    public void take(int amount) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void give(int amount) {
        energy += amount;
        setChanged();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(Component.literal("    ").append(Component.translatable("machine.therift.status."
                + (running ? "working" : "no_energy")).withStyle(ChatFormatting.LIGHT_PURPLE)));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("energy", energy);
        tag.putDouble("due", due);
        tag.putBoolean("running", running);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        energy = tag.getInt("energy");
        due = tag.getDouble("due");
        running = tag.getBoolean("running");
    }
}
