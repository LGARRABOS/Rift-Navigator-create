package fr.luc.therift.dimension.quest;

import fr.luc.therift.dimension.dungeon.DungeonData;
import fr.luc.therift.dimension.dungeon.DungeonSite;
import fr.luc.therift.dimension.dungeon.ForestDungeon;
import fr.luc.therift.dimension.reef.ReefData;
import fr.luc.therift.dimension.reef.ReefDungeon;
import fr.luc.therift.dimension.reef.ReefSite;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.temple.Temple;
import fr.luc.therift.dimension.town.Town;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Prochaine etape de l'aventure pour un joueur (29 decembre 2026) : temple, forge, donjon des recifs, donjon de la foret. La
 * {@link RiftCompassItem boussole} la montre. <b>Chaque nouveau donjon s'ajoute a {@link #next}</b>, a la suite.
 */
public final class Guide {
    /** Cases de {@link GiantIslands} fouillees autour du joueur : 8 000 blocs, la plus lointaine mesuree sur 3 000 graines etant a 6 600. */
    private static final int REACH = 4;

    private Guide() {
    }

    /** Etape suivante, ou {@code null} : tout est fait, ou le joueur n'est pas dans The Rift. */
    @Nullable
    public static CompassGoal next(ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        if (!RiftWorld.isRift(level)) {
            return null;
        }
        final CompassGoal temple = Temple.goal(level, player);
        if (temple != null) {
            return temple;
        }
        final BlockPos council = Town.invitation(player);
        if (council != null) {
            return new CompassGoal("council", council);
        }
        if (!BiomeGaze.hasKey(player, GiantIslands.Kind.FOREST)) {
            final BlockPos reef = nearest(player, island -> {
                final ReefSite site = ReefSite.of(island);
                return site == null || ReefData.get(level).of(site).defeated ? null
                        : BlockPos.containing(site.point(0, ReefDungeon.SURFACE + 2, -ReefDungeon.R - 5));
            });
            return reef == null ? null : new CompassGoal("reef", reef);
        }
        if (!BiomeGaze.hasKey(player, GiantIslands.Kind.CRYSTAL)) {
            final BlockPos forest = nearest(player, island -> {
                final DungeonSite site = DungeonSite.of(island);
                return site == null || DungeonData.get(level).of(site).defeated ? null
                        : site.toWorld(ForestDungeon.TREE + 7, ForestDungeon.SURFACE + 1, ForestDungeon.TREE + 6);
            });
            return forest == null ? null : new CompassGoal("forest", forest);
        }
        return null;
    }

    @Nullable
    private static BlockPos nearest(ServerPlayer player, Function<GiantIslands.Island, BlockPos> entrance) {
        final int ci = GiantIslands.cellX(player.getBlockX()), cj = GiantIslands.cellZ(player.getBlockZ());
        BlockPos best = null;
        for (int i = ci - REACH; i <= ci + REACH; i++) {
            for (int j = cj - REACH; j <= cj + REACH; j++) {
                final GiantIslands.Island island = GiantIslands.inCell(i, j);
                final BlockPos at = island == null ? null : entrance.apply(island);
                if (at != null && (best == null || flat(player, at) < flat(player, best))) {
                    best = at;
                }
            }
        }
        return best;
    }

    /** Distance a plat, en blocs. */
    static double flat(ServerPlayer player, BlockPos at) {
        return Math.hypot(player.getX() - at.getX() - 0.5, player.getZ() - at.getZ() - 0.5);
    }
}
