package fr.luc.therift.dimension.machine;

import fr.luc.therift.dimension.content.MachineContent;
import fr.luc.therift.dimension.content.RiftCellItem;
import fr.luc.therift.dimension.content.RiftMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Batterie de faille : huit cellules, dont la charge est la reserve du reseau. C'est aussi la qu'on recharge une cellule
 * sans rotation. Les cellules comptent en UC entieres : {@code energy} garde la fraction, toujours sous 1 UC.
 */
public class BatteryBlockEntity extends MachineBlockEntity {
    private static final int UC = 1000;
    private int charge;
    private int room;
    private boolean counted;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.BATTERY_BE.get(), pos, state, MachineKind.BATTERY);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return stack.getItem() instanceof RiftCellItem;
    }

    @Override
    protected int slotLimit() {
        return 1;
    }

    @Override
    protected void contentsChanged() {
        counted = false;
    }

    private void count() {
        if (counted) {
            return;
        }
        counted = true;
        charge = 0;
        room = 0;
        for (int i = 0; i < items.getSlots(); i++) {
            if (items.getStackInSlot(i).getItem() instanceof RiftCellItem cell) {
                final int c = RiftCellItem.charge(items.getStackInSlot(i));
                charge += c;
                room += cell.capacity() - c;
            }
        }
    }

    @Override
    public int capacity() {
        count();
        return (charge + room) * UC;
    }

    /** Charge des cellules et fraction en attente. */
    @Override
    public int energy() {
        count();
        return charge * UC + energy;
    }

    @Override
    public boolean isStore() {
        return true;
    }

    @Override
    public int supply() {
        return energy();
    }

    @Override
    public int demand() {
        count();
        return Math.max(0, room * UC - energy);
    }

    @Override
    public void give(int amount) {
        energy += amount;
        while (energy >= UC && shift(1)) {
            energy -= UC;
        }
        setChanged();
    }

    @Override
    public void take(int amount) {
        while (energy < amount && shift(-1)) {
            energy += UC;
        }
        energy -= amount;
        setChanged();
    }

    /** Ajoute 1 UC a la cellule la plus remplie, ou en retire 1 a la moins remplie : les cellules pleines sortent vite. */
    private boolean shift(int by) {
        int best = -1, bestCharge = 0;
        for (int i = 0; i < items.getSlots(); i++) {
            final ItemStack stack = items.getStackInSlot(i);
            if (!(stack.getItem() instanceof RiftCellItem cell)) {
                continue;
            }
            final int c = RiftCellItem.charge(stack);
            if (by > 0 ? c < cell.capacity() && (best < 0 || c > bestCharge) : c > 0 && (best < 0 || c < bestCharge)) {
                best = i;
                bestCharge = c;
            }
        }
        if (best < 0) {
            return false;
        }
        final ItemStack changed = items.getStackInSlot(best).copy();
        RiftCellItem.setCharge(changed, bestCharge + by);
        items.setStackInSlot(best, changed);
        return true;
    }

    /** Sortie automatique : seulement les cellules pleines. */
    @Override
    protected boolean canExtract(int slot) {
        final ItemStack stack = items.getStackInSlot(slot);
        return stack.getItem() instanceof RiftCellItem cell && RiftCellItem.charge(stack) >= cell.capacity();
    }

    @Override
    protected boolean work() {
        final int capacity = capacity();
        final int gauge = capacity == 0 ? 0 : (int) Math.min(4, (energy() * 4L + capacity - 1) / capacity);
        if (gauge != getBlockState().getValue(RiftMachineBlock.Battery.LEVEL)) {
            level.setBlock(worldPosition, getBlockState().setValue(RiftMachineBlock.Battery.LEVEL, gauge), 2);
        }
        status = capacity > 0 && energy() >= capacity ? MachineStatus.FULL : MachineStatus.IDLE;
        return false;
    }
}
