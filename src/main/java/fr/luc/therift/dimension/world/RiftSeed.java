package fr.luc.therift.dimension.world;

/**
 * Graine du monde pour la generation maison de The Rift (demande de Luc du 22 decembre 2026 : la place des iles geantes
 * et leur relief doivent dependre de la graine, comme le reste du monde). Notee au demarrage du serveur, avant la
 * creation des mondes ({@code ServerAboutToStartEvent}), et brassee pour servir de sel aux hachages de
 * {@link GiantIslands} et {@link GiantTerrain}. L'ile de crash reste au centre quelle que soit la graine.
 */
public final class RiftSeed {
    private static volatile long value;

    private RiftSeed() {
    }

    /** Graine brassee (0 avant le premier demarrage d'un serveur). */
    public static long value() {
        return value;
    }

    public static void set(long worldSeed) {
        long h = worldSeed * 0x9E3779B97F4A7C15L;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        value = h;
    }
}
