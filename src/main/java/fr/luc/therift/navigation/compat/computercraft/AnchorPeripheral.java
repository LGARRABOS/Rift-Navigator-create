package fr.luc.therift.navigation.compat.computercraft;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.content.AnchorHolder;
import fr.luc.therift.navigation.content.ConnectorAnchorBlockEntity;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;

/**
 * Peripherique {@code rift_anchor} : ancres T1/T2, de vaisseau-mere et connecteur. Lecture seule : l'acces ne se
 * regle pas depuis un ordinateur (sinon on contournerait la protection du proprietaire).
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

    /** 1, 2, 3 (vaisseau-mere) ou 4 (connecteur). */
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

    /** « public » ou « private ». */
    @LuaFunction(mainThread = true)
    @Nullable
    public final String getAccessMode() {
        final AnchorRecord record = anchor.record();
        return record == null ? null : record.access.name().toLowerCase(Locale.ROOT);
    }

    /** Hauteur d'arrivee au-dessus de l'ancre, en blocs. */
    @LuaFunction(mainThread = true)
    public final int getHeight() {
        final AnchorRecord record = anchor.record();
        return record == null ? 0 : record.height;
    }

    /** Ancre connecteur : un vaisseau y est amarre (ou en approche). Toujours false pour les autres ancres. */
    @LuaFunction(mainThread = true)
    public final boolean isOccupied() {
        return anchor instanceof ConnectorAnchorBlockEntity connector && connector.isOccupied();
    }

    /** Fiche complete (code, name, tier, kind, dimension, x, y, z, owner, access), ou nil si l'ancre n'est pas inscrite. */
    @LuaFunction(mainThread = true)
    @Nullable
    public final Map<String, Object> getInfo() {
        final AnchorRecord record = anchor.record();
        return record == null ? null : LuaTables.anchor(record);
    }
}
