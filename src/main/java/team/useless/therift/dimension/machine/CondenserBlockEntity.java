package team.useless.therift.dimension.machine;

import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.content.CrystalContent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.MachineContent;
import team.useless.therift.dimension.content.RiftMachineBlock;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rift condenser: captures the ambient rift in The Rift and burns dust and crystals for a large flow. When broken down
 * ({@code broken}, the one of the colony), it awaits its parts ({@link #repair}).
 */
public class CondenserBlockEntity extends MachineBlockEntity {
    private static final int CAPACITY = 8000;
    /** Parts of a repair. */
    private static final List<Repair> REPAIRS = List.of(new Repair(Items.IRON_INGOT, 4), new Repair(Items.COPPER_INGOT, 2),
            new Repair(null, 2));

    private record Repair(Item fixed, int count) {
        /** The rift crystal is not yet registered when this class loads. */
        Item item() {
            return fixed == null ? ItemContent.RIFT_CRYSTAL.get() : fixed;
        }
    }

    /** Energy left in the fuel being burnt. */
    private int burning;
    private int burningTotal = 1;
    /** Remainder of ambient flow, in 1/1200 of a mCU (the config is in CU per minute). */
    private int ambientRest;
    private final int[] repaired = new int[REPAIRS.size()];

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.CONDENSER_BE.get(), pos, state, MachineKind.CONDENSER);
    }

    public static int fuel(ItemStack stack) {
        if (stack.is(CrystalContent.RIFT_DUST.get())) {
            return 4000;
        }
        if (stack.is(ItemContent.RIFT_CRYSTAL.get())) {
            return 8000;
        }
        return stack.is(CrystalContent.EMBER_CRYSTAL.get()) ? 1000 : 0;
    }

    private boolean broken() {
        return getBlockState().getValue(RiftMachineBlock.Condenser.BROKEN);
    }

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return fuel(stack) > 0;
    }

    @Override
    protected boolean work() {
        if (broken()) {
            status = MachineStatus.BROKEN;
            return false;
        }
        final int ambient = ambient();
        energy = Math.min(CAPACITY, energy + ambient);
        final int room = CAPACITY - energy;
        if (burning <= 0 && room > 0) {
            final int fuel = fuel(items.getStackInSlot(0));
            if (fuel > 0) {
                items.extractItem(0, 1, false);
                burning = burningTotal = fuel;
            }
        }
        final int burnt = Math.min(room, Math.min(burning, DimensionConfig.perTick(DimensionConfig.CONDENSER_BURN)));
        burning -= burnt;
        energy += burnt;
        final boolean flows = inRift();
        status = burnt > 0 ? MachineStatus.WORKING : energy >= CAPACITY ? MachineStatus.FULL
                : flows ? MachineStatus.AMBIENT : MachineStatus.NO_FLOW;
        if (ambient > 0) {
            setChanged();
        }
        return burnt > 0;
    }

    private boolean inRift() {
        return RiftWorld.isRift(level);
    }

    private int ambient() {
        if (!inRift()) {
            return 0;
        }
        double perMinute = DimensionConfig.CONDENSER_AMBIENT.get();
        if (level.getBiome(worldPosition).is(RiftWorld.CRYSTAL_FIELDS)) {
            perMinute *= DimensionConfig.CONDENSER_CRYSTAL_FACTOR.get();
        }
        ambientRest += (int) Math.round(perMinute * 1000);
        final int whole = ambientRest / 1200;
        ambientRest %= 1200;
        return whole;
    }

    @Override
    public int supply() {
        return broken() ? 0 : energy;
    }

    @Override
    public int demand() {
        return 0;
    }

    @Override
    protected int extra(int index) {
        return index == 0 ? burning * 1000 / burningTotal : 0;
    }

    // --- repair --------------------------------------------------------------------------------------------------

    /** Puts into the broken machine what the player holds, if it is a useful part, and says what is missing. */
    public void repair(Player player, ItemStack held) {
        for (int i = 0; i < repaired.length; i++) {
            final Repair part = REPAIRS.get(i);
            if (held.is(part.item()) && repaired[i] < part.count()) {
                final int used = Math.min(held.getCount(), part.count() - repaired[i]);
                repaired[i] += used;
                held.consume(used, player);
                setChanged();
            }
        }
        final MutableComponent missing = Component.empty();
        boolean done = true;
        for (int i = 0; i < repaired.length; i++) {
            final int left = REPAIRS.get(i).count() - repaired[i];
            if (left > 0) {
                missing.append(done ? "" : ", ").append(left + " x ").append(REPAIRS.get(i).item().getDescription());
                done = false;
            }
        }
        if (!done) {
            player.displayClientMessage(Component.translatable("machine.therift.condenser.missing", missing), true);
            return;
        }
        java.util.Arrays.fill(repaired, 0);
        level.setBlock(worldPosition, getBlockState().setValue(RiftMachineBlock.Condenser.BROKEN, false), 3);
        level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.ANVIL_USE, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.2f);
        player.displayClientMessage(Component.translatable("machine.therift.condenser.repaired"), true);
        if (player instanceof net.minecraft.server.level.ServerPlayer mechanic) {
            team.useless.therift.dimension.progress.Milestones.award(mechanic, "life/condenser");
        }
    }

    /** Assembly into a ship: the parts already fitted are in the copy, like the inventory. */
    @Override
    public void clearContent() {
        super.clearContent();
        java.util.Arrays.fill(repaired, 0);
    }

    @Override
    public void dropContents() {
        super.dropContents();
        for (int i = 0; i < repaired.length; i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    new ItemStack(REPAIRS.get(i).item(), repaired[i]));
            repaired[i] = 0;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("burning", burning);
        tag.putInt("burning_total", burningTotal);
        tag.putInt("ambient_rest", ambientRest);
        // copy: otherwise the tag would keep the array itself, emptied at once by clearContent during an assembly
        tag.putIntArray("repaired", repaired.clone());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burning = tag.getInt("burning");
        burningTotal = Math.max(1, tag.getInt("burning_total"));
        ambientRest = tag.getInt("ambient_rest");
        final int[] saved = tag.getIntArray("repaired");
        System.arraycopy(saved, 0, repaired, 0, Math.min(saved.length, repaired.length));
    }
}
