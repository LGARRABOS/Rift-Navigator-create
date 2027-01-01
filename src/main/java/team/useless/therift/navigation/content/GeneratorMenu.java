package team.useless.therift.navigation.content;

import team.useless.therift.dimension.content.RiftCellItem;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/**
 * Menu of the generator: 12 cell slots, the player's inventory and the state of the charge (synchronised through the
 * menu data).
 */
public class GeneratorMenu extends AbstractContainerMenu {

    /** Positions of the slots on the screen (shared with GeneratorScreen). */
    public static final int WIDTH = 232;
    public static final int CELLS_X = (WIDTH - RiftGeneratorBlockEntity.CELL_SLOTS * 18) / 2 + 1;
    public static final int CELLS_Y = 41;
    /** Window of the generator (banner, state, slots, footer), then the player's inventory below. */
    public static final int WINDOW_H = 86;
    /** Player's inventory in the style of Create: its texture (176 x 108) starts 8 to the left and 18 above. */
    public static final int INVENTORY_X = (WIDTH - 9 * 18) / 2 + 1;
    public static final int INVENTORY_Y = WINDOW_H + 4 + 18;
    public static final int HEIGHT = WINDOW_H + 4 + 108;

    // State of the charge synchronised by the menu (short values: the menu data packet truncates to 16 bits).
    public static final int DATA_CHARGING = 0;
    /** Progress of the charge, per thousand. */
    public static final int DATA_PROGRESS = 1;
    /** Rotation speed received, in rpm (absolute value). */
    public static final int DATA_SPEED = 2;
    /** 1 if the kinetic network is overstressed. */
    public static final int DATA_OVERSTRESSED = 3;
    public static final int DATA_COUNT = 4;

    private final BlockPos pos;
    @Nullable
    private final RiftGeneratorBlockEntity generator;
    private final ContainerData data;

    /** Client side. */
    public GeneratorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new ItemStackHandler(RiftGeneratorBlockEntity.CELL_SLOTS), null,
                new SimpleContainerData(DATA_COUNT));
    }

    /** Server side. */
    public GeneratorMenu(int id, Inventory inventory, RiftGeneratorBlockEntity generator) {
        this(id, inventory, generator.getBlockPos(), generator.cells(), generator, new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case DATA_CHARGING -> generator.isCharging() ? 1 : 0;
                    case DATA_PROGRESS -> generator.chargeRequired() <= 0 ? 0
                            : (int) Math.min(1000, generator.chargeStored() * 1000 / generator.chargeRequired());
                    case DATA_SPEED -> (int) Math.min(Short.MAX_VALUE, Math.abs(generator.getTheoreticalSpeed()));
                    case DATA_OVERSTRESSED -> generator.isOverStressed() ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        });
    }

    private GeneratorMenu(int id, Inventory inventory, BlockPos pos, IItemHandler cells,
                          @Nullable RiftGeneratorBlockEntity generator, ContainerData data) {
        super(RiftContent.GENERATOR_MENU.get(), id);
        this.pos = pos;
        this.generator = generator;
        this.data = data;
        addDataSlots(data);
        for (int i = 0; i < RiftGeneratorBlockEntity.CELL_SLOTS; i++) {
            addSlot(new SlotItemHandler(cells, i, CELLS_X + i * 18, CELLS_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 3 * 18 + 4));
        }
    }

    public BlockPos pos() {
        return pos;
    }

    public boolean charging() {
        return data.get(DATA_CHARGING) != 0;
    }

    /** Progress of the charge, between 0 and 1. */
    public float chargeProgress() {
        return data.get(DATA_PROGRESS) / 1000f;
    }

    public int speed() {
        return data.get(DATA_SPEED);
    }

    public boolean overstressed() {
        return data.get(DATA_OVERSTRESSED) != 0;
    }

    /** Total charge visible on the client, from the synchronised cells. */
    public int clientCharge() {
        int total = 0;
        for (int i = 0; i < RiftGeneratorBlockEntity.CELL_SLOTS; i++) {
            total += RiftCellItem.charge(slots.get(i).getItem());
        }
        return total;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        final Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        final ItemStack stack = slot.getItem();
        final ItemStack copy = stack.copy();
        final int cells = RiftGeneratorBlockEntity.CELL_SLOTS;
        if (index < cells) {
            if (!moveItemStackTo(stack, cells, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof RiftCellItem) {
            if (!moveItemStackTo(stack, 0, cells, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        if (generator == null) {
            return true;
        }
        if (generator.isRemoved() || generator.getLevel() != player.level()) {
            return false;
        }
        return Sable.HELPER.distanceSquaredWithSubLevels(player.level(), player.getEyePosition(),
                Vec3.atCenterOf(pos)) <= 10.0 * 10.0;
    }
}
