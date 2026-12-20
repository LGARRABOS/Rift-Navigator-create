package fr.luc.therift.navigation.compat.computercraft;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.content.RiftCellItem;
import fr.luc.therift.navigation.content.RiftGeneratorBlockEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Peripherique {@code rift_generator} : cellules et charge en rotation du generateur de faille (lecture seule). */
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

    /** Charge en rotation : {@code stored} et {@code required} en SU·s, {@code fraction} de 0 a 1 (0 hors charge). */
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

    /** Ancre visee par la charge en cours : {@code code} et {@code name}, ou nil. */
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

    /** Cellules : {@code cells} (logements occupes), {@code slots}, {@code charge} et {@code capacity} en UC. */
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

    /** Vitesse de l'arbre, en tr/min (signee). */
    @LuaFunction(mainThread = true)
    public final double getSpeed() {
        return generator.getSpeed();
    }
}
