package fr.luc.therift.navigation.rift;

import fr.luc.therift.dimension.rift.RiftView;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.navigation.jump.JumpService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rift: a flat glowing tear, facing along {@link #normal()}.
 * <ul>
 * <li>Departure rift: opened in front of the emitter at the end of the charge. The ship must go through it before it
 * closes; as soon as it touches its plane, it jumps (see {@link RiftCrossing}).</li>
 * <li>Arrival rift: opened above the anchor, the ship comes out of it; it closes by itself.</li>
 * </ul> Purely visual on the client (no collision). Not saved: an open rift disappears on restart.
 */
public class RiftEntity extends Entity implements RiftView {

    /** Duration of the closing animation (and of the opening of an arrival rift), in ticks. */
    public static final int ANIM_TICKS = 20;
    /**
     * Duration of the formation of a departure rift: crack lengthening at the end of the beam, outline moving apart,
     * then inside filling up. It can be crossed only once formed.
     */
    public static final int FORMING_TICKS = 80;
    /** Lifetime of an arrival rift, closing included. */
    public static final int ARRIVAL_TICKS = 80;

    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> NORMAL = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.VECTOR3);
    /** Tick when closing starts, or -1 as long as it is open. */
    private static final EntityDataAccessor<Integer> CLOSING_AT = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
    /** Announcement crack (arrival alert): progress of the charge, or -1 for a real rift. */
    private static final EntityDataAccessor<Float> PREVIEW = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
    /** Length of the opening, in ticks. */
    private static final EntityDataAccessor<Integer> OPEN_ANIM = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);

    /**
     * Drift (subspace rifts): target point and speed in blocks per tick. The client and the server move the rift in the
     * same way, so the movement stays smooth despite the spaced updates.
     */
    private static final EntityDataAccessor<Vector3f> DRIFT_TO = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DRIFT_SPEED = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);

    /** Open departure rifts, by ship (server side). */
    private static final Map<UUID, RiftEntity> DEPARTURES = new HashMap<>();

    private boolean departure;
    @Nullable
    private UUID shipId;
    @Nullable
    private UUID anchorId;
    private int openTicks = ARRIVAL_TICKS - ANIM_TICKS;
    private boolean crossed;
    /** Server side: last refresh of an announcement crack. */
    private int lastPreview;
    /** Client side: displayed progress of the announcement crack, smoothed. */
    private float shownPreview;

    public RiftEntity(EntityType<? extends RiftEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Prepares a rift (to be added to the world afterwards). */
    public void setup(Vec3 center, Vec3 normal, float width, float height, int color) {
        setPos(center);
        final Vec3 n = normal.normalize();
        entityData.set(NORMAL, new Vector3f((float) n.x, (float) n.y, (float) n.z));
        entityData.set(WIDTH, width);
        entityData.set(HEIGHT, height);
        entityData.set(COLOR, color);
    }

    /** Announcement crack of the arrival alert; closes by itself without news for 2.5 s. */
    public void setPreview(float progress) {
        entityData.set(PREVIEW, Math.max(0f, Math.min(1f, progress)));
        lastPreview = tickCount;
    }

    public boolean isPreview() {
        return entityData.get(PREVIEW) >= 0;
    }

    private int hold;

    public void setDeparture(UUID shipId, UUID anchorId, int openTicks) {
        this.departure = true;
        this.shipId = shipId;
        this.anchorId = anchorId;
        this.openTicks = openTicks;
        entityData.set(OPEN_ANIM, FORMING_TICKS);
    }

    /** Time open before closing (ticks), for a rift that is not a departure rift. */
    public void setLifetime(int ticks) {
        this.openTicks = ticks;
    }

    /** Slides the rift towards {@code target} at {@code speed} blocks per tick; it stops there. */
    public void drift(Vec3 target, double speed) {
        entityData.set(DRIFT_TO, new Vector3f((float) target.x, (float) target.y, (float) target.z));
        entityData.set(DRIFT_SPEED, (float) speed);
    }

    private void applyDrift() {
        final float speed = entityData.get(DRIFT_SPEED);
        if (speed <= 0f) {
            return;
        }
        final Vector3f to = entityData.get(DRIFT_TO);
        final Vec3 delta = new Vec3(to.x - getX(), to.y - getY(), to.z - getZ());
        final double length = delta.length();
        if (length < 1.0e-3) {
            return;
        }
        final Vec3 step = length <= speed ? delta : delta.scale(speed / length);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    /** The departure rift open for this ship, or null. */
    @Nullable
    public static RiftEntity departureOf(UUID shipId) {
        final RiftEntity rift = DEPARTURES.get(shipId);
        if (rift != null && rift.isRemoved()) {
            DEPARTURES.remove(shipId);
            return null;
        }
        return rift;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WIDTH, 8f);
        builder.define(HEIGHT, 12f);
        builder.define(COLOR, 0xB44CFF);
        builder.define(NORMAL, new Vector3f(0, 0, 1));
        builder.define(CLOSING_AT, -1);
        builder.define(OPEN_ANIM, ANIM_TICKS);
        builder.define(PREVIEW, -1f);
        builder.define(DRIFT_TO, new Vector3f());
        builder.define(DRIFT_SPEED, 0f);
    }

    public float riftWidth() {
        return entityData.get(WIDTH);
    }

    public float riftHeight() {
        return entityData.get(HEIGHT);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public Vec3 normal() {
        final Vector3f n = entityData.get(NORMAL);
        return new Vec3(n.x, n.y, n.z);
    }

    public boolean isDeparture() {
        return departure;
    }

    @Nullable
    public UUID shipId() {
        return shipId;
    }

    @Nullable
    public UUID anchorId() {
        return anchorId;
    }

    /** Visible opening, from 0 (closed) to 1 (wide open). */
    public float openness(float partialTick) {
        final float age = tickCount + partialTick;
        final int closingAt = entityData.get(CLOSING_AT);
        float open = isPreview()
                ? CRACK_END * (0.15f + 0.85f * shownPreview) * Math.min(1f, age / ANIM_TICKS)
                : Math.min(1f, age / entityData.get(OPEN_ANIM));
        if (closingAt >= 0) {
            open = Math.min(open, Math.max(0f, 1f - (age - closingAt) / ANIM_TICKS));
        }
        return open;
    }

    @Override
    public float closing(float partialTick) {
        final int closingAt = entityData.get(CLOSING_AT);
        return isPreview() || closingAt < entityData.get(OPEN_ANIM) ? 0f
                : Math.max(0f, Math.min(1f, (tickCount + partialTick - closingAt) / ANIM_TICKS));
    }

    /**
     * True when the rift can be crossed: halfway through its formation, when its outline has moved apart (and as long
     * as it is not closing). A ship going through before that does not jump: it must turn round.
     */
    public boolean isCrossable() {
        return tickCount >= crossableAt() && !isClosing();
    }

    /** Cutscene: not crossable before this tick, and open for that much longer. */
    void holdUntil(int tick) {
        openTicks += Math.max(0, tick - crossableAt());
        hold = tick;
    }

    /** The ship is already in the formed rift: do not make it wait any more, it would overshoot it. */
    void release() {
        if (hold > tickCount && tickCount >= entityData.get(OPEN_ANIM) / 2) {
            hold = tickCount;
        }
    }

    /** Tick from which the rift can be crossed. */
    public int crossableAt() {
        return Math.max(entityData.get(OPEN_ANIM) / 2, hold);
    }

    public boolean isClosing() {
        return entityData.get(CLOSING_AT) >= 0;
    }

    public void close() {
        if (!isClosing()) {
            entityData.set(CLOSING_AT, tickCount);
            if (!level().isClientSide) {
                level().playSound(null, getX(), getY(), getZ(),
                        fr.luc.therift.navigation.content.RiftSounds.RIFT_CLOSE.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, isPreview() ? 1.5f : 3.0f, 1.0f);
            }
        }
        if (shipId != null && DEPARTURES.get(shipId) == this) {
            DEPARTURES.remove(shipId);
        }
    }

    /** Marks the rift as crossed: the jump is in progress, it no longer triggers anything. */
    public boolean markCrossed() {
        if (crossed) {
            return false;
        }
        crossed = true;
        return true;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide && departure && shipId != null) {
            final RiftEntity previous = DEPARTURES.put(shipId, this);
            if (previous != null && previous != this) {
                previous.close();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        applyDrift();
        if (level().isClientSide) {
            if (isPreview()) {
                shownPreview += (entityData.get(PREVIEW) - shownPreview) * 0.08f;
            }
            if (!isPreview() && !isClosing()) {
                // The open rift rumbles: nobody approaches it by mistake. Range: 16 x volume blocks.
                fr.luc.therift.navigation.client.ClientHooks.loop(this,
                        fr.luc.therift.navigation.content.RiftSounds.RIFT_AMBIENT.get(), position(), 3.0f, 1.0f);
            }
            return;
        }
        final int closingAt = entityData.get(CLOSING_AT);
        if (closingAt >= 0) {
            if (tickCount - closingAt >= ANIM_TICKS) {
                discard();
            }
            return;
        }
        if (isPreview()) {
            if (tickCount - lastPreview > 50) {
                close();
            }
            return;
        }
        if (tickCount >= openTicks) {
            if (departure && !crossed) {
                RiftCrossing.expired((ServerLevel) level(), this);
            }
            close();
            return;
        }
        if (departure && !crossed) {
            RiftCrossing.tick((ServerLevel) level(), this);
        }
    }

    /** Ticks left before closing. */
    public int ticksLeft() {
        return Math.max(0, openTicks - tickCount);
    }

    /** Box containing the rift (for display and detection). */
    public AABB riftBox() {
        final Vec3 n = normal();
        final Vec3[] axes = axes(n);
        final double hw = riftWidth() / 2.0;
        final double hh = riftHeight() / 2.0;
        final double ex = Math.abs(axes[0].x) * hw + Math.abs(axes[1].x) * hh + Math.abs(n.x) * 0.5;
        final double ey = Math.abs(axes[0].y) * hw + Math.abs(axes[1].y) * hh + Math.abs(n.y) * 0.5;
        final double ez = Math.abs(axes[0].z) * hw + Math.abs(axes[1].z) * hh + Math.abs(n.z) * 0.5;
        return new AABB(getX() - ex, getY() - ey, getZ() - ez, getX() + ex, getY() + ey, getZ() + ez);
    }

    /** Axes of the plane of the rift, see {@link fr.luc.therift.dimension.rift.RiftShape#axes}. */
    public static Vec3[] axes(Vec3 normal) {
        return fr.luc.therift.dimension.rift.RiftShape.axes(normal);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // Broken glass, shards and dust stick out all around the rift.
        return riftBox().inflate(Math.max(riftWidth(), riftHeight() * 0.5));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 512.0 * 512.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void remove(RemovalReason reason) {
        if (shipId != null && DEPARTURES.get(shipId) == this) {
            DEPARTURES.remove(shipId);
        }
        super.remove(reason);
    }

    /** Sable ship concerned, if it is still in this world. */
    @Nullable
    ServerSubLevel ship() {
        return shipId == null ? null : JumpService.findShip((ServerLevel) level(), shipId);
    }
}
