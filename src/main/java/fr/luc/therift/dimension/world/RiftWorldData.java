package fr.luc.therift.dimension.world;

import fr.luc.therift.TheRift;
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
 * Donnees de la dimension The Rift ({@code therift_world}, dans le dossier de la dimension) : positions des reperes de
 * l'ile de crash ({@code therift:landing_center}, {@code therift:village_spawn}, {@code therift:condenser}), notees
 * quand leur tronçon est genere. Les fils de generation deposent les reperes dans une file, videe au tick du serveur.
 */
public final class RiftWorldData extends SavedData {
    private static final String FILE = "therift_world";
    private static final ConcurrentLinkedQueue<Map.Entry<String, BlockPos>> PENDING = new ConcurrentLinkedQueue<>();

    private final Map<String, BlockPos> markers = new HashMap<>();
    private final Map<Long, UUID> whales = new HashMap<>();

    public static RiftWorldData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(RiftWorldData::new, RiftWorldData::load, null), FILE);
    }

    /** Appelable depuis un fil de generation. */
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

    /** Note les reperes en attente (fil du serveur). */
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

    /** Baleine de chaque zone, dechargee ou non (voir SkyWhale) ; appeler {@code setDirty} apres un changement. */
    public Map<Long, UUID> whales() {
        return whales;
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
        return tag;
    }
}
