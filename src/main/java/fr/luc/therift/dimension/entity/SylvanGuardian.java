package fr.luc.therift.dimension.entity;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.network.ZonePayload;
import fr.luc.therift.dimension.content.WorkshopContent;
import fr.luc.therift.dimension.dungeon.ArenaTrial;
import fr.luc.therift.dimension.dungeon.CryptArena;
import fr.luc.therift.dimension.dungeon.DungeonSite;
import fr.luc.therift.dimension.dungeon.ForestArena;
import fr.luc.therift.dimension.dungeon.GuardianScene;
import fr.luc.therift.dimension.rift.RiftVoice;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Gardien sylvestre, boss du donjon de la foret petrifiee (combat valide par Luc le 24 decembre 2026). Son ecorce arrete
 * les trois quarts des coups ; son coeur s'ouvre 7 s apres deux attaques (ou 12 s de combat).
 * <p>
 * Phase 1 : coup de poing au sol, balayage, racines contre ceux qui restent loin. A 75 % puis 50 %, il s'enracine et devient
 * immortel jusqu'a ce qu'une enigme soit resolue dans une salle laterale ({@link ArenaTrial}). Entre les deux enigmes : aucun coup ne
 * porte ({@link #sealed}), seule une charge dans un pilier debout le blesse (quatre ou cinq) ; entre deux charges, au moins deux
 * autres attaques ; blocs qui tombent du plafond. Apres la seconde : larves, rochers, souffle dont seul un pilier protege, coeur ouvert
 * regulierement, jusqu'a sa mort (ordre des deux dernieres phases echange a la demande de Luc, 25 decembre 2026). {@link #phase} dit
 * comment il se bat (3 : par charges), {@link #stage} ou en est le combat. Aucun conseil a l'ecran, a la demande de Luc. L'arene se ferme 20 s apres son reveil. Chaque attaque s'annonce une seconde. Pas sauvegarde : {@link ForestArena} le remet,
 * endormi et a pleine vie, quand un joueur approche de l'arene.
 *
 * Match retour facultatif ({@link #awaken}, demande de Luc du 25 decembre 2026) : le meme, deux fois plus de vie, plus fort et plus
 * rapide, dans l'atelier oublie sous les cryptes ({@link CryptArena}), avec des attaques en plus (ondes a sauter, pluie de cristal,
 * etreinte, spirale de racines, triple charge, dalles electrifiees). Son coeur ne s'ouvre que si l'on coupe a temps les bobines qui
 * le rechargent ; a la fin, abattre un
 * golem charge pres d'une bobine la rallume, et il faut l'y faire foncer avant qu'elle s'eteigne.
 */
public class SylvanGuardian extends RiftMonster {
    public enum Action {
        SLEEP(0), WAKE(60), IDLE(0), SLAM(40), SWEEP(36), ROOTS(50), ROAR(40), EXHAUSTED(140), CHARGE(70), STUNNED(100),
        IMMORTAL(0),
        /** Eclats de cristal en eventail, en trois salves. */
        VOLLEY(48),
        /** Rocher lance en cloche. */
        HURL(40),
        /** Il rassemble la lumiere au milieu de l'arene, puis le souffle : a l'abri d'un pilier ou blesse. */
        GATHER(110), BURST(30),
        /** Match retour : trois ondes au sol, a sauter. */
        QUAKE(76),
        /** Match retour : des cristaux tombent sur les joueurs. */
        RAIN(80),
        /** Match retour : il attire a lui le joueur le plus loin, sauf derriere un pilier, puis frappe. */
        GRASP(46),
        /** Match retour : trois bras de racines tournent autour de lui. */
        SPIRAL(130),
        /** Match retour : les bobines le rechargent, intouchable, jusqu'a ce qu'on les coupe toutes. */
        RECHARGE(340),
        /** Match retour : une dalle sur deux se decharge, puis l'autre moitie. */
        OVERLOAD(100),
        /** Il marche vers le milieu de l'arene avant une attaque qui s'y tient. */
        RETURN(240),
        /** Pareil, deja intouchable : enigme ou bobines. */
        RETREAT(240);

        final int ticks;

        Action(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BYTE);
    /** Phase des charges dans une arene : plus rien ne l'atteint, sauf un pilier. */
    private static final EntityDataAccessor<Boolean> SEALED = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BOOLEAN);
    /** Match retour. */
    private static final EntityDataAccessor<Boolean> AWAKENED = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BOOLEAN);
    /** Match retour : vie et force en plus, part de vie d'un pilier (quatre ou cinq bobines sur huit), attaques avant une recharge. */
    private static final double AWAKENED_HEALTH = 1, AWAKENED_POWER = 0.4;
    /** Piliers detruits par ses charges, et leur repousse. */
    public final fr.luc.therift.dimension.dungeon.ArenaPillars pillars = new fr.luc.therift.dimension.dungeon.ArenaPillars();
    private static final float AWAKENED_PILLAR_COST = 0.055f, RECHARGE_HEAL = 0.06f;
    private static final int AWAKENED_STAMINA = 4, AWAKENED_TIRED_TICKS = 560, BROKEN_TICKS = 140, MAX_COILS = 2;
    /** Derniere phase du match retour : des mini golems charges, seuls capables de rallumer une bobine (demande de Luc, 26 decembre 2026). */
    private static final int MOST_GOLEMS = 5;
    /** Temps entre deux renforts, seul puis a quatre et plus ; pour un golem, il repart de zero quand l'un d'eux tombe (demande de Luc, 27 decembre 2026). */
    private static final int LARVAE_ALONE = 1000, LARVAE_TEAM = 600, GOLEM_ALONE = 180, GOLEM_TEAM = 120;
    private static final double GOLEM_REACH = 5;
    /** Bobines : temps pour couper celles qui le rechargent, et duree d'une bobine rallumee ; moins a plusieurs (demande de Luc, 26 decembre 2026). */
    private static final int RECHARGE_TICKS = 340, COIL_TICKS = 260, TICKS_PER_FIGHTER = 40, LEAST_RECHARGE = 220, LEAST_COIL = 180;
    /** Vitesse d'une onde au sol, en blocs par tick. */
    private static final double WAVE_SPEED = 0.65;
    /** Part de vie qu'un pilier lui coute : de 62 a 65 % jusqu'a la seconde enigme, a 50 %, quatre ou cinq piliers. */
    private static final float PILLAR_COST = 0.035f;
    /** Match retour : vie (part) ou commencent les phases 2 et 3. Un coup ne descend jamais plus bas avant le changement de phase. */
    private static final float[] AWAKENED_PHASES = {0.6f, 0.26f};
    /** Vie (part) qu'il reprend quand une enigme n'est pas resolue a temps. */
    private static final float TRIAL_HEAL = 0.1f;
    /** Ticks entre deux souffles, en phase 2 puis 3. */
    private static final int GATHER_EVERY = 700, LAST_GATHER_EVERY = 480;
    /** Part des degats qui traverse l'ecorce. */
    private static final float BARK = 0.25f;
    /** Part des degats d'un projectile sur le coeur ouvert (regle choisie par Luc, 26 decembre 2026). */
    private static final float SHOT = 0.5f;
    @Nullable
    private LivingEntity blocker;
    /** Vie (part) sous laquelle il ne descend pas avant l'enigme, et vie que l'enigme lui coute. */
    private static final float[] TRIALS = {0.75f, 0.5f};
    private static final float[] TRIAL_COST = {0.1f, 0.05f};
    /** Ticks entre le reveil et la fermeture de l'arene. */
    private static final int LOCK_TICKS = 400;
    /** Au plus tard, le coeur s'ouvre apres ce temps de combat. */
    private static final int TIRED_TICKS = 240;
    /** Premiere phase, plus exigeante (demande de Luc du 24 decembre 2026) : trois ou quatre attaques, puis 4 s de coeur ouvert (la derniere aussi). */
    private static final int FIRST_TIRED_TICKS = 460, FIRST_OPEN_TICKS = 80;
    private static final int LEAVE_TICKS = 600, DEATH_TICKS = 80;

    /** Fermeture de l'arene, dessinee comme le temps des enigmes ({@code client/BossBars}). */
    private final ServerBossEvent gate = new ServerBossEvent(Component.translatable("message.therift.arena_closing"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    /** Pour les progres : un combattant est mort, une recharge est allee au bout. */
    private boolean fallen, refilled;
    @Nullable
    private Vec3 home;
    private static final byte CRIT_EVENT = 71;
    /** Dernier coup critique recu : son tick et son auteur. */
    private int critTick = -100, critBy;
    /** Ticks de cinematique avant qu'il se leve, puis jusqu'au debut du combat. */
    private int intro, staged;
    private int locked, left, attacks, rest, alone, crowd = 1, nextLarvae, nextGolem, golemsLeft, lastSlow, awake, tired, trials, stage = 1, stamina = 3;
    /** Attaques depuis la derniere charge, prochain souffle, derniere attaque a distance. */
    private int calm, nextGather, lastRanged = -1;
    @Nullable
    private ArenaTrial trial;
    /** Ce qu'il fera une fois arrive au milieu. */
    private Action planned = Action.IDLE;
    private Vec3 heading = Vec3.ZERO;
    /** Match retour : rayon des ondes en cours et ceux qu'elles ont touches, charges qui restent, derniere attaque nouvelle. */
    private final java.util.Map<double[], Set<UUID>> waves = new java.util.LinkedHashMap<>();
    @Nullable
    private Action lastNew;
    @Nullable
    private Player prey;
    /** Salve suivante : la ou elle partira. */
    @Nullable
    private Vec3 aimed;
    private int rushes, hasLane = -20;
    /** Derniere phase du match retour : bobines rallumees et tick ou elles s'eteignent. */
    private final java.util.Map<Integer, Integer> coils = new java.util.HashMap<>();
    /** Client : tick du dernier changement d'action, pour l'animation. */
    private int changedAt;
    /** Client : action precedente. */
    private Action before = Action.SLEEP, shown = Action.SLEEP;

    public SylvanGuardian(EntityType<? extends SylvanGuardian> type, Level level) {
        super(type, level, new Voice(SoundContent.GUARDIAN_AMBIENT.get(), SoundContent.GUARDIAN_HURT_BARK.get(), SoundContent.GUARDIAN_DEATH.get(), 1f));
        xpReward = 200;
        setPersistenceRequired();
        bar.setPlayBossMusic(true);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, (byte) 0);
        builder.define(PHASE, (byte) 1);
        builder.define(SEALED, false);
        builder.define(AWAKENED, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            changedAt = tickCount;
            before = shown;
            shown = action();
        }
    }

    // --- Etat ---

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    /** Client : il est sonne parce que ses bobines viennent d'etre coupees. */
    public boolean unplugged() {
        return before == Action.RECHARGE;
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    public float since(float partial) {
        return tickCount - changedAt + partial;
    }

    /** Coeur decouvert : le seul moment ou les coups portent. */
    public boolean heartOpen() {
        final Action a = action();
        return !sealed() && (a == Action.EXHAUSTED || a == Action.STUNNED
                || phase() == 3 && a != Action.SLEEP && a != Action.WAKE && a != Action.IMMORTAL && a != Action.RETURN && a != Action.RETREAT);
    }

    /**
     * Aucun coup ne porte : la barre et les degats lisent la meme regle, sinon l'une dement l'autre (vu par Luc, 28 decembre 2026 : assomme par
     * une bobine, la barre reprenait sa couleur alors qu'il restait intouchable). Le rugissement annonce une phase : les coups de la precedente
     * s'arretent la.
     */
    private boolean untouchable() {
        return switch (action()) {
            case SLEEP, IMMORTAL, RECHARGE, RETREAT, ROAR -> true;
            default -> sealed() || phaseOver();
        };
    }

    /** Les coups ne portent plus, il faut le faire charger dans un pilier. */
    public boolean sealed() {
        return entityData.get(SEALED);
    }

    public boolean awakened() {
        return entityData.get(AWAKENED);
    }

    /** Version du match retour ; a appeler avant de le mettre dans le monde. */
    public void awaken() {
        entityData.set(AWAKENED, true);
        // pas d'enigme : les bobines les remplacent
        trials = TRIALS.length;
        stamina = AWAKENED_STAMINA;
        getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(new AttributeModifier(TheRift.id("awakened"),
                AWAKENED_HEALTH, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        getAttribute(Attributes.ATTACK_DAMAGE).addOrReplacePermanentModifier(new AttributeModifier(TheRift.id("awakened"),
                AWAKENED_POWER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        getAttribute(Attributes.MOVEMENT_SPEED).addOrReplacePermanentModifier(new AttributeModifier(TheRift.id("awakened"),
                0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        setHealth(getMaxHealth());
        bar.setName(getDisplayName());
        bar.setColor(BossEvent.BossBarColor.RED);
    }

    /** Pas de nom affiche au-dessus de lui : il est sur sa barre de vie. */
    @Override
    protected Component getTypeName() {
        return awakened() ? Component.translatable("entity.therift.sylvan_guardian_reactivated") : super.getTypeName();
    }

    private Telegraph zones(ServerLevel server) {
        return new Telegraph(server, this, home, radius());
    }

    /** Le levier vient de la remettre en marche. */
    public void start() {
        if (dormant() && level() instanceof ServerLevel server) {
            intro = GuardianScene.wake(server, this);
            if (intro == 0) {
                act(Action.WAKE);
            } else {
                staged = GuardianScene.busy(awakened());
            }
        }
    }

    /** Endormi, et aucune cinematique ne le reveille. */
    public boolean dormant() {
        return action() == Action.SLEEP && intro == 0;
    }

    private double radius() {
        return awakened() ? CryptArena.RADIUS : ForestArena.RADIUS;
    }

    /** Donjon dont il occupe l'arene, ou null (œuf). */
    @Nullable
    private DungeonSite arena() {
        return awakened() ? CryptArena.site(level(), blockPosition()) : ForestArena.site(level(), blockPosition());
    }

    private void act(Action action) {
        entityData.set(ACTION, (byte) action.ordinal());
        left = action.ticks;
        if (action != Action.IDLE) {
            getNavigation().stop();
        }
        switch (action) {
            case WAKE -> sound(SoundContent.GUARDIAN_WAKE, 3f);
            case ROAR -> sound(SoundContent.GUARDIAN_ROAR, 3f);
            case EXHAUSTED -> sound(SoundContent.GUARDIAN_EXHAUSTED, 2f);
            case STUNNED -> sound(SoundContent.GUARDIAN_EXHAUSTED, 2f);
            default -> {
            }
        }
    }

    private void sound(Holder<SoundEvent> sound, float volume) {
        level().playSound(null, getX(), getY() + 3, getZ(), sound.value(), SoundSource.HOSTILE, volume, 0.9f + random.nextFloat() * 0.2f);
    }

    private double home(double x, double z) {
        return Math.hypot(x - home.x, z - home.z);
    }

    /** Joueurs qui se battent : dans l'arene, en vie, ni en Creatif ni en Spectateur. */
    private List<Player> players() {
        return level().getEntitiesOfClass(Player.class, new AABB(home, home).inflate(radius() + 20, 28, radius() + 20),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && fighting(p));
    }

    /** Dans l'arene ou une de ses salles laterales. */
    private boolean fighting(Entity e) {
        return home(e.getX(), e.getZ()) <= radius() + 1 || ForestArena.inFight(level(), e.blockPosition());
    }

    /** Petits monstres de la salle ronde : ses attaques de zone les blessent aussi. */
    private List<net.minecraft.world.entity.Mob> minions() {
        return BossBlow.minions(level(), new AABB(home, home).inflate(radius(), 12, radius())).stream().filter(m -> home(m.getX(), m.getZ()) <= radius()).toList();
    }

    /** Ceux que ses racines atteignent : dans la salle ronde. */
    private List<Player> reachable(List<Player> players) {
        return players.stream().filter(p -> home(p.getX(), p.getZ()) <= radius()).toList();
    }

    // --- Cerveau ---

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        final ServerLevel server = (ServerLevel) level();
        if (home == null) {
            home = position();
        }
        final List<Player> players = players();
        bar.setProgress(getHealth() / getMaxHealth());
        // blanche : intouchable (la barre du mod montre alors sa coque de cristal)
        bar.setColor(untouchable() ? BossEvent.BossBarColor.WHITE
                : awakened() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        if (action() == Action.SLEEP) {
            tired = tickCount;
            if (intro > 0) {
                if (--intro == 0) {
                    act(Action.WAKE);
                }
            } else if (!awakened() && players.stream().anyMatch(p -> p.distanceToSqr(this) < 22 * 22) && !GuardianScene.waits(server, this)) {
                start();
            }
            return;
        }
        for (Player p : players) {
            fighters.add(p.getUUID());
        }
        fallen |= fighters.stream().map(server::getPlayerByUUID).anyMatch(p -> p != null && p.isDeadOrDying());
        if (players.size() > crowd || crowd == 1 && tickCount % 20 == 0) {
            join(Math.max(1, players.size()));
        }
        alone = players.isEmpty() ? alone + 1 : 0;
        if (alone >= LEAVE_TICKS) {
            // tout le monde est mort ou parti : l'arene et le gardien reviennent a l'etat de depart
            discard();
            return;
        }
        if (staged > 0) {
            // la scene de reveil : le combat attend que les joueurs soient rendus
            staged--;
        } else {
            lock(server, players);
        }
        final DungeonSite around = arena();
        if (around != null && action() != Action.GATHER && action() != Action.BURST) {
            pillars.tick(server, this, around);
        }
        if (action() == Action.IMMORTAL) {
            immortal(server, players);
            return;
        }
        Player target = null;
        for (Player p : reachable(players)) {
            if (target == null || p.distanceToSqr(this) < target.distanceToSqr(this)) {
                target = p;
            }
        }
        setTarget(target);
        ripple(server, players);
        fade(server);
        golems(server, players);
        left--;
        rest--;
        switch (action()) {
            case IDLE -> idle(server, target);
            case SLAM -> {
                turn(target, left > 18 ? 6 : 0);
                if (left == 39) {
                    zones(server).follow(this, 3.5, 6.5, 21);
                }
                if (left == 18) {
                    slam(server);
                }
            }
            case SWEEP -> {
                turn(target, left > 18 ? 6 : 0);
                if (left == 35) {
                    zones(server).cone(7, Math.acos(0.2), 19);
                }
                if (left == 26) {
                    sound(SoundContent.GUARDIAN_SWEEP, 2f);
                }
                if (left == 16) {
                    sweep();
                }
            }
            case ROOTS -> {
                turn(target, 4);
                if (left == 40) {
                    roots(reachable(players));
                }
            }
            case CHARGE -> charge(server, target);
            case VOLLEY -> volley(server, target, reachable(players));
            case HURL -> {
                turn(target, 6);
                if (left == 34) {
                    sound(SoundContent.GUARDIAN_SWEEP, 2f);
                }
                if (left == 18) {
                    hurl(reachable(players));
                }
            }
            case GATHER -> gather(server, players);
            case BURST -> wave(server);
            case QUAKE -> {
                turn(target, 4);
                if (left == 54 || left == 30 || left == 6) {
                    sound(SoundContent.GUARDIAN_SLAM, 3f);
                    quake(server);
                    // ses deux poings touchent le sol, trois blocs devant lui
                    final Vec3 side = Vec3.directionFromRotation(0, getYRot() + 90).scale(2);
                    for (Vec3 fist : List.of(front(3.3).add(side), front(3.3).subtract(side))) {
                        server.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), fist.x, home.y + 0.3, fist.z, 18, 0.7, 0.2, 0.7, 0.22);
                        server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), fist.x, home.y + 0.2, fist.z, 6, 0.7, 0.1, 0.7, 0.04);
                    }
                }
            }
            case RAIN -> {
                if (left <= 70 && left >= 10 && left % 6 == 0) {
                    rain(server, reachable(players), 3);
                }
            }
            case RECHARGE -> recharge(server, players);
            case OVERLOAD -> overload(server, players);
            case GRASP -> grasp(server);
            case SPIRAL -> spiral();
            case RETURN, RETREAT -> walkBack(server);
            default -> {
            }
        }
        if (left <= 0 && action() != Action.IDLE && action() != Action.IMMORTAL) {
            final Action done = action();
            if (done == Action.WAKE && staged > 0) {
                act(Action.ROAR);
                left = Math.max(left, staged);
                return;
            }
            if (done == Action.EXHAUSTED || done == Action.STUNNED) {
                attacks = 0;
                tired = tickCount;
            }
            if (done == Action.GATHER) {
                burst(server, players);
                return;
            }
            if (done == Action.RECHARGE) {
                recharged(server, players);
                return;
            }
            if (done == Action.GRASP) {
                // celui qu'il vient d'attirer est devant lui
                act(Action.SLAM);
                return;
            }
            if (done == Action.CHARGE && rush(target)) {
                return;
            }
            act(Action.IDLE);
            rest = (done == Action.EXHAUSTED ? 10 : phase() == 3 ? 12 : 22) / (awakened() ? 2 : 1);
        }
    }

    /** L'arene se ferme {@link #LOCK_TICKS} apres le reveil ; une barre se vide en attendant. */
    private void lock(ServerLevel server, List<Player> players) {
        awake++;
        final int more = LOCK_TICKS - awake;
        if (awake == 2 || more >= 0 && more % 20 == 0) {
            for (ServerPlayer p : server.players()) {
                if (!p.position().closerThan(home, 60)) {
                    gate.removePlayer(p);
                    continue;
                }
                // l'enigme a sa propre barre : une troisieme sortirait de l'ecran
                if (trial == null) {
                    gate.addPlayer(p);
                }
                if (more > 0 && (awake == 2 || more % 200 == 0 || more <= 100)) {
                    server.playSound(null, p.blockPosition(), SoundContent.ARENA_WARNING.get(), SoundSource.HOSTILE, 0.8f, 1f);
                }
            }
        }
        if (more >= 0) {
            if (more % 5 == 0) {
                gate.setProgress(more / (float) LOCK_TICKS);
            }
            if (more == 100) {
                gate.setColor(BossEvent.BossBarColor.RED);
            }
        }
        // personne dedans : on attend
        if (more <= 0 && !players.isEmpty() && (awakened() ? CryptArena.lock(server, blockPosition()) : ForestArena.lock(server, blockPosition(), true))) {
            locked = awake;
            gate.setName(Component.translatable("message.therift.arena_locked"));
            gate.setProgress(1);
            for (Player p : players) {
                if (trial == null) {
                    gate.addPlayer((ServerPlayer) p);
                }
            }
        }
        if (more == -1 && locked == 0 || locked > 0 && awake == locked + 50) {
            gate.removeAllPlayers();
        }
    }

    /** Enracine au milieu, intouchable, jusqu'a la fin de l'enigme. */
    private void immortal(ServerLevel server, List<Player> players) {
        center();
        if (trial == null) {
            act(Action.IDLE);
            return;
        }
        // ses racines ne laissent pas de repit a ceux qui restent dans l'arene
        if (tickCount % 70 == 0) {
            roots(reachable(players));
        }
        // renvoye chaque seconde : le client l'efface sans nouvelles, et celui qui arrive en cours de route le recoit aussi
        if (trial.left() % 20 == 0 || trial.left() == ArenaTrial.limit()) {
            final Vec3 way = trial.inward();
            zones(server).clock(trial.dial(), Math.atan2(way.z, way.x), trial.left(), ArenaTrial.limit());
        }
        final ArenaTrial.Outcome outcome = trial.tick(server, this, players, crowd);
        if (outcome == ArenaTrial.Outcome.RUNNING) {
            return;
        }
        trial = null;
        if (outcome == ArenaTrial.Outcome.FAILED) {
            // il repart au combat avec un peu de vie : l'enigme l'attendra de nouveau au meme seuil
            setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * TRIAL_HEAL));
            server.sendParticles(ParticleContent.sap(false), getX(), getY() + 4, getZ(), 90, 1.8, 2.5, 1.8, 0.02);
            attacks = 0;
            tired = tickCount;
            act(Action.ROAR);
            return;
        }
        setHealth(Math.max(1, getHealth() - getMaxHealth() * TRIAL_COST[trials]));
        trials++;
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 3f);
        server.sendParticles(ParticleContent.shard(false), getX(), getY() + 4, getZ(), 120, 1.8, 3, 1.8, 0.3);
        // la phase suivante commence tout de suite, vie intacte : pas de coeur ouvert entre les deux
        attacks = 0;
        tired = tickCount;
        act(Action.IDLE);
    }

    /** Sa vie est au bout de la phase en cours : plus aucun coup ne porte jusqu'a la suivante (demande de Luc, 26 decembre 2026). */
    private boolean phaseOver() {
        if (awakened()) {
            return stage <= AWAKENED_PHASES.length && getHealth() <= getMaxHealth() * AWAKENED_PHASES[stage - 1] + 0.01f;
        }
        return home != null && arena() != null && stage <= trials;
    }

    /**
     * Fait {@code action} au milieu de l'arene : il y va d'abord en marchant (demande de Luc, 26 decembre 2026), et rien ne commence avant.
     */
    private void atCenter(Action action) {
        planned = action;
        final boolean shielded = action == Action.IMMORTAL || action == Action.RECHARGE;
        if (home(getX(), getZ()) > 0.9) {
            act(shielded ? Action.RETREAT : Action.RETURN);
            if (shielded) {
                sound(SoundContent.GUARDIAN_IMMORTAL, 3f);
            }
        } else {
            arrived((ServerLevel) level());
        }
    }

    private void walkBack(ServerLevel server) {
        final double far = home(getX(), getZ());
        if (far <= 0.9 || left <= 1) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            arrived(server);
            return;
        }
        if (far > 2.5 && left % 10 == 9) {
            getNavigation().moveTo(home.x, home.y, home.z, 1.7);
        }
        // tout pres, ou sans chemin : droit devant
        if (far <= 2.5 || getNavigation().isDone()) {
            getNavigation().stop();
            final Vec3 step = new Vec3(home.x - getX(), 0, home.z - getZ()).normalize();
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(step.z, step.x) * Mth.RAD_TO_DEG) - 90, 12));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            setDeltaMovement(step.x * Math.min(far, 0.3), getDeltaMovement().y, step.z * Math.min(far, 0.3));
            hasImpulse = true;
        }
    }

    /** Au milieu : l'enigme, les bobines ou l'attaque commence. */
    private void arrived(ServerLevel server) {
        final DungeonSite site = arena();
        if (planned == Action.IMMORTAL) {
            trial = ArenaTrial.start(server, site, random);
            gate.removeAllPlayers();
        } else if (planned == Action.RECHARGE) {
            CryptArena.surge(server, site, Math.min(CryptArena.COILS, 1 + phase() + crowd));
        }
        act(planned);
        if (planned == Action.RECHARGE) {
            left = coilTime(RECHARGE_TICKS, LEAST_RECHARGE);
        }
        if (planned != Action.OVERLOAD) {
            sound(planned == Action.IMMORTAL || planned == Action.RECHARGE ? SoundContent.GUARDIAN_ROOTS : SoundContent.GUARDIAN_IMMORTAL, 3f);
        }
    }

    /** Le garde au milieu de l'arene. */
    private void center() {
        final Vec3 back = home.subtract(position());
        if (back.horizontalDistance() > 0.7) {
            final Vec3 step = new Vec3(back.x, 0, back.z).normalize().scale(0.45);
            setDeltaMovement(step.x, getDeltaMovement().y, step.z);
            hasImpulse = true;
        } else {
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
    }

    @Override
    public double getAttributeValue(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
        final var health = attribute.is(Attributes.MAX_HEALTH) ? getAttribute(attribute) : null;
        return health == null ? super.getAttributeValue(attribute) : BossHealth.uncapped(health);
    }

    /** Vie : 250, et la moitie en plus par joueur supplementaire, jusqu'a quatre ({@link BossHealth}) ; la part deja perdue le reste. */
    private void join(int players) {
        if (players == crowd) {
            return;
        }
        crowd = players;
        final float part = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(new AttributeModifier(TheRift.id("fighters"),
                BossHealth.share(players), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        setHealth(getMaxHealth() * part);
    }

    private void idle(ServerLevel server, @Nullable Player target) {
        final boolean first = !awakened() && arena() != null;
        final int wanted = first ? trials + 1 : stage + (phaseOver() ? 1 : 0);
        if (wanted > stage) {
            stage = wanted;
            // premier combat : les charges d'abord, puis la phase ou le coeur s'ouvre
            entityData.set(PHASE, (byte) (first && wanted > 1 ? 5 - wanted : wanted));
            calm = 0;
            nextLarvae = tickCount + pace(LARVAE_ALONE, LARVAE_TEAM, crowd);
            nextGather = tickCount + 240;
            act(Action.ROAR);
            if (!charging()) {
                larvae(server);
            }
            if (phase() == 3 && arena() != null) {
                entityData.set(SEALED, true);
                sound(SoundContent.GUARDIAN_IMMORTAL, 3f);
            }
            return;
        }
        if (target == null) {
            if (home(getX(), getZ()) > 2) {
                getNavigation().moveTo(home.x, home.y, home.z, 1.0);
            }
            return;
        }
        final boolean opening = phase() == 1;
        if (phase() < 3 && (attacks >= (opening || awakened() ? stamina : 2)
                || tickCount - tired > (awakened() ? AWAKENED_TIRED_TICKS : opening ? FIRST_TIRED_TICKS : TIRED_TICKS))) {
            if (awakened() && arena() != null) {
                stamina = AWAKENED_STAMINA + random.nextInt(2);
                atCenter(Action.RECHARGE);
                return;
            }
            act(Action.EXHAUSTED);
            if (first) {
                left = FIRST_OPEN_TICKS;
            }
            if (opening) {
                stamina = 3 + random.nextInt(2);
            }
            return;
        }
        if (phase() == 3 && tickCount - lastSlow > 50) {
            lastSlow = tickCount;
            rubble(server, players(), 2);
        }
        final double distance = Math.hypot(target.getX() - getX(), target.getZ() - getZ());
        if (rest > 0) {
            follow(target, distance);
            return;
        }
        if (phase() >= 2 && !charging() && tickCount > nextLarvae && random.nextInt(3) == 0) {
            nextLarvae = tickCount + pace(LARVAE_ALONE, LARVAE_TEAM, crowd);
            act(Action.ROAR);
            larvae(server);
            return;
        }
        // une bobine allumee l'attire : ni souffle, ni plus d'une attaque avant de charger
        if (phase() >= 2 && coils.isEmpty() && tickCount > nextGather && arena() != null) {
            nextGather = tickCount + (phase() == 3 || awakened() ? LAST_GATHER_EVERY : GATHER_EVERY);
            attacks++;
            calm++;
            atCenter(Action.GATHER);
            return;
        }
        if (awakened() && (phase() < 3 || calm < (coils.isEmpty() ? 2 : 1)) && random.nextInt(5) < 3) {
            attacks++;
            calm++;
            novelty(target, distance);
            return;
        }
        // phase des charges : deux ou trois autres attaques entre deux charges ; match retour : deux au plus
        if (phase() == 3 && (awakened() ? calm >= (coils.isEmpty() ? 2 : 1) || distance > 7 && random.nextInt(3) > 0 : calm >= 3 || calm == 2 && random.nextBoolean())) {
            heading = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
            attacks++;
            calm = 0;
            act(Action.CHARGE);
            return;
        }
        // hors de portee (perche, ou loin) : racines, eclats ou rocher
        if (distance > 9) {
            attacks++;
            calm++;
            act(ranged());
        } else if (phase() >= 2 && random.nextInt(4) == 0) {
            attacks++;
            calm++;
            act(Action.ROOTS);
        } else if (distance < 7.5) {
            attacks++;
            calm++;
            act(random.nextBoolean() ? Action.SLAM : Action.SWEEP);
        } else {
            follow(target, distance);
        }
    }

    /** Attaque a distance, jamais deux fois de suite la meme ; le rocher a partir de la phase 2. */
    private Action ranged() {
        final int kinds = phase() == 1 ? 2 : 3;
        int kind = random.nextInt(kinds);
        if (kind == lastRanged) {
            kind = (kind + 1) % kinds;
        }
        lastRanged = kind;
        return kind == 0 ? Action.ROOTS : kind == 1 ? Action.VOLLEY : Action.HURL;
    }

    private void follow(Player target, double distance) {
        getLookControl().setLookAt(target);
        if (distance > 4.5) {
            if (tickCount % 5 == 0) {
                getNavigation().moveTo(target.getX(), home.y, target.getZ(), phase() == 3 ? 1.35 : 1.1);
            }
        } else {
            getNavigation().stop();
            turn(target, 8);
        }
    }

    private void turn(@Nullable Entity target, float most) {
        if (target != null && most > 0) {
            final float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, most));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    // --- Attaques du match retour ---

    /** Une des attaques nouvelles, jamais deux fois de suite la meme ; spirale et triple charge a partir de la phase 2. */
    private void novelty(Player target, double distance) {
        final List<Action> choice = new java.util.ArrayList<>(List.of(Action.QUAKE, Action.RAIN, Action.OVERLOAD));
        if (distance > 8) {
            choice.add(Action.GRASP);
        }
        if (phase() >= 2) {
            choice.add(Action.SPIRAL);
        }
        if (phase() == 2) {
            // en derniere phase, chaque charge compte deja
            choice.add(Action.CHARGE);
        }
        choice.remove(lastNew);
        lastNew = choice.get(random.nextInt(choice.size()));
        prey = target;
        for (Player p : reachable(players())) {
            if (lastNew == Action.GRASP && p.distanceToSqr(this) > prey.distanceToSqr(this)) {
                prey = p;
            }
        }
        if (lastNew == Action.CHARGE) {
            heading = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
            rushes = 2;
        }
        if (lastNew == Action.SPIRAL || lastNew == Action.OVERLOAD) {
            atCenter(lastNew);
            return;
        }
        act(lastNew);
        if (lastNew == Action.RAIN || lastNew == Action.CHARGE) {
            sound(SoundContent.GUARDIAN_ROAR, 2.5f);
        }
    }

    /** Repart aussitot sur la cible, avec un elan plus court ; faux si c'etait la derniere charge. */
    private boolean rush(@Nullable Player target) {
        if (rushes <= 0 || target == null) {
            rushes = 0;
            return false;
        }
        rushes--;
        act(Action.CHARGE);
        left = 64;
        final float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        return true;
    }

    private void quake(ServerLevel server) {
        waves.put(new double[]{getX(), getZ(), 2}, new HashSet<>());
        zones(server).wave(position(), 2, WAVE_SPEED);
    }

    /** Une part de temps en moins par combattant en plus. */
    private int coilTime(int alone, int least) {
        return Math.max(least, alone - TICKS_PER_FIGHTER * (crowd - 1));
    }

    /** Les ondes au sol s'elargissent jusqu'au mur : un saut suffit, les piliers n'arretent rien. */
    private void ripple(ServerLevel server, List<Player> players) {
        if (waves.isEmpty()) {
            return;
        }
        final List<LivingEntity> struck = new java.util.ArrayList<>(players);
        struck.addAll(minions());
        waves.entrySet().removeIf(entry -> {
            final double[] wave = entry.getKey();
            wave[2] += WAVE_SPEED;
            for (LivingEntity p : struck) {
                if (p.getY() < home.y + 0.4 && Math.abs(Math.hypot(p.getX() - wave[0], p.getZ() - wave[1]) - wave[2]) < 0.6
                        && entry.getValue().add(p.getUUID())) {
                    hit(p, power() * 0.9f, 0.5, 0.5);
                }
            }
            return wave[2] > radius() * 2;
        });
    }

    /** Un cercle au sol, puis un cristal qui tombe dessus ; il vise la ou se trouve le joueur, il suffit de bouger. */
    private void rain(ServerLevel server, List<Player> players, int extra) {
        for (int i = 0; i < players.size() + extra; i++) {
            final double a = random.nextDouble() * Math.PI * 2, r = i < players.size() ? 0 : 3 + random.nextDouble() * 5;
            final Vec3 near = players.isEmpty() ? home : players.get(i % players.size()).position();
            final Vec3 at = new Vec3(near.x + Math.cos(a) * r, home.y, near.z + Math.sin(a) * r);
            if (home(at.x, at.z) > radius() - 1) {
                continue;
            }
            zones(server).circle(at, 1.2, 18);
            final CrystalSpike spike = new CrystalSpike(level(), this, power() * 0.8f);
            spike.setPos(at.x, home.y + 14, at.z);
            spike.shoot(0, -1, 0, 0.75f, 0);
            level().addFreshEntity(spike);
        }
    }

    /** Une seconde et demie pour passer derriere un pilier ; sinon la cible est attiree a ses pieds. */
    private void grasp(ServerLevel server) {
        if (prey == null || !prey.isAlive() || home(prey.getX(), prey.getZ()) > radius() + 1) {
            left = Math.min(left, 1);
            return;
        }
        turn(prey, 12);
        final Vec3 from = chest(), to = prey.position().add(0, 1, 0);
        final boolean hidden = sheltered(prey.position(), prey.getEyeHeight());
        if (left > 16) {
            if (left == 45) {
                zones(server).grip(prey, 1.3, 29);
            }
            // a l'abri, plus rien ne la tient : le trait se coupe
            if (left % 3 == 0 && !hidden) {
                zones(server).beam(prey, 4);
            }
        } else if (left == 16) {
            sound(SoundContent.GUARDIAN_SWEEP, 3f);
        }
        if (left <= 16 && left > 4 && !hidden) {
            final Vec3 pull = front(3).subtract(prey.position());
            if (pull.horizontalDistance() > 1.5) {
                final Vec3 step = new Vec3(pull.x, 0, pull.z).scale(0.22);
                prey.setDeltaMovement(step.x, left == 16 ? 0.35 : prey.getDeltaMovement().y, step.z);
                prey.hurtMarked = true;
            }
        }
    }

    /** Trois bras de racines qui tournent autour de lui, au milieu de l'arene ; on passe entre les bras. */
    private void spiral() {
        center();
        if (left > 115 || left < 10 || left % 6 != 0) {
            return;
        }
        final double turn = (130 - left) / 6 * 0.2;
        for (int arm = 0; arm < 3; arm++) {
            final double a = turn + arm * Math.PI * 2 / 3;
            for (double r = 3.5; r < radius() - 1; r += 3) {
                RootSpike.grow(this, getX() + Math.cos(a + r * 0.03) * r, home.y, getZ() + Math.sin(a + r * 0.03) * r, 0, power() * 0.9f);
            }
        }
    }

    /** Enracine au milieu, nourri par les bobines allumees ; sa defense continue. */
    private void recharge(ServerLevel server, List<Player> players) {
        center();
        final DungeonSite site = arena();
        if (site == null) {
            left = 0;
            return;
        }
        final List<Integer> lit = CryptArena.lit(server, site);
        if (lit.isEmpty()) {
            sound(SoundContent.GUARDIAN_SHIELD_BREAK, 3f);
            server.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), getX(), getY() + 4, getZ(), 120, 1.8, 3, 1.8, 0.4);
            act(Action.STUNNED);
            left = BROKEN_TICKS;
            return;
        }
        final Vec3 heart = chest();
        final int total = coilTime(RECHARGE_TICKS, LEAST_RECHARGE);
        if (left % 40 == 0 || left >= total - 1) {
            for (int i : lit) {
                zones(server).coil(CryptArena.middle(site, i), true, left, Math.max(left, total));
            }
        }
        if (left % 120 == 60) {
            sound(SoundContent.GUARDIAN_SLAM, 3f);
            quake(server);
        } else if (left % 40 == 0 && left < total - 20) {
            rain(server, reachable(players), 1);
        }
    }

    /** Trop tard : il a repris de la vie, et rend ce qui deborde en un souffle. */
    private void recharged(ServerLevel server, List<Player> players) {
        if (arena() != null) {
            CryptArena.dark(server, arena());
        }
        setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * RECHARGE_HEAL));
        refilled = true;
        attacks = 0;
        tired = tickCount;
        burst(server, players);
    }

    /** Un joueur touche une bobine : il coupe celles qui le nourrissent ; en derniere phase, il les rallume pour l'y attirer. */
    public void coil(ServerLevel server, DungeonSite site, int i, Player player) {
        if (action() == Action.RECHARGE) {
            CryptArena.light(server, site, i, WorkshopContent.CoilState.OFF);
        } else {
            // a la main, elle ne repond pas : il faut l'energie d'un golem
            server.playSound(null, player.blockPosition(), SoundContent.PUZZLE_WRONG.get(), SoundSource.BLOCKS, 0.8f, 0.8f);
        }
    }

    /** Derniere phase du match retour. */
    private boolean charging() {
        return awakened() && phase() == 3 && arena() != null;
    }

    /** Attente entre deux renforts : `alone` pour un joueur seul, `team` a partir de quatre. */
    public static int pace(int alone, int team, int fighters) {
        return team + (alone - team) * Math.max(0, 4 - fighters) / 3;
    }

    /** Leve les golems charges au milieu de l'arene, loin des bobines ; un arc court vers la bobine que leur mort rallumerait. */
    private void golems(ServerLevel server, List<Player> players) {
        if (!charging()) {
            return;
        }
        final DungeonSite site = arena();
        final List<BarkGolem> living = server.getEntitiesOfClass(BarkGolem.class, new AABB(home, home).inflate(radius(), 12, radius()), g -> g.isAlive() && g.isCharged());
        if (tickCount % 4 == 0) {
            for (BarkGolem golem : living) {
                server.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), golem.getX(), golem.getY() + 0.9, golem.getZ(), 2, 0.35, 0.5, 0.35, 0.05);
                final int near = dark(server, site, golem.position());
                if (near >= 0) {
                    final Vec3 from = golem.position().add(0, 1, 0), way = CryptArena.middle(site, near).add(0, 2.5, 0).subtract(from);
                    for (int k = 1; k < 10; k++) {
                        final Vec3 at = from.add(way.scale(k / 10.0));
                        server.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), at.x, at.y, at.z, 1, 0.12, 0.12, 0.12, 0);
                    }
                }
            }
        }
        if (living.size() < golemsLeft) {
            nextGolem = tickCount + pace(GOLEM_ALONE, GOLEM_TEAM, crowd);
        }
        golemsLeft = living.size();
        if (players.isEmpty() || tickCount < nextGolem || living.size() >= Math.min(MOST_GOLEMS, 1 + crowd + (getHealth() < getMaxHealth() * 0.15f ? 1 : 0))) {
            return;
        }
        nextGolem = tickCount + pace(GOLEM_ALONE, GOLEM_TEAM, crowd);
        final BarkGolem golem = RiftCreatures.BARK_GOLEM.get().create(server);
        if (golem == null) {
            return;
        }
        final double a = random.nextDouble() * Math.PI * 2;
        golem.moveTo(home.x + Math.cos(a) * 7, home.y, home.z + Math.sin(a) * 7, random.nextFloat() * 360, 0);
        golem.finalizeSpawn(server, server.getCurrentDifficultyAt(golem.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        golem.carry(at -> discharge(server, site, at));
        golem.setTarget(players.get(random.nextInt(players.size())));
        server.addFreshEntity(golem);
        golem.playSound(SoundContent.GOLEM_SPAWN.get(), 1.5f, 1.2f);
        server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), golem.getX(), golem.getY() + 0.3, golem.getZ(), 16, 0.4, 0.2, 0.4, 0.02);
    }

    /** Bobine debout et eteinte la plus proche, a portee d'un golem ; -1 sinon. */
    private int dark(ServerLevel server, DungeonSite site, Vec3 from) {
        int best = -1;
        double least = GOLEM_REACH;
        for (int i = 0; i < CryptArena.COILS; i++) {
            final double d = CryptArena.middle(site, i).subtract(from).horizontalDistance();
            if (d <= least && coils.size() < MAX_COILS && CryptArena.isStanding(server, site, i) && !CryptArena.isLit(server, site, i)) {
                best = i;
                least = d;
            }
        }
        return best;
    }

    /** Un golem charge vient de tomber : son energie rallume la bobine voisine, ou se perd. */
    private void discharge(ServerLevel server, DungeonSite site, Vec3 at) {
        final int i = isAlive() && !isRemoved() && sealed() ? dark(server, site, at) : -1;
        server.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), at.x, at.y + 0.8, at.z, 40, 0.4, 0.5, 0.4, 0.5);
        if (i < 0) {
            server.playSound(null, BlockPos.containing(at), SoundContent.PUZZLE_WRONG.get(), SoundSource.BLOCKS, 0.8f, 0.8f);
        } else {
            CryptArena.light(server, site, i, WorkshopContent.CoilState.LIT);
            final int time = coilTime(COIL_TICKS, LEAST_COIL);
            coils.put(i, tickCount + time);
            zones(server).coil(CryptArena.middle(site, i), false, time, time);
        }
    }

    /** Les bobines rallumees s'eteignent seules, et eclairent la voie en attendant. */
    private void fade(ServerLevel server) {
        final DungeonSite site = coils.isEmpty() ? null : arena();
        if (site == null) {
            return;
        }
        coils.entrySet().removeIf(entry -> {
            if (!CryptArena.isLit(server, site, entry.getKey())) {
                return true;
            }
            if (tickCount >= entry.getValue()) {
                CryptArena.light(server, site, entry.getKey(), WorkshopContent.CoilState.OFF);
                return true;
            }
            final int more = entry.getValue() - tickCount;
            if (more % 40 == 0) {
                zones(server).coil(CryptArena.middle(site, entry.getKey()), false, more, coilTime(COIL_TICKS, LEAST_COIL));
            }
            return false;
        });
    }

    /** Une dalle sur deux gresille une seconde et demie, puis se decharge ; ensuite l'autre moitie. */
    private void overload(ServerLevel server, List<Player> players) {
        center();
        final DungeonSite site = arena();
        if (site == null) {
            return;
        }
        final int half = left > 50 ? 0 : 1, time = left > 50 ? left - 50 : left;
        CryptArena.power(server, site, time > 10 || half == 0);
        if (left == 99 || left == 50) {
            for (double yaw : CryptArena.sectors(site, half)) {
                zones(server).electric(yaw, Math.PI / 8, time - 18);
            }
        }
        if (time > 18) {
            if (time % 8 == 0) {
                CryptArena.spark(server, site, half, false);
            }
        } else if (time == 18) {
            CryptArena.spark(server, site, half, true);
            sound(SoundContent.GUARDIAN_SHIELD_BREAK, 2.5f);
            final List<LivingEntity> struck = new java.util.ArrayList<>(players);
            struck.addAll(minions());
            for (LivingEntity p : struck) {
                final int sector = CryptArena.sector(site, p.blockPosition());
                if (sector >= 0 && sector % 2 == half && p.getY() < home.y + 1.3) {
                    hit(p, power(), 0.3, 0.5);
                }
            }
        }
    }

    // --- Attaques ---

    private float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private Vec3 front(double distance) {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(distance));
    }

    private List<LivingEntity> near(Vec3 around, double radius, double height) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(around, around).inflate(radius, height, radius),
                e -> e.isAlive() && (!(e instanceof RiftMonster) || BossBlow.isMinion(e)) && Math.hypot(e.getX() - around.x, e.getZ() - around.z) <= radius + e.getBbWidth() / 2);
    }

    private void hit(LivingEntity victim, float damage, double push, double lift) {
        hit(victim, damage, push, lift, false);
    }

    /** Appele quand un bouclier vient d'arreter un de ses coups (rien n'arrive a un joueur protege, par exemple apres un voyage). */
    public void onBlockedBy(LivingEntity victim) {
        blocker = victim;
    }

    /** @param heavy coup au sol ou charge : un bouclier encaisse les degats, mais il tombe et son porteur recule quand meme */
    private void hit(LivingEntity victim, float damage, double push, double lift, boolean heavy) {
        blocker = null;
        final boolean hurt = BossBlow.hurt(victim, damageSources().mobAttack(this), damage);
        final boolean broken = heavy && blocker == victim;
        if (hurt || broken) {
            if (broken && victim instanceof Player player) {
                player.disableShield();
            }
            final Vec3 away = new Vec3(victim.getX() - getX(), 0, victim.getZ() - getZ()).normalize().scale(push);
            victim.setDeltaMovement(away.x, lift, away.z);
            victim.hurtMarked = true;
        }
    }

    private void slam(ServerLevel server) {
        final Vec3 at = front(3.5);
        sound(SoundContent.GUARDIAN_SLAM, 3f);
        for (int i = 0; i < 32; i++) {
            final double a = i * Math.PI / 16;
            for (double r = 2; r <= 6.5; r += 1.5) {
                // la poussiere file vers le bord du coup
                server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.x + Math.cos(a) * r, getY() + 0.3, at.z + Math.sin(a) * r, 0, Math.cos(a), 0.3, Math.sin(a), 0.12);
            }
        }
        server.sendParticles(ParticleContent.BARK_CHIP.get(), at.x, getY() + 0.4, at.z, 60, 2.2, 0.2, 2.2, 0.35);
        server.sendParticles(ParticleContent.shard(awakened()), at.x, getY() + 0.4, at.z, 24, 1.2, 0.2, 1.2, 0.4);
        for (LivingEntity victim : near(at, 6.5, 2.5)) {
            // l'onde passe sous ceux qui sautent
            if (victim.onGround() || victim.distanceToSqr(at) < 9) {
                hit(victim, power() * 1.4f, 0.7, 0.6, true);
            }
        }
        smash(at, 6);
    }

    private void sweep() {
        final Vec3 look = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity victim : near(position(), 7, 4)) {
            final Vec3 to = new Vec3(victim.getX() - getX(), 0, victim.getZ() - getZ()).normalize();
            if (look.dot(to) > 0.2) {
                hit(victim, power() * 1.2f, 1.5, 0.35);
            }
        }
        smash(front(3), 4);
    }

    /** Blocs poses par les joueurs : balayes. Ceux du donjon ne bougent pas. */
    private void smash(Vec3 at, int radius) {
        final BlockPos center = BlockPos.containing(at.x, home.y, at.z);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 7, radius))) {
            final BlockState state = level().getBlockState(pos);
            if (!state.isAir() && ForestArena.placedByPlayer(level(), pos) && state.getDestroySpeed(level(), pos) >= 0
                    && state.getDestroySpeed(level(), pos) < 50) {
                level().destroyBlock(pos.immutable(), true, this);
            }
        }
    }

    private void roots(List<Player> players) {
        final int lines = phase() == 3 ? 5 : 3;
        final Player target = players.isEmpty() ? null : players.get(random.nextInt(players.size()));
        final double aim = target == null ? Math.toRadians(getYRot() + 90) : Math.atan2(target.getZ() - getZ(), target.getX() - getX());
        for (int line = 0; line < lines; line++) {
            final double a = aim + (line - (lines - 1) / 2.0) * 0.42;
            for (int k = 0; k < 16; k++) {
                final double r = 3.5 + k * 1.6, x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                if (home(x, z) < radius() - 0.5) {
                    RootSpike.grow(this, x, home.y, z, k, power() * 0.95f);
                }
            }
        }
        // et une sous chaque joueur, ou qu'il soit au sol
        for (Player p : players) {
            RootSpike.grow(this, p.getX(), home.y, p.getZ(), 4, power() * 0.95f);
        }
    }

    /** Hauteur de son coeur, d'ou partent les eclats et le souffle. */
    private Vec3 chest() {
        return new Vec3(getX(), home.y + 4.1, getZ());
    }

    /** Une seconde d'annonce, puis trois eventails d'eclats ; un pilier les arrete. */
    private void volley(ServerLevel server, @Nullable Player target, List<Player> players) {
        turn(target, 8);
        final Vec3 from = front(2.2).add(0, 4.1, 0);
        if (left > 28) {
            if (left == 47) {
                sound(SoundContent.GUARDIAN_ROAR, 2f);
                aimed = null;
                zones(server).cone(radius() + 2, 0.4, 19);
            }
            server.sendParticles(ParticleContent.sap(awakened()), from.x, from.y, from.z, 3, 0.5, 0.5, 0.5, 0.02);
            return;
        }
        if (players.isEmpty() || left != 28 && left != 20 && left != 12) {
            return;
        }
        final Player aim = target != null ? target : players.getFirst();
        final Vec3 to = (aimed != null ? aimed : aim.position().add(0, aim.getBbHeight() * 0.6, 0)).subtract(from);
        if (left > 12) {
            // la suivante part ou se trouve maintenant un joueur : son secteur s'affiche aussitot
            final Player next = players.get(random.nextInt(players.size()));
            aimed = next.position().add(0, next.getBbHeight() * 0.6, 0);
            zones(server).cone(aimed, radius() + 2, 0.4, 8);
        }
        for (int i = -2; i <= 2; i++) {
            final CrystalSpike spike = new CrystalSpike(level(), this, power() * 0.7f);
            spike.setPos(from);
            final Vec3 dir = to.yRot(i * 0.16f);
            spike.shoot(dir.x, dir.y, dir.z, 1.05f, 0);
            level().addFreshEntity(spike);
        }
        server.sendParticles(ParticleContent.shard(awakened()), from.x, from.y, from.z, 14, 0.4, 0.4, 0.4, 0.25);
        level().playSound(null, from.x, from.y, from.z, SoundContent.GUARDIAN_SHIELD_HIT.value(), SoundSource.HOSTILE, 2f, 1.3f);
    }

    /** Un rocher la ou se trouve sa cible ; deux en derniere phase, le second un peu a cote. */
    private void hurl(List<Player> players) {
        for (int i = 0; i < (phase() == 3 ? 2 : 1) && !players.isEmpty(); i++) {
            final Vec3 at = players.get(random.nextInt(players.size())).position();
            final double a = random.nextDouble() * Math.PI * 2, r = i * 4;
            HurledStone.hurl(this, front(2).add(0, 6.5, 0), new Vec3(at.x + Math.cos(a) * r, home.y, at.z + Math.sin(a) * r), power() * 1.1f);
        }
    }

    /** Il rassemble la lumiere ; l'arene se remplit de rouge, sauf a l'abri des piliers. */
    private void gather(ServerLevel server, List<Player> players) {
        center();
        final Vec3 heart = chest();
        if (left % 20 == 0) {
            level().playSound(null, heart.x, heart.y, heart.z, SoundContent.ARENA_WARNING.value(), SoundSource.HOSTILE, 3f, 1.6f - left / 200f);
        }
        if (left == Action.GATHER.ticks - 1) {
            if (arena() != null) {
                pillars.finish(server, this, arena());
            }
            zones(server).arena(left, safe());
        }
        // la lumiere converge vers son coeur, de plus en plus dense ; il n'y a plus rien a aspirer juste avant l'ouverture
        if (left % 2 != 0 || left < 8) {
            return;
        }
        final Vec3 core = front(1.6).add(0, 4.1, 0);
        for (int i = 0; i < 3 + (Action.GATHER.ticks - left) / 18; i++) {
            final Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.7, random.nextGaussian()).normalize().scale(4 + random.nextDouble() * 4);
            // vitesse qui amene la goutte au coeur quand elle s'eteint (frottement de client/BossEffects)
            server.sendParticles(ParticleContent.sap(awakened()), core.x + way.x, core.y + way.y, core.z + way.z, 0, -way.x, -way.y, -way.z, 0.085);
        }
    }

    /** Places a l'abri du souffle, derriere chaque pilier vu de lui. */
    public List<Vec3> shelters(ServerLevel server) {
        return (awakened() ? CryptArena.standing(server, CryptArena.site(server, BlockPos.containing(home)))
                : ForestArena.pillars(ForestArena.site(server, BlockPos.containing(home)))).stream()
                .map(p -> p.add(new Vec3(p.x - getX(), 0, p.z - getZ()).normalize().scale(2)))
                .filter(p -> home(p.x, p.z) < radius() - 0.5 && sheltered(p, 1.62)).toList();
    }

    /**
     * Cases d'un demi-bloc a l'abri du souffle, comme {@link ZonePayload#safe} les attend. Une case n'est a l'abri que si ses quatre
     * coins le sont : ce qui n'est pas rouge ne touche jamais. Calcule un point sur deux en plein rouge, tous dans les ombres.
     */
    public byte[] safe() {
        final int n = ZonePayload.cells(radius()), half = n / 4;
        final boolean[][] hidden = new boolean[n + 1][n + 1];
        for (int i = 0; i <= n; i += 2) {
            for (int j = 0; j <= n; j += 2) {
                hidden[i][j] = safe(i, j, half);
            }
        }
        for (int i = 0; i <= n; i++) {
            for (int j = 0; j <= n; j++) {
                if (i % 2 == 0 && j % 2 == 0) {
                    continue;
                }
                final int a = i & ~1, b = j & ~1, c = i + 1 & ~1, d = j + 1 & ~1;
                hidden[i][j] = (hidden[a][b] || hidden[a][d] || hidden[c][b] || hidden[c][d]) && safe(i, j, half);
            }
        }
        final byte[] bits = new byte[(n * n + 7) / 8];
        for (int k = 0; k < n * n; k++) {
            final int i = k % n, j = k / n;
            if (hidden[i][j] && hidden[i + 1][j] && hidden[i][j + 1] && hidden[i + 1][j + 1] && safe(i + 0.5, j + 0.5, half)) {
                bits[k >> 3] |= (byte) (1 << (k & 7));
            }
        }
        return bits;
    }

    private boolean safe(double i, double j, int half) {
        final Vec3 at = new Vec3(home.x - half + i / 2.0, home.y, home.z - half + j / 2.0);
        return home(at.x, at.z) < radius() + 1 && sheltered(at, 1.62);
    }

    /**
     * A l'abri : au moins deux des trois lignes de son coeur aux pieds, au corps et aux yeux butent sur le donjon. Un bloc pose par
     * un joueur ne compte pas.
     */
    public boolean sheltered(Vec3 feet, double eyes) {
        int hidden = 0, seen = 0;
        for (double height : new double[]{0.2, eyes * 0.55, eyes}) {
            final BlockHitResult hit = level().clip(new ClipContext(chest(), feet.add(0, height, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.BLOCK && !ForestArena.placedByPlayer(level(), hit.getBlockPos())) {
                hidden++;
            } else if (++seen == 2) {
                return false;
            }
            if (hidden == 2) {
                return true;
            }
        }
        return false;
    }

    /** Le souffle : dix points de degats a travers l'armure pour qui n'est pas a l'abri. */
    private void burst(ServerLevel server, List<Player> players) {
        act(Action.BURST);
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 4f);
        final Vec3 heart = chest();
        zones(server).burst(1.6, awakened() ? fr.luc.therift.dimension.network.ZonePayload.Tint.LIT : fr.luc.therift.dimension.network.ZonePayload.Tint.LIGHT);
        final Vec3 core = front(1.7).add(0, 4.1, 0);
        server.sendParticles(ParticleContent.flare(awakened()), core.x, core.y, core.z, 4, 0.5, 0.5, 0.5, 0);
        server.sendParticles(ParticleContent.shard(awakened()), core.x, core.y, core.z, 60, 0.6, 0.6, 0.6, 0.7);
        server.sendParticles(ParticleContent.BARK_CHIP.get(), core.x, core.y, core.z, 40, 0.8, 0.8, 0.8, 0.5);
        final List<LivingEntity> struck = new java.util.ArrayList<>(players);
        struck.addAll(minions());
        for (LivingEntity player : struck) {
            if (!sheltered(player.position(), player.getEyeHeight())
                    && BossBlow.hurt(player, damageSources().indirectMagic(this, this), power() * 10 / 7)) {
                final Vec3 away = new Vec3(player.getX() - getX(), 0, player.getZ() - getZ()).normalize().scale(1.2);
                player.setDeltaMovement(away.x, 0.4, away.z);
                player.hurtMarked = true;
            }
        }
    }

    /** Le souffle qui s'etend : un mur de lumiere, coupe net par les piliers. */
    private void wave(ServerLevel server) {
        final double reach = (Action.BURST.ticks - left) * 1.6;
        if (reach > radius()) {
            return;
        }
        final Vec3 heart = chest();
        for (int i = 0; i < 60; i++) {
            final double a = i * Math.PI / 30;
            final Vec3 at = home.add(Math.cos(a) * reach, 1.2, Math.sin(a) * reach);
            if (level().clip(new ClipContext(heart, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                server.sendParticles(i % 3 == 0 ? ParticleContent.RIFT_DUST_PUFF.get() : ParticleContent.shard(awakened()), at.x, home.y + 0.4, at.z, 0,
                        Math.cos(a) * 0.6, 0.8, Math.sin(a) * 0.6, 0.4);
            }
        }
    }

    private void larvae(ServerLevel server) {
        final int living = level().getEntitiesOfClass(BarkLarva.class, new AABB(home, home).inflate(radius(), 12, radius())).size();
        for (int i = living; i < Math.min(8, 2 + 2 * crowd); i++) {
            final double a = random.nextDouble() * Math.PI * 2;
            final BarkLarva larva = RiftCreatures.BARK_LARVA.get().create(server);
            if (larva != null) {
                larva.moveTo(home.x + Math.cos(a) * (radius() - 4), home.y, home.z + Math.sin(a) * (radius() - 4), random.nextFloat() * 360, 0);
                larva.finalizeSpawn(server, server.getCurrentDifficultyAt(larva.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                larva.setTarget(getTarget());
                server.addFreshEntity(larva);
                server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), larva.getX(), larva.getY() + 0.4, larva.getZ(), 8, 0.4, 0.3, 0.4, 0.02);
            }
        }
    }

    /** Blocs du plafond, au-dessus des joueurs et au hasard ; une ombre de poussiere les annonce. */
    private void rubble(ServerLevel server, List<Player> players, int extra) {
        for (int i = 0; i < players.size() + extra; i++) {
            final double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 18;
            final Vec3 at = i < players.size() ? players.get(i).position() : home.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (home(at.x, at.z) > radius() - 6) {
                continue;
            }
            final BlockPos top = BlockPos.containing(at.x, home.y + 15, at.z);
            zones(server).circle(new Vec3(top.getX() + 1, home.y, top.getZ() + 1), 1.6, 28);
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    final BlockPos from = top.offset(dx, random.nextInt(2), dz);
                    if (level().getBlockState(from).isAir()) {
                        final FallingBlockEntity block = FallingBlockEntity.fall(level(), from, ForestArena.rubble());
                        block.disableDrop();
                        block.setHurtsEntities(0.7f, 9);
                    }
                }
            }
        }
    }

    private void charge(ServerLevel server, @Nullable Player target) {
        // une seconde pour prendre son elan, en suivant la cible des yeux
        if (left > 50) {
            turn(target, 7);
            heading = Vec3.directionFromRotation(0, getYRot());
            if (left == Action.CHARGE.ticks - 1 || left == 63) {
                // sa trajectoire au sol : de quoi viser un pilier (l'elan d'une triple charge est plus court)
                if (left == 63 ? hasLane < tickCount - 10 : true) {
                    hasLane = tickCount;
                    zones(server).lane(2.8, left - 50);
                }
            }
            // il gratte deux fois le sol du pied droit (animation charge_start)
            if (left == 64 || left == 58) {
                final Vec3 foot = front(-0.8).add(heading.yRot(-Mth.HALF_PI).scale(0.7));
                server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), foot.x, getY() + 0.3, foot.z, 9, 0.5, 0.15, 0.5, 0.04);
                server.sendParticles(ParticleContent.BARK_CHIP.get(), foot.x, getY() + 0.3, foot.z, 8, 0.3, 0.1, 0.3, 0.2);
            }
            return;
        }
        if (left == 50) {
            sound(SoundContent.GUARDIAN_ROAR, 2.5f);
        }
        if (left % 2 == 0) {
            final Vec3 back = front(-1.5);
            server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), back.x, getY() + 0.3, back.z, 5, 0.9, 0.15, 0.9, 0.02);
            server.sendParticles(ParticleContent.BARK_CHIP.get(), back.x, getY() + 0.3, back.z, 4, 0.8, 0.1, 0.8, 0.15);
        }
        setDeltaMovement(heading.x * 0.75, getDeltaMovement().y, heading.z * 0.75);
        hasImpulse = true;
        for (LivingEntity victim : near(front(1), 2.8, 4)) {
            if (victim.invulnerableTime <= 10) {
                hit(victim, power() * 1.3f, 1.6, 0.6, true);
            }
        }
        smash(front(2), 3);
        final Vec3 ahead = front(2.4);
        final ForestArena.Impact impact = awakened() ? CryptArena.strike(server, this, heading) : ForestArena.breakPillar(server, this, heading);
        if (impact != ForestArena.Impact.NONE) {
            rubble(server, players(), 4);
            sound(SoundContent.GUARDIAN_SLAM, 3f);
            act(Action.STUNNED);
            rushes = 0;
            if (sealed()) {
                left = 60;
                if (impact == ForestArena.Impact.PILLAR) {
                    crack(server, target);
                }
            }
        } else if (home(ahead.x, ahead.z) > radius() - 0.5) {
            sound(SoundContent.GUARDIAN_SLAM, 2f);
            rubble(server, players(), 2);
            if (rush(target)) {
                setDeltaMovement(heading.scale(-0.3));
                return;
            }
            act(Action.STUNNED);
        }
        if (action() == Action.STUNNED) {
            setDeltaMovement(heading.scale(-0.3));
        }
    }

    /** Un pilier vient de le briser : le seul degat de cette phase. */
    private void crack(ServerLevel server, @Nullable Player lure) {
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 3f);
        sound(SoundContent.GUARDIAN_HURT_HEART, 3f);
        server.sendParticles(ParticleContent.shard(awakened()), getX(), getY() + 4, getZ(), 80, 1.8, 2.5, 1.8, 0.35);
        server.sendParticles(ParticleContent.BARK_CHIP.get(), getX(), getY() + 3, getZ(), 60, 1.5, 2, 1.5, 0.3);
        invulnerableTime = 0;
        final float cost = getMaxHealth() * (awakened() ? AWAKENED_PILLAR_COST : PILLAR_COST);
        super.hurt(lure == null ? damageSources().generic() : damageSources().playerAttack(lure),
                awakened() ? cost : Math.max(0.01f, Math.min(cost, getHealth() - getMaxHealth() * TRIALS[1])));
        challenge();
    }

    /** Une enigme commence si sa vie est au seuil qui l'attend. */
    private void challenge() {
        if (awakened() || trials >= TRIALS.length || !isAlive() || home == null || arena() == null || getHealth() > getMaxHealth() * TRIALS[trials] + 0.5f) {
            return;
        }
        atCenter(Action.IMMORTAL);
        if (trials == 1) {
            // la phase des charges est finie, meme si l'enigme echoue
            entityData.set(SEALED, false);
            entityData.set(PHASE, (byte) 2);
        }
    }

    // --- Coups recus ---

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.FALLING_BLOCK)
                || source.getEntity() instanceof RiftMonster;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        final Entity attacker = source.getEntity();
        // pas de tir depuis l'entree ni de piege lointain : il faut etre dans l'arene
        if (attacker instanceof Player player && home != null && !player.isCreative() && !fighting(player)) {
            return false;
        }
        if (action() == Action.SLEEP) {
            // eteinte, la machine ne repond qu'a son levier
            if (!awakened()) {
                start();
            }
            return false;
        }
        final Vec3 from = source.getSourcePosition();
        final boolean front = from == null || Vec3.directionFromRotation(0, getYRot())
                .dot(new Vec3(from.x - getX(), 0, from.z - getZ()).normalize()) > -0.5;
        final boolean heart = heartOpen() && front;
        if (untouchable()) {
            if (tickCount % 4 == 0) {
                sound(SoundContent.GUARDIAN_SHIELD_HIT, 1.5f);
            }
            return false;
        }
        float dealt = heart ? amount : amount * BARK;
        // tirer de loin reste moins rentable que venir frapper le coeur
        if (heart && (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile)) {
            dealt *= SHOT;
        }
        // une enigme l'attend a ce seuil : aucun coup ne peut le faire descendre plus bas
        final boolean guarded = !awakened() && home != null && arena() != null && trials < TRIALS.length;
        if (awakened() && stage <= AWAKENED_PHASES.length) {
            dealt = Math.min(dealt, getHealth() - getMaxHealth() * AWAKENED_PHASES[stage - 1]);
        }
        if (guarded) {
            dealt = Math.min(dealt, getHealth() - getMaxHealth() * TRIALS[trials] + 0.01f);
        }
        final boolean hurt = dealt > 0 && super.hurt(source, dealt);
        if (guarded) {
            challenge();
        }
        if (awakened() && phaseOver() && (action() == Action.STUNNED || action() == Action.EXHAUSTED)) {
            // le coeur se referme aussitot
            left = 1;
        }
        if (hurt) {
            final Vec3 at = front(1.6);
            final ServerLevel server = (ServerLevel) level();
            final boolean crit = critTick == tickCount && attacker != null && attacker == source.getDirectEntity() && attacker.getId() == critBy;
            if (heart && crit) {
                critical(server, at);
            } else if (heart) {
                sound(SoundContent.GUARDIAN_HURT_HEART, 2f);
                server.sendParticles(ParticleContent.flare(awakened()), at.x, getY() + 4.1, at.z, 1, 0, 0, 0, 0);
                server.sendParticles(ParticleContent.shard(awakened()), at.x, getY() + 4.1, at.z, 14, 0.3, 0.3, 0.3, 0.28);
            } else if (crit) {
                sound(SoundContent.GUARDIAN_CRIT_BARK, 2f);
                final Vec3 eye = attacker.getEyePosition(), on = getBoundingBox().clip(eye, eye.add(attacker.getLookAngle().scale(8))).orElse(at.add(0, 2, 0));
                server.sendParticles(ParticleContent.BARK_CHIP.get(), on.x, on.y, on.z, 18, 0.25, 0.25, 0.25, 0.22);
                server.sendParticles(ParticleContent.shard(awakened()), on.x, on.y, on.z, 5, 0.15, 0.15, 0.15, 0.2);
            } else {
                sound(SoundContent.GUARDIAN_HURT_BARK, 1.5f);
            }
        }
        return hurt;
    }

    /** Coup critique sur le coeur : grand eclat, couronne d'eclats de cristal et lueurs qui flamboient (demande de Luc, 26 decembre 2026). */
    private void critical(ServerLevel server, Vec3 at) {
        sound(SoundContent.GUARDIAN_CRIT_HEART, 2.5f);
        level().broadcastEntityEvent(this, CRIT_EVENT);
        final double y = getY() + 4.1;
        server.sendParticles(ParticleContent.critFlare(awakened()), at.x, y, at.z, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleContent.sap(awakened()), at.x, y, at.z, 16, 0.5, 0.5, 0.5, 0.12);
        // la couronne s'ouvre face au joueur
        final Vec3 out = Vec3.directionFromRotation(0, getYRot()), side = new Vec3(-out.z, 0, out.x);
        for (int i = 0; i < 24; i++) {
            final double a = Math.PI * 2 * i / 24, speed = i % 2 == 0 ? 0.62 : 0.4;
            final Vec3 way = side.scale(Math.cos(a)).add(0, Math.sin(a), 0).add(out.scale(0.35)).scale(speed);
            // nombre 0 : la direction est donnee, pas tiree au sort
            server.sendParticles(ParticleContent.shard(awakened()), at.x, y, at.z, 0, way.x, way.y, way.z, 1);
        }
    }

    /** Minecraft previent d'un coup critique juste avant de l'infliger. */
    static void onCritical(CriticalHitEvent event) {
        if (event.isCriticalHit() && event.getTarget() instanceof SylvanGuardian guardian && !guardian.level().isClientSide) {
            guardian.critTick = guardian.tickCount;
            guardian.critBy = event.getEntity().getId();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CRIT_EVENT) {
            critTick = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Client : force de l'embrasement apres un coup critique, de 1 a 0. */
    public float critFlash(float partial) {
        return Math.clamp(1 - (tickCount + partial - critTick) / 8, 0, 1);
    }

    @Override
    protected void playHurtSound(DamageSource source) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel server) || home == null) {
            return;
        }
        level().getEntitiesOfClass(BarkLarva.class, new AABB(home, home).inflate(radius() + 4, 12, radius() + 4)).forEach(LivingEntity::kill);
        level().getEntitiesOfClass(RootSpike.class, new AABB(home, home).inflate(radius() + 4)).forEach(Entity::discard);
        level().getEntitiesOfClass(BarkGolem.class, new AABB(home, home).inflate(radius() + 4, 12, radius() + 4)).forEach(BarkGolem::crumble);
        // les champs de cristaux s'ouvrent a tous ceux qui l'ont combattu
        for (UUID id : fighters) {
            if (server.getPlayerByUUID(id) instanceof ServerPlayer player) {
                fr.luc.therift.dimension.rift.BiomeGaze.unlock(player, fr.luc.therift.dimension.world.GiantIslands.Kind.CRYSTAL, true);
                final java.util.function.Consumer<String> won = name -> fr.luc.therift.dimension.progress.Milestones.award(player, "adventure/" + name);
                won.accept(awakened() ? "reactivated" : "guardian");
                if (awakened() ? !refilled : !fallen) {
                    won.accept(awakened() ? "power_cut" : "flawless");
                }
            }
        }
        if (awakened()) {
            CryptArena.conquered(server, blockPosition(), (int) fighters.stream().filter(id -> server.getPlayerByUUID(id) != null).count());
            return;
        }
        // un fragment par combattant (le premier vient de la table de butin)
        int present = 0;
        for (UUID id : fighters) {
            if (server.getPlayerByUUID(id) instanceof ServerPlayer player) {
                present++;
                RiftVoice.trigger(player, RiftVoice.Scene.BOSS_FOREST);
            }
        }
        for (int i = 1; i < present; i++) {
            spawnAtLocation(ItemContent.FOREST_FRAGMENT.get());
        }
        ForestArena.defeated(server, this);
    }

    /** Match retour : son butin est dans les coffres qu'il laisse. */
    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> getDefaultLootTable() {
        return awakened() ? net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY : super.getDefaultLootTable();
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel server) {
            if (deathTime % 6 == 0) {
                server.sendParticles(ParticleContent.BARK_CHIP.get(), getX(), getY() + 3, getZ(), 30, 1.5, 2.5, 1.5, 0.15);
                server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), getX(), getY() + 1, getZ(), 8, 1.8, 1, 1.8, 0.03);
            }
            if (deathTime >= DEATH_TICKS && !isRemoved()) {
                level().broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
        }
    }

    // --- Barre de vie ---

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
        gate.removePlayer(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && tickCount % 10 == 0 && home != null) {
            final boolean fighting = action() != Action.SLEEP && isAlive();
            for (ServerPlayer player : server.players()) {
                if (fighting && player.position().closerThan(home, 48) && Math.abs(player.getY() - home.y) < 28) {
                    bar.addPlayer(player);
                } else {
                    bar.removePlayer(player);
                }
            }
        }
        if (level().isClientSide && heartOpen() && tickCount % 2 == 0) {
            final Vec3 at = Vec3.directionFromRotation(0, yBodyRot).scale(1.6).add(position());
            level().addParticle(ParticleContent.sap(awakened()), at.x + random.nextGaussian() * 0.3, getY() + 4.1 + random.nextGaussian() * 0.3, at.z + random.nextGaussian() * 0.3,
                    random.nextGaussian() * 0.03, 0.02, random.nextGaussian() * 0.03);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (level() instanceof ServerLevel server && home != null) {
            if (awakened()) {
                CryptArena.reopen(server, blockPosition());
            } else {
                ForestArena.reopen(server, blockPosition());
            }
        }
        bar.removeAllPlayers();
        gate.removeAllPlayers();
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    // --- Divers ---

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundContent.GUARDIAN_STEP.get(), 1.5f, 1f);
    }

    @Override
    protected float nextStep() {
        return moveDist + 2.5f;
    }

    @Override
    protected Vec3 maybeBackOffFromEdge(Vec3 motion, MoverType mover) {
        return motion;
    }

    @Override
    public boolean canUsePortal(boolean vehicles) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
