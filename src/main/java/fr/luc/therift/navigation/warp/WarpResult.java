package fr.luc.therift.navigation.warp;

import java.util.UUID;

/**
 * Resultat d'un saut.
 *
 * @param success   vrai si le vaisseau a ete deplace
 * @param subLevels nombre de sous-niveaux Sable deplaces (le vaisseau et ce qui y est attache)
 * @param shipId    identifiant Sable du vaisseau, a utiliser pour le retrouver apres un saut
 *                  inter-dimensions (l'objet Java change, l'identifiant reste)
 * @param error     raison de l'echec, ou null
 */
public record WarpResult(boolean success, int subLevels, UUID shipId, String error) {

    public static WarpResult ok(int subLevels, UUID shipId) {
        return new WarpResult(true, subLevels, shipId, null);
    }

    public static WarpResult fail(UUID shipId, String error) {
        return new WarpResult(false, 0, shipId, error);
    }
}
