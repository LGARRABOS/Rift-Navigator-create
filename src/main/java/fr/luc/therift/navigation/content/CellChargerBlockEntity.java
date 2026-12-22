package fr.luc.therift.navigation.content;

import fr.luc.therift.dimension.content.RiftCellItem;
import fr.luc.therift.dimension.content.CrystalContent;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import fr.luc.therift.navigation.RiftConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;

/**
 * Chargeur de cellules. Tant que l'arbre tourne, il ajoute 1 UC a la cellule posee toutes les
 * {@code charger.secondsPerUnit} secondes a 128 tr/min (plus vite ou plus lentement selon la vitesse). Chaque
 * poussiere de faille apporte {@code charger.unitsPerDust} UC (4 par defaut : 2 poussieres par cellule de 8 UC,
 * 8 par cellule renforcee de 32 UC). Impact de stress fixe : {@code charger.stressPerRpm} SU par tr/min.
 */
public class CellChargerBlockEntity extends KineticBlockEntity implements Clearable {

    public static final int CELL_SLOT = 0;
    public static final int DUST_SLOT = 1;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == CELL_SLOT ? stack.getItem() instanceof RiftCellItem : stack.is(CrystalContent.RIFT_DUST.get());
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == CELL_SLOT ? 1 : 64;
        }
    };

    /**
     * Ce que voient entonnoirs et tapis : on insere cellules et poussiere, on n'extrait qu'une cellule pleine.
     * Un tapis qui pousse une cellule vide la depose ; un entonnoir sous le chargeur reprend les cellules pleines.
     */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            // Une cellule deja pleine n'a rien a faire ici.
            if (slot == CELL_SLOT && RiftCellItem.charge(stack) >= capacityOf(stack)) {
                return stack;
            }
            final ItemStack rest = inventory.insertItem(slot, stack, simulate);
            if (!simulate && rest.getCount() != stack.getCount()) {
                notifyUpdate();
            }
            return rest;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != CELL_SLOT || !isCellFull()) {
                return ItemStack.EMPTY;
            }
            final ItemStack out = inventory.extractItem(slot, amount, simulate);
            if (!simulate && !out.isEmpty()) {
                notifyUpdate();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory.isItemValid(slot, stack);
        }
    };

    /** UC deja payees en poussiere, pas encore versees dans une cellule. */
    private int dustCredit;
    /** Avancement vers la prochaine UC, en ticks a 128 tr/min. */
    private float progress;
    private int lastComparator = -1;

    public CellChargerBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.CELL_CHARGER_BE.get(), pos, state);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public IItemHandler automation() {
        return automation;
    }

    private static int capacityOf(ItemStack stack) {
        return stack.getItem() instanceof RiftCellItem cell ? cell.capacity() : 0;
    }

    public boolean isCellFull() {
        final ItemStack cell = inventory.getStackInSlot(CELL_SLOT);
        return !cell.isEmpty() && RiftCellItem.charge(cell) >= capacityOf(cell);
    }

    /** Peut charger : cellule non pleine et poussiere (ou credit) disponible. */
    public boolean canWork() {
        final ItemStack cell = inventory.getStackInSlot(CELL_SLOT);
        return !cell.isEmpty() && !isCellFull()
                && (dustCredit > 0 || !inventory.getStackInSlot(DUST_SLOT).isEmpty());
    }

    /** Avancement vers la prochaine UC, de 0 a 1 (affiche par Jade). */
    public float progressFraction() {
        final double needed = RiftConfig.CHARGER_SECONDS_PER_UNIT.get() * 20.0;
        return needed <= 0 ? 0f : (float) Math.min(1.0, progress / needed);
    }

    public int comparatorSignal() {
        final ItemStack cell = inventory.getStackInSlot(CELL_SLOT);
        final int capacity = capacityOf(cell);
        if (capacity <= 0) {
            return 0;
        }
        return Math.max(1, RiftCellItem.charge(cell) * 15 / capacity);
    }

    @Override
    public float calculateStressApplied() {
        final float impact = RiftConfig.CHARGER_STRESS.get().floatValue();
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide) {
            if (getSpeed() != 0 && canWork()) {
                fr.luc.therift.navigation.client.ClientHooks.loop(this, RiftSounds.CHARGER_WORK.get(),
                        dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,
                                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition)),
                        0.6f, 0.9f + Math.min(Math.abs(getSpeed()), 256f) / 640f);
            }
            return;
        }
        if (level == null) {
            return;
        }
        final float speed = Math.abs(getSpeed());
        if (speed != 0 && canWork()) {
            progress += speed / 128f;
            final float needed = (float) (RiftConfig.CHARGER_SECONDS_PER_UNIT.get() * 20.0);
            if (progress >= needed) {
                progress -= needed;
                addOneUnit();
            }
        } else if (!canWork()) {
            progress = 0;
        }
        final int comparator = comparatorSignal();
        if (comparator != lastComparator) {
            lastComparator = comparator;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void addOneUnit() {
        if (dustCredit <= 0) {
            final ItemStack dust = inventory.getStackInSlot(DUST_SLOT);
            if (dust.isEmpty()) {
                return;
            }
            dust.shrink(1);
            inventory.setStackInSlot(DUST_SLOT, dust);
            dustCredit += RiftConfig.CHARGER_UNITS_PER_DUST.get();
        }
        final ItemStack cell = inventory.getStackInSlot(CELL_SLOT).copy();
        RiftCellItem.setCharge(cell, RiftCellItem.charge(cell) + 1);
        inventory.setStackInSlot(CELL_SLOT, cell);
        dustCredit--;
        notifyUpdate();
    }

    /** Ligne d'etat (clic droit main vide sans cellule). */
    public Component statusLine() {
        return Component.translatable("message.therift.charger.status",
                inventory.getStackInSlot(DUST_SLOT).getCount(), dustCredit).withStyle(ChatFormatting.GRAY);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < inventory.getSlots(); i++) {
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    // --- Lunettes d'ingenieur ---

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.charger.title")
                .withStyle(ChatFormatting.WHITE)));
        final ItemStack cell = inventory.getStackInSlot(CELL_SLOT);
        if (cell.isEmpty()) {
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.charger.no_cell")
                    .withStyle(ChatFormatting.DARK_GRAY)));
        } else {
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.charger.cell",
                    RiftCellItem.charge(cell), capacityOf(cell)).withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.charger.dust",
                inventory.getStackInSlot(DUST_SLOT).getCount()).withStyle(ChatFormatting.GRAY)));
        return true;
    }

    // --- Sauvegarde ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("dustCredit", dustCredit);
        tag.putFloat("progress", progress);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        }
        dustCredit = tag.getInt("dustCredit");
        progress = tag.getFloat("progress");
    }
}
