package fr.luc.therift.navigation.warp;

import fr.luc.therift.navigation.drift.DriftingIslands;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import fr.luc.therift.navigation.content.ConnectorAnchorBlockEntity;
import fr.luc.therift.navigation.content.RiftConnectorBlockEntity;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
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
 * Sous-niveaux qui sautent avec un vaisseau. Comme le groupe de Dimensional Sable (boites englobantes qui se coupent
 * + dependances de connexion des acteurs, par exemple un connecteur de faille amarre), sauf qu'un autre vaisseau
 * <b>autonome</b> (qui porte sa propre console de navigation) n'est entraine que par une dependance de connexion,
 * jamais parce que sa boite touche la notre : sinon un vaisseau amarre coque contre coque emportait le vaisseau-mere en
 * repartant, meme une fois detache (bug vu au serveur le 7 decembre 2026). Une ile derivante ne part jamais non plus.
 */
public final class ShipGroup {

    private ShipGroup() {
    }

    public static List<ServerSubLevel> of(ServerSubLevel ship) {
        return collect(ship, false);
    }

    /**
     * Ce que le vaisseau emportera en sautant : le groupe, sans ce a quoi ses propres connecteurs de faille sont
     * amarres (ils seront detaches au depart, {@link fr.luc.therift.navigation.jump.ConnectorDocking#release}). Les
     * vaisseaux amarres a ses ancres connecteur, eux, partent avec lui. Sert a compter les blocs du cout du saut.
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

    /** Le sous-niveau porte-t-il une console de navigation (vaisseau autonome) ? */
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
