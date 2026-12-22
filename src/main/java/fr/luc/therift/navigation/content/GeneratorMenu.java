package fr.luc.therift.navigation.content;

import fr.luc.therift.dimension.content.RiftCellItem;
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
 * Menu du generateur : 12 logements de cellules, l'inventaire du joueur et l'etat de la charge (synchronise par
 * les donnees du menu).
 */
public class GeneratorMenu extends AbstractContainerMenu {

    /** Positions des emplacements dans l'ecran (partagees avec GeneratorScreen). */
    public static final int WIDTH = 232;
    public static final int CELLS_X = (WIDTH - RiftGeneratorBlockEntity.CELL_SLOTS * 18) / 2 + 1;
    public static final int CELLS_Y = 41;
    /** Fenetre du generateur (bandeau, etat, logements, pied), puis l'inventaire du joueur en dessous. */
    public static final int WINDOW_H = 86;
    /** Inventaire du joueur au style de Create : sa texture (176 x 108) commence 8 a gauche et 18 au-dessus. */
    public static final int INVENTORY_X = (WIDTH - 9 * 18) / 2 + 1;
    public static final int INVENTORY_Y = WINDOW_H + 4 + 18;
    public static final int HEIGHT = WINDOW_H + 4 + 108;

    // Etat de la charge synchronise par le menu (valeurs courtes : le paquet de donnees de menu tronque a 16 bits).
    public static final int DATA_CHARGING = 0;
    /** Avancement de la charge, en pour mille. */
    public static final int DATA_PROGRESS = 1;
    /** Vitesse de rotation recue, en tr/min (valeur absolue). */
    public static final int DATA_SPEED = 2;
    /** 1 si le reseau cinetique est en surcharge. */
    public static final int DATA_OVERSTRESSED = 3;
    public static final int DATA_COUNT = 4;

    private final BlockPos pos;
    @Nullable
    private final RiftGeneratorBlockEntity generator;
    private final ContainerData data;

    /** Cote client. */
    public GeneratorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new ItemStackHandler(RiftGeneratorBlockEntity.CELL_SLOTS), null,
                new SimpleContainerData(DATA_COUNT));
    }

    /** Cote serveur. */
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

    /** Avancement de la charge, entre 0 et 1. */
    public float chargeProgress() {
        return data.get(DATA_PROGRESS) / 1000f;
    }

    public int speed() {
        return data.get(DATA_SPEED);
    }

    public boolean overstressed() {
        return data.get(DATA_OVERSTRESSED) != 0;
    }

    /** Charge totale visible cote client, d'apres les cellules synchronisees. */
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
