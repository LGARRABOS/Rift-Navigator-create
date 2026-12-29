package fr.luc.therift.create;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.machine.EnergyNode;
import fr.luc.therift.dimension.machine.RiftNetworks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Energie de faille vers rotation : 64 tr/min, 1 024 SU au plus. Il ne paie que le stress reellement fourni : 1 UC donne
 * 1 280 SU pendant une seconde, moins la perte (config). Une boucle avec l'autre convertisseur perd donc toujours.
 */
public class RiftToRotationBlockEntity extends GeneratingKineticBlockEntity implements EnergyNode {
    private static final float SPEED = 64f;
    private static final float OUTPUT = 1024f;
    private static final int CAPACITY = 2000;
    private int energy;
    /** mUC dus, fraction comprise. */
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

    /** mUC par SU fourni pendant un tick. */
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
            // part du stress du reseau portee par ce convertisseur
            due += Math.min(stress, capacity) * Math.min(1.0, OUTPUT / capacity) * price();
            final int whole = (int) due;
            energy -= whole;
            due -= whole;
            setChanged();
            // un mecanisme tourne vraiment avec cette energie
            if (stress > 0 && level.getGameTime() % 20 == 0 && level instanceof net.minecraft.server.level.ServerLevel server) {
                fr.luc.therift.dimension.progress.Milestones.awardAround(server, fr.luc.therift.TheRift.worldPosition.apply(level,
                        worldPosition.getCenter()), 16, "life/converter");
            }
        }
        // assez pour un tick au maximum, sinon arret ; reprise a demi-reserve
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
