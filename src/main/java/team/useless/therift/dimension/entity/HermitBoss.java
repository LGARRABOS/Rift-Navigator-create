package team.useless.therift.dimension.entity;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.network.ZonePayload;
import team.useless.therift.dimension.reef.ReefArena;
import team.useless.therift.dimension.reef.ReefScene;
import team.useless.therift.dimension.reef.ReefSite;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the two reef Hermits have in common: a round arena that closes 20 s after the awakening, health that follows the number of
 * fighters, a shell that stops almost everything, phases that damage cannot skip, attacks announced on the ground. Not saved: {@link
 * ReefArena} puts them back, asleep, when a player approaches.
 */
public abstract class HermitBoss extends RiftMonster {
    public enum Action {
        SLEEP(0), WAKE(70), IDLE(0), ROAR(40), STUNNED(100),
        /** It walks to the middle before what happens there. */
        RETURN(200),
        /** Large claw planted in front of it; on a miss, it stays stuck. */
        CLAW(56), STUCK(100), SWEEP(42), JETS(64), ROLL(170),
        /** Entrenched in its shell during the flood, then tipped onto its back. */
        FLOOD(1500), BACK(160),
        /** Without a shell, it runs to put one back on. */
        RUN(260), DRESS(30),
        /** Second Hermit. */
        VICE(52), INK(46), SURGE(90), SWELL(110), BUBBLES(60), PEARLS(90), MAELSTROM(200);

        final int ticks;

        Action(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(HermitBoss.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(HermitBoss.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> BARE = SynchedEntityData.defineId(HermitBoss.class, EntityDataSerializers.BOOLEAN);
    private static final int LOCK_TICKS = 400, LEAVE_TICKS = 600, DEATH_TICKS = 90;
    /** Share of a projectile's damage when it is exposed. */
    private static final float SHOT = 0.5f;

    private final ServerBossEvent gate = new ServerBossEvent(Component.translatable("message.therift.arena_closing"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    protected final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    private final boolean deep;
    @Nullable
    protected Vec3 home;
    @Nullable
    private LivingEntity blocker;
    protected Vec3 heading = Vec3.ZERO;
    private Vec3 wish = Vec3.ZERO;
    protected int left, rest, crowd = 1;
    private int intro, staged, awake, locked, alone;
    private Action planned = Action.IDLE;
    /** Client: tick of the last action change, previous action. */
    private int changedAt;

    protected HermitBoss(EntityType<? extends HermitBoss> type, Level level, boolean deep) {
        super(type, level, new Voice(SoundContent.HERMIT_AMBIENT.get(), SoundContent.GUARDIAN_HURT_BARK.get(), SoundContent.HERMIT_ROAR.get(), deep ? 0.7f : 1f));
        this.deep = deep;
        xpReward = deep ? 400 : 200;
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
        builder.define(STAGE, (byte) 1);
        builder.define(BARE, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            changedAt = tickCount;
        }
    }

    // --- State ---

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int stage() {
        return entityData.get(STAGE);
    }

    protected void stage(int stage) {
        entityData.set(STAGE, (byte) stage);
    }

    /** Without a shell. */
    public boolean bare() {
        return entityData.get(BARE);
    }

    protected void bare(boolean bare) {
        entityData.set(BARE, bare);
    }

    public float since(float partial) {
        return tickCount - changedAt + partial;
    }

    public boolean dormant() {
        return action() == Action.SLEEP && intro == 0;
    }

    /** Shares of health where the phases end: no blow goes lower before the next one. */
    protected abstract float[] ends();

    /** Share of damage that gets through, 0 if it is untouchable. */
    protected abstract float opening();

    /** Share of health below which the current state does not let it drop, 0 in general. */
    protected float least() {
        return 0;
    }

    /** An attack or a state, at each tick. */
    protected abstract void perform(ServerLevel server, @Nullable Player target, List<Player> players);

    /** End of {@code done}: what follows. */
    protected abstract void finished(ServerLevel server, Action done);

    protected abstract void fallen(ServerLevel server, List<ServerPlayer> fighters);

    protected Telegraph zones(ServerLevel server) {
        return new Telegraph(server, this, home, radius());
    }

    protected double radius() {
        return ReefArena.radius(deep);
    }

    @Nullable
    protected ReefSite arena() {
        return ReefArena.site(level(), blockPosition(), deep);
    }

    protected void act(Action action) {
        entityData.set(ACTION, (byte) action.ordinal());
        left = action.ticks;
        switch (action) {
            case WAKE, ROAR -> sound(SoundContent.HERMIT_ROAR, 4f, 1f);
            case STUNNED, BACK -> sound(SoundContent.GUARDIAN_EXHAUSTED, 2.5f, 0.8f);
            default -> {
            }
        }
    }

    protected void sound(Holder<SoundEvent> sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 3, getZ(), sound.value(), SoundSource.HOSTILE, volume, pitch * (deep ? 0.75f : 1f) * (0.95f + random.nextFloat() * 0.1f));
    }

    protected double home(double x, double z) {
        return Math.hypot(x - home.x, z - home.z);
    }

    protected boolean fighting(Entity e) {
        return home(e.getX(), e.getZ()) <= radius() + 1 && Math.abs(e.getY() - home.y) < 30;
    }

    protected List<Player> players() {
        return level().getEntitiesOfClass(Player.class, new AABB(home, home).inflate(radius() + 4, 28, radius() + 4),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && fighting(p));
    }

    /** The players, and the small monsters of the arena that its attacks also hurt. */
    protected List<LivingEntity> struck(List<Player> players) {
        final List<LivingEntity> all = new java.util.ArrayList<>(players);
        BossBlow.minions(level(), new AABB(home, home).inflate(radius(), 12, radius())).stream().filter(this::fighting).forEach(all::add);
        return all;
    }

    // --- Waking ---

    /** Before the great wheel has emptied its room, it sleeps under the water. */
    private boolean flooded(ServerLevel server) {
        return !deep && ReefArena.isFlooded(server, arena());
    }

    /** Debug and hit taken: it wakes at once. */
    public void start() {
        if (dormant() && level() instanceof ServerLevel server && !flooded(server)) {
            if (home == null) {
                home = position();
            }
            intro = ReefScene.wake(server, this, deep);
            if (intro == 0) {
                act(Action.WAKE);
            } else {
                staged = ReefScene.busy(deep);
            }
        }
    }

    // --- Brain ---

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        final ServerLevel server = (ServerLevel) level();
        if (home == null) {
            home = position();
        }
        wish = Vec3.ZERO;
        final List<Player> players = players();
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        bar.setColor(untouchable() ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.BLUE);
        if (action() == Action.SLEEP) {
            if (intro > 0) {
                if (--intro == 0) {
                    act(Action.WAKE);
                }
            } else if (flooded(server)) {
                if (tickCount % 30 < 8 && tickCount % 2 == 0) { // it breathes
                    final Vec3 at = front(2.5);
                    server.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, at.x, getY() + 1.5, at.z, 3, 0.4, 0.2, 0.4, 0.05);
                }
            } else if (players.stream().anyMatch(p -> p.distanceToSqr(this) < 24 * 24) && !ReefScene.waits(server, this, deep)) {
                start();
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
            discard();
            return;
        }
        if (staged > 0) {
            staged--;
        } else {
            lock(server, players);
        }
        Player target = null;
        for (Player p : players) {
            if (target == null || p.distanceToSqr(this) < target.distanceToSqr(this)) {
                target = p;
            }
        }
        setTarget(target);
        left--;
        rest--;
        if (action() == Action.RETURN) {
            walkBack();
        } else {
            perform(server, target, players);
        }
        if (left <= 0 && action() != Action.IDLE && action() != Action.RETURN) {
            final Action done = action();
            if (done == Action.WAKE && staged > 0) {
                act(Action.ROAR);
                left = Math.max(left, staged);
                return;
            }
            if (done == Action.WAKE || done == Action.ROAR) {
                act(Action.IDLE);
                rest = 15;
            } else {
                finished(server, done);
            }
        }
    }

    /** Does {@code action} in the middle of the arena, after returning there. */
    protected void atCenter(Action action) {
        planned = action;
        if (home(getX(), getZ()) > 1.2) {
            act(Action.RETURN);
        } else {
            act(action);
        }
    }

    protected Action planned() {
        return planned;
    }

    private void walkBack() {
        if (home(getX(), getZ()) <= 1.2 || left <= 0) {
            if (left <= 0) {
                setPos(home.x, home.y, home.z);
            }
            act(planned);
            return;
        }
        walk(home, 0.34);
        face(home, 12);
    }

    private void lock(ServerLevel server, List<Player> players) {
        awake++;
        final int more = LOCK_TICKS - awake;
        if (awake == 2 || more >= 0 && more % 20 == 0) {
            for (ServerPlayer p : server.players()) {
                if (!p.position().closerThan(home, 60)) {
                    gate.removePlayer(p);
                    continue;
                }
                gate.addPlayer(p);
                if (more > 0 && (awake == 2 || more % 200 == 0 || more <= 100)) {
                    server.playSound(null, p.blockPosition(), SoundContent.ARENA_WARNING.get(), SoundSource.HOSTILE, 0.8f, 1f);
                }
            }
        }
        if (more >= 0 && more % 5 == 0) {
            gate.setProgress(more / (float) LOCK_TICKS);
        }
        if (more <= 0 && !players.isEmpty() && ReefArena.lock(server, blockPosition(), deep)) {
            locked = awake;
            gate.setName(Component.translatable("message.therift.arena_locked"));
            gate.setProgress(1);
        }
        if (more == -1 && locked == 0 || locked > 0 && awake == locked + 50) {
            gate.removeAllPlayers();
        }
    }

    /** No blow lands: the bar and the damage read the same rule. */
    private boolean untouchable() {
        return stageOver() || opening() <= 0 || getHealth() <= getMaxHealth() * least() + 0.01f;
    }

    /** No blow lands until the next phase. */
    protected boolean stageOver() {
        final float[] ends = ends();
        return stage() <= ends.length && getHealth() <= getMaxHealth() * ends[stage() - 1] + 0.01f;
    }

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

    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        final var health = attribute.is(Attributes.MAX_HEALTH) ? getAttribute(attribute) : null;
        return health == null ? super.getAttributeValue(attribute) : BossHealth.uncapped(health);
    }

    // --- Movement: neither computed path nor swimming, it walks on the bottom, going around bases and columns ---

    protected void walk(Vec3 to, double speed) {
        Vec3 way = new Vec3(to.x - getX(), 0, to.z - getZ());
        final double far = way.length();
        if (far < 0.2) {
            return;
        }
        way = way.scale(1 / far);
        final ReefSite site = arena();
        if (site != null) {
            for (Vec3 cover : ReefArena.covers(site, deep)) {
                final Vec3 off = new Vec3(getX() - cover.x, 0, getZ() - cover.z);
                final double gap = off.length();
                if (gap < 7.5 && gap > 0.1 && way.dot(off) < 0 && cover.distanceToSqr(to) > 9) {
                    // along the base, on the side it is already heading to
                    final Vec3 side = new Vec3(-off.z, 0, off.x).scale(1 / gap);
                    way = way.add(side.scale((side.dot(way) >= 0 ? 1 : -1) * (7.5 - gap) * 0.5)).add(off.scale((7.5 - gap) * 0.12 / gap)).normalize();
                }
            }
        }
        wish = way.scale(Math.min(speed, far));
    }

    protected void slide(Vec3 step) {
        wish = step;
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            final double fall = onGround() ? -0.08 : Math.max(-1.2, getDeltaMovement().y - 0.08);
            setDeltaMovement(wish.x, fall, wish.z);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(0, onGround() ? 0 : fall, 0);
        }
        calculateEntityAnimation(false);
    }

    @Override
    public boolean isPushedByFluid(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    protected void face(@Nullable Vec3 to, float most) {
        if (to != null && most > 0 && (Math.abs(to.x - getX()) > 0.1 || Math.abs(to.z - getZ()) > 0.1)) {
            final float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, most));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    protected void face(@Nullable Entity to, float most) {
        face(to == null ? null : to.position(), most);
    }

    protected Vec3 front(double distance) {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(distance));
    }

    // --- Blows given ---

    protected float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    protected List<LivingEntity> near(Vec3 around, double radius, double height) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(around, around).inflate(radius, height, radius),
                e -> e.isAlive() && (e instanceof Player || BossBlow.isMinion(e) || e instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwnerUUID() != null
                        || e instanceof net.minecraft.world.entity.animal.AbstractGolem) && Math.hypot(e.getX() - around.x, e.getZ() - around.z) <= radius + e.getBbWidth() / 2);
    }

    /** A shield has just stopped one of its blows. */
    public void onBlockedBy(LivingEntity victim) {
        blocker = victim;
    }

    /**
     * @param heavy a shield absorbs the damage, but it drops and its bearer is pushed back all the same; true if the blow
     * landed
     */
    protected boolean hit(LivingEntity victim, float damage, double push, double lift, boolean heavy) {
        blocker = null;
        final boolean hurt = BossBlow.hurt(victim, damageSources().mobAttack(this), damage);
        final boolean blocked = blocker == victim;
        if (hurt || heavy && blocked) {
            if (blocked && heavy && victim instanceof Player player) {
                player.disableShield();
            }
            final Vec3 away = new Vec3(victim.getX() - getX(), 0, victim.getZ() - getZ()).normalize().scale(push);
            victim.setDeltaMovement(away.x, lift, away.z);
            victim.hurtMarked = true;
        }
        return hurt || blocked;
    }

    protected void splash(ServerLevel server, ParticleOptions kind, Vec3 at, double reach, int count) {
        for (int i = 0; i < count; i++) {
            final double a = random.nextDouble() * Math.PI * 2, r = reach * Math.sqrt(random.nextDouble());
            server.sendParticles(kind, at.x + Math.cos(a) * r, at.y + 0.3, at.z + Math.sin(a) * r, 1, 0.1, 0.1, 0.1, 0.05);
        }
    }

    /** Point from which what crosses the arena starts: its head. */
    protected Vec3 mouth() {
        return front(3).add(0, 2.2, 0);
    }

    /** Nothing between this point and it, at a man's height: a base or a column stops everything. */
    protected boolean seen(Vec3 from, Vec3 feet) {
        return level().clip(new ClipContext(from, feet.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Cells sheltered from a blast starting at {@code from}, as {@link ZonePayload#safe} expects them. */
    protected byte[] shade(Vec3 from) {
        final int n = ZonePayload.cells(radius()), half = n / 4;
        final byte[] bits = new byte[(n * n + 7) / 8];
        for (int k = 0; k < n * n; k++) {
            final Vec3 at = new Vec3(home.x - half + (k % n + 0.5) / 2, home.y, home.z - half + (k / n + 0.5) / 2);
            if (home(at.x, at.z) < radius() + 1 && !seen(from, at)) {
                bits[k >> 3] |= (byte) (1 << (k & 7));
            }
        }
        return bits;
    }

    // --- Blows taken ---

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.FALLING_BLOCK) || source.getEntity() instanceof RiftMonster;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() instanceof Player player && home != null && !player.isCreative() && !fighting(player)) {
            return false;
        }
        if (action() == Action.SLEEP) {
            start();
            return false;
        }
        final float open = opening();
        if (untouchable()) {
            if (tickCount % 4 == 0) {
                sound(SoundContent.GUARDIAN_SHIELD_HIT, 1.5f, 1.2f);
            }
            return false;
        }
        float dealt = amount * open;
        if (open > 0.5f && (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile)) {
            dealt *= SHOT;
        }
        final float[] ends = ends();
        if (stage() <= ends.length) {
            dealt = Math.min(dealt, getHealth() - getMaxHealth() * Math.max(ends[stage() - 1], least()));
        }
        final boolean hurt = dealt > 0 && super.hurt(source, dealt);
        if (hurt) {
            sound(open > 0.5f ? SoundContent.GUARDIAN_HURT_HEART : SoundContent.GUARDIAN_HURT_BARK, open > 0.5f ? 2f : 1.4f, open > 0.5f ? 0.8f : 1.3f);
            if (level() instanceof ServerLevel server && open > 0.5f) {
                final Vec3 at = front(2.5);
                server.sendParticles(ParticleTypes.CRIT, at.x, getY() + 2.5, at.z, 14, 0.6, 0.6, 0.6, 0.3);
            }
        }
        if (stageOver() && (action() == Action.STUNNED || action() == Action.BACK || action() == Action.STUCK)) {
            left = Math.min(left, 1);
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

    // --- Death ---

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server && home != null) {
            level().getEntitiesOfClass(MossCrab.class, new AABB(home, home).inflate(radius() + 2, 12, radius() + 2)).forEach(LivingEntity::kill);
            final List<ServerPlayer> present = fighters.stream().map(server::getPlayerByUUID).filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList();
            fallen(server, present);
            present.forEach(p -> team.useless.therift.dimension.progress.Milestones.award(p, deep ? "adventure/deep_hermit" : "adventure/lagoon_hermit"));
            ReefArena.defeated(server, this, deep, present.size());
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel server) {
            if (deathTime % 5 == 0) {
                splash(server, ParticleTypes.BUBBLE_POP, position().add(0, 1 + random.nextDouble() * 4, 0), 3, 14);
                splash(server, ParticleTypes.CLOUD, position(), 3.5, 5);
            }
            if (deathTime >= DEATH_TICKS && !isRemoved()) {
                level().broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
        }
    }

    // --- Bars ---

    /** Extra bar, for example the time of the flood. */
    protected void bars(ServerPlayer player, boolean show) {
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
        gate.removePlayer(player);
        bars(player, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && tickCount % 10 == 0 && home != null) {
            final boolean fighting = action() != Action.SLEEP && isAlive();
            for (ServerPlayer player : server.players()) {
                final boolean show = fighting && home(player.getX(), player.getZ()) < radius() + 10 && Math.abs(player.getY() - home.y) < 28;
                if (show) {
                    bar.addPlayer(player);
                } else {
                    bar.removePlayer(player);
                }
                bars(player, show);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (level() instanceof ServerLevel server && home != null) {
            ReefArena.reopen(server, BlockPos.containing(home), deep);
        }
        bar.removeAllPlayers();
        gate.removeAllPlayers();
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    // --- Miscellaneous ---

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(SoundContent.GUARDIAN_STEP.get(), 1.2f, 1.2f);
    }

    @Override
    protected float nextStep() {
        return moveDist + 2.2f;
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
