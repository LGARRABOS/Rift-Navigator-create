package fr.luc.therift.dimension.world;

import javax.annotation.Nullable;
import net.minecraft.util.Mth;

/**
 * Tres grandes iles des biomes a donjons (decision de Luc du 21 decembre 2026) : les iles ordinaires ont le sol de
 * l'ile de crash (herbe de faille) ; les recifs, la foret petrifiee, les champs de cristaux et l'abime sont chacun une
 * tres grande ile, de la
 * taille de l'ile de crash (environ 800 blocs). Une par case de {@link #CELL} blocs, centre decale au hasard (d'apres
 * la graine du monde, {@link RiftSeed}, depuis le 22 decembre 2026), contour irregulier. Biome tire au hasard pour chaque ile, sans ordre (choix de
 * Luc du 21 decembre 2026).
 */
public final class GiantIslands {
    public static final int CELL = 2048;
    /** Pas de tres grande ile a moins de cette distance du centre de l'ile de crash. */
    private static final int CRASH_CLEARANCE = 1300;

    /** Valeur de l'ile a la limite de son biome : il deborde un peu sur le vide autour (30 blocs environ). */
    public static final double BORDER = -0.08;

    public enum Kind { FOREST, CRYSTAL, ABYSS, REEFS }

    public record Island(int x, int z, double radius, Kind kind, long seed) {
        /** 1 au centre, 0 sur la cote, negatif dehors (-1 a deux rayons et plus). */
        public double value(double px, double pz) {
            return contour(px - x, pz - z, radius, phase(1), phase(2), phase(3), phase(4));
        }

        /** Blocs depuis la limite du biome, negatif dehors (jamais moins de -0,92 rayon). */
        public double depth(double px, double pz) {
            return (value(px, pz) - BORDER) * radius;
        }

        /** Phases 1 a 4 du contour. */
        public double phase(int salt) {
            return hash(seed, salt) * Math.PI * 2;
        }
    }

    private GiantIslands() {
    }

    /** Valeur a (dx, dz) du centre d'une ile ; le client s'en sert aussi, sans connaitre la graine ({@code GazeEyesPayload}). */
    public static double contour(double dx, double dz, double radius, double p1, double p2, double p3, double p4) {
        final double d = Math.sqrt(dx * dx + dz * dz);
        final double angle = Math.atan2(dz, dx);
        final double r = radius * (1.0 + 0.14 * Math.sin(3 * angle + p1) + 0.09 * Math.sin(5 * angle + p2)
                + 0.05 * Math.sin(9 * angle + p3) + 0.03 * Math.sin(17 * angle + p4));
        return Mth.clamp(1.0 - d / r, -1.0, 1.0);
    }

    private static double hash(long a, long salt) {
        long h = a * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * Debut de l'aventure (choix de Luc du 29 decembre 2026) : dans un monde neuf, l'ile geante la plus proche de l'aire est un recif et sa
     * plus proche voisine une foret petrifiee, au lieu d'un recif a 1 500 blocs en moyenne et parfois 6 000. Les autres restent au hasard.
     */
    private record Opening(int reefI, int reefJ, int forestI, int forestJ) {
    }

    private static volatile Opening opening;

    /** A appeler apres {@link RiftSeed#set}, avant la generation. {@code guided} : monde ne avec cette regle ({@link RiftOpening}). */
    static void open(boolean guided) {
        opening = null;
        if (!guided) {
            return;
        }
        final int[] reef = closest(RiftWorld.LANDING.getX(), RiftWorld.LANDING.getZ(), 0, 0, null);
        final Island first = inCell(reef[0], reef[1]);
        final int[] forest = closest(first.x(), first.z(), reef[0], reef[1], reef);
        opening = new Opening(reef[0], reef[1], forest[0], forest[1]);
    }

    /** Case, a deux au plus de (ci, cj), dont l'ile a le centre le plus proche de (x, z). */
    private static int[] closest(int x, int z, int ci, int cj, @Nullable int[] except) {
        int[] best = null;
        double least = Double.MAX_VALUE;
        for (int i = ci - 2; i <= ci + 2; i++) {
            for (int j = cj - 2; j <= cj + 2; j++) {
                final Island island = except != null && except[0] == i && except[1] == j ? null : inCell(i, j);
                final double d = island == null ? Double.MAX_VALUE : Math.hypot(island.x() - x, island.z() - z);
                if (d < least) {
                    least = d;
                    best = new int[] {i, j};
                }
            }
        }
        return best;
    }

    @Nullable
    private static Kind opening(int i, int j) {
        final Opening now = opening;
        return now == null ? null : i == now.reefI && j == now.reefJ ? Kind.REEFS : i == now.forestI && j == now.forestJ ? Kind.FOREST : null;
    }

    /** Ile de la case (i, j), ou null (case de l'ile de crash). */
    public static Island inCell(int i, int j) {
        final long seed = ((long) i << 32) ^ (j & 0xffffffffL) ^ 0x5EED_6A_1E5L ^ RiftSeed.value();
        final int x = i * CELL + 512 + (int) (hash(seed, 11) * (CELL - 1024));
        final int z = j * CELL + 512 + (int) (hash(seed, 12) * (CELL - 1024));
        final int cx = RiftWorld.LANDING.getX(), cz = RiftWorld.LANDING.getZ();
        final double dist = Math.sqrt((double) (x - cx) * (x - cx) + (double) (z - cz) * (z - cz));
        if (dist < CRASH_CLEARANCE) {
            return null;
        }
        final Kind drawn = opening(i, j);
        if (drawn != null) {
            return new Island(x, z, 360 + hash(seed, 13) * 80, drawn, seed);
        }
        // un quart de recifs ; les autres gardent le tirage d'avant l'ajout des recifs (memes iles qu'avant)
        final Kind kind = hash(seed, 17) < 0.25 ? Kind.REEFS : Kind.values()[(int) (hash(seed, 14) * 3)];
        return new Island(x, z, 360 + hash(seed, 13) * 80, kind, seed);
    }

    /** Ile la plus proche de (x, z) parmi les cases voisines (null s'il n'y en a pas). */
    public static Island nearest(int x, int z) {
        final int ci = Math.floorDiv(x, CELL), cj = Math.floorDiv(z, CELL);
        Island best = null;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                final Island island = inCell(i, j);
                if (island != null) {
                    final double v = island.value(x, z);
                    if (v > bestValue) {
                        bestValue = v;
                        best = island;
                    }
                }
            }
        }
        return best;
    }

    /** Valeur de la tres grande ile la plus proche en (x, z) : 1 au centre, 0 sur la cote, -1 loin. */
    public static double value(int x, int z) {
        final Island island = nearest(x, z);
        return island == null ? -1.0 : island.value(x, z);
    }
}
