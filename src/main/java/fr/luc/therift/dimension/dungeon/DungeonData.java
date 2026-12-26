package fr.luc.therift.dimension.dungeon;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Avancement de chaque donjon ({@code therift_dungeons}, dans le dossier de The Rift), par tronçon central. */
public final class DungeonData extends SavedData {
    public static final class State {
        /** Sources rallumees, un bit par quartier ({@link DungeonHeart#QUARTERS}). */
        public int sources;
        /** Salles d'apprentissage reussies, un bit par quartier ({@link DungeonLessons}). */
        public int lessons;
        /** Quarts de tour en trop de chaque morceau de conduit ; null : pas encore tires. */
        public int[] turns;
        public boolean open, defeated;
        /** Gisant des cryptes ouvert sur l'escalier de l'atelier oublie ({@link DungeonTomb}). */
        public boolean tomb;
        /** Match retour contre le gardien gagne : les filons de la mine se laissent miner ({@link CryptArena#conquered}). */
        public boolean rematch;
    }

    private final Map<Long, State> dungeons = new HashMap<>();

    public static DungeonData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(DungeonData::new, DungeonData::load, null), "therift_dungeons");
    }

    public State of(DungeonSite site) {
        return dungeons.computeIfAbsent(site.chunk().toLong(), k -> new State());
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
            tag.put(Long.toString(key), one);
        });
        return tag;
    }
}
