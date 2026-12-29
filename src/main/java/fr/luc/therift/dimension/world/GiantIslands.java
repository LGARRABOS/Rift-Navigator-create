package fr.luc.therift.dimension.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Tres grandes iles des biomes a donjons (decision de Luc du 21 decembre 2026) : les iles ordinaires ont le sol de
 * l'ile de crash (herbe de faille) ; les recifs, la foret petrifiee, les champs de cristaux et l'abime sont chacun une
 * tres grande ile, de la
 * taille de l'ile de crash (environ 800 blocs). Une par case de {@link #CELL} blocs, contour irregulier. Place tiree de la graine du monde
 * ({@link RiftSeed}) : dans les mondes nes depuis le 29 decembre 2026, le quadrillage des cases est decale au hasard et l'ile peut etre partout
 * dans la sienne, a {@link #APART} blocs au moins des autres (avant, toujours vers le milieu d'une case fixe : tous les mondes se ressemblaient,
 * voir {@link RiftOpening}). Une case se trouve par {@link #cellX} et {@link #cellZ}, jamais en divisant par {@link #CELL}. Biome tire au hasard pour chaque ile, sans ordre (choix de
 * Luc du 21 decembre 2026).
 */
public final class GiantIslands {
    public static final int CELL = 2048;
    /** Pas de tres grande ile a moins de cette distance du centre de l'ile de crash. */
    private static final int CRASH_CLEARANCE = 1300;

    /** Ecart voulu entre les centres de deux iles, et ecart sous lequel la case reste vide. */
    private static final int APART = 1500, LEAST = 1250;
    /** Places essayees par case. */
    private static final int TRIES = 40;

    /** Valeur de l'ile a la limite de son biome : il deborde un peu sur le vide autour (30 blocs environ). */
    public static final double BORDER = -0.08;

    public enum Kind { FOREST, CRYSTAL, ABYSS, REEFS }

    /**
     * Contour d'une ile : cinq vagues (amplitude, phase) de 2, 3, 5, 9 et 17 bosses autour du rayon. La premiere l'allonge. La somme des
     * amplitudes ne depasse jamais {@link #ROUGH} : les donjons ont toujours leur place.
     */
    public record Shape(double a2, double p2, double a3, double p3, double a5, double p5, double a9, double p9, double a17, double p17) {
        double at(double angle) {
            return 1.0 + a2 * Math.sin(2 * angle + p2) + a3 * Math.sin(3 * angle + p3) + a5 * Math.sin(5 * angle + p5)
                    + a9 * Math.sin(9 * angle + p9) + a17 * Math.sin(17 * angle + p17);
        }
    }

    private static final double ROUGH = 0.31;

    public record Island(int x, int z, double radius, Kind kind, long seed, Shape shape) {
        /** 1 au centre, 0 sur la cote, negatif dehors (-1 a deux rayons et plus). */
        public double value(double px, double pz) {
            return contour(px - x, pz - z, radius, shape);
        }

        /** Blocs depuis la limite du biome, negatif dehors (jamais moins de -0,92 rayon). */
        public double depth(double px, double pz) {
            return (value(px, pz) - BORDER) * radius;
        }

        /** Angle au hasard, propre a l'ile (1 a 5 : contour). */
        public double phase(int salt) {
            return hash(seed, salt) * Math.PI * 2;
        }
    }

    private GiantIslands() {
    }

    /** Valeur a (dx, dz) du centre d'une ile ; le client s'en sert aussi, sans connaitre la graine ({@code GazeEyesPayload}). */
    public static double contour(double dx, double dz, double radius, Shape shape) {
        final double d = Math.sqrt(dx * dx + dz * dz);
        final double r = radius * shape.at(Math.atan2(dz, dx));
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

    /**
     * Place des iles d'un monde : quadrillage decale de (dx, dz), ou {@code free} faux pour un monde d'avant le 29 decembre 2026. Les iles
     * calculees sont gardees : une case depend de ses voisines.
     */
    private record Layout(boolean free, int dx, int dz, @Nullable Opening opening, Map<Long, Optional<Island>> cells) {
        Layout(boolean free, int dx, int dz, @Nullable Opening opening) {
            this(free, dx, dz, opening, new ConcurrentHashMap<>());
        }
    }

    private static volatile Layout layout = new Layout(false, 0, 0, null);

    /**
     * A appeler apres {@link RiftSeed#set}, avant la generation. {@code free} : iles sans quadrillage visible ; {@code guided} : premieres
     * iles choisies. L'un et l'autre selon la naissance du monde ({@link RiftOpening}).
     */
    static void open(boolean free, boolean guided) {
        final int dx = free ? (int) (hash(RiftSeed.value(), 21) * CELL / 16) * 16 : 0, dz = free ? (int) (hash(RiftSeed.value(), 22) * CELL / 16) * 16 : 0;
        layout = new Layout(free, dx, dz, null);
        if (!guided) {
            return;
        }
        final int lx = RiftWorld.LANDING.getX(), lz = RiftWorld.LANDING.getZ();
        final int[] reef = closest(lx, lz, cellX(lx), cellZ(lz), null);
        final Island first = inCell(reef[0], reef[1]);
        final int[] forest = closest(first.x(), first.z(), reef[0], reef[1], reef);
        layout = new Layout(free, dx, dz, new Opening(reef[0], reef[1], forest[0], forest[1]));
    }

    /** Vrai dans un monde ne avec les iles placees librement ; {@link WorldCharacter} ne change rien dans les autres. */
    static boolean isFree() {
        return layout.free;
    }

    /** Case qui contient x. */
    public static int cellX(int x) {
        return Math.floorDiv(x - layout.dx, CELL);
    }

    /** Case qui contient z. */
    public static int cellZ(int z) {
        return Math.floorDiv(z - layout.dz, CELL);
    }

    /** Premier bloc de la case. */
    public static BlockPos corner(int i, int j) {
        return new BlockPos(i * CELL + layout.dx, 0, j * CELL + layout.dz);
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

    /** Ile de la case (i, j), ou null (case de l'ile de crash, ou sans place assez loin des autres). */
    @Nullable
    public static Island inCell(int i, int j) {
        return inCell(layout, i, j);
    }

    @Nullable
    private static Island inCell(Layout now, int i, int j) {
        final long key = ((long) i << 32) | (j & 0xffffffffL);
        Optional<Island> known = now.cells.get(key);
        if (known == null) {
            // pas de computeIfAbsent : une case en calcule d'autres
            known = Optional.ofNullable(make(now, i, j));
            now.cells.put(key, known);
        }
        return known.orElse(null);
    }

    @Nullable
    private static Island make(Layout now, int i, int j) {
        final long seed = ((long) i << 32) ^ (j & 0xffffffffL) ^ 0x5EED_6A_1E5L ^ RiftSeed.value();
        final int[] at = now.free ? place(now, i, j, seed) : new int[] {i * CELL + 512 + (int) (hash(seed, 11) * (CELL - 1024)),
                j * CELL + 512 + (int) (hash(seed, 12) * (CELL - 1024))};
        if (at == null || fromCrash(at[0], at[1]) < CRASH_CLEARANCE) {
            return null;
        }
        final Opening o = now.opening;
        // un quart de recifs ; les autres gardent le tirage d'avant l'ajout des recifs (memes iles qu'avant)
        final Kind kind = o != null && i == o.reefI && j == o.reefJ ? Kind.REEFS : o != null && i == o.forestI && j == o.forestJ ? Kind.FOREST
                : hash(seed, 17) < 0.25 ? Kind.REEFS : Kind.values()[(int) (hash(seed, 14) * 3)];
        // avant : toutes de la meme taille a peu pres et de la meme decoupe
        return new Island(at[0], at[1], now.free ? 365 + 135 * Math.pow(hash(seed, 13), 1.4) : 360 + hash(seed, 13) * 80, kind, seed,
                now.free ? shape(seed) : new Shape(0, 0, 0.14, turn(seed, 1), 0.09, turn(seed, 2), 0.05, turn(seed, 3), 0.03, turn(seed, 4)));
    }

    private static double turn(long seed, int salt) {
        return hash(seed, salt) * Math.PI * 2;
    }

    /** Decoupe au hasard : ronde, allongee, a trois pointes, en etoile ou dechiquetee, selon la vague qui domine. */
    private static Shape shape(long seed) {
        final double[] most = {0.31, 0.24, 0.15, 0.07, 0.03}, a = new double[5];
        double sum = 0;
        for (int k = 0; k < 5; k++) {
            a[k] = most[k] * (0.05 + 0.95 * Math.pow(hash(seed, 31 + k), 1.5));
            sum += a[k];
        }
        final double keep = (0.18 + (ROUGH - 0.18) * hash(seed, 36)) / sum;
        return new Shape(a[0] * keep, turn(seed, 5), a[1] * keep, turn(seed, 1), a[2] * keep, turn(seed, 2), a[3] * keep, turn(seed, 3), a[4] * keep, turn(seed, 4));
    }

    private static double fromCrash(int x, int z) {
        return Math.hypot(x - RiftWorld.LANDING.getX(), z - RiftWorld.LANDING.getZ());
    }

    /**
     * Place au hasard dans toute la case, loin des iles deja placees autour. Les cases ont quatre rangs selon leur parite et chacune ne regarde
     * que les rangs d'avant : le resultat ne depend pas de l'ordre d'exploration. La premiere place a {@link #APART} blocs des autres, sinon la
     * plus ecartee, sinon rien.
     */
    @Nullable
    private static int[] place(Layout now, int i, int j, long seed) {
        final int rank = rank(i, j);
        final List<Island> around = new ArrayList<>();
        for (int a = i - 1; a <= i + 1; a++) {
            for (int b = j - 1; b <= j + 1; b++) {
                final Island other = rank(a, b) < rank ? inCell(now, a, b) : null;
                if (other != null) {
                    around.add(other);
                }
            }
        }
        int[] best = null;
        double widest = LEAST;
        for (int n = 0; n < TRIES && widest < APART; n++) {
            final int x = i * CELL + now.dx + (int) (hash(seed, 100 + 2 * n) * CELL), z = j * CELL + now.dz + (int) (hash(seed, 101 + 2 * n) * CELL);
            if (fromCrash(x, z) < CRASH_CLEARANCE) {
                continue;
            }
            double gap = APART;
            for (Island other : around) {
                gap = Math.min(gap, Math.hypot(x - other.x(), z - other.z()));
            }
            if (gap >= widest) {
                widest = gap;
                best = new int[] {x, z};
            }
        }
        return best;
    }

    private static int rank(int i, int j) {
        return (i & 1) + 2 * (j & 1);
    }

    /** Ile la plus proche de (x, z) parmi les cases voisines (null s'il n'y en a pas). */
    public static Island nearest(int x, int z) {
        final int ci = cellX(x), cj = cellZ(z);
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
