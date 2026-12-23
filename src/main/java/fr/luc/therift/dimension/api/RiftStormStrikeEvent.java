package fr.luc.therift.dimension.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.Event;

/**
 * Publie sur {@code NeoForge.EVENT_BUS} apres chaque eclair d'une tempete de faille (serveur), une fois les cellules de
 * faille proches rechargees. Un autre mod (ou la navigation) peut s'en servir pour ses propres reserves d'energie.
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

    /** Point d'impact (bloc d'air au-dessus du sol). */
    public BlockPos getPos() {
        return pos;
    }
}
