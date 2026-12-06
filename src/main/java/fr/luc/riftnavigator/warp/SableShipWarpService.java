package fr.luc.riftnavigator.warp;

import dev.egg.dimensionalsable.SubLevelWarper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Implementation basee sur Sable et Dimensional Sable.
 * <ul>
 *     <li>Meme dimension : teleportation directe du corps physique par le pipeline de Sable.</li>
 *     <li>Autre dimension : {@link SubLevelWarper} de Dimensional Sable, qui reserialise le vaisseau.</li>
 * </ul>
 * Dans les deux cas, les sous-niveaux attaches (cordes, ressorts, amarrages) suivent.
 */
final class SableShipWarpService implements ShipWarpService {

    static final SableShipWarpService INSTANCE = new SableShipWarpService();

    private SableShipWarpService() {
    }

    @Override
    public WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position) {
        final UUID shipId = ship.getUniqueId();
        if (ship.isRemoved()) {
            return WarpResult.fail(shipId, "vaisseau deja retire");
        }

        preloadDestination(target, position);

        try {
            if (ship.getLevel() == target) {
                return warpSameLevel(ship, target, position);
            }
            final int moved = SubLevelWarper.warpConnectedSubLevels(ship, target, new Vector3d(position));
            return moved > 0
                    ? WarpResult.ok(moved, shipId)
                    : WarpResult.fail(shipId, "Dimensional Sable n'a deplace aucun sous-niveau");
        } catch (RuntimeException e) {
            RiftNavigator.LOGGER.error("Echec du saut du vaisseau {}", shipId, e);
            return WarpResult.fail(shipId, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    private static WarpResult warpSameLevel(ServerSubLevel ship, ServerLevel level, Vector3dc position) {
        final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
        if (system == null) {
            return WarpResult.fail(ship.getUniqueId(), "aucun systeme physique Sable dans ce monde");
        }
        final PhysicsPipeline pipeline = system.getPipeline();
        final List<ServerSubLevel> group = SubLevelWarper.getSubLevelGroup(ship);

        final Vector3d origin = new Vector3d(ship.logicalPose().position());
        final Vector3d delta = new Vector3d(position).sub(origin);

        // Entites dans le monde autour du vaisseau (joueurs debout sur le pont, etc.).
        // Celles qui sont montees sur quelque chose suivent leur monture.
        // Sable renvoie aussi les entites du « plot » du vaisseau (sieges Create, contraptions) :
        // elles vivent en coordonnees locales et suivent deja le vaisseau. Les deplacer les sortirait
        // du plot, et un joueur assis serait place aux coordonnees du plot (deconnexion du client
        // « Cannot drop chunks in plot »). On les ignore, ainsi que tout ce qui est monte dessus.
        // Les autres sont replacees quelques ticks apres le saut, dans le repere du vaisseau
        // (voir DeferredRiderMoves pour la raison).
        final Set<Entity> riders = new HashSet<>();
        for (ServerSubLevel subLevel : group) {
            final AABB box = subLevel.boundingBox().toMojang().inflate(1.0);
            for (Entity e : level.getEntities((Entity) null, box, e -> !e.isPassenger()
                    && !Sable.HELPER.isInPlotGrid(e)
                    && e.getPassengers().stream().noneMatch(p -> p instanceof ServerPlayer))) {
                if (riders.add(e)) {
                    DeferredRiderMoves.schedule(level, e, subLevel);
                }
            }
        }

        for (ServerSubLevel subLevel : group) {
            final Vector3d dest = new Vector3d(subLevel.logicalPose().position()).add(delta);
            pipeline.teleport(subLevel, dest, subLevel.logicalPose().orientation());
        }

        return WarpResult.ok(group.size(), ship.getUniqueId());
    }

    /** Charge (et genere si besoin) les chunks d'arrivee, comme le fait un portail du Nether. */
    private static void preloadDestination(ServerLevel level, Vector3dc position) {
        final BlockPos pos = BlockPos.containing(position.x(), position.y(), position.z());
        final ChunkPos chunk = new ChunkPos(pos);
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 3, pos);
        level.getChunk(chunk.x, chunk.z);
    }
}
