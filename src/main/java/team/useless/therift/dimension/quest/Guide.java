package team.useless.therift.dimension.quest;

import team.useless.therift.dimension.dungeon.DungeonData;
import team.useless.therift.dimension.dungeon.DungeonSite;
import team.useless.therift.dimension.dungeon.ForestDungeon;
import team.useless.therift.dimension.reef.ReefData;
import team.useless.therift.dimension.reef.ReefDungeon;
import team.useless.therift.dimension.reef.ReefSite;
import team.useless.therift.dimension.rift.BiomeGaze;
import team.useless.therift.dimension.temple.Temple;
import team.useless.therift.dimension.town.Captives;
import team.useless.therift.dimension.town.HiddenRooms;
import team.useless.therift.dimension.town.Town;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Next step of the adventure for a player (29 December 2026): temple, forge, reef dungeon, forest dungeon. The {@link
 * RiftCompassItem compass} shows it. <b>Each new dungeon is added to {@link #next}</b>, in sequence.
 */
public final class Guide {
    /** {@link GiantIslands} cells searched around the player: 8,000 blocks, the farthest measured over 3,000 seeds being at 6,600. */
    private static final int REACH = 4;

    /** Inside a dungeon, the compass shows the hidden wall itself. */
    private static final double CLOSE = 110;

    private Guide() {
    }

    /** Next step, or {@code null}: everything is done, or the player is not in The Rift. */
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
        return Captives.isQuestOn(level) ? captive(player, level) : null;
    }

    /** The end-game quest: who can be set free next. The village sends its own challenge, the compass has nothing to show for it. */
    @Nullable
    private static CompassGoal captive(ServerPlayer player, ServerLevel level) {
        if (!Captives.isFree(level, "ferren")) {
            final BlockPos reef = nearest(player, island -> {
                final ReefSite site = ReefSite.of(island);
                return site == null ? null : flatTo(player, site.cx(), site.cz()) < CLOSE && HiddenRooms.door(level, site) != null ? HiddenRooms.door(level, site)
                        : BlockPos.containing(site.point(0, ReefDungeon.SURFACE + 2, -ReefDungeon.R - 5));
            });
            if (reef != null) {
                return new CompassGoal("captive_reef", reef);
            }
        }
        if (!Captives.isFree(level, "vale") && Temple.isForgeLit(level)) {
            return new CompassGoal("captive_temple", Temple.entrance());
        }
        if (!Captives.isFree(level, "reed")) {
            final BlockPos forest = nearest(player, island -> {
                final DungeonSite site = DungeonSite.of(island);
                return site == null ? null : flatTo(player, site.cx(), site.cz()) < CLOSE && HiddenRooms.door(level, site) != null ? HiddenRooms.door(level, site)
                        : site.toWorld(ForestDungeon.TREE + 7, ForestDungeon.SURFACE + 1, ForestDungeon.TREE + 6);
            });
            if (forest != null) {
                return new CompassGoal("captive_forest", forest);
            }
        }
        final BlockPos cage = Captives.isFree(level, "sorel") ? null : Captives.cage(level);
        return cage == null ? null : new CompassGoal("captive_sky", cage);
    }

    private static double flatTo(ServerPlayer player, int x, int z) {
        return Math.hypot(player.getX() - x, player.getZ() - z);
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

    /** Flat distance, in blocks. */
    static double flat(ServerPlayer player, BlockPos at) {
        return Math.hypot(player.getX() - at.getX() - 0.5, player.getZ() - at.getZ() - 0.5);
    }
}
