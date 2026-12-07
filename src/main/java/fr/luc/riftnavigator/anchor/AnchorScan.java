package fr.luc.riftnavigator.anchor;

import dev.ryanhcode.sable.Sable;
import fr.luc.riftnavigator.jump.JumpService;
import fr.luc.riftnavigator.network.AnchorScanPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Scan avant la pose d'une ancre (accroupi, clic droit avec l'ancre en main) : verifie l'emplacement et renvoie
 * au client le volume du portail d'arrivee, a la hauteur par defaut, et quatre voyants.
 * <ul>
 *     <li>Espace libre : un volume de la taille maximale du portail du tier (15 ou 41 blocs de cote) sur
 *     32 blocs de haut, centre sur le point d'ouverture.</li>
 *     <li>Plafond et limites : dimension autorisee, place sous le plafond (Nether) ou le haut du monde.</li>
 *     <li>Ancres voisines : aucune autre ancre plus pres que l'espacement minimal.</li>
 *     <li>Chunks : tout le volume est charge (sinon l'espace ne peut pas etre verifie).</li>
 * </ul>
 */
public final class AnchorScan {

    /** Cote maximal du portail d'arrivee, par tier. */
    public static int portalWidth(int tier) {
        return tier >= 2 ? 41 : 15;
    }

    /** Hauteur du volume controle. */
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
            limits = "message.riftnavigator.anchor.on_ship";
        } else if (!dimensionOk) {
            limits = "status.riftnavigator.scan.dimension";
        } else if (!heightOk) {
            limits = "status.riftnavigator.scan.too_high";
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
