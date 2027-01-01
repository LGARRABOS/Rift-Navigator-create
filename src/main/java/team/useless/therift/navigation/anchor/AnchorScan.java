package team.useless.therift.navigation.anchor;

import dev.ryanhcode.sable.Sable;
import team.useless.therift.navigation.jump.JumpService;
import team.useless.therift.navigation.network.AnchorScanPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Scan before placing an anchor (sneaking, right click with the anchor in hand): checks the spot and returns to the
 * client the volume of the arrival portal, at the default height, and four indicators.
 * <ul>
 * <li>Free space: a volume of the maximum size of the tier's portal (15 or 41 blocks a side) by 32 blocks high, centred
 * on the opening point.</li>
 * <li>Ceiling and limits: dimension allowed, room under the ceiling (Nether) or the top of the world.</li>
 * <li>Neighbouring anchors: no other anchor closer than the minimum spacing.</li>
 * <li>Chunks: the whole volume is loaded (otherwise the space cannot be checked).</li>
 * </ul>
 */
public final class AnchorScan {

    /** Maximum side of the arrival portal, per tier. */
    public static int portalWidth(int tier) {
        return tier >= 2 ? 41 : 15;
    }

    /** Height of the checked volume. */
    public static final int PORTAL_DEPTH = 32;

    private AnchorScan() {
    }

    public static AnchorScanPayload scan(ServerLevel level, BlockPos pos, int tier) {
        final int width = portalWidth(tier);
        final boolean onShip = Sable.HELPER.isInPlotGrid(level, pos);
        final boolean dimensionOk = AnchorRules.dimensionAllowed(level.dimension());
        final int maxHeight = Math.min(AnchorRules.MAX_HEIGHT, AnchorRules.maxArrivalY(level) - pos.getY());
        final boolean heightOk = maxHeight >= AnchorRules.MIN_HEIGHT;
        final int height = heightOk ? Math.min(AnchorRules.DEFAULT_HEIGHT, maxHeight) : AnchorRules.DEFAULT_HEIGHT;
        final int arrivalY = pos.getY() + height;

        final String limits;
        if (onShip) {
            limits = "message.therift.anchor.on_ship";
        } else if (!dimensionOk) {
            limits = "status.therift.scan.dimension";
        } else if (!heightOk) {
            limits = "status.therift.scan.too_high";
        } else {
            limits = "";
        }

        final AnchorRecord near = AnchorRegistry.get(level.getServer())
                .nearby(level.dimension(), pos, AnchorRules.minSpacing(), null);
        final String nearName = near == null ? "" : near.name + " (" + near.code + ")";
        final int nearDistance = near == null ? 0 : (int) Math.sqrt(near.pos.distSqr(pos));

        final Vec3 center = new Vec3(pos.getX() + 0.5, arrivalY + 0.5, pos.getZ() + 0.5);
        final int half = width / 2;
        final boolean loaded = level.hasChunksAt(
                BlockPos.containing(center.x - half, center.y, center.z - half),
                BlockPos.containing(center.x + half, center.y, center.z + half));
        int space = AnchorScanPayload.SPACE_UNKNOWN;
        BlockPos obstacle = BlockPos.ZERO;
        if (loaded) {
            final BlockPos found = JumpService.findObstacle(level, center, width - 2, PORTAL_DEPTH - 2, width - 2);
            if (found == null) {
                space = AnchorScanPayload.SPACE_FREE;
            } else {
                space = AnchorScanPayload.SPACE_BLOCKED;
                obstacle = found;
            }
        }
        return new AnchorScanPayload(pos, tier, arrivalY, width, PORTAL_DEPTH, space, obstacle, limits,
                nearName, nearDistance, AnchorRules.minSpacing(), loaded);
    }
}
