package team.useless.therift.navigation.compat.computercraft;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import team.useless.therift.navigation.content.FlywheelBearingBlockEntity;

import javax.annotation.Nullable;

/** Peripheral {@code flywheel_bearing}: flywheel bearing (read only; release stays with redstone). */
public class FlywheelPeripheral implements IPeripheral {

    private final FlywheelBearingBlockEntity bearing;

    FlywheelPeripheral(FlywheelBearingBlockEntity bearing) {
        this.bearing = bearing;
    }

    @Override
    public String getType() {
        return "flywheel_bearing";
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof FlywheelPeripheral p && p.bearing == bearing;
    }

    @Override
    public Object getTarget() {
        return bearing;
    }

    /** Stored energy, in SU·s. */
    @LuaFunction(mainThread = true)
    public final double getStored() {
        return bearing.stored();
    }

    /** Storage capacity, in SU·s (masses x {@code flywheel.storagePerMass}). */
    @LuaFunction(mainThread = true)
    public final double getCapacity() {
        return bearing.storageCapacity();
    }

    @LuaFunction(mainThread = true)
    public final int getMasses() {
        return bearing.masses();
    }

    /** True while releasing (redstone signal). */
    @LuaFunction(mainThread = true)
    public final boolean isReleasing() {
        return bearing.isReleasing();
    }

    /** Maximum output power when releasing, in SU. */
    @LuaFunction(mainThread = true)
    public final double getMaxOutput() {
        return bearing.maxOutput();
    }
}
