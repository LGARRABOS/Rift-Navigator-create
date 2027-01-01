package team.useless.therift.dimension.machine;

import team.useless.therift.dimension.content.MachineContent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Menu common to all rift machines: slots placed by {@link MachineKind}. */
public class MachineMenu extends AbstractContainerMenu {
    public static final int INVENTORY_Y = 105;
    /** Cell where the workshop shows the item to make: not a slot, nothing is put there. */
    public static final int MODEL_X = 110, MODEL_Y = 64;
    private final MachineBlockEntity machine;
    private final MachineKind kind;
    private final ContainerData data;

    public MachineMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readEnum(MachineKind.class), null, new SimpleContainerData(MachineBlockEntity.DATA));
    }

    MachineMenu(int id, Inventory inventory, MachineBlockEntity machine, ContainerData data) {
        this(id, inventory, machine.kind(), machine, data);
    }

    private MachineMenu(int id, Inventory inventory, MachineKind kind, MachineBlockEntity machine, ContainerData data) {
        super(MachineContent.MACHINE_MENU.get(), id);
        this.machine = machine;
        this.kind = kind;
        this.data = data;
        final boolean single = kind == MachineKind.BATTERY;
        final IItemHandler items = machine != null ? machine.items() : new ItemStackHandler(kind.slots()) {
            @Override
            public int getSlotLimit(int slot) {
                return single ? 1 : 64;
            }
        };
        for (int i = 0; i < kind.slots(); i++) {
            final boolean output = i >= kind.inputs;
            addSlot(new SlotItemHandler(items, i, kind.slotX(i), kind.slotY(i)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !output && super.mayPlace(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public MachineKind kind() {
        return kind;
    }

    public int energy() {
        return data.get(0) | data.get(1) << 15;
    }

    public int capacity() {
        return data.get(2) | data.get(3) << 15;
    }

    public float progress() {
        return data.get(4) / 1000f;
    }

    public MachineStatus status() {
        return MachineStatus.of(data.get(5));
    }

    public float burning() {
        return data.get(6) / 1000f;
    }

    public int fluidAmount() {
        return data.get(7);
    }

    public Fluid fluid() {
        return BuiltInRegistries.FLUID.byId(data.get(8));
    }

    /** Workshop: the item it is set to make. */
    public ItemStack model() {
        return kind == MachineKind.WORKSHOP ? new ItemStack(BuiltInRegistries.ITEM.byId(data.get(7) | data.get(8) << 15)) : ItemStack.EMPTY;
    }

    /** Workshop: the item held by the mouse becomes the model, nothing clears it. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        return button == 0 && machine instanceof ProcessorBlockEntity workshop && workshop.setModel(getCarried());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        final Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        final ItemStack stack = slot.getItem();
        final ItemStack before = stack.copy();
        final int own = kind.slots();
        if (index < own) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (kind.inputs == 0 || !moveItemStackTo(stack, 0, kind.inputs, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return machine == null || !machine.isRemoved()
                && player.canInteractWithBlock(machine.getBlockPos(), 4.0);
    }
}
