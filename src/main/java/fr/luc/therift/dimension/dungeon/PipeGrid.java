package fr.luc.therift.dimension.dungeon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Grille de conduits a tourner (demande de Luc du 26 decembre 2026 : l'ancien trace, presque droit, se resolvait sans reflechir). Toutes
 * les cases sont des morceaux qui tournent ; un seul chemin tortueux relie l'entree a la sortie, les autres morceaux trompent.
 * N'importe quel trajet qui relie les deux convient, mais aucun n'est plus court que {@code least} cases.
 * Repere : a vers la sortie, b de cote ; bras 0 = +a, 1 = +b, 2 = -a, 3 = -b.
 */
final class PipeGrid {
    private static final int STRAIGHT = 0b0101, ELBOW = 0b0011, TEE = 0b0111;
    private static final int[] DA = {1, 0, -1, 0}, DB = {0, 1, 0, -1};

    final int width, height;
    private final int in, out;
    /** Bras de chaque case, tels que poses au depart. */
    final int[] start;
    /** Un chemin possible, dans l'ordre, et les bras qu'il demande : pour les etincelles d'aide. */
    private final int[] path, need;

    private PipeGrid(int width, int height, int in, int out, int[] start, int[] path, int[] need) {
        this.width = width;
        this.height = height;
        this.in = in;
        this.out = out;
        this.start = start;
        this.path = path;
        this.need = need;
    }

    static PipeGrid make(int width, int height, int in, int out, int least, RandomSource random) {
        PipeGrid best = null;
        int most = 0;
        for (int k = 0; k < 400 && most < least; k++) {
            final List<Integer> way = new ArrayList<>();
            if (!walk(width, height, in * width, out * width + width - 1, least, random, new boolean[width * height], way, new int[]{400})) {
                continue;
            }
            final int[] kinds = new int[width * height], need = new int[width * height];
            for (int c = 0; c < kinds.length; c++) {
                final int dice = random.nextInt(100);
                kinds[c] = dice < 62 ? ELBOW : dice < 88 ? STRAIGHT : TEE;
            }
            for (int i = 0; i < way.size(); i++) {
                final int c = way.get(i);
                need[c] = 1 << (i == 0 ? 2 : toward(width, c, way.get(i - 1))) | 1 << (i == way.size() - 1 ? 0 : toward(width, c, way.get(i + 1)));
                kinds[c] = random.nextInt(10) == 0 ? TEE : need[c] == STRAIGHT || need[c] == turn(STRAIGHT) ? STRAIGHT : ELBOW;
            }
            final int length = shortest(width, height, in, out, kinds);
            if (length <= most) {
                continue;
            }
            final PipeGrid grid = new PipeGrid(width, height, in, out, kinds, way.stream().mapToInt(c -> c).toArray(), need);
            // le courant ne passe presque pas au depart
            for (int tries = 0; tries < 60; tries++) {
                for (int c = 0; c < kinds.length; c++) {
                    for (int n = random.nextInt(4); n > 0; n--) {
                        kinds[c] = turn(kinds[c]);
                    }
                }
                int lit = 0;
                for (boolean on : grid.flow(kinds)) {
                    lit += on ? 1 : 0;
                }
                if (lit <= 1) {
                    best = grid;
                    most = length;
                    break;
                }
            }
        }
        return best;
    }

    private static int toward(int width, int from, int to) {
        return to == from + 1 ? 0 : to == from + width ? 1 : to == from - 1 ? 2 : 3;
    }

    static int turn(int arms) {
        return (arms << 1 | arms >> 3) & 15;
    }

    /** Chemin au hasard, sans repasser, d'au moins {@code least} cases. */
    private static boolean walk(int width, int height, int at, int to, int least, RandomSource random, boolean[] seen, List<Integer> way, int[] budget) {
        if (seen[at] || --budget[0] < 0) {
            return false;
        }
        seen[at] = true;
        way.add(at);
        if (at == to && way.size() >= least) {
            return true;
        }
        final int first = random.nextInt(4), spin = random.nextBoolean() ? 1 : 3;
        for (int k = 0; k < 4 && at != to; k++) {
            final int d = (first + k * spin) % 4, a = at % width + DA[d], b = at / width + DB[d];
            if (a >= 0 && b >= 0 && a < width && b < height && walk(width, height, b * width + a, to, least, random, seen, way, budget)) {
                return true;
            }
        }
        seen[at] = false;
        way.removeLast();
        return false;
    }

    /** Longueur du trajet le plus court que permettent ces morceaux, une fois bien tournes. */
    private static int shortest(int width, int height, int in, int out, int[] kinds) {
        final int[] far = new int[kinds.length * 4];
        final ArrayDeque<Integer> todo = new ArrayDeque<>(List.of(in * width * 4 + 2));
        far[in * width * 4 + 2] = 1;
        while (!todo.isEmpty()) {
            final int state = todo.poll(), c = state / 4, from = state % 4;
            for (int d = 0; d < 4; d++) {
                final boolean across = d == (from + 2) % 4;
                if (d == from || kinds[c] == STRAIGHT && !across || kinds[c] == ELBOW && across) {
                    continue;
                }
                final int a = c % width + DA[d], b = c / width + DB[d];
                if (a == width && b == out) {
                    return far[state];
                }
                if (a < 0 || b < 0 || a >= width || b >= height) {
                    continue;
                }
                final int next = (b * width + a) * 4 + (d + 2) % 4;
                if (far[next] == 0) {
                    far[next] = far[state] + 1;
                    todo.add(next);
                }
            }
        }
        return 0;
    }

    /** Cases ou le courant arrive depuis l'entree. */
    boolean[] flow(int[] arms) {
        final boolean[] lit = new boolean[arms.length];
        final ArrayDeque<Integer> todo = new ArrayDeque<>();
        if ((arms[in * width] >> 2 & 1) != 0) {
            lit[in * width] = true;
            todo.add(in * width);
        }
        while (!todo.isEmpty()) {
            final int c = todo.poll();
            for (int d = 0; d < 4; d++) {
                final int a = c % width + DA[d], b = c / width + DB[d], n = b * width + a;
                if ((arms[c] >> d & 1) != 0 && a >= 0 && b >= 0 && a < width && b < height && !lit[n] && (arms[n] >> (d + 2) % 4 & 1) != 0) {
                    lit[n] = true;
                    todo.add(n);
                }
            }
        }
        return lit;
    }

    boolean solved(int[] arms) {
        final int last = out * width + width - 1;
        return (arms[last] & 1) != 0 && flow(arms)[last];
    }

    /** Prochain morceau a tourner sur le chemin prevu, ou -1. */
    int next(int[] arms) {
        return Arrays.stream(path).filter(c -> (arms[c] & need[c]) != need[c]).findFirst().orElse(-1);
    }

    int length() {
        return path.length;
    }

    /** Conduit aux bras voulus ; {@code along} : direction du monde de +a, {@code across} : celle de +b. */
    static BlockState pipe(BlockState conduit, int arms, Direction along, Direction across) {
        final Direction[] to = {along, across, along.getOpposite(), across.getOpposite()};
        for (int d = 0; d < 4; d++) {
            conduit = conduit.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(to[d]), (arms >> d & 1) != 0);
        }
        return conduit;
    }
}
