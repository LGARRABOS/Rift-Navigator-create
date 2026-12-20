package fr.luc.therift.navigation.warp;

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
 * Replace les entites debout sur un vaisseau apres un saut dans la meme dimension.
 * <p>
 * Constat en jeu (jalon 1) : juste apres {@code pipeline.teleport}, Sable croit encore que le vaisseau
 * vient de parcourir tout le saut en un tick. Un joueur deplace tout de suite est alors « transporte »
 * une seconde fois par Sable (il arrive a +2D, le vaisseau a +D) ; un joueur laisse sur place reste
 * derriere. On note donc sa position dans le repere du vaisseau avant le saut, et on le replace
 * quelques ticks plus tard, quand la pose du vaisseau est stable, a la position absolue correspondante.
 */
public final class DeferredRiderMoves {

    /** Ticks d'attente avant de replacer les entites. */
    private static final int DELAY_TICKS = 2;

    private record Pending(ServerLevel level, Entity entity, ServerSubLevel ship, Vector3d local, int[] ticksLeft) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();
    private static final List<Object[]> TASKS = new ArrayList<>();

    private DeferredRiderMoves() {
    }

    /** A appeler avant la teleportation du vaisseau. */
    static void schedule(ServerLevel level, Entity entity, ServerSubLevel ship) {
        final Vector3d world = new Vector3d(entity.getX(), entity.getY(), entity.getZ());
        final Vector3d local = ship.logicalPose().transformPositionInverse(world, new Vector3d());
        PENDING.add(new Pending(level, entity, ship, local, new int[]{DELAY_TICKS}));
    }

    /** Lance une action apres quelques ticks serveur. */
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
