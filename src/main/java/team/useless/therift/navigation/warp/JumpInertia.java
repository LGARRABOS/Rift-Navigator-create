package team.useless.therift.navigation.warp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LivingEntityMovementExtension;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.navigation.network.JumpSettlePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Erases the inertia inherited from the ship after a jump.
 * <p> Seen in game (milestone 2): a player seated during a jump, who then stands up, is flung hundreds of blocks away.
 * Sable gives entities touching a sub-level an "inherited speed" (movement of their feet between the previous pose and
 * the current pose of the ship). On the tick of the jump, this movement equals the whole distance of the jump; a
 * passenger keeps it in memory (it does not apply while they are seated and decays by only 1% per tick), then receives
 * it all at once on leaving the seat. So this speed is reset to zero for a few seconds after the jump: on the server
 * for entities, on the client (packet) for players, whose client computes its own movement.
 */
public final class JumpInertia {

    /** Duration of the erasing: covers the interpolation of the ship on the client and a dimension change. */
    public static final int SETTLE_TICKS = 100;

    private record Pending(LivingEntity entity, int[] ticksLeft) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    private JumpInertia() {
    }

    /** Living entities aboard or around the group of ships, passengers included. To be called before the jump. */
    public static Set<LivingEntity> collect(ServerLevel level, List<ServerSubLevel> group) {
        final Set<LivingEntity> found = new HashSet<>();
        for (ServerSubLevel subLevel : group) {
            final AABB box = subLevel.boundingBox().toMojang().inflate(2.0);
            for (Entity e : level.getEntities((Entity) null, box,
                    e -> e instanceof LivingEntity && !Sable.HELPER.isInPlotGrid(e))) {
                found.add((LivingEntity) e);
            }
        }
        return found;
    }

    /** To be called after a successful jump. */
    public static void settle(Set<LivingEntity> entities) {
        for (LivingEntity entity : entities) {
            clear(entity);
            PENDING.add(new Pending(entity, new int[]{SETTLE_TICKS}));
            if (entity instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new JumpSettlePayload(SETTLE_TICKS));
            }
        }
    }

    /** Resets Sable's inherited speed to zero (and the vanilla speed, for a passenger). */
    public static void clear(LivingEntity entity) {
        if (entity instanceof LivingEntityMovementExtension extension) {
            final Vector3d inherited = extension.sable$getInheritedVelocity();
            if (inherited != null) {
                inherited.zero();
            }
        }
        if (entity.isPassenger()) {
            entity.setDeltaMovement(Vec3.ZERO);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        final Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            final Pending p = it.next();
            if (p.entity().isRemoved() || --p.ticksLeft()[0] <= 0) {
                it.remove();
                continue;
            }
            clear(p.entity());
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING.clear();
    }
}
