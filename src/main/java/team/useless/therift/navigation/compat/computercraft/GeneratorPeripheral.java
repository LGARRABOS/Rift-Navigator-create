package team.useless.therift.navigation.compat.computercraft;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Peripheral {@code rift_generator}: cells and charging by rotation of the rift generator (read only). */
public class GeneratorPeripheral implements IPeripheral {

    private final RiftGeneratorBlockEntity generator;

    GeneratorPeripheral(RiftGeneratorBlockEntity generator) {
        this.generator = generator;
    }

    @Override
    public String getType() {
        return "rift_generator";
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof GeneratorPeripheral p && p.generator == generator;
    }

    @Override
    public Object getTarget() {
        return generator;
    }

    @LuaFunction(mainThread = true)
    public final boolean isCharging() {
        return generator.isCharging();
    }

    /**
     * Charging by rotation: {@code stored} and {@code required} in SU·s, {@code fraction} from 0 to 1 (0 when not
     * charging).
     */
    @LuaFunction(mainThread = true)
    public final Map<String, Object> getCharge() {
        final Map<String, Object> table = new LinkedHashMap<>();
        final double required = generator.isCharging() ? generator.chargeRequired() : 0;
        final double stored = generator.isCharging() ? generator.chargeStored() : 0;
        table.put("charging", generator.isCharging());
        table.put("stored", stored);
        table.put("required", required);
        table.put("fraction", required <= 0 ? 0.0 : Math.min(1.0, stored / required));
        return table;
    }

    /** Anchor targeted by the charge in progress: {@code code} and {@code name}, or nil. */
    @LuaFunction(value = "getTarget", mainThread = true)
    @Nullable
    public final Map<String, Object> getChargeTarget() {
        if (!generator.isCharging() || generator.chargeTarget() == null || generator.getLevel() == null
                || generator.getLevel().getServer() == null) {
            return null;
        }
        final AnchorRecord record = AnchorRegistry.get(generator.getLevel().getServer()).get(generator.chargeTarget());
        return record == null ? null : LuaTables.anchor(record);
    }

    /** Cells: {@code cells} (slots taken), {@code slots}, {@code charge} and {@code capacity} in units. */
    @LuaFunction(mainThread = true)
    public final Map<String, Object> getCells() {
        int cells = 0;
        for (int i = 0; i < generator.cells().getSlots(); i++) {
            final ItemStack stack = generator.cells().getStackInSlot(i);
            if (stack.getItem() instanceof RiftCellItem) {
                cells++;
            }
        }
        final Map<String, Object> table = new LinkedHashMap<>();
        table.put("cells", cells);
        table.put("slots", generator.cells().getSlots());
        table.put("charge", generator.totalCharge());
        table.put("capacity", generator.totalCapacity());
        return table;
    }

    /** Speed of the shaft, in rpm (signed). */
    @LuaFunction(mainThread = true)
    public final double getSpeed() {
        return generator.getSpeed();
    }
}
