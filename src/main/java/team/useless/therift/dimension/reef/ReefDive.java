package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.SoundContent;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Drowned room (the team, 30 December 2026: "ultra easy"): three valves, in three distant houses. The first starts the clock; if the other two do not follow,
 * they all release. Three indicators above the grate, and three rings on the middle pillar, tell how many are holding.
 */
final class ReefDive {
    /**
     * Enough to link the three houses by swimming well and without taking the wrong door, with one air pocket on the
     * way.
     */
    private static final int TIME = 640, TURNS = 3, LAST = 160;

    private static final class Dive {
        int held;
        final int[] turns = new int[3];
        long until;
    }

    private static final Map<ReefSite, Dive> DIVES = new HashMap<>();

    private ReefDive() {
    }

    static void clear() {
        DIVES.clear();
    }

    static void forget(ReefSite site) {
        DIVES.remove(site);
    }

    static void turn(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos pos, int i) {
        final Dive dive = DIVES.computeIfAbsent(site, k -> new Dive());
        if (s.dive || (dive.held >> i & 1) != 0) {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 1f);
            return;
        }
        ReefWorks.turn(level, pos);
        if (++dive.turns[i] < TURNS) {
            return;
        }
        if (dive.held == 0) {
            dive.until = level.getGameTime() + TIME;
        }
        dive.held |= 1 << i;
        if (dive.held == 7) {
            s.dive = true;
            ReefData.get(level).setDirty();
            ReefWorks.play(level, pos, SoundContent.PUZZLE_SOLVED.get(), 3f, 1f);
            DIVES.remove(site);
            ReefWorks.refresh(level, site);
            return;
        }
        ReefWorks.play(level, pos, SoundContent.PUZZLE_NOTE_3.get(), 3f, 0.8f + 0.2f * Integer.bitCount(dive.held));
        lamps(level, site, plan, s);
    }

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        final Dive dive = DIVES.get(site);
        if (dive == null || dive.held == 0) {
            return;
        }
        final long left = dive.until - level.getGameTime();
        final boolean over = left <= 0;
        // time can be heard: a beat, more pressing at the end
        if (over || left % (left < LAST ? 8 : 20) == 0) {
            for (ServerPlayer player : level.players()) {
                if (plan.wingOf(site.toLocal(player.blockPosition())) == 3) {
                    player.playNotifySound(over ? SoundContent.PUZZLE_WRONG.get() : SoundContent.PUZZLE_TURN.get(), net.minecraft.sounds.SoundSource.BLOCKS,
                            over ? 1.5f : 0.7f, over ? 0.7f : left < LAST ? 1.6f : 1.2f);
                }
            }
        }
        if (over) {
            for (BlockPos p : plan.diveValves) {
                ReefWorks.turn(level, site.toWorld(p));
            }
            DIVES.remove(site);
            lamps(level, site, plan, s);
        }
    }

    /** One indicator lit per valve that holds. */
    static void lamps(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        final Dive dive = DIVES.get(site);
        final int count = s.dive ? 3 : dive == null ? 0 : Integer.bitCount(dive.held);
        for (int i = 0; i < plan.diveLamps.size(); i++) {
            final BlockPos at = plan.diveLamps.get(i), pos = site.toWorld(at);
            final BlockState off = plan.state(plan.code(at)), on = team.useless.therift.dimension.content.DungeonContent.FAMILIES.get(team.useless.therift.dimension.content.DungeonContent.Theme.REEF).lamp().get().defaultBlockState(), wanted = (i < 3 ? i : (i - 3) / 4) < count ? on : off;
            if (level.isLoaded(pos)) {
                final BlockState old = level.getBlockState(pos);
                if (old != wanted && (old == on || old == off)) {
                    level.setBlock(pos, wanted, ReefWorks.QUIET);
                }
            }
        }
    }
}
