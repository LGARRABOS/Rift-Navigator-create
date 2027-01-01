package team.useless.therift.navigation.content;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Rift connector (asked by the team, 7 December 2026): docking without redstone, hull to hull. Two connectors (or a connector
 * and a connector anchor) whose front faces touch, turned towards each other, link by themselves through a fixed Sable
 * constraint between the centres of their front faces. A jump also places the ship's connector against the target anchor
 * ({@link team.useless.therift.navigation.jump.ConnectorDocking}) then calls {@link #dockTo}.
 * <p>Both sides keep the partner (Sable sub-level, or none for a block of the world, and position of the block in its
 * frame). The side that started the docking ("leader") owns the constraint and recreates it if needed (world loading,
 * dimension change: the sub-level object changes). After undocking, the connector waits to be moved away from its former
 * partner before it can attach again. The partner is declared to Sable as a connection dependency: docked ships jump
 * together.
 */
public class RiftConnectorBlockEntity extends BlockEntity implements BlockEntitySubLevelActor {

    /**
     * Gap between the front faces of two docked connectors, in blocks (the team, 7 December 2026: the effect of the
     * extending connector is kept; each arm extends by half a block and they meet in the middle of this gap).
     */
    public static final double GAP = 1.0;
    /**
     * Maximum distance between the two arm tips (extended) to dock automatically, in blocks. Wide (the team, 8 December
     * 2026: too precise when piloting by hand): the constraint then brings the ship back into place.
     */
    public static final double CAPTURE_DISTANCE = 1.5;
    /** Maximum angle between the two faces (cosine of 35 degrees). */
    public static final double CAPTURE_COS = Math.cos(Math.toRadians(35));
    /** Distance to reach after undocking before being able to attach again automatically (right click: at once). */
    public static final double REARM_DISTANCE = 2.5;

    private boolean docked;
    private boolean leader;
    /** Sub-level of the partner, or null if it is placed in the world. */
    @Nullable
    private UUID partnerSub;
    @Nullable
    private BlockPos partnerPos;
    /** Undocked: wait to be moved away from this partner (same tracking) before attaching again. */
    private boolean waitSeparation;
    @Nullable
    private UUID lastSub;
    @Nullable
    private BlockPos lastPos;

    @Nullable
    private FixedConstraintHandle handle;
    /**
     * Relative orientation (partner in the frame of this block) set at the first docking and kept afterwards (leader).
     * Recomputing it each time the constraint is recreated (dimension change during a jump) froze the roll taken by the
     * daughter ship during the tick without a constraint: it came out tilted (seen in game by the team).
     */
    @Nullable
    private Quaterniond relative;

    public RiftConnectorBlockEntity(BlockPos pos, BlockState state) {
        this(RiftContent.RIFT_CONNECTOR_BE.get(), pos, state);
    }

    protected RiftConnectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean isDocked() {
        return docked;
    }

    /** Can dock now (free and not waiting to be moved away). */
    public boolean isFree() {
        return !docked;
    }

    public Direction facing() {
        return getBlockState().getValue(BlockStateProperties.FACING);
    }

    // --- Markers ---

    @Nullable
    public ServerSubLevel ownSub() {
        return level != null && Sable.HELPER.getContaining(level, worldPosition) instanceof ServerSubLevel s ? s : null;
    }

    /** Centre of the front face, in the frame of the block (plot or world). */
    public Vector3d localFace() {
        final Direction f = facing();
        return new Vector3d(worldPosition.getX() + 0.5 + f.getStepX() * 0.5,
                worldPosition.getY() + 0.5 + f.getStepY() * 0.5,
                worldPosition.getZ() + 0.5 + f.getStepZ() * 0.5);
    }

    /** Tip of the extended arm (middle of the gap between two docked connectors), in the frame of the block. */
    public Vector3d localTip() {
        final Direction f = facing();
        final double d = 0.5 + GAP / 2;
        return new Vector3d(worldPosition.getX() + 0.5 + f.getStepX() * d,
                worldPosition.getY() + 0.5 + f.getStepY() * d,
                worldPosition.getZ() + 0.5 + f.getStepZ() * d);
    }

    /** Tip of the extended arm in the world. */
    public Vector3d worldTip() {
        final SubLevel sub = level == null ? null : Sable.HELPER.getContaining(level, worldPosition);
        final Vector3d tip = localTip();
        return sub == null ? tip : sub.logicalPose().transformPosition(tip, new Vector3d());
    }

    /** Centre of the front face in the world. */
    public Vector3d worldFace() {
        final SubLevel sub = level == null ? null : Sable.HELPER.getContaining(level, worldPosition);
        final Vector3d face = localFace();
        return sub == null ? face : sub.logicalPose().transformPosition(face, new Vector3d());
    }

    /** Direction of the front face in the world. */
    public Vector3d worldNormal() {
        final Direction f = facing();
        final Vector3d n = new Vector3d(f.getStepX(), f.getStepY(), f.getStepZ());
        final SubLevel sub = level == null ? null : Sable.HELPER.getContaining(level, worldPosition);
        return sub == null ? n : sub.logicalPose().transformNormal(n, new Vector3d()).normalize();
    }

    // --- Docking ---

    /** Current partner, if it is loaded. */
    @Nullable
    public RiftConnectorBlockEntity partner() {
        if (!docked || partnerPos == null || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return find(serverLevel, partnerSub, partnerPos);
    }

    @Nullable
    private static RiftConnectorBlockEntity find(ServerLevel level, @Nullable UUID sub, BlockPos pos) {
        if (sub != null) {
            final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null || !(container.getSubLevel(sub) instanceof ServerSubLevel s) || s.isRemoved()) {
                return null;
            }
        }
        if (!level.isLoaded(pos)) {
            return null;
        }
        return level.getBlockEntity(pos) instanceof RiftConnectorBlockEntity be ? be : null;
    }

    /**
     * Docks this connector to {@code other}: both keep the other, this one creates the constraint. Returns false if
     * either is already docked or if they are on the same ship.
     */
    public boolean dockTo(RiftConnectorBlockEntity other) {
        if (docked || other.docked || other == this || !(level instanceof ServerLevel)) {
            return false;
        }
        final ServerSubLevel mine = ownSub();
        final ServerSubLevel theirs = other.ownSub();
        if (mine == null && theirs == null) {
            return false;
        }
        if (mine != null && theirs != null && mine.getUniqueId().equals(theirs.getUniqueId())) {
            return false;
        }
        link(other, theirs, true);
        other.link(this, mine, false);
        createConstraint();
        TheRift.LOGGER.info("Connecteurs amarres : {} ({}) <-> {} ({})", worldPosition,
                mine == null ? "monde" : mine.getUniqueId(), other.worldPosition,
                theirs == null ? "monde" : theirs.getUniqueId());
        onDockChanged();
        other.onDockChanged();
        playDockSounds(other);
        team.useless.therift.navigation.progress.NavigationMilestones.docked(this, mine, other, theirs);
        return true;
    }

    /** Both arms extend (10 ticks, like the rendering), then the lock clicks. */
    private void playDockSounds(RiftConnectorBlockEntity other) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        final net.minecraft.world.phys.Vec3 a = dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,
                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition));
        final net.minecraft.world.phys.Vec3 b = other.level == null ? a
                : dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(other.level,
                        net.minecraft.world.phys.Vec3.atCenterOf(other.worldPosition));
        for (net.minecraft.world.phys.Vec3 p : new net.minecraft.world.phys.Vec3[] {a, b}) {
            level.playSound(null, p.x, p.y, p.z, RiftSounds.CONNECTOR_EXTEND.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        final net.minecraft.world.phys.Vec3 mid = a.add(b).scale(0.5);
        final var server = serverLevel.getServer();
        server.tell(new net.minecraft.server.TickTask(server.getTickCount() + 10, () ->
                serverLevel.playSound(null, mid.x, mid.y, mid.z, RiftSounds.CONNECTOR_DOCK.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.2f, 1.0f)));
    }

    private void link(RiftConnectorBlockEntity other, @Nullable ServerSubLevel otherSub, boolean leader) {
        this.docked = true;
        this.leader = leader;
        this.partnerSub = otherSub == null ? null : otherSub.getUniqueId();
        this.partnerPos = other.worldPosition.immutable();
        this.waitSeparation = false;
        updateBlock();
    }

    /** Undocks this connector and its partner; both wait to be moved apart before attaching again. */
    public void undock() {
        final RiftConnectorBlockEntity other = partner();
        clearDock();
        if (other != null && other.docked) {
            other.clearDock();
        }
    }

    private void clearDock() {
        if (!docked) {
            return;
        }
        removeConstraint();
        relative = null;
        lastSub = partnerSub;
        lastPos = partnerPos;
        waitSeparation = lastPos != null;
        docked = false;
        leader = false;
        partnerSub = null;
        partnerPos = null;
        updateBlock();
        onDockChanged();
        if (level != null && !level.isClientSide) {
            final net.minecraft.world.phys.Vec3 p = dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,
                    net.minecraft.world.phys.Vec3.atCenterOf(worldPosition));
            // Arm retracting: the same piston, lower-pitched.
            level.playSound(null, p.x, p.y, p.z, RiftSounds.CONNECTOR_EXTEND.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.8f);
        }
    }

    /** Called when the docking state changes (the connector anchor uses it). */
    protected void onDockChanged() {
    }

    private void updateBlock() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            final BlockState state = getBlockState();
            // Block already removed (broken, ship assembled or disassembled): do not put it back in the world.
            if (level.getBlockState(worldPosition).is(state.getBlock())
                    && state.hasProperty(RiftConnectorBlock.DOCKED) && state.getValue(RiftConnectorBlock.DOCKED) != docked) {
                level.setBlock(worldPosition, state.setValue(RiftConnectorBlock.DOCKED, docked), 3);
            }
        }
    }

    private void removeConstraint() {
        if (handle != null) {
            if (handle.isValid()) {
                handle.remove();
            }
            handle = null;
        }
    }

    /** Creates (or recreates) the fixed constraint between the two arm tips, faces opposed. Leader only. */
    private boolean createConstraint() {
        if (!leader || !(level instanceof ServerLevel serverLevel) || partnerPos == null) {
            return false;
        }
        final RiftConnectorBlockEntity other = partner();
        if (other == null) {
            return false;
        }
        final ServerSubLevel mine = ownSub();
        final ServerSubLevel theirs = other.ownSub();
        if (mine == null && theirs == null) {
            return false;
        }
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
        if (container == null) {
            return false;
        }
        // Wanted relative orientation: today's, corrected so that the faces are exactly opposed.
        if (relative == null) {
            final Quaterniondc qa = mine == null ? new Quaterniond() : mine.logicalPose().orientation();
            final Quaterniondc qbNow = theirs == null ? new Quaterniond() : theirs.logicalPose().orientation();
            final Vector3d na = worldNormal();
            final Vector3d nb = other.worldNormal();
            final Quaterniond qb = new Quaterniond().rotationTo(nb, na.negate(new Vector3d())).mul(qbNow);
            relative = snapToGrid(qa.conjugate(new Quaterniond()).mul(qb));
            setChanged();
        }
        removeConstraint();
        try {
            handle = container.physicsSystem().getPipeline().addConstraint(mine, theirs,
                    new FixedConstraintConfiguration(localTip(), other.localTip(), relative));
            handle.setContactsEnabled(false);
            return true;
        } catch (RuntimeException e) {
            TheRift.LOGGER.warn("Liaison du connecteur {} impossible : {}", worldPosition, e.toString());
            handle = null;
            return false;
        }
    }

    /**
     * Rounds the relative orientation to the nearest quarter turn on each axis: the two ships have their blocks aligned
     * once docked. Without this, the mother's tilt at the moment of docking stayed frozen in the constraint (1.8
     * degrees of roll measured on the server).
     */
    private static Quaterniond snapToGrid(Quaterniond q) {
        final org.joml.Matrix3d m = q.get(new org.joml.Matrix3d());
        final org.joml.Matrix3d snapped = new org.joml.Matrix3d().zero();
        final boolean[] used = new boolean[3];
        for (int col = 0; col < 3; col++) {
            int best = -1;
            double bestAbs = 0;
            for (int row = 0; row < 3; row++) {
                final double v = Math.abs(m.get(col, row));
                if (!used[row] && v > bestAbs) {
                    bestAbs = v;
                    best = row;
                }
            }
            if (best < 0 || bestAbs < 0.7) {
                return q;
            }
            used[best] = true;
            snapped.set(col, best, Math.signum(m.get(col, best)));
        }
        if (snapped.determinant() < 0.5) {
            return q;
        }
        return new Quaterniond().setFromNormalized(snapped);
    }

    // --- Server tick ---

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (docked) {
            if (serverLevel.getGameTime() % 10 != 0 && (!leader || (handle != null && handle.isValid()))) {
                return;
            }
            // Partner gone (block broken, ship removed): detached. Not loaded: wait.
            if (partnerSub != null) {
                final ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
                final SubLevel s = container == null ? null : container.getSubLevel(partnerSub);
                if (s == null || !serverLevel.isLoaded(partnerPos)) {
                    return;
                }
            } else if (!serverLevel.isLoaded(partnerPos)) {
                return;
            }
            final RiftConnectorBlockEntity other = partner();
            if (other == null || !other.docked || !worldPosition.equals(other.partnerPos)) {
                clearDock();
                return;
            }
            if (leader && (handle == null || !handle.isValid())) {
                createConstraint();
            }
            return;
        }
        if (serverLevel.getGameTime() % 4 != 0) {
            return;
        }
        if (waitSeparation) {
            final RiftConnectorBlockEntity old = lastPos == null ? null : find(serverLevel, lastSub, lastPos);
            if (old == null || old.worldTip().distance(worldTip()) > REARM_DISTANCE) {
                waitSeparation = false;
                lastSub = null;
                lastPos = null;
                setChanged();
            }
            return;
        }
        final RiftConnectorBlockEntity other = facingPartner(serverLevel, false);
        if (other != null && canAutoDock(other)) {
            dockTo(other);
        }
    }

    /** The connector anchor refuses to dock to another anchor; a connector accepts everything. */
    protected boolean canAutoDock(RiftConnectorBlockEntity other) {
        return true;
    }

    /**
     * Free connector in front of the front face, one block away (in the world or in another ship), turned towards it.
     * We search around the expected point (one block of margin each way): piloting by hand is not precise.
     * @param manual docking requested by a right click: the partner may be waiting to be moved away
     */
    @Nullable
    private RiftConnectorBlockEntity facingPartner(ServerLevel serverLevel, boolean manual) {
        final ServerSubLevel mine = ownSub();
        final Vector3d tip = worldTip();
        final Vector3d normal = worldNormal();
        final Vector3d probe = new Vector3d(normal).mul(0.5 + GAP / 2).add(tip);
        RiftConnectorBlockEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        if (mine != null) {
            final BlockPos center = BlockPos.containing(probe.x, probe.y, probe.z);
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                if (serverLevel.isLoaded(p) && !Sable.HELPER.isInPlotGrid(serverLevel, p.getX() >> 4, p.getZ() >> 4)
                        && serverLevel.getBlockEntity(p) instanceof RiftConnectorBlockEntity be
                        && matches(be, tip, normal, manual)) {
                    final double d = be.worldTip().distance(tip);
                    if (d < bestDistance) {
                        best = be;
                        bestDistance = d;
                    }
                }
            }
        }
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
        if (container == null) {
            return best;
        }
        for (ServerSubLevel s : container.getAllSubLevels()) {
            if (s.isRemoved() || (mine != null && s.getUniqueId().equals(mine.getUniqueId()))) {
                continue;
            }
            final BoundingBox3dc b = s.boundingBox();
            if (probe.x < b.minX() - 2 || probe.x > b.maxX() + 2 || probe.y < b.minY() - 2 || probe.y > b.maxY() + 2
                    || probe.z < b.minZ() - 2 || probe.z > b.maxZ() + 2) {
                continue;
            }
            final Vector3d local = s.logicalPose().transformPositionInverse(probe, new Vector3d());
            final BlockPos center = BlockPos.containing(local.x, local.y, local.z);
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                if (serverLevel.isLoaded(p) && serverLevel.getBlockEntity(p) instanceof RiftConnectorBlockEntity be
                        && matches(be, tip, normal, manual)) {
                    final double d = be.worldTip().distance(tip);
                    if (d < bestDistance) {
                        best = be;
                        bestDistance = d;
                    }
                }
            }
        }
        return best;
    }

    private static boolean matches(RiftConnectorBlockEntity be, Vector3d tip, Vector3d normal, boolean manual) {
        return be.isFree() && (manual || !be.waitSeparation)
                && be.worldNormal().dot(normal) < -CAPTURE_COS
                && be.worldTip().distance(tip) < CAPTURE_DISTANCE;
    }

    /**
     * Right click on a free connector: it stops waiting to be moved away and docks at once if it has a partner facing
     * it.
     * @return true if docking took place
     */
    public boolean dockNow() {
        if (docked || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        waitSeparation = false;
        lastSub = null;
        lastPos = null;
        setChanged();
        final RiftConnectorBlockEntity other = facingPartner(serverLevel, true);
        if (other == null || !canAutoDock(other)) {
            return false;
        }
        other.waitSeparation = false;
        other.lastSub = null;
        other.lastPos = null;
        return dockTo(other);
    }

    // --- Sable ---

    @Override
    public Iterable<SubLevel> sable$getConnectionDependencies() {
        if (!docked || partnerSub == null || level == null) {
            return null;
        }
        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        final SubLevel other = container == null ? null : container.getSubLevel(partnerSub);
        return other == null ? null : List.of(other);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        removeConstraint();
    }

    // --- Saving ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (docked && partnerPos != null) {
            final CompoundTag dock = new CompoundTag();
            dock.put("pos", NbtUtils.writeBlockPos(partnerPos));
            if (partnerSub != null) {
                dock.putUUID("sub", partnerSub);
            }
            dock.putBoolean("leader", leader);
            if (relative != null) {
                dock.putDouble("rx", relative.x);
                dock.putDouble("ry", relative.y);
                dock.putDouble("rz", relative.z);
                dock.putDouble("rw", relative.w);
            }
            tag.put("dock", dock);
        }
        if (waitSeparation && lastPos != null) {
            final CompoundTag last = new CompoundTag();
            last.put("pos", NbtUtils.writeBlockPos(lastPos));
            if (lastSub != null) {
                last.putUUID("sub", lastSub);
            }
            tag.put("last", last);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        docked = false;
        partnerPos = null;
        partnerSub = null;
        if (tag.contains("dock")) {
            final CompoundTag dock = tag.getCompound("dock");
            partnerPos = NbtUtils.readBlockPos(dock, "pos").orElse(null);
            partnerSub = dock.hasUUID("sub") ? dock.getUUID("sub") : null;
            leader = dock.getBoolean("leader");
            relative = dock.contains("rw") ? new Quaterniond(dock.getDouble("rx"), dock.getDouble("ry"),
                    dock.getDouble("rz"), dock.getDouble("rw")) : null;
            docked = partnerPos != null;
        }
        waitSeparation = false;
        lastPos = null;
        lastSub = null;
        if (tag.contains("last")) {
            final CompoundTag last = tag.getCompound("last");
            lastPos = NbtUtils.readBlockPos(last, "pos").orElse(null);
            lastSub = last.hasUUID("sub") ? last.getUUID("sub") : null;
            waitSeparation = lastPos != null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        final CompoundTag tag = saveWithoutMetadata(registries);
        tag.putBoolean("docked", docked);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        docked = tag.getBoolean("docked");
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet,
                             HolderLookup.Provider registries) {
        super.onDataPacket(net, packet, registries);
        docked = packet.getTag().getBoolean("docked");
    }

    // --- Client: arm extending ---

    /** Time for the arm to extend or retract, in ticks. */
    public static final float ARM_TICKS = 10f;
    private float armExtension;
    private float armTime = -1;

    /** Client side, every frame: extension of the arm (0 retracted, 1 extended), which follows the docking state. */
    public float armExtension(float time) {
        final BlockState state = getBlockState();
        final boolean out = docked || (state.hasProperty(RiftConnectorBlock.DOCKED) && state.getValue(RiftConnectorBlock.DOCKED));
        final float target = out ? 1f : 0f;
        if (armTime < 0) {
            armExtension = target;
        } else if (time > armTime) {
            final float step = (time - armTime) / ARM_TICKS;
            armExtension = target > armExtension ? Math.min(target, armExtension + step)
                    : Math.max(target, armExtension - step);
        }
        armTime = time;
        return armExtension;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
