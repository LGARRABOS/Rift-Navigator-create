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

    /** Simple fissure d'annonce : pas de tunnel a l'interieur. */
    default boolean isPreview() {
        return false;
    }

    /** Taille des gros pixels de la dechirure, en blocs. */
    default float pixelSize() {
        return 0.5f;
    }

    /** Longueur sur laquelle filent les trainees lumineuses derriere la faille, en blocs. */
    default float streakSpan() {
        return 48f;
    }
}
