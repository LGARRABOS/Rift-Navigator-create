package team.useless.therift.dimension.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.Event;

/**
 * Posted on {@code NeoForge.EVENT_BUS} after each lightning strike of a rift storm (server), once the nearby rift cells
 * have been recharged. Another mod (or the navigation) can use it for its own energy stores.
 */
public class RiftStormStrikeEvent extends Event {
    private final ServerLevel level;
    private final BlockPos pos;

    public RiftStormStrikeEvent(ServerLevel level, BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    public ServerLevel getLevel() {
        return level;
    }

    /** Point of impact (air block above the ground). */
    public BlockPos getPos() {
        return pos;
    }
}
