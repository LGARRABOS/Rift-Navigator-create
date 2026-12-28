package fr.luc.therift.dimension.entity;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Vie d'un boss selon le nombre de combattants : la moitie de sa vie en plus par joueur supplementaire, jusqu'a quatre joueurs, puis fixe
 * (choix de Luc, 27 decembre 2026 : donjons concus pour quatre joueurs au plus).
 */
final class BossHealth {
    static final int MOST_FIGHTERS = 4;
    private static final double PER_FIGHTER = 0.5;

    private BossHealth() {
    }

    /** Part de vie ajoutee pour ce nombre de joueurs. */
    static double share(int fighters) {
        return PER_FIGHTER * (Math.max(1, Math.min(MOST_FIGHTERS, fighters)) - 1);
    }

    /**
     * Valeur de la vie maximale sans le plafond de Minecraft (1 024), a rendre par {@code getAttributeValue} du boss. L'attribut lui-meme
     * n'est pas touche : aucune autre creature ne change.
     */
    static double uncapped(AttributeInstance health) {
        double base = health.getBaseValue(), more = 0, times = 1;
        for (AttributeModifier modifier : health.getModifiers()) {
            switch (modifier.operation()) {
                case ADD_VALUE -> base += modifier.amount();
                case ADD_MULTIPLIED_BASE -> more += modifier.amount();
                case ADD_MULTIPLIED_TOTAL -> times *= 1 + modifier.amount();
            }
        }
        return Math.max(1, base * (1 + more) * times);
    }
}
