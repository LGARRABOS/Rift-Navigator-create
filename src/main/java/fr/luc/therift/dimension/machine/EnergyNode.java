package fr.luc.therift.dimension.machine;

/**
 * Point d'un reseau de conduits ({@link RiftNetworks}). Energie en milliemes d'unite de charge (mUC), toujours entiere :
 * rien ne se perd dans un arrondi. A implementer par une entite de bloc, qui previent le reseau a son arrivee et a son
 * depart ({@link RiftNetworks#changed}).
 */
public interface EnergyNode {
    /** mUC que ce point peut donner tout de suite. */
    int supply();

    /** mUC que ce point peut prendre tout de suite. */
    int demand();

    /** Reserve (batterie) : elle ne se remplit qu'avec le surplus et ne se vide que si les sources ne suffisent pas. */
    default boolean isStore() {
        return false;
    }

    /** Retire {@code amount} mUC ({@code amount <= supply()}). */
    void take(int amount);

    /** Ajoute {@code amount} mUC ({@code amount <= demand()}). */
    void give(int amount);
}
