package fr.luc.therift.dimension.town;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Table de la ville : ce qui est deja rebati, pour la ville en relief dessinee par le client. */
public final class TownDeskEntity extends BlockEntity {
    private Map<String, Integer> levels = new TreeMap<>();

    public TownDeskEntity(BlockPos pos, BlockState state) {
        super(TownContent.DESK_ENTITY.get(), pos, state);
    }

    /** Niveau bati de chaque quartier et du dirigeable ; absent : en ruine. */
    public Map<String, Integer> levels() {
        return levels;
    }

    void show(TownData data) {
        final Map<String, Integer> now = new TreeMap<>();
        data.sites.forEach((id, site) -> {
            if (site.shown > 0) {
                now.put(id, site.shown);
            }
        });
        if (!now.equals(levels)) {
            levels = now;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        final CompoundTag all = new CompoundTag();
        levels.forEach(all::putInt);
        tag.put("levels", all);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        final CompoundTag all = tag.getCompound("levels");
        final Map<String, Integer> now = new TreeMap<>();
        all.getAllKeys().forEach(id -> now.put(id, all.getInt(id)));
        levels = now;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
