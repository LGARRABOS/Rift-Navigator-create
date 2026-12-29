package fr.luc.therift.dimension.temple;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Etat du temple cache : ce qui s'est passe et quand (heure du jeu), blocs poses par les joueurs. */
final class TempleData extends SavedData {
    private static final String FILE = "therift_temple";
    /** Version du temple : la deuxieme (27 decembre 2026 au soir) est seize blocs plus haut, avec d'autres salles. */
    private static final int LAYOUT = 2;

    /** Evenement vers heure du jeu ; les feux et les portes en decoulent. */
    final Map<String, Long> events = new HashMap<>();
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

    /** Repetition du sommet ({@code /rift scene summit}, sommet encore froid) : heure ou il prend feu, jamais sauvegardee ; -1 sinon. */
    long rehearsal = -1;

    /** Quand l'evenement est arrive, pour le decor seulement : une repetition compte ; {@code null} s'il n'est pas arrive. */
    Long time(String event) {
        final Long since = events.get(event);
        return since == null && rehearsal >= 0 && event.equals(Temple.SUMMIT) ? Long.valueOf(rehearsal) : since;
    }

    boolean has(String event) {
        return events.containsKey(event);
    }

    private static TempleData load(CompoundTag tag, HolderLookup.Provider registries) {
        final TempleData data = new TempleData();
        final CompoundTag events = tag.getCompound("events");
        events.getAllKeys().forEach(k -> data.events.put(k, events.getLong(k)));
        for (long p : tag.getLongArray("placed")) {
            data.placed.add(p);
        }
        data.built = tag.getBoolean("built");
        data.taken = tag.getBoolean("taken");
        data.regrows = tag.getLong("regrows");
        if (tag.getInt("layout") < LAYOUT) {
            // premiere version du temple : le nouveau n'est pas encore pose, et ses epreuves recommencent si la forge est froide
            data.built = false;
            data.placed.clear();
            if (data.has("forge")) {
                data.events.put("retour", 0L);
            } else {
                data.events.clear();
                data.taken = false;
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        final CompoundTag times = new CompoundTag();
        events.forEach(times::putLong);
        tag.put("events", times);
        tag.putInt("layout", LAYOUT);
        tag.putLongArray("placed", placed.toLongArray());
        tag.putBoolean("built", built);
        tag.putBoolean("taken", taken);
        tag.putLong("regrows", regrows);
        return tag;
    }
}
