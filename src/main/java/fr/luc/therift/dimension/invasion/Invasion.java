package fr.luc.therift.dimension.invasion;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.content.InvasionContent;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.RiftPulse;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.dungeon.DungeonRules;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.progress.Milestones;
import fr.luc.therift.dimension.rift.RiftVoice;
import fr.luc.therift.dimension.temple.Temple;
import fr.luc.therift.dimension.town.Town;
import fr.luc.therift.dimension.village.Quarter;
import fr.luc.therift.dimension.village.QuarterServices;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Invasions du village (demande de Luc, 29 decembre 2026) : les monstres des biomes captifs veulent etendre leur territoire. Une fois la forge
 * rallumee, une phase sombre sur quelques-unes, si un joueur est au village, des failles s'ouvrent autour d'un quartier. A chaque vague, un
 * porteur vient planter une greffe en son coeur : arrachee a temps, rien n'est perdu ; sinon le quartier est pris, ses gardes s'installent, et on
 * peut le reprendre quand on veut (choix de Luc). Le dirigeable n'est jamais pris. Rien d'indispensable a l'aventure n'est en jeu.
 * <p>
 * Les cristaux ({@link Attacker#hunts}) n'ont pas de but au village : leurs monstres vont droit aux joueurs. Un joueur tue n'est plus poursuivi ; tous
 * tues, la chasse est finie, sans autre perte.
 */
public final class Invasion {
    /** Alerte avant la premiere vague, sans guet puis avec ; repit entre deux vagues ; au-dela, la faille reprend les derniers. */
    private static final int ALERT = 600, WATCHED_ALERT = 2400, SHORT_ALERT = 200, GAP = 1000, REST = 160, LIMIT = 9000;
    /** Une greffe plantee prend le quartier apres ce delai. */
    private static final int GROWS = 900;
    /** Village sans defenseur pendant ce temps : abandonne. */
    private static final int DESERTED = 600;
    /** Repit apres la forge rallumee. */
    private static final int GRACE = 12_000;
    /** Pas a faire entre une breche et le coeur du quartier. */
    static final int NEAREST = 28, FARTHEST = 54;
    private static final int SPAWN_EVERY = 12, SHUT_AFTER = 50, FIELD_EVERY = 200;
    /** Chasse : chemin refait plus souvent, la proie bouge ; un chasseur sans proie en vue depuis ce temps est rapproche par la faille. */
    private static final int TRACK_EVERY = 60, LOST = 400;
    /** Autour du dirigeable ; le marche et la carriere en depassent, d'ou {@link #inVillage}. */
    private static final double VILLAGE = 125;
    static final int MOST_PLAYERS = 4;
    /** Monstres en plus : par defenseur au-dela du premier, a l'attaque puis parmi les gardes ; par donjon battu de plus que prevu. */
    private static final double PER_PLAYER = 0.5, GUARDS_PER_PLAYER = 0.25, PER_DUNGEON = 0.1;
    private static final TicketType<BlockPos> TICKET = TicketType.create("therift_invasion", BlockPos::compareTo, 60);

    private record Arrival(Attacker.Unit unit, boolean carrier, int rift) {
    }

    /** L'attaque en cours ; non sauvegardee : un arret du serveur l'annule. */
    private static final class Attack {
        final Quarter quarter;
        final Attacker attacker;
        final long begins;
        final boolean forced;
        final Set<UUID> defenders = new HashSet<>();
        final Set<UUID> alive = new HashSet<>();
        /** Chasse : joueurs deja tues ; derniere heure ou chaque chasseur etait pres d'une proie. */
        final Set<UUID> felled = new HashSet<>();
        final Map<UUID, Long> contact = new HashMap<>();
        final List<InvasionRift> rifts = new ArrayList<>();
        final Deque<Arrival> arriving = new ArrayDeque<>();
        FlowField field;
        @Nullable
        FlowField fresh;
        /** Vagues deja lancees. */
        int wave;
        long nextWave, nextSpawn, plantedAt, announced;
        /** La breche s'est gonflee pour le prochain monstre. */
        boolean swollen;
        int deserted;
        /** Defenseurs actifs et dernier donjon battu, mesures a chaque vague. */
        int players = 1, progress;

        Attack(Quarter quarter, Attacker attacker, long begins, boolean forced, FlowField field) {
            this.quarter = quarter;
            this.attacker = attacker;
            this.begins = begins;
            this.forced = forced;
            this.field = field;
        }
    }

    @Nullable
    private static Attack attack;
    /** Une seule chance par phase sombre. */
    private static long rolled = -1;

    private Invasion() {
    }

    public static void register() {
        InvasionMusic.register();
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level)) {
                tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, Invasion::onJoin);
        NeoForge.EVENT_BUS.addListener(Invasion::onHurt);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (CanPlayerSleepEvent event) -> {
            if (attack != null && event.getProblem() == null && RiftWorld.isRift(event.getLevel()) && inVillage(event.getEntity())) {
                event.setProblem(Player.BedSleepingProblem.NOT_SAFE);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (LivingDropsEvent event) -> event.setCanceled(event.isCanceled() || Invader.worthless(event.getEntity())));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (LivingExperienceDropEvent event) -> event.setCanceled(event.isCanceled() || Invader.worthless(event.getEntity())));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> District.forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> District.forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> District.forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
            final ServerLevel rift = event.getServer().getLevel(RiftWorld.LEVEL);
            if (rift != null && attack != null) {
                end(rift);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            attack = null;
            rolled = -1;
            Siege.clear();
            District.clear();
            Defenders.clear();
            Occupation.clear();
        });
    }

    // ------------------------------------------------------------------ lu ailleurs

    /** Ce quartier rend-il son service ? */
    public static boolean isFree(ServerLevel level, String quarter) {
        return !InvasionData.get(level).held.containsKey(quarter);
    }

    static District.Status statusOf(ServerLevel level, Quarter quarter) {
        final InvasionData data = InvasionData.get(level);
        final InvasionData.Hold hold = data.held.get(quarter.id());
        final boolean rebuilt = Town.isRebuilt(level, quarter.id());
        final int wait = QuarterServices.wait(level, quarter);
        if (hold != null && !hold.freed) {
            final BlockState graft = RiftWorld.here(level, hold.graft) ? level.getBlockState(hold.graft) : Blocks.AIR.defaultBlockState();
            final boolean bare = graft.is(InvasionContent.GRAFT.get()) && graft.getValue(GraftBlock.HOLD) == GraftBlock.Hold.BARE;
            return new District.Status(bare ? District.State.EXPOSED : District.State.TAKEN, hold.attacker, 0, 0, Math.round(hold.life * 100) / 100f, hold.graft, false, 0, rebuilt);
        }
        final Attack a = attack;
        // la Reine ne vise pas un quartier, mais les joueurs
        if (a != null && a.quarter == quarter && !a.attacker.hunts()) {
            if (data.planted != null) {
                return new District.Status(District.State.CAPTURING, a.attacker, a.plantedAt, a.plantedAt + GROWS, 0, data.planted, false, 0, rebuilt);
            }
            if (a.wave > 0) {
                return new District.Status(District.State.ATTACKED, a.attacker, 0, 0, a.wave, a.field.goal, false, 0, rebuilt);
            }
            if (a.forced || QuarterServices.works(level, QuarterServices.LOOKOUT)) {
                return new District.Status(District.State.ALERT, a.attacker, a.announced, a.begins, 0, quarter.heart(), wait == 0, Math.max(0, wait), rebuilt);
            }
        }
        return new District.Status(District.State.CALM, null, 0, 0, 0, quarter.heart(), wait == 0, Math.max(0, wait), rebuilt);
    }

    /** La Reine fait chasser les joueurs : aucun quartier n'est vise. */
    public static boolean hunting() {
        return attack != null && attack.attacker.hunts();
    }

    public static boolean isInvader(Entity entity) {
        final Invader.Role role = Invader.role(entity);
        return role != null && role != Invader.Role.FLEEING;
    }

    /** Quartier vise en ce moment, des l'alerte. */
    @Nullable
    public static Quarter target() {
        return attack == null ? null : attack.quarter;
    }

    @Nullable
    static FlowField field() {
        return attack == null || attack.wave == 0 ? null : attack.field;
    }

    static boolean owns(InvasionRift rift) {
        return attack != null && attack.rifts.contains(rift) || Siege.owns(rift);
    }

    @Nullable
    static BlockPos mouth() {
        return attack == null || attack.rifts.isEmpty() ? null : BlockPos.containing(attack.rifts.getFirst().mouth());
    }

    public static boolean inVillage(Entity entity) {
        return entity.getY() > RiftWorld.VILLAGE.getY() - 50 && (entity.position().subtract(Vec3.atCenterOf(RiftWorld.VILLAGE)).horizontalDistance() < VILLAGE
                || Quarter.all().stream().anyMatch(q -> q.area().inflate(24).contains(entity.position())));
    }

    private static List<ServerPlayer> defenders(ServerLevel level) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && inVillage(p)).toList();
    }

    // ------------------------------------------------------------------ quand

    private static void tick(ServerLevel level) {
        final InvasionData data = InvasionData.get(level);
        final long now = level.getGameTime();
        if (now % 20 == 0) {
            Defenders.look(level, now);
            if (!DimensionConfig.INVASION_ENABLED.get()) {
                peace(level, data);
            }
        }
        if (attack != null) {
            fight(level, data, attack, now);
        } else {
            if (data.planted != null && RiftWorld.settled(level, data.planted.getX() >> 4, data.planted.getZ() >> 4)) {
                // le serveur s'est arrete en pleine attaque
                removeGraft(level, data);
            }
            if (now % 20 == 0) {
                watch(level, data, now);
            }
        }
        if (now % 20 == 0) {
            data.held.forEach((id, hold) -> Siege.watch(level, id, hold));
        }
        Siege.tick(level);
        Occupation.tick(level, data);
        District.tick(level);
    }

    /** Invasions coupees dans la configuration, meme en pleine partie : l'attaque s'arrete et les quartiers pris sont rendus, sans recompense. */
    private static void peace(ServerLevel level, InvasionData data) {
        if (attack != null) {
            TheRift.LOGGER.info("Invasions desactivees : attaque arretee");
            stop(level);
        }
        for (Map.Entry<String, InvasionData.Hold> e : data.held.entrySet()) {
            final BlockPos graft = e.getValue().graft;
            // quartier hors de portee : rendu a l'approche d'un joueur
            if (!e.getValue().freed && RiftWorld.settled(level, graft.getX() >> 4, graft.getZ() >> 4) && level.areEntitiesLoaded(ChunkPos.asLong(graft))) {
                giveBack(level, data, e.getKey(), e.getValue());
            }
        }
    }

    private static void watch(ServerLevel level, InvasionData data, long now) {
        if (!DimensionConfig.INVASION_ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL || !Temple.isForgeLit(level) || !QuarterServices.built(level)) {
            return;
        }
        final long gap = Math.round(DimensionConfig.INVASION_MINUTES.get() * 1200);
        if (data.last == 0) {
            // negatif dans un monde jeune ; 0 veut dire jamais vu
            data.last = now - gap + GRACE == 0 ? 1 : now - gap + GRACE;
            data.setDirty();
        }
        // l'alerte tombe juste avant la phase sombre
        final int left = RiftPulse.untilChange(level), alert = QuarterServices.works(level, QuarterServices.LOOKOUT) ? WATCHED_ALERT : ALERT;
        final long cycle = Math.floorDiv(RiftPulse.time(level), RiftPulse.PERIOD);
        if (now < data.last + gap || !RiftPulse.lit(level) || left > alert || left < alert / 2 || rolled == cycle) {
            return;
        }
        final List<ServerPlayer> here = Defenders.ready(level, defenders(level));
        if (here.isEmpty() || here.stream().anyMatch(p -> !RiftVoice.free(p))) {
            return;
        }
        rolled = cycle;
        final Attacker attacker = Attacker.against(here);
        if (attacker != null && level.random.nextDouble() < DimensionConfig.INVASION_CHANCE.get()) {
            final List<Quarter> free = new ArrayList<>(Quarter.all().stream().filter(q -> isFree(level, q.id()) && (attacker.hunts() ? Town.exposed(level, "gardens") : Town.exposed(level, q.id()))).toList());
            if (attacker.hunts()) {
                // la ou sont les joueurs
                final BlockPos prey = here.get(level.random.nextInt(here.size())).blockPosition();
                free.sort(Comparator.comparingDouble(q -> q.heart().distSqr(prey)));
            }
            while (!free.isEmpty() && !begin(level, free.remove(attacker.hunts() ? 0 : level.random.nextInt(free.size())), attacker, left, false)) {
                // ile pas encore a jour a cet endroit, ou coeur mure : un autre
            }
        }
    }

    /** Lance l'alerte ; faux si l'on ne peut pas venir a pied au coeur du quartier. */
    private static boolean begin(ServerLevel level, Quarter quarter, Attacker attacker, int alert, boolean forced) {
        final BlockPos goal = goal(level, quarter);
        if (goal == null) {
            TheRift.LOGGER.info("Invasion : quartier {} inaccessible", quarter.id());
            return false;
        }
        attack = new Attack(quarter, attacker, level.getGameTime() + alert, forced, new FlowField(level, goal));
        if (!attacker.hunts()) {
            Occupation.prepare(level, quarter);
        }
        attack.announced = level.getGameTime();
        TheRift.LOGGER.info("Invasion : {} vise {} dans {} s", attacker, quarter.id(), alert / 20);
        return true;
    }

    /** Le coeur ; occupe, la place degagee la plus proche. */
    @Nullable
    private static BlockPos goal(ServerLevel level, Quarter quarter) {
        // jamais sur un rail ni une plante : la greffe prendrait sa place, et il ne serait pas rendu
        final Predicate<BlockPos> fits = p -> FlowField.standable(level, p) && level.getBlockState(p).isAir() && FlowField.roomy(level, p, 400);
        return fits.test(quarter.heart()) ? quarter.heart() : BlockPos.findClosestMatch(quarter.heart(), 6, 3, fits).map(BlockPos::immutable).orElse(null);
    }

    // ------------------------------------------------------------------ l'attaque

    private static void fight(ServerLevel level, InvasionData data, Attack a, long now) {
        if (now % 20 == 0) {
            level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(a.quarter.heart()), 6, a.quarter.heart());
        }
        if (a.attacker.hunts() && a.wave > 0) {
            level.players().stream().filter(p -> p.isDeadOrDying() && a.defenders.contains(p.getUUID())).forEach(p -> a.felled.add(p.getUUID()));
        }
        final List<ServerPlayer> here = a.attacker.hunts() ? prey(level, a) : defenders(level);
        paths(level, a, here, now);
        here.forEach(p -> a.defenders.add(p.getUUID()));
        if (a.rifts.isEmpty() && a.field.done()) {
            announce(level, a);
        }
        if (now < a.begins) {
            if (!a.forced && now % 20 == 0 && Defenders.ready(level, here).isEmpty() && (a.deserted += 20) > DESERTED / 2) {
                // parti, entre dans un donjon ou absent de son clavier avant le debut : ce sera pour une autre fois
                cancel(level);
            }
            return;
        }
        if (a.wave == 0) {
            a.deserted = 0;
            data.count++;
            data.last = now;
            data.setDirty();
            InvasionMusic.fight(level, a.attacker);
            launch(level, a, here, now);
        }
        if (!a.felled.isEmpty() && here.isEmpty()) {
            hunted(level, a);
            return;
        }
        if (!a.forced || !a.defenders.isEmpty()) {
            a.deserted = here.isEmpty() ? a.deserted + 1 : 0;
        }
        if (a.deserted > DESERTED) {
            if (a.attacker.hunts() || a.defenders.stream().noneMatch(id -> level.getServer().getPlayerList().getPlayer(id) != null)) {
                cancel(level);
            } else {
                lose(level, data, a);
            }
            return;
        }
        spawn(level, a, now);
        a.alive.removeIf(id -> !(level.getEntity(id) instanceof Mob mob) || !mob.isAlive() || fallen(level, mob));
        if (data.planted != null && planted(level, data, a, now)) {
            return;
        }
        if (a.attacker.hunts() && now % 10 == 0) {
            hunt(level, a, here, now);
        }
        final boolean calm = a.alive.isEmpty() && a.arriving.isEmpty();
        if (a.wave < Attacker.WAVES) {
            if (calm) {
                a.nextWave = Math.min(a.nextWave, now + REST);
            }
            if (now >= a.nextWave) {
                launch(level, a, here, now);
            }
        } else if (calm && data.planted == null || now > a.begins + LIMIT) {
            if (data.planted == null) {
                repel(level, a);
            }
        }
    }

    /** Ceux que la Reine fait chasser : ni deja tues, ni a l'abri d'un donjon. */
    private static List<ServerPlayer> prey(ServerLevel level, Attack a) {
        return defenders(level).stream().filter(p -> !a.felled.contains(p.getUUID()) && !DungeonRules.holds(level, p.blockPosition())).toList();
    }

    /** Chaque chasseur vise la proie la plus proche, meme sans la voir. */
    private static void hunt(ServerLevel level, Attack a, List<ServerPlayer> prey, long now) {
        a.contact.keySet().retainAll(a.alive);
        for (UUID id : a.alive) {
            if (!(level.getEntity(id) instanceof Mob mob)) {
                continue;
            }
            final ServerPlayer nearest = prey.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            final LivingEntity target = mob.getTarget();
            // un joueur deja tue qui revient se battre s'expose de lui-meme
            if (target == null || !target.isAlive() || a.felled.contains(target.getUUID()) && mob.getLastHurtByMob() != target) {
                mob.setTarget(nearest);
            }
            if (nearest == null || mob.distanceToSqr(nearest) < 256 && mob.getSensing().hasLineOfSight(nearest)) {
                a.contact.put(id, now);
            } else if (now - a.contact.computeIfAbsent(id, key -> now) > LOST) {
                final BlockPos near = a.field.goal.closerThan(nearest.blockPosition(), 8) ? a.field.pick(level.random, 5, 12) : mob.isNoGravity() ? aloft(level, nearest) : null;
                if (near != null) {
                    a.contact.put(id, now);
                    Invader.leap(mob, near);
                }
            }
        }
    }

    /** Proie perchee ou l'on ne vient pas a pied : une case d'air pres d'elle, d'ou on la voit. */
    @Nullable
    private static BlockPos aloft(ServerLevel level, ServerPlayer prey) {
        for (int i = 0; i < 24; i++) {
            final BlockPos p = prey.blockPosition().offset(level.random.nextInt(13) - 6, level.random.nextInt(5), level.random.nextInt(13) - 6);
            if (RiftWorld.here(level, p) && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.clip(new ClipContext(Vec3.atCenterOf(p),
                    prey.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, prey)).getType() == HitResult.Type.MISS) {
                return p;
            }
        }
        return null;
    }

    /** Toutes les proies sont tombees : la Reine a ce qu'elle voulait. */
    private static void hunted(ServerLevel level, Attack a) {
        TheRift.LOGGER.info("Chasse finie : {} joueur(s) tue(s)", a.felled.size());
        InvasionMusic.over(level, false);
        end(level);
        tell(level, "invasion_hunted");
    }

    private static boolean fallen(ServerLevel level, Mob mob) {
        if (mob.getY() < RiftWorld.VILLAGE.getY() - 60) {
            mob.discard();
            return true;
        }
        return false;
    }

    /** Les joueurs batissent et creusent pendant l'attaque : le chemin est refait sans cesse. */
    private static void paths(ServerLevel level, Attack a, List<ServerPlayer> here, long now) {
        if (!a.field.done()) {
            a.field.advance();
        } else if (a.fresh != null) {
            a.fresh.advance();
            if (a.fresh.done()) {
                if (a.fresh.size() > 30) {
                    a.field = a.fresh;
                }
                a.fresh = null;
            }
        } else if (a.attacker.hunts() && a.wave > 0) {
            if (now % TRACK_EVERY == 0 && !here.isEmpty()) {
                final BlockPos at = here.get((int) (now / TRACK_EVERY % here.size())).blockPosition();
                BlockPos.findClosestMatch(at, 3, 5, p -> FlowField.standable(level, p)).ifPresent(p -> a.fresh = new FlowField(level, p.immutable()));
            }
        } else if (now % FIELD_EVERY == 0 && InvasionData.get(level).planted == null) {
            a.fresh = new FlowField(level, a.field.goal);
        }
    }

    private static void announce(ServerLevel level, Attack a) {
        crack(level, a);
        final boolean watched = QuarterServices.works(level, QuarterServices.LOOKOUT);
        QuarterServices.ring(level);
        tell(level, watched ? "invasion_alert_side" : "invasion_alert", a.quarter.displayName());
        sound(level, a.quarter.heart(), SoundContent.REEF_GONG.get(), 8, 0.7f);
        InvasionMusic.alert(level, a.attacker, a.begins);
    }

    /** Une breche de plus, dans un endroit degage d'ou l'on vient a pied, tournee vers la rue ({@link BreachSite}). */
    private static void crack(ServerLevel level, Attack a) {
        final List<Vec3> taken = a.rifts.stream().map(InvasionRift::position).toList();
        BreachSite site = null;
        for (int least = NEAREST; least > 0 && site == null; least -= 12) {
            site = BreachSite.find(level, a.field.outskirts(least, FARTHEST), p -> Vec3.atBottomCenterOf(a.field.ahead(p, 12)), taken, level.random);
        }
        if (site != null) {
            a.rifts.add(InvasionRift.crack(level, site.floor(), site.yaw(), a.attacker));
            TheRift.LOGGER.info("Breche en {}, defaut {}", site.floor(), site.flaw());
        }
    }

    private static void launch(ServerLevel level, Attack a, List<ServerPlayer> here, long now) {
        final int number = a.wave++;
        final List<ServerPlayer> ready = Defenders.ready(level, here);
        if (!ready.isEmpty()) {
            a.players = Math.min(ready.size(), MOST_PLAYERS);
            a.progress = Defenders.progress(ready);
        }
        final int many = a.players;
        if (number > 0 && (number == Attacker.WAVES - 1 || many >= 3)) {
            crack(level, a);
        }
        if (a.rifts.isEmpty()) {
            crack(level, a);
        }
        a.rifts.forEach(InvasionRift::open);
        final List<Attacker.Unit> units = a.attacker.wave(number);
        // la toute premiere attaque d'un monde est plus legere
        final int size = Math.max(2, (int) Math.round(units.size() * (1 + Town.drawn(level)) * (1 + PER_PLAYER * (many - 1)) * (1 + PER_DUNGEON * a.attacker.excess(a.progress))
                * (InvasionData.get(level).count <= 1 ? 0.7 : 1)));
        final int carriers = many >= 3 ? 2 : 1;
        for (int i = 0, given = 0; i < size; i++) {
            final Attacker.Unit unit = units.get(i % units.size());
            final boolean carrier = !a.attacker.hunts() && unit.walks() && given < carriers;
            given += carrier ? 1 : 0;
            a.arriving.add(new Arrival(unit, carrier, i));
        }
        // le porteur sort au milieu des siens
        for (int i = 0; !a.attacker.hunts() && i < carriers && a.arriving.size() > 2; i++) {
            a.arriving.addLast(a.arriving.pollFirst());
            if (i == 0) {
                a.arriving.addLast(a.arriving.pollFirst());
            }
        }
        a.nextWave = now + GAP;
        a.nextSpawn = now + (number == 0 ? 50 : 20);
        sound(level, a.quarter.heart(), SoundContent.TIDE_BELL.get(), 6, 0.55f + 0.1f * number);
    }

    private static void spawn(ServerLevel level, Attack a, long now) {
        if (a.arriving.isEmpty() && now == a.nextSpawn + SHUT_AFTER) {
            // tous dehors : elles se referment jusqu'a la prochaine vague
            a.rifts.forEach(InvasionRift::rest);
        }
        if (a.arriving.isEmpty() || now < a.nextSpawn || a.rifts.isEmpty()) {
            return;
        }
        final Arrival next = a.arriving.peek();
        final InvasionRift rift = a.rifts.get(next.rift % a.rifts.size());
        if (next.unit.walks() && !a.swollen) {
            if (rift.ready()) {
                rift.swell();
                a.swollen = true;
                a.nextSpawn = now + InvasionRift.SWELL;
            }
            return;
        }
        a.swollen = false;
        a.arriving.poll();
        a.nextSpawn = now + SPAWN_EVERY;
        // celle qui ne marche pas surgit a portee du coeur
        final BlockPos near = next.unit.walks() ? null : a.field.pick(level.random, 6, 14);
        final Mob mob = create(level, next.unit, near == null ? rift.mouth() : Vec3.atBottomCenterOf(near), rift.getYRot());
        if (mob == null) {
            return;
        }
        if (near == null) {
            final Vec3 at = rift.birth(mob);
            mob.moveTo(at.x, at.y, at.z, rift.getYRot(), 0);
        }
        Invader.enlist(mob, a.quarter.id(), a.attacker.hunts() ? Invader.Role.HUNTER : next.carrier ? Invader.Role.CARRIER : Invader.Role.FIGHTER, null);
        Invader.strengthen(mob, a.attacker.excess(a.progress));
        if (level.addFreshEntity(mob)) {
            a.alive.add(mob.getUUID());
            if (near == null) {
                rift.emerge(mob);
            } else {
                level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), mob.getX(), mob.getY() + 0.8, mob.getZ(), 14, 0.5, 0.6, 0.5, 0.05);
            }
            sound(level, mob.blockPosition(), SoundEvents.CHORUS_FLOWER_GROW, 1.5f, 0.6f);
        }
    }

    @Nullable
    static Mob create(ServerLevel level, Attacker.Unit unit, Vec3 at, float yaw) {
        final Mob mob = unit.type().get().create(level);
        if (mob != null) {
            mob.moveTo(at.x, at.y, at.z, yaw, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
        }
        return mob;
    }

    // ------------------------------------------------------------------ la greffe

    static BlockState graft(Attacker attacker, GraftBlock.Hold hold) {
        return InvasionContent.GRAFT.get().defaultBlockState().setValue(GraftBlock.KIND, attacker).setValue(GraftBlock.HOLD, hold);
    }

    /** Un porteur a fini de planter ; faux tant qu'un joueur, ou un bloc, est dans la case. */
    static boolean plant(ServerLevel level, Mob carrier) {
        final Attack a = attack;
        if (a == null) {
            return false;
        }
        final InvasionData data = InvasionData.get(level);
        if (data.planted != null) {
            return true;
        }
        final BlockPos at = a.field.goal;
        if (!level.getBlockState(at).canBeReplaced()) {
            return false;
        }
        level.setBlock(at, graft(a.attacker, GraftBlock.Hold.YOUNG), Block.UPDATE_ALL);
        data.planted = at;
        data.setDirty();
        a.plantedAt = level.getGameTime();
        sound(level, at, SoundContent.REEF_GONG.get(), 6, 1.1f);
        return true;
    }

    /** La greffe pousse ; vrai si elle vient de prendre le quartier. */
    private static boolean planted(ServerLevel level, InvasionData data, Attack a, long now) {
        final BlockPos at = data.planted;
        if (!level.getBlockState(at).is(InvasionContent.GRAFT.get())) {
            uprooted(level, at);
            return false;
        }
        final long age = now - a.plantedAt;
        if (age >= GROWS) {
            lose(level, data, a);
            return true;
        }
        // de plus en plus vite : on entend et on voit de loin qu'il faut venir
        final int beat = age > GROWS * 2 / 3 ? 10 : age > GROWS / 3 ? 20 : 30;
        if (age % beat == 0) {
            for (int y = 1; y < 14; y += 2) {
                level.sendParticles(ParticleContent.HEART_FLARE.get(), at.getX() + 0.5, at.getY() + y, at.getZ() + 0.5, 1, 0.1, 0.4, 0.1, 0.01);
            }
            sound(level, at, SoundEvents.WARDEN_HEARTBEAT, 4, 0.7f + 0.5f * age / GROWS);
        }
        return false;
    }

    /** Un joueur vient de l'arracher. */
    static void uprooted(ServerLevel level, BlockPos pos) {
        final InvasionData data = InvasionData.get(level);
        burst(level, pos);
        if (pos.equals(data.planted)) {
            data.planted = null;
            data.setDirty();
            return;
        }
        data.held.forEach((id, hold) -> {
            if (!hold.freed && hold.graft.equals(pos)) {
                free(level, data, id, hold);
            }
        });
    }

    static void burst(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleContent.SAP_GLOW.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40, 0.4, 0.4, 0.4, 0.15);
        sound(level, pos, SoundEvents.CHORUS_FLOWER_DEATH, 2.5f, 0.6f);
    }

    private static void removeGraft(ServerLevel level, InvasionData data) {
        if (data.planted != null) {
            if (level.getBlockState(data.planted).is(InvasionContent.GRAFT.get())) {
                level.setBlock(data.planted, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            data.planted = null;
            data.setDirty();
        }
    }

    // ------------------------------------------------------------------ fins

    /** Referme tout ; la greffe d'un quartier perdu a deja change de statut. */
    private static void end(ServerLevel level) {
        final Attack a = attack;
        attack = null;
        if (a == null) {
            return;
        }
        a.rifts.forEach(InvasionRift::close);
        for (UUID id : a.alive) {
            final Entity mob = level.getEntity(id);
            if (mob != null) {
                Invader.vanish(mob);
            }
        }
        removeGraft(level, InvasionData.get(level));
    }

    private static void cancel(ServerLevel level) {
        TheRift.LOGGER.info("Invasion annulee : plus personne au village");
        InvasionMusic.stop(level);
        end(level);
    }

    private static void repel(ServerLevel level, Attack a) {
        end(level);
        TheRift.LOGGER.info("Invasion repoussee : {} contre {}", a.attacker, a.quarter.id());
        InvasionMusic.over(level, true);
        Town.repelled(level, a.quarter, a.attacker.hunts());
        tell(level, "invasion_repelled", a.quarter.displayName());
        sound(level, a.quarter.heart(), SoundEvents.PLAYER_LEVELUP, 3, 0.7f);
        for (UUID id : a.defenders) {
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player && player.isAlive() && player.level() == level && inVillage(player)) {
                reward(level, player.blockPosition(), player, a.attacker, false);
                Milestones.award(player, "adventure/" + a.attacker.getSerializedName() + "_repelled");
            }
        }
    }

    private static void lose(ServerLevel level, InvasionData data, Attack a) {
        final BlockPos at = a.field.goal;
        data.planted = null;
        end(level);
        TheRift.LOGGER.info("Quartier {} pris : {}", a.quarter.id(), a.attacker);
        InvasionMusic.over(level, false);
        Town.lost(level, a.quarter);
        tell(level, "invasion_lost", a.quarter.displayName());
        sound(level, at, SoundEvents.WITHER_SPAWN, 2, 0.6f);
        take(level, data, a.quarter, a.attacker, at, a.players, a.progress);
    }

    private static void take(ServerLevel level, InvasionData data, Quarter quarter, Attacker attacker, BlockPos heart, int players, int progress) {
        final BlockPos at = seat(level, quarter, heart);
        final InvasionData.Hold hold = new InvasionData.Hold(attacker, at.immutable());
        data.held.put(quarter.id(), hold);
        data.setDirty();
        Siege.begin(quarter.id());
        level.setBlock(at, graft(attacker, GraftBlock.Hold.GUARDED), Block.UPDATE_ALL);
        final FlowField around = new FlowField(level, at);
        around.advance(400);
        boolean leader = true;
        final List<Attacker.Unit> guards = attacker.guards();
        final int size = (int) Math.round(guards.size() * (1 + GUARDS_PER_PLAYER * (players - 1)));
        for (int i = 0; i < size; i++) {
            final Attacker.Unit unit = guards.get(i % guards.size());
            final BlockPos post = around.pick(level.random, 2, 8);
            final Mob mob = create(level, unit, Vec3.atBottomCenterOf(post == null ? at.above() : post), level.random.nextFloat() * 360);
            if (mob != null) {
                Invader.enlist(mob, quarter.id(), leader ? Invader.Role.LEADER : Invader.Role.GUARD, at);
                Invader.strengthen(mob, attacker.excess(progress));
                if (leader) {
                    attacker.lead(mob);
                    leader = false;
                }
                level.addFreshEntity(mob);
            }
        }
        Occupation.take(level, quarter, hold);
    }

    /** Le batiment ou l'envahisseur s'installe ; mure ou absent : la place du coeur. */
    private static BlockPos seat(ServerLevel level, Quarter quarter, BlockPos heart) {
        final Quarter.Stronghold hold = quarter.stronghold();
        if (hold == null || !RiftWorld.here(level, hold.graft()) || !level.getBlockState(hold.graft()).canBeReplaced()) {
            return heart;
        }
        if (level.getBlockState(heart).is(InvasionContent.GRAFT.get())) {
            level.setBlock(heart, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        return hold.graft();
    }

    /** Retire la greffe et ses gardes, puis laisse le decor revenir ; ni annonce ni recompense. */
    private static void giveBack(ServerLevel level, InvasionData data, String id, InvasionData.Hold hold) {
        if (level.getBlockState(hold.graft).is(InvasionContent.GRAFT.get())) {
            level.setBlock(hold.graft, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        final Quarter quarter = Quarter.byId(id);
        if (quarter != null) {
            level.getEntitiesOfClass(Mob.class, quarter.area().inflate(32), m -> Invader.belongs(m, id)).forEach(Invader::vanish);
        }
        Siege.begin(id);
        hold.freed = true;
        data.setDirty();
        TheRift.LOGGER.info("Invasions desactivees : quartier {} rendu ({} blocs)", id, hold.originals.size());
    }

    private static void free(ServerLevel level, InvasionData data, String id, InvasionData.Hold hold) {
        hold.freed = true;
        data.setDirty();
        TheRift.LOGGER.info("Quartier {} libere ({} blocs a rendre)", id, hold.originals.size());
        final Quarter quarter = Quarter.byId(id);
        if (quarter != null) {
            Town.freed(level, quarter);
            tell(level, "invasion_freed", quarter.displayName());
            Siege.rout(level, quarter, hold);
        }
        for (ServerPlayer player : defenders(level)) {
            if (player.position().closerThan(Vec3.atCenterOf(hold.graft), 40)) {
                reward(level, hold.graft, player, hold.attacker, true);
                Milestones.award(player, "adventure/quarter_freed");
            }
        }
    }

    private static void reward(ServerLevel level, BlockPos at, ServerPlayer player, Attacker attacker, boolean freed) {
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at))
                .withOptionalParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.CHEST);
        level.getServer().reloadableRegistries().getLootTable(attacker.reward(freed)).getRandomItems(params, stack -> {
            final ItemEntity item = new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, stack,
                    (level.random.nextDouble() - 0.5) * 0.2, 0.35, (level.random.nextDouble() - 0.5) * 0.2);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        });
    }

    // ------------------------------------------------------------------ divers

    /** Le decor pousse autour d'eux : ni un mur ni une chute ne doit tuer un garde, et surtout pas le chef, a la place des joueurs. */
    private static void onHurt(LivingIncomingDamageEvent event) {
        if (Invader.role(event.getEntity()) != null && (event.getSource().is(DamageTypes.IN_WALL) || event.getSource().is(DamageTypes.CRAMMING) || event.getSource().is(DamageTypes.FALL))) {
            event.setCanceled(true);
        }
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.loadedFromDisk() || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        final Invader.Role role = Invader.role(mob);
        if (role == null) {
            return;
        }
        if (role != Invader.Role.GUARD && role != Invader.Role.LEADER) {
            // reste d'une attaque terminee ; un envahisseur de l'attaque en cours, lui, retrouve ses buts
            if (attack == null || !attack.alive.contains(mob.getUUID())) {
                event.setCanceled(true);
                return;
            }
        } else if (InvasionData.get(level).held.entrySet().stream().noneMatch(e -> !e.getValue().freed && Invader.belongs(mob, e.getKey()))) {
            // son quartier a ete rendu pendant qu'il etait hors de portee
            event.setCanceled(true);
            return;
        }
        Invader.orders(mob);
    }

    private static void tell(ServerLevel level, String key, Object... args) {
        level.players().stream().filter(Invasion::inVillage).forEach(p -> NoticePayload.show(p, key, args));
    }

    private static void sound(ServerLevel level, BlockPos at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at, sound, SoundSource.HOSTILE, volume, pitch);
    }

    // ------------------------------------------------------------------ commandes

    static String status(ServerLevel level) {
        final InvasionData data = InvasionData.get(level);
        final StringBuilder out = new StringBuilder(DimensionConfig.INVASION_ENABLED.get() ? "" : "Invasions are turned off in the config\n").append("Forge lit: ").append(Temple.isForgeLit(level)).append(", attacks so far: ").append(data.count)
                .append(", last: ").append(data.last == 0 ? "never" : (level.getGameTime() - data.last) / 1200 + " min ago");
        final List<ServerPlayer> here = defenders(level), ready = Defenders.ready(level, here);
        out.append("\nDefenders: ").append(ready.size()).append(" ready of ").append(here.size()).append(" in the village, last dungeon ").append(Defenders.progress(ready));
        if (attack != null) {
            out.append("\nAttack: ").append(attack.attacker).append(" on ").append(attack.quarter.id()).append(", wave ").append(attack.wave).append('/').append(Attacker.WAVES)
                    .append(", ").append(attack.alive.size()).append(" alive, ").append(attack.arriving.size()).append(" coming, path cells ").append(attack.field.size())
                    .append(", sized for ").append(attack.players).append(" player(s), last dungeon ").append(attack.progress)
                    .append(attack.wave == 0 ? ", starts in " + (attack.begins - level.getGameTime()) / 20 + " s" : "")
                    .append(data.planted == null ? "" : ", graft planted " + (level.getGameTime() - attack.plantedAt) / 20 + " s ago");
        }
        for (Quarter q : Quarter.all()) {
            final InvasionData.Hold hold = data.held.get(q.id());
            out.append("\n- ").append(q.id()).append(" (").append(q.service()).append("): ").append(hold == null ? "free"
                    : (hold.freed ? "being restored, " : "taken by " + hold.attacker + ", ") + hold.originals.size() + " blocks changed");
        }
        data.held.forEach((id, hold) -> out.append(Siege.describe(level, id, hold)));
        return out.toString();
    }

    /** Pourquoi la commande est refusee, ou {@code null}. */
    @Nullable
    private static String refusal(ServerLevel level, Quarter quarter) {
        if (!DimensionConfig.INVASION_ENABLED.get()) {
            return "Invasions are turned off: set invasions.enabled = true in config/therift-dimension-server.toml";
        }
        if (attack != null) {
            return "An attack is already running on " + attack.quarter.id() + ": wait for its end, or /rift invasion stop";
        }
        final InvasionData.Hold hold = InvasionData.get(level).held.get(quarter.id());
        if (hold != null) {
            return quarter.id() + (hold.freed ? " is still being restored" : " is already taken: choose another quarter, or /rift invasion free " + quarter.id());
        }
        if (!RiftWorld.here(level, quarter.heart())) {
            return "The heart of " + quarter.id() + " is not loaded: come closer to " + quarter.heart().toShortString();
        }
        return goal(level, quarter) == null ? "The heart of " + quarter.id() + " cannot be reached on foot" : null;
    }

    @Nullable
    static String start(ServerLevel level, Quarter quarter, Attacker attacker) {
        final String refusal = refusal(level, quarter);
        if (refusal == null) {
            begin(level, quarter, attacker, SHORT_ALERT, true);
        }
        return refusal;
    }

    static void stop(ServerLevel level) {
        end(level);
        InvasionMusic.stop(level);
    }

    @Nullable
    static String seize(ServerLevel level, Quarter quarter, Attacker attacker) {
        final String refusal = refusal(level, quarter);
        final BlockPos at = refusal == null ? goal(level, quarter) : null;
        if (at == null) {
            return refusal;
        }
        final List<ServerPlayer> ready = Defenders.ready(level, defenders(level));
        take(level, InvasionData.get(level), quarter, attacker, at, Math.clamp(ready.size(), 1, MOST_PLAYERS), Defenders.progress(ready));
        return null;
    }

    static boolean release(ServerLevel level, String id) {
        final InvasionData data = InvasionData.get(level);
        final InvasionData.Hold hold = data.held.get(id);
        if (hold == null || hold.freed) {
            return false;
        }
        level.setBlock(hold.graft, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        final Quarter quarter = Quarter.byId(id);
        if (quarter != null) {
            level.getEntitiesOfClass(Mob.class, quarter.area().inflate(16), m -> Invader.belongs(m, id)).forEach(Invader::vanish);
        }
        free(level, data, id, hold);
        return true;
    }

    /** Tout rendre et tout oublier. */
    public static void reset(ServerLevel level) {
        end(level);
        InvasionMusic.stop(level);
        final InvasionData data = InvasionData.get(level);
        new ArrayList<>(data.held.keySet()).forEach(id -> release(level, id));
        data.last = 0;
        data.count = 0;
        QuarterServices.reset(level);
        Town.reset(level);
        rolled = -1;
        data.setDirty();
    }
}
