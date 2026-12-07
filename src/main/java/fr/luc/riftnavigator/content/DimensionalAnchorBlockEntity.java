package fr.luc.riftnavigator.content;

import dev.ryanhcode.sable.Sable;
import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.anchor.AnchorRecord;
import fr.luc.riftnavigator.anchor.AnchorRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.UUID;

/** Entite de bloc d'une ancre : ne garde que l'identifiant, la fiche complete est dans {@link AnchorRegistry}. */
public class DimensionalAnchorBlockEntity extends BlockEntity {

    @Nullable
    private UUID anchorId;

    public DimensionalAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.ANCHOR_BE.get(), pos, state);
    }

    @Nullable
    public UUID getAnchorId() {
        return anchorId;
    }

    void setAnchorId(@Nullable UUID anchorId) {
        this.anchorId = anchorId;
        setChanged();
    }

    public int tier() {
        return getBlockState().getBlock() instanceof DimensionalAnchorBlock anchor ? anchor.tier : 1;
    }

    @Nullable
    public AnchorRecord record() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return AnchorRegistry.get(serverLevel.getServer()).get(anchorId);
    }

    /**
     * Une ancre chargee sans fiche (posee par commande, ou registre perdu) est reinscrite, sans proprietaire.
     * On ne le fait pas pour une ancre embarquee sur un vaisseau (reservee a l'ancre de vaisseau-mere).
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel) || Sable.HELPER.isInPlotGrid(this)) {
            return;
        }
        final AnchorRegistry registry = AnchorRegistry.get(serverLevel.getServer());
        if (anchorId != null && registry.get(anchorId) != null) {
            return;
        }
        final AnchorRecord record = registry.create(anchorId, tier(), serverLevel.dimension(), worldPosition,
                null, "", null, serverLevel.random);
        anchorId = record.id;
        setChanged();
        RiftNavigator.LOGGER.info("Ancre {} reinscrite au registre ({})", record.code, worldPosition);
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
