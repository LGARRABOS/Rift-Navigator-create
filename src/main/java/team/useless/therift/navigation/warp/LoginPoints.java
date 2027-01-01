package team.useless.therift.navigation.warp;

import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Reconnection after a change of world. At each save, Sable notes where a player aboard a ship is, in the data of the
 * world they are in; but on login it reads only those of the Overworld. A player saved aboard in the Overworld, then
 * disconnected aboard in another world (jump, shipwreck), therefore came back at their old coordinates, most often in
 * the void. We forget the point of the world left behind.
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
