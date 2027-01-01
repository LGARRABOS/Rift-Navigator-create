package team.useless.therift.create;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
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
 * Rotation to rift energy: 8 SU per rpm while there is room, 1 CU for 1,280 SU during one second, minus the loss
 * (config). Once full, it no longer slows the network.
 */
public class RotationToRiftBlockEntity extends KineticBlockEntity implements EnergyNode {
    private static final float IMPACT = 8f;
    private static final int CAPACITY = 2000;
    private int energy;
    /** Fraction of a mCU not delivered yet. */
    private double rest;
    private boolean pulling = true;

    public RotationToRiftBlockEntity(BlockPos pos, BlockState state) {
        super(RiftCreate.TO_RIFT_BE.get(), pos, state);
    }

    @Override
    public float calculateStressApplied() {
        if (level != null && level.isClientSide) {
            return lastStressApplied;
        }
        return lastStressApplied = pulling ? IMPACT : 0f;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        // works as soon as a quarter is free, stops when full: no toggling every tick
        final boolean want = pulling ? energy < CAPACITY : energy <= CAPACITY * 3 / 4;
        if (want != pulling) {
            pulling = want;
            if (hasNetwork()) {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
            sendData();
        }
        if (pulling && getSpeed() != 0) {
            final double su = IMPACT * Math.abs(getSpeed());
            rest += su / 20 * 1000 * (1 - DimensionConfig.CONVERTER_LOSS.get()) / DimensionConfig.CONVERTER_SU_SECONDS.get();
            final int whole = (int) rest;
            rest -= whole;
            energy = Math.min(CAPACITY, energy + whole);
            setChanged();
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
        return energy;
    }

    @Override
    public int demand() {
        return 0;
    }

    @Override
    public void take(int amount) {
        energy -= amount;
        setChanged();
    }

    @Override
    public void give(int amount) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        final double perSecond = pulling ? IMPACT * Math.abs(getSpeed()) * (1 - DimensionConfig.CONVERTER_LOSS.get())
                / DimensionConfig.CONVERTER_SU_SECONDS.get() : 0;
        tooltip.add(Component.literal("    ").append(Component.translatable("machine.therift.converter.produces",
                String.format(java.util.Locale.ROOT, "%.2f", perSecond)).withStyle(ChatFormatting.LIGHT_PURPLE)));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("energy", energy);
        tag.putDouble("rest", rest);
        tag.putBoolean("pulling", pulling);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        energy = tag.getInt("energy");
        rest = tag.getDouble("rest");
        pulling = !tag.contains("pulling") || tag.getBoolean("pulling");
    }
}
