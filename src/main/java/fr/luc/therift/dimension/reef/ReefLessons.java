package fr.luc.therift.dimension.reef;

import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.entity.MossCrab;
import fr.luc.therift.dimension.entity.ReefCreatures;
import fr.luc.therift.dimension.entity.ReefShell;
import fr.luc.therift.dimension.entity.RollingBoulder;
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
import net.minecraft.world.phys.Vec3;

/**
 * Les quatre salles d'apprentissage : chaque mecanique du combat y est montree avant, en plus simple (regle de Luc pour tous les
 * donjons). Une vanne a fermer avant que l'eau monte ; deux vannes ; une boule a attirer dans un mur ; des crabes qui courent se
 * soigner dans des coquilles. Aucun texte ne dit quoi faire.
 */
public final class ReefLessons {
    /** Ticks par bloc d'eau, une vanne puis deux ; a quatre blocs, on recommence. */
    private static final int[] RISE = {80, 120};
    private static final int DEEP = 4, TURNS = 4, BOULDER_EVERY = 100, HINT_AFTER = 900, GONE = 200;

    private static final class Run {
        int ticks, depth, gone;
        final int[] turns = new int[2];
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

    private static List<ServerPlayer> inside(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && lesson.contains(site.toLocal(p.blockPosition()))).toList();
    }

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        for (int i = 0; i < 4; i++) {
            final ReefPlan.Lesson lesson = plan.lessons[i];
            if (lesson == null || (state.lessons >> i & 1) != 0) {
                continue;
            }
            final List<ServerPlayer> players = inside(level, site, lesson);
            final Run run = run(site, i);
            if (players.isEmpty()) {
                if (run.ticks > 0 && (i < 2 || ++run.gone > GONE)) {
                    reset(level, site, lesson, i, run);
                }
                continue;
            }
            run.gone = 0;
            run.ticks++;
            if (run.ticks > HINT_AFTER && run.ticks % 20 == 0) {
                hint(level, site, lesson);
            }
            switch (i) {
                case 0, 1 -> rise(level, site, lesson, i, run, players);
                case 2 -> boulder(level, site, lesson, run, players);
                default -> crabs(level, site, plan, state, lesson, run);
            }
        }
    }

    /** Quelques etincelles la ou regarder, jamais de texte. */
    private static void hint(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson) {
        for (BlockPos mark : lesson.marks()) {
            final Vec3 at = Vec3.atCenterOf(site.toWorld(mark));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 4, 0.6, 0.6, 0.6, 0.02);
        }
    }

    private static void reset(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson, int i, Run run) {
        if (run.depth > 0) {
            water(level, site, lesson, 1, run.depth, false);
        }
        for (UUID id : run.creatures) {
            final Entity entity = level.getEntity(id);
            if (entity != null) {
                entity.discard();
            }
        }
        RUNS.get(site)[i] = new Run();
    }

    private static void water(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson, int from, int to, boolean fill) {
        for (int x = lesson.min().getX(); x <= lesson.max().getX(); x++) {
            for (int z = lesson.min().getZ(); z <= lesson.max().getZ(); z++) {
                for (int k = from; k <= to; k++) {
                    ReefWorks.soak(level, site.toWorld(x, lesson.min().getY() + k - 1, z), fill);
                }
            }
        }
        ReefWorks.settle(level, site, lesson.min().offset(-1, -1, -1), lesson.max().offset(1, 1, 1));
    }

    private static void rise(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson, int i, Run run, List<ServerPlayer> players) {
        if (run.ticks % RISE[i] != 0) {
            return;
        }
        if (run.depth >= DEEP) {
            final Vec3 back = Vec3.atBottomCenterOf(site.toWorld(lesson.back()));
            for (ServerPlayer player : players) {
                player.teleportTo(back.x, back.y, back.z);
                player.resetFallDistance();
            }
            ReefWorks.play(level, site.toWorld(lesson.back()), SoundContent.PUZZLE_WRONG.get(), 2f, 0.8f);
            reset(level, site, lesson, i, run);
            return;
        }
        run.depth++;
        water(level, site, lesson, run.depth, run.depth, true);
        ReefWorks.play(level, site.toWorld(lesson.marks().getFirst()), SoundContent.LAKE_DRAIN.get(), 1.5f, 1.4f);
    }

    /** Une vanne des deux premieres salles ; faux si ce n'en est pas une. */
    static boolean useValve(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, BlockPos p, ServerPlayer player) {
        for (int i = 0; i < 2; i++) {
            final int mark = plan.lessons[i] == null ? -1 : plan.lessons[i].marks().indexOf(p);
            if (mark < 0) {
                continue;
            }
            final Run run = run(site, i);
            final BlockPos pos = site.toWorld(p);
            if ((state.lessons >> i & 1) != 0 || run.turns[mark] >= TURNS) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 1f);
                return true;
            }
            ReefWorks.turn(level, pos);
            if (++run.turns[mark] == TURNS) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_NOTE_3.get(), 2f, 1f);
                boolean all = true;
                for (int k = 0; k < plan.lessons[i].marks().size(); k++) {
                    all &= run.turns[k] >= TURNS;
                }
                if (all) {
                    solve(level, site, plan, state, i);
                }
            }
            return true;
        }
        return false;
    }

    private static void solve(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, int i) {
        final Run run = run(site, i);
        reset(level, site, plan.lessons[i], i, run);
        state.lessons |= 1 << i;
        ReefData.get(level).setDirty();
        ReefWorks.play(level, site.toWorld(plan.lessons[i].marks().getFirst()), SoundContent.PUZZLE_SOLVED.get(), 2.5f, 1f);
        ReefWorks.refresh(level, site);
    }

    // --- La boule ---

    private static void boulder(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson, Run run, List<ServerPlayer> players) {
        if (run.ticks % BOULDER_EVERY != 40) {
            return;
        }
        final ServerPlayer prey = players.get(level.random.nextInt(players.size()));
        final BlockPos mouth = lesson.marks().getFirst();
        final double x = Math.clamp(site.local(prey.position()).x, lesson.min().getX() + 1.5, lesson.max().getX() - 1.5);
        final double middle = (lesson.min().getZ() + lesson.max().getZ()) / 2.0;
        final int way = mouth.getZ() > middle ? -1 : 1;
        final Vec3 from = site.point(x, lesson.min().getY(), mouth.getZ()), to = site.point(x, lesson.min().getY(), way > 0 ? lesson.max().getZ() : lesson.min().getZ());
        RollingBoulder.launch(level, from, to);
        ReefWorks.play(level, site.toWorld(mouth), SoundContent.GUARDIAN_SLAM.get(), 1f, 0.7f);
    }

    /** La boule finit sa course ici : contre le mur fissure, il cede. */
    public static void struck(ServerLevel level, Vec3 at) {
        final ReefSite site = ReefSite.at((int) Math.floor(at.x), (int) Math.floor(at.z));
        if (site == null) {
            return;
        }
        final ReefPlan plan = ReefDungeon.plan(site);
        final ReefData.State state = ReefData.get(level).of(site);
        final Vec3 local = site.local(at);
        if ((state.lessons >> 2 & 1) == 0 && plan.gate("lesson2").stream().anyMatch(p -> Math.abs(p.getX() - local.x) < 1 && Math.abs(p.getZ() - local.z) < 3)) {
            solve(level, site, plan, state, 2);
        }
    }

    // --- Les crabes ---

    private static void crabs(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, ReefPlan.Lesson lesson, Run run) {
        if (run.creatures.isEmpty()) {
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
                // tombe dans le siphon : il revient, sinon la salle ne finirait jamais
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
