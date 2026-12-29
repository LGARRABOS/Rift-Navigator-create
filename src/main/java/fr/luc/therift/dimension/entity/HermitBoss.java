package fr.luc.therift.dimension.entity;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.network.ZonePayload;
import fr.luc.therift.dimension.reef.ReefArena;
import fr.luc.therift.dimension.reef.ReefScene;
import fr.luc.therift.dimension.reef.ReefSite;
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
 * Ce que les deux Ermites des recifs ont en commun : une arene ronde qui se ferme 20 s apres le reveil, une vie qui suit le nombre de
 * combattants, une coquille qui arrete presque tout, des phases que la vie ne saute pas, des attaques annoncees au sol. Pas
 * sauvegardes : {@link ReefArena} les remet, endormis, quand un joueur approche.
 */
public abstract class HermitBoss extends RiftMonster {
    public enum Action {
        SLEEP(0), WAKE(70), IDLE(0), ROAR(40), STUNNED(100),
        /** Il marche vers le milieu avant ce qui s'y passe. */
        RETURN(200),
        /** Grosse pince plantee devant lui ; ratee, elle reste coincee. */
        CLAW(56), STUCK(100), SWEEP(42), JETS(64), ROLL(170),
        /** Retranche dans sa coquille pendant la crue, puis renverse sur le dos. */
        FLOOD(1500), BACK(160),
        /** Sans coquille, il court en remettre une. */
        RUN(260), DRESS(30),
        /** Second Ermite. */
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
    /** Part des degats d'un projectile quand il est a decouvert. */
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
    /** Client : tick du dernier changement d'action, action precedente. */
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

    // --- Etat ---

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int stage() {
        return entityData.get(STAGE);
    }

    protected void stage(int stage) {
        entityData.set(STAGE, (byte) stage);
    }

    /** Sans coquille. */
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

    /** Parts de vie ou finissent les phases : aucun coup ne descend plus bas avant la suivante. */
    protected abstract float[] ends();

    /** Part des degats qui passe, 0 s'il est intouchable. */
    protected abstract float opening();

    /** Part de vie sous laquelle l'etat en cours ne le fait pas descendre, 0 en general. */
    protected float least() {
        return 0;
    }

    /** Une attaque ou un etat, a chaque tick. */
    protected abstract void perform(ServerLevel server, @Nullable Player target, List<Player> players);

    /** Fin de {@code done} : ce qui suit. */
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

    /** Les joueurs, et les petits monstres de l'arene que ses attaques blessent aussi. */
    protected List<LivingEntity> struck(List<Player> players) {
        final List<LivingEntity> all = new java.util.ArrayList<>(players);
        BossBlow.minions(level(), new AABB(home, home).inflate(radius(), 12, radius())).stream().filter(this::fighting).forEach(all::add);
        return all;
    }

    // --- Reveil ---

    /** Debug et coup recu : il se reveille tout de suite. */
    public void start() {
        if (dormant() && level() instanceof ServerLevel server) {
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

    // --- Cerveau ---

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

    /** Fait {@code action} au milieu de l'arene, apres y etre retourne. */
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

    /** Aucun coup ne porte : la barre et les degats lisent la meme regle. */
    private boolean untouchable() {
        return stageOver() || opening() <= 0 || getHealth() <= getMaxHealth() * least() + 0.01f;
    }

    /** Aucun coup ne porte plus jusqu'a la phase suivante. */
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

    // --- Deplacement : ni chemin calcule ni nage, il marche au fond, en contournant socles et colonnes ---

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
                    // le long du socle, du cote ou il va deja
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

    // --- Coups donnes ---

    protected float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    protected List<LivingEntity> near(Vec3 around, double radius, double height) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(around, around).inflate(radius, height, radius),
                e -> e.isAlive() && (e instanceof Player || BossBlow.isMinion(e) || e instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwnerUUID() != null
                        || e instanceof net.minecraft.world.entity.animal.AbstractGolem) && Math.hypot(e.getX() - around.x, e.getZ() - around.z) <= radius + e.getBbWidth() / 2);
    }

    /** Un bouclier vient d'arreter un de ses coups. */
    public void onBlockedBy(LivingEntity victim) {
        blocker = victim;
    }

    /** @param heavy un bouclier encaisse les degats, mais il tombe et son porteur recule quand meme ; vrai si le coup a porte */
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

    /** Point d'ou part ce qui traverse l'arene : sa tete. */
    protected Vec3 mouth() {
        return front(3).add(0, 2.2, 0);
    }

    /** Rien entre ce point et lui, a hauteur d'homme : un socle ou une colonne arrete tout. */
    protected boolean seen(Vec3 from, Vec3 feet) {
        return level().clip(new ClipContext(from, feet.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Cases a l'abri d'un souffle parti de {@code from}, comme {@link ZonePayload#safe} les attend. */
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

    // --- Coups recus ---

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

    // --- Mort ---

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server && home != null) {
            level().getEntitiesOfClass(MossCrab.class, new AABB(home, home).inflate(radius() + 2, 12, radius() + 2)).forEach(LivingEntity::kill);
            final List<ServerPlayer> present = fighters.stream().map(server::getPlayerByUUID).filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList();
            fallen(server, present);
            present.forEach(p -> fr.luc.therift.dimension.progress.Milestones.award(p, deep ? "adventure/deep_hermit" : "adventure/lagoon_hermit"));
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

    // --- Barres ---

    /** Barre en plus, par exemple le temps de la crue. */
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

    // --- Divers ---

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
