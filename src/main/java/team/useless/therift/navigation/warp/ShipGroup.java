package team.useless.therift.navigation.warp;

import team.useless.therift.navigation.drift.DriftingIslands;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import team.useless.therift.navigation.content.ConnectorAnchorBlockEntity;
import team.useless.therift.navigation.content.RiftConnectorBlockEntity;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Sub-levels that jump with a ship. Like Dimensional Sable's group (intersecting bounding boxes + connection
 * dependencies of the actors, for example a docked rift connector), except that another <b>autonomous</b> ship
 * (carrying its own navigation console) is taken along only through a connection dependency, never because its box
 * touches ours: otherwise a ship docked hull to hull took the mothership with it when leaving, even once undocked (bug
 * seen on the server on 7 December 2026). A drifting island never leaves either.
 */
public final class ShipGroup {

    private ShipGroup() {
    }

    public static List<ServerSubLevel> of(ServerSubLevel ship) {
        return collect(ship, false);
    }

    /**
     * What the ship will take along when jumping: the group, without what its own rift connectors are docked to (they
     * will be undocked on departure, {@link team.useless.therift.navigation.jump.ConnectorDocking#release}). The ships docked
     * to its connector anchors, on the other hand, leave with it. Used to count the blocks for the cost of the jump.
     */
    public static List<ServerSubLevel> carried(ServerSubLevel ship) {
        return collect(ship, true);
    }

    private static List<ServerSubLevel> collect(ServerSubLevel ship, boolean releaseOwnConnectors) {
        final List<ServerSubLevel> group = new ArrayList<>();
        final Set<UUID> seen = new HashSet<>();
        final Deque<ServerSubLevel> frontier = new ArrayDeque<>();
        frontier.add(ship);
        seen.add(ship.getUniqueId());
        while (!frontier.isEmpty()) {
            final ServerSubLevel current = frontier.poll();
            group.add(current);
            for (SubLevel neighbor : Sable.HELPER.getAllIntersecting(current.getLevel(),
                    new BoundingBox3d(current.boundingBox()))) {
                if (neighbor instanceof ServerSubLevel s && !s.isRemoved() && !seen.contains(s.getUniqueId())
                        && !hasConsole(s) && !DriftingIslands.isDrifting(s)) {
                    seen.add(s.getUniqueId());
                    frontier.add(s);
                }
            }
            for (BlockEntitySubLevelActor actor : current.getPlot().getBlockEntityActors()) {
                if (releaseOwnConnectors && current == ship && actor instanceof RiftConnectorBlockEntity
                        && !(actor instanceof ConnectorAnchorBlockEntity)) {
                    continue;
                }
                final Iterable<SubLevel> dependencies = actor.sable$getConnectionDependencies();
                if (dependencies == null) {
                    continue;
                }
                for (SubLevel dependency : dependencies) {
                    if (dependency instanceof ServerSubLevel s && !s.isRemoved() && seen.add(s.getUniqueId())) {
                        frontier.add(s);
                    }
                }
            }
        }
        return group;
    }

    /** Does the sub-level carry a navigation console (autonomous ship)? */
    private static boolean hasConsole(ServerSubLevel ship) {
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            final LevelChunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (be instanceof RiftConsoleBlockEntity) {
                    return true;
                }
            }
        }
        return false;
    }
}
