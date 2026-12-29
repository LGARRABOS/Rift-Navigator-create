package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.dungeon.DungeonRules;
import fr.luc.therift.dimension.progress.Milestones;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.world.GiantIslands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Qui peut defendre le village, et ce qu'il vaut (demande de Luc, 29 decembre 2026) : ni attaque contre des joueurs partis de leur clavier ou
 * occupes dans un donjon, et une force qui suit le dernier donjon battu et le nombre de joueurs.
 */
final class Defenders {
    /** Regard et derniere action d'un joueur. Marcher ne compte pas : un courant ou une machine peut pousser un absent. */
    private record Seen(float yaw, float pitch, long action, long since) {
    }

    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    private Defenders() {
    }

    /** Une fois par seconde. */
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

    /** Ceux qui jouent vraiment, parmi les joueurs du village. */
    static List<ServerPlayer> ready(ServerLevel level, List<ServerPlayer> here) {
        return here.stream().filter(p -> !isIdle(p) && !DungeonRules.holds(level, p.blockPosition())).toList();
    }

    /**
     * Dernier donjon battu par le plus avance : 0 aucun, 1 les recifs, 2 leur second boss, 3 la foret, 4 son second boss.
     * <b>Chaque nouveau donjon s'ajoute ici.</b>
     */
    static int progress(List<ServerPlayer> players) {
        return players.stream().mapToInt(p -> Milestones.has(p, "adventure/reactivated") ? 4
                : BiomeGaze.hasKey(p, GiantIslands.Kind.CRYSTAL) || Milestones.has(p, "adventure/guardian") ? 3
                : Milestones.has(p, "adventure/deep_hermit") ? 2
                : BiomeGaze.hasKey(p, GiantIslands.Kind.FOREST) || Milestones.has(p, "adventure/lagoon_hermit") ? 1 : 0).max().orElse(0);
    }
}
