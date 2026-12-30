package fr.luc.therift.dimension.reef;

import fr.luc.therift.dimension.content.ParticleContent;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Les quatre salles d'apprentissage : chaque mecanique du combat y est montree avant, en plus simple (regle de Luc pour tous les
 * donjons). Une vanne a fermer avant que l'eau monte ; cinq chutes a fermer dans l'ordre ou elles
 * coulent ; une boule a attirer dans un mur ; des crabes qui courent se
 * soigner dans des coquilles. Aucun texte ne dit quoi faire, et rien ne montre la reponse. Salle vide : elle attend dans l'etat ou on
 * l'a laissee (demande de Luc, 28 decembre 2026) ; un autre joueur qui entre n'y change rien.
 */
public final class ReefLessons {
    /** Ticks par bloc d'eau, puis crans par vanne, dans les deux premieres salles ; a quatre blocs d'eau, on recommence. */
    private static final int[] RISE = {80, 120}, TURNS = {4, 1};
    private static final int DEEP = 4, BOULDER_EVERY = 120, GOAL_AFTER = 900;
    /** Une couche d'eau monte et descend par quarts de bloc ; ticks par quart quand la salle se vide. */
    private static final int STEPS = 4, DRAIN = 3;
    /** Salle des colonnes : temps entre deux chutes montrees, duree de chacune, silence avant de recommencer. */
    private static final int SHOW = 26, SHOWN = 18, PAUSE = 60;
    /** Absence a partir de laquelle on laisse aux creatures de la salle le temps de se recharger avant de les compter. */
    private static final int AWAY = 20, LOADING = 60;

    private static final class Run {
        int ticks, back;
        /** Hauteur d'eau, en quarts de bloc ; elle se vide. */
        int fill;
        boolean draining;
        /** Salle des colonnes : ordre des chutes, vannes deja fermees, et si la partie est lancee. */
        final List<Integer> order = new ArrayList<>();
        int closed, shown;
        boolean playing;
        /** Temps passe a chercher : contrairement a ticks, il continue quand la salle recommence. */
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
            if (players.isEmpty()) {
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
                case 0 -> rise(level, site, plan, i, run, players);
                case 1 -> columns(level, site, plan, run, players);
                case 2 -> boulder(level, site, lesson, run, players);
                default -> crabs(level, site, plan, state, lesson, run, players);
            }
        }
    }

    /** L'objectif, jamais la reponse : quelques etincelles sur la grille a ouvrir. Pas pour la boule, dont le mur fissure est la reponse. */
    private static void goal(ServerLevel level, ReefSite site, List<BlockPos> gate) {
        for (BlockPos p : gate) {
            final Vec3 at = Vec3.atCenterOf(site.toWorld(p));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.4, 0.4, 0.4, 0.01);
        }
    }

    /** La salle se vide peu a peu, avant de recommencer ou une fois reussie ; vrai tant que ce n'est pas fini. */
    private static boolean drain(ServerLevel level, ReefSite site, ReefPlan plan, int i, boolean solved) {
        final Run run = run(site, i);
        final ReefPlan.Lesson lesson = plan.lessons[i];
        if (solved && run.ticks == 0 && level.isLoaded(site.toWorld(lesson.min())) && level.isLoaded(site.toWorld(lesson.max()))) {
            // reussie avant un arret du serveur : il peut rester de l'eau
            run.ticks = 1;
            run.fill = DEEP * STEPS;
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
            }
        }
        return true;
    }

    /** Une couche de la salle : vide (0), a moitie remplie, ou pleine ({@link #STEPS}). */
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

    /** Fait couler les bouches de {@code mask}, du plafond jusqu'a la surface, et tarit les autres. */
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

    /** L'eau monte d'un quart de bloc a la fois ; vrai si la salle est pleine : tout le monde ressort et elle se vide. */
    private static boolean flood(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run, List<ServerPlayer> players) {
        final ReefPlan.Lesson lesson = plan.lessons[i];
        if (run.fill < DEEP * STEPS) {
            water(level, site, lesson, run.fill / STEPS, run.fill % STEPS + 1);
            if (run.fill++ % STEPS == 0) {
                ReefWorks.play(level, site.toWorld(lesson.marks().getFirst()), SoundContent.LAKE_DRAIN.get(), 1.5f, 1.4f);
            }
            return false;
        }
        final Vec3 back = Vec3.atBottomCenterOf(site.toWorld(lesson.back()));
        for (ServerPlayer player : players) {
            player.teleportTo(back.x, back.y, back.z);
            player.resetFallDistance();
        }
        ReefWorks.play(level, site.toWorld(lesson.back()), SoundContent.PUZZLE_WRONG.get(), 2f, 0.8f);
        restart(level, site, plan, i, run);
        run.order.clear();
        return true;
    }

    /** Tarit les chutes et vide la salle ; elle recommencera ensuite, ou restera vide si elle est reussie. */
    private static void restart(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run) {
        streams(level, site, plan, i, run, 0);
        run.draining = true;
        run.turns = run.closed = run.shown = 0;
        run.playing = false;
        run.ticks = 1;
    }

    /** Eau laissee par un arret du serveur en pleine epreuve. */
    private static void clean(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run) {
        if (run.ticks == 1 && run.fill == 0) {
            for (int k = 0; k < DEEP; k++) {
                water(level, site, plan.lessons[i], k, 0);
            }
            streams(level, site, plan, i, run, 0);
        }
    }

    private static void rise(ServerLevel level, ReefSite site, ReefPlan plan, int i, Run run, List<ServerPlayer> players) {
        clean(level, site, plan, i, run);
        if (run.ticks % (RISE[i] / STEPS) == 0 && flood(level, site, plan, i, run, players)) {
            return;
        }
        if (run.ticks % 5 == 0) {
            streams(level, site, plan, i, run, 15);
        }
    }

    /**
     * Les cinq chutes coulent l'une apres l'autre, chacune derriere sa colonne, et recommencent tant que personne ne touche une vanne. La
     * premiere vanne les ouvre toutes et l'eau monte : il faut les fermer dans l'ordre montre. Une erreur vide la salle et le montre de nouveau.
     */
    private static void columns(ServerLevel level, ReefSite site, ReefPlan plan, Run run, List<ServerPlayer> players) {
        clean(level, site, plan, 1, run);
        final int count = plan.spouts.get(1).size();
        if (run.order.isEmpty()) {
            for (int k = 0; k < count; k++) {
                run.order.add(level.random.nextInt(k + 1), k);
            }
        }
        if (run.playing) {
            if (run.ticks % (RISE[1] / STEPS) == 0 && flood(level, site, plan, 1, run, players)) {
                return;
            }
            if (run.ticks % 5 == 0) {
                streams(level, site, plan, 1, run, 31 & ~run.closed);
            }
            return;
        }
        final int time = run.shown++ % (SHOW * count + PAUSE), k = time / SHOW;
        if (k < count && time % SHOW == 1) {
            streams(level, site, plan, 1, run, 1 << run.order.get(k));
            ReefWorks.play(level, site.toWorld(plan.lessons[1].marks().get(run.order.get(k))), SoundContent.PUZZLE_NOTE_1.get(), 2f, 0.7f + 0.15f * k);
        } else if (time % SHOW == SHOWN || time == SHOW * count + 1) {
            streams(level, site, plan, 1, run, 0);
        }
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
            if ((state.lessons >> i & 1) != 0 || run.draining || i == 1 && (run.order.isEmpty() || (run.closed >> mark & 1) != 0)) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 1f);
                return true;
            }
            ReefWorks.turn(level, pos);
            if (i == 1) {
                if (mark != run.order.get(Integer.bitCount(run.closed))) {
                    ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 2f, 1f);
                    restart(level, site, plan, i, run);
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

    // --- La boule ---

    private static void boulder(ServerLevel level, ReefSite site, ReefPlan.Lesson lesson, Run run, List<ServerPlayer> players) {
        final int time = run.ticks % BOULDER_EVERY;
        if (time >= 15 && time < 40 && time % 5 == 0) {
            // elle gronde dans sa galerie avant de tomber
            final Vec3 dust = site.point(players.getFirst().isAlive() ? Math.clamp(site.local(players.getFirst().position()).x, lesson.min().getX() + 1.5, lesson.max().getX() - 1.5) : 0,
                    lesson.marks().getFirst().getY(), lesson.marks().getFirst().getZ());
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, fr.luc.therift.dimension.content.ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()),
                    dust.x, dust.y, dust.z, 14, 1, 0.3, 0.3, 0.05);
            ReefWorks.play(level, site.toWorld(lesson.marks().getFirst()), SoundContent.GUARDIAN_STEP.get(), 1.6f, 0.6f);
        }
        if (time != 40) {
            return;
        }
        final ServerPlayer prey = players.get(level.random.nextInt(players.size()));
        final BlockPos mouth = lesson.marks().getFirst();
        final double x = Math.clamp(site.local(prey.position()).x, lesson.min().getX() + 1.5, lesson.max().getX() - 1.5);
        final double middle = (lesson.min().getZ() + lesson.max().getZ()) / 2.0;
        final int way = mouth.getZ() > middle ? -1 : 1;
        final Vec3 from = site.point(x, lesson.min().getY(), mouth.getZ()), to = site.point(x, lesson.min().getY(), way > 0 ? lesson.max().getZ() : lesson.min().getZ());
        RollingBoulder.launch(level, from, to, mouth.getY() - lesson.min().getY());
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

    private static void crabs(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, ReefPlan.Lesson lesson, Run run, List<ServerPlayer> players) {
        if (run.back > 0 && (!run.creatures.isEmpty() || players.stream().allMatch(p -> p.tickCount < LOADING))) {
            return;
        }
        if (run.creatures.isEmpty()) {
            // celles d'avant un redemarrage du serveur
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
