package fr.luc.therift.navigation.warp;

import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Reconnexion apres un changement de monde. A chaque sauvegarde, Sable note ou se tient un joueur a bord d'un vaisseau,
 * dans les donnees du monde ou il est ; mais a la connexion il ne lit que celles de l'Overworld. Un joueur sauvegarde a
 * bord dans l'Overworld, puis deconnecte a bord dans un autre monde (saut, naufrage), revenait donc a ses anciennes
 * coordonnees, le plus souvent dans le vide. On oublie le point du monde quitte.
 */
public final class LoginPoints {

    private LoginPoints() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                final ServerLevel left = player.server.getLevel(event.getFrom());
                if (left != null) {
                    SubLevelTrackingPointSavedData.getOrLoad(left).removeTrackingPoint(player.getUUID());
                }
            }
        });
    }
}
