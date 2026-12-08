package fr.luc.riftnavigator.anchor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Registre global des ancres dimensionnelles, sauvegarde avec le monde (dans les donnees de l'Overworld).
 * Seul le serveur le consulte ; les clients recoivent des vues calculees.
 */
public final class AnchorRegistry extends SavedData {

    private static final String FILE = "riftnavigator_anchors";
    private static final String CODE_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    private final Map<UUID, AnchorRecord> anchors = new LinkedHashMap<>();
    private final Map<String, UUID> byCode = new HashMap<>();

    public static AnchorRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(AnchorRegistry::new, AnchorRegistry::load, null), FILE);
    }

    private static AnchorRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        final AnchorRegistry registry = new AnchorRegistry();
        for (Tag t : tag.getList("anchors", Tag.TAG_COMPOUND)) {
            final AnchorRecord record = AnchorRecord.load((CompoundTag) t);
            if (record != null) {
                registry.put(record);
            }
        }
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        final ListTag list = new ListTag();
        for (AnchorRecord record : anchors.values()) {
            list.add(record.save());
        }
        tag.put("anchors", list);
        return tag;
    }

    private void put(AnchorRecord record) {
        anchors.put(record.id, record);
        byCode.put(record.code, record.id);
    }

    /** Cree et enregistre une nouvelle ancre. Si {@code id} est fourni (ancre retrouvee sans fiche), il est garde. */
    public AnchorRecord create(@Nullable UUID id, int tier, ResourceKey<Level> dimension, BlockPos pos,
                               @Nullable UUID owner, String ownerName, @Nullable String name, RandomSource random) {
        final UUID anchorId = id != null ? id : UUID.randomUUID();
        final String code = newCode(random);
        final AnchorRecord record = new AnchorRecord(anchorId, code, tier, dimension, pos, owner, ownerName,
                name != null && !name.isBlank() ? AnchorRules.cleanName(name) : code, AnchorRules.DEFAULT_HEIGHT);
        put(record);
        setDirty();
        return record;
    }

    public void remove(UUID id) {
        final AnchorRecord record = anchors.remove(id);
        if (record != null) {
            byCode.remove(record.code);
            setDirty();
        }
    }

    @Nullable
    public AnchorRecord get(@Nullable UUID id) {
        return id == null ? null : anchors.get(id);
    }

    @Nullable
    public AnchorRecord byCode(String code) {
        return get(byCode.get(code));
    }

    public Collection<AnchorRecord> all() {
        return Collections.unmodifiableCollection(anchors.values());
    }

    /** Une autre ancre de la meme dimension a moins de {@code radius} blocs (distance horizontale), ou null. */
    @Nullable
    public AnchorRecord nearby(ResourceKey<Level> dimension, BlockPos pos, int radius, @Nullable UUID except) {
        final long r2 = (long) radius * radius;
        for (AnchorRecord record : anchors.values()) {
            // Les ancres de vaisseau-mere bougent : elles n'entrent pas dans la regle d'espacement.
            if (record.dimension != dimension || record.id.equals(except) || record.isMothership()) {
                continue;
            }
            final long dx = record.pos.getX() - pos.getX();
            final long dz = record.pos.getZ() - pos.getZ();
            if (dx * dx + dz * dz < r2) {
                return record;
            }
        }
        return null;
    }

    private String newCode(RandomSource random) {
        String code;
        do {
            final StringBuilder sb = new StringBuilder("RFT-");
            for (int i = 0; i < 4; i++) {
                sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (byCode.containsKey(code));
        return code;
    }
}
