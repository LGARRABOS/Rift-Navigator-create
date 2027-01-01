package team.useless.therift.navigation.rift;

import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.rift.Cinematic;
import team.useless.therift.dimension.rift.RiftVoice;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * First passage through a rift by ship, seen from outside: the rift forms, the ship enters it, the vortex cuts the scene. Seated passengers
 * only; those standing keep their view and the time to sit down.
 */
public final class CrossingScene {
    /** The rift pulls the ship in only at this tick, so that it is seen forming. */
    private static final int HOLD = 80;
    /** Enough for a slow ship; usually the vortex comes well before. */
    private static final int LENGTH = 190;

    private CrossingScene() {
    }

    /**
     * @param ship centre of the ship
     * @param half half-length of the ship in the direction of the rift
     */
    public static void play(ServerLevel level, List<ServerPlayer> aboard, RiftEntity rift, Vec3 ship, double half) {
        final List<ServerPlayer> players = aboard.stream().filter(p -> p.isAlive() && !p.isSpectator() && RiftPassengers.isSeated(p)
                && !RiftVoice.listening(p) && !Cinematic.seen(p, Cinematic.Id.CROSSING)).toList();
        final Vec3 n = rift.normal(), flat = n.multiply(1, 0, 1);
        if (players.isEmpty() || flat.length() < 0.5) {
            return;
        }
        final Vec3 forward = flat.normalize(), gate = rift.position();
        final double wide = rift.riftWidth() / 2 + Math.max(8, half * 0.7);
        for (int s : new int[]{1, -1}) {
            for (double up : new double[]{2, 8, 16}) {
                final Vec3 side = new Vec3(-forward.z, 0, forward.x).scale(s);
                final List<ScenePayload.Key> keys = List.of(
                        Cinematic.key(0, ship.add(forward.scale(-half - 5)).add(side.scale(wide)).add(0, up + 3, 0), gate),
                        Cinematic.key(HOLD, ship.add(side.scale(wide + 3)).add(0, up + 1, 0), gate),
                        Cinematic.key(HOLD + 40, ship.add(forward.scale(-half * 0.4)).add(side.scale(wide + 1)).add(0, up, 0), gate),
                        Cinematic.key(LENGTH, ship.add(forward.scale(-half * 0.6)).add(side.scale(wide)).add(0, up, 0), gate));
                if (Cinematic.open(level, keys) && Cinematic.open(level, keys.get(1).at(), gate)) {
                    rift.holdUntil(HOLD);
                    Cinematic.play(players, Cinematic.Id.CROSSING, new ScenePayload(keys, LENGTH, ScenePayload.Entry.FADE, -1, true), 0);
                    return;
                }
            }
        }
    }
}
