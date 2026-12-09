package fr.luc.riftnavigator.compat.opac;

import net.minecraft.server.level.ServerLevel;
import xaero.pac.common.server.api.OpenPACServerAPI;

import java.util.UUID;

/**
 * Open Parties and Claims (optionnel) : ce joueur a-t-il le droit de construire dans ce tronçon ?
 * Cette classe n'est chargee que si le mod est present (voir {@link fr.luc.riftnavigator.protection.ZoneProtection}).
 */
public final class OpacClaims {

    private OpacClaims() {
    }

    /** Faux apres une premiere erreur d'edition de liens (version d'OPaC sans cette API) : on n'insiste pas. */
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
            fr.luc.riftnavigator.RiftNavigator.LOGGER.warn("Open Parties and Claims : API incompatible ({}), seul le "
                    + "controle generique des zones protegees reste actif", e.toString());
            return true;
        }
    }
}
