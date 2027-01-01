package team.useless.therift.navigation.content;

import dev.ryanhcode.sable.Sable;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Menu of the navigation console. It has no slots: it serves to synchronise the state of the ship's generator (charge,
 * rotation, cells). The list of anchors arrives separately, through {@link
 * team.useless.therift.navigation.network.ConsoleViewPayload}.
 */
public class ConsoleMenu extends AbstractContainerMenu {

    public static final int DATA_CHARGING = 0;
    /** Progress of the charge, per thousand. */
    public static final int DATA_PROGRESS = 1;
    /** Rotation speed of the generator, in rpm (absolute value). */
    public static final int DATA_SPEED = 2;
    /** 1 if the generator's kinetic network is overstressed. */
    public static final int DATA_OVERSTRESSED = 3;
    /** Total charge of the generator's cells, in units. */
    public static final int DATA_CELLS = 4;
    /** 1 if the ship has a generator. */
    public static final int DATA_HAS_GENERATOR = 5;
    public static final int DATA_COUNT = 6;

    private final BlockPos pos;
    @Nullable
    private final RiftConsoleBlockEntity console;
    private final ContainerData data;
    @Nullable
    private RiftGeneratorBlockEntity generator;
    private int lookupTimer;

    /** Client side. */
    public ConsoleMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(RiftContent.CONSOLE_MENU.get(), id);
        this.pos = buf.readBlockPos();
        this.console = null;
        this.data = new SimpleContainerData(DATA_COUNT);
        addDataSlots(data);
    }

    /** Server side. */
    public ConsoleMenu(int id, Inventory inventory, RiftConsoleBlockEntity console) {
        super(RiftContent.CONSOLE_MENU.get(), id);
        this.pos = console.getBlockPos();
        this.console = console;
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                final RiftGeneratorBlockEntity g = generator;
                if (g == null || g.isRemoved()) {
                    return 0;
                }
                return switch (index) {
                    case DATA_CHARGING -> g.isCharging() ? 1 : 0;
                    case DATA_PROGRESS -> g.chargeRequired() <= 0 ? 0
                            : (int) Math.min(1000, g.chargeStored() * 1000 / g.chargeRequired());
                    case DATA_SPEED -> (int) Math.min(Short.MAX_VALUE, Math.abs(g.getTheoreticalSpeed()));
                    case DATA_OVERSTRESSED -> g.isOverStressed() ? 1 : 0;
                    case DATA_CELLS -> g.totalCharge();
                    case DATA_HAS_GENERATOR -> 1;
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
        };
        addDataSlots(data);
    }

    @Override
    public void broadcastChanges() {
        // The generator can be placed, broken or moved to another world (jump): it is searched for again every second.
        if (console != null && (generator == null || generator.isRemoved() || --lookupTimer <= 0)) {
            lookupTimer = 20;
            generator = JumpService.inspect(console).generator();
        }
        super.broadcastChanges();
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

    /** Charge of the generator's cells, in units. */
    public int cells() {
        return data.get(DATA_CELLS);
    }

    public boolean hasGenerator() {
        return data.get(DATA_HAS_GENERATOR) != 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (console == null) {
            return true;
        }
        if (console.isRemoved() || console.getLevel() != player.level()) {
            return false;
        }
        return Sable.HELPER.distanceSquaredWithSubLevels(player.level(), player.getEyePosition(),
                Vec3.atCenterOf(pos)) <= 10.0 * 10.0;
    }
}
