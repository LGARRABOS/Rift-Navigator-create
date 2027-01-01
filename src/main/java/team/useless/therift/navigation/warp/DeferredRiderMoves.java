package team.useless.therift.navigation.warp;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Puts the entities standing on a ship back in place after a jump within the same dimension.
 * <p> Seen in game (milestone 1): right after {@code pipeline.teleport}, Sable still believes the ship has just covered
 * the whole jump in one tick. A player moved at once is then "carried" a second time by Sable (they arrive at +2D, the
 * ship at +D); a player left in place stays behind. So we note their position in the ship's frame before the jump, and
 * put them back a few ticks later, when the ship's pose is stable, at the corresponding absolute position.
 */
public final class DeferredRiderMoves {

    /** Ticks to wait before putting the entities back. */
    private static final int DELAY_TICKS = 2;

    private record Pending(ServerLevel level, Entity entity, ServerSubLevel ship, Vector3d local, int[] ticksLeft) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();
    private static final List<Object[]> TASKS = new ArrayList<>();

    private DeferredRiderMoves() {
    }

    /** To be called before teleporting the ship. */
    static void schedule(ServerLevel level, Entity entity, ServerSubLevel ship) {
        final Vector3d world = new Vector3d(entity.getX(), entity.getY(), entity.getZ());
        final Vector3d local = ship.logicalPose().transformPositionInverse(world, new Vector3d());
        PENDING.add(new Pending(level, entity, ship, local, new int[]{DELAY_TICKS}));
    }

    /** Runs an action after a few server ticks. */
    public static void later(int ticks, Runnable task) {
        TASKS.add(new Object[]{new int[]{ticks}, task});
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!TASKS.isEmpty()) {
            final List<Runnable> due = new ArrayList<>();
            TASKS.removeIf(t -> {
                if (--((int[]) t[0])[0] > 0) {
                    return false;
                }
                due.add((Runnable) t[1]);
                return true;
            });
            due.forEach(Runnable::run);
        }
        final Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            final Pending p = it.next();
            if (--p.ticksLeft()[0] > 0) {
                continue;
            }
            it.remove();
            if (p.entity().isRemoved() || !p.entity().isAlive() || p.ship().isRemoved() || p.entity().level() != p.level()) {
                continue;
            }
            final Vector3d dest = p.ship().logicalPose().transformPosition(new Vector3d(p.local()));
            p.entity().teleportTo(p.level(), dest.x, dest.y, dest.z, Set.of(),
                    p.entity().getYRot(), p.entity().getXRot());
            p.entity().setDeltaMovement(Vec3.ZERO);
            p.entity().resetFallDistance();
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING.clear();
        TASKS.clear();
    }
}
