package team.useless.therift.dimension.town;

import team.useless.therift.dimension.invasion.Invasion;
import team.useless.therift.dimension.network.NoticePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * The body of a resident. They go where {@link Residents} sends them and do their gesture there; when attacked in their quarter, they fight with
 * their tool. They never die: too badly hurt, they go to recover for a cycle at the refuge. Players cannot harm them.
 */
public final class Resident extends PathfinderMob {
    /** Share of health a resident never takes from an invader. */
    private static final float SPARED = 0.3f;
    private static final EntityDataAccessor<String> FOLK = SynchedEntityData.defineId(Resident.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> GESTURE = SynchedEntityData.defineId(Resident.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> JOB = SynchedEntityData.defineId(Resident.class, EntityDataSerializers.STRING);
    private static final double STROLL = 0.8, PACE = 1.05, HASTE = 1.15, REACH = 2.4, SIGHT = 16;
    private static final int STUCK = 50, STRIKE = 24, WITNESS = 40, RETRY = 200;

    @Nullable
    Route route;
    @Nullable
    private Residents.Order order;
    private boolean settled, loaded, careful;
    private int still, strike, retry;
    private Vec3 last = Vec3.ZERO;
    private final Set<BlockPos> doors = new HashSet<>();
    /** Held or leaving: {@link Captives} moves him, not the town. */
    boolean captive;
    /** Client: time of the last change of gesture, and of the last blow received. */
    public float changedAt, hurtAt = -100;

    public Resident(EntityType<? extends Resident> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 0;
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.STEP_HEIGHT, 1.05).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FOLK, "").define(GESTURE, "idle").define(JOB, "none");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(GESTURE)) {
            changedAt = tickCount;
        }
    }

    void become(String folk) {
        entityData.set(FOLK, folk);
    }

    void pose(String gesture) {
        entityData.set(GESTURE, gesture);
    }

    public String folk() {
        return entityData.get(FOLK);
    }

    /** Name of the clip they play when not walking. */
    public String gesture() {
        return entityData.get(GESTURE);
    }

    public String job() {
        return entityData.get(JOB);
    }

    @Override
    public Component getName() {
        return folk().isEmpty() ? super.getName() : Component.translatable("resident.therift." + folk());
    }

    /** They are fighting at the moment, so invaders can target them. */
    public boolean fights() {
        return order != null && order.activity() == Activity.DEFEND;
    }

    // ------------------------------------------------------------------ obeying

    /** @param loaded they have a crate in their arms */
    void obey(Residents.Order next, Job job, boolean loaded) {
        this.loaded = loaded;
        entityData.set(JOB, job.id());
        if (order != null && next.activity() == order.activity() && next.spot().equals(order.spot()) && java.util.Objects.equals(next.bed(), order.bed())) {
            return;
        }
        order = next;
        rise();
        settled = careful = false;
        retry = 0;
        depart();
    }

    private void depart() {
        if (order == null) {
            return;
        }
        final ServerLevel level = (ServerLevel) level();
        BlockPos goal = order.spot().pos();
        if (!Route.standable(level, goal)) {
            // place occupied by a block, or construction not there yet: as near as possible
            goal = BlockPos.findClosestMatch(goal, 5, 3, p -> Route.standable(level, p)).map(BlockPos::immutable).orElse(null);
        }
        final BlockPos here = Route.standable(level, blockPosition()) ? blockPosition()
                : BlockPos.findClosestMatch(blockPosition(), 6, 4, p -> Route.standable(level, p)).map(BlockPos::immutable).orElse(null);
        if (goal == null) {
            route = null;
            settled = true;
            return;
        }
        if (here == null) {
            stranded(goal);
            return;
        }
        route = new Route(here, goal);
        still = 0;
        Residents.seek(this);
    }

    /** Gets out of bed on the side. */
    private void rise() {
        if ("sleep".equals(gesture()) && order != null) {
            final BlockPos side = order.spot().pos();
            entityData.set(GESTURE, "idle");
            if (settled && level() instanceof ServerLevel level) {
                final BlockPos free = BlockPos.findClosestMatch(blockPosition(), 3, 1, p -> Route.standable(level, p)).map(BlockPos::immutable).orElse(side);
                setNoGravity(false);
                moveTo(free.getX() + 0.5, Route.feet(level, free), free.getZ() + 0.5, getYRot(), 0);
            }
        }
        setNoGravity(false);
    }

    /** No path: they appear at their place only if nobody sees them leave or arrive; otherwise they wait and search again. */
    private void stranded(BlockPos goal) {
        route = null;
        retry = RETRY;
        final Vec3 there = Vec3.atBottomCenterOf(goal);
        if (level().players().stream().noneMatch(p -> !p.isSpectator() && (p.distanceToSqr(this) < WITNESS * WITNESS || p.distanceToSqr(there) < WITNESS * WITNESS))) {
            appear(goal);
        }
    }

    /** Arrived, within a few steps. */
    boolean reached(BlockPos goal) {
        return settled && blockPosition().distManhattan(goal) < 5;
    }

    private void appear(BlockPos at) {
        moveTo(at.getX() + 0.5, Route.feet((ServerLevel) level(), at), at.getZ() + 0.5, getYRot(), 0);
        route = null;
        settle();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        if (order == null) {
            if (captive && !getMoveControl().hasWanted()) {
                final Player near = level.getNearestPlayer(this, 12);
                if (near != null) {
                    getLookControl().setLookAt(near);
                }
            }
            return;
        }
        if (!doors.isEmpty() && tickCount % 5 == 0) {
            doors.removeIf(door -> shut(level, door));
        }
        if (order.activity() == Activity.DEFEND && battle(level)) {
            return;
        }
        if (settled) {
            work(level);
            return;
        }
        if (route == null && --retry > 0) {
            entityData.set(GESTURE, "idle");
            return;
        }
        if (route == null) {
            depart();
            return;
        }
        if (!route.done()) {
            entityData.set(GESTURE, "idle");
            return;
        }
        if (route.failed) {
            stranded(route.goal);
            return;
        }
        if (!route.straight && !careful) {
            route.straight = true;
            route.straighten(level);
        }
        walk(level);
    }

    private void walk(ServerLevel level) {
        final BlockPos next = route.steps.peek();
        if (next == null) {
            route = null;
            settle();
            return;
        }
        final double x = next.getX() + 0.5, z = next.getZ() + 0.5, y = Route.feet(level, next);
        if (Math.abs(getX() - x) < 0.4 && Math.abs(getZ() - z) < 0.4 && Math.abs(getY() - y) < 1.1) {
            route.steps.poll();
            still = 0;
            return;
        }
        for (BlockPos at : new BlockPos[]{blockPosition(), next}) {
            if (Vec3.atBottomCenterOf(at).closerThan(position(), 2.2)) {
                open(level, at);
            }
        }
        final boolean hurry = order.activity() == Activity.SHELTER || order.activity() == Activity.DEFEND;
        entityData.set(GESTURE, loaded ? "carry" : "idle");
        getMoveControl().setWantedPosition(x, y, z, hurry ? HASTE : order.activity() == Activity.FREE ? STROLL : PACE);
        getLookControl().setLookAt(x, getEyeY(), z);
        if (++still > STUCK) {
            if (position().distanceTo(last) < 0.6) {
                // pushed against a piece of furniture or another resident: one more step, or a path cell by cell
                if (position().distanceTo(new Vec3(x, y, z)) < 1.8 && Route.standable(level, next)) {
                    moveTo(x, y, z, getYRot(), 0);
                } else {
                    careful = true;
                    route = null;
                }
            }
            still = 0;
        }
        if (still % 25 == 1) {
            last = position();
        }
    }

    String describe() {
        return gesture() + (settled ? "" : route == null ? " (waiting)" : route.found ? " (" + route.steps.size() + " steps left)" : " (searching)");
    }

    private void settle() {
        settled = true;
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        setDeltaMovement(Vec3.ZERO);
        if (order == null) {
            return;
        }
        if (order.bed() != null) {
            final TownPlan.Spot pillow = Residents.pillow((ServerLevel) level(), order.bed());
            if (pillow != null) {
                // lying down, head on the pillow
                lie(pillow.pos(), pillow.pos().getY() + 0.5625, pillow.facing());
                return;
            }
        }
        if ("sleep".equals(order.spot().gesture())) {
            // no bed for them: on the floor, head against the wall
            final BlockPos at = order.spot().pos();
            lie(at, Route.feet((ServerLevel) level(), at), order.spot().facing().getOpposite());
            return;
        }
        turn(order.spot().facing());
        entityData.set(GESTURE, order.spot().gesture());
    }

    private void lie(BlockPos head, double y, Direction facing) {
        setNoGravity(true);
        turn(facing);
        moveTo(head.getX() + 0.5, y, head.getZ() + 0.5, facing.toYRot(), 0);
        entityData.set(GESTURE, "sleep");
    }

    private void turn(Direction facing) {
        setYRot(facing.toYRot());
        yBodyRot = yHeadRot = facing.toYRot();
        yBodyRotO = yHeadRotO = yRotO = getYRot();
    }

    /** At their place: they do not drift, and their tool can be heard. */
    private void work(ServerLevel level) {
        if ("sleep".equals(gesture())) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        final BlockPos spot = order.spot().pos();
        if (position().distanceTo(Vec3.atBottomCenterOf(spot)) > 1.6 && Route.standable(level, spot)) {
            settled = false;
            route = null;
            return;
        }
        final Direction facing = order.spot().facing();
        setYRot(facing.toYRot());
        yBodyRot = facing.toYRot();
        final Player near = level.getNearestPlayer(this, 5);
        if (near != null && ("talk".equals(gesture()) || "idle".equals(gesture()))) {
            getLookControl().setLookAt(near);
        }
        final int beat = tickCount % 40;
        final BlockPos front = spot.relative(facing);
        final BlockState worked = level.getBlockState(front);
        switch (gesture()) {
            case "chop" -> {
                if (beat == 18 && !worked.isAir()) {
                    playSound(SoundEvents.AXE_STRIP, 0.7f, 0.8f + random.nextFloat() * 0.2f);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, worked), front.getX() + 0.5 - facing.getStepX() * 0.5, front.getY() + 0.8, front.getZ() + 0.5 - facing.getStepZ() * 0.5, 8, 0.15, 0.15, 0.15, 0.02);
                }
            }
            case "hammer" -> {
                if (beat == 10 || beat == 30) {
                    playSound(SoundEvents.WOOD_HIT, 0.9f, 0.7f + random.nextFloat() * 0.2f);
                }
            }
            case "farm" -> {
                if (beat == 20) {
                    playSound(SoundEvents.HOE_TILL, 0.5f, 0.9f + random.nextFloat() * 0.2f);
                }
            }
            case "eat" -> {
                if (beat == 20) {
                    playSound(SoundEvents.GENERIC_EAT, 0.4f, 0.9f + random.nextFloat() * 0.2f);
                }
            }
            default -> {
            }
        }
    }

    private void open(ServerLevel level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand() && !door.isOpen(state)) {
            door.setOpen(this, level, state, pos, true);
            doors.add(pos.immutable());
        }
    }

    /** Closes behind them; true when there is nothing left to do. */
    private boolean shut(ServerLevel level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock door) || !door.isOpen(state)) {
            return true;
        }
        if (position().distanceTo(Vec3.atBottomCenterOf(pos)) < 1.7 || !level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(0.3)).isEmpty()) {
            return false;
        }
        door.setOpen(this, level, state, pos, false);
        return true;
    }

    // ------------------------------------------------------------------ fighting

    /** True as long as an invader is within reach. */
    private boolean battle(ServerLevel level) {
        if (tickCount % 10 == 0) {
            final BlockPos home = order.spot().pos();
            setTarget(level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(SIGHT, 6, SIGHT), m -> m.isAlive() && Invasion.isInvader(m) && m.position().closerThan(Vec3.atCenterOf(home), SIGHT * 1.6))
                    .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null));
        }
        final LivingEntity foe = getTarget();
        if (strike > 0) {
            strike--;
        }
        if (foe == null || !foe.isAlive()) {
            if (settled && "fight".equals(gesture())) {
                settled = false;
                route = null;
                entityData.set(GESTURE, "idle");
            }
            return false;
        }
        settled = true;
        route = null;
        getLookControl().setLookAt(foe, 30, 30);
        final double reach = REACH + foe.getBbWidth() / 2;
        if (distanceTo(foe) > reach) {
            if (tickCount % 8 == 0) {
                getNavigation().moveTo(foe, HASTE);
            }
            if (strike < STRIKE - 14) {
                entityData.set(GESTURE, "guard");
            }
        } else {
            getNavigation().stop();
            lookAt(foe, 30, 30);
            if (strike <= 0) {
                strike = STRIKE;
                entityData.set(GESTURE, "guard");
                entityData.set(GESTURE, "fight");
                level.broadcastEntityEvent(this, (byte) 60);
            } else if (strike == STRIKE - 8) {
                // they wear the enemy down and hold it back, but the last blow belongs to the players: without them,
                // the town does not win by itself
                if (foe.getHealth() - getAttributeValue(Attributes.ATTACK_DAMAGE) > foe.getMaxHealth() * SPARED) {
                    doHurtTarget(foe);
                }
                playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.8f, 0.9f);
            }
        }
        return true;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 60) {
            // a new blow: the gesture starts from the beginning
            changedAt = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        // only invaders can hurt them
        return !source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                && !(source.getEntity() instanceof Mob mob && Invasion.isInvader(mob) && fights()) || super.isInvulnerableTo(source);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        if (!source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) && amount >= getHealth() && level() instanceof ServerLevel level) {
            final TownData data = TownData.get(level);
            final TownData.Folk folk = data.folk(folk());
            if (folk != null) {
                Town.heal(data, folk);
            }
            setHealth(getMaxHealth());
            setTarget(null);
            settled = false;
            return;
        }
        super.actuallyHurt(source, amount);
    }

    @Override
    public void animateHurt(float yaw) {
        super.animateHurt(yaw);
        hurtAt = tickCount;
    }

    // ------------------------------------------------------------------ talking

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer talker && !talker.isSpectator()) {
            Talk.with(talker, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ------------------------------------------------------------------ miscellaneous

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // no fall damage, no trampled crops
        resetFallDistance();
    }

    @Override
    public boolean isPushable() {
        return !"sleep".equals(gesture()) && super.isPushable();
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }
}
