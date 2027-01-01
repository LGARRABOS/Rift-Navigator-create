package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Stone watcher of the hidden temple (model and gestures approved by the team, 27 December 2026): a statue leaning on its hammer, which awakens.
 * Quick blow, or ground slam announced by a red zone. It is {@code temple/Temple} that wakes it and sends it back to sleep.
 */
public class StoneWatcher extends RiftMonster {
    // Lengths in ticks, those of the animations of stone_watcher.bbmodel: {@code _HIT} is the moment of the blow
    private static final int AWAKEN = 44, QUICK = 24, QUICK_HIT = 12, HEAVY = 56, HEAVY_HIT = 40, TO_STATUE = 32, DEATH = 44;
    private static final net.minecraft.resources.ResourceLocation TOUGH = team.useless.therift.TheRift.id("temple_ordeal");
    /** Rest between two attacks. */
    private static final int REST = 16;
    private static final double REACH = 3.2, HEAVY_AHEAD = 2.4, HEAVY_RADIUS = 2.9;
    private static final float HEAVY_DAMAGE = 1.6f;

    public enum Pose {
        SLEEP, AWAKEN, ROAM, QUICK, HEAVY, RETURN, TO_STATUE
    }

    private static final EntityDataAccessor<Byte> POSE = SynchedEntityData.defineId(StoneWatcher.class, EntityDataSerializers.BYTE);

    /** Client: tick of the last pose change and of the last blow received. */
    public int changedAt = -1000, hurtAt = -1000;
    private int ticks, delay, rest, blows, rang;
    @Nullable
    private Vec3 home, blow, lesson;
    /** Ticks without a player to join, and return to the base in progress. */
    private int lost;
    private boolean strayed;
    private float homeYaw;
    /** Ablaze: faster, less rest between two blows. */
    private boolean ablaze;
    /** It chases nobody outside this zone. */
    @Nullable
    private AABB leash;

    public StoneWatcher(EntityType<? extends StoneWatcher> type, Level level) {
        super(type, level, new Voice(null, SoundContent.GOLEM_HURT.get(), SoundContent.GOLEM_DEATH.get(), 0.6f));
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, (byte) 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (POSE.equals(key)) {
            changedAt = tickCount;
        }
    }

    public Pose stance() {
        return Pose.values()[entityData.get(POSE)];
    }

    private void set(Pose pose) {
        entityData.set(POSE, (byte) pose.ordinal());
        ticks = 0;
    }

    public boolean isAsleep() {
        return stance() == Pose.SLEEP;
    }

    /** Statue on its base, facing {@code yaw}. */
    public void sleep(float yaw) {
        home = position();
        homeYaw = yaw;
        face(yaw);
        set(Pose.SLEEP);
    }

    /** Its first attack: a hammer blow at this spot, wherever the player is. */
    public void demonstrate(Vec3 at) {
        lesson = at;
    }

    public void leash(AABB room) {
        leash = room;
    }

    public void ignite() {
        if (!ablaze) {
            ablaze = true;
            playSound(SoundEvents.FIRECHARGE_USE, 1.4f, 0.7f);
        }
    }

    /** Health points multiplied; the share already lost stays lost. */
    public void toughen(double factor) {
        final var health = getAttribute(Attributes.MAX_HEALTH);
        final double wanted = getAttributeBaseValue(Attributes.MAX_HEALTH) * (factor - 1);
        final var now = health == null ? null : health.getModifier(TOUGH);
        if (health == null || !isAlive() || Math.abs((now == null ? 0 : now.amount()) - wanted) < 0.01) {
            return;
        }
        final float share = getHealth() / getMaxHealth();
        health.addOrReplacePermanentModifier(new AttributeModifier(TOUGH, wanted, AttributeModifier.Operation.ADD_VALUE));
        setHealth(share * getMaxHealth());
    }

    public boolean isAblaze() {
        return ablaze;
    }

    public void wake(int delay) {
        this.delay = delay + 1;
    }

    /** Goes back to its base and becomes a statue again. */
    public void goHome() {
        if (!isAsleep() && isAlive()) {
            setTarget(null);
            set(home == null ? Pose.ROAM : Pose.RETURN);
        }
        ablaze = false;
        delay = 0;
    }

    private void face(float yaw) {
        setYRot(yaw);
        yRotO = yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = yaw;
    }

    /** Egg or command: awake from the start. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        set(Pose.AWAKEN);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("asleep", isAsleep());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        set(tag.getBoolean("asleep") ? Pose.SLEEP : Pose.ROAM);
    }

    @Override
    protected boolean isImmobile() {
        final Pose pose = stance();
        return super.isImmobile() || pose != Pose.ROAM && pose != Pose.RETURN;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && isAlive()) {
            act(server);
        }
    }

    private void act(ServerLevel server) {
        ticks++;
        if (home != null && getY() < home.y - 6) {
            // pushes off the island of the heart
            kill();
            return;
        }
        if (ablaze && tickCount % 3 == 0) {
            server.sendParticles(ParticleContent.TEMPLE_FLAME.get(), getX(), getY() + 1.5, getZ(), 2, 0.4, 0.5, 0.4, 0.01);
        }
        final LivingEntity prey = getTarget();
        switch (stance()) {
            case SLEEP -> {
                if (delay > 0 && --delay == 0) {
                    set(Pose.AWAKEN);
                    playSound(SoundContent.GOLEM_SPAWN.get(), 1.6f, 0.6f);
                    dust(server, position().add(0, 1.2, 0), 30, 0.5);
                } else if (home != null && position().distanceToSqr(home) > 0.01) {
                    moveTo(home.x, home.y, home.z, homeYaw, 0);
                }
            }
            case AWAKEN -> {
                if (ticks == 14) {
                    playSound(SoundEvents.GRINDSTONE_USE, 1f, 0.6f);
                    dust(server, position(), 14, 0.4);
                }
                if (ticks >= AWAKEN) {
                    set(Pose.ROAM);
                    final Player near = server.getNearestPlayer(this, 24);
                    if (near != null && canAttack(near) && !near.isCreative() && !near.isSpectator()) {
                        setTarget(near);
                    }
                    rest = 4;
                }
            }
            case ROAM -> {
                if (rest > 0) {
                    rest--;
                }
                if (lesson != null) {
                    demonstrate(server);
                    return;
                }
                if (comesBack(server, prey) || prey == null || !prey.isAlive()) {
                    return;
                }
                getLookControl().setLookAt(prey, 30, 30);
                final double far = flat(prey);
                if (far > REACH - 0.7) {
                    if (tickCount % 6 == 0 || getNavigation().isDone()) {
                        getNavigation().moveTo(prey, ablaze ? 1.3 : 1);
                    }
                } else {
                    getNavigation().stop();
                }
                if (rest == 0 && far < REACH && Math.abs(prey.getY() - getY()) < 2.5 && hasLineOfSight(prey)) {
                    getNavigation().stop();
                    turn(prey, 180);
                    // a ground slam about every three blows, never two in a row
                    if (blows >= 1 && random.nextInt(2) == 0 || blows >= 3) {
                        blows = 0;
                        blow = position().add(Vec3.directionFromRotation(0, getYRot()).scale(HEAVY_AHEAD));
                        strike(server);
                    } else {
                        blows++;
                        set(Pose.QUICK);
                    }
                }
            }
            case QUICK -> {
                if (prey != null && ticks < QUICK_HIT - 4) {
                    turn(prey, 12);
                }
                if (ticks == QUICK_HIT) {
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.6f);
                    final Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
                    for (Player victim : victims(position(), REACH + 0.3)) {
                        final Vec3 to = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
                        if (to.dot(ahead) > 0.4 && hasLineOfSight(victim)) {
                            push(victim, doHurtTarget(victim) ? 0.55 : 0.4, 0.3);
                        }
                    }
                }
                end(QUICK);
            }
            case HEAVY -> {
                if (ticks == HEAVY_HIT && blow != null) {
                    slam(server, blow);
                }
                end(HEAVY);
            }
            case RETURN -> {
                if (home == null) {
                    set(Pose.ROAM);
                    return;
                }
                setTarget(null);
                if (tickCount % 10 == 0 || getNavigation().isDone()) {
                    getNavigation().moveTo(home.x, home.y, home.z, 1);
                }
                if (position().distanceTo(home) < 1.6 || ticks > 300) {
                    getNavigation().stop();
                    setDeltaMovement(Vec3.ZERO);
                    moveTo(home.x, home.y, home.z, homeYaw, 0);
                    face(homeYaw);
                    set(Pose.TO_STATUE);
                }
            }
            case TO_STATUE -> {
                if (ticks >= TO_STATUE) {
                    setHealth(getMaxHealth());
                    set(Pose.SLEEP);
                }
            }
        }
    }

    private void demonstrate(ServerLevel server) {
        final double far = Math.hypot(lesson.x - getX(), lesson.z - getZ());
        if (ticks > 120) {
            lesson = null;
        } else if (far > HEAVY_AHEAD + 0.5) {
            if (tickCount % 6 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(lesson.x, lesson.y, lesson.z, 1);
            }
        } else {
            getNavigation().stop();
            setYRot((float) Math.toDegrees(Mth.atan2(lesson.z - getZ(), lesson.x - getX())) - 90);
            yBodyRot = yHeadRot = getYRot();
            blow = lesson;
            lesson = null;
            strike(server);
        }
    }

    /**
     * Far from its room (it followed a player up the stairs) and nobody left to join: it comes back to its base, still awake. Without this it
     * stayed up there, and the door its fall opens stayed closed. If stuck on the way, it is put back there when nobody is near it.
     */
    private boolean comesBack(ServerLevel server, @Nullable LivingEntity prey) {
        if (home == null) {
            return false;
        }
        if (tickCount % 10 == 0) {
            final boolean allowed = prey == null || leash == null || leash.contains(prey.position()), there = prey != null && prey.isAlive() && allowed;
            final net.minecraft.world.level.pathfinder.Path way = there && flat(prey) > REACH ? getNavigation().createPath(prey, 1) : null;
            lost = there && (flat(prey) <= REACH && Math.abs(prey.getY() - getY()) < 2.5 || way != null && way.canReach()) ? 0 : lost + 10;
            strayed = lost >= 60 && (strayed ? position().distanceTo(home) > 3 : Math.abs(getY() - home.y) > 3 || position().distanceTo(home) > 22 || !allowed);
            if (strayed) {
                setTarget(null);
                getNavigation().moveTo(home.x, home.y, home.z, 1);
                if (lost > 300 && !server.hasNearbyAlivePlayer(getX(), getY(), getZ(), 8)) {
                    getNavigation().stop();
                    moveTo(home.x, home.y, home.z, homeYaw, 0);
                    dust(server, position(), 20, 0.5);
                    strayed = false;
                    lost = 0;
                }
            }
        }
        return strayed;
    }

    private void strike(ServerLevel server) {
        set(Pose.HEAVY);
        new Telegraph(server, this, position(), 24).circle(blow, HEAVY_RADIUS, HEAVY_HIT);
        playSound(SoundContent.GOLEM_AMBIENT.get(), 1.6f, 0.5f);
    }

    private void end(int length) {
        if (ticks >= length) {
            rest = (ablaze ? REST / 2 : REST) + random.nextInt(ablaze ? 4 : 8);
            set(Pose.ROAM);
        }
    }

    private double flat(LivingEntity to) {
        return Math.hypot(to.getX() - getX(), to.getZ() - getZ());
    }

    private void turn(LivingEntity to, float most) {
        final float yaw = (float) Math.toDegrees(Mth.atan2(to.getZ() - getZ(), to.getX() - getX())) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, most));
        yBodyRot = yHeadRot = getYRot();
    }

    private java.util.List<Player> victims(Vec3 at, double radius) {
        return level().getEntitiesOfClass(Player.class, AABB.ofSize(at, radius * 2, 5, radius * 2), p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
                && !(p instanceof ServerPlayer s && team.useless.therift.dimension.rift.RiftVoice.listening(s))
                && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= radius);
    }

    private void slam(ServerLevel server, Vec3 at) {
        team.useless.therift.dimension.temple.TempleTrials.slam(server, at);
        playSound(SoundContent.GUARDIAN_SLAM.get(), 1.4f, 1.3f);
        for (int i = 0; i < 24; i++) {
            final double a = i * Math.PI / 12;
            server.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.x + Math.cos(a), getY() + 0.2, at.z + Math.sin(a), 0, Math.cos(a), 0.2, Math.sin(a), 0.14);
        }
        dust(server, at, 40, 1.2);
        server.sendParticles(ParticleContent.TEMPLE_FLAME.get(), at.x, getY() + 0.3, at.z, 12, 0.8, 0.1, 0.8, 0.03);
        final float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * HEAVY_DAMAGE;
        for (LivingEntity near : BossBlow.minions(level(), AABB.ofSize(at, HEAVY_RADIUS * 2, 3.2, HEAVY_RADIUS * 2))) {
            if (Math.hypot(near.getX() - at.x, near.getZ() - at.z) <= HEAVY_RADIUS) {
                BossBlow.hurt(near, damageSources().mobAttack(this), damage);
            }
        }
        for (Player victim : victims(at, HEAVY_RADIUS)) {
            // the wave passes under those who jump
            if (!victim.onGround() && victim.getY() > getY() + 0.6 || Math.abs(victim.getY() - getY()) > 1.6) {
                continue;
            }
            final DamageSource source = damageSources().mobAttack(this);
            final boolean parried = victim.isDamageSourceBlocked(source);
            if (victim.hurt(source, damage) || parried) {
                if (parried) {
                    victim.disableShield();
                }
                push(victim, 0.85, 0.35);
            }
        }
    }

    /** Pushes the player back, about four blocks for 0.55; on the island of the heart, rather towards the edge. */
    private void push(Player victim, double strength, double up) {
        Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
        final Vec3 edge = team.useless.therift.dimension.temple.Temple.fromHeart(victim.position());
        if (edge != null) {
            away = away.add(edge.scale(0.8)).normalize();
        }
        final double held = strength * (1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        victim.setDeltaMovement(away.x * held, up, away.z * held);
        victim.hurtMarked = true;
    }

    private void dust(ServerLevel server, Vec3 at, int count, double spread) {
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.POLISHED_DEEPSLATE.defaultBlockState()), at.x, at.y + 0.3, at.z, count, spread, 0.4,
                spread, 0.1);
    }

    /** A statue fears nothing; nor the fire of the heads. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        final Pose pose = stance();
        if (pose == Pose.SLEEP || pose == Pose.RETURN || pose == Pose.TO_STATUE || pose == Pose.AWAKEN && ticks < 10) {
            if (!level().isClientSide && source.getEntity() instanceof Player) {
                playSound(SoundEvents.DEEPSLATE_BRICKS_HIT, 1f, 0.8f);
            }
            return false;
        }
        if (level() instanceof ServerLevel server && team.useless.therift.dimension.temple.Temple.lastHammer(server, this)) {
            // its hammer is still needed for a seal: the blow rings, and the unlit seals glow
            if (source.getEntity() instanceof Player && tickCount - rang > 9) {
                rang = tickCount;
                playSound(SoundEvents.ANVIL_LAND, 0.5f, 1.5f);
                server.sendParticles(ParticleContent.TEMPLE_SPARK.get(), getX(), getY() + 1.4, getZ(), 12, 0.4, 0.5, 0.4, 0.08);
                team.useless.therift.dimension.temple.TempleTrials.showSeals(server);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        hurtAt = tickCount;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(stance() == Pose.SLEEP || stance() == Pose.RETURN || stance() == Pose.TO_STATUE ? null : target);
    }

    @Override
    public boolean isPushable() {
        return !isAsleep() && super.isPushable();
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAsleep();
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel server) {
            if (deathTime == 18) {
                dust(server, position(), 40, 0.8);
                playSound(SoundEvents.DEEPSLATE_BRICKS_BREAK, 1.5f, 0.6f);
            }
            if (deathTime >= DEATH && !isRemoved()) {
                dust(server, position(), 60, 0.8);
                level().broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.DEEPSLATE_BRICKS_STEP, 0.8f, 0.6f);
    }
}
