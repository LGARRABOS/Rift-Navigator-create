package fr.luc.therift.navigation.compat.computercraft;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import fr.luc.therift.navigation.content.FlywheelBearingBlockEntity;

import javax.annotation.Nullable;

/** Peripherique {@code flywheel_bearing} : palier de volant d'inertie (lecture seule ; la restitution reste a la redstone). */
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

    /** Energie stockee, en SU·s. */
    @LuaFunction(mainThread = true)
    public final double getStored() {
        return bearing.stored();
    }

    /** Capacite de stockage, en SU·s (masses x {@code flywheel.storagePerMass}). */
    @LuaFunction(mainThread = true)
    public final double getCapacity() {
        return bearing.storageCapacity();
    }

    @LuaFunction(mainThread = true)
    public final int getMasses() {
        return bearing.masses();
    }

    /** Vrai pendant la restitution (signal redstone). */
    @LuaFunction(mainThread = true)
    public final boolean isReleasing() {
        return bearing.isReleasing();
    }

    /** Puissance de sortie maximale en restitution, en SU. */
    @LuaFunction(mainThread = true)
    public final double getMaxOutput() {
        return bearing.maxOutput();
    }
}
