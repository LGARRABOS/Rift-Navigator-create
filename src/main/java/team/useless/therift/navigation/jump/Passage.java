package team.useless.therift.navigation.jump;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.dimension.network.PassagePayload;
import team.useless.therift.navigation.warp.ShipGroup;
import team.useless.therift.navigation.rift.RiftPassengers;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Going through a rift on the player's side (replaces subspace, asked by the team on 19 December 2026): just before the
 * jump, the players aboard are told; their client covers the jump with the vortex ({@code client/RiftPassage}) instead
 * of Minecraft's loading screen. The vortex lasts at least {@link #minMillis(int)}, more if the arrival world takes
 * longer to load.
 */
public final class Passage {

    private Passage() {
    }

    /**
     * Minimum duration of the vortex for a given distance, in milliseconds (section {@code passage} of the config).
     */
    public static int minMillis(int distance) {
        final double seconds = Math.min(RiftConfig.PASSAGE_MAX_SECONDS.get(),
                RiftConfig.PASSAGE_MIN_SECONDS.get() + RiftConfig.PASSAGE_SECONDS_PER_1000.get() * distance / 1000.0);
        return (int) Math.round(seconds * 1000.0);
    }

    /** Tells a player they are about to go through a rift. */
    public static void announce(ServerPlayer player, int distance, boolean otherLevel) {
        final int millis = minMillis(distance);
        team.useless.therift.TheRift.LOGGER.info("Passage de {} : {} blocs, vortex {} ms au moins",
                player.getName().getString(), distance, millis);
        PacketDistributor.sendToPlayer(player, new PassagePayload(millis, otherLevel, false));
    }

    /** Tells the players aboard the jumping ship; returns their number. */
    public static int announce(ServerLevel level, ServerSubLevel ship, int distance, boolean otherLevel) {
        final List<ServerPlayer> players = aboard(level, ship);
        for (ServerPlayer player : players) {
            announce(player, distance, otherLevel);
        }
        return players.size();
    }

    /** Players aboard the ship and those it carries along (docked daughter ships). */
    public static List<ServerPlayer> aboard(ServerLevel level, ServerSubLevel ship) {
        final List<ServerSubLevel> group = ShipGroup.carried(ship);
        return around(level, group).stream().filter(p -> RiftPassengers.isAboard(p, group)).toList();
    }

    /** Players aboard or a few blocks away, quay included: they see the departure announcements. */
    public static List<ServerPlayer> around(ServerLevel level, Collection<ServerSubLevel> group) {
        final Set<ServerPlayer> players = new LinkedHashSet<>();
        for (ServerSubLevel member : group) {
            players.addAll(level.getEntitiesOfClass(ServerPlayer.class, member.boundingBox().toMojang().inflate(4.0)));
        }
        return new ArrayList<>(players);
    }
}
