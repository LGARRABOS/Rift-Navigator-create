package team.useless.therift.dimension.reef;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Last passes over the plan: bases and capitals of the columns, then light (asked by the team, 29 December 2026). */
final class ReefFinish {
    /** Light wanted against the walls of a room: on the grid of lamps, then anywhere. */
    private static final int WANTED = 8, LEAST = 4;
    private static final int MIN = ReefPlan.MIN, SIZE = ReefPlan.SIZE, MIN_Y = ReefPlan.MIN_Y, SIZE_Y = ReefPlan.SIZE_Y;

    private ReefFinish() {
    }

    /** Every column of four blocks or more gets a base and a capital. */
    static void columns(ReefPlan plan, BlockState pillar, BlockState lamp, BlockState base, BlockState capital) {
        for (int x = MIN; x < MIN + SIZE; x++) {
            for (int z = MIN; z < MIN + SIZE; z++) {
                final double u = (x - z) / Math.sqrt(2), v = (x + z) / Math.sqrt(2) + ReefDungeon.R + 20;
                final int limit = Math.abs(u) < 22 && Math.abs(v) < 15 ? ReefDungeon.SURFACE + 9 : MIN_Y + SIZE_Y; // not the robe of the colossus
                int from = 0;
                for (int y = MIN_Y; y <= limit; y++) {
                    final short code = plan.code(x, y, z);
                    final boolean shaft = code > ReefPlan.LAKE && plan.state(code) == pillar, light = from > 0 && code > ReefPlan.LAKE && plan.state(code) == lamp;
                    if (shaft && from == 0) {
                        from = y;
                    } else if (!shaft && !light && from > 0) {
                        final int last = plan.state(plan.code(x, y - 1, z)) == lamp ? y - 2 : y - 1;
                        if (last - from >= 3) {
                            plan.set(x, from, z, base);
                            if (code != ReefPlan.LAKE) { // nothing above it but water: a broken column of the lake
                                plan.set(x, last, z, capital);
                            }
                        }
                        from = 0;
                    }
                }
            }
        }
    }

    private static final int CRUMB = 60;

    /** Pieces of roof or wall that the gaps have detached from their house: nothing carries them, they go. */
    static void loose(ReefPlan plan) {
        final Set<BlockPos> known = new java.util.HashSet<>();
        for (int x = MIN; x < MIN + SIZE; x++) {
            for (int z = MIN; z < MIN + SIZE; z++) {
                for (int y = Math.max(ReefDungeon.SURFACE, plan.ground(x, z)) + 2; plan.ground(x, z) > 0 && y < ReefDungeon.SURFACE + 50; y++) {
                    final BlockPos start = new BlockPos(x, y, z);
                    if (plan.code(start) <= ReefPlan.LAKE || known.contains(start)) {
                        continue;
                    }
                    final Set<BlockPos> piece = new java.util.LinkedHashSet<>(List.of(start));
                    final ArrayDeque<BlockPos> todo = new ArrayDeque<>(piece);
                    boolean loose = true;
                    while (loose && !todo.isEmpty()) {
                        final BlockPos at = todo.poll();
                        loose = piece.size() <= CRUMB && at.getY() > plan.ground(at.getX(), at.getZ()) + 1 && !plan.dynamic.contains(at)
                                && plan.state(plan.code(at)).getFluidState().isEmpty() && !plan.chests.containsKey(at);
                        for (BlockPos near : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                            if (known.contains(near)) {
                                loose = false;
                            } else if (plan.code(near) > ReefPlan.LAKE && !piece.contains(near)) {
                                piece.add(near.immutable());
                                todo.add(near.immutable());
                            }
                        }
                    }
                    if (loose) {
                        piece.forEach(p -> plan.set(p.getX(), p.getY(), p.getZ(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
                    } else {
                        known.addAll(piece);
                    }
                }
            }
        }
    }

    // --- Light ---

    private static int at(int x, int y, int z) {
        return ((x - MIN) * SIZE + z - MIN) * SIZE_Y + y - MIN_Y;
    }

    private static boolean isClear(ReefPlan plan, boolean[] opaque, int x, int y, int z) {
        return ReefPlan.inside(x, y, z) && !opaque[plan.code(x, y, z)];
    }

    /** Computes the light of the rooms as the game would, and puts lamps in the walls where it is dark. */
    static void light(ReefPlan plan, BlockState lamp, Set<BlockState> walls) {
        final boolean[] opaque = new boolean[Short.MAX_VALUE];
        final int[] glow = new int[plan.paletteSize()];
        for (short i = 0; i < plan.paletteSize(); i++) {
            opaque[i] = i == ReefPlan.NOTHING || i == ReefPlan.ROCK || i > ReefPlan.LAKE && plan.state(i).isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            glow[i] = i > ReefPlan.LAKE ? plan.state(i).getLightEmission() : 0;
        }
        final byte[] light = new byte[SIZE * SIZE * SIZE_Y];
        final ArrayDeque<int[]> todo = new ArrayDeque<>();
        final int top = ReefDungeon.SURFACE + 46;
        for (int x = MIN; x < MIN + SIZE; x++) {
            for (int z = MIN; z < MIN + SIZE; z++) {
                boolean sky = true;
                for (int y = MIN_Y + SIZE_Y - 1; y >= MIN_Y; y--) {
                    final short code = plan.code(x, y, z);
                    // above the ground, a cell the plan does not touch is empty
                    sky &= !opaque[code] || code == ReefPlan.NOTHING && y > ReefDungeon.SURFACE + 4;
                    if ((sky && y <= top || glow[code] > 0) && (glow[code] > 0 || !opaque[code])) {
                        light[at(x, y, z)] = (byte) (sky ? 15 : glow[code]);
                        if (!sky || edge(plan, opaque, x, y, z)) {
                            todo.add(new int[]{x, y, z});
                        }
                    }
                }
            }
        }
        spread(plan, opaque, light, todo);
        // first on a regular grid, from darkest to least dark; then, where the grid is not enough
        for (int level = 0; level < WANTED + LEAST; level++) {
            final boolean aligned = level < WANTED;
            final int dark = aligned ? level : level - WANTED;
            for (int y = MIN_Y + 1; y < ReefDungeon.SURFACE + 34; y++) {
                for (int x = MIN + 1; x < MIN + SIZE - 1; x++) {
                    for (int z = MIN + 1; z < MIN + SIZE - 1; z++) {
                        if (light[at(x, y, z)] > dark || !isRoom(plan, opaque, x, y, z) || Math.hypot(x - ReefDungeon.AX, z - ReefDungeon.AZ) < ReefDungeon.AR + 3) {
                            continue;
                        }
                        for (Direction d : FACES) {
                            if (aligned && !isAligned(d, x, y, z) || d == Direction.DOWN && isStairs(x, z, y)) {
                                continue;
                            }
                            final int a = x + d.getStepX(), b = y + d.getStepY(), c = z + d.getStepZ();
                            final short code = plan.code(a, b, c);
                            if (isStairs(a, c, b) && b < ReefDungeon.stairs(a + c) + 2) {
                                continue; // face of a step
                            }
                            if (code > ReefPlan.LAKE && walls.contains(plan.state(code)) && !plan.dynamic.contains(new BlockPos(a, b, c))) {
                                plan.set(a, b, c, lamp);
                                light[at(x, y, z)] = 14;
                                todo.add(new int[]{x, y, z});
                                spread(plan, opaque, light, todo);
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private static final Direction[] FACES = {Direction.UP, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH, Direction.DOWN};

    /** Staircase of the first arena: no lamp in the steps. */
    private static boolean isStairs(int x, int z, int y) {
        return x + z > 78 && x + z < 120 && Math.abs(x - z) < 14 && y < ReefDungeon.FLOOR + 3;
    }

    private static boolean isAligned(Direction d, int x, int y, int z) {
        final int i = Math.floorMod(x, 6), j = Math.floorMod(z, 6);
        return switch (d.getAxis()) {
            case Y -> i == 0 && j == 0;
            case X -> Math.floorMod(y, 7) == 4 && j == 3;
            case Z -> Math.floorMod(y, 7) == 4 && i == 3;
        };
    }

    private static boolean isRoom(ReefPlan plan, boolean[] opaque, int x, int y, int z) {
        final short code = plan.code(x, y, z);
        return code > ReefPlan.LAKE && !opaque[code] && plan.state(code).getFluidState().isEmpty() || code == ReefPlan.AIR;
    }

    private static boolean edge(ReefPlan plan, boolean[] opaque, int x, int y, int z) {
        return isClear(plan, opaque, x + 1, y, z) || isClear(plan, opaque, x - 1, y, z) || isClear(plan, opaque, x, y, z + 1) || isClear(plan, opaque, x, y, z - 1);
    }

    private static void spread(ReefPlan plan, boolean[] opaque, byte[] light, ArrayDeque<int[]> todo) {
        while (!todo.isEmpty()) {
            final int[] p = todo.poll();
            final int next = light[at(p[0], p[1], p[2])] - 1;
            if (next <= 0) {
                continue;
            }
            for (Direction d : Direction.values()) {
                final int x = p[0] + d.getStepX(), y = p[1] + d.getStepY(), z = p[2] + d.getStepZ();
                if (isClear(plan, opaque, x, y, z) && light[at(x, y, z)] < next) {
                    light[at(x, y, z)] = (byte) next;
                    todo.add(new int[]{x, y, z});
                }
            }
        }
    }
}
