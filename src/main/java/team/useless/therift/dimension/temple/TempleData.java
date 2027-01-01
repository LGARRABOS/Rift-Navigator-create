package team.useless.therift.dimension.temple;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** State of the hidden temple: what happened and when (game time), blocks placed by players. */
final class TempleData extends SavedData {
    private static final String FILE = "therift_temple";
    /** Version of the temple: the second (evening of 27 December 2026) is sixteen blocks higher, with other rooms. */
    private static final int LAYOUT = 2;

    /** Event to game time; the fires and the doors follow from it. */
    final Map<String, Long> events = new HashMap<>();
    final LongSet placed = new LongOpenHashSet();
    /** The temple exists in this world (an island generated before it does not have it). */
    boolean built;
    /** The heart has been taken once. */
    boolean taken;
    /** Time when the base carries a heart again. */
    long regrows;
    /** Players who have entered since the last renewal, and the last time one of them was inside. */
    final Set<UUID> visitors = new HashSet<>();
    long visited;
    /** Chests to refill the next time their chunk is there ({@link TempleRenewal}). */
    final LongSet refill = new LongOpenHashSet();

    static TempleData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(TempleData::new, TempleData::load, null), FILE);
    }

    /**
     * Rehearsal of the summit ({@code /rift scene summit}, summit still cold): time when it catches fire, never saved; -1 otherwise.
     */
    long rehearsal = -1;

    /** When the event happened, for the decor only: a rehearsal counts; {@code null} if it has not happened. */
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
        tag.getList("visitors", Tag.TAG_INT_ARRAY).forEach(id -> data.visitors.add(NbtUtils.loadUUID(id)));
        data.visited = tag.getLong("visited");
        for (long p : tag.getLongArray("refill")) {
            data.refill.add(p);
        }
        if (tag.getInt("layout") < LAYOUT) {
            // first version of the temple: the new one is not placed yet, and its trials start again if the forge is
            // cold
            data.built = false;
            data.placed.clear();
            if (data.has("forge")) {
                data.events.put("retour", 0L);
            } else {
                data.events.clear();
                data.taken = false;
            }
        }
        // before the renewals, the village forge had no event of its own
        if (data.has(Temple.FORGE)) {
            data.events.putIfAbsent(Temple.VILLAGE, data.events.get(Temple.FORGE));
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
        final ListTag ids = new ListTag();
        visitors.forEach(id -> ids.add(NbtUtils.createUUID(id)));
        tag.put("visitors", ids);
        tag.putLong("visited", visited);
        tag.putLongArray("refill", refill.toLongArray());
        return tag;
    }
}
