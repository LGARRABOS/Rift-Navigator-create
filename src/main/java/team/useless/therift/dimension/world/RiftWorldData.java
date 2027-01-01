package team.useless.therift.dimension.world;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Data of The Rift dimension ({@code therift_world}, in the dimension folder): positions of the markers of the crash
 * island ({@code therift:landing_center}, {@code therift:village_spawn}, {@code therift:condenser}), recorded when
 * their chunk is generated. The generation threads put the markers in a queue, emptied at the server tick.
 */
public final class RiftWorldData extends SavedData {
    private static final String FILE = "therift_world";
    private static final ConcurrentLinkedQueue<Map.Entry<String, BlockPos>> PENDING = new ConcurrentLinkedQueue<>();

    private final Map<String, BlockPos> markers = new HashMap<>();
    private final Map<Long, UUID> whales = new HashMap<>();
    /** Time of the last sign of life of a zone's whale; not saved. */
    private final Map<Long, Long> whalesSeen = new HashMap<>();
    /** Shift of the pulse cycle ({@code RiftPulse}), moved forward when players sleep during the dark phase. */
    public long pulseOffset;
    /** Rift storm ({@link RiftWeather}): start and end times (game time), 0 without a storm. */
    public long stormStart, stormEnd;
    /** Time of presence before the next storm, in ticks; 0: not drawn yet. */
    public long stormIn;

    public static RiftWorldData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(RiftWorldData::new, RiftWorldData::load, null), FILE);
    }

    /** Can be called from a generation thread. */
    static void markLater(String id, BlockPos pos) {
        PENDING.add(Map.entry(id, pos));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        final ServerLevel rift = event.getServer().getLevel(RiftWorld.LEVEL);
        if (rift == null) {
            PENDING.clear();
            return;
        }
        flush(rift);
    }

    /** Records the pending markers (server thread). */
    public static void flush(ServerLevel rift) {
        if (PENDING.isEmpty()) {
            return;
        }
        final RiftWorldData data = get(rift);
        Map.Entry<String, BlockPos> entry;
        while ((entry = PENDING.poll()) != null) {
            data.markers.put(entry.getKey(), entry.getValue());
            TheRift.LOGGER.info("Repere de l'ile de crash {} en {}", entry.getKey(), entry.getValue().toShortString());
        }
        data.setDirty();
    }

    public Optional<BlockPos> marker(String id) {
        return Optional.ofNullable(markers.get(id));
    }

    /**
     * True if a whale already holds this zone. Without news of it for {@code patience} ticks (unloaded far away, or gone),
     * the zone is freed.
     */
    public boolean whaleIn(long zone, long now, int patience) {
        if (!whales.containsKey(zone)) {
            return false;
        }
        final long seen = whalesSeen.computeIfAbsent(zone, z -> now);
        if (now - seen < patience) {
            return true;
        }
        whales.remove(zone);
        whalesSeen.remove(zone);
        setDirty();
        return false;
    }

    /** Sign of life of a whale; false if another has taken its zone in the meantime. */
    public boolean whaleSeen(long zone, UUID id, long now) {
        final UUID holder = whales.putIfAbsent(zone, id);
        if (holder == null) {
            setDirty();
        } else if (!holder.equals(id)) {
            return false;
        }
        whalesSeen.put(zone, now);
        return true;
    }

    public void whaleGone(long zone, UUID id) {
        if (whales.remove(zone, id)) {
            whalesSeen.remove(zone);
            setDirty();
        }
    }

    private static RiftWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        final RiftWorldData data = new RiftWorldData();
        final CompoundTag list = tag.getCompound("markers");
        for (String key : list.getAllKeys()) {
            NbtUtils.readBlockPos(list, key).ifPresent(pos -> data.markers.put(key, pos));
        }
        final CompoundTag whales = tag.getCompound("whales");
        for (String key : whales.getAllKeys()) {
            data.whales.put(Long.parseLong(key), whales.getUUID(key));
        }
        data.pulseOffset = tag.getLong("pulseOffset");
        data.stormStart = tag.getLong("stormStart");
        data.stormEnd = tag.getLong("stormEnd");
        data.stormIn = tag.getLong("stormIn");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        final CompoundTag list = new CompoundTag();
        markers.forEach((key, pos) -> list.put(key, NbtUtils.writeBlockPos(pos)));
        tag.put("markers", list);
        final CompoundTag zones = new CompoundTag();
        whales.forEach((key, id) -> zones.putUUID(Long.toString(key), id));
        tag.put("whales", zones);
        tag.putLong("pulseOffset", pulseOffset);
        tag.putLong("stormStart", stormStart);
        tag.putLong("stormEnd", stormEnd);
        tag.putLong("stormIn", stormIn);
        return tag;
    }
}
