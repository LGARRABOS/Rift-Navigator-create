package team.useless.therift.dimension.api;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Posted on {@code NeoForge.EVENT_BUS} when a player has just entered The Rift on foot, through a rift (server). */
public class RiftEntryEvent extends Event {
    private final ServerPlayer player;

    public RiftEntryEvent(ServerPlayer player) {
        this.player = player;
    }

    public ServerPlayer getPlayer() {
        return player;
    }
}
