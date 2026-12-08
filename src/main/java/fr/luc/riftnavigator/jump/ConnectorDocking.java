package fr.luc.riftnavigator.jump;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.anchor.AnchorRecord;
import fr.luc.riftnavigator.content.ConnectorAnchorBlockEntity;
import fr.luc.riftnavigator.content.RiftConnectorBlockEntity;
import fr.luc.riftnavigator.warp.DeferredRiderMoves;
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
 * Amarrage a une ancre connecteur (jalon 4c, demande de Luc). Le vaisseau doit porter un connecteur de faille
 * ({@link RiftConnectorBlockEntity}, sans redstone) : c'est son connecteur de saut. A l'arrivee, il est tourne et place
 * pour que ce connecteur soit a un bloc de la face avant de l'ancre (les bras comblent l'espace), puis la liaison fixe
 * est creee tout de suite. Au depart, un saut detache le vaisseau de tout ce a quoi ses connecteurs sont amarres ;
 * les vaisseaux amarres a ses ancres connecteur (vaisseau-mere) partent avec lui.
 */
public final class ConnectorDocking {

    /** Distance entre les centres des deux connecteurs amarres (un bloc d'espace, comble par les bras), en blocs. */
    public static final double DOCK_DISTANCE = 1.0 + RiftConnectorBlockEntity.GAP;
    /**
     * Approche animee (Luc, 8 decembre 2026) : le vaisseau sort de la faille a cette distance de sa place d'amarrage,
     * dans l'axe de l'ancre, puis avance jusqu'a elle et s'arrime. Si le couloir n'est pas libre, il arrive amarre.
     */
    public static final double APPROACH_DISTANCE = 6.0;
    /** Vitesse maximale de l'approche, en blocs par seconde. */
    private static final double APPROACH_SPEED = 2.0;
    /** Duree maximale de l'approche avant de placer le vaisseau directement, en ticks. */
    private static final int APPROACH_TICKS = 200;

    private ConnectorDocking() {
    }

    /**
     * Placement d'arrivee : nouvelle position logique et rotation a appliquer au vaisseau, centre et demi-tailles de
     * sa boite une fois amarre (controle de l'espace), bloc de l'ancre et point vise pour le connecteur du vaisseau.
     */
    public record Placement(ServerLevel target, Vector3d position, Quaterniond rotation, Vec3 boxCenter,
                            Vector3d halfSize, BlockPos anchorBlock, Vec3 connectorTarget, Vector3d front) {

        /** Position logique de depart de l'approche animee (recul dans l'axe de l'ancre). */
        public Vector3d approachPosition() {
            return new Vector3d(front).mul(APPROACH_DISTANCE).add(position);
        }

        /** Position d'arrivee : depart de l'approche si elle est possible, sinon la place d'amarrage. */
        public Vector3d arrivalPosition() {
            return canApproach() ? approachPosition() : position;
        }

        /**
         * Faille d'arrivee : derriere le vaisseau qui en sort (cote oppose a l'ancre), tournee vers l'ancre. Luc,
         * 8 decembre 2026 : elle s'ouvrait entre le vaisseau et l'ancre, donc devant lui.
         */
        public Vec3 riftCenter() {
            final Vec3 f = new Vec3(front.x, front.y, front.z);
            final double depth = Math.abs(f.x) * halfSize.x + Math.abs(f.y) * halfSize.y + Math.abs(f.z) * halfSize.z;
            final double back = (canApproach() ? APPROACH_DISTANCE : 0) + depth + 1.5;
            return boxCenter.add(f.scale(back));
        }

        /** Sens de sortie de la faille d'arrivee : vers l'ancre. */
        public Vec3 riftNormal() {
            return new Vec3(-front.x, -front.y, -front.z);
        }

        /** Couloir d'approche libre (blocs du monde et autres vaisseaux) ? */
        public boolean canApproach() {
            final Vec3 f = new Vec3(front.x, front.y, front.z);
            final Vec3 center = boxCenter.add(f.scale(APPROACH_DISTANCE / 2));
            final double sx = Math.max(0.5, halfSize.x * 2 - 4.2) + Math.abs(f.x) * APPROACH_DISTANCE;
            final double sy = Math.max(0.5, halfSize.y * 2 - 4.2) + Math.abs(f.y) * APPROACH_DISTANCE;
            final double sz = Math.max(0.5, halfSize.z * 2 - 4.2) + Math.abs(f.z) * APPROACH_DISTANCE;
            return JumpService.findObstacle(target, center, sx, sy, sz) == null;
        }
    }

    /** Placement, ou probleme (cle de traduction). */
    public record Result(@Nullable Placement placement, @Nullable String problem) {
        static Result fail(String key) {
            return new Result(null, key);
        }
    }

    /**
     * Connecteur de saut : un connecteur de faille du vaisseau (hors ancres connecteur), libre de preference (un
     * connecteur amarre sera detache au depart), ou null.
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

    /** Entite de bloc de l'ancre connecteur si son chunk est charge, sinon null. */
    @Nullable
    public static ConnectorAnchorBlockEntity anchorBlock(MinecraftServer server, AnchorRecord anchor) {
        final ServerLevel level = server.getLevel(anchor.dimension);
        final BlockPos pos = anchor.blockPos();
        if (level == null || !level.isLoaded(pos)) {
            return null;
        }
        return level.getBlockEntity(pos) instanceof ConnectorAnchorBlockEntity be ? be : null;
    }

    /** Probleme rapide (radar, debut de charge), sans calculer le placement. */
    @Nullable
    public static String quickProblem(MinecraftServer server, AnchorRecord anchor, @Nullable ServerSubLevel ship) {
        if (ship == null || jumpConnector(ship) == null) {
            return "status.riftnavigator.no_connector";
        }
        final ConnectorAnchorBlockEntity be = anchorBlock(server, anchor);
        if (be != null && be.isOccupied()) {
            return "status.riftnavigator.connector_busy";
        }
        return null;
    }

    /** Centre de l'ancre et direction de sa face avant, dans le monde (repere du vaisseau-mere si embarquee). */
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

    /** Point d'ouverture de la faille d'arrivee : 8 blocs devant l'ancre (ou au-dessus si elle n'est pas chargee). */
    public static Vec3 approach(MinecraftServer server, AnchorRecord anchor) {
        final ServerLevel level = server.getLevel(anchor.dimension);
        final Vec3[] front = level == null || !level.isLoaded(anchor.blockPos()) ? null : frontOf(level, anchor.blockPos());
        if (front == null) {
            return Vec3.atCenterOf(anchor.pos).add(0, 8, 0);
        }
        return front[0].add(front[1].scale(DOCK_DISTANCE + 5));
    }

    /** Calcule l'arrivee amarree du vaisseau a l'ancre connecteur. */
    public static Result plan(MinecraftServer server, AnchorRecord anchor, ServerSubLevel ship) {
        final ServerLevel target = server.getLevel(anchor.dimension);
        if (target == null) {
            return Result.fail("status.riftnavigator.anchor_missing");
        }
        final BlockPos anchorPos = anchor.blockPos();
        final ConnectorAnchorBlockEntity anchorBe = anchorBlock(server, anchor);
        if (anchorBe == null) {
            return Result.fail("status.riftnavigator.connector_unloaded");
        }
        if (anchorBe.isOccupied()) {
            return Result.fail("status.riftnavigator.connector_busy");
        }
        final RiftConnectorBlockEntity connector = jumpConnector(ship);
        if (connector == null) {
            return Result.fail("status.riftnavigator.no_connector");
        }
        final Vec3[] front = frontOf(target, anchorPos);
        if (front == null) {
            return Result.fail("status.riftnavigator.anchor_missing");
        }
        final Vector3d f = new Vector3d(front[1].x, front[1].y, front[1].z);
        final Vec3 goal = front[0].add(front[1].scale(DOCK_DISTANCE));

        // Direction actuelle du connecteur du vaisseau, dans le monde, et direction voulue (face a l'ancre).
        final Pose3dc pose = ship.logicalPose();
        final Direction cf = connector.getBlockState().getValue(BlockStateProperties.FACING);
        final Vector3d d = pose.transformNormal(new Vector3d(cf.getStepX(), cf.getStepY(), cf.getStepZ()),
                new Vector3d()).normalize();
        final Vector3d want = new Vector3d(f).negate();
        final boolean dVertical = Math.abs(d.y) > 0.7;
        final boolean wantVertical = Math.abs(want.y) > 0.7;
        if (dVertical != wantVertical || (dVertical && d.dot(want) < 0)) {
            // Il faudrait coucher ou retourner le vaisseau : refuse.
            return Result.fail("status.riftnavigator.connector_orientation");
        }
        final Quaterniond rotation;
        if (dVertical) {
            rotation = new Quaterniond().rotationTo(d, want);
        } else {
            // Cap : rotation autour de la verticale, puis petite correction si le vaisseau-mere penche.
            final double angle = Math.atan2(want.x, want.z) - Math.atan2(d.x, d.z);
            final Quaterniond yaw = new Quaterniond().rotationY(angle);
            final Vector3d turned = yaw.transform(new Vector3d(d));
            rotation = new Quaterniond().rotationTo(turned, want).mul(yaw);
        }

        // Nouvelle orientation, puis position logique telle que le centre du connecteur tombe sur le point vise.
        final Quaterniond orientation = new Quaterniond(rotation).mul(pose.orientation());
        final Vector3d local = new Vector3d(Vec3.atCenterOf(connector.getBlockPos()).x,
                Vec3.atCenterOf(connector.getBlockPos()).y, Vec3.atCenterOf(connector.getBlockPos()).z);
        final Vector3d arm = local.sub(pose.rotationPoint()).mul(pose.scale());
        orientation.transform(arm);
        final Vector3d position = new Vector3d(goal.x, goal.y, goal.z).sub(arm);

        // Boite du vaisseau une fois amarre : centre transporte, demi-tailles tournees.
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
     * Premier bloc solide dans la boite du vaisseau amarre, un bloc en retrait de chaque cote (le vaisseau touche
     * l'ancre), ou null.
     */
    @Nullable
    public static BlockPos obstacle(Placement placement) {
        // findObstacle ajoute un bloc de marge de chaque cote : on retire cette marge et un bloc de plus.
        return JumpService.findObstacle(placement.target(), placement.boxCenter(),
                Math.max(0.5, placement.halfSize().x * 2 - 4.2), Math.max(0.5, placement.halfSize().y * 2 - 4.2),
                Math.max(0.5, placement.halfSize().z * 2 - 4.2));
    }

    /** Deux ticks apres l'arrivee, quand le vaisseau est installe : verrouille la liaison avec l'ancre. */
    public static void lockLater(MinecraftServer server, ServerLevel target, UUID shipId, BlockPos anchorBlock) {
        DeferredRiderMoves.later(2, () -> {
            final ServerSubLevel ship = JumpService.findShip(target, shipId);
            final RiftConnectorBlockEntity connector = ship == null ? null : jumpConnector(ship);
            if (connector == null || !(target.getBlockEntity(anchorBlock) instanceof ConnectorAnchorBlockEntity anchor)) {
                RiftNavigator.LOGGER.warn("Amarrage impossible apres le saut du vaisseau {} (connecteur ou ancre introuvable)",
                        shipId);
                return;
            }
            // L'ancre a pu s'amarrer seule entre-temps (faces en contact des l'arrivee).
            final String state = connector.partner() == anchor ? "deja amarre"
                    : connector.dockTo(anchor) ? "amarre" : "ECHEC";
            RiftNavigator.LOGGER.info("Vaisseau {} et ancre connecteur {} : {} (ecart des faces {} blocs)",
                    shipId, anchorBlock, state, String.format("%.3f", connector.worldFace().distance(anchor.worldFace())));
        });
    }

    /**
     * Avant un saut : detache les connecteurs de faille du vaisseau (il quitte ce a quoi il est amarre). Les vaisseaux
     * amarres a ses ancres connecteur sont gardes : ils voyagent avec lui (vaisseau-mere).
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
                    RiftNavigator.LOGGER.info("Vaisseau {} detache (connecteur {})", ship.getUniqueId(), c.getBlockPos());
                }
            }
        }
    }

    /**
     * Apres une arrivee en recul ({@link Placement#arrivalPosition}) : le vaisseau avance a plat vers sa place
     * d'amarrage. Les connecteurs s'arriment d'eux-memes en arrivant face a face (les bras sortent a ce moment) ; a
     * defaut, au bout de {@link #APPROACH_TICKS}, le vaisseau est place et amarre directement.
     */
    public static void arrive(MinecraftServer server, ServerLevel target, UUID shipId, Placement placement) {
        if (!placement.canApproach()) {
            lockLater(server, target, shipId, placement.anchorBlock());
            return;
        }
        RiftNavigator.LOGGER.info("Vaisseau {} : approche de l'ancre connecteur {}", shipId, placement.anchorBlock());
        DeferredRiderMoves.later(2, () -> approach(server, target, shipId, placement.anchorBlock(), 0));
    }

    private static void approach(MinecraftServer server, ServerLevel target, UUID shipId, BlockPos anchorBlock,
                                 int tick) {
        final ServerSubLevel ship = JumpService.findShip(target, shipId);
        final RiftConnectorBlockEntity connector = ship == null ? null : jumpConnector(ship);
        final Vec3[] front = frontOf(target, anchorBlock);
        if (connector == null || front == null) {
            RiftNavigator.LOGGER.warn("Approche du vaisseau {} interrompue (vaisseau, connecteur ou ancre introuvable)",
                    shipId);
            return;
        }
        if (connector.isDocked()) {
            fr.luc.riftnavigator.warp.ShipStabilizer.holdStill(target, ship, new Vector3d());
            RiftNavigator.LOGGER.info("Vaisseau {} amarre apres une approche de {} ticks", shipId, tick);
            return;
        }
        final Vec3 goal = front[0].add(front[1].scale(DOCK_DISTANCE));
        final Vec3 center = Vec3.atCenterOf(connector.getBlockPos());
        final Vector3d now = ship.logicalPose().transformPosition(new Vector3d(center.x, center.y, center.z));
        final Vector3d delta = new Vector3d(goal.x, goal.y, goal.z).sub(now);
        final double distance = delta.length();
        if (tick >= APPROACH_TICKS || distance < 0.1) {
            // Trop long (vaisseau gene) ou arrive sans s'etre amarre : on finit d'un coup.
            final ConnectorAnchorBlockEntity anchor = target.getBlockEntity(anchorBlock)
                    instanceof ConnectorAnchorBlockEntity a ? a : null;
            final AnchorRecord record = anchor == null ? null : anchor.record();
            final Result result = record == null ? null : plan(server, record, ship);
            if (result != null && result.placement() != null) {
                fr.luc.riftnavigator.warp.ShipWarpService.get().warp(ship, target, result.placement().position(),
                        new Vector3d(), result.placement().rotation());
            }
            lockLater(server, target, shipId, anchorBlock);
            return;
        }
        // Ralentit en arrivant (moins d'un bloc par seconde dans le dernier demi-bloc).
        final double speed = Math.min(APPROACH_SPEED, Math.max(0.6, distance * 1.5));
        fr.luc.riftnavigator.warp.ShipStabilizer.holdStill(target, ship, delta.normalize(speed));
        DeferredRiderMoves.later(1, () -> approach(server, target, shipId, anchorBlock, tick + 1));
    }
}
