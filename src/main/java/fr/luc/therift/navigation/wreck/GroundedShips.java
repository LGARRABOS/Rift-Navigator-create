package fr.luc.therift.navigation.wreck;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.force.ForceGroup;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.navigation.warp.DeferredRiderMoves;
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
 * Aucun vaisseau ne vole dans The Rift (demande de Luc, 23 decembre 2026) : a chaque pas de physique, portance et poussee
 * sont annulees (helices, ballons, voiles, blocs flottants comme la levitite). La gravite, les roues, les ressorts et les
 * liaisons restent : un vehicule terrestre roule, un appareil en l'air tombe. Exceptions : la descente du naufrage, qui
 * pilote elle-meme les vaisseaux, et un vaisseau libere ({@link Shipwreck#release}).
 */
public final class GroundedShips {
    /** Vaisseau libere : il a le droit de voler dans The Rift, jusqu'a ce qu'il en sorte. */
    private static final String FREE = "therift_free";

    /** Une helice arretee plus longtemps que cela compte comme remise en marche (ticks). */
    private static final int RESTART_TICKS = 40;
    /** Delai du message apres s'etre assis (ticks). */
    private static final int SEATED_TICKS = 60;
    /** Un message par joueur au plus, toutes les 10 s. */
    private static final int TELL_TICKS = 200;
    /** Dernier tick ou la poussee, ou la flottaison, de chaque vaisseau a ete coupee. */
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

    /** Ce vaisseau est-il prive de portance et de poussee ? */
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

    /** Sable a calcule les forces de chaque vaisseau et va les appliquer. */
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
            // Helices et ballons : forces encore en attente, on les retire.
            ship.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get()).reset();
            ship.getOrCreateQueuedForceGroup(ForceGroups.BALLOON_LIFT.get()).reset();
            // Voiles et blocs flottants : deja appliquees. Sable en garde le detail si on le lui demande ; on applique
            // l'exact oppose dans le meme pas.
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
     * Le vaisseau vient d'etre assemble avec de quoi flotter, ou une helice ou un ballon se met en marche : les joueurs a bord
     * savent pourquoi rien ne se passe. Une seule fois par mise en marche, pas tant que cela dure.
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

    /** Un joueur s'assoit a bord : il sait pourquoi rien ne decollera. */
    private static void onMount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() instanceof ServerPlayer player && RiftWorld.isRift(player.level())
                && event.getEntityBeingMounted() != null
                && Sable.HELPER.getContaining(event.getEntityBeingMounted()) instanceof ServerSubLevel ship && grounded(ship)) {
            // Minecraft affiche d'abord « Appuyez sur Maj pour descendre » au meme endroit : on passe apres.
            DeferredRiderMoves.later(SEATED_TICKS, () -> {
                if (player.isPassenger() && !ship.isRemoved() && grounded(ship)) {
                    tell(player, ship);
                }
            });
        }
    }
}
