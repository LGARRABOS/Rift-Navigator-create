package team.useless.therift.dimension.rift;

import team.useless.therift.dimension.client.LoopSounds;
import team.useless.therift.dimension.content.SoundContent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Vertical rift leading on foot into The Rift ({@link RiftTravel#enter}): natural rift, which attracts nearby players, or
 * distress rift opened by the beacon (without attraction). It forms in 4 s, touches neither blocks nor other entities,
 * and is not saved: an open rift disappears on restart.
 */
public class NaturalRiftEntity extends Entity implements RiftView {
    public static final float WIDTH = 2.5f;
    public static final float HEIGHT = 4.0f;
    /** Forming (and minimum time before one can enter), then closing, in ticks. */
    public static final int FORMING_TICKS = 80;
    public static final int CLOSING_TICKS = 20;
    private static final int COLOR = 0xB44CFF;
    /**
     * Attraction per tick at the edge of the radius, and just before the grip zone (stronger than a player running and
     * jumping).
     */
    private static final double PULL_EDGE = 0.02;
    private static final double PULL_CENTER = 0.24;
    /** Grip zone, in blocks around the centre: the rift carries the player off there, there is no more escape. */
    private static final double GRIP = 4.5;
    private static final double GRIP_SPEED = 0.45;
    private static final double GRIP_SPEED_CENTER = 0.8;
    /** Speed at which a player blocked by a wall, or under the rift, is lifted. */
    private static final double LIFT = 0.35;
    /** A player staying too close for this long (ticks) is absorbed, even if a block holds them back. */
    private static final int HOLD_TICKS = 60;
    private static final double HOLD_SHARE = 0.6;
    /**
     * Share of the radius from which a wall between the player and the rift no longer protects them: they are lifted,
     * and count as held.
     */
    private static final double WALL_SHARE = 0.8;

    private static final EntityDataAccessor<Boolean> CLOSING =
            SynchedEntityData.defineId(NaturalRiftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PULL_RADIUS =
            SynchedEntityData.defineId(NaturalRiftEntity.class, EntityDataSerializers.INT);

    /** Players the rift leaves alone (they have just travelled, or are listening to the voice), by identifier. */
    private static final EntityDataAccessor<CompoundTag> SPARED =
            SynchedEntityData.defineId(NaturalRiftEntity.class, EntityDataSerializers.COMPOUND_TAG);

    /** Server: for how many ticks each player has been held near the rift. */
    private final Map<UUID, Integer> held = new HashMap<>();
    /** World time of the closing (counts even when the world no longer runs for lack of a player). */
    private long closesAt = Long.MAX_VALUE;
    /** Local tick (server or client) of the start of the closing, -1 before. */
    private int closedAt = -1;

    public NaturalRiftEntity(EntityType<? extends NaturalRiftEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** @param floor middle of the bottom of the rift; it faces direction {@code yaw} */
    public static NaturalRiftEntity open(ServerLevel level, Vec3 floor, float yaw, int lifetimeTicks, int pullRadius) {
        final NaturalRiftEntity rift = new NaturalRiftEntity(RiftTravel.NATURAL_RIFT.get(), level);
        rift.setPos(floor.x, floor.y + HEIGHT / 2, floor.z);
        rift.setYRot(yaw);
        rift.closesAt = level.getGameTime() + lifetimeTicks;
        rift.entityData.set(PULL_RADIUS, pullRadius);
        level.addFreshEntity(rift);
        level.playSound(null, rift.getX(), rift.getY(), rift.getZ(), SoundContent.RIFT_WARNING.get(), SoundSource.AMBIENT, 4.0f, 0.8f);
        level.playSound(null, rift.getX(), rift.getY(), rift.getZ(), SoundContent.RIFT_OPEN.get(), SoundSource.AMBIENT, 4.0f, 1.1f);
        return rift;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CLOSING, false);
        builder.define(PULL_RADIUS, 0);
        builder.define(SPARED, new CompoundTag());
    }

    @Override
    public void tick() {
        super.tick();
        if (entityData.get(CLOSING) && closedAt < 0) {
            closedAt = tickCount;
        }
        if (level().isClientSide) {
            if (closedAt < 0) {
                LoopSounds.keep(this, SoundContent.RIFT_AMBIENT.get(), SoundSource.AMBIENT, position(), 1.6f, 1.15f);
                pullLocalPlayer();
            }
            return;
        }
        if (closedAt >= 0) {
            if (tickCount - closedAt >= CLOSING_TICKS) {
                discard();
            }
            return;
        }
        if (level().getGameTime() >= closesAt) {
            close();
            return;
        }
        final ServerLevel level = (ServerLevel) level();
        if (tickCount % 100 == 20 && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 32)) {
            RiftTravel.preloadLanding(level.getServer());
        }
        final int radius = entityData.get(PULL_RADIUS);
        final CompoundTag spared = new CompoundTag();
        for (Player player : level.players().toArray(Player[]::new)) {
            if (!(player instanceof ServerPlayer traveller) || !player.isAlive() || player.isSpectator()) {
                continue;
            }
            final double distance = toCenter(player).length();
            final boolean near = player.getBoundingBox().intersects(box().inflate(0.5));
            if (!near && distance > radius) {
                held.remove(player.getUUID());
                continue;
            }
            if (RiftTravel.justTravelled(traveller)) {
                RiftTravel.keepAway(traveller);
                spared.putBoolean(player.getStringUUID(), true);
                held.remove(player.getUUID());
            } else if (tickCount >= FORMING_TICKS && (near && touches(player) || heldTooLong(player, distance, radius))) {
                held.remove(player.getUUID());
                RiftTravel.enter(traveller);
            }
        }
        if (!spared.equals(entityData.get(SPARED))) {
            entityData.set(SPARED, spared);
        }
    }

    /** A block may hold the player beside or below the rift: it ends up taking them all the same. */
    private boolean heldTooLong(Player player, double distance, int radius) {
        final boolean close = distance <= radius * HOLD_SHARE
                || distance <= radius * WALL_SHARE && blocked(player, toCenter(player));
        if (!close || player.isCreative() || player.isPassenger()) {
            held.remove(player.getUUID());
            return false;
        }
        return held.merge(player.getUUID(), 1, Integer::sum) >= HOLD_TICKS;
    }

    /** From the middle of the player's body to the centre of the rift. */
    private Vec3 toCenter(Player player) {
        return position().subtract(player.getBoundingBox().getCenter());
    }

    /** Does the player touch the plane of the rift, within its opening? */
    private boolean touches(Player player) {
        final Vec3 n = normal();
        final Vec3 d = player.getBoundingBox().getCenter().subtract(position());
        final double across = d.dot(RiftShape.axes(n)[0]);
        return Math.abs(d.dot(n)) < 0.55 && Math.abs(across) < WIDTH / 2 && Math.abs(d.y) < HEIGHT / 2 + 0.5;
    }

    /**
     * Attraction, computed by the player's client (it decides the player's movement). From the edge of the radius to the
     * grip zone it grows until it outpaces a running player; in that zone it lifts them and carries them to the centre. A
     * wall or a step between them and the rift does not stop it: they are pulled over it. Nothing in creative, in
     * spectator, on a mount, nor for a spared player ({@link #SPARED}).
     */
    private void pullLocalPlayer() {
        final int radius = entityData.get(PULL_RADIUS);
        if (radius <= 0 || tickCount < FORMING_TICKS) {
            return;
        }
        for (Player player : level().players()) {
            if (!player.isLocalPlayer() || !player.isAlive() || player.isCreative() || player.isSpectator()
                    || player.isPassenger() || entityData.get(SPARED).contains(player.getStringUUID())) {
                continue;
            }
            final Vec3 to = toCenter(player);
            final double distance = to.length();
            if (distance > radius || distance < 0.05) {
                continue;
            }
            final double grip = Math.min(GRIP, radius * 0.45);
            final Vec3 speed = player.getDeltaMovement();
            if (distance <= grip) {
                final double pull = Mth.lerp(distance / grip, GRIP_SPEED_CENTER, GRIP_SPEED);
                Vec3 wanted = to.scale(Math.min(pull, distance) / distance);
                if (blocked(player, to)) {
                    wanted = new Vec3(wanted.x, Math.max(wanted.y, LIFT), wanted.z);
                }
                player.setDeltaMovement(speed.lerp(wanted, 0.6));
                player.resetFallDistance();
                continue;
            }
            final double flat = to.horizontalDistance();
            double pull = Mth.lerp((radius - distance) / (radius - grip), PULL_EDGE, PULL_CENTER);
            // Same final speed on the ground, in the air and in water, where friction is not the same.
            pull *= player.isInWater() ? 0.45 : player.onGround() ? 1.0 : 0.2;
            final Vec3 pulled = flat < 0.05 ? speed : speed.add(to.x / flat * pull, 0, to.z / flat * pull);
            final boolean below = to.y > 1.2;
            final boolean lifted = below && flat < 1.5 || (below || distance <= radius * WALL_SHARE) && blocked(player, to);
            player.setDeltaMovement(lifted ? new Vec3(pulled.x, Math.max(pulled.y, LIFT), pulled.z) : pulled);
            if (lifted) {
                player.resetFallDistance();
            }
        }
    }

    /** Does a block prevent the player from moving towards the rift? */
    private boolean blocked(Player player, Vec3 to) {
        final double flat = to.horizontalDistance();
        return flat > 0.3 && !level().noCollision(player,
                player.getBoundingBox().deflate(0.01).move(to.x / flat * 0.3, 0, to.z / flat * 0.3));
    }

    public void close() {
        if (closedAt < 0) {
            closedAt = tickCount;
            entityData.set(CLOSING, true);
            level().playSound(null, getX(), getY(), getZ(), SoundContent.RIFT_CLOSE.get(), SoundSource.AMBIENT, 2.0f, 1.1f);
        }
    }

    public boolean isOpen() {
        return isAlive() && closedAt < 0;
    }

    private AABB box() {
        final Vec3 side = RiftShape.axes(normal())[0].scale(WIDTH / 2);
        final double ex = Math.abs(side.x) + 0.3, ez = Math.abs(side.z) + 0.3;
        return new AABB(getX() - ex, getY() - HEIGHT / 2, getZ() - ez, getX() + ex, getY() + HEIGHT / 2, getZ() + ez);
    }

    // --- shape -----------------------------------------------------------------------------------------------------

    @Override
    public float riftWidth() {
        return WIDTH;
    }

    @Override
    public float riftHeight() {
        return HEIGHT;
    }

    @Override
    public int color() {
        return COLOR;
    }

    @Override
    public Vec3 normal() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    @Override
    public float openness(float partialTick) {
        final float age = tickCount + partialTick;
        final float open = Math.min(1f, age / FORMING_TICKS);
        return closedAt < 0 ? open : Math.min(open, Math.max(0f, 1f - (age - closedAt) / CLOSING_TICKS));
    }

    @Override
    public float closing(float partialTick) {
        return closedAt < FORMING_TICKS ? 0f : Math.min(1f, (tickCount + partialTick - closedAt) / CLOSING_TICKS);
    }

    // --- bodiless entity, never saved ------------------------------------------------------------------------

    @Override
    public AABB getBoundingBoxForCulling() {
        return box().inflate(12.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 192.0 * 192.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
