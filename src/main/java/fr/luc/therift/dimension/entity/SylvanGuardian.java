package fr.luc.therift.dimension.entity;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.dungeon.ArenaTrial;
import fr.luc.therift.dimension.dungeon.ForestArena;
import fr.luc.therift.dimension.rift.RiftVoice;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Gardien sylvestre, boss du donjon de la foret petrifiee (combat valide par Luc le 24 decembre 2026). Son ecorce arrete
 * les trois quarts des coups ; son coeur s'ouvre 7 s apres deux attaques (ou 12 s de combat).
 * <p>
 * Phase 1 : coup de poing au sol, balayage, racines contre ceux qui restent loin. A 70 % puis 40 %, il s'enracine et devient
 * immortel jusqu'a ce qu'une enigme soit resolue dans une salle laterale ({@link ArenaTrial}). Phase 2 : larves, rochers, souffle
 * dont seul un pilier protege. Phase 3 (25 %) : immortel ({@link #sealed}), seule une charge dans un pilier debout le blesse (cinq au
 * plus, pour huit grands piliers et quatre courts) ; blocs qui tombent du plafond. L'arene se ferme 20 s apres son reveil. Chaque attaque s'annonce une seconde. Pas sauvegarde : {@link ForestArena} le remet,
 * endormi et a pleine vie, quand un joueur approche de l'arene.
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
        GATHER(110), BURST(30);

        final int ticks;

        Action(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BYTE);
    /** Derniere phase dans une arene : plus rien ne l'atteint, sauf un pilier. */
    private static final EntityDataAccessor<Boolean> SEALED = SynchedEntityData.defineId(SylvanGuardian.class, EntityDataSerializers.BOOLEAN);
    /** Part de vie qu'un pilier lui coute. Il entre en derniere phase avec 17 a 25 % de vie : quatre ou cinq piliers. */
    private static final float PILLAR_COST = 0.055f;
    /** Vie (part) sous laquelle les coups ne le font pas descendre avant la derniere phase. */
    private static final float LAST_STAND = 0.17f;
    /** Vie (part) qu'il reprend quand une enigme n'est pas resolue a temps. */
    private static final float TRIAL_HEAL = 0.1f;
    /** Ticks entre deux souffles, en phase 2 puis 3. */
    private static final int GATHER_EVERY = 700, LAST_GATHER_EVERY = 480;
    /** Part des degats qui traverse l'ecorce. */
    private static final float BARK = 0.25f;
    /** Vie (part) sous laquelle il ne descend pas avant l'enigme, et vie que l'enigme lui coute. */
    private static final float[] TRIALS = {0.7f, 0.4f};
    private static final float TRIAL_COST = 0.15f;
    /** Ticks entre le reveil et la fermeture de l'arene. */
    private static final int LOCK_TICKS = 400;
    /** Au plus tard, le coeur s'ouvre apres ce temps de combat. */
    private static final int TIRED_TICKS = 240;
    /** Premiere phase, plus exigeante (demande de Luc du 24 decembre 2026) : trois ou quatre attaques, puis 4 s de coeur ouvert. */
    private static final int FIRST_TIRED_TICKS = 460, FIRST_OPEN_TICKS = 80;
    private static final int LEAVE_TICKS = 600, DEATH_TICKS = 80;

    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    @Nullable
    private Vec3 home;
    private int left, attacks, rest, alone, crowd = 1, nextLarvae, lastSlow, awake, tired, trials, lessons, stamina = 3;
    /** Attaques depuis la derniere charge, prochain souffle, derniere attaque a distance. */
    private int calm, nextGather, lastRanged = -1;
    @Nullable
    private ArenaTrial trial;
    private Vec3 heading = Vec3.ZERO;
    /** Client : tick du dernier changement d'action, pour l'animation. */
    private int changedAt;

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
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            changedAt = tickCount;
        }
    }

    private static final net.minecraft.core.particles.DustParticleOptions WARNING = new net.minecraft.core.particles.DustParticleOptions(
            new org.joml.Vector3f(1f, 0.35f, 0.75f), 1.6f);

    // --- Etat ---

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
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
                || phase() == 3 && a != Action.SLEEP && a != Action.WAKE && a != Action.IMMORTAL);
    }

    /** Derniere phase : les coups ne portent plus, il faut le faire charger dans un pilier. */
    public boolean sealed() {
        return entityData.get(SEALED);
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
        return level().getEntitiesOfClass(Player.class, new AABB(home, home).inflate(ForestArena.RADIUS + 20, 28, ForestArena.RADIUS + 20),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && fighting(p));
    }

    /** Dans l'arene ou une de ses salles laterales. */
    private boolean fighting(Entity e) {
        return home(e.getX(), e.getZ()) <= ForestArena.RADIUS + 1 || ForestArena.inFight(level(), e.blockPosition());
    }

    /** Ceux que ses racines atteignent : dans la salle ronde. */
    private List<Player> reachable(List<Player> players) {
        return players.stream().filter(p -> home(p.getX(), p.getZ()) <= ForestArena.RADIUS).toList();
    }

    private void tell(List<Player> players, String key, Object... args) {
        for (Player p : players) {
            p.displayClientMessage(Component.translatable("message.therift." + key, args), true);
        }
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
        if (action() == Action.SLEEP) {
            tired = tickCount;
            if (players.stream().anyMatch(p -> p.distanceToSqr(this) < 22 * 22)) {
                act(Action.WAKE);
            }
            return;
        }
        for (Player p : players) {
            fighters.add(p.getUUID());
        }
        if (players.size() > crowd || crowd == 1 && tickCount % 20 == 0) {
            join(Math.max(1, players.size()));
        }
        alone = players.isEmpty() ? alone + 1 : 0;
        if (alone >= LEAVE_TICKS) {
            // tout le monde est mort ou parti : l'arene et le gardien reviennent a l'etat de depart
            discard();
            return;
        }
        lock(server, players);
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
        left--;
        rest--;
        switch (action()) {
            case IDLE -> idle(server, target);
            case SLAM -> {
                turn(target, left > 18 ? 6 : 0);
                if (left > 18 && left % 4 == 0) {
                    mark(server, front(3.5), 6.5, false);
                }
                if (left == 18) {
                    slam(server);
                }
            }
            case SWEEP -> {
                turn(target, left > 18 ? 6 : 0);
                if (left > 16 && left % 4 == 0) {
                    mark(server, position(), 7, true);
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
            default -> {
            }
        }
        if (left <= 0 && action() != Action.IDLE) {
            final Action done = action();
            if (done == Action.EXHAUSTED || done == Action.STUNNED) {
                attacks = 0;
                tired = tickCount;
            }
            if (done == Action.GATHER) {
                burst(server, players);
                return;
            }
            act(Action.IDLE);
            rest = done == Action.EXHAUSTED ? 10 : phase() == 3 ? 12 : 22;
        }
    }

    /** L'arene se ferme {@link #LOCK_TICKS} apres le reveil, avec un compte a rebours. */
    private void lock(ServerLevel server, List<Player> players) {
        awake++;
        final int seconds = (LOCK_TICKS - awake) / 20;
        if (awake < LOCK_TICKS && (LOCK_TICKS - awake) % 20 == 0 && (seconds % 10 == 0 || seconds <= 5) || awake == 2) {
            for (ServerPlayer p : server.players()) {
                if (p.position().closerThan(home, 60)) {
                    p.displayClientMessage(Component.translatable("message.therift.arena_closing", Math.max(1, awake == 2 ? 20 : seconds)), true);
                    server.playSound(null, p.blockPosition(), SoundContent.ARENA_WARNING.get(), SoundSource.HOSTILE, 0.8f, 1f);
                }
            }
        }
        // personne dedans : on attend
        if (awake >= LOCK_TICKS && !players.isEmpty() && ForestArena.lock(server, blockPosition(), true)) {
            tell(players, "arena_locked");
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
        final ArenaTrial.Outcome outcome = trial.tick(server, this, players, crowd);
        if (outcome == ArenaTrial.Outcome.RUNNING) {
            return;
        }
        trial = null;
        if (outcome == ArenaTrial.Outcome.FAILED) {
            // il repart au combat avec un peu de vie : l'enigme l'attendra de nouveau au meme seuil
            setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * TRIAL_HEAL));
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 4, getZ(), 80, 1.8, 2.5, 1.8, 0);
            attacks = 0;
            tired = tickCount;
            act(Action.ROAR);
            tell(players, "trial_failed");
            return;
        }
        trials++;
        setHealth(Math.max(1, getHealth() - getMaxHealth() * TRIAL_COST));
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 3f);
        server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 4, getZ(), 120, 1.8, 3, 1.8, 0.3);
        act(Action.STUNNED);
        left = 120;
        tell(players, "guardian_broken");
    }

    /** Le ramene au milieu de l'arene. */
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

    /** Cercle d'avertissement au sol. */
    static void ring(ServerLevel server, Vec3 at, double radius) {
        for (int i = 0; i < 28; i++) {
            final double a = i * Math.PI / 14;
            server.sendParticles(WARNING, at.x + Math.cos(a) * radius, at.y + 0.15, at.z + Math.sin(a) * radius, 1, 0.05, 0, 0.05, 0);
        }
    }

    /** Contour au sol de la zone qui va etre frappee ({@code ahead} : seulement devant lui). */
    private void mark(ServerLevel server, Vec3 at, double radius, boolean ahead) {
        final Vec3 look = Vec3.directionFromRotation(0, getYRot());
        for (int i = 0; i < 40; i++) {
            final double a = i * Math.PI / 20, x = Math.cos(a), z = Math.sin(a);
            if (!ahead || look.x * x + look.z * z > 0.2) {
                server.sendParticles(WARNING, at.x + x * radius, home.y + 0.15, at.z + z * radius, 1, 0.05, 0, 0.05, 0);
                if (i % 2 == 0) {
                    server.sendParticles(WARNING, at.x + x * radius * 0.55, home.y + 0.15, at.z + z * radius * 0.55, 1, 0.05, 0, 0.05, 0);
                }
            }
        }
    }

    /** Vie : 250, et la moitie en plus par joueur supplementaire ; la part deja perdue le reste. */
    private void join(int players) {
        if (players == crowd) {
            return;
        }
        crowd = players;
        final float part = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(new AttributeModifier(TheRift.id("fighters"),
                0.5 * (players - 1), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        setHealth(getMaxHealth() * part);
    }

    private void idle(ServerLevel server, @Nullable Player target) {
        final int wanted = getHealth() <= getMaxHealth() * 0.26f ? 3 : getHealth() < getMaxHealth() * 0.6f ? 2 : 1;
        if (wanted > phase()) {
            entityData.set(PHASE, (byte) wanted);
            nextLarvae = tickCount + 500;
            nextGather = tickCount + 240;
            act(Action.ROAR);
            larvae(server);
            if (wanted == 3 && ForestArena.site(server, blockPosition()) != null) {
                entityData.set(SEALED, true);
                sound(SoundContent.GUARDIAN_IMMORTAL, 3f);
                tell(players(), "guardian_final");
            }
            return;
        }
        if (target == null) {
            if (home(getX(), getZ()) > 2) {
                getNavigation().moveTo(home.x, home.y, home.z, 1.0);
            }
            return;
        }
        final boolean first = phase() == 1;
        if (phase() < 3 && (attacks >= (first ? stamina : 2) || tickCount - tired > (first ? FIRST_TIRED_TICKS : TIRED_TICKS))) {
            act(Action.EXHAUSTED);
            if (first) {
                left = FIRST_OPEN_TICKS;
                stamina = 3 + random.nextInt(2);
            }
            if (lessons++ < 3) {
                tell(players(), "guardian_heart");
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
        if (phase() >= 2 && tickCount > nextLarvae && random.nextInt(3) == 0) {
            nextLarvae = tickCount + 500;
            act(Action.ROAR);
            larvae(server);
            return;
        }
        if (phase() >= 2 && tickCount > nextGather && ForestArena.site(server, blockPosition()) != null) {
            nextGather = tickCount + (phase() == 3 ? LAST_GATHER_EVERY : GATHER_EVERY);
            attacks++;
            calm++;
            act(Action.GATHER);
            sound(SoundContent.GUARDIAN_IMMORTAL, 3f);
            return;
        }
        // derniere phase : au plus deux autres attaques entre deux charges, meme contre ceux qui restent colles a lui
        if (phase() == 3 && (calm >= 2 || distance > 7 && random.nextInt(3) > 0)) {
            heading = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
            attacks++;
            calm = 0;
            act(Action.CHARGE);
            return;
        }
        calm++;
        // hors de portee (perche, ou loin) : racines, eclats ou rocher
        if (distance > 9) {
            attacks++;
            act(ranged());
        } else if (phase() >= 2 && random.nextInt(4) == 0) {
            attacks++;
            act(Action.ROOTS);
        } else if (distance < 7.5) {
            attacks++;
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

    // --- Attaques ---

    private float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private Vec3 front(double distance) {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(distance));
    }

    private List<LivingEntity> near(Vec3 around, double radius, double height) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(around, around).inflate(radius, height, radius),
                e -> e.isAlive() && !(e instanceof RiftMonster) && Math.hypot(e.getX() - around.x, e.getZ() - around.z) <= radius + e.getBbWidth() / 2);
    }

    private void hit(LivingEntity victim, float damage, double push, double lift) {
        if (victim.hurt(damageSources().mobAttack(this), damage)) {
            final Vec3 away = new Vec3(victim.getX() - getX(), 0, victim.getZ() - getZ()).normalize().scale(push);
            victim.setDeltaMovement(away.x, lift, away.z);
            victim.hurtMarked = true;
        }
    }

    private void slam(ServerLevel server) {
        final Vec3 at = front(3.5);
        sound(SoundContent.GUARDIAN_SLAM, 3f);
        final ParticleOptions dust = new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn().isAir() ? Blocks.STONE.defaultBlockState() : getBlockStateOn());
        for (int i = 0; i < 48; i++) {
            final double a = i * Math.PI / 24;
            for (double r = 2; r <= 6.5; r += 1.5) {
                server.sendParticles(dust, at.x + Math.cos(a) * r, getY() + 0.2, at.z + Math.sin(a) * r, 2, 0.2, 0.3, 0.2, 0.1);
            }
        }
        for (LivingEntity victim : near(at, 6.5, 2.5)) {
            // l'onde passe sous ceux qui sautent
            if (victim.onGround() || victim.distanceToSqr(at) < 9) {
                hit(victim, power() * 1.4f, 0.7, 0.6);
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
                if (home(x, z) < ForestArena.RADIUS - 0.5) {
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
            }
            server.sendParticles(ParticleTypes.END_ROD, from.x, from.y, from.z, 3, 0.5, 0.5, 0.5, 0.02);
            return;
        }
        if (players.isEmpty() || left != 28 && left != 20 && left != 12) {
            return;
        }
        final Player aim = left == 28 && target != null ? target : players.get(random.nextInt(players.size()));
        final Vec3 to = aim.position().add(0, aim.getBbHeight() * 0.6, 0).subtract(from);
        for (int i = -2; i <= 2; i++) {
            final CrystalSpike spike = new CrystalSpike(level(), this, power() * 0.7f);
            spike.setPos(from);
            final Vec3 dir = to.yRot(i * 0.16f);
            spike.shoot(dir.x, dir.y, dir.z, 1.05f, 0);
            level().addFreshEntity(spike);
        }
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

    /** Il rassemble la lumiere ; des etincelles vertes montrent les abris derriere les piliers. */
    private void gather(ServerLevel server, List<Player> players) {
        center();
        final Vec3 heart = chest();
        if (left % 20 == 0) {
            tell(players, "guardian_gather");
            level().playSound(null, heart.x, heart.y, heart.z, SoundContent.ARENA_WARNING.value(), SoundSource.HOSTILE, 3f, 1.6f - left / 200f);
        }
        if (left % 4 != 0) {
            return;
        }
        // un cercle de lumiere se resserre sur lui
        final double r = 2 + 24.0 * left / Action.GATHER.ticks;
        for (int i = 0; i < 48; i++) {
            final double a = i * Math.PI / 24;
            server.sendParticles(WARNING, getX() + Math.cos(a) * r, home.y + 0.3, getZ() + Math.sin(a) * r, 1, 0.05, 0.1, 0.05, 0);
        }
        server.sendParticles(ParticleTypes.END_ROD, heart.x, heart.y, heart.z, 8, 0.8, 0.8, 0.8, 0.05);
        for (Vec3 spot : shelters(server)) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.x, spot.y + 1, spot.z, 5, 0.5, 0.7, 0.5, 0);
        }
    }

    /** Places a l'abri du souffle, derriere chaque pilier vu de lui. */
    public List<Vec3> shelters(ServerLevel server) {
        return ForestArena.pillars(ForestArena.site(server, BlockPos.containing(home))).stream()
                .map(p -> p.add(new Vec3(p.x - getX(), 0, p.z - getZ()).normalize().scale(2)))
                .filter(p -> home(p.x, p.z) < ForestArena.RADIUS - 0.5 && sheltered(p, 1.62)).toList();
    }

    /**
     * A l'abri : au moins deux des trois lignes de son coeur aux pieds, au corps et aux yeux butent sur le donjon. Un bloc pose par
     * un joueur ne compte pas.
     */
    private boolean sheltered(Vec3 feet, double eyes) {
        int hidden = 0;
        for (double height : new double[]{0.2, eyes * 0.55, eyes}) {
            final BlockHitResult hit = level().clip(new ClipContext(chest(), feet.add(0, height, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.BLOCK && !ForestArena.placedByPlayer(level(), hit.getBlockPos())) {
                hidden++;
            }
        }
        return hidden >= 2;
    }

    /** Le souffle : dix points de degats a travers l'armure pour qui n'est pas a l'abri. */
    private void burst(ServerLevel server, List<Player> players) {
        act(Action.BURST);
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 4f);
        final Vec3 heart = chest();
        server.sendParticles(ParticleTypes.FLASH, heart.x, heart.y, heart.z, 3, 0.6, 0.6, 0.6, 0);
        for (Player player : players) {
            if (!sheltered(player.position(), player.getEyeHeight())
                    && player.hurt(damageSources().indirectMagic(this, this), power() * 10 / 7)) {
                final Vec3 away = new Vec3(player.getX() - getX(), 0, player.getZ() - getZ()).normalize().scale(1.2);
                player.setDeltaMovement(away.x, 0.4, away.z);
                player.hurtMarked = true;
            }
        }
    }

    /** Le souffle qui s'etend : un mur de lumiere, coupe net par les piliers. */
    private void wave(ServerLevel server) {
        final double reach = (Action.BURST.ticks - left) * 1.6;
        if (reach > ForestArena.RADIUS) {
            return;
        }
        final Vec3 heart = chest();
        for (int i = 0; i < 90; i++) {
            final double a = i * Math.PI / 45;
            final Vec3 at = home.add(Math.cos(a) * reach, 1.2, Math.sin(a) * reach);
            if (level().clip(new ClipContext(heart, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                server.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 3, 0.15, 0.8, 0.15, 0.01);
                server.sendParticles(WARNING, at.x, at.y - 0.8, at.z, 1, 0.1, 0.1, 0.1, 0);
            }
        }
    }

    private void larvae(ServerLevel server) {
        final int living = level().getEntitiesOfClass(BarkLarva.class, new AABB(home, home).inflate(ForestArena.RADIUS, 12, ForestArena.RADIUS)).size();
        for (int i = living; i < Math.min(8, 2 + 2 * crowd); i++) {
            final double a = random.nextDouble() * Math.PI * 2;
            final BarkLarva larva = RiftCreatures.BARK_LARVA.get().create(server);
            if (larva != null) {
                larva.moveTo(home.x + Math.cos(a) * 25, home.y, home.z + Math.sin(a) * 25, random.nextFloat() * 360, 0);
                larva.finalizeSpawn(server, server.getCurrentDifficultyAt(larva.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                larva.setTarget(getTarget());
                server.addFreshEntity(larva);
                server.sendParticles(ParticleTypes.POOF, larva.getX(), larva.getY() + 0.4, larva.getZ(), 10, 0.4, 0.3, 0.4, 0.02);
            }
        }
    }

    /** Blocs du plafond, au-dessus des joueurs et au hasard ; une ombre de poussiere les annonce. */
    private void rubble(ServerLevel server, List<Player> players, int extra) {
        for (int i = 0; i < players.size() + extra; i++) {
            final double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 18;
            final Vec3 at = i < players.size() ? players.get(i).position() : home.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (home(at.x, at.z) > 23) {
                continue;
            }
            final BlockPos top = BlockPos.containing(at.x, home.y + 15, at.z);
            for (int k = 0; k < 24; k++) {
                final double b = k * Math.PI / 12;
                server.sendParticles(ParticleTypes.LARGE_SMOKE, top.getX() + 0.5 + Math.cos(b) * 1.6, home.y + 0.1, top.getZ() + 0.5 + Math.sin(b) * 1.6, 1, 0, 0, 0, 0);
            }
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
            if (left % 5 == 0) {
                final Vec3 back = front(-1.5);
                server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, back.x, getY() + 0.2, back.z, 4, 0.8, 0.1, 0.8, 0.02);
                // sa trajectoire au sol : de quoi viser un pilier
                for (double d = 3; d < 50; d += 1.2) {
                    final Vec3 at = front(d);
                    if (home(at.x, at.z) > ForestArena.RADIUS) {
                        break;
                    }
                    server.sendParticles(WARNING, at.x, home.y + 0.15, at.z, 1, 0.1, 0, 0.1, 0);
                }
            }
            return;
        }
        if (left == 50) {
            sound(SoundContent.GUARDIAN_ROAR, 2.5f);
        }
        setDeltaMovement(heading.x * 0.75, getDeltaMovement().y, heading.z * 0.75);
        hasImpulse = true;
        for (LivingEntity victim : near(front(1), 2.8, 4)) {
            if (victim.invulnerableTime <= 10) {
                hit(victim, power() * 1.3f, 1.6, 0.6);
            }
        }
        smash(front(2), 3);
        final Vec3 ahead = front(2.4);
        final ForestArena.Impact impact = ForestArena.breakPillar(server, this, heading);
        if (impact != ForestArena.Impact.NONE) {
            rubble(server, players(), 4);
            sound(SoundContent.GUARDIAN_SLAM, 3f);
            act(Action.STUNNED);
            if (sealed()) {
                left = 60;
                if (impact == ForestArena.Impact.PILLAR) {
                    crack(server, target);
                } else {
                    tell(players(), "guardian_stump");
                }
            }
        } else if (home(ahead.x, ahead.z) > ForestArena.RADIUS - 0.5) {
            sound(SoundContent.GUARDIAN_SLAM, 2f);
            rubble(server, players(), 2);
            act(Action.STUNNED);
        }
        if (action() == Action.STUNNED) {
            setDeltaMovement(heading.scale(-0.3));
        }
    }

    /** Un pilier vient de le briser : le seul degat de la derniere phase. */
    private void crack(ServerLevel server, @Nullable Player lure) {
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 3f);
        sound(SoundContent.GUARDIAN_HURT_HEART, 3f);
        server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 4, getZ(), 80, 1.8, 2.5, 1.8, 0.25);
        tell(players(), "guardian_cracked");
        invulnerableTime = 0;
        super.hurt(lure == null ? damageSources().generic() : damageSources().playerAttack(lure), getMaxHealth() * PILLAR_COST);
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
            act(Action.WAKE);
            return false;
        }
        final Vec3 from = source.getSourcePosition();
        final boolean front = from == null || Vec3.directionFromRotation(0, getYRot())
                .dot(new Vec3(from.x - getX(), 0, from.z - getZ()).normalize()) > -0.5;
        final boolean heart = heartOpen() && front;
        if (action() == Action.IMMORTAL) {
            if (tickCount % 4 == 0) {
                sound(SoundContent.GUARDIAN_SHIELD_HIT, 1.5f);
            }
            if (attacker instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.therift.guardian_immortal"), true);
            }
            return false;
        }
        if (sealed()) {
            if (tickCount % 4 == 0) {
                sound(SoundContent.GUARDIAN_SHIELD_HIT, 1.5f);
            }
            if (attacker instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.therift.guardian_sealed"), true);
            }
            return false;
        }
        float dealt = heart ? amount : amount * BARK;
        // une enigme l'attend a ce seuil : aucun coup ne peut le faire descendre plus bas
        final boolean arena = home != null && ForestArena.site(level(), blockPosition()) != null, guarded = arena && trials < TRIALS.length;
        if (arena && !guarded) {
            // la derniere phase ne se saute pas
            dealt = Math.min(dealt, getHealth() - getMaxHealth() * LAST_STAND);
        }
        if (guarded) {
            dealt = Math.min(dealt, getHealth() - getMaxHealth() * TRIALS[trials] + 0.01f);
        }
        final boolean hurt = dealt > 0 && super.hurt(source, dealt);
        if (guarded && isAlive() && getHealth() <= getMaxHealth() * TRIALS[trials] + 0.5f) {
            trial = ArenaTrial.start((ServerLevel) level(), ForestArena.site(level(), blockPosition()), random);
            act(Action.IMMORTAL);
            sound(SoundContent.GUARDIAN_IMMORTAL, 3f);
            tell(players(), "guardian_shielded");
        }
        if (hurt) {
            final Vec3 at = front(1.6);
            if (heart) {
                sound(SoundContent.GUARDIAN_HURT_HEART, 2f);
                ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, at.x, getY() + 4.1, at.z, 12, 0.4, 0.4, 0.4, 0.12);
            } else {
                sound(SoundContent.GUARDIAN_HURT_BARK, 1.5f);
            }
        }
        return hurt;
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
        level().getEntitiesOfClass(BarkLarva.class, new AABB(home, home).inflate(ForestArena.RADIUS + 4, 12, ForestArena.RADIUS + 4)).forEach(LivingEntity::kill);
        level().getEntitiesOfClass(RootSpike.class, new AABB(home, home).inflate(ForestArena.RADIUS + 4)).forEach(Entity::discard);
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
        ForestArena.defeated(server, blockPosition());
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel server) {
            if (deathTime % 6 == 0) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ForestArena.rubble()), getX(), getY() + 3, getZ(), 30, 1.5, 2.5, 1.5, 0.1);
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
            level().addParticle(ParticleTypes.END_ROD, at.x + random.nextGaussian() * 0.3, getY() + 4.1 + random.nextGaussian() * 0.3, at.z + random.nextGaussian() * 0.3,
                    random.nextGaussian() * 0.03, 0.02, random.nextGaussian() * 0.03);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (level() instanceof ServerLevel server && home != null) {
            ForestArena.reopen(server, blockPosition());
        }
        bar.removeAllPlayers();
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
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
