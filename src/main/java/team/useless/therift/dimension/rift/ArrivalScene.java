package team.useless.therift.dimension.rift;

import team.useless.therift.dimension.network.ScenePayload;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** First arrival on foot in The Rift: the camera leaves from the rift above the player, rises and shows the crash island, then the sky. */
public final class ArrivalScene {
    private static final int LENGTH = 160;
    /** Height of the bottom of the rift above the player: they do not touch it. */
    private static final double RIFT = 6;

    private ArrivalScene() {
    }

    /** @param wait length of the preceding vortex, in ticks */
    public static void play(ServerPlayer player, ScenePayload.Entry entry, int wait) {
        final Vec3 at = player.position();
        // facing the colony, to the east; without attraction, it takes nobody back
        NaturalRiftEntity.open(player.serverLevel(), at.add(0, RIFT, 0), -90, wait + 90, 0);
        final List<ScenePayload.Key> keys = List.of(
                Cinematic.key(0, at.add(-1.5, RIFT + 2.5, 0.8), at.add(1, 0.8, 0)),
                Cinematic.key(30, at.add(-3, RIFT + 3, 1.6), at.add(2, 1.5, 0)),
                Cinematic.key(80, at.add(-13, 17, 5), at.add(30, 6, 0)),
                Cinematic.key(125, at.add(-24, 30, 8), at.add(70, 14, 0)),
                Cinematic.key(LENGTH, at.add(-30, 35, 9), at.add(70, 62, 0)));
        Cinematic.play(List.of(player), Cinematic.Id.ARRIVAL, new ScenePayload(keys, LENGTH, entry, -1, false), wait);
    }
}
