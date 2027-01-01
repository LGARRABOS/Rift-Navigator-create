package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.DungeonContent;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.SoundContent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Temple of the lake, compulsory passage before the arena (the team, 30 December 2026): each completed wing uncovers a floor. A short trial there
 * takes up what has just been learnt, a piece of the bell goes back up to the belfry, and the whole bell opens the back door. Nothing goes in
 * the inventory: a piece cannot be lost.
 */
final class ReefTemple {
    /** Waterfalls changed by each valve of the middle floor; only one flows at the start, and yet all three must be turned. */
    private static final int[] MASKS = {3, 5, 7};
    private static final int FIRST = 1;
    /** Waterfalls shown: gap, duration, silence before starting again. */
    private static final int SHOW = 24, SHOWN = 17, PAUSE = 50;
    /** Last trial: turns per valve, time from the first, moment when the beat quickens. */
    private static final int TURNS = 2, TIME = 640, LAST = 140;
    /** A player in the temple, and on this floor. */
    private static final int NEAR = 28;

    private static final class Run {
        final List<Integer> order = new ArrayList<>();
        int closed, shown, wait, linked = FIRST, held;
        boolean playing;
        final int[] turns = new int[3];
        long until;
    }

    private static final Map<ReefSite, Run> RUNS = new HashMap<>();

    private ReefTemple() {
    }

    static void clear() {
        RUNS.clear();
    }

    static void forget(ReefSite site) {
        RUNS.remove(site);
    }

    static BlockState metal() {
        return ReefDungeonContent.BRONZE.get().defaultBlockState();
    }

    static boolean isBell(ReefPlan plan, BlockPos p) {
        return plan.bell.stream().anyMatch(part -> part.contains(p));
    }

    /** False in a dungeon built before these trials, or whose temple is not loaded. */
    static boolean isBuilt(ServerLevel level, ReefSite site, ReefPlan plan) {
        final BlockPos valve = site.toWorld(plan.templeValves.get(0).getFirst());
        return level.isLoaded(valve) && level.getBlockState(valve).is(ReefDungeonContent.VALVE.get());
    }

    /** The floor is uncovered, and the earlier ones are finished. */
    private static boolean isOpen(ReefData.State s, int trial) {
        return !s.defeated && !s.rung && ReefWorks.valves(s) >= trial + 2 && s.water <= ReefDungeon.WATER[trial + 2] && (s.temple & (1 << trial) - 1) == (1 << trial) - 1;
    }

    private static boolean isDone(ReefData.State s, int trial) {
        return (s.temple >> trial & 1) != 0;
    }

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (s.rung || s.defeated || ReefWorks.valves(s) < 2) {
            return;
        }
        final BlockPos middle = site.toWorld(0, ReefDungeon.FLOOR + 20, 0);
        final List<ServerPlayer> players = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()
                && Math.hypot(p.getX() - middle.getX(), p.getZ() - middle.getZ()) < NEAR && p.getY() > ReefDungeon.FLOOR - 2).toList();
        if (s.drained() && level.getGameTime() % 40 == 0 && level.isLoaded(site.toWorld(plan.templeValves.get(0).getFirst())) && !isBuilt(level, site, plan)) {
            s.rung = true; // dungeon built before these trials: the empty lake is enough
            ReefData.get(level).setDirty();
            return;
        }
        if (players.isEmpty() || !isBuilt(level, site, plan)) {
            return;
        }
        final Run run = RUNS.computeIfAbsent(site, k -> new Run());
        if (isOpen(s, 0) && !isDone(s, 0)) {
            falls(level, site, plan, run);
        } else if (isOpen(s, 1) && !isDone(s, 1)) {
            if (level.getGameTime() % 5 == 0) {
                streams(level, site, plan, 1, run.linked);
            }
        } else if (run.held != 0) {
            time(level, site, plan, s, run, players);
        }
    }

    // --- At the top: close the waterfalls in the order shown ---

    private static void falls(ServerLevel level, ReefSite site, ReefPlan plan, Run run) {
        final int count = plan.templeSpouts.get(0).size();
        if (run.order.isEmpty()) {
            for (int k = 0; k < count; k++) {
                run.order.add(level.random.nextInt(k + 1), k);
            }
        }
        if (run.wait > 0) {
            if (--run.wait == 0) {
                run.shown = 0;
            }
            return;
        }
        if (run.playing) {
            if (level.getGameTime() % 5 == 0) {
                streams(level, site, plan, 0, 15 & ~run.closed);
            }
            return;
        }
        final int time = run.shown++ % (SHOW * count + PAUSE), k = time / SHOW;
        if (k < count && time % SHOW == 1) {
            streams(level, site, plan, 0, 1 << run.order.get(k));
            ReefWorks.play(level, site.toWorld(plan.templeValves.get(0).get(run.order.get(k))), SoundContent.PUZZLE_NOTE_1.get(), 2f, 0.7f + 0.15f * k);
        } else if (time % SHOW == SHOWN || time == SHOW * count + 1) {
            streams(level, site, plan, 0, 0);
        }
    }

    /** Makes the mouths of {@code mask} flow from ceiling to floor, and dries up the others. */
    private static void streams(ServerLevel level, ReefSite site, ReefPlan plan, int trial, int mask) {
        final List<BlockPos> spouts = plan.templeSpouts.get(trial);
        final int floor = plan.templeValves.get(trial).getFirst().getY() - 1;
        final BlockState fall = ReefDungeon.falling();
        for (int k = 0; k < spouts.size(); k++) {
            final BlockPos top = spouts.get(k);
            final boolean on = (mask >> k & 1) != 0;
            for (int y = top.getY(); y >= floor; y--) {
                final BlockPos pos = site.toWorld(top.getX(), y, top.getZ());
                final BlockState old = level.getBlockState(pos);
                if (on ? old.isAir() : old.is(fall.getBlock())) {
                    level.setBlock(pos, on ? fall : Blocks.AIR.defaultBlockState(), ReefWorks.QUIET);
                }
            }
            if (on) {
                final Vec3 at = Vec3.atBottomCenterOf(site.toWorld(top.getX(), floor, top.getZ()));
                level.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y + 0.2, at.z, 6, 0.5, 0.1, 0.5, 0.1);
            }
            ReefWorks.settle(level, site, new BlockPos(top.getX() - 1, floor - 1, top.getZ() - 1), top.offset(1, 1, 1));
        }
    }

    // --- At the bottom: one valve per floor ---

    private static void time(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, Run run, List<ServerPlayer> players) {
        final long left = run.until - level.getGameTime();
        if (left > 0 && left % (left < LAST ? 8 : 20) != 0) {
            return;
        }
        for (ServerPlayer player : players) {
            player.playNotifySound(left <= 0 ? SoundContent.PUZZLE_WRONG.get() : SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS,
                    left <= 0 ? 1.5f : 0.7f, left <= 0 ? 0.7f : left < LAST ? 1.6f : 1.2f);
        }
        if (left <= 0) {
            release(run);
            for (BlockPos p : plan.templeValves.get(2)) {
                ReefWorks.turn(level, site.toWorld(p));
            }
            lamps(level, site, plan, s);
        }
    }

    private static void release(Run run) {
        run.held = 0;
        java.util.Arrays.fill(run.turns, 0);
    }

    private static void lamps(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        final Run run = RUNS.get(site);
        final int count = isDone(s, 2) ? 3 : run == null ? 0 : Integer.bitCount(run.held);
        final BlockState lit = DungeonContent.FAMILIES.get(DungeonContent.Theme.REEF).lamp().get().defaultBlockState(), off = metal();
        for (int i = 0; i < 3; i++) {
            final BlockPos pos = site.toWorld(plan.templeLamps.get(i));
            if (level.isLoaded(pos)) {
                final BlockState old = level.getBlockState(pos), wanted = i < count ? lit : off;
                if (old != wanted && (old == lit || old == off)) {
                    level.setBlock(pos, wanted, ReefWorks.QUIET);
                }
            }
        }
    }

    // --- Valves ---

    static boolean useValve(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos p) {
        for (int trial = 0; trial < 3; trial++) {
            final int i = plan.templeValves.get(trial).indexOf(p);
            if (i < 0) {
                continue;
            }
            final BlockPos pos = site.toWorld(p);
            final Run run = RUNS.computeIfAbsent(site, k -> new Run());
            if (!isOpen(s, trial) || isDone(s, trial) || trial == 0 && (run.order.isEmpty() || run.wait > 0 || (run.closed >> i & 1) != 0) || trial == 2 && (run.held >> i & 1) != 0) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 1f);
                return true;
            }
            ReefWorks.turn(level, pos);
            switch (trial) {
                case 0 -> {
                    if (i != run.order.get(Integer.bitCount(run.closed))) {
                        ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 2f, 1f);
                        streams(level, site, plan, 0, 0);
                        run.closed = 0;
                        run.playing = false;
                        run.wait = 40;
                        return true;
                    }
                    run.playing = true;
                    run.closed |= 1 << i;
                    ReefWorks.play(level, pos, SoundContent.PUZZLE_NOTE_1.get(), 2f, 0.55f + 0.15f * Integer.bitCount(run.closed));
                    streams(level, site, plan, 0, 15 & ~run.closed);
                    if (run.closed == 15) {
                        solve(level, site, plan, s, 0);
                    }
                }
                case 1 -> {
                    run.linked ^= MASKS[i];
                    streams(level, site, plan, 1, run.linked);
                    ReefWorks.play(level, pos, SoundContent.LAKE_DRAIN.get(), 1.5f, 1.4f);
                    if (run.linked == 0) {
                        solve(level, site, plan, s, 1);
                    }
                }
                default -> {
                    if (++run.turns[i] < TURNS) {
                        return true;
                    }
                    if (run.held == 0) {
                        run.until = level.getGameTime() + TIME;
                    }
                    run.held |= 1 << i;
                    if (run.held == 7) {
                        solve(level, site, plan, s, 2);
                    } else {
                        ReefWorks.play(level, pos, SoundContent.PUZZLE_NOTE_3.get(), 3f, 0.8f + 0.2f * Integer.bitCount(run.held));
                        lamps(level, site, plan, s);
                    }
                }
            }
            return true;
        }
        return false;
    }

    /** The trial is passed: the grate rises, the piece flies off and the bell is completed up there. */
    private static void solve(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int trial) {
        s.temple |= 1 << trial;
        ReefData.get(level).setDirty();
        RUNS.remove(site);
        final Vec3 from = Vec3.atCenterOf(site.toWorld(plan.relics[trial])), to = Vec3.atCenterOf(site.toWorld(plan.bell.get(trial).getFirst()));
        for (double t = 0; t <= 1; t += 0.02) {
            final Vec3 at = from.lerp(to, t);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 3, 0.25, 0.25, 0.25, 0.01);
        }
        ReefWorks.play(level, BlockPos.containing(from), SoundContent.PUZZLE_SOLVED.get(), 2.5f, 1f);
        ReefWorks.play(level, BlockPos.containing(to), SoundContent.TIDE_BELL.get(), 5f, 1.3f - 0.2f * trial);
        ReefWorks.refresh(level, site);
        team.useless.therift.TheRift.LOGGER.info("Donjon des recifs {} {} : morceau de cloche {} remonte", site.cx(), site.cz(), trial + 1);
    }

    /** Pieces on their floor or in the belfry, indicators of the last trial. */
    static void refresh(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (!isBuilt(level, site, plan)) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            final boolean up = isDone(s, i) || s.rung || s.defeated;
            put(level, site.toWorld(plan.relics[i]), !up);
            plan.bell.get(i).forEach(p -> put(level, site.toWorld(p), up));
        }
        lamps(level, site, plan, s);
    }

    private static void put(ServerLevel level, BlockPos pos, boolean there) {
        if (!level.isLoaded(pos)) {
            return;
        }
        final BlockState old = level.getBlockState(pos), metal = metal();
        if (there ? old.isAir() || old.is(ReefDungeon.water().getBlock()) : old == metal) {
            level.setBlock(pos, there ? metal : Blocks.AIR.defaultBlockState(), ReefWorks.QUIET);
        }
    }

    // --- The bell ---

    static void ring(ServerLevel level, ReefSite site, ReefData.State s) {
        toll(level, site);
        if (s.temple != 7 || s.rung || !s.drained()) {
            return;
        }
        s.rung = true;
        ReefData.get(level).setDirty();
        ReefScene.rings(level, site, site.toWorld(0, ReefDungeon.BELFRY + 6, 0));
        ReefWorks.refresh(level, site);
    }

    static void toll(ServerLevel level, ReefSite site) {
        final Vec3 at = site.point(0, ReefDungeon.BELFRY + 5.5, 0);
        level.playSound(null, at.x, at.y, at.z, SoundContent.TIDE_BELL.get(), SoundSource.BLOCKS, 8f, 0.6f);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 40, 1.8, 0.8, 1.8, 0.06);
    }
}
