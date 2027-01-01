package team.useless.therift.dimension.dungeon;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Progress of each dungeon ({@code therift_dungeons}, in The Rift's folder), by central chunk. */
public final class DungeonData extends SavedData {
    public static final class State {
        /** Sources relit, one bit per quarter ({@link DungeonHeart#QUARTERS}). */
        public int sources;
        /** Lesson rooms passed, one bit per quarter ({@link DungeonLessons}). */
        public int lessons;
        /** Extra quarter turns of each piece of conduit; null: not drawn yet. */
        public int[] turns;
        public boolean open, defeated;
        /** Effigy of the crypts open onto the staircase of the forgotten workshop ({@link DungeonTomb}). */
        public boolean tomb;
        /** Rematch against the guardian won: the mine's veins can be mined ({@link CryptArena#conquered}). */
        public boolean rematch;
        public Renewal renewal = new Renewal();
    }

    private final Map<Long, State> dungeons = new HashMap<>();

    public static DungeonData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(DungeonData::new, DungeonData::load, null), "therift_dungeons");
    }

    public State of(DungeonSite site) {
        return dungeons.computeIfAbsent(site.chunk().toLong(), k -> new State());
    }

    /** Central chunks of the dungeons that have some progress. */
    public java.util.List<net.minecraft.world.level.ChunkPos> known() {
        return dungeons.keySet().stream().map(net.minecraft.world.level.ChunkPos::new).toList();
    }

    private static DungeonData load(CompoundTag tag, HolderLookup.Provider registries) {
        final DungeonData data = new DungeonData();
        for (String key : tag.getAllKeys()) {
            final CompoundTag one = tag.getCompound(key);
            final State state = new State();
            state.sources = one.getInt("sources");
            state.lessons = one.getInt("lessons");
            state.turns = one.getIntArray("turns").length == 100 ? one.getIntArray("turns").clone() : null;
            state.open = one.getBoolean("open");
            state.defeated = one.getBoolean("defeated");
            state.tomb = one.getBoolean("tomb");
            state.rematch = one.getBoolean("rematch");
            state.renewal = Renewal.load(one.getCompound("renewal"));
            data.dungeons.put(Long.parseLong(key), state);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        dungeons.forEach((key, state) -> {
            final CompoundTag one = new CompoundTag();
            one.putInt("sources", state.sources);
            one.putInt("lessons", state.lessons);
            if (state.turns != null) {
                one.putIntArray("turns", state.turns.clone());
            }
            one.putBoolean("open", state.open);
            one.putBoolean("defeated", state.defeated);
            one.putBoolean("tomb", state.tomb);
            one.putBoolean("rematch", state.rematch);
            one.put("renewal", state.renewal.save());
            tag.put(Long.toString(key), one);
        });
        return tag;
    }
}
