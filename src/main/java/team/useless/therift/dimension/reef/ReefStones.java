package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.SoundContent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Canal room (principle chosen by the team, 31 December 2026: the old puzzle was solved by turning the valves at random): three mouths feed three
 * waterfalls; a statue pushed into a mouth stops its own. One pushes, never pulls; the bell puts everything back. Since 1 January 2027 (the team: "too
 * easy"), a pushed statue slides until something stops it, and running into it is enough.
 */
final class ReefStones {
    /**
     * Checkerboard of two-block cells: column {@code #}, canal {@code ~} only the player crosses, mouth {@code x}, statue {@code O}. At least 19 slides, 6
     * before the first mouth is shut, and no slide can spoil the rest: whatever one does, it can still be finished without the bell
     * ({@code tools/dungeon_tests/reef_statues.cpp} found it and checked all the states).
     */
    static final String[] BOARD = {
            "##x##x##x##",
            "~~.~~.~~.~~",
            "~..#~.~..~~",
            "...O~.~....",
            "..~~..#~#O.",
            "~~.....O.~#",
            ".....#.~#.~",
            "...~~...~.~"};
    static final int WIDE = 11, DEEP = BOARD.length;
    static final int[] FIRST = first();
    private static final int[] MOUTHS = {2, 5, 8};
    private static final String MOVE = "stones";
    /** Slide: ticks to start, then per cell. Time during which a run still counts, and between two attempts of a runner. */
    private static final int START = 5, PER_CELL = 4, RUN = 3, AGAIN = 20;
    private static final Map<UUID, long[]> RUNNERS = new HashMap<>();

    /** Corner (smallest {@code x, z}) of each cell, at ground level; and the reset bell. */
    static final class Plan {
        final List<BlockPos> cells = new ArrayList<>();
        BlockPos bell;
    }

    private ReefStones() {
    }

    private static int[] first() {
        final int[] all = new int[3];
        int n = 0;
        for (int i = 0; i < WIDE * DEEP; i++) {
            if (at(i) == 'O') {
                all[n++] = i;
            }
        }
        return all;
    }

    static char at(int cell) {
        return BOARD[cell / WIDE].charAt(cell % WIDE);
    }

    static BlockState stone(boolean main) {
        return ReefDungeonContent.STATUE.get().defaultBlockState().setValue(ReefDungeonContent.StatueBlock.MAIN, main);
    }

    /**
     * The block that carries the drawing: the one with the smallest world coordinates, whichever way the dungeon faces.
     */
    private static boolean isMain(ReefSite site, List<BlockPos> blocks, BlockPos p) {
        final BlockPos at = site.toWorld(p);
        return blocks.stream().map(site::toWorld).allMatch(o -> o.getX() >= at.getX() && o.getY() >= at.getY() && o.getZ() >= at.getZ());
    }

    private static List<BlockPos> blocks(ReefPlan plan, int cell) {
        final BlockPos c = plan.stones.cells.get(cell);
        final List<BlockPos> all = new ArrayList<>();
        for (int k = 0; k < 8; k++) {
            all.add(c.offset(k & 1, k >> 2, k >> 1 & 1));
        }
        return all;
    }

    private static int mouth(int cell) {
        for (int i = 0; i < 3; i++) {
            if (cell == MOUTHS[i]) {
                return i;
            }
        }
        return -1;
    }

    /** True if the click was for this room. */
    static boolean use(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos p, Direction face, ServerPlayer player) {
        if (plan.stones.bell == null) {
            return false;
        }
        if (p.equals(plan.stones.bell)) {
            ReefWorks.play(level, site.toWorld(p), SoundContent.TIDE_BELL.get(), 1.5f, 1f);
            if (s.curtains != 0 && !ReefMoves.moving(site, MOVE)) {
                for (int i = 0; i < 3; i++) {
                    puff(level, site, plan, s.stones[i]);
                    s.stones[i] = FIRST[i];
                    puff(level, site, plan, s.stones[i]);
                }
                s.curtains = 7;
                ReefWorks.refresh(level, site);
            }
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (blocks(plan, s.stones[i]).contains(p)) {
                push(level, site, plan, s, i, face, player);
                return true;
            }
        }
        return false;
    }

    private static void puff(ServerLevel level, ReefSite site, ReefPlan plan, int cell) {
        final BlockPos c = plan.stones.cells.get(cell);
        final Vec3 at = site.point(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stone(true)), at.x, at.y, at.z, 40, 0.7, 0.7, 0.7, 0.1);
    }

    private static void push(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int i, Direction face, ServerPlayer player) {
        final BlockPos from = plan.stones.cells.get(s.stones[i]);
        final Vec3 at = site.local(player.position());
        final double dx = from.getX() + 0.5 - at.x, dz = from.getZ() + 0.5 - at.z;
        int sx = 0, sz = 0;
        if (face.getAxis().isVertical()) {
            if (Math.abs(dx) > Math.abs(dz)) {
                sx = dx > 0 ? 1 : -1;
            } else {
                sz = dz > 0 ? 1 : -1;
            }
        } else {
            final Vec3 out = site.local(Vec3.atCenterOf(BlockPos.ZERO.relative(face))).subtract(site.local(Vec3.atCenterOf(BlockPos.ZERO)));
            sx = (int) -Math.round(out.x);
            sz = (int) -Math.round(out.z);
        }
        int to = s.stones[i], far = 0;
        while (true) {
            final BlockPos c = plan.stones.cells.get(to);
            final int next = plan.stones.cells.indexOf(c.offset(2 * sx, 0, 2 * sz));
            if (next < 0 || at(next) == '#' || at(next) == '~' || next == s.stones[0] || next == s.stones[1] || next == s.stones[2]) {
                break;
            }
            to = next;
            far++;
        }
        final BlockPos middle = site.toWorld(from);
        if (ReefMoves.moving(site, MOVE)) {
            return;
        }
        boolean free = s.curtains != 0 && mouth(s.stones[i]) < 0 && far > 0;
        if (free) {
            // nobody on the way: a statue does not run over a player
            final List<BlockPos> first = blocks(plan, plan.stones.cells.indexOf(from.offset(2 * sx, 0, 2 * sz))), last = blocks(plan, to);
            final AABB box = AABB.encapsulatingFullBlocks(site.toWorld(first.getFirst()), site.toWorld(first.getLast()))
                    .minmax(AABB.encapsulatingFullBlocks(site.toWorld(last.getFirst()), site.toWorld(last.getLast()))).deflate(0.1);
            free = level.players().stream().noneMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(box));
        }
        if (!free) {
            ReefWorks.play(level, middle, SoundEvents.STONE_HIT, 1.2f, 0.5f);
            return;
        }
        final List<BlockPos> old = blocks(plan, s.stones[i]), next = blocks(plan, to);
        final List<ReefMoves.Piece> pieces = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            if (isMain(site, old, old.get(k))) {
                pieces.add(ReefMoves.Piece.straight(stone(true), Vec3.atBottomCenterOf(site.toWorld(old.get(k))), Vec3.atBottomCenterOf(site.toWorld(next.get(k)))));
            }
        }
        final int end = to;
        s.stones[i] = to;
        ReefData.get(level).setDirty();
        ReefMoves.start(level, site, MOVE, pieces, START + PER_CELL * far, null, () -> {
            place(level, site, plan, s);
            final int mouth = mouth(end);
            ReefWorks.play(level, site.toWorld(next.getFirst()), SoundEvents.STONE_HIT, 2f, 0.5f);
            if (mouth >= 0) {
                s.curtains &= ~(1 << mouth);
                ReefData.get(level).setDirty();
                ReefWorks.play(level, site.toWorld(next.getFirst()), SoundContent.ARENA_LOCK.get(), 2f, 0.8f);
                ReefWorks.play(level, site.toWorld(next.getFirst()), s.curtains == 0 ? SoundContent.PUZZLE_SOLVED.get() : SoundContent.LAKE_DRAIN.get(), 2f, 1.2f);
                ReefWorks.refresh(level, site);
            }
        });
        // a barrier during the move: nobody steps in front of it
        old.forEach(p -> level.setBlock(site.toWorld(p), Blocks.AIR.defaultBlockState(), ReefWorks.QUIET));
        for (int k = 1; k <= far; k++) {
            blocks(plan, plan.stones.cells.indexOf(from.offset(2 * k * sx, 0, 2 * k * sz)))
                    .forEach(p -> level.setBlock(site.toWorld(p), Blocks.BARRIER.defaultBlockState(), ReefWorks.QUIET));
        }
        ReefWorks.play(level, middle, SoundEvents.GRINDSTONE_USE, 1.3f, 0.5f);
        final Vec3 low = Vec3.atBottomCenterOf(middle);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stone(true)), low.x, low.y + 0.1, low.z, 16, 0.8, 0.05, 0.8, 0.05);
    }

    /** Running straight into a statue pushes it. The client stops the run as soon as it bumps: the last ticks count. */
    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (s.curtains == 0 || plan.stones.bell == null) {
            return;
        }
        final long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            final long[] run = RUNNERS.computeIfAbsent(player.getUUID(), k -> new long[2]);
            if (player.isSprinting()) {
                run[0] = now;
            }
            if (now - run[0] > RUN || now < run[1] || player.isSpectator()) {
                continue;
            }
            final Direction way = player.getDirection();
            final Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            if (look.x * way.getStepX() + look.z * way.getStepZ() < 0.85) {
                continue;
            }
            for (int i = 0; i < 3; i++) {
                final List<BlockPos> all = blocks(plan, s.stones[i]);
                final AABB box = AABB.encapsulatingFullBlocks(site.toWorld(all.getFirst()), site.toWorld(all.getLast()));
                final Vec3 to = box.getCenter().subtract(player.position());
                // in front of it, touching it, and not by a corner
                if (to.x * way.getStepX() + to.z * way.getStepZ() > 1.2 && Math.abs(to.x * way.getStepZ()) + Math.abs(to.z * way.getStepX()) < 1.1
                        && player.getBoundingBox().inflate(0.06, -0.1, 0.06).intersects(box)) {
                    run[1] = now + AGAIN;
                    push(level, site, plan, s, i, way.getOpposite(), player);
                    return;
                }
            }
        }
    }

    /** Statues where the state wants them. */
    static void place(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (plan.stones.bell == null || ReefMoves.moving(site, MOVE) || !level.isLoaded(site.toWorld(plan.stones.cells.getFirst()))
                || !level.isLoaded(site.toWorld(plan.stones.cells.getLast()))) {
            return;
        }
        if (!level.getBlockState(site.toWorld(plan.stones.bell)).is(ReefDungeonContent.BELL.get())) {
            if (s.curtains != 0 && !ReefRegrow.busy(site)) {
                s.curtains = 0; // dungeon built before the statues: the passage stays open
                ReefData.get(level).setDirty();
            }
            return;
        }
        for (int cell : s.stones) {
            if (at(cell) == '#' || at(cell) == '~') {
                System.arraycopy(FIRST, 0, s.stones, 0, 3); // progress from before this checkerboard
                s.curtains = s.curtains == 0 ? 0 : 7;
                break;
            }
        }
        if (s.curtains == 0) {
            System.arraycopy(MOUTHS, 0, s.stones, 0, 3);
        }
        for (int cell = 0; cell < WIDE * DEEP; cell++) {
            if (at(cell) == '#' || at(cell) == '~') {
                continue;
            }
            final boolean full = cell == s.stones[0] || cell == s.stones[1] || cell == s.stones[2];
            final List<BlockPos> all = blocks(plan, cell);
            for (BlockPos p : all) {
                final BlockPos pos = site.toWorld(p);
                final BlockState old = level.getBlockState(pos), wanted = full ? stone(isMain(site, all, p)) : Blocks.AIR.defaultBlockState();
                final Block b = old.getBlock();
                if (old != wanted && (full || b == Blocks.BARRIER || b == ReefDungeonContent.STATUE.get())) {
                    level.setBlock(pos, wanted, ReefWorks.QUIET);
                }
            }
        }
    }
}
