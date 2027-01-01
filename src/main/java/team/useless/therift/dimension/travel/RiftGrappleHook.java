package team.useless.therift.dimension.travel;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.entity.RiftCreatures;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Hook of the rift grapple. It flies straight through creatures and sticks in the first block. The attachment point is
 * kept per block: on a drifting island or a ship, this block is in Sable's storage zone and {@link TheRift#worldPosition}
 * says where it really is, so the hook follows.
 */
public final class RiftGrappleHook extends Projectile {
    /** Range in blocks, and margin before the line breaks once attached. */
    public static final double RANGE = 50;
    private static final double SLACK = 8;
    private static final float SPEED = 3f;
    /** Attached to the top of a block: releases at this distance, the player lands. */
    private static final double LANDS_AT = 2;

    private static final EntityDataAccessor<Optional<BlockPos>> ANCHOR =
            SynchedEntityData.defineId(RiftGrappleHook.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    /** Point hit, counted from the corner of the block: storage coordinates are too large for floats. */
    private static final EntityDataAccessor<Vector3f> OFFSET =
            SynchedEntityData.defineId(RiftGrappleHook.class, EntityDataSerializers.VECTOR3);

    /** Hooks out, per player (server). */
    private static final Map<UUID, RiftGrappleHook> OUT = new HashMap<>();

    private Vec3 start = Vec3.ZERO;
    private Direction face = Direction.UP;

    public RiftGrappleHook(EntityType<? extends RiftGrappleHook> type, Level level) {
        super(type, level);
        noCulling = true;
        setNoGravity(true);
    }

    RiftGrappleHook(ServerPlayer player) {
        this(RiftCreatures.RIFT_GRAPPLE_HOOK.get(), player.level());
        setOwner(player);
        start = player.getEyePosition();
        setPos(start);
        shoot(player.getLookAngle().x, player.getLookAngle().y, player.getLookAngle().z, SPEED, 0);
        OUT.put(player.getUUID(), this);
    }

    /** Hook already out for this player, or null (server). */
    @Nullable
    public static RiftGrappleHook of(ServerPlayer player) {
        final RiftGrappleHook hook = OUT.get(player.getUUID());
        return hook == null || hook.isRemoved() ? null : hook;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ANCHOR, Optional.empty());
        builder.define(OFFSET, new Vector3f());
    }

    public boolean attached() {
        return entityData.get(ANCHOR).isPresent();
    }

    /** Where the attachment point is in the world, or null if the hook is still flying. */
    @Nullable
    public Vec3 anchor() {
        final BlockPos block = entityData.get(ANCHOR).orElse(null);
        if (block == null) {
            return null;
        }
        final Vector3f in = entityData.get(OFFSET);
        return TheRift.worldPosition.apply(level(), new Vec3(block.getX() + in.x, block.getY() + in.y, block.getZ() + in.z));
    }

    /** Point of the player that is pulled towards the hook. */
    public static Vec3 grip(Player player) {
        return player.position().add(0, player.getBbHeight() * 0.7, 0);
    }

    @Override
    public void tick() {
        super.tick();
        final Vec3 anchor = anchor();
        if (anchor != null) {
            setDeltaMovement(Vec3.ZERO);
            setPos(anchor);
        }
        if (level().isClientSide) {
            if (anchor == null) {
                setPos(position().add(getDeltaMovement()));
            }
            return;
        }
        if (!(getOwner() instanceof ServerPlayer player) || !player.isAlive() || player.level() != level()
                || player.isPassenger() || player.isSpectator() || RiftGrapple.stack(player).isEmpty()) {
            discard();
        } else if (anchor == null) {
            fly(player);
        } else {
            hold(player, anchor);
        }
    }

    private void fly(ServerPlayer player) {
        final Vec3 from = position(), to = from.add(getDeltaMovement());
        if (!((ServerLevel) level()).isPositionEntityTicking(BlockPos.containing(to))) {
            // beyond the simulation distance, the hook would stop in mid-flight
            discard();
            return;
        }
        final BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(to);
            if (to.distanceTo(start) > RANGE) {
                discard();
            }
            return;
        }
        final BlockPos block = hit.getBlockPos();
        final Vec3 at = hit.getLocation();
        face = hit.getDirection();
        // depending on the case, the point hit is given in the world or in the storage zone: only the latter is near
        // the block
        final Vec3 in = at.distanceTo(Vec3.atCenterOf(block)) < 2 ? at.subtract(Vec3.atLowerCornerOf(block))
                : new Vec3(0.5 + face.getStepX() * 0.5, 0.5 + face.getStepY() * 0.5, 0.5 + face.getStepZ() * 0.5);
        entityData.set(OFFSET, in.toVector3f());
        entityData.set(ANCHOR, Optional.of(block.immutable()));
        setDeltaMovement(Vec3.ZERO);
        setPos(anchor());
        // fired from outside into a dungeon
        if (DungeonRules.isInside(level(), BlockPos.containing(position()))) {
            RiftGrapple.fizzle(player);
            discard();
            return;
        }
        playSound(SoundEvents.TRIDENT_HIT_GROUND, 0.8f, 1.4f);
        RiftGrapple.setPulled(player, true);
        RiftGrapple.wear(player);
    }

    private void hold(ServerPlayer player, Vec3 anchor) {
        final BlockPos block = entityData.get(ANCHOR).orElseThrow();
        final double distance = grip(player).distanceTo(anchor);
        if (player.isShiftKeyDown() || distance > RANGE + SLACK || face == Direction.UP && distance < LANDS_AT
                || !level().isLoaded(block) || level().getBlockState(block).isAir()) {
            discard();
            return;
        }
        if (DungeonRules.isInside(level(), player.blockPosition())) {
            RiftGrapple.fizzle(player);
            discard();
            return;
        }
        player.resetFallDistance();
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!level().isClientSide) {
            final Entity owner = getOwner();
            if (owner instanceof ServerPlayer player && OUT.remove(player.getUUID(), this)) {
                RiftGrapple.setPulled(player, false);
                player.resetFallDistance();
            } else {
                OUT.values().remove(this);
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        // once attached, each client computes the hook's place itself
        if (!attached()) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }
}
