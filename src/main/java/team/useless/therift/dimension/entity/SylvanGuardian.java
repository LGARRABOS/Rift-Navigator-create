package team.useless.therift.dimension.entity;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.network.ZonePayload;
import team.useless.therift.dimension.content.WorkshopContent;
import team.useless.therift.dimension.dungeon.ArenaTrial;
import team.useless.therift.dimension.dungeon.CryptArena;
import team.useless.therift.dimension.dungeon.DungeonSite;
import team.useless.therift.dimension.dungeon.ForestArena;
import team.useless.therift.dimension.dungeon.GuardianScene;
import team.useless.therift.dimension.rift.RiftVoice;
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
 * Sylvan Guardian, boss of the petrified forest dungeon (fight approved by the team on 24 December 2026). Its bark stops three quarters of the blows; its heart
 * opens for 7 s after two attacks (or 12 s of fighting).
 * <p> Phase 1: punch to the ground, sweep, roots against those who stay far away. At 75% then 50%, it roots itself and becomes immortal until a puzzle is
 * solved in a side room ({@link ArenaTrial}). Between the two puzzles: no blow lands ({@link #sealed}), only a charge into a standing pillar hurts it (four or
 * five); between two charges, at least two other attacks; blocks falling from the ceiling. After the second: larvae, rocks, a blast from which only a pillar
 * protects, heart regularly open, until its death (order of the last two phases swapped at the team's request, 25 December 2026). {@link #phase} says how it fights
 * (3: by charges), {@link #stage} where the fight stands. No advice on screen, at the team's request. The arena closes 20 s after its awakening. Each attack is
 * announced a second ahead. Not saved: {@link ForestArena} puts it back, asleep and at full health, when a player approaches the arena.
 *  Optional rematch ({@link #awaken}, asked by the team on 25 December 2026): the same, with twice the health, stronger and faster, in the forgotten workshop under
 * the crypts ({@link CryptArena}), with extra attacks (waves to jump, crystal rain, grasp, root spiral, triple charge, electrified slabs). Its heart only opens
 * if the coils recharging it are cut in time; at the end, cutting down a charged golem near a coil lights it again, and the Guardian must be made to charge
 * into it before it goes out.
 */
public class SylvanGuardian extends RiftMonster {
    public enum Action {
        SLEEP(0), WAKE(60), IDLE(0), SLAM(40), SWEEP(36), ROOTS(50), ROAR(40), EXHAUSTED(140), CHARGE(70), STUNNED(100),
        IMMORTAL(0),
        /** Crystal shards in a fan, in three volleys. */
        VOLLEY(48),
        /** Lobbed rock. */
        HURL(40),
        /** It gathers light in the middle of the arena, then the blast: sheltered by a pillar or hurt. */
        GATHER(110), BURST(30),
        /** Rematch: three ground waves, to be jumped. */
        QUAKE(76),
        /** Rematch: crystals fall on the players. */
        RAIN(80),
        /** Rematch: it draws the farthest player to it, except behind a pillar, then strikes. */
        GRASP(46),
        /** Rematch: three arms of roots turn around it. */
        SPIRAL(130),
        /** Rematch: the coils recharge it, untouchable, until all of them are cut. */
        RECHARGE(340),
        /** Rematch: every other slab discharges, then the other half. */
        OVERLOAD(100),
        /** It walks to the middle of the arena before an attack held there. */
        RETURN(240),
        /** Same, already untouchable: puzzle or coils. */
        RETREAT(240);

        final int ticks;

        Action(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BYTE);
    /** Charge phase in an arena: nothing reaches it any more, except a pillar. */
    private static final EntityDataAccessor<Boolean> SEALED = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BOOLEAN);
    /** Rematch. */
    private static final EntityDataAccessor<Boolean> AWAKENED = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BOOLEAN);
    /**
     * Rematch: extra health and strength, share of health of a pillar (four or five coils out of eight), attacks before a
     * recharge.
     */
    private static final double AWAKENED_HEALTH = 1, AWAKENED_POWER = 0.4;
    /** Pillars destroyed by its charges, and their regrowth. */
    public final team.useless.therift.dimension.dungeon.ArenaPillars pillars = new team.useless.therift.dimension.dungeon.ArenaPillars();
    private static final float AWAKENED_PILLAR_COST = 0.055f, RECHARGE_HEAL = 0.06f;
    private static final int AWAKENED_STAMINA = 4, AWAKENED_TIRED_TICKS = 560, BROKEN_TICKS = 140, MAX_COILS = 2;
    /** Last phase of the rematch: charged mini golems, the only ones able to light a coil again (asked by the team, 26 December 2026). */
    private static final int MOST_GOLEMS = 5;
    /**
     * Time between two reinforcements, alone then with four or more; for a golem, it starts from zero when one of them falls (asked by the team, 27 December
     * 2026).
     */
    private static final int LARVAE_ALONE = 1000, LARVAE_TEAM = 600, GOLEM_ALONE = 180, GOLEM_TEAM = 120;
    private static final double GOLEM_REACH = 5;
    /** Coils: time to cut those recharging it, and how long a relit coil lasts; less with several players (asked by the team, 26 December 2026). */
    private static final int RECHARGE_TICKS = 340, COIL_TICKS = 260, TICKS_PER_FIGHTER = 40, LEAST_RECHARGE = 220, LEAST_COIL = 180;
    /** Speed of a ground wave, in blocks per tick. */
    private static final double WAVE_SPEED = 0.65;
    /** Share of health a pillar costs it: from 62 to 65% down to the second puzzle, at 50%, four or five pillars. */
    private static final float PILLAR_COST = 0.035f;
    /** Rematch: health (share) where phases 2 and 3 begin. A blow never goes lower before the phase change. */
    private static final float[] AWAKENED_PHASES = {0.6f, 0.26f};
    /** Health (share) it regains when a puzzle is not solved in time. */
    private static final float TRIAL_HEAL = 0.1f;
    /** Ticks between two blasts, in phase 2 then 3. */
    private static final int GATHER_EVERY = 700, LAST_GATHER_EVERY = 480;
    /** Share of damage that gets through the bark. */
    private static final float BARK = 0.25f;
    /** Share of a projectile's damage on the open heart (rule chosen by the team, 26 December 2026). */
    private static final float SHOT = 0.5f;
    @Nullable
    private LivingEntity blocker;
    /** Health (share) below which it does not drop before the puzzle, and health the puzzle costs it. */
    private static final float[] TRIALS = {0.75f, 0.5f};
    private static final float[] TRIAL_COST = {0.1f, 0.05f};
    /** Ticks between the awakening and the closing of the arena. */
    private static final int LOCK_TICKS = 400;
    /** At the latest, the heart opens after this time of fighting. */
    private static final int TIRED_TICKS = 240;
    /** First phase, more demanding (asked by the team on 24 December 2026): three or four attacks, then 4 s of open heart (the last one too). */
    private static final int FIRST_TIRED_TICKS = 460, FIRST_OPEN_TICKS = 80;
    private static final int LEAVE_TICKS = 600, DEATH_TICKS = 80;

    /** Closing of the arena, drawn like the time of the puzzles ({@code client/BossBars}). */
    private final ServerBossEvent gate = new ServerBossEvent(Component.translatable("message.therift.arena_closing"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    /** For advancements: a fighter died, a recharge went to the end. */
    private boolean fallen, refilled;
    @Nullable
    private Vec3 home;
    private static final byte CRIT_EVENT = 71;
    /** Last critical hit received: its tick and its author. */
    private int critTick = -100, critBy;
    /** Cutscene ticks before it stands up, then until the start of the fight. */
    private int intro, staged;
    private int locked, left, attacks, rest, alone, crowd = 1, nextLarvae, nextGolem, golemsLeft, lastSlow, awake, tired, trials, stage = 1, stamina = 3;
    /** Attacks since the last charge, next blast, last ranged attack. */
    private int calm, nextGather, lastRanged = -1;
    @Nullable
    private ArenaTrial trial;
    /** What it will do once it reaches the middle. */
    private Action planned = Action.IDLE;
    private Vec3 heading = Vec3.ZERO;
    /** Rematch: radius of the current waves and those they have hit, charges left, last new attack. */
    private final java.util.Map<double[], Set<UUID>> waves = new java.util.LinkedHashMap<>();
    @Nullable
    private Action lastNew;
    @Nullable
    private Player prey;
    /** Next volley: where it will start. */
    @Nullable
    private Vec3 aimed;
    private int rushes, hasLane = -20;
    /** Last phase of the rematch: relit coils and tick when they go out. */
    private final java.util.Map<Integer, Integer> coils = new java.util.HashMap<>();
    /** Client: tick of the last action change, for the animation. */
    private int changedAt;
    /** Client: previous action. */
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

    // --- State ---

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    /** Client: it is stunned because its coils have just been cut. */
    public boolean unplugged() {
        return before == Action.RECHARGE;
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    public float since(float partial) {
        return tickCount - changedAt + partial;
    }

    /** Heart exposed: the only moment when blows land. */
    public boolean heartOpen() {
        final Action a = action();
        return !sealed() && (a == Action.EXHAUSTED || a == Action.STUNNED
                || phase() == 3 && a != Action.SLEEP && a != Action.WAKE && a != Action.IMMORTAL && a != Action.RETURN && a != Action.RETREAT);
    }

    /**
     * No blow lands: the bar and the damage read the same rule, otherwise one contradicts the other (seen by the team, 28 December 2026: stunned by
     * a coil, the bar regained its colour although it was still untouchable). The roar announces a phase: the blows of the previous one stop
     * there.
     */
    private boolean untouchable() {
        return switch (action()) {
            case SLEEP, IMMORTAL, RECHARGE, RETREAT, ROAR -> true;
            default -> sealed() || phaseOver();
        };
    }

    /** Blows no longer land, it must be made to charge into a pillar. */
    public boolean sealed() {
        return entityData.get(SEALED);
    }

    public boolean awakened() {
        return entityData.get(AWAKENED);
    }

    /** Rematch version; to be called before adding it to the world. */
    public void awaken() {
        entityData.set(AWAKENED, true);
        // no puzzle: the coils replace them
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

    /** No name shown above it: it is on its health bar. */
    @Override
    protected Component getTypeName() {
        return awakened() ? Component.translatable("entity.therift.sylvan_guardian_reactivated") : super.getTypeName();
    }

    private Telegraph zones(ServerLevel server) {
        return new Telegraph(server, this, home, radius());
    }

    /** The lever has just started it again. */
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

    /** Asleep, and no cutscene is waking it. */
    public boolean dormant() {
        return action() == Action.SLEEP && intro == 0;
    }

    private double radius() {
        return awakened() ? CryptArena.RADIUS : ForestArena.RADIUS;
    }

    /** Dungeon whose arena it occupies, or null (egg). */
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

    /** Players fighting: in the arena, alive, neither in Creative nor in Spectator. */
    private List<Player> players() {
        return level().getEntitiesOfClass(Player.class, new AABB(home, home).inflate(radius() + 20, 28, radius() + 20),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && fighting(p));
    }

    /** In the arena or one of its side rooms. */
    private boolean fighting(Entity e) {
        return home(e.getX(), e.getZ()) <= radius() + 1 || ForestArena.inFight(level(), e.blockPosition());
    }

    /** Small monsters of the round room: its area attacks hurt them too. */
    private List<net.minecraft.world.entity.Mob> minions() {
        return BossBlow.minions(level(), new AABB(home, home).inflate(radius(), 12, radius())).stream().filter(m -> home(m.getX(), m.getZ()) <= radius()).toList();
    }

    /** Those its roots reach: in the round room. */
    private List<Player> reachable(List<Player> players) {
        return players.stream().filter(p -> home(p.getX(), p.getZ()) <= radius()).toList();
    }

    // --- Brain ---

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        final ServerLevel server = (ServerLevel) level();
        if (home == null) {
            home = position();
        }
        final List<Player> players = players();
        bar.setProgress(getHealth() / getMaxHealth());
        // white: untouchable (the mod's bar then shows its crystal shell)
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
            // everyone is dead or gone: the arena and the guardian return to their initial state
            discard();
            return;
        }
        if (staged > 0) {
            // the awakening scene: the fight waits until players have control back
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
                    // both its fists touch the ground, three blocks in front of it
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
                // the one it has just drawn in is in front of it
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

    /** The arena closes {@link #LOCK_TICKS} after the awakening; a bar empties in the meantime. */
    private void lock(ServerLevel server, List<Player> players) {
        awake++;
        final int more = LOCK_TICKS - awake;
        if (awake == 2 || more >= 0 && more % 20 == 0) {
            for (ServerPlayer p : server.players()) {
                if (!p.position().closerThan(home, 60)) {
                    gate.removePlayer(p);
                    continue;
                }
                // the puzzle has its own bar: a third would go off the screen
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
        // nobody inside: wait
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

    /** Rooted in the middle, untouchable, until the end of the puzzle. */
    private void immortal(ServerLevel server, List<Player> players) {
        center();
        if (trial == null) {
            act(Action.IDLE);
            return;
        }
        // its roots give no respite to those who stay in the arena
        if (tickCount % 70 == 0) {
            roots(reachable(players));
        }
        // sent again every second: the client clears it without news, and someone arriving midway receives it too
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
            // it goes back to fighting with a little health: the puzzle will await it again at the same threshold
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
        // the next phase begins at once, health intact: no open heart between the two
        attacks = 0;
        tired = tickCount;
        act(Action.IDLE);
    }

    /** Its health is at the end of the current phase: no blow lands until the next (asked by the team, 26 December 2026). */
    private boolean phaseOver() {
        if (awakened()) {
            return stage <= AWAKENED_PHASES.length && getHealth() <= getMaxHealth() * AWAKENED_PHASES[stage - 1] + 0.01f;
        }
        return home != null && arena() != null && stage <= trials;
    }

    /**
     * Does {@code action} in the middle of the arena: it walks there first (asked by the team, 26 December 2026), and nothing begins before.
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
        // very close, or with no path: straight ahead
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

    /** In the middle: the puzzle, the coils or the attack begins. */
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

    /** Keeps it in the middle of the arena. */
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

    /** Health: 250, and half more per extra player, up to four ({@link BossHealth}); the share already lost stays lost. */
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
            // first fight: charges first, then the phase where the heart opens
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
        // a lit coil attracts it: no blast, and no more than one attack before charging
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
        // charge phase: two or three other attacks between two charges; rematch: two at most
        if (phase() == 3 && (awakened() ? calm >= (coils.isEmpty() ? 2 : 1) || distance > 7 && random.nextInt(3) > 0 : calm >= 3 || calm == 2 && random.nextBoolean())) {
            heading = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
            attacks++;
            calm = 0;
            act(Action.CHARGE);
            return;
        }
        // out of reach (perched, or far): roots, shards or rock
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

    /** Ranged attack, never the same one twice in a row; the rock from phase 2 on. */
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

    // --- Attacks of the rematch ---

    /** One of the new attacks, never the same one twice in a row; spiral and triple charge from phase 2 on. */
    private void novelty(Player target, double distance) {
        final List<Action> choice = new java.util.ArrayList<>(List.of(Action.QUAKE, Action.RAIN, Action.OVERLOAD));
        if (distance > 8) {
            choice.add(Action.GRASP);
        }
        if (phase() >= 2) {
            choice.add(Action.SPIRAL);
        }
        if (phase() == 2) {
            // in the last phase, each charge already counts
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

    /** Sets off at once at the target again, with a shorter run-up; false if that was the last charge. */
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

    /** A share of time less per extra fighter. */
    private int coilTime(int alone, int least) {
        return Math.max(least, alone - TICKS_PER_FIGHTER * (crowd - 1));
    }

    /** The ground waves widen to the wall: a jump is enough, the pillars stop nothing. */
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

    /** A circle on the ground, then a crystal falling on it; it aims at where the player is, moving is enough. */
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

    /** A second and a half to get behind a pillar; otherwise the target is drawn to its feet. */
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
            // sheltered, nothing holds them any more: the beam breaks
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

    /** Three arms of roots turning around it, in the middle of the arena; players pass between the arms. */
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

    /** Rooted in the middle, fed by the lit coils; its defence goes on. */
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

    /** Too late: it has regained health, and releases the excess in a blast. */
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

    /** A player touches a coil: they cut those feeding it; in the last phase, they relight them to lure it there. */
    public void coil(ServerLevel server, DungeonSite site, int i, Player player) {
        if (action() == Action.RECHARGE) {
            CryptArena.light(server, site, i, WorkshopContent.CoilState.OFF);
        } else {
            // by hand, it does not respond: a golem's energy is needed
            server.playSound(null, player.blockPosition(), SoundContent.PUZZLE_WRONG.get(), SoundSource.BLOCKS, 0.8f, 0.8f);
        }
    }

    /** Last phase of the rematch. */
    private boolean charging() {
        return awakened() && phase() == 3 && arena() != null;
    }

    /** Wait between two reinforcements: `alone` for a single player, `team` from four on. */
    public static int pace(int alone, int team, int fighters) {
        return team + (alone - team) * Math.max(0, 4 - fighters) / 3;
    }

    /**
     * Raises the charged golems in the middle of the arena, far from the coils; an arc runs to the coil their death would
     * relight.
     */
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

    /** Nearest coil standing and unlit, within reach of a golem; -1 otherwise. */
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

    /** A charged golem has just fallen: its energy relights the nearby coil, or is lost. */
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

    /** The relit coils go out by themselves, and light the way in the meantime. */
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

    /** Every other slab crackles for a second and a half, then discharges; then the other half. */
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

    // --- Attacks ---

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

    /**
     * Called when a shield has just stopped one of its blows (nothing happens to a protected player, for example after a
     * journey).
     */
    public void onBlockedBy(LivingEntity victim) {
        blocker = victim;
    }

    /**
     * @param heavy ground slam or charge: a shield absorbs the damage, but it drops and its bearer is pushed back all the
     * same
     */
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
                // the dust streams to the edge of the blow
                server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.x + Math.cos(a) * r, getY() + 0.3, at.z + Math.sin(a) * r, 0, Math.cos(a), 0.3, Math.sin(a), 0.12);
            }
        }
        server.sendParticles(ParticleContent.BARK_CHIP.get(), at.x, getY() + 0.4, at.z, 60, 2.2, 0.2, 2.2, 0.35);
        server.sendParticles(ParticleContent.shard(awakened()), at.x, getY() + 0.4, at.z, 24, 1.2, 0.2, 1.2, 0.4);
        for (LivingEntity victim : near(at, 6.5, 2.5)) {
            // the wave passes under those who jump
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

    /** Blocks placed by players: swept away. Those of the dungeon do not move. */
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
        // and one under each player, wherever they are on the ground
        for (Player p : players) {
            RootSpike.grow(this, p.getX(), home.y, p.getZ(), 4, power() * 0.95f);
        }
    }

    /** Height of its heart, where the shards and the blast start. */
    private Vec3 chest() {
        return new Vec3(getX(), home.y + 4.1, getZ());
    }

    /** A second's warning, then three fans of shards; a pillar stops them. */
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
            // the next one goes where a player is now: its sector is shown at once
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

    /** A rock where its target is; two in the last phase, the second slightly to the side. */
    private void hurl(List<Player> players) {
        for (int i = 0; i < (phase() == 3 ? 2 : 1) && !players.isEmpty(); i++) {
            final Vec3 at = players.get(random.nextInt(players.size())).position();
            final double a = random.nextDouble() * Math.PI * 2, r = i * 4;
            HurledStone.hurl(this, front(2).add(0, 6.5, 0), new Vec3(at.x + Math.cos(a) * r, home.y, at.z + Math.sin(a) * r), power() * 1.1f);
        }
    }

    /** It gathers light; the arena fills with red, except in the shelter of the pillars. */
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
        // the light converges on its heart, denser and denser; there is nothing left to draw in just before the opening
        if (left % 2 != 0 || left < 8) {
            return;
        }
        final Vec3 core = front(1.6).add(0, 4.1, 0);
        for (int i = 0; i < 3 + (Action.GATHER.ticks - left) / 18; i++) {
            final Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.7, random.nextGaussian()).normalize().scale(4 + random.nextDouble() * 4);
            // speed that brings the drop to the heart when it goes out (friction of client/BossEffects)
            server.sendParticles(ParticleContent.sap(awakened()), core.x + way.x, core.y + way.y, core.z + way.z, 0, -way.x, -way.y, -way.z, 0.085);
        }
    }

    /** Places sheltered from the blast, behind each pillar as seen from it. */
    public List<Vec3> shelters(ServerLevel server) {
        return (awakened() ? CryptArena.standing(server, CryptArena.site(server, BlockPos.containing(home)))
                : ForestArena.pillars(ForestArena.site(server, BlockPos.containing(home)))).stream()
                .map(p -> p.add(new Vec3(p.x - getX(), 0, p.z - getZ()).normalize().scale(2)))
                .filter(p -> home(p.x, p.z) < radius() - 0.5 && sheltered(p, 1.62)).toList();
    }

    /**
     * Half-block cells sheltered from the blast, as {@link ZonePayload#safe} expects them. A cell is sheltered only if its four
     * corners are: what is not red never hits. Computes one point in two in full red, all of them in the shadows.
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
     * Sheltered: at least two of the three lines from its heart to the feet, body and eyes hit the dungeon. A block placed by a
     * player does not count.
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

    /** The blast: ten points of damage through armour for whoever is not sheltered. */
    private void burst(ServerLevel server, List<Player> players) {
        act(Action.BURST);
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 4f);
        final Vec3 heart = chest();
        zones(server).burst(1.6, awakened() ? team.useless.therift.dimension.network.ZonePayload.Tint.LIT : team.useless.therift.dimension.network.ZonePayload.Tint.LIGHT);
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

    /** The blast spreading: a wall of light, cut clean by the pillars. */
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

    /** Blocks from the ceiling, above the players and at random; a shadow of dust announces them. */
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
        // a second to gather momentum, following the target with its eyes
        if (left > 50) {
            turn(target, 7);
            heading = Vec3.directionFromRotation(0, getYRot());
            if (left == Action.CHARGE.ticks - 1 || left == 63) {
                // its trajectory on the ground: enough to aim at a pillar (the run-up of a triple charge is shorter)
                if (left == 63 ? hasLane < tickCount - 10 : true) {
                    hasLane = tickCount;
                    zones(server).lane(2.8, left - 50);
                }
            }
            // it scrapes the ground twice with its right foot (charge_start animation)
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

    /** A pillar has just broken it: the only damage of this phase. */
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

    /** A puzzle begins if its health is at the threshold that awaits it. */
    private void challenge() {
        if (awakened() || trials >= TRIALS.length || !isAlive() || home == null || arena() == null || getHealth() > getMaxHealth() * TRIALS[trials] + 0.5f) {
            return;
        }
        atCenter(Action.IMMORTAL);
        if (trials == 1) {
            // the charge phase is over, even if the puzzle fails
            entityData.set(SEALED, false);
            entityData.set(PHASE, (byte) 2);
        }
    }

    // --- Blows taken ---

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
        // no shooting from the entrance and no distant trap: one must be in the arena
        if (attacker instanceof Player player && home != null && !player.isCreative() && !fighting(player)) {
            return false;
        }
        if (action() == Action.SLEEP) {
            // switched off, the machine responds only to its lever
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
        // shooting from afar stays less worthwhile than coming to strike the heart
        if (heart && (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile)) {
            dealt *= SHOT;
        }
        // a puzzle awaits it at this threshold: no blow can take it lower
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
            // the heart closes at once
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

    /** Critical hit on the heart: big flash, crown of crystal shards and flaring glows (asked by the team, 26 December 2026). */
    private void critical(ServerLevel server, Vec3 at) {
        sound(SoundContent.GUARDIAN_CRIT_HEART, 2.5f);
        level().broadcastEntityEvent(this, CRIT_EVENT);
        final double y = getY() + 4.1;
        server.sendParticles(ParticleContent.critFlare(awakened()), at.x, y, at.z, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleContent.sap(awakened()), at.x, y, at.z, 16, 0.5, 0.5, 0.5, 0.12);
        // the crown opens facing the player
        final Vec3 out = Vec3.directionFromRotation(0, getYRot()), side = new Vec3(-out.z, 0, out.x);
        for (int i = 0; i < 24; i++) {
            final double a = Math.PI * 2 * i / 24, speed = i % 2 == 0 ? 0.62 : 0.4;
            final Vec3 way = side.scale(Math.cos(a)).add(0, Math.sin(a), 0).add(out.scale(0.35)).scale(speed);
            // count 0: the direction is given, not drawn at random
            server.sendParticles(ParticleContent.shard(awakened()), at.x, y, at.z, 0, way.x, way.y, way.z, 1);
        }
    }

    /** Minecraft gives notice of a critical hit just before dealing it. */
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

    /** Client: strength of the flare after a critical hit, from 1 to 0. */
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
        // the crystal fields open to all those who fought it
        for (UUID id : fighters) {
            if (server.getPlayerByUUID(id) instanceof ServerPlayer player) {
                team.useless.therift.dimension.rift.BiomeGaze.unlock(player, team.useless.therift.dimension.world.GiantIslands.Kind.CRYSTAL, true);
                final java.util.function.Consumer<String> won = name -> team.useless.therift.dimension.progress.Milestones.award(player, "adventure/" + name);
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
        // one fragment per fighter (the first comes from the loot table)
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

    /** Rematch: its loot is in the chests it leaves. */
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

    // --- Health bar ---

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

    // --- Miscellaneous ---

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
