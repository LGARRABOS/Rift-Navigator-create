package fr.luc.therift.dimension.api;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Publie sur {@code NeoForge.EVENT_BUS} quand un joueur vient d'entrer dans The Rift a pied, par une faille (serveur). */
public class RiftEntryEvent extends Event {
    private final ServerPlayer player;

    public RiftEntryEvent(ServerPlayer player) {
        this.player = player;
    }

    public ServerPlayer getPlayer() {
        return player;
    }
}
