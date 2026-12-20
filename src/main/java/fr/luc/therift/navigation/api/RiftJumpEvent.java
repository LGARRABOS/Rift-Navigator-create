package fr.luc.therift.navigation.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;

import java.util.UUID;

/**
 * Publie sur {@code NeoForge.EVENT_BUS} apres chaque saut reussi d'un vaisseau, pour que les autres mods mettent a jour
 * les positions qu'ils gardent (amarrages, cables, waypoints...). Cote serveur uniquement.
 * <p>
 * Apres un saut vers une autre dimension, l'objet Sable du vaisseau change : le retrouver par {@link #shipId()} dans
 * {@link #to()}.
 */
public class RiftJumpEvent extends Event {

    private final UUID shipId;
    private final ServerLevel from;
    private final ServerLevel to;
    private final Vec3 fromPos;
    private final Vec3 toPos;
    private final UUID anchorId;
    private final int distance;
    private final int cost;

    public RiftJumpEvent(UUID shipId, ServerLevel from, ServerLevel to, Vec3 fromPos, Vec3 toPos, UUID anchorId,
                         int distance, int cost) {
        this.shipId = shipId;
        this.from = from;
        this.to = to;
        this.fromPos = fromPos;
        this.toPos = toPos;
        this.anchorId = anchorId;
        this.distance = distance;
        this.cost = cost;
    }

    /** Identifiant Sable du vaisseau (stable d'une dimension a l'autre). */
    public UUID shipId() {
        return shipId;
    }

    /** Monde de depart. */
    public ServerLevel from() {
        return from;
    }

    /** Monde d'arrivee (le meme, ou une autre dimension). */
    public ServerLevel to() {
        return to;
    }

    /** Centre de la boite englobante du vaisseau avant le saut. */
    public Vec3 fromPos() {
        return fromPos;
    }

    /** Point d'arrivee (centre de la faille d'arrivee). */
    public Vec3 toPos() {
        return toPos;
    }

    /** Ancre visee. */
    public UUID anchorId() {
        return anchorId;
    }

    /** Distance en equivalent Overworld. */
    public int distance() {
        return distance;
    }

    /** Unites de charge consommees. */
    public int cost() {
        return cost;
    }

    /** Vrai si le saut a change de dimension. */
    public boolean changedDimension() {
        return from != to;
    }
}
