package fr.luc.therift.navigation.warp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LivingEntityMovementExtension;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.navigation.network.JumpSettlePayload;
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
 * Efface l'inertie heritee du vaisseau apres un saut.
 * <p>
 * Constat en jeu (jalon 2) : un joueur assis pendant un saut, qui se leve ensuite, est projete a des centaines
 * de blocs. Sable donne aux entites qui touchent un sous-niveau une « vitesse heritee » (deplacement de leurs
 * pieds entre la pose precedente et la pose courante du vaisseau). Le tick du saut, ce deplacement vaut toute la
 * distance du saut ; un passager la garde en memoire (elle ne s'applique pas tant qu'il est assis et ne decroit
 * que de 1 % par tick), puis la recoit d'un coup en descendant du siege. On remet donc cette vitesse a zero
 * pendant quelques secondes apres le saut : cote serveur pour les entites, cote client (paquet) pour les
 * joueurs, dont le client calcule lui-meme le mouvement.
 */
public final class JumpInertia {

    /** Duree de l'effacement : couvre l'interpolation du vaisseau cote client et un changement de dimension. */
    public static final int SETTLE_TICKS = 100;

    private record Pending(LivingEntity entity, int[] ticksLeft) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    private JumpInertia() {
    }

    /** Entites vivantes a bord ou autour du groupe de vaisseaux, passagers compris. A appeler avant le saut. */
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

    /** A appeler apres un saut reussi. */
    public static void settle(Set<LivingEntity> entities) {
        for (LivingEntity entity : entities) {
            clear(entity);
            PENDING.add(new Pending(entity, new int[]{SETTLE_TICKS}));
            if (entity instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new JumpSettlePayload(SETTLE_TICKS));
            }
        }
    }

    /** Remet a zero la vitesse heritee de Sable (et la vitesse vanilla, pour un passager). */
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
