package team.useless.therift.dimension.invasion;

import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.progress.Milestones;
import team.useless.therift.dimension.rift.BiomeGaze;
import team.useless.therift.dimension.world.GiantIslands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who can defend the village, and what they are worth (asked by the team, 29 December 2026): no attack against players away from their keyboard or
 * busy in a dungeon, and a strength that follows the last dungeon beaten and the number of players.
 */
final class Defenders {
    /** Look and last action of a player. Walking does not count: a current or a machine may push someone absent. */
    private record Seen(float yaw, float pitch, long action, long since) {
    }

    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    private Defenders() {
    }

    /** Once per second. */
    static void look(ServerLevel level, long now) {
        SEEN.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
        for (ServerPlayer p : level.players()) {
            final Seen before = SEEN.get(p.getUUID());
            if (before == null || before.yaw != p.getYRot() || before.pitch != p.getXRot() || before.action != p.getLastActionTime()) {
                SEEN.put(p.getUUID(), new Seen(p.getYRot(), p.getXRot(), p.getLastActionTime(), now));
            }
        }
    }

    static void clear() {
        SEEN.clear();
    }

    static boolean isIdle(ServerPlayer player) {
        final Seen seen = SEEN.get(player.getUUID());
        return seen != null && player.level().getGameTime() - seen.since > DimensionConfig.INVASION_IDLE.get() * 1200;
    }

    /** Those actually playing, among the players of the village. */
    static List<ServerPlayer> ready(ServerLevel level, List<ServerPlayer> here) {
        return here.stream().filter(p -> !isIdle(p) && !DungeonRules.holds(level, p.blockPosition())).toList();
    }

    /**
     * Last dungeon beaten by the most advanced: 0 none, 1 the reefs, 2 their second boss, 3 the forest, 4 its second
     * boss. <b>Each new dungeon is added here.</b>
     */
    static int progress(List<ServerPlayer> players) {
        return players.stream().mapToInt(p -> Milestones.has(p, "adventure/reactivated") ? 4
                : BiomeGaze.hasKey(p, GiantIslands.Kind.CRYSTAL) || Milestones.has(p, "adventure/guardian") ? 3
                : Milestones.has(p, "adventure/deep_hermit") ? 2
                : BiomeGaze.hasKey(p, GiantIslands.Kind.FOREST) || Milestones.has(p, "adventure/lagoon_hermit") ? 1 : 0).max().orElse(0);
    }
}
