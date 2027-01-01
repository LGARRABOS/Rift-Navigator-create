package team.useless.therift.navigation.jump;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.content.ConnectorAnchorBlockEntity;
import team.useless.therift.navigation.content.RiftConnectorBlockEntity;
import team.useless.therift.navigation.warp.DeferredRiderMoves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Docking to a connector anchor (milestone 4c, asked by the team). The ship must carry a rift connector ({@link
 * RiftConnectorBlockEntity}, without redstone): it is its jump connector. On arrival, it is turned and placed so that
 * this connector is one block from the front face of the anchor (the arms bridge the gap), then the fixed constraint is
 * created at once. On departure, a jump undocks the ship from everything its connectors are docked to; the ships docked
 * to its connector anchors (mothership) leave with it.
 */
public final class ConnectorDocking {

    /** Distance between the centres of the two docked connectors (a one-block gap, bridged by the arms), in blocks. */
    public static final double DOCK_DISTANCE = 1.0 + RiftConnectorBlockEntity.GAP;
    /**
     * Animated approach (the team, 8 December 2026): the ship leaves the rift at this distance from its docking place, in
     * line with the anchor, then moves forward to it and docks. If the corridor is not free, it arrives docked.
     */
    public static final double APPROACH_DISTANCE = 6.0;
    /** Maximum speed of the approach, in blocks per second. */
    private static final double APPROACH_SPEED = 2.0;
    /** Maximum length of the approach before placing the ship directly, in ticks. */
    private static final int APPROACH_TICKS = 200;

    private ConnectorDocking() {
    }

    /**
     * Arrival placement: new logical position and rotation to apply to the ship, centre and half-sizes of its box once
     * docked (space check), block of the anchor and target point for the ship's connector.
     */
    public record Placement(ServerLevel target, Vector3d position, Quaterniond rotation, Vec3 boxCenter,
                            Vector3d halfSize, BlockPos anchorBlock, Vec3 connectorTarget, Vector3d front) {

        /** Logical starting position of the animated approach (set back in line with the anchor). */
        public Vector3d approachPosition() {
            return new Vector3d(front).mul(APPROACH_DISTANCE).add(position);
        }

        /** Arrival position: start of the approach if it is possible, otherwise the docking place. */
        public Vector3d arrivalPosition() {
            return canApproach() ? approachPosition() : position;
        }

        /**
         * Arrival rift: behind the ship coming out of it (side opposite the anchor), turned towards the anchor. The team, 8
         * December 2026: it opened between the ship and the anchor, so in front of it.
         */
        public Vec3 riftCenter() {
            final Vec3 f = new Vec3(front.x, front.y, front.z);
            final double depth = Math.abs(f.x) * halfSize.x + Math.abs(f.y) * halfSize.y + Math.abs(f.z) * halfSize.z;
            final double back = (canApproach() ? APPROACH_DISTANCE : 0) + depth + 1.5;
            return boxCenter.add(f.scale(back));
        }

        /** Exit direction of the arrival rift: towards the anchor. */
        public Vec3 riftNormal() {
            return new Vec3(-front.x, -front.y, -front.z);
        }

        /** Approach corridor free (blocks of the world and other ships)? */
        public boolean canApproach() {
            final Vec3 f = new Vec3(front.x, front.y, front.z);
            final Vec3 center = boxCenter.add(f.scale(APPROACH_DISTANCE / 2));
            final double sx = Math.max(0.5, halfSize.x * 2 - 4.2) + Math.abs(f.x) * APPROACH_DISTANCE;
            final double sy = Math.max(0.5, halfSize.y * 2 - 4.2) + Math.abs(f.y) * APPROACH_DISTANCE;
            final double sz = Math.max(0.5, halfSize.z * 2 - 4.2) + Math.abs(f.z) * APPROACH_DISTANCE;
            return JumpService.findObstacle(target, center, sx, sy, sz) == null;
        }
    }

    /** Placement, or problem (translation key). */
    public record Result(@Nullable Placement placement, @Nullable String problem) {
        static Result fail(String key) {
            return new Result(null, key);
        }
    }

    /**
     * Jump connector: a rift connector of the ship (excluding connector anchors), preferably free (a docked connector
     * will be undocked on departure), or null.
     */
    @Nullable
    public static RiftConnectorBlockEntity jumpConnector(ServerSubLevel ship) {
        RiftConnectorBlockEntity docked = null;
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            final LevelChunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (be instanceof RiftConnectorBlockEntity c && !(be instanceof ConnectorAnchorBlockEntity)) {
                    if (!c.isDocked()) {
                        return c;
                    }
                    if (docked == null) {
                        docked = c;
                    }
                }
            }
        }
        return docked;
    }

    /** Block entity of the connector anchor if its chunk is loaded, otherwise null. */
    @Nullable
    public static ConnectorAnchorBlockEntity anchorBlock(MinecraftServer server, AnchorRecord anchor) {
        final ServerLevel level = server.getLevel(anchor.dimension);
        final BlockPos pos = anchor.blockPos();
        if (level == null || !level.isLoaded(pos)) {
            return null;
        }
        return level.getBlockEntity(pos) instanceof ConnectorAnchorBlockEntity be ? be : null;
    }

    /** Quick problem (radar, start of charging), without computing the placement. */
    @Nullable
    public static String quickProblem(MinecraftServer server, AnchorRecord anchor, @Nullable ServerSubLevel ship) {
        if (ship == null || jumpConnector(ship) == null) {
            return "status.therift.no_connector";
        }
        final ConnectorAnchorBlockEntity be = anchorBlock(server, anchor);
        if (be != null && be.isOccupied()) {
            return "status.therift.connector_busy";
        }
        return null;
    }

    /** Centre of the anchor and direction of its front face, in the world (mothership's frame if aboard). */
    @Nullable
    private static Vec3[] frontOf(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ConnectorAnchorBlockEntity be)) {
            return null;
        }
        final Direction facing = be.getBlockState().getValue(BlockStateProperties.FACING);
        Vector3d front = new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vec3 center = Vec3.atCenterOf(pos);
        final SubLevel mother = Sable.HELPER.getContaining(level, pos);
        if (mother != null) {
            final Pose3dc pose = mother.logicalPose();
            front = pose.transformNormal(front, new Vector3d()).normalize();
            center = pose.transformPosition(center);
        }
        return new Vec3[]{center, new Vec3(front.x, front.y, front.z)};
    }

    /** Opening point of the arrival rift: 8 blocks in front of the anchor (or above it if it is not loaded). */
    public static Vec3 approach(MinecraftServer server, AnchorRecord anchor) {
        final ServerLevel level = server.getLevel(anchor.dimension);
        final Vec3[] front = level == null || !level.isLoaded(anchor.blockPos()) ? null : frontOf(level, anchor.blockPos());
        if (front == null) {
            return Vec3.atCenterOf(anchor.pos).add(0, 8, 0);
        }
        return front[0].add(front[1].scale(DOCK_DISTANCE + 5));
    }

    /** Computes the ship's docked arrival at the connector anchor. */
    public static Result plan(MinecraftServer server, AnchorRecord anchor, ServerSubLevel ship) {
        final ServerLevel target = server.getLevel(anchor.dimension);
        if (target == null) {
            return Result.fail("status.therift.anchor_missing");
        }
        final BlockPos anchorPos = anchor.blockPos();
        final ConnectorAnchorBlockEntity anchorBe = anchorBlock(server, anchor);
        if (anchorBe == null) {
            return Result.fail("status.therift.connector_unloaded");
        }
        if (anchorBe.isOccupied()) {
            return Result.fail("status.therift.connector_busy");
        }
        final RiftConnectorBlockEntity connector = jumpConnector(ship);
        if (connector == null) {
            return Result.fail("status.therift.no_connector");
        }
        final Vec3[] front = frontOf(target, anchorPos);
        if (front == null) {
            return Result.fail("status.therift.anchor_missing");
        }
        final Vector3d f = new Vector3d(front[1].x, front[1].y, front[1].z);
        final Vec3 goal = front[0].add(front[1].scale(DOCK_DISTANCE));

        // Current direction of the ship's connector, in the world, and wanted direction (facing the anchor).
        final Pose3dc pose = ship.logicalPose();
        final Direction cf = connector.getBlockState().getValue(BlockStateProperties.FACING);
        final Vector3d d = pose.transformNormal(new Vector3d(cf.getStepX(), cf.getStepY(), cf.getStepZ()),
                new Vector3d()).normalize();
        final Vector3d want = new Vector3d(f).negate();
        final boolean dVertical = Math.abs(d.y) > 0.7;
        final boolean wantVertical = Math.abs(want.y) > 0.7;
        if (dVertical != wantVertical || (dVertical && d.dot(want) < 0)) {
            // The ship would have to be laid down or turned over: refused.
            return Result.fail("status.therift.connector_orientation");
        }
        final Quaterniond rotation;
        if (dVertical) {
            rotation = new Quaterniond().rotationTo(d, want);
        } else {
            // Heading: rotation around the vertical, then a small correction if the mothership is tilted.
            final double angle = Math.atan2(want.x, want.z) - Math.atan2(d.x, d.z);
            final Quaterniond yaw = new Quaterniond().rotationY(angle);
            final Vector3d turned = yaw.transform(new Vector3d(d));
            rotation = new Quaterniond().rotationTo(turned, want).mul(yaw);
        }

        // New orientation, then logical position such that the centre of the connector falls on the target point.
        final Quaterniond orientation = new Quaterniond(rotation).mul(pose.orientation());
        final Vector3d local = new Vector3d(Vec3.atCenterOf(connector.getBlockPos()).x,
                Vec3.atCenterOf(connector.getBlockPos()).y, Vec3.atCenterOf(connector.getBlockPos()).z);
        final Vector3d arm = local.sub(pose.rotationPoint()).mul(pose.scale());
        orientation.transform(arm);
        final Vector3d position = new Vector3d(goal.x, goal.y, goal.z).sub(arm);

        // Box of the ship once docked: centre moved, half-sizes turned.
        final BoundingBox3dc box = ship.boundingBox();
        final Vector3d boxCenter = new Vector3d((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2,
                (box.minZ() + box.maxZ()) / 2);
        final Vector3d centerArm = boxCenter.sub(pose.position(), new Vector3d());
        rotation.transform(centerArm);
        final Vector3d newCenter = centerArm.add(position);
        final double hx = (box.maxX() - box.minX()) / 2;
        final double hy = (box.maxY() - box.minY()) / 2;
        final double hz = (box.maxZ() - box.minZ()) / 2;
        final org.joml.Matrix3d m = rotation.get(new org.joml.Matrix3d());
        final Vector3d half = new Vector3d(
                Math.abs(m.m00) * hx + Math.abs(m.m10) * hy + Math.abs(m.m20) * hz,
                Math.abs(m.m01) * hx + Math.abs(m.m11) * hy + Math.abs(m.m21) * hz,
                Math.abs(m.m02) * hx + Math.abs(m.m12) * hy + Math.abs(m.m22) * hz);
        return new Result(new Placement(target, position, rotation,
                new Vec3(newCenter.x, newCenter.y, newCenter.z), half, anchorPos, goal, f), null);
    }

    /**
     * First solid block in the docked ship's box, set back by one block on each side (the ship touches the anchor), or
     * null.
     */
    @Nullable
    public static BlockPos obstacle(Placement placement) {
        // findObstacle adds a block of margin on each side: this margin and one more block are removed.
        return JumpService.findObstacle(placement.target(), placement.boxCenter(),
                Math.max(0.5, placement.halfSize().x * 2 - 4.2), Math.max(0.5, placement.halfSize().y * 2 - 4.2),
                Math.max(0.5, placement.halfSize().z * 2 - 4.2));
    }

    /** Two ticks after arrival, when the ship has settled: locks the constraint with the anchor. */
    public static void lockLater(MinecraftServer server, ServerLevel target, UUID shipId, BlockPos anchorBlock) {
        DeferredRiderMoves.later(2, () -> {
            final ServerSubLevel ship = JumpService.findShip(target, shipId);
            final RiftConnectorBlockEntity connector = ship == null ? null : jumpConnector(ship);
            if (connector == null || !(target.getBlockEntity(anchorBlock) instanceof ConnectorAnchorBlockEntity anchor)) {
                TheRift.LOGGER.warn("Amarrage impossible apres le saut du vaisseau {} (connecteur ou ancre introuvable)",
                        shipId);
                return;
            }
            // The anchor may have docked by itself in the meantime (faces touching on arrival).
            final String state = connector.partner() == anchor ? "deja amarre"
                    : connector.dockTo(anchor) ? "amarre" : "ECHEC";
            TheRift.LOGGER.info("Vaisseau {} et ancre connecteur {} : {} (ecart des faces {} blocs)",
                    shipId, anchorBlock, state, String.format("%.3f", connector.worldFace().distance(anchor.worldFace())));
        });
    }

    /**
     * Before a jump: undocks the ship's rift connectors (it leaves what it is docked to). Ships docked to its connector
     * anchors are kept: they travel with it (mothership).
     */
    public static void release(ServerSubLevel ship) {
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            final LevelChunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }
            for (BlockEntity be : chunk.getBlockEntities().values().toArray(new BlockEntity[0])) {
                if (be instanceof RiftConnectorBlockEntity c && !(be instanceof ConnectorAnchorBlockEntity)
                        && c.isDocked()) {
                    c.undock();
                    TheRift.LOGGER.info("Vaisseau {} detache (connecteur {})", ship.getUniqueId(), c.getBlockPos());
                }
            }
        }
    }

    /**
     * After a set-back arrival ({@link Placement#arrivalPosition}): the ship moves forward, level, to its docking
     * place. The connectors dock by themselves when they arrive face to face (the arms extend at that moment); failing
     * that, after {@link #APPROACH_TICKS}, the ship is placed and docked directly.
     */
    public static void arrive(MinecraftServer server, ServerLevel target, UUID shipId, Placement placement) {
        if (!placement.canApproach()) {
            lockLater(server, target, shipId, placement.anchorBlock());
            return;
        }
        TheRift.LOGGER.info("Vaisseau {} : approche de l'ancre connecteur {}", shipId, placement.anchorBlock());
        DeferredRiderMoves.later(2, () -> approach(server, target, shipId, placement.anchorBlock(), 0));
    }

    private static void approach(MinecraftServer server, ServerLevel target, UUID shipId, BlockPos anchorBlock,
                                 int tick) {
        final ServerSubLevel ship = JumpService.findShip(target, shipId);
        final RiftConnectorBlockEntity connector = ship == null ? null : jumpConnector(ship);
        final Vec3[] front = frontOf(target, anchorBlock);
        if (connector == null || front == null) {
            TheRift.LOGGER.warn("Approche du vaisseau {} interrompue (vaisseau, connecteur ou ancre introuvable)",
                    shipId);
            return;
        }
        if (connector.isDocked()) {
            team.useless.therift.navigation.warp.ShipStabilizer.holdStill(target, ship, new Vector3d());
            TheRift.LOGGER.info("Vaisseau {} amarre apres une approche de {} ticks", shipId, tick);
            return;
        }
        final Vec3 goal = front[0].add(front[1].scale(DOCK_DISTANCE));
        final Vec3 center = Vec3.atCenterOf(connector.getBlockPos());
        final Vector3d now = ship.logicalPose().transformPosition(new Vector3d(center.x, center.y, center.z));
        final Vector3d delta = new Vector3d(goal.x, goal.y, goal.z).sub(now);
        final double distance = delta.length();
        if (tick >= APPROACH_TICKS || distance < 0.1) {
            // Too long (ship obstructed) or arrived without docking: we finish at once.
            final ConnectorAnchorBlockEntity anchor = target.getBlockEntity(anchorBlock)
                    instanceof ConnectorAnchorBlockEntity a ? a : null;
            final AnchorRecord record = anchor == null ? null : anchor.record();
            final Result result = record == null ? null : plan(server, record, ship);
            if (result != null && result.placement() != null) {
                team.useless.therift.navigation.warp.ShipWarpService.get().warp(ship, target, result.placement().position(),
                        new Vector3d(), result.placement().rotation());
            }
            lockLater(server, target, shipId, anchorBlock);
            return;
        }
        // Slows down when arriving (less than one block per second in the last half block).
        final double speed = Math.min(APPROACH_SPEED, Math.max(0.6, distance * 1.5));
        team.useless.therift.navigation.warp.ShipStabilizer.holdStill(target, ship, delta.normalize(speed));
        DeferredRiderMoves.later(1, () -> approach(server, target, shipId, anchorBlock, tick + 1));
    }
}
