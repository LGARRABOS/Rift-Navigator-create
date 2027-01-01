package team.useless.therift.navigation.compat.computercraft;

import team.useless.therift.navigation.anchor.AnchorRecord;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Common conversions to Lua values (tables = {@link Map}). */
final class LuaTables {

    private LuaTables() {
    }

    /** Record of an anchor: code, name, tier, dimension, position, owner, access. */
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

    /** "anchor", "mothership" or "connector". */
    static String kind(AnchorRecord record) {
        if (record.isConnector()) {
            return "connector";
        }
        return record.isMothership() ? "mothership" : "anchor";
    }

    /**
     * The refusal without the "Jump impossible: ..." wrapper: the reason itself (the player's message keeps its
     * wrapper).
     */
    static Component reason(Component message) {
        if (message.getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("message.therift.jump.failed")
                && tc.getArgs().length > 0 && tc.getArgs()[0] instanceof Component inner) {
            return inner;
        }
        return message;
    }

    /** Translation key of the reason (stable, for scripts), or null. */
    @Nullable
    static String reasonKey(Component reason) {
        return reason.getContents() instanceof TranslatableContents tc ? tc.getKey() : null;
    }
}
