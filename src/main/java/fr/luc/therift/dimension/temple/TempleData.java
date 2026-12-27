package fr.luc.therift.dimension.temple;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Etat du temple cache : ce qui s'est passe et quand (heure du jeu), orientation des conduits, blocs poses par les joueurs. */
final class TempleData extends SavedData {
    private static final String FILE = "therift_temple";

    /** Evenement vers heure du jeu ; les feux et les portes en decoulent. */
    final Map<String, Long> events = new HashMap<>();
    final Map<String, int[]> arms = new HashMap<>();
    final LongSet placed = new LongOpenHashSet();
    /** Le temple existe dans ce monde (une ile generee avant lui ne l'a pas). */
    boolean built;
    /** Le coeur a ete pris une fois. */
    boolean taken;
    /** Heure ou le socle porte de nouveau un coeur. */
    long regrows;

    static TempleData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(TempleData::new, TempleData::load, null), FILE);
    }

    boolean has(String event) {
        return events.containsKey(event);
    }

    private static TempleData load(CompoundTag tag, HolderLookup.Provider registries) {
        final TempleData data = new TempleData();
        final CompoundTag events = tag.getCompound("events"), arms = tag.getCompound("arms");
        events.getAllKeys().forEach(k -> data.events.put(k, events.getLong(k)));
        arms.getAllKeys().forEach(k -> data.arms.put(k, arms.getIntArray(k)));
        for (long p : tag.getLongArray("placed")) {
            data.placed.add(p);
        }
        data.built = tag.getBoolean("built");
        data.taken = tag.getBoolean("taken");
        data.regrows = tag.getLong("regrows");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        final CompoundTag times = new CompoundTag(), turns = new CompoundTag();
        events.forEach(times::putLong);
        arms.forEach((k, v) -> turns.putIntArray(k, v.clone()));
        tag.put("events", times);
        tag.put("arms", turns);
        tag.putLongArray("placed", placed.toLongArray());
        tag.putBoolean("built", built);
        tag.putBoolean("taken", taken);
        tag.putLong("regrows", regrows);
        return tag;
    }
}
