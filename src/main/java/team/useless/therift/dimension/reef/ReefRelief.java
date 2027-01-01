package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.BiomeContent;
import team.useless.therift.dimension.world.GiantTerrain;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Joins between the reef dungeon and its island (the team's feedback of 28 December 2026: "many embedding problems"). The relief of the site
 * is given only once, by {@link #land}, to the island as to the plan: no seam possible. The rock carrying the buried rooms ({@link
 * #rock}) follows their outline in a slope, instead of a shell stuck to the walls that stuck out of the island as boxes.
 */
final class ReefRelief {
    private static final int SURFACE = ReefDungeon.SURFACE, SIZE = ReefPlan.SIZE, MIN = ReefPlan.MIN;
    private static final double SQRT2 = Math.sqrt(2);
    /** Hanging gardens: their bounds, and the back where the hill rises. */
    static final int GX0 = 45, GX1 = 99, GZ0 = -77, GZ1 = -36, TX0 = 62, TX1 = 82, TZ0 = -101;
    private static final double FAR = 1e6;

    private ReefRelief() {
    }

    private static double noise(double x, double z, double scale, int salt) {
        return 0.5 + 0.5 * GiantTerrain.noise(x, z, scale, 5000 + salt);
    }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Distance to a rectangle, 0 inside. */
    private static double outside(double x, double z, double x0, double x1, double z0, double z1) {
        return Math.hypot(Math.max(0, Math.max(x0 - x, x - x1)), Math.max(0, Math.max(z0 - z, z - z1)));
    }

    /** Distance to the temple of the spring, behind the highest terrace. */
    private static double source(double x, double z) {
        return outside(x, z, TX0, TX1, TZ0, GZ0);
    }

    static double gardens(double x, double z) {
        return Math.min(outside(x, z, GX0, GX1, GZ0, GZ1), source(x, z));
    }

    /** Distance to the village: the whole west and south-west of the shore. */
    static double city(double x, double z) {
        return Math.max(Math.max(0, Math.hypot(x, z) - 126), Math.min(outside(x, z, -101, -46, -42, 70), outside(x, z, -101, 2, 50, 128)));
    }

    /** Distance to what the dungeon redoes beyond its disc: gardens, village, and everything the rampart surrounds. */
    static double beyond(ReefSite site, double x, double z) {
        return Math.min(Math.min(gardens(x, z) - 6, city(x, z) - 2), ReefWall.of(site).at(x, z) - 8);
    }

    /** Distance to the nearest monument: gardens, base of the colossus, high town. */
    static double monuments(double x, double z) {
        final double u = (x - z) / SQRT2, v = (x + z) / SQRT2;
        return Math.min(gardens(x, z), Math.min(outside(u, v, -23, 23, -80, -50), city(x, z)));
    }

    /** Height of the ground at local (x, z), from that of the island without the dungeon. */
    static double land(int x, int z, double natural) {
        final double d = Math.hypot(x - ReefSite.MIDDLE, z - ReefSite.MIDDLE);
        if (d > 230) {
            return natural;
        }
        // irregular edges: at equal distance from a square monument, the steps in the ground drew its outline (the team, 29
        // December 2026)
        final double lake = Math.hypot(x, z), straight = monuments(x, z), near = straight + 12 * (noise(x, z, 13, 101) - 0.5) * Math.min(1, straight / 8);
        final double pool = Math.hypot(x - ReefDungeon.GARDEN, z - GZ1), k = Math.min(smooth((d - 94) / 22), smooth((near - 3) / 26));
        double flat = SURFACE + 0.5;
        if (lake > ReefDungeon.R + 16 && near > 0) {
            flat += Math.max(0, (noise(x, z, 24, 8) - 0.4) * 10 * Math.min(1, (lake - ReefDungeon.R - 16) / 24)) * smooth((near - 5) / 20) * smooth((pool - 14) / 16);
        }
        // the town is not on a slab; the mound fades before its limits and before the lake promenade, otherwise it ended in a straight step
        flat += 2.2 * (noise(x, z, 15, 96) - 0.45) * smooth(1 - city(x, z) / 16) * smooth((lake - ReefDungeon.R - 9) / 14);
        double top = flat + (natural - flat) * k;
        // the hill rises against the back and sides of the gardens, and half buries the temple of the spring
        if (gardens(x, z) > 0) {
            final double g = outside(x, z, GX0, GX1, GZ0, GZ1), t = source(x, z), wave = noise(x, z, 17, 81), fine = noise(x, z, 6, 82);
            final double shore = 1 - smooth((lake - ReefDungeon.R - 9) / 26), slope = 0.75 + 0.6 * wave + 2.6 * shore;
            final double step = Mth.clamp((-36 - z) / 6.0, 0, 6), side = SURFACE + step * 5 - 1.5 - 14 * shore - g * slope * smooth(0.35 + g / 14);
            final double back = SURFACE + 36 - t * (0.7 + 0.5 * wave) * smooth(0.3 + t / 12) - 5 * shore;
            double high = Math.max(side, back) + 6 * (fine - 0.5) + 7 * (noise(x, z, 22, 99) - 0.5) * smooth(Math.min(g, t) / 9);
            // never higher than the neighbouring terrace: the earth came into the gardens; and nothing against the first
            // two, on the lake side
            high = Math.min(high, SURFACE + Mth.clamp((-41 - z) / 6.0, 0, 6) * 5 - 0.6 + Math.min(g, z < GZ0 ? t + 5 : g) * 1.3);
            // the foot spreads out instead of ending in a ridge
            final double hill = high > top + 6 ? high : high < top - 6 ? top : top + Mth.square(high - top + 6) / 24;
            top += (hill - top) * smooth((GZ1 + 1 - z) / 8); // nothing in front of the first terrace, on the lake side
        }
        return top;
    }

    /** Cell of the plan that carries or contains a buried room. */
    private static boolean built(ReefPlan plan, int x, int y, int z) {
        final short c = plan.code(x, y, z);
        return c != ReefPlan.NOTHING && c != ReefPlan.ROCK && !(c == ReefPlan.AIR && plan.isOutside(x, z));
    }

    /**
     * Rock under and around the buried rooms. Two sheets: {@code low} goes down in a cone under the lowest built cell, {@code high} drops
     * in tiers from the highest. Between the two, everything empty is filled.
     */
    static void rock(ReefPlan plan, long seed) {
        final double[] low = new double[SIZE * SIZE], high = new double[SIZE * SIZE];
        java.util.Arrays.fill(low, FAR);
        java.util.Arrays.fill(high, -FAR);
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                final int x = MIN + i, z = MIN + j;
                if (hangs(x, z)) {
                    continue;
                }
                final int ground = plan.ground(x, z), cap = ground == 0 ? SURFACE - 6 : Math.min(SURFACE - 6, ground - 5); // the ground is not a room
                for (int y = ReefPlan.MIN_Y; y < cap; y++) {
                    if (built(plan, x, y, z)) {
                        low[i * SIZE + j] = y - 4 - 3 * noise(x, z, 7, 83);
                        break;
                    }
                }
                for (int y = cap - 1; low[i * SIZE + j] < FAR && y >= ReefPlan.MIN_Y; y--) {
                    if (built(plan, x, y, z)) {
                        high[i * SIZE + j] = y + 3 + 2 * noise(x, z, 7, 84);
                        break;
                    }
                }
            }
        }
        spread(low, 1, 1.2, 85);
        spread(high, -1, 2.1, 86);
        final BlockState moss = BiomeContent.GOLDEN_MOSS_BLOCK.get().defaultBlockState(), damp = BiomeContent.MOSSY_RIFTSTONE.get().defaultBlockState();
        final int[] tops = new int[SIZE * SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                final int x = MIN + i, z = MIN + j, k = i * SIZE + j;
                // tiers: the height jumps by uneven levels; nothing reaches towards the arena
                final double tall = 5 + 3 * noise(x, z, 21, 87), near = Math.hypot(x - ReefDungeon.AX, z - ReefDungeon.AZ) - ReefDungeon.AR;
                final double q = (high[k] - 3 * Math.max(0, 19 - near) * (plan.isOutside(x, z) ? 1 : 0)) / tall, part = q - Math.floor(q);
                tops[k] = high[k] <= -FAR / 2 ? -9 : Math.min(SURFACE - 4, (int) Math.floor((Math.floor(q) + Math.min(1, part * 1.7)) * tall));
            }
        }
        for (int i = 1; i < SIZE - 1; i++) {
            for (int j = 1; j < SIZE - 1; j++) {
                final int x = MIN + i, z = MIN + j, k = i * SIZE + j;
                final double arena = Math.hypot(x - ReefDungeon.AX, z - ReefDungeon.AZ);
                final double u = (x + z) / SQRT2, w = Math.abs(x - z) / SQRT2;
                if (arena < ReefDungeon.AR + 9 || u > 66 && w < 9) {
                    continue;
                }
                final boolean stairs = u > 60 && w < 7.2; // arena corridor: the rock surrounds it without ever blocking it
                final int top = tops[k];
                final int steep = Math.max(Math.abs(tops[k + 1] - tops[k - 1]), Math.abs(tops[k + SIZE] - tops[k - SIZE]));
                final int bottom = Math.max(ReefPlan.MIN_Y, (int) Math.round(low[k] - 6 * Math.max(0, noise(x, z, 4, 88) - 0.55)));
                if (top < bottom + (plan.isOutside(x, z) ? 6 : 1)) {
                    continue;
                }
                final boolean open = plan.isOutside(x, z);
                for (int y = bottom; y <= top; y++) {
                    if (stairs && plan.code(x, y, z) == ReefPlan.AIR && y > ReefDungeon.AY && y < ReefDungeon.FLOOR + 18) {
                        continue;
                    }
                    if (open && plan.code(x, y, z) == ReefPlan.AIR) {
                        plan.put(x, y, z, ReefPlan.NOTHING);
                    }
                    if (y == top && open && steep < 4 && noise(x, z, 5, 89) > 0.3) {
                        plan.soft(x, y, z, moss);
                    } else if (y < bottom + 3) {
                        plan.soft(x, y, z, damp);
                    } else {
                        plan.rock(x, y, z);
                    }
                }
                if (open && GiantTerrain.hash(x, z, seed) < 0.09) {
                    final int length = 2 + (int) (GiantTerrain.hash(z, x, seed) * 6);
                    for (int y = bottom - 1; y >= Math.max(ReefPlan.MIN_Y, bottom - length); y--) {
                        plan.soft(x, y, z, (y == Math.max(ReefPlan.MIN_Y, bottom - length) ? BiomeContent.HANGING_ROOTS : BiomeContent.HANGING_ROOTS_PLANT).get().defaultBlockState());
                    }
                }
            }
        }
    }

    /** The arena, its gallery and the fountain room hang in the void: they have their own underside. */
    static boolean hangs(int x, int z) {
        final double u = (x + z) / SQRT2, w = Math.abs(x - z) / SQRT2;
        return Math.hypot(x - ReefDungeon.AX, z - ReefDungeon.AZ) < ReefDungeon.AR + 9 || u > 63 && w < 10 || u > 117 && w < 14;
    }

    /** Spreads a sheet: {@code sign} 1 rises moving away, -1 goes down; irregular slope. */
    private static void spread(double[] field, int sign, double slope, int salt) {
        final double[] cost = new double[field.length];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                cost[i * SIZE + j] = slope * (0.55 + 1.1 * noise(i, j, 13, salt) + 0.5 * noise(i, j, 4, salt + 20));
            }
        }
        for (int pass = 0; pass < 4; pass++) {
            final boolean back = pass % 2 == 1;
            for (int a = 1; a < SIZE - 1; a++) {
                for (int b = 1; b < SIZE - 1; b++) {
                    final int i = back ? SIZE - 1 - a : a, j = back ? SIZE - 1 - b : b, at = i * SIZE + j, s = back ? -1 : 1;
                    double best = sign * field[at];
                    best = Math.min(best, sign * field[at - s * SIZE] + cost[at]);
                    best = Math.min(best, sign * field[at - s] + cost[at]);
                    best = Math.min(best, sign * field[at - s * SIZE - s] + cost[at] * SQRT2);
                    best = Math.min(best, sign * field[at - s * SIZE + s] + cost[at] * SQRT2);
                    field[at] = sign * best;
                }
            }
        }
    }
}
