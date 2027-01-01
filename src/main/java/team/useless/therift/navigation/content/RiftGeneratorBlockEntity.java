package team.useless.therift.navigation.content;

import team.useless.therift.dimension.content.RiftCellItem;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import team.useless.therift.navigation.jump.JumpCost;
import team.useless.therift.navigation.jump.JumpService;

import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Rift generator: the "engine" of the jump. It carries the energy cells and the charging by rotation; navigation
 * (anchors, selection, jump) is on the navigation console of the same ship.
 * <p> It is a Create kinetic block: while charging, it takes the free capacity of the network ({@link
 * JumpCost#draw}, 16,384 SU at least) and accumulates the energy requested: the more rotation, the shorter the charge. When overstressed or without rotation, charging
 * pauses. It emits a redstone signal while charging (to release the flywheels).
 */
public class RiftGeneratorBlockEntity extends KineticBlockEntity implements net.minecraft.world.Clearable {

    /** Energy cell slots (one cell per slot), also accessible to hoppers. */
    public static final int CELL_SLOTS = 12;
    private final ItemStackHandler cells = new ItemStackHandler(CELL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof RiftCellItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };

    // --- Charging by rotation ---
    private boolean charging;
    @Nullable
    private UUID chargeTarget;
    @Nullable
    private UUID chargeStarter;
    /** Energy requested and accumulated, in SU.s. */
    private double chargeRequired;
    private double chargeStored;
    /** Stress load taken from the network at the moment, in SU. */
    private double chargeDraw;
    private boolean stressDirty;
    private int chargeTicks;

    public RiftGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.GENERATOR_BE.get(), pos, state);
    }

    public boolean isCharging() {
        return charging;
    }

    @Nullable
    public UUID chargeTarget() {
        return chargeTarget;
    }

    public double chargeRequired() {
        return chargeRequired;
    }

    public double chargeStored() {
        return chargeStored;
    }

    /** Energy accumulated per second while the network turns, in SU. */
    public double chargeDraw() {
        return chargeDraw;
    }

    /** Starts charging towards an anchor (the checks are done by JumpService). */
    public void startCharge(UUID anchor, double required, @Nullable UUID player) {
        charging = true;
        chargeTarget = anchor;
        chargeStarter = player;
        chargeRequired = required;
        chargeStored = 0;
        chargeTicks = 0;
        chargeDraw = 0;
        onChargeStateChanged();
    }

    /** First periodic check of the charge: the crew is told. */
    public boolean isFirstSecond() {
        return chargeTicks <= 20;
    }

    /** Stops charging. The energy already drawn is lost; the cells have not been touched. */
    public void stopCharge() {
        if (!charging) {
            return;
        }
        charging = false;
        chargeTarget = null;
        chargeRequired = 0;
        chargeStored = 0;
        onChargeStateChanged();
    }

    private void onChargeStateChanged() {
        stressDirty = true;
        setChanged();
        if (level != null && !level.isClientSide) {
            final BlockState state = getBlockState();
            if (state.hasProperty(RiftGeneratorBlock.CHARGING) && state.getValue(RiftGeneratorBlock.CHARGING) != charging) {
                level.setBlock(worldPosition, state.setValue(RiftGeneratorBlock.CHARGING, charging), Block.UPDATE_ALL);
            }
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            sendData();
        }
    }

    /** Player who started the charge (for messages), if they are online. */
    @Nullable
    public ServerPlayer chargeStarter() {
        if (chargeStarter == null || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(chargeStarter);
    }

    @Override
    public float calculateStressApplied() {
        final float speed = Math.abs(getTheoreticalSpeed());
        if (level != null && level.isClientSide) {
            return lastStressApplied;
        }
        float impact = 0f;
        if (charging && speed > 0) {
            // Free capacity of the network, without counting what the generator already takes.
            chargeDraw = JumpCost.draw(chargeRequired, capacity - (stress - lastStressApplied * speed));
            impact = (float) (chargeDraw / speed);
        }
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void initialize() {
        super.initialize();
        stressDirty = true;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        final boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (!charging) {
            return added;
        }
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.generator.charging",
                JumpService.kilo(chargeStored), JumpService.kilo(chargeRequired)).withStyle(ChatFormatting.LIGHT_PURPLE)));
        return true;
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        // The stress load per rpm depends on the speed: it is recomputed at the next tick.
        stressDirty = true;
    }

    /** Charging hum, higher-pitched as the charge rises; silent when paused (overstressed). */
    private void clientSound() {
        final var state = getBlockState();
        if (!state.hasProperty(RiftGeneratorBlock.CHARGING) || !state.getValue(RiftGeneratorBlock.CHARGING)
                || getSpeed() == 0) {
            return;
        }
        final double fraction = chargeRequired <= 0 ? 0 : Math.min(1.0, chargeStored / chargeRequired);
        final net.minecraft.world.phys.Vec3 pos = dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,
                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition));
        team.useless.therift.navigation.client.ClientHooks.loop(this, RiftSounds.GENERATOR_CHARGE_LOOP.get(), pos, 1.2f,
                (float) (0.8 + 0.6 * fraction));
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide) {
            clientSound();
            return;
        }
        if (level == null) {
            return;
        }
        // Four times a second while charging: an engine or a flywheel may have joined or left the network.
        if (stressDirty || charging && chargeTicks % 5 == 0) {
            stressDirty = false;
            if (hasNetwork()) {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
        }
        if (!charging) {
            return;
        }
        // getSpeed() is 0 when overstressed: charging is then paused.
        if (getSpeed() != 0) {
            chargeStored = Math.min(chargeRequired, chargeStored + chargeDraw / 20.0);
            setChanged();
        }
        chargeTicks++;
        if (chargeTicks % 10 == 0) {
            sendData();
        }
        if (chargeStored >= chargeRequired) {
            JumpService.completeCharge(this);
        } else if (chargeTicks % 20 == 0) {
            JumpService.checkCharge(this);
        }
    }

    /** The Sable ship that carries this generator, or null if it is placed on the ground. */
    @Nullable
    public ServerSubLevel ship() {
        final SubLevel subLevel = level == null || level.isClientSide ? null : Sable.HELPER.getContaining(this);
        return subLevel instanceof ServerSubLevel server && !server.isRemoved() ? server : null;
    }

    public ItemStackHandler cells() {
        return cells;
    }

    /**
     * Empties the slots without dropping anything. Called by Sable when a ship is assembled (after the block entity is
     * copied into the plot) and by {@code /setblock}: without this, {@code onRemove} dropped the cells in addition to
     * the copy (duplication).
     */
    @Override
    public void clearContent() {
        for (int i = 0; i < cells.getSlots(); i++) {
            cells.setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    /** Total charge of the cells, in units. */
    public int totalCharge() {
        int total = 0;
        for (int i = 0; i < cells.getSlots(); i++) {
            total += RiftCellItem.charge(cells.getStackInSlot(i));
        }
        return total;
    }

    /** Total capacity of the cells present, in units. */
    public int totalCapacity() {
        int total = 0;
        for (int i = 0; i < cells.getSlots(); i++) {
            if (cells.getStackInSlot(i).getItem() instanceof RiftCellItem cell) {
                total += cell.capacity();
            }
        }
        return total;
    }

    /** Slots in the order a jump empties them: least charged cells first. */
    private Integer[] drainOrder() {
        final Integer[] order = new Integer[cells.getSlots()];
        java.util.Arrays.setAll(order, i -> i);
        java.util.Arrays.sort(order, java.util.Comparator.comparingInt(i -> RiftCellItem.charge(cells.getStackInSlot(i))));
        return order;
    }

    /**
     * Units really withdrawn by {@link #drain} for a jump costing {@code cost} units: cells are emptied whole, so a
     * reinforced cell may give more than the price. The price itself if the charge is not enough.
     */
    public int billed(int cost) {
        if (totalCharge() < cost) {
            return cost;
        }
        int paid = 0;
        for (int i : drainOrder()) {
            if (paid >= cost) {
                break;
            }
            paid += RiftCellItem.charge(cells.getStackInSlot(i));
        }
        return paid;
    }

    /**
     * Entirely empties the cells used to pay {@code cost} units, starting with the least charged to limit waste.
     * Returns a copy of the cells from before, to undo if the jump fails, or null if the charge is not enough (nothing
     * is then consumed).
     */
    @Nullable
    public ItemStack[] drain(int cost) {
        if (totalCharge() < cost) {
            return null;
        }
        final ItemStack[] before = new ItemStack[cells.getSlots()];
        final Integer[] order = drainOrder();
        for (int i = 0; i < before.length; i++) {
            before[i] = cells.getStackInSlot(i).copy();
        }
        int paid = 0;
        for (int i : order) {
            if (paid >= cost) {
                break;
            }
            final int charge = RiftCellItem.charge(before[i]);
            if (charge <= 0) {
                continue;
            }
            final ItemStack emptied = before[i].copy();
            RiftCellItem.setCharge(emptied, 0);
            cells.setStackInSlot(i, emptied);
            paid += charge;
        }
        return before;
    }

    public void restoreCells(ItemStack[] before) {
        for (int i = 0; i < before.length; i++) {
            cells.setStackInSlot(i, before[i]);
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("charging", charging);
        if (charging) {
            tag.putDouble("chargeRequired", chargeRequired);
            tag.putDouble("chargeStored", chargeStored);
            if (chargeTarget != null) {
                tag.putUUID("chargeTarget", chargeTarget);
            }
            if (chargeStarter != null) {
                tag.putUUID("chargeStarter", chargeStarter);
            }
        }
        if (clientPacket) {
            return;
        }
        tag.put("cells", cells.serializeNBT(registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        charging = tag.getBoolean("charging");
        chargeRequired = tag.getDouble("chargeRequired");
        chargeStored = tag.getDouble("chargeStored");
        chargeTarget = tag.hasUUID("chargeTarget") ? tag.getUUID("chargeTarget") : null;
        chargeStarter = tag.hasUUID("chargeStarter") ? tag.getUUID("chargeStarter") : null;
        if (clientPacket) {
            return;
        }
        if (tag.contains("cells")) {
            cells.deserializeNBT(registries, tag.getCompound("cells"));
        }
    }
}
