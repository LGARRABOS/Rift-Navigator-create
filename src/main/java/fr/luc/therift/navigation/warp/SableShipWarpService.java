package fr.luc.therift.navigation.warp;

import dev.egg.dimensionalsable.SubLevelWarper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import fr.luc.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import fr.luc.therift.navigation.rift.RiftEntity;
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

    /** Decalage vertical des failles pendant un saut inter-dimensions (hors de portee de Dimensional Sable). */
    private static final double RIFT_ASIDE = 4096.0;


    static final SableShipWarpService INSTANCE = new SableShipWarpService();

    private SableShipWarpService() {
    }

    @Override
    public Vector3d linearVelocity(ServerSubLevel ship) {
        final Velocity v = Velocity.of(ship);
        return v == null ? null : new Vector3d(v.linear());
    }

    @Override
    public WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position, Vector3dc exitVelocity,
                           @javax.annotation.Nullable org.joml.Quaterniondc rotation) {
        final UUID shipId = ship.getUniqueId();
        if (ship.isRemoved()) {
            return WarpResult.fail(shipId, "vaisseau deja retire");
        }
        for (ServerSubLevel member : ShipGroup.of(ship)) {
            if (fr.luc.therift.navigation.wreck.Shipwreck.wrecked(member)) {
                return WarpResult.fail(shipId, "vaisseau naufrage, cloue au sol");
            }
        }

        preloadDestination(target, position);
        final net.minecraft.server.MinecraftServer server = target.getServer();
        // Instantane de secours, efface si le saut reussit.
        final boolean snapshot = ShipSnapshots.save(ship, ShipGroup.of(ship));

        WarpResult result;
        try {
            final Set<LivingEntity> aboard = JumpInertia.collect(ship.getLevel(), ShipGroup.of(ship));
            final Velocity velocity = rotation != null ? new Velocity(new Vector3d(), new Vector3d())
                    : exitVelocity != null
                    ? new Velocity(new Vector3d(exitVelocity), new Vector3d()) : Velocity.of(ship);
            final org.joml.Quaterniond turn = rotation != null ? new org.joml.Quaterniond(rotation) : new org.joml.Quaterniond();
            // Cap a tenir apres le saut : celui du depart (tourne de turn). Avec un vaisseau fille amarre, la pose de
            // Dimensional Sable puis la liaison recreee faisaient tourner l'ensemble d'environ 1,4 degre a la sortie.
            final org.joml.Quaterniond heading = ShipStabilizer.levelTarget(
                    new org.joml.Quaterniond(turn).mul(ship.logicalPose().orientation()));
            if (ship.getLevel() == target) {
                result = warpSameLevel(ship, target, position, turn);
            } else {
                // Dimensional Sable emmene toutes les entites autour du vaisseau, failles comprises : la faille que
                // le vaisseau traverse le suivrait dans l'autre monde (vue en jeu : encore ouverte devant lui a
                // l'arrivee). On les ecarte le temps du saut, dans la meme colonne de chunks pour qu'elles restent
                // chargees, puis on les remet en place.
                final List<ServerSubLevel> group = ShipGroup.of(ship);
                final List<Entity> aside = new java.util.ArrayList<>();
                final List<net.minecraft.world.phys.Vec3> asidePos = new java.util.ArrayList<>();
                for (ServerSubLevel sub : group) {
                    for (RiftEntity rift : ship.getLevel().getEntitiesOfClass(RiftEntity.class,
                            sub.boundingBox().toMojang().inflate(64.0))) {
                        if (!aside.contains(rift)) {
                            aside.add(rift);
                            asidePos.add(rift.position());
                            rift.setPos(rift.getX(), rift.getY() + RIFT_ASIDE, rift.getZ());
                        }
                    }
                }
                // De meme pour ceux qui sont a cote sans etre a bord (au sol contre la coque, sur le vaisseau voisin).
                for (ServerSubLevel sub : group) {
                    for (Entity e : ship.getLevel().getEntities((Entity) null, sub.boundingBox().toMojang().inflate(1.5),
                            e -> !e.isPassenger() && leftBehind(e, group))) {
                        if (!aside.contains(e)) {
                            aside.add(e);
                            asidePos.add(e.position());
                            e.setPos(e.getX(), e.getY() + RIFT_ASIDE, e.getZ());
                        }
                    }
                }
                final int moved;
                try {
                    moved = SubLevelWarper.warpConnectedSubLevels(ship, group, target, new Vector3d(position), turn);
                } finally {
                    for (int i = 0; i < aside.size(); i++) {
                        final net.minecraft.world.phys.Vec3 at = asidePos.get(i);
                        if (!aside.get(i).isRemoved()) {
                            aside.get(i).setPos(at.x, at.y, at.z);
                        }
                    }
                }
                result = moved > 0
                        ? WarpResult.ok(moved, shipId)
                        : WarpResult.fail(shipId, "Dimensional Sable n'a deplace aucun sous-niveau");
            }
            if (result.success()) {
                JumpInertia.settle(aboard);
                // Le vaisseau garde son elan (vitesse lineaire seulement : la rotation est annulee) et il est remis a
                // plat pendant 5 s, sinon il ressort de la faille en tournoyant.
                if (velocity != null) {
                    final boolean level = rotation == null;
                    DeferredRiderMoves.later(1, () -> {
                        velocity.applyTo(target, shipId);
                        if (level) {
                            ShipStabilizer.hold(target, shipId, ShipStabilizer.AFTER_JUMP_TICKS, heading);
                        }
                    });
                }
            }
        } catch (RuntimeException e) {
            TheRift.LOGGER.error("Echec du saut du vaisseau {}", shipId, e);
            result = WarpResult.fail(shipId, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
        if (result.success()) {
            if (snapshot) {
                ShipSnapshots.discard(server, shipId);
            }
        } else if (snapshot && !ShipSnapshots.existsAnywhere(server, shipId)) {
            // Le vaisseau a quitte son monde sans arriver : on le remet ou il etait.
            final int restored = ShipSnapshots.restore(server, shipId);
            TheRift.LOGGER.warn("Vaisseau {} perdu pendant le saut, restaure depuis son instantane : {}", shipId,
                    restored);
        } else if (snapshot) {
            ShipSnapshots.discard(server, shipId);
        }
        return result;
    }

    /** Etre vivant (ou monture occupee) proche du vaisseau sans etre a bord : il ne part pas avec lui. */
    private static boolean leftBehind(Entity e, List<ServerSubLevel> group) {
        return (e instanceof LivingEntity || e.isVehicle()) && !Sable.HELPER.isInPlotGrid(e)
                && !fr.luc.therift.navigation.rift.RiftPassengers.isAboard(e, group);
    }

    private static WarpResult warpSameLevel(ServerSubLevel ship, ServerLevel level, Vector3dc position,
                                            org.joml.Quaterniondc turn) {
        final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
        if (system == null) {
            return WarpResult.fail(ship.getUniqueId(), "aucun systeme physique Sable dans ce monde");
        }
        final PhysicsPipeline pipeline = system.getPipeline();
        final List<ServerSubLevel> group = ShipGroup.of(ship);

        final Vector3d origin = new Vector3d(ship.logicalPose().position());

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
            for (Entity e : level.getEntities((Entity) null, box, e -> !e.isPassenger() && e.isAlive()
                    && !(e instanceof RiftEntity)
                    && !Sable.HELPER.isInPlotGrid(e)
                    && !leftBehind(e, group)
                    && e.getPassengers().stream().noneMatch(p -> p instanceof ServerPlayer))) {
                if (riders.add(e)) {
                    DeferredRiderMoves.schedule(level, e, subLevel);
                }
            }
        }

        for (ServerSubLevel subLevel : group) {
            // Rotation autour de la position logique du vaisseau (comme Dimensional Sable entre deux mondes).
            final Vector3d offset = new Vector3d(subLevel.logicalPose().position()).sub(origin);
            turn.transform(offset);
            final Vector3d dest = offset.add(position);
            final org.joml.Quaterniond orientation = new org.joml.Quaterniond(turn).mul(subLevel.logicalPose().orientation());
            pipeline.teleport(subLevel, dest, orientation);
        }

        return WarpResult.ok(group.size(), ship.getUniqueId());
    }

    /** Vitesse lineaire et angulaire d'un corps Sable, relevee avant le saut. */
    private record Velocity(Vector3d linear, Vector3d angular) {

        static Velocity of(ServerSubLevel ship) {
            final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(ship.getLevel());
            if (system == null) {
                return null;
            }
            final PhysicsPipeline pipeline = system.getPipeline();
            final Vector3d linear = pipeline.getLinearVelocity(ship, new Vector3d());
            final Vector3d angular = pipeline.getAngularVelocity(ship, new Vector3d());
            return linear == null ? null : new Velocity(linear, angular == null ? new Vector3d() : angular);
        }

        void applyTo(ServerLevel level, UUID shipId) {
            final ServerSubLevel ship = fr.luc.therift.navigation.jump.JumpService.findShip(level, shipId);
            final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
            if (ship == null || system == null) {
                return;
            }
            final PhysicsPipeline pipeline = system.getPipeline();
            pipeline.resetVelocity(ship);
            pipeline.addLinearAndAngularVelocity(ship, linear, new Vector3d());
            pipeline.wakeUp(ship);
            TheRift.LOGGER.debug("Vitesse rendue au vaisseau {} : {}", shipId, linear);
        }
    }

    /** Charge (et genere si besoin) les chunks d'arrivee, comme le fait un portail du Nether. */
    private static void preloadDestination(ServerLevel level, Vector3dc position) {
        final BlockPos pos = BlockPos.containing(position.x(), position.y(), position.z());
        final ChunkPos chunk = new ChunkPos(pos);
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 3, pos);
        level.getChunk(chunk.x, chunk.z);
    }

    @Override
    @javax.annotation.Nullable
    public UUID otherShipIn(ServerLevel level, AABB area, ServerSubLevel self) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return null;
        }
        final Set<UUID> own = new HashSet<>();
        own.add(self.getUniqueId());
        for (ServerSubLevel member : ShipGroup.of(self)) {
            own.add(member.getUniqueId());
        }
        for (ServerSubLevel other : container.getAllSubLevels()) {
            if (other.isRemoved() || own.contains(other.getUniqueId())) {
                continue;
            }
            final BoundingBox3dc b = other.boundingBox();
            if (b.maxX() > area.minX && b.minX() < area.maxX
                    && b.maxY() > area.minY && b.minY() < area.maxY
                    && b.maxZ() > area.minZ && b.minZ() < area.maxZ) {
                return other.getUniqueId();
            }
        }
        return null;
    }
}
