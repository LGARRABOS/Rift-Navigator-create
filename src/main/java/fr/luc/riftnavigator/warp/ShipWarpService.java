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
    WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position);

    static ShipWarpService get() {
        return SableShipWarpService.INSTANCE;
    }
}
