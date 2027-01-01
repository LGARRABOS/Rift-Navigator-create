package team.useless.therift.dimension.invasion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the world remembers of the invasions: the last one, the captured quarters and the blocks to give back to them.
 */
final class InvasionData extends SavedData {
    private static final String FILE = "therift_invasions";

    /** A captured quarter. */
    static final class Hold {
        final Attacker attacker;
        final BlockPos graft;
        /** Original blocks, from the first taken to the last. */
        final LinkedHashMap<BlockPos, BlockState> originals = new LinkedHashMap<>();
        /** The graft is torn out: the blocks come back. */
        boolean freed;
        /** Health of the graft, from 1 to 0. */
        float life = 1;

        Hold(Attacker attacker, BlockPos graft) {
            this.attacker = attacker;
            this.graft = graft;
        }
    }

    final Map<String, Hold> held = new HashMap<>();
    /** Game time of the last attack, 0 before the first; attacks already carried out. */
    long last;
    int count;
    /** Graft of an attack in progress: to be removed if the server stopped before the end. */
    @Nullable
    BlockPos planted;

    static InvasionData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(InvasionData::new, InvasionData::load, null), FILE);
    }

    private static InvasionData load(CompoundTag tag, HolderLookup.Provider registries) {
        final InvasionData data = new InvasionData();
        data.last = tag.getLong("last");
        data.count = tag.getInt("count");
        data.planted = tag.contains("planted") ? BlockPos.of(tag.getLong("planted")) : null;
        final CompoundTag held = tag.getCompound("held");
        for (String id : held.getAllKeys()) {
            final CompoundTag one = held.getCompound(id);
            final Hold hold = new Hold(Attacker.valueOf(one.getString("attacker")), BlockPos.of(one.getLong("graft")));
            hold.freed = one.getBoolean("freed");
            hold.life = one.contains("life") ? one.getFloat("life") : 1;
            final ListTag palette = one.getList("palette", Tag.TAG_COMPOUND);
            final long[] places = one.getLongArray("places");
            final int[] states = one.getIntArray("states");
            for (int i = 0; i < places.length && i < states.length; i++) {
                hold.originals.put(BlockPos.of(places[i]), NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), palette.getCompound(states[i])));
            }
            data.held.put(id, hold);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("last", last);
        tag.putInt("count", count);
        if (planted != null) {
            tag.putLong("planted", planted.asLong());
        }
        final CompoundTag out = new CompoundTag();
        held.forEach((id, hold) -> {
            final CompoundTag one = new CompoundTag();
            one.putString("attacker", hold.attacker.name());
            one.putLong("graft", hold.graft.asLong());
            one.putBoolean("freed", hold.freed);
            one.putFloat("life", hold.life);
            final List<BlockState> palette = new ArrayList<>();
            final Map<BlockState, Integer> index = new HashMap<>();
            final long[] places = new long[hold.originals.size()];
            final int[] states = new int[places.length];
            int i = 0;
            for (Map.Entry<BlockPos, BlockState> e : hold.originals.entrySet()) {
                places[i] = e.getKey().asLong();
                states[i++] = index.computeIfAbsent(e.getValue(), state -> {
                    palette.add(state);
                    return palette.size() - 1;
                });
            }
            final ListTag names = new ListTag();
            palette.forEach(state -> names.add(NbtUtils.writeBlockState(state)));
            one.put("palette", names);
            one.putLongArray("places", places);
            one.putIntArray("states", states);
            out.put(id, one);
        });
        tag.put("held", out);
        return tag;
    }
}
