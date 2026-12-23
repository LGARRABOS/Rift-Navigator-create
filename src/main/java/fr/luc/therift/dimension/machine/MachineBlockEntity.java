package fr.luc.therift.dimension.machine;

import fr.luc.therift.dimension.client.MachineEffects;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Base des machines de faille : reserve d'energie (mUC), objets (entrees puis sorties), etat, ecran et synchronisation.
 * Les entonnoirs inserent par le dessus et les cotes et sortent par le dessous ({@link #automation}).
 */
public abstract class MachineBlockEntity extends BlockEntity implements EnergyNode, MenuProvider, Clearable {
    /** Valeurs envoyees a l'ecran (16 bits chacune : l'energie prend deux cases). */
    public static final int DATA = 9;

    private final MachineKind kind;
    protected final ItemStackHandler items;
    protected int energy;
    protected MachineStatus status = MachineStatus.IDLE;
    /** Travaille (animation, sons) : garde quelques ticks pour ne pas clignoter. */
    private boolean working;
    private int restTicks;
    /** Client : avancement de l'animation, en ticks de travail. */
    private float spin;
    private float lastSpin;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, MachineKind kind) {
        super(type, pos, state);
        this.kind = kind;
        this.items = new ItemStackHandler(kind.slots()) {
            @Override
            protected void onContentsChanged(int slot) {
                MachineBlockEntity.this.setChanged();
                contentsChanged();
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot >= kind.inputs || accepts(slot, stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return slotLimit();
            }
        };
    }

    public MachineKind kind() {
        return kind;
    }

    public ItemStackHandler items() {
        return items;
    }

    public MachineStatus status() {
        return status;
    }

    public boolean isWorking() {
        return working;
    }

    public abstract int capacity();

    public int energy() {
        return energy;
    }

    /** Avancement de 0 a 1000. */
    protected int progress() {
        return 0;
    }

    protected boolean accepts(int slot, ItemStack stack) {
        return true;
    }

    protected int slotLimit() {
        return 64;
    }

    protected void contentsChanged() {
    }

    /** Un tick de travail (serveur) : renvoie vrai si la machine a travaille. Met {@link #status} a jour. */
    protected abstract boolean work();

    // --- cycle -------------------------------------------------------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        if (machine.work()) {
            machine.restTicks = 0;
            machine.setWorking(true);
            machine.setChanged();
        } else if (machine.working && ++machine.restTicks > 10) {
            machine.setWorking(false);
        }
    }

    private void setWorking(boolean value) {
        if (working != value) {
            working = value;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        machine.lastSpin = machine.spin;
        if (machine.working) {
            machine.spin++;
            MachineEffects.tick(machine);
        }
    }

    public float spin(float partialTick) {
        return lastSpin + (spin - lastSpin) * partialTick;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        contentsChanged();
        RiftNetworks.changed(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) {
            RiftNetworks.changed(level, worldPosition);
        }
    }

    /**
     * Vide la machine sans rien lacher. Appele par Sable quand un vaisseau est assemble ou desassemble, apres la copie du bloc :
     * sans cela, {@link #dropContents} lachait les objets en plus de la copie.
     */
    @Override
    public void clearContent() {
        for (int i = 0; i < items.getSlots(); i++) {
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    /** Machine cassee : tous ses objets tombent, l'energie de sa reserve est perdue. */
    public void dropContents() {
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    // --- energie : machine consommatrice par defaut -----------------------------------------------------------------

    @Override
    public int supply() {
        return 0;
    }

    @Override
    public int demand() {
        return capacity() - energy;
    }

    @Override
    public void take(int amount) {
        energy -= amount;
        setChanged();
    }

    @Override
    public void give(int amount) {
        energy += amount;
        setChanged();
    }

    // --- automatisation -----------------------------------------------------------------------------------------------

    /** Un objet du dessous peut-il sortir de cet emplacement ? Les sorties, par defaut. */
    protected boolean canExtract(int slot) {
        return slot >= kind.inputs;
    }

    @Nullable
    public IItemHandler automation(@Nullable Direction side) {
        return side == Direction.DOWN ? new OutputSide() : new InputSide();
    }

    @Nullable
    public IFluidHandler tank() {
        return null;
    }

    private abstract class Side implements IItemHandler {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }

    private final class InputSide extends Side {
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }

        /** Un seul emplacement par objet : un ingredient en trop ne prend pas la place des autres. */
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot >= kind.inputs || !items.isItemValid(slot, stack)) {
                return false;
            }
            if (slotLimit() > 1 && items.getStackInSlot(slot).isEmpty()) {
                for (int i = 0; i < kind.inputs; i++) {
                    if (ItemStack.isSameItemSameComponents(items.getStackInSlot(i), stack)) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    private final class OutputSide extends Side {
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return canExtract(slot) ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
    }

    // --- ecran -------------------------------------------------------------------------------------------------------

    /** Valeurs propres a la machine pour l'ecran (niveau de cuve, combustible...). */
    protected int extra(int index) {
        return 0;
    }

    public ContainerData data() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> energy() & 0x7FFF;
                    case 1 -> energy() >> 15;
                    case 2 -> capacity() & 0x7FFF;
                    case 3 -> capacity() >> 15;
                    case 4 -> progress();
                    case 5 -> status.ordinal();
                    default -> extra(index - 6);
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA;
            }
        };
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(id, inventory, this, data());
    }

    // --- sauvegarde --------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", energy);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("items")) {
            energy = tag.getInt("energy");
            final CompoundTag saved = tag.getCompound("items");
            saved.putInt("Size", kind.slots());
            items.deserializeNBT(registries, saved);
        }
        if (tag.contains("working")) {
            working = tag.getBoolean("working");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        final CompoundTag tag = new CompoundTag();
        tag.putBoolean("working", working);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

}
