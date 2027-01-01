package team.useless.therift.navigation.compat.computercraft;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.content.AnchorHolder;
import team.useless.therift.navigation.content.ConnectorAnchorBlockEntity;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;

/**
 * Peripheral {@code rift_anchor}: T1/T2, mothership and connector anchors. Read only: access cannot be set from a
 * computer (otherwise the owner's protection would be bypassed).
 */
public class AnchorPeripheral implements IPeripheral {

    private final AnchorHolder anchor;

    AnchorPeripheral(AnchorHolder anchor) {
        this.anchor = anchor;
    }

    @Override
    public String getType() {
        return "rift_anchor";
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof AnchorPeripheral p && p.anchor == anchor;
    }

    @Override
    public Object getTarget() {
        return anchor;
    }

    @LuaFunction(mainThread = true)
    @Nullable
    public final String getCode() {
        final AnchorRecord record = anchor.record();
        return record == null ? null : record.code;
    }

    @LuaFunction(mainThread = true)
    @Nullable
    public final String getName() {
        final AnchorRecord record = anchor.record();
        return record == null ? null : record.name;
    }

    /** 1, 2, 3 (mothership) or 4 (connector). */
    @LuaFunction(mainThread = true)
    public final int getTier() {
        return anchor.tier();
    }

    @LuaFunction(mainThread = true)
    @Nullable
    public final String getOwner() {
        final AnchorRecord record = anchor.record();
        return record == null || record.ownerName.isEmpty() ? null : record.ownerName;
    }

    /** "public" or "private". */
    @LuaFunction(mainThread = true)
    @Nullable
    public final String getAccessMode() {
        final AnchorRecord record = anchor.record();
        return record == null ? null : record.access.name().toLowerCase(Locale.ROOT);
    }

    /** Arrival height above the anchor, in blocks. */
    @LuaFunction(mainThread = true)
    public final int getHeight() {
        final AnchorRecord record = anchor.record();
        return record == null ? 0 : record.height;
    }

    /** Connector anchor: a ship is docked to it (or approaching). Always false for the other anchors. */
    @LuaFunction(mainThread = true)
    public final boolean isOccupied() {
        return anchor instanceof ConnectorAnchorBlockEntity connector && connector.isOccupied();
    }

    /** Full record (code, name, tier, kind, dimension, x, y, z, owner, access), or nil if the anchor is not registered. */
    @LuaFunction(mainThread = true)
    @Nullable
    public final Map<String, Object> getInfo() {
        final AnchorRecord record = anchor.record();
        return record == null ? null : LuaTables.anchor(record);
    }
}
