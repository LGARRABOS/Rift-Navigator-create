package fr.luc.riftnavigator.content;

import fr.luc.riftnavigator.anchor.AnchorRules;
import net.minecraft.world.phys.Vec3;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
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
public class DimensionalAnchorBlockEntity extends BlockEntity implements AnchorHolder {

    @Nullable
    private UUID anchorId;

    public DimensionalAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.ANCHOR_BE.get(), pos, state);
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
        return getBlockState().getBlock() instanceof DimensionalAnchorBlock anchor ? anchor.tier : 1;
    }

    /**
     * Une ancre chargee sans fiche (posee par commande, ou registre perdu) est reinscrite, sans proprietaire.
     * On ne le fait pas pour une ancre embarquee sur un vaisseau (reservee a l'ancre de vaisseau-mere).
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // Une ancre T1/T2 embarquee (vaisseau assemble autour d'elle) reste inactive.
        if (tier() != 3 && Sable.HELPER.isInPlotGrid(this)) {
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

    /**
     * Ancre de vaisseau-mere (tier 3), cote serveur, deux fois par seconde : recopie dans la fiche la position du
     * bloc dans le monde, le haut du vaisseau et son identifiant Sable. Le portail d'arrivee est calcule a partir de
     * la fiche au moment de la sortie du sous-espace : il suit donc le vaisseau-mere. Sans mise a jour (vaisseau
     * decharge ou desassemble), l'ancre devient indisponible apres {@link AnchorRules#MOTHERSHIP_STALE_TICKS}.
     */
    public void mothershipTick() {
        if (level instanceof ServerLevel serverLevel && serverLevel.getGameTime() % 10 == 0) {
            fr.luc.riftnavigator.anchor.MobileAnchors.track(serverLevel, worldPosition, record());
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
