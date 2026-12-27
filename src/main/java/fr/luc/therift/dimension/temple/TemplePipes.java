package fr.luc.therift.dimension.temple;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Conduits a tourner du temple : une arrivee, une ou plusieurs sorties, toutes a alimenter en meme temps. Meme repere que
 * {@code dungeon/PipeGrid} : bras 0 vers les sorties, 1 vers le haut, 2 et 3 a l'oppose.
 */
final class TemplePipes {
    private static final int[] DA = {1, 0, -1, 0}, DB = {0, 1, 0, -1};
    private static final int STRAIGHT = 0b0101, ELBOW = 0b0011, TEE = 0b0111;

    private TemplePipes() {
    }

    static int turn(int arms) {
        return (arms << 1 | arms >> 3) & 15;
    }

    /** Morceaux de depart : toujours une solution, aucune sortie deja alimentee. */
    static int[] make(int w, int h, int in, int[] outs, int least, RandomSource random) {
        for (int k = 0; ; k++) {
            final int[] arms = tree(w, h, in, outs, random);
            int used = 0, most = 0;
            for (int a : arms) {
                used += a == 0 ? 0 : 1;
                most = Math.max(most, Integer.bitCount(a));
            }
            if (most > 3 || used < least && k < 500) {
                continue;
            }
            for (int c = 0; c < arms.length; c++) {
                if (arms[c] == 0) {
                    final int dice = random.nextInt(10);
                    arms[c] = dice < 6 ? ELBOW : dice < 9 ? STRAIGHT : TEE;
                }
            }
            for (int t = 0; t < 40; t++) {
                for (int c = 0; c < arms.length; c++) {
                    for (int n = random.nextInt(4); n > 0; n--) {
                        arms[c] = turn(arms[c]);
                    }
                }
                final boolean[] lit = flow(w, h, in, arms);
                boolean none = true;
                for (int out : outs) {
                    none &= !reaches(w, out, arms, lit);
                }
                if (none) {
                    return arms;
                }
            }
        }
    }

    /** Arbre au hasard sur toute la grille, reduit aux branches qui menent a une sortie. */
    private static int[] tree(int w, int h, int in, int[] outs, RandomSource random) {
        final int[] from = new int[w * h];
        java.util.Arrays.fill(from, -1);
        final int root = in * w;
        from[root] = 2;
        final List<Integer> stack = new ArrayList<>(List.of(root));
        while (!stack.isEmpty()) {
            final int c = stack.getLast();
            final List<Integer> ways = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(ways, new java.util.Random(random.nextLong()));
            boolean moved = false;
            for (int d : ways) {
                final int a = c % w + DA[d], b = c / w + DB[d];
                if (a >= 0 && b >= 0 && a < w && b < h && from[b * w + a] < 0) {
                    from[b * w + a] = (d + 2) % 4;
                    stack.add(b * w + a);
                    moved = true;
                    break;
                }
            }
            if (!moved) {
                stack.removeLast();
            }
        }
        final int[] arms = new int[w * h];
        for (int out : outs) {
            int c = out * w + w - 1, arm = 0;
            while (true) {
                arms[c] |= 1 << arm | 1 << from[c];
                if (c == root) {
                    break;
                }
                final int d = from[c];
                arm = (d + 2) % 4;
                c += DA[d] + DB[d] * w;
            }
        }
        return arms;
    }

    static boolean[] flow(int w, int h, int in, int[] arms) {
        final boolean[] lit = new boolean[arms.length];
        final ArrayDeque<Integer> todo = new ArrayDeque<>();
        if ((arms[in * w] >> 2 & 1) != 0) {
            lit[in * w] = true;
            todo.add(in * w);
        }
        while (!todo.isEmpty()) {
            final int c = todo.poll();
            for (int d = 0; d < 4; d++) {
                final int a = c % w + DA[d], b = c / w + DB[d], n = b * w + a;
                if ((arms[c] >> d & 1) != 0 && a >= 0 && b >= 0 && a < w && b < h && !lit[n] && (arms[n] >> (d + 2) % 4 & 1) != 0) {
                    lit[n] = true;
                    todo.add(n);
                }
            }
        }
        return lit;
    }

    static boolean reaches(int w, int out, int[] arms, boolean[] lit) {
        final int last = out * w + w - 1;
        return lit[last] && (arms[last] & 1) != 0;
    }

    static BlockState pipe(BlockState conduit, int arms, Direction along) {
        final Direction[] to = {along, Direction.UP, along.getOpposite(), Direction.DOWN};
        for (int d = 0; d < 4; d++) {
            conduit = conduit.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(to[d]), (arms >> d & 1) != 0);
        }
        return conduit;
    }
}
