package team.useless.therift.navigation.anchor;

import team.useless.therift.navigation.RiftConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;


/**
 * Game rules of the anchors. The balance settings are in {@link RiftConfig}; the geometric limits (heights, ceiling)
 * are fixed.
 */
public final class AnchorRules {

    public static final int MIN_HEIGHT = 20;
    /** Minimum height above the bounding box of a mothership (avoids a collision on arrival). */
    public static final int MOTHERSHIP_MIN_HEIGHT = 30;
    /** Without news of a mothership anchor for this delay (ticks), it is considered absent. */
    public static final int MOTHERSHIP_STALE_TICKS = 100;
    public static final int MAX_HEIGHT = 150;
    public static final int DEFAULT_HEIGHT = 100;
    /** Opening ceiling in a dimension with a bedrock ceiling (Nether). */
    public static final int CEILING_DIMENSION_MAX_Y = 120;
    /** Margin below the maximum height of the world. */
    public static final int WORLD_TOP_MARGIN = 16;
    public static final int MAX_NAME_LENGTH = 32;

    private AnchorRules() {
    }

    /** Dimension in the config's whitelist? */
    public static boolean dimensionAllowed(ResourceKey<Level> dimension) {
        return RiftConfig.ALLOWED_DIMENSIONS.get().contains(dimension.location().toString());
    }

    /** Minimum distance between two anchors of the same dimension. */
    public static int minSpacing() {
        return RiftConfig.ANCHOR_SPACING.get();
    }

    /** Maximum range of a jump, in Overworld-equivalent blocks ({@code Integer.MAX_VALUE} without a limit). */
    public static int maxRange() {
        final int limit = RiftConfig.RANGE_LIMIT.get();
        return limit == 0 ? Integer.MAX_VALUE : limit;
    }

    /** Cooldown after a jump, in ticks. */
    public static int cooldownTicks() {
        return RiftConfig.COOLDOWN_SECONDS.get() * 20;
    }

    /** Maximum altitude of the centre of the arrival portal in this world. */
    public static int maxArrivalY(ServerLevel level) {
        if (level.dimensionType().hasCeiling()) {
            return CEILING_DIMENSION_MAX_Y;
        }
        return level.getMaxBuildHeight() - WORLD_TOP_MARGIN;
    }

    /** Maximum height that can be set for an anchor (may be lower than MIN_HEIGHT: unusable anchor). */
    public static int maxHeight(MinecraftServer server, AnchorRecord record) {
        final ServerLevel level = server.getLevel(record.dimension);
        if (level == null) {
            return MAX_HEIGHT;
        }
        return Math.min(MAX_HEIGHT, maxArrivalY(level) - record.baseY());
    }

    /** Minimum height that can be set: 30 above a mothership, 20 otherwise. */
    public static int minHeight(AnchorRecord record) {
        return record.isMothership() ? MOTHERSHIP_MIN_HEIGHT : MIN_HEIGHT;
    }

    /** Mothership anchor without recent news: ship unloaded, disassembled or destroyed. */
    public static boolean mothershipMissing(MinecraftServer server, AnchorRecord record) {
        return record.isMothership() && (record.lastSeen < 0
                || server.overworld().getGameTime() - record.lastSeen > MOTHERSHIP_STALE_TICKS);
    }

    /** Effective height, brought within the limits; -1 if the anchor is too high to open a portal. */
    public static int effectiveHeight(MinecraftServer server, AnchorRecord record) {
        final int max = maxHeight(server, record);
        final int min = minHeight(record);
        if (max < min) {
            return -1;
        }
        return Math.max(min, Math.min(record.height, max));
    }

    public static String cleanName(String name) {
        String clean = name.replaceAll("\\p{Cntrl}", "").strip();
        if (clean.length() > MAX_NAME_LENGTH) {
            clean = clean.substring(0, MAX_NAME_LENGTH);
        }
        return clean;
    }
}
