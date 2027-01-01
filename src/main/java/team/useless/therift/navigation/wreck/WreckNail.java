package team.useless.therift.navigation.wreck;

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
import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWorld;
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
 * Wreck nailed to the world. The mark is written in the free data of the Sable sub-level ({@code user_data}), which Sable
 * saves with it: it survives restarts and chunk reloads. Every tick, a marked sub-level is held by a fixed constraint
 * with the world, recreated as soon as it is missing, and put back in place if it has moved.
 */
public final class WreckNail {
    private static final String KEY = "therift_wreck";
    /** Deviations tolerated before putting the wreck back in place: blocks, then sine of the half-angle. */
    private static final double MAX_DRIFT = 0.01;
    private static final double MAX_TURN = 0.002;

    private static final Map<UUID, PhysicsConstraintHandle> HANDLES = new HashMap<>();
    /** Wreck that Sable is splitting: the sub-level created right after is one of its pieces. */
    @Nullable
    private static UUID splitting;
    /** Pieces of wreck to nail at the next tick. */
    private static final Set<UUID> PIECES = new HashSet<>();
    /** Sub-levels that appeared since the last tick (to read "split from" before Sable erases it). */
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

    /** World of each sub-level tracked by {@link #ADDED}. */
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

    /** Piece detached otherwise than by a split (another mod's physics assembler placed on the wreck). */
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

    /** Places the sub-level exactly at this spot and nails it there. */
    static void nail(ServerSubLevel ship, Vector3d pos, Quaterniond rot) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(ship.getLevel());
        if (container == null) {
            return;
        }
        final PhysicsPipeline pipeline = container.physicsSystem().getPipeline();
        removeHandle(ship);
        pipeline.teleport(ship, new Vector3d(pos), new Quaterniond(rot));
        pipeline.resetVelocity(ship);
        // Attachment point: noted relative to the centre of the plot. It does not move when the centre of mass changes
        // (broken block).
        final Vector3d attach = new Vector3d(ship.logicalPose().rotationPoint());
        final BlockPos center = ship.getPlot().getCenterBlock();
        final CompoundTag tag = new ShipwreckData.Goal(pos, rot).save();
        tag.putDouble("ax", attach.x - center.getX());
        tag.putDouble("ay", attach.y - center.getY());
        tag.putDouble("az", attach.z - center.getZ());
        GroundedShips.setFree(ship, false);
        // The free data may be used by others: we add the mark without touching the rest.
        final CompoundTag data = ship.getUserDataTag() == null ? new CompoundTag() : ship.getUserDataTag().copy();
        data.put(KEY, tag);
        ship.setUserDataTag(data);
        hold(container, ship);
    }

    /** Releases the wreck (step 6g; test command in the meantime). True if it was nailed. */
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
            // logical position that puts the attachment point back in place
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
            // Without a constraint, putting it back in place every tick is enough to hold it; we will try again.
            TheRift.LOGGER.debug("Liaison de l'epave {} impossible", ship.getUniqueId(), e);
        }
    }
}
