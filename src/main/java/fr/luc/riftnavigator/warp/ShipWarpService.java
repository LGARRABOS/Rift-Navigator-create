package fr.luc.riftnavigator.warp;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3dc;

/**
 * Seul point de contact entre Rift Navigator et le moteur physique des vaisseaux.
 * <p>
 * Tout le reste du mod passe par cette interface. Le jour ou le Simulated Team publie
 * son API officielle de deplacement, il suffira d'en ecrire une seconde implementation.
 */
public interface ShipWarpService {

    /**
     * Deplace un vaisseau, et tout ce qui lui est attache, vers une position.
     *
     * @param ship     le sous-niveau Sable du vaisseau
     * @param target   le monde d'arrivee (le meme ou une autre dimension)
     * @param position la position d'arrivee du centre logique du vaisseau
     */
    default WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position) {
        return warp(ship, target, position, null);
    }

    /**
     * Comme {@link #warp(ServerSubLevel, ServerLevel, Vector3dc)}, avec la vitesse lineaire donnee au vaisseau a
     * l'arrivee ({@code null} = il garde la sienne).
     */
    default WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position,
                            @javax.annotation.Nullable Vector3dc velocity) {
        return warp(ship, target, position, velocity, null);
    }

    /**
     * Comme {@link #warp(ServerSubLevel, ServerLevel, Vector3dc, Vector3dc)}, en tournant aussi le vaisseau (et son
     * groupe) de {@code rotation} autour de sa position logique. Avec une rotation (amarrage a une ancre connecteur),
     * le vaisseau arrive immobile et n'est pas remis a plat.
     */
    WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position,
                    @javax.annotation.Nullable Vector3dc velocity,
                    @javax.annotation.Nullable org.joml.Quaterniondc rotation);

    /** Vitesse lineaire actuelle du vaisseau (blocs/s), ou null. */
    @javax.annotation.Nullable
    org.joml.Vector3d linearVelocity(ServerSubLevel ship);

    /**
     * Identifiant d'un autre vaisseau (hors le groupe de {@code self} : cordes, amarrages) dont la boite englobante
     * touche la zone donnee dans ce monde, ou null si la zone est libre.
     */
    @javax.annotation.Nullable
    java.util.UUID otherShipIn(ServerLevel level, net.minecraft.world.phys.AABB area, ServerSubLevel self);

    static ShipWarpService get() {
        return SableShipWarpService.INSTANCE;
    }
}
