package team.useless.therift.navigation.content;

import dev.ryanhcode.sable.Sable;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.anchor.MobileAnchors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Connector anchor: a rift connector (automatic docking, fixed Sable constraint) that is also an anchor. It does not
 * dock to another connector anchor. On a mothership, it follows the ship ({@link MobileAnchors}).
 */
public class ConnectorAnchorBlockEntity extends RiftConnectorBlockEntity implements AnchorHolder {

    @Nullable
    private UUID anchorId;
    private boolean registered;

    public ConnectorAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.CONNECTOR_ANCHOR_BE.get(), pos, state);
    }

    @Override
    @Nullable
    public UUID getAnchorId() {
        return anchorId;
    }

    @Override
    public void setAnchorId(@Nullable UUID anchorId) {
        this.anchorId = anchorId;
        setChanged();
    }

    @Override
    public int tier() {
        return 4;
    }

    /** Is a ship docked to this anchor? */
    public boolean isOccupied() {
        return isDocked();
    }

    @Override
    protected boolean canAutoDock(RiftConnectorBlockEntity other) {
        return !(other instanceof ConnectorAnchorBlockEntity);
    }

    /**
     * Anchor loaded without a record (placed by command or by a schematic, registry lost): registered again without an
     * owner.
     */
    private void ensureRegistered(ServerLevel serverLevel) {
        registered = true;
        final AnchorRegistry registry = AnchorRegistry.get(serverLevel.getServer());
        if (anchorId != null && registry.get(anchorId) != null) {
            return;
        }
        final AnchorRecord record = registry.create(anchorId, 4, serverLevel.dimension(), worldPosition,
                null, "", null, serverLevel.random);
        record.blockPos = worldPosition.immutable();
        record.mobile = Sable.HELPER.isInPlotGrid(this);
        anchorId = record.id;
        setChanged();
        TheRift.LOGGER.info("Ancre connecteur {} reinscrite au registre ({})", record.code, worldPosition);
    }

    @Override
    public void serverTick() {
        super.serverTick();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!registered) {
            ensureRegistered(serverLevel);
        }
        if (serverLevel.getGameTime() % 10 == 0 && Sable.HELPER.isInPlotGrid(this)) {
            final AnchorRecord record = record();
            if (record != null && !record.mobile) {
                record.mobile = true;
            }
            MobileAnchors.track(serverLevel, worldPosition, record);
        } else if (serverLevel.getGameTime() % 10 == 0) {
            MobileAnchors.landed(serverLevel, worldPosition, record());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (anchorId != null) {
            tag.putUUID("anchor", anchorId);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        anchorId = tag.hasUUID("anchor") ? tag.getUUID("anchor") : null;
    }
}
