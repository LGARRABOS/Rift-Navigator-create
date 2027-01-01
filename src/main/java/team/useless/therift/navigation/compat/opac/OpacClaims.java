package team.useless.therift.navigation.compat.opac;

import net.minecraft.server.level.ServerLevel;
import xaero.pac.common.server.api.OpenPACServerAPI;

import java.util.UUID;

/**
 * Open Parties and Claims (optional): is this player allowed to build in this chunk? This class is loaded only if the mod
 * is present (see {@link team.useless.therift.navigation.protection.ZoneProtection}).
 */
public final class OpacClaims {

    private OpacClaims() {
    }

    /** False after a first linkage error (version of OPaC without this API): we do not insist. */
    private static boolean available = true;

    public static boolean mayBuild(ServerLevel level, UUID player, int chunkX, int chunkZ) {
        if (!available) {
            return true;
        }
        try {
            final OpenPACServerAPI api = OpenPACServerAPI.get(level.getServer());
            if (api == null) {
                return true;
            }
            return api.getChunkProtection().hasChunkAccess(player, level.dimension().location(), chunkX, chunkZ);
        } catch (LinkageError e) {
            available = false;
            team.useless.therift.TheRift.LOGGER.warn("Open Parties and Claims : API incompatible ({}), seul le "
                    + "controle generique des zones protegees reste actif", e.toString());
            return true;
        }
    }
}
