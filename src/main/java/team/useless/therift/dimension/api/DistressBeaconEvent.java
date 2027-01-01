package team.useless.therift.dimension.api;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Posted on {@code NeoForge.EVENT_BUS} when a player's distress beacon has just opened its rift (server). */
public class DistressBeaconEvent extends Event {
    private final ServerPlayer player;

    public DistressBeaconEvent(ServerPlayer player) {
        this.player = player;
    }

    public ServerPlayer getPlayer() {
        return player;
    }
}
