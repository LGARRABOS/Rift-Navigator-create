package fr.luc.therift.dimension.client;

/** Detecte le swing Minecraft, puis laisse jouer toute la duree du clip Blockbench. */
final class AttackClipClock {
    private float lastAge = Float.NEGATIVE_INFINITY;
    private float previousSwing;
    private float started = Float.NEGATIVE_INFINITY;

    float update(float age, float swing, float durationTicks) {
        if (age < lastAge) {
            previousSwing = 0;
            started = Float.NEGATIVE_INFINITY;
        }
        if (swing > 0 && (previousSwing <= 0 || swing < previousSwing - 0.0001f)) {
            started = age;
        }
        previousSwing = swing;
        lastAge = age;
        final float elapsed = age - started;
        return elapsed >= 0 && elapsed < durationTicks ? elapsed : -1;
    }
}
