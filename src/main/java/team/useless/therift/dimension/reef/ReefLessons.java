package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.MossCrab;
import team.useless.therift.dimension.entity.ReefCreatures;
import team.useless.therift.dimension.entity.ReefShell;
import team.useless.therift.dimension.entity.RollingBoulder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The four lesson rooms: each mechanic of the fight is shown there first, in simpler form (the team's rule for all dungeons). A valve to
 * close before the water rises; five waterfalls to close in the order they flow; a ball to lure into a wall; crabs running to heal in
 * shells. No text says what to do, and nothing shows the answer. Empty room: it waits in the state it was left in (asked by the team, 28
 * December 2026); another player coming in changes nothing.
 */
public final class ReefLessons {
    /**
     * Ticks per block of water, then notches per valve, in the first two rooms; both fill up to their ceiling. In the second, one is locked in
     * (the team, 1 January 2027).
     */
    private static final int[] RISE = {60, 140}, TURNS = {4, 1}, DEEP = {9, 8}, LEFT = {200, 60};
    private static final int GOAL_AFTER = 900;
    /** A layer of water rises and falls by quarter blocks; ticks per quarter when the room drains. */
    private static final int STEPS = 4, DRAIN = 3;
    /** Column room: time between two waterfalls shown, length of each, silence before starting again. */
    private static final int SHOW = 26, SHOWN = 18, PAUSE = 60;
    /** Absence from which the creatures of the room are given time to reload before being counted. */
    private static final int AWAY = 20, LOADING = 60;

    private static final class Run {
        int ticks, back;
        /** Water height, in quarter blocks; it is draining. */
        int fill;
        boolean draining;
        /** Just passed: its doors wait until the water is gone. */
        boolean passed;
        /** Water of a server stop looked for; the door of the column room has fallen behind the player. */
        boolean cleaned, locked;
        /** Column room: order of the waterfalls, valves already closed, and whether the round has started. */
        final List<Integer> order = new ArrayList<>();
        int closed, shown;
        boolean playing;
        /** Time spent searching: unlike ticks, it goes on when the room starts again. */
        int searching;
        long seen;
        int turns;
        final List<UUID> creatures = new ArrayList<>();
        int crabs;
    }

    private static final Map<ReefSite, Run[]> RUNS = new HashMap<>();

    private ReefLessons() {
    }

    static void clear() {
        RUNS.clear();
    }

    static void forget(ReefSite site) {
        RUNS.remove(site);
    }

    private static Run run(ReefSite site, int i) {
        return RUNS.computeIfAbsent(site, k -> new Run[]{new Run(), new Run(), new Run(), new Run()})[i];
    }

    /** The room was just passed and still holds water: nothing opens onto a wall of water. */
    static boolean isDraining(ReefSite site, int i) {
        final Run[] runs = RUNS.get(site);
        return runs != null && runs[i].passed;
    }

    /** Dungeons where someone was locked in, or where water is left, even without a player nearby. */
    static void sites(java.util.Set<ReefSite> into) {
        RUNS.forEach((site, runs) -> {
            if (runs[1].locked || runs[0].fill > 0 || runs[1].fill > 0) {
                into.add(site);
            }
        });
    }

    /** The entrance of the column room: closed from the moment one walks in until the water is gone. */
    static boolean isLocked(ReefSite site) {
        final Run[] runs = RUNS.get(site);
        return runs != null && (runs[1].locked || runs[1].draining);
    }

    private static List<ServerPlayer> inside(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && lesson.contains(site.toLocal(p.blockPosition()))).toList();
    }

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        for (int i = 0; i < 4; i++) {
            final ReefPlan.Lesson lesson = plan.lessons[i];
            if (lesson == null) {
                continue;
            }
            if (i < 2 && drain(level, site, plan, i, (state.lessons >> i & 1) != 0) || (state.lessons >> i & 1) != 0 || !ReefWorks.isWingOpen(state, i)) {
                continue;
            }
            final List<ServerPlayer> players = inside(level, site, lesson);
            final Run run = run(site, i);
            if (i < 2 && !run.cleaned && level.isLoaded(site.toWorld(lesson.min())) && level.isLoaded(site.toWorld(lesson.max()))) {
                run.cleaned = true;
                clean(level, site, plan, i, run);
            }
            if (players.isEmpty()) {
                if (i < 2 && (run.fill > 0 || run.locked) && level.getGameTime() - run.seen > LEFT[i]) {
                    // drowned, gone or disconnected: the room empties and opens again
                    restart(level, site, plan, i, run);
                    run.order.clear();
                    run.locked = false;
                }
                continue;
            }
            if (level.getGameTime() - run.seen > AWAY) {
                run.back = LOADING;
            }
            run.seen = level.getGameTime();
            run.back--;
            run.ticks++;
            if (++run.searching > GOAL_AFTER && run.searching % 20 == 0 && i != 2) {
                goal(level, site, plan.gate("lesson" + i));
            }
            switch (i) {
                case 0 -> rise(level, site, plan, i, run);
                case 1 -> columns(level, site, plan, run);
                case 2 -> boulder(level, site, lesson, run, players);
                default -> crabs(level, site, plan, state, lesson, run, players);
            }
        }
    }

    /** The goal, never the answer: a few sparks on the grate to open. Not for the ball, where the cracked wall is the answer. */
    private static void goal(ServerLevel level, ReefSite site, List<BlockPos> gate) {
        for (BlockPos p : gate) {
            final Vec3 at = Vec3.atCenterOf(site.toWorld(p));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.4, 0.4, 0.4, 0.01);
        }
    }

    /** The room drains little by little, before starting again or once passed; true as long as it is not over. */
    private static boolean drain(ServerLevel level, ReefSite site, ReefPlan plan, int i, boolean solved) {
        final Run run = run(site, i);
        final ReefPlan.Lesson lesson = plan.lessons[i];
        if (solved && run.ticks == 0 && level.isLoaded(site.toWorld(lesson.min())) && level.isLoaded(site.toWorld(lesson.max()))) {
            // passed before a server stop: some water may be left
            run.ticks = 1;
            run.fill = DEEP[i] * STEPS;
            run.draining = true;
            streams(level, site, plan, i, run, 0);
        }
        if (!run.draining) {
            return false;
        }
        if (level.getGameTime() % DRAIN == 0) {
            if (run.fill > 0) {
                run.fill--;
                water(level, site, lesson, run.fill / STEPS, run.fill % STEPS);
            }
            if (run.fill == 0) {
                run.draining = false;
                run.passed = false;
                ReefWorks.refresh(level, site);
            }
        }
        return true;
    }

    /** A layer of the room: empty (0), partly filled, or full ({@link #STEPS}). */
    private static void water(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson, int layer, int step) {
        for (int x = lesson.min().getX(); x <= lesson.max().getX(); x++) {
            for (int z = lesson.min().getZ(); z <= lesson.max().getZ(); z++) {
                final BlockPos pos = site.toWorld(x, lesson.min().getY() + layer, z);
                if (step > 0) {
                    ReefWorks.film(level, pos, step);
                }
                if (step == 0 || step == STEPS) {
                    ReefWorks.soak(level, pos, step != 0);
                }
            }
        }
        ReefWorks.settle(level, site, lesson.min().offset(-1, -1, -1), lesson.max().offset(1, 2, 1));
    }

    /** Makes the mouths of {@code mask} flow, from the ceiling to the surface, and dries up the others. */
    private static void streams(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run, int mask) {
        final List<BlockPos> spouts = plan.spouts.get(i);
        final ReefPlan.Lesson lesson = plan.lessons[i];
        final int surface = lesson.min().getY() + (run.fill + STEPS - 1) / STEPS;
        for (int k = 0; k < spouts.size(); k++) {
            final BlockPos top = spouts.get(k);
            for (int y = top.getY(); y >= surface; y--) {
                final BlockPos pos = site.toWorld(top.getX(), y, top.getZ());
                final net.minecraft.world.level.block.state.BlockState old = level.getBlockState(pos), fall = ReefDungeon.falling();
                if ((mask >> k & 1) != 0) {
                    if (old.isAir()) {
                        level.setBlock(pos, fall, ReefWorks.QUIET);
                    }
                } else if (old.is(fall.getBlock())) {
                    level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), ReefWorks.QUIET);
                }
            }
            if ((mask >> k & 1) != 0) {
                final Vec3 at = Vec3.atBottomCenterOf(site.toWorld(top.getX(), surface, top.getZ()));
                level.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y + 0.2, at.z, 6, 0.5, 0.1, 0.5, 0.1);
            }
        }
        ReefWorks.settle(level, site, lesson.min().offset(-1, -1, -1), lesson.max().offset(1, 2, 1));
    }

    /** The water rises a quarter block at a time, up to the ceiling; then one dives to the valves. */
    private static void flood(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run) {
        final ReefPlan.Lesson lesson = plan.lessons[i];
        if (run.fill < DEEP[i] * STEPS) {
            water(level, site, lesson, run.fill / STEPS, run.fill % STEPS + 1);
            if (run.fill++ % STEPS == 0) {
                ReefWorks.play(level, site.toWorld(lesson.marks().getFirst()), SoundContent.LAKE_DRAIN.get(), 1.5f, 1.4f);
            }
        }
    }

    /** Dries up the waterfalls and drains the room; it will then start again, or stay empty if it is passed. */
    private static void restart(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run) {
        streams(level, site, plan, i, run, 0);
        run.draining = true;
        run.turns = run.closed = run.shown = 0;
        run.playing = false;
        run.ticks = 1;
    }

    /** Water left by a server stop in mid-trial. */
    private static void clean(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run) {
        for (int k = 0; k < DEEP[i]; k++) {
            water(level, site, plan.lessons[i], k, 0);
        }
        streams(level, site, plan, i, run, 0);
    }

    private static void rise(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run) {
        if (run.ticks % (RISE[i] / STEPS) == 0) {
            flood(level, site, plan, i, run);
        }
        if (run.ticks % 5 == 0) {
            streams(level, site, plan, i, run, 15);
        }
    }

    /**
     * The door falls behind whoever walks in. The five waterfalls flow one after the other, each behind its column, and start again as long as nobody
     * touches a valve; the water rises with them. The first right valve opens all the others: they must be closed in the order shown. A mistake
     * lets a whole block of water in and shows the order again. Once the room is full, bubbles show it.
     */
    private static void columns(ServerLevel level, ReefSite site, ReefPlan plan, Run run) {
        if (!run.locked && ReefTraps.canFall(level, site, plan, ReefDungeon.COLUMNS)) {
            run.locked = true;
            ReefWorks.gate(level, site, ReefDungeon.COLUMNS);
        }
        final int count = plan.spouts.get(1).size();
        if (run.order.isEmpty()) {
            for (int k = 0; k < count; k++) {
                run.order.add(level.random.nextInt(k + 1), k);
            }
        }
        if (run.playing) {
            if (run.ticks % (RISE[1] / STEPS) == 0) {
                flood(level, site, plan, 1, run);
            }
            if (run.ticks % 5 == 0) {
                streams(level, site, plan, 1, run, 31 & ~run.closed);
            }
            return;
        }
        final int time = run.shown++ % (SHOW * count + PAUSE), k = time / SHOW;
        if (k < count && time % SHOW < SHOWN) {
            if (run.locked && time % SHOW == SHOWN / 2) {
                flood(level, site, plan, 1, run); // a quarter block per waterfall: only what falls makes the water rise
            }
            final BlockPos top = plan.spouts.get(1).get(run.order.get(k));
            for (int y = plan.lessons[1].min().getY(); y < plan.lessons[1].min().getY() + run.fill / STEPS; y++) {
                final Vec3 at = Vec3.atCenterOf(site.toWorld(top.getX(), y, top.getZ()));
                level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 2, 0.3, 0.4, 0.3, 0.02);
            }
        }
        if (k < count && time % SHOW == 1) {
            streams(level, site, plan, 1, run, 1 << run.order.get(k));
            ReefWorks.play(level, site.toWorld(plan.lessons[1].marks().get(run.order.get(k))), SoundContent.PUZZLE_NOTE_1.get(), 2f, 0.7f + 0.15f * k);
        } else if (time % SHOW == SHOWN || time == SHOW * count + 1) {
            streams(level, site, plan, 1, run, 0);
        }
    }

    /** A valve of the first two rooms; false if it is not one. */
    static boolean useValve(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, BlockPos p, ServerPlayer player) {
        for (int i = 0; i < 2; i++) {
            final int mark = plan.lessons[i] == null ? -1 : plan.lessons[i].marks().indexOf(p);
            if (mark < 0) {
                continue;
            }
            final Run run = run(site, i);
            final BlockPos pos = site.toWorld(p);
            if ((state.lessons >> i & 1) != 0 || run.draining || i == 1 && (run.order.isEmpty() || (run.closed >> mark & 1) != 0)) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 1f);
                return true;
            }
            ReefWorks.turn(level, pos);
            if (i == 1) {
                if (mark != run.order.get(Integer.bitCount(run.closed))) {
                    ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 2f, 1f);
                    streams(level, site, plan, i, run, 0);
                    run.closed = run.shown = 0;
                    run.playing = false;
                    for (int k = 0; k < STEPS; k++) {
                        flood(level, site, plan, i, run);
                    }
                    return true;
                }
                run.playing = true;
                run.closed |= 1 << mark;
                ReefWorks.play(level, pos, SoundContent.PUZZLE_NOTE_1.get(), 2f, 0.55f + 0.15f * Integer.bitCount(run.closed));
                streams(level, site, plan, 1, run, 31 & ~run.closed);
                if (Integer.bitCount(run.closed) == plan.lessons[i].marks().size()) {
                    solve(level, site, plan, state, i);
                }
            } else if (++run.turns == TURNS[i]) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_NOTE_3.get(), 2f, 1f);
                solve(level, site, plan, state, i);
            }
            return true;
        }
        return false;
    }

    private static void solve(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, int i) {
        final Run run = run(site, i);
        if (i < 2) {
            restart(level, site, plan, i, run);
            run.passed = true;
            run.locked = false;
        }
        for (UUID id : run.creatures) {
            final Entity entity = level.getEntity(id);
            if (entity != null) {
                entity.discard();
            }
        }
        run.creatures.clear();
        state.lessons |= 1 << i;
        ReefData.get(level).setDirty();
        ReefWorks.play(level, site.toWorld(plan.lessons[i].marks().getFirst()), SoundContent.PUZZLE_SOLVED.get(), 2.5f, 1f);
        ReefWorks.refresh(level, site);
    }

    // --- The ball ---

    /** Lanes of the ball, counted from its mouth, and how far from their middle it may fall. */
    private static final double[] LANES = {5, 11, 17};
    private static final double ASIDE = 1.1;
    /** Between two balls; it rumbles in its mouth for the last part. */
    private static final int REST = 45, RUMBLE = 25;

    /** One ball at a time: it follows whoever it has chosen from its gallery, then falls into the nearest lane. */
    private static void boulder(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson, Run run, List<ServerPlayer> players) {
        if (!run.creatures.isEmpty()) {
            final Entity ball = level.getEntity(run.creatures.getFirst());
            if (ball != null && !ball.isRemoved()) {
                return;
            }
            run.creatures.clear();
            run.shown = 0;
        }
        final BlockPos mark = lesson.marks().getFirst();
        final int way = mark.getX() > lesson.max().getX() ? -1 : 1, lane = mark.getZ() * 2 > lesson.min().getZ() + lesson.max().getZ() ? -1 : 1;
        final Vec3 mouth = site.point(mark.getX(), mark.getY(), mark.getZ());
        if (++run.shown < REST) {
            if (run.shown > REST - RUMBLE && run.shown % 5 == 0) {
                final Vec3 dust = site.point(mark.getX() + way * 2.5, mark.getY(), mark.getZ());
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, team.useless.therift.dimension.content.ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()),
                        dust.x, dust.y + 2.6, dust.z, 12, 0.5, 0.1, 0.8, 0.05);
                ReefWorks.play(level, site.toWorld(mark), SoundContent.GUARDIAN_STEP.get(), 1.6f, 0.6f);
            }
            return;
        }
        final Vec3 along = site.point(mark.getX() + way, mark.getY(), mark.getZ()).subtract(mouth), ahead = site.point(mark.getX(), mark.getY(), mark.getZ() + lane).subtract(mouth);
        final double wall = Math.abs((lane < 0 ? lesson.min().getZ() : lesson.max().getZ()) - mark.getZ()) + 0.5;
        run.creatures.add(RollingBoulder.launch(level, players.get(level.random.nextInt(players.size())), mouth, along, ahead, mark.getY() - lesson.min().getY(),
                LANES[0] - ASIDE, LANES[2] + ASIDE, u -> {
                    double best = LANES[0];
                    for (double one : LANES) {
                        best = Math.abs(one - u) < Math.abs(best - u) ? one : best;
                    }
                    return Math.clamp(u, best - ASIDE, best + ASIDE);
                }, wall).getUUID());
    }

    /** The ball ends its run here, in pieces; against the cracked wall, the wall gives way. */
    public static void struck(ServerLevel level, Vec3 at, Vec3 way) {
        final ReefSite site = ReefSite.at((int) Math.floor(at.x), (int) Math.floor(at.z));
        if (site == null) {
            return;
        }
        final ReefPlan plan = ReefDungeon.plan(site);
        final ReefData.State state = ReefData.get(level).of(site);
        final Vec3 local = site.local(at);
        final List<BlockPos> weak = plan.gate("lesson2");
        final boolean through = (state.lessons >> 2 & 1) == 0 && weak.stream().anyMatch(p -> Math.abs(p.getX() - local.x) < 1 && Math.abs(p.getZ() - local.z) < 3);
        final List<ReefMoves.Piece> pieces = new ArrayList<>();
        final net.minecraft.util.RandomSource dice = level.random;
        final net.minecraft.world.level.block.state.BlockState stone = team.useless.therift.dimension.content.DungeonContent.FAMILIES
                .get(team.useless.therift.dimension.content.DungeonContent.Theme.REEF).smoothStone().get().defaultBlockState(),
                metal = team.useless.therift.dimension.content.ReefDungeonContent.BRONZE.get().defaultBlockState();
        final Vec3 side = new Vec3(-way.z, 0, way.x);
        for (int k = 0; k < 9; k++) {
            // pieces of the ball: they bounce back
            pieces.add(thrown(k < 3 ? metal : stone, at.add(side.scale((k % 3 - 1) * 0.6)).add(0, 0.3 + 0.7 * (k / 3), 0),
                    way.scale(-1 - dice.nextDouble() * 2.2).add(side.scale((k % 3 - 1) * 1.1 + dice.nextDouble() - 0.5)), at.y, dice));
        }
        if (through) {
            for (BlockPos p : weak) {
                final Vec3 from = Vec3.atBottomCenterOf(site.toWorld(p));
                pieces.add(thrown(level.getBlockState(site.toWorld(p)), from, way.scale(1.2 + dice.nextDouble() * 1.6).add(side.scale(dice.nextDouble() * 2 - 1)), at.y, dice));
            }
            ReefWorks.play(level, site.toWorld(weak.getFirst()), SoundContent.DUNGEON_DOOR_OPEN.get(), 2f, 0.7f);
        }
        ReefMoves.scatter(level, site, pieces, at.add(0, 1, 0), 18);
        if (through) {
            solve(level, site, plan, state, 2);
        }
    }

    /** Piece thrown from {@code from}, that falls on the floor {@code way} further. */
    private static ReefMoves.Piece thrown(net.minecraft.world.level.block.state.BlockState state, Vec3 from, Vec3 way, double floor, net.minecraft.util.RandomSource dice) {
        final double fall = from.y - floor, up = 0.5 + dice.nextDouble() * 0.8;
        final float spin = dice.nextInt(240) - 120;
        return new ReefMoves.Piece(state, u -> from.add(way.scale(u)).add(0, 4 * up * u * (1 - u) - fall * u * u, 0), u -> (float) (spin * u));
    }

    // --- The crabs ---

    private static void crabs(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, ReefPlan.Lesson lesson, Run run, List<ServerPlayer> players) {
        if (run.back > 0 && (!run.creatures.isEmpty() || players.stream().allMatch(p -> p.tickCount < LOADING))) {
            return;
        }
        if (run.creatures.isEmpty()) {
            // those from before a server restart
            level.getEntitiesOfClass(Entity.class, AABB.encapsulatingFullBlocks(site.toWorld(lesson.min()), site.toWorld(lesson.max())),
                    e -> e instanceof MossCrab || e instanceof ReefShell).forEach(Entity::discard);
            for (int k = 0; k < lesson.marks().size(); k++) {
                final BlockPos pos = site.toWorld(lesson.marks().get(k));
                final Entity made = k < 4 ? ReefShell.small(level, Vec3.atBottomCenterOf(pos)) : ReefWorks.spawn(level, ReefCreatures.MOSS_CRAB.getId(), pos);
                if (made instanceof MossCrab crab) {
                    crab.elder();
                    run.crabs++;
                }
                if (made != null) {
                    run.creatures.add(made.getUUID());
                }
            }
            return;
        }
        if (run.ticks % 20 == 0) {
            for (UUID id : run.creatures) {
                // fell into the siphon: it comes back, otherwise the room would never end
                if (level.getEntity(id) instanceof MossCrab crab && crab.isAlive() && !lesson.contains(site.toLocal(crab.blockPosition()))) {
                    final Vec3 at = Vec3.atBottomCenterOf(site.toWorld(lesson.marks().getLast()));
                    crab.teleportTo(at.x, at.y, at.z);
                }
            }
        }
        if (run.ticks % 10 == 0 && run.crabs > 0
                && run.creatures.stream().noneMatch(id -> level.getEntity(id) instanceof MossCrab crab && crab.isAlive())) {
            solve(level, site, plan, state, 3);
        }
    }

}
