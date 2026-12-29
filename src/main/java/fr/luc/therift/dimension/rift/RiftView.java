package fr.luc.therift.dimension.rift;

import net.minecraft.world.phys.Vec3;

/**
 * Ce que le rendu et les particules ont besoin de savoir d'une faille : failles des vaisseaux (navigation) et failles
 * naturelles ({@link NaturalRiftEntity}). A implementer par une entite, placee au centre de la faille.
 */
public interface RiftView {
    /** Part de l'ouverture occupee par la fissure seule (voir le rendu) : une annonce ne va pas plus loin. */
    float CRACK_END = 0.35f;

    float riftWidth();

    float riftHeight();

    int color();

    Vec3 normal();

    /** Ouverture visible, de 0 (fermee) a 1 (grande ouverte). */
    float openness(float partialTick);

    /** Avancement de la fermeture d'une faille qui s'etait ouverte en entier, de 0 (pas commencee) a 1. */
    float closing(float partialTick);

    /** La dechirure seule, sans vitre brisee autour. */
    default boolean isBare() {
        return false;
    }

    /** Dans The Rift, une faille montre le monde normal, sauf si elle n'y mene pas. */
    default boolean leadsHome() {
        return true;
    }

    /** Simple annonce : la vitre se fissure, rien ne s'ouvre. */
    default boolean isPreview() {
        return false;
    }
}
