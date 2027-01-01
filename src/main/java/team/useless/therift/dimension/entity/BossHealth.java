package team.useless.therift.dimension.entity;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Health of a boss according to the number of fighters: half its health more per extra player, up to four players, then fixed (the team's
 * choice, 27 December 2026: dungeons designed for four players at most).
 */
final class BossHealth {
    static final int MOST_FIGHTERS = 4;
    private static final double PER_FIGHTER = 0.5;

    private BossHealth() {
    }

    /** Share of health added for this number of players. */
    static double share(int fighters) {
        return PER_FIGHTER * (Math.max(1, Math.min(MOST_FIGHTERS, fighters)) - 1);
    }

    /**
     * Maximum health value without Minecraft's cap (1,024), to be returned by the boss's {@code getAttributeValue}. The attribute itself
     * is untouched: no other creature changes.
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
