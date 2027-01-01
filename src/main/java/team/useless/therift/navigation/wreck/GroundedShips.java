package team.useless.therift.navigation.wreck;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.force.ForceGroup;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.navigation.warp.DeferredRiderMoves;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.joml.Vector3d;

/**
 * No ship flies in The Rift (asked by the team, 23 December 2026): at each physics step, lift and thrust are cancelled
 * (propellers, balloons, sails, floating blocks such as levitite). Gravity, wheels, springs and constraints remain: a
 * land vehicle rolls, a craft in the air falls. Exceptions: the descent of the shipwreck, which drives the ships itself,
 * and a released ship ({@link Shipwreck#release}).
 */
public final class GroundedShips {
    /** Released ship: it is allowed to fly in The Rift, until it leaves it. */
    private static final String FREE = "therift_free";

    /** A propeller stopped for longer than this counts as started again (ticks). */
    private static final int RESTART_TICKS = 40;
    /** Delay of the message after sitting down (ticks). */
    private static final int SEATED_TICKS = 60;
    /** One message per player at most, every 10 s. */
    private static final int TELL_TICKS = 200;
    /** Last tick when the thrust, or the buoyancy, of each ship was cut. */
    private static final Map<UUID, Integer> THRUST = new HashMap<>();
    private static final Map<UUID, Integer> FLOATING = new HashMap<>();
    private static final Map<UUID, Integer> TOLD = new HashMap<>();

    private GroundedShips() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(GroundedShips::beforePhysics);
        NeoForge.EVENT_BUS.addListener(GroundedShips::onMount);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            THRUST.clear();
            FLOATING.clear();
            TOLD.clear();
        });
    }

    /** Is this ship deprived of lift and thrust? */
    public static boolean grounded(ServerSubLevel ship) {
        return RiftConfig.GROUND_SHIPS.get() && RiftWorld.isRift(ship.getLevel()) && !free(ship)
                && !Shipwreck.descending(ship.getUniqueId());
    }

    private static boolean free(ServerSubLevel ship) {
        final CompoundTag data = ship.getUserDataTag();
        return data != null && data.getBoolean(FREE);
    }

    static void setFree(ServerSubLevel ship, boolean free) {
        if (free == free(ship)) {
            return;
        }
        final CompoundTag data = ship.getUserDataTag() == null ? new CompoundTag() : ship.getUserDataTag().copy();
        if (free) {
            data.putBoolean(FREE, true);
        } else {
            data.remove(FREE);
        }
        ship.setUserDataTag(data);
    }

    /** Sable has computed the forces of each ship and is about to apply them. */
    private static void beforePhysics(ForgeSablePrePhysicsTickEvent event) {
        final ServerLevel level = event.getPhysicsSystem().getLevel();
        if (!RiftWorld.isRift(level)) {
            return;
        }
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            if (ship.isRemoved() || !grounded(ship)) {
                continue;
            }
            announce(ship, level.getServer().getTickCount());
            // Propellers and balloons: forces still pending, we remove them.
            ship.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get()).reset();
            ship.getOrCreateQueuedForceGroup(ForceGroups.BALLOON_LIFT.get()).reset();
            // Sails and floating blocks: already applied. Sable keeps the details if asked to; we apply the exact
            // opposite in the same step.
            ship.enableIndividualQueuedForcesTracking(true);
            cancel(ship, ForceGroups.LIFT);
            cancel(ship, ForceGroups.LEVITATION);
        }
    }

    private static void cancel(ServerSubLevel ship, Supplier<ForceGroup> kind) {
        final QueuedForceGroup group = ship.getOrCreateQueuedForceGroup(kind.get());
        final List<QueuedForceGroup.PointForce> applied = List.copyOf(group.getRecordedPointForces());
        group.reset();
        for (QueuedForceGroup.PointForce force : applied) {
            group.getForceTotal().applyImpulseAtPoint(ship, force.point(), new Vector3d(force.force()).negate());
        }
    }

    /**
     * The ship has just been assembled with something to float with, or a propeller or a balloon starts: the players aboard
     * know why nothing happens. Only once per start, not as long as it lasts.
     */
    private static void announce(ServerSubLevel ship, int now) {
        final boolean thrust = pushes(ship, ForceGroups.PROPULSION) || pushes(ship, ForceGroups.BALLOON_LIFT);
        final boolean floats = !ship.getOrCreateQueuedForceGroup(ForceGroups.LEVITATION.get()).getRecordedPointForces().isEmpty();
        if ((thrust && starts(THRUST, ship, now)) | (floats && starts(FLOATING, ship, now))) {
            final BoundingBox3dc box = ship.boundingBox();
            final AABB aboard = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).inflate(2);
            ship.getLevel().getEntitiesOfClass(ServerPlayer.class, aboard).forEach(player -> tell(player, ship));
        }
    }

    private static boolean pushes(ServerSubLevel ship, Supplier<ForceGroup> kind) {
        return ship.getOrCreateQueuedForceGroup(kind.get()).getForceTotal().getLocalForce().lengthSquared() > 1.0e-8;
    }

    private static boolean starts(Map<UUID, Integer> last, ServerSubLevel ship, int now) {
        final Integer before = last.put(ship.getUniqueId(), now);
        return before == null || now - before > RESTART_TICKS;
    }

    private static void tell(ServerPlayer player, ServerSubLevel ship) {
        final int now = player.server.getTickCount();
        final Integer before = TOLD.get(player.getUUID());
        if (before == null || now - before >= TELL_TICKS) {
            TOLD.put(player.getUUID(), now);
            player.displayClientMessage(Component.translatable(WreckNail.isNailed(ship)
                    ? "message.therift.ship_nailed" : "message.therift.no_ship_flight"), true);
        }
    }

    /** A player sits down aboard: they know why nothing will take off. */
    private static void onMount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() instanceof ServerPlayer player && RiftWorld.isRift(player.level())
                && event.getEntityBeingMounted() != null
                && Sable.HELPER.getContaining(event.getEntityBeingMounted()) instanceof ServerSubLevel ship && grounded(ship)) {
            // Minecraft first shows "Press Shift to dismount" in the same place: we come after it.
            DeferredRiderMoves.later(SEATED_TICKS, () -> {
                if (player.isPassenger() && !ship.isRemoved() && grounded(ship)) {
                    tell(player, ship);
                }
            });
        }
    }
}
