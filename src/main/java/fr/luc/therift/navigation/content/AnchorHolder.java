package fr.luc.therift.navigation.content;

import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Entite de bloc qui porte une ancre : ancres T1/T2, ancre de vaisseau-mere ({@link DimensionalAnchorBlockEntity}) et
 * ancre connecteur ({@link ConnectorAnchorBlockEntity}, un connecteur de faille). Elle ne garde
 * que l'identifiant ; la fiche complete est dans {@link AnchorRegistry}.
 */
public interface AnchorHolder {

    @Nullable
    UUID getAnchorId();

    void setAnchorId(@Nullable UUID anchorId);

    /** 1, 2, 3 (vaisseau-mere) ou 4 (connecteur). */
    int tier();

    default BlockEntity self() {
        return (BlockEntity) this;
    }

    @Nullable
    default AnchorRecord record() {
        if (!(self().getLevel() instanceof ServerLevel serverLevel)) {
            return null;
        }
        return AnchorRegistry.get(serverLevel.getServer()).get(getAnchorId());
    }
}
