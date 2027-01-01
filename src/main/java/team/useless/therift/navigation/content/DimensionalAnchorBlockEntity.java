package team.useless.therift.navigation.content;

import team.useless.therift.navigation.anchor.AnchorRules;
import net.minecraft.world.phys.Vec3;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.Sable;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.UUID;

/** Block entity of an anchor: keeps only the identifier, the full record is in {@link AnchorRegistry}. */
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
     * An anchor loaded without a record (placed by command, or registry lost) is registered again, without an owner.
     * This is not done for an anchor aboard a ship (reserved for the mothership anchor).
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // A T1/T2 anchor aboard (ship assembled around it) stays inactive.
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
        TheRift.LOGGER.info("Ancre {} reinscrite au registre ({})", record.code, worldPosition);
    }

    /**
     * Mothership anchor (tier 3), on the server, twice a second: copies into the record the position of the block in
     * the world, the top of the ship and its Sable identifier. The arrival portal is computed from the record at the
     * moment of the jump: so it follows the mothership. Without an update (ship unloaded or disassembled), the anchor
     * becomes unavailable after {@link AnchorRules#MOTHERSHIP_STALE_TICKS}.
     */
    public void mothershipTick() {
        if (level instanceof ServerLevel serverLevel && serverLevel.getGameTime() % 10 == 0) {
            team.useless.therift.navigation.anchor.MobileAnchors.track(serverLevel, worldPosition, record());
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
