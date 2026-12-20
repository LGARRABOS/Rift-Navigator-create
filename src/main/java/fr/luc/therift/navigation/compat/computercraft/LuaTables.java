package fr.luc.therift.navigation.compat.computercraft;

import fr.luc.therift.navigation.anchor.AnchorRecord;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Conversions communes vers des valeurs Lua (tables = {@link Map}). */
final class LuaTables {

    private LuaTables() {
    }

    /** Fiche d'une ancre : code, nom, tier, dimension, position, proprietaire, acces. */
    static Map<String, Object> anchor(AnchorRecord record) {
        final Map<String, Object> table = new LinkedHashMap<>();
        table.put("code", record.code);
        table.put("name", record.name);
        table.put("tier", record.tier);
        table.put("kind", kind(record));
        table.put("dimension", record.dimension.location().toString());
        table.put("x", record.pos.getX());
        table.put("y", record.pos.getY());
        table.put("z", record.pos.getZ());
        table.put("owner", record.ownerName);
        table.put("access", record.access.name().toLowerCase(java.util.Locale.ROOT));
        return table;
    }

    /** « anchor », « mothership » ou « connector ». */
    static String kind(AnchorRecord record) {
        if (record.isConnector()) {
            return "connector";
        }
        return record.isMothership() ? "mothership" : "anchor";
    }

    /**
     * Le refus sans l'enveloppe « Saut impossible : ... » : le motif lui-meme (le message du joueur garde son
     * enveloppe).
     */
    static Component reason(Component message) {
        if (message.getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("message.therift.jump.failed")
                && tc.getArgs().length > 0 && tc.getArgs()[0] instanceof Component inner) {
            return inner;
        }
        return message;
    }

    /** Cle de traduction du motif (stable, pour les scripts), ou null. */
    @Nullable
    static String reasonKey(Component reason) {
        return reason.getContents() instanceof TranslatableContents tc ? tc.getKey() : null;
    }
}
