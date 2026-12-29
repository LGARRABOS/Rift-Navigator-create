package fr.luc.therift.navigation.content;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import fr.luc.therift.TheRift;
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
 * Connecteur de faille (demande de Luc, 7 decembre 2026) : amarrage sans redstone, coque contre coque. Deux connecteurs
 * (ou un connecteur et une ancre connecteur) dont les faces avant se touchent, tournees l'une vers l'autre, se lient
 * tout seuls par une liaison fixe de Sable entre les centres de leurs faces avant. Un saut place aussi le connecteur
 * du vaisseau contre l'ancre visee ({@link fr.luc.therift.navigation.jump.ConnectorDocking}) puis appelle {@link #dockTo}.
 *
 * <p>Les deux cotes gardent le partenaire (sous-niveau Sable, ou aucun pour un bloc du monde, et position du bloc
 * dans son repere). Le cote qui a lance l'amarrage (« meneur ») possede la liaison et la recree au besoin (chargement
 * du monde, changement de dimension : l'objet sous-niveau change). Apres un detachement, le connecteur attend d'etre
 * ecarte de son ancien partenaire avant de pouvoir se raccrocher. Le partenaire est declare a Sable comme dependance
 * de connexion : les vaisseaux amarres sautent ensemble.
 */
public class RiftConnectorBlockEntity extends BlockEntity implements BlockEntitySubLevelActor {

    /**
     * Espace entre les faces avant de deux connecteurs amarres, en blocs (Luc, 7 decembre 2026 : on garde l'effet du
     * connecteur qui s'allonge ; chaque bras sort d'un demi-bloc et ils se rejoignent au milieu de cet espace).
     */
    public static final double GAP = 1.0;
    /**
     * Distance maximale entre les deux bouts de bras (sortis) pour s'amarrer seul, en blocs. Large (Luc, 8 decembre
     * 2026 : trop precis en pilotant a la main) : la liaison ramene ensuite le vaisseau en place.
     */
    public static final double CAPTURE_DISTANCE = 1.5;
    /** Ecart d'angle maximal entre les deux faces (cosinus de 35 degres). */
    public static final double CAPTURE_COS = Math.cos(Math.toRadians(35));
    /** Distance a atteindre apres un detachement avant de pouvoir se raccrocher seul (clic droit : tout de suite). */
    public static final double REARM_DISTANCE = 2.5;

    private boolean docked;
    private boolean leader;
    /** Sous-niveau du partenaire, ou null s'il est pose dans le monde. */
    @Nullable
    private UUID partnerSub;
    @Nullable
    private BlockPos partnerPos;
    /** Detache : attendre d'etre ecarte de ce partenaire (meme reperage) avant de se raccrocher. */
    private boolean waitSeparation;
    @Nullable
    private UUID lastSub;
    @Nullable
    private BlockPos lastPos;

    @Nullable
    private FixedConstraintHandle handle;
    /**
     * Orientation relative (partenaire dans le repere de ce bloc) fixee au premier amarrage et gardee ensuite (meneur).
     * La recalculer a chaque recreation de la liaison (changement de dimension pendant un saut) figeait le roulis
     * pris par le vaisseau fille pendant le tick sans liaison : il ressortait penche (vu en jeu par Luc).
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

    /** Peut s'amarrer maintenant (libre et pas en attente d'ecartement). */
    public boolean isFree() {
        return !docked;
    }

    public Direction facing() {
        return getBlockState().getValue(BlockStateProperties.FACING);
    }

    // --- Reperes ---

    @Nullable
    public ServerSubLevel ownSub() {
        return level != null && Sable.HELPER.getContaining(level, worldPosition) instanceof ServerSubLevel s ? s : null;
    }

    /** Centre de la face avant, dans le repere du bloc (plot ou monde). */
    public Vector3d localFace() {
        final Direction f = facing();
        return new Vector3d(worldPosition.getX() + 0.5 + f.getStepX() * 0.5,
                worldPosition.getY() + 0.5 + f.getStepY() * 0.5,
                worldPosition.getZ() + 0.5 + f.getStepZ() * 0.5);
    }

    /** Bout du bras sorti (milieu de l'espace entre deux connecteurs amarres), dans le repere du bloc. */
    public Vector3d localTip() {
        final Direction f = facing();
        final double d = 0.5 + GAP / 2;
        return new Vector3d(worldPosition.getX() + 0.5 + f.getStepX() * d,
                worldPosition.getY() + 0.5 + f.getStepY() * d,
                worldPosition.getZ() + 0.5 + f.getStepZ() * d);
    }

    /** Bout du bras sorti dans le monde. */
    public Vector3d worldTip() {
        final SubLevel sub = level == null ? null : Sable.HELPER.getContaining(level, worldPosition);
        final Vector3d tip = localTip();
        return sub == null ? tip : sub.logicalPose().transformPosition(tip, new Vector3d());
    }

    /** Centre de la face avant dans le monde. */
    public Vector3d worldFace() {
        final SubLevel sub = level == null ? null : Sable.HELPER.getContaining(level, worldPosition);
        final Vector3d face = localFace();
        return sub == null ? face : sub.logicalPose().transformPosition(face, new Vector3d());
    }

    /** Direction de la face avant dans le monde. */
    public Vector3d worldNormal() {
        final Direction f = facing();
        final Vector3d n = new Vector3d(f.getStepX(), f.getStepY(), f.getStepZ());
        final SubLevel sub = level == null ? null : Sable.HELPER.getContaining(level, worldPosition);
        return sub == null ? n : sub.logicalPose().transformNormal(n, new Vector3d()).normalize();
    }

    // --- Amarrage ---

    /** Partenaire actuel, s'il est charge. */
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
     * Amarre ce connecteur a {@code other} : les deux gardent l'autre, celui-ci cree la liaison. Renvoie false si
     * l'un des deux est deja amarre ou s'ils sont sur le meme vaisseau.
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
        fr.luc.therift.navigation.progress.NavigationMilestones.docked(this, mine, other, theirs);
        return true;
    }

    /** Les deux bras sortent (10 ticks, comme le rendu), puis le verrou claque. */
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

    /** Detache ce connecteur et son partenaire ; les deux attendent d'etre ecartes avant de se raccrocher. */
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
            // Bras qui rentre : le meme verin, plus grave.
            level.playSound(null, p.x, p.y, p.z, RiftSounds.CONNECTOR_EXTEND.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.8f);
        }
    }

    /** Appele quand l'etat d'amarrage change (l'ancre connecteur s'en sert). */
    protected void onDockChanged() {
    }

    private void updateBlock() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            final BlockState state = getBlockState();
            // Bloc deja retire (casse, vaisseau assemble ou desassemble) : ne pas le remettre dans le monde.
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

    /** Cree (ou recree) la liaison fixe entre les deux bouts de bras, faces opposees. Meneur seulement. */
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
        // Orientation relative voulue : celle d'aujourd'hui, corrigee pour que les faces soient exactement opposees.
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
     * Arrondit l'orientation relative au quart de tour le plus proche sur chaque axe : les deux vaisseaux ont leurs
     * blocs alignes une fois amarres. Sans cela, l'inclinaison de la mere au moment de l'amarrage restait figee dans la
     * liaison (1,8 degre de roulis mesure au serveur).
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

    // --- Tick serveur ---

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (docked) {
            if (serverLevel.getGameTime() % 10 != 0 && (!leader || (handle != null && handle.isValid()))) {
                return;
            }
            // Partenaire disparu (bloc casse, vaisseau supprime) : detache. Non charge : on attend.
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

    /** L'ancre connecteur refuse les amarrages a une autre ancre ; un connecteur accepte tout. */
    protected boolean canAutoDock(RiftConnectorBlockEntity other) {
        return true;
    }

    /**
     * Connecteur libre devant la face avant, a un bloc (dans le monde ou dans un autre vaisseau), tourne vers celle-ci.
     * On cherche autour du point attendu (un bloc de marge dans chaque sens) : le pilotage a la main n'est pas precis.
     *
     * @param manual amarrage demande par un clic droit : le partenaire peut etre en attente d'ecartement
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
     * Clic droit sur un connecteur libre : il cesse d'attendre l'ecartement et s'amarre tout de suite s'il a un
     * partenaire en face.
     *
     * @return vrai si l'amarrage a eu lieu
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

    // --- Sauvegarde ---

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

    // --- Client : bras qui s'allonge ---

    /** Duree de sortie ou de rentree du bras, en ticks. */
    public static final float ARM_TICKS = 10f;
    private float armExtension;
    private float armTime = -1;

    /** Cote client, a chaque image : sortie du bras (0 rentre, 1 sorti), qui suit l'etat d'amarrage. */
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
