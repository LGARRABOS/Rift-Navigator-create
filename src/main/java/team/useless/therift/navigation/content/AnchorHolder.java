package team.useless.therift.navigation.content;

import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Block entity that carries an anchor: T1/T2 anchors, mothership anchor ({@link DimensionalAnchorBlockEntity}) and
 * connector anchor ({@link ConnectorAnchorBlockEntity}, a rift connector). It keeps only the identifier; the full
 * record is in {@link AnchorRegistry}.
 */
public interface AnchorHolder {

    @Nullable
    UUID getAnchorId();

    void setAnchorId(@Nullable UUID anchorId);

    /** 1, 2, 3 (mothership) or 4 (connector). */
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
