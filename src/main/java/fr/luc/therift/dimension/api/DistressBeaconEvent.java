package fr.luc.therift.dimension.api;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Publie sur {@code NeoForge.EVENT_BUS} quand la balise de detresse d'un joueur vient d'ouvrir sa faille (serveur). */
public class DistressBeaconEvent extends Event {
    private final ServerPlayer player;

    public DistressBeaconEvent(ServerPlayer player) {
        this.player = player;
    }

    public ServerPlayer getPlayer() {
        return player;
    }
}
