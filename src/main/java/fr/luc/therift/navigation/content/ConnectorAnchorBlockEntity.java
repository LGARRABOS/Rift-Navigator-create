package fr.luc.therift.navigation.content;

import dev.ryanhcode.sable.Sable;
import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.anchor.MobileAnchors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Ancre connecteur : un connecteur de faille (amarrage automatique, liaison fixe de Sable) qui est aussi une ancre.
 * Elle ne s'amarre pas a une autre ancre connecteur. Sur un vaisseau-mere, elle suit le vaisseau
 * ({@link MobileAnchors}).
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

    /** Un vaisseau est-il amarre a cette ancre ? */
    public boolean isOccupied() {
        return isDocked();
    }

    @Override
    protected boolean canAutoDock(RiftConnectorBlockEntity other) {
        return !(other instanceof ConnectorAnchorBlockEntity);
    }

    /** Ancre chargee sans fiche (posee par commande ou par un schematic, registre perdu) : reinscrite sans proprietaire. */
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
