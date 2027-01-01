package team.useless.therift.dimension.temple;

import team.useless.therift.dimension.rift.RiftVoice;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Climb up the chimney (asked by the team, 27 December 2026: too long on foot): whoever arrives at its foot through the passage sees the climb, and
 * ends up one turn below the summit. Whoever comes back down from the summit on foot is not sent back up: they must have gone through the passage
 * again.
 */
final class TempleClimb {
    private static final double INSIDE = 6.4;

    private static final Set<UUID> COMING = new HashSet<>();
    /** Player to server tick when the screen is black. */
    private static final Map<UUID, Integer> LIFTED = new HashMap<>();

    private TempleClimb() {
    }

    static void forget() {
        COMING.clear();
        LIFTED.clear();
    }

    static void tick(ServerLevel level) {
        final BlockPos foot = TempleLayout.get().foot;
        final int now = level.getServer().getTickCount();
        for (UUID id : List.copyOf(LIFTED.keySet())) {
            if (!(level.getPlayerByUUID(id) instanceof ServerPlayer p) || !p.isAlive()) {
                LIFTED.remove(id);
            } else if (now >= LIFTED.get(id) || !RiftVoice.frozen(p)) {
                LIFTED.remove(id);
                place(level, p);
            }
        }
        if (now % 2 != 0) {
            return;
        }
        for (ServerPlayer p : level.players()) {
            final double x = p.getX() - foot.getX() - 0.5, z = p.getZ() - foot.getZ() - 0.5, y = p.getY() - foot.getY();
            if (p.isSpectator() || !p.isAlive() || y < -1 || y > 5 || Math.abs(x) > 8 || z > 24) {
                COMING.remove(p.getUUID());
            } else if (z > 9 && Math.abs(x) < 3) {
                COMING.add(p.getUUID());
            } else if (Math.hypot(x, z) < INSIDE && p.onGround() && COMING.contains(p.getUUID()) && !RiftVoice.frozen(p)) {
                COMING.remove(p.getUUID());
                LIFTED.put(p.getUUID(), now + TempleScene.climb(p));
            }
        }
    }

    /** One turn of stairs below the summit, facing upwards. */
    private static void place(ServerLevel level, ServerPlayer player) {
        final BlockPos to = TempleLayout.get().landing;
        player.stopRiding();
        player.resetFallDistance();
        player.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 0);
        player.setDeltaMovement(Vec3.ZERO);
    }
}
