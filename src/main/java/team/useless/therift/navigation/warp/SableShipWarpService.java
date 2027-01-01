package team.useless.therift.navigation.warp;

import dev.egg.dimensionalsable.SubLevelWarper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import team.useless.therift.navigation.rift.RiftEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Implementation based on Sable and Dimensional Sable.
 * <ul>
 * <li>Same dimension: direct teleport of the physics body through Sable's pipeline.</li>
 * <li>Other dimension: Dimensional Sable's {@link SubLevelWarper}, which serialises the ship again.</li>
 * </ul> In both cases, the attached sub-levels (ropes, springs, dockings) follow.
 */
final class SableShipWarpService implements ShipWarpService {

    /** Vertical offset of the rifts during an inter-dimension jump (out of Dimensional Sable's reach). */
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
            if (team.useless.therift.navigation.wreck.Shipwreck.wrecked(member)) {
                return WarpResult.fail(shipId, "vaisseau naufrage, cloue au sol");
            }
        }

        preloadDestination(target, position);
        final net.minecraft.server.MinecraftServer server = target.getServer();
        // Rescue snapshot, erased if the jump succeeds.
        final boolean snapshot = ShipSnapshots.save(ship, ShipGroup.of(ship));

        WarpResult result;
        try {
            final Set<LivingEntity> aboard = JumpInertia.collect(ship.getLevel(), ShipGroup.of(ship));
            final Velocity velocity = rotation != null ? new Velocity(new Vector3d(), new Vector3d())
                    : exitVelocity != null
                    ? new Velocity(new Vector3d(exitVelocity), new Vector3d()) : Velocity.of(ship);
            final org.joml.Quaterniond turn = rotation != null ? new org.joml.Quaterniond(rotation) : new org.joml.Quaterniond();
            // Heading to hold after the jump: that of the departure (turned by turn). With a docked daughter ship,
            // Dimensional Sable's placement then the recreated constraint turned the whole by about 1.4 degrees on the
            // way out.
            final org.joml.Quaterniond heading = ShipStabilizer.levelTarget(
                    new org.joml.Quaterniond(turn).mul(ship.logicalPose().orientation()));
            if (ship.getLevel() == target) {
                result = warpSameLevel(ship, target, position, turn);
            } else {
                // Dimensional Sable takes all the entities around the ship, rifts included: the rift the ship is going
                // through would follow it to the other world (seen in game: still open in front of it on arrival). We
                // move them aside for the time of the jump, in the same column of chunks so that they stay loaded, then
                // put them back in place.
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
                // Likewise for those who are beside it without being aboard (on the ground against the hull, on the
                // neighbouring ship).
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
                // The ship keeps its momentum (linear speed only: the rotation is cancelled) and it is levelled for 5
                // s, otherwise it comes out of the rift spinning.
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
            // The ship has left its world without arriving: we put it back where it was.
            final int restored = ShipSnapshots.restore(server, shipId);
            TheRift.LOGGER.warn("Vaisseau {} perdu pendant le saut, restaure depuis son instantane : {}", shipId,
                    restored);
        } else if (snapshot) {
            ShipSnapshots.discard(server, shipId);
        }
        return result;
    }

    /** Living being (or occupied mount) close to the ship without being aboard: it does not leave with it. */
    private static boolean leftBehind(Entity e, List<ServerSubLevel> group) {
        return (e instanceof LivingEntity || e.isVehicle()) && !Sable.HELPER.isInPlotGrid(e)
                && !team.useless.therift.navigation.rift.RiftPassengers.isAboard(e, group);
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

        // Entities in the world around the ship (players standing on the deck, etc.). Those riding something follow
        // their mount. Sable also returns the entities of the ship's "plot" (Create seats, contraptions): they live in
        // local coordinates and already follow the ship. Moving them would take them out of the plot, and a seated
        // player would be placed at the plot's coordinates (client disconnection "Cannot drop chunks in plot"). We
        // ignore them, along with everything riding them. The others are put back a few ticks after the jump, in the
        // ship's frame (see DeferredRiderMoves for the reason).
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
            // Rotation around the ship's logical position (like Dimensional Sable between two worlds).
            final Vector3d offset = new Vector3d(subLevel.logicalPose().position()).sub(origin);
            turn.transform(offset);
            final Vector3d dest = offset.add(position);
            final org.joml.Quaterniond orientation = new org.joml.Quaterniond(turn).mul(subLevel.logicalPose().orientation());
            pipeline.teleport(subLevel, dest, orientation);
        }

        return WarpResult.ok(group.size(), ship.getUniqueId());
    }

    /** Linear and angular speed of a Sable body, recorded before the jump. */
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
            final ServerSubLevel ship = team.useless.therift.navigation.jump.JumpService.findShip(level, shipId);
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

    /** Loads (and generates if needed) the arrival chunks, as a Nether portal does. */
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
