package team.useless.therift.dimension.village;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What the world remembers of the village services. One cycle = a calm phase and a dark phase; -1: never. */
final class ServiceData extends SavedData {
    private static final String FILE = "therift_village";
    static final long NEVER = -1;

    /** Item left on the workbench by a player; {@code part}: fraction of a point already repaired. */
    static final class Repair {
        final ItemStack stack;
        double part;

        Repair(ItemStack stack, double part) {
            this.stack = stack;
            this.part = part;
        }
    }

    /** The town is built in this world. */
    boolean built;
    /** Last cycle when the crates were emptied. */
    long crates = NEVER;
    /** Last cycle when the wood pile was taken. */
    long timber = NEVER;
    long offers = NEVER;
    int[] uses = {};
    final Map<String, Long> veins = new HashMap<>();
    final List<String> pot = new ArrayList<>();
    final Map<UUID, Repair> repairs = new HashMap<>();
    /** Chunks of the ruins already seen by someone, and the one the spyglass shows. */
    final Set<Long> found = new HashSet<>();
    long ruin = NEVER;
    /** Where the benches of the repaired quarters stand. */
    final Map<String, Long> benches = new HashMap<>();

    static ServiceData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(ServiceData::new, ServiceData::load, null), FILE);
    }

    private static ServiceData load(CompoundTag tag, HolderLookup.Provider registries) {
        final ServiceData data = new ServiceData();
        data.built = tag.getBoolean("built");
        data.crates = tag.getLong("crates");
        data.timber = tag.contains("timber") ? tag.getLong("timber") : NEVER;
        data.offers = tag.getLong("offers");
        data.uses = tag.getIntArray("uses").clone();
        data.ruin = tag.getLong("ruin");
        final CompoundTag veins = tag.getCompound("veins");
        veins.getAllKeys().forEach(id -> data.veins.put(id, veins.getLong(id)));
        final CompoundTag benches = tag.getCompound("benches");
        benches.getAllKeys().forEach(id -> data.benches.put(id, benches.getLong(id)));
        tag.getList("pot", Tag.TAG_STRING).forEach(name -> data.pot.add(name.getAsString()));
        final CompoundTag repairs = tag.getCompound("repairs");
        for (String id : repairs.getAllKeys()) {
            final CompoundTag one = repairs.getCompound(id);
            ItemStack.parse(registries, one.getCompound("item")).ifPresent(stack -> data.repairs.put(UUID.fromString(id), new Repair(stack, one.getDouble("part"))));
        }
        for (long chunk : tag.getLongArray("found")) {
            data.found.add(chunk);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("built", built);
        tag.putLong("crates", crates);
        tag.putLong("timber", timber);
        tag.putLong("offers", offers);
        tag.putIntArray("uses", uses.clone());
        tag.putLong("ruin", ruin);
        final CompoundTag veins = new CompoundTag();
        this.veins.forEach(veins::putLong);
        tag.put("veins", veins);
        final CompoundTag benches = new CompoundTag();
        this.benches.forEach(benches::putLong);
        tag.put("benches", benches);
        final ListTag pot = new ListTag();
        this.pot.forEach(name -> pot.add(StringTag.valueOf(name)));
        tag.put("pot", pot);
        final CompoundTag repairs = new CompoundTag();
        this.repairs.forEach((id, repair) -> {
            final CompoundTag one = new CompoundTag();
            one.put("item", repair.stack.save(registries));
            one.putDouble("part", repair.part);
            repairs.put(id.toString(), one);
        });
        tag.put("repairs", repairs);
        tag.putLongArray("found", found.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }
}
