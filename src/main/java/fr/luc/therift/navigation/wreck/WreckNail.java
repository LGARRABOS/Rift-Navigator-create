package fr.luc.therift.navigation.wreck;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.neoforge.event.ForgeSableSubLevelContainerReadyEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.heat.SubLevelHeatMapManager;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Epave clouee au monde. La marque est ecrite dans les donnees libres du sous-niveau Sable ({@code user_data}), que Sable
 * sauvegarde avec lui : elle survit aux redemarrages et aux rechargements de tronçons. Chaque tick, un sous-niveau marque
 * est tenu par une liaison fixe avec le monde, recreee des qu'elle manque, et remis a sa place s'il en a bouge.
 */
public final class WreckNail {
    private static final String KEY = "therift_wreck";
    /** Ecarts toleres avant de remettre l'epave a sa place : blocs, puis sinus du demi-angle. */
    private static final double MAX_DRIFT = 0.01;
    private static final double MAX_TURN = 0.002;

    private static final Map<UUID, PhysicsConstraintHandle> HANDLES = new HashMap<>();
    /** Epave que Sable est en train de couper : le sous-niveau cree juste apres est un de ses morceaux. */
    @Nullable
    private static UUID splitting;
    /** Morceaux d'epave a clouer au prochain tick. */
    private static final Set<UUID> PIECES = new HashSet<>();
    /** Sous-niveaux apparus depuis le dernier tick (pour lire « coupe de » avant que Sable ne l'efface). */
    private static final Set<UUID> ADDED = new HashSet<>();

    private WreckNail() {
    }

    static void register() {
        GroundedShips.register();
        SubLevelHeatMapManager.addSplitListener((level, bounds, blocks) -> {
            final BlockPos first = blocks.isEmpty() ? null : blocks.iterator().next();
            splitting = first != null && !level.isClientSide
                    && Sable.HELPER.getContaining(level, first) instanceof ServerSubLevel ship && isNailed(ship)
                    ? ship.getUniqueId() : null;
        });
        NeoForge.EVENT_BUS.addListener((ForgeSableSubLevelContainerReadyEvent event) -> {
            if (event.getLevel() instanceof ServerLevel) {
                event.getContainer().addObserver(new Observer());
            }
        });
        NeoForge.EVENT_BUS.addListener((ForgeSablePrePhysicsTickEvent event) -> findPieces());
        NeoForge.EVENT_BUS.addListener(WreckNail::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            HANDLES.clear();
            PIECES.clear();
            ADDED.clear();
            LEVELS.clear();
            splitting = null;
        });
    }

    /** Monde de chaque sous-niveau suivi par {@link #ADDED}. */
    private static final Map<UUID, ServerLevel> LEVELS = new HashMap<>();

    private static final class Observer implements SubLevelObserver {
        @Override
        public void onSubLevelAdded(SubLevel subLevel) {
            if (!(subLevel instanceof ServerSubLevel ship)) {
                return;
            }
            if (splitting != null) {
                PIECES.add(ship.getUniqueId());
                splitting = null;
            } else {
                ADDED.add(ship.getUniqueId());
                LEVELS.put(ship.getUniqueId(), ship.getLevel());
            }
        }

        @Override
        public void onSubLevelRemoved(SubLevel subLevel, SubLevelRemovalReason reason) {
            HANDLES.remove(subLevel.getUniqueId());
            if (reason == SubLevelRemovalReason.REMOVED && subLevel instanceof ServerSubLevel ship && isNailed(ship)) {
                Shipwreck.forget(ship.getLevel().getServer(), ship.getUniqueId());
            }
        }
    }

    /** Morceau detache autrement que par une coupure (assembleur physique d'un autre mod pose sur l'epave). */
    private static void findPieces() {
        if (ADDED.isEmpty()) {
            return;
        }
        for (UUID id : ADDED) {
            final ServerLevel level = LEVELS.remove(id);
            final ServerSubLevel piece = level == null ? null : find(level, id);
            final UUID parent = piece == null ? null : piece.getSplitFromSubLevel();
            final ServerSubLevel from = parent == null ? null : find(level, parent);
            if (from != null && isNailed(from)) {
                PIECES.add(id);
            }
        }
        ADDED.clear();
    }

    @Nullable
    static ServerSubLevel find(ServerLevel level, UUID id) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        return container != null && container.getSubLevel(id) instanceof ServerSubLevel ship && !ship.isRemoved() ? ship : null;
    }

    public static boolean isNailed(ServerSubLevel ship) {
        final CompoundTag data = ship.getUserDataTag();
        return data != null && data.contains(KEY, Tag.TAG_COMPOUND);
    }

    /** Pose le sous-niveau exactement a cet endroit et l'y cloue. */
    static void nail(ServerSubLevel ship, Vector3d pos, Quaterniond rot) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(ship.getLevel());
        if (container == null) {
            return;
        }
        final PhysicsPipeline pipeline = container.physicsSystem().getPipeline();
        removeHandle(ship);
        pipeline.teleport(ship, new Vector3d(pos), new Quaterniond(rot));
        pipeline.resetVelocity(ship);
        // Point d'attache : note par rapport au centre du plot. Il ne bouge pas quand le centre de masse change (bloc casse).
        final Vector3d attach = new Vector3d(ship.logicalPose().rotationPoint());
        final BlockPos center = ship.getPlot().getCenterBlock();
        final CompoundTag tag = new ShipwreckData.Goal(pos, rot).save();
        tag.putDouble("ax", attach.x - center.getX());
        tag.putDouble("ay", attach.y - center.getY());
        tag.putDouble("az", attach.z - center.getZ());
        GroundedShips.setFree(ship, false);
        // Les donnees libres peuvent servir a d'autres : on ajoute la marque sans toucher au reste.
        final CompoundTag data = ship.getUserDataTag() == null ? new CompoundTag() : ship.getUserDataTag().copy();
        data.put(KEY, tag);
        ship.setUserDataTag(data);
        hold(container, ship);
    }

    /** Libere l'epave (etape 6g ; commande de test en attendant). Vrai si elle etait clouee. */
    static boolean release(ServerSubLevel ship) {
        if (!isNailed(ship)) {
            return false;
        }
        final CompoundTag data = ship.getUserDataTag().copy();
        data.remove(KEY);
        ship.setUserDataTag(data);
        GroundedShips.setFree(ship, true);
        removeHandle(ship);
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(ship.getLevel());
        if (container != null) {
            container.physicsSystem().getPipeline().wakeUp(ship);
        }
        return true;
    }

    private static void removeHandle(ServerSubLevel ship) {
        final PhysicsConstraintHandle handle = HANDLES.remove(ship.getUniqueId());
        if (handle != null && handle.isValid()) {
            handle.remove();
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        findPieces();
        for (ServerLevel level : event.getServer().getAllLevels()) {
            final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null) {
                continue;
            }
            for (ServerSubLevel ship : List.copyOf(container.getAllSubLevels())) {
                if (ship.isRemoved()) {
                    continue;
                }
                if (!RiftWorld.isRift(level)) {
                    GroundedShips.setFree(ship, false);
                }
                if (PIECES.remove(ship.getUniqueId()) && !isNailed(ship)) {
                    nail(ship, new Vector3d(ship.logicalPose().position()), new Quaterniond(ship.logicalPose().orientation()));
                    TheRift.LOGGER.info("Morceau d'epave {} cloue", ship.getUniqueId());
                } else if (isNailed(ship)) {
                    hold(container, ship);
                }
            }
        }
    }

    private static void hold(ServerSubLevelContainer container, ServerSubLevel ship) {
        final CompoundTag tag = ship.getUserDataTag().getCompound(KEY);
        final ShipwreckData.Goal goal = ShipwreckData.Goal.load(tag);
        final BlockPos center = ship.getPlot().getCenterBlock();
        final Vector3d attach = new Vector3d(center.getX() + tag.getDouble("ax"), center.getY() + tag.getDouble("ay"),
                center.getZ() + tag.getDouble("az"));
        final PhysicsPipeline pipeline = container.physicsSystem().getPipeline();
        final Quaterniond now = new Quaterniond(ship.logicalPose().orientation());
        final Quaterniond error = new Quaterniond(goal.rot()).mul(now.invert(new Quaterniond()));
        final double drift = ship.logicalPose().transformPosition(new Vector3d(attach)).distance(goal.pos());
        final double turn = Math.sqrt(error.x * error.x + error.y * error.y + error.z * error.z);
        if (drift > MAX_DRIFT || turn > MAX_TURN) {
            // position logique qui remet le point d'attache a sa place
            final Vector3d offset = new Vector3d(attach).sub(ship.logicalPose().rotationPoint());
            goal.rot().transform(offset);
            pipeline.teleport(ship, new Vector3d(goal.pos()).sub(offset), new Quaterniond(goal.rot()));
            pipeline.resetVelocity(ship);
        }
        final PhysicsConstraintHandle handle = HANDLES.get(ship.getUniqueId());
        if (handle != null && handle.isValid()) {
            return;
        }
        try {
            final PhysicsConstraintHandle fixed = pipeline.addConstraint(ship, null,
                    new FixedConstraintConfiguration(attach, new Vector3d(goal.pos()), new Quaterniond(goal.rot()).invert()));
            if (fixed != null) {
                fixed.setContactsEnabled(false);
                HANDLES.put(ship.getUniqueId(), fixed);
            }
        } catch (RuntimeException e) {
            // Sans liaison, la remise en place de chaque tick suffit a la tenir ; on reessaiera.
            TheRift.LOGGER.debug("Liaison de l'epave {} impossible", ship.getUniqueId(), e);
        }
    }
}
