package team.useless.therift.navigation.anchor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A dimensional anchor, as the server knows it. Kept in {@link AnchorRegistry} so that generators find it even if the
 * anchor's chunk is not loaded.
 */
public final class AnchorRecord {

    public final UUID id;
    /** Short identifier shown to players, for example RFT-7K2Q. */
    public final String code;
    /** 1 or 2; 3 for a mothership anchor; 4 for a connector anchor. */
    public final int tier;
    /** World and position of the anchor. For a mothership: position in the world, updated when it moves. */
    public ResourceKey<Level> dimension;
    public BlockPos pos;
    /** Mothership anchor: identifier of the Sable sub-level that carries it (null otherwise, or not seen yet). */
    @Nullable
    public UUID mothership;
    /** Connector anchor placed on a ship: it follows it like a mothership anchor. */
    public boolean mobile;
    /** Position of the block itself (in the Sable plot for an anchor aboard), or null: {@link #pos}. */
    @Nullable
    public BlockPos blockPos;
    /** Mothership: time of the last update (Overworld game time), -1 if never seen. Not saved. */
    public transient long lastSeen = -1;
    /** Mothership: altitude of the top of its bounding box, in the world. Not saved. */
    public transient double topY;
    /** Owner (the player who placed it), or null if unknown: everyone can then set it. */
    @Nullable
    public final UUID owner;
    public final String ownerName;

    public String name;
    /** Opening height of the arrival portal, in blocks above the anchor. */
    public int height;
    public AccessMode access = AccessMode.PUBLIC;
    /** Ships allowed in private mode (generator identifiers). */
    public final Set<UUID> allowedShips = new LinkedHashSet<>();
    /** Ships that have learnt the anchor: generator identifier to ship name. */
    public final Map<UUID, String> knownShips = new LinkedHashMap<>();

    public AnchorRecord(UUID id, String code, int tier, ResourceKey<Level> dimension, BlockPos pos,
                        @Nullable UUID owner, String ownerName, String name, int height) {
        this.id = id;
        this.code = code;
        this.tier = tier;
        this.dimension = dimension;
        this.pos = pos.immutable();
        this.owner = owner;
        this.ownerName = ownerName;
        this.name = name;
        this.height = height;
    }

    /** Mothership anchor (tier 3): it follows the ship that carries it. */
    public boolean isMothership() {
        return tier == 3 || mobile;
    }

    /** Connector anchor: the ship arrives docked to it (rift connector). */
    public boolean isConnector() {
        return tier == 4;
    }

    /** Position of the anchor's block, to find its block entity. */
    public BlockPos blockPos() {
        return blockPos != null ? blockPos : pos;
    }

    /**
     * Reference altitude of the opening height: the anchor itself, or the top of the mothership (the portal opens above
     * its bounding box).
     */
    public int baseY() {
        return isMothership() && lastSeen >= 0 ? (int) Math.ceil(topY) : pos.getY();
    }

    public boolean isOwner(UUID player) {
        return owner == null || owner.equals(player);
    }

    /** Can the ship (generator identifier, owner of the generator) come? */
    public boolean allows(UUID shipId, @Nullable UUID shipOwner) {
        return access == AccessMode.PUBLIC
                || owner == null
                || owner.equals(shipOwner)
                || allowedShips.contains(shipId);
    }

    CompoundTag save() {
        final CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("code", code);
        tag.putInt("tier", tier);
        tag.putString("dim", dimension.location().toString());
        tag.put("pos", NbtUtils.writeBlockPos(pos));
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putString("ownerName", ownerName);
        tag.putString("name", name);
        tag.putInt("height", height);
        if (mothership != null) {
            tag.putUUID("mothership", mothership);
        }
        tag.putBoolean("mobile", mobile);
        if (blockPos != null) {
            tag.put("blockPos", NbtUtils.writeBlockPos(blockPos));
        }
        tag.putString("access", access.name());
        final ListTag allowed = new ListTag();
        for (UUID ship : allowedShips) {
            allowed.add(NbtUtils.createUUID(ship));
        }
        tag.put("allowed", allowed);
        final ListTag known = new ListTag();
        knownShips.forEach((ship, shipName) -> {
            final CompoundTag entry = new CompoundTag();
            entry.putUUID("id", ship);
            entry.putString("name", shipName);
            known.add(entry);
        });
        tag.put("known", known);
        return tag;
    }

    @Nullable
    static AnchorRecord load(CompoundTag tag) {
        final ResourceLocation dim = ResourceLocation.tryParse(tag.getString("dim"));
        final BlockPos pos = NbtUtils.readBlockPos(tag, "pos").orElse(null);
        if (dim == null || pos == null || !tag.hasUUID("id")) {
            return null;
        }
        final AnchorRecord record = new AnchorRecord(tag.getUUID("id"), tag.getString("code"), tag.getInt("tier"),
                ResourceKey.create(Registries.DIMENSION, dim), pos,
                tag.hasUUID("owner") ? tag.getUUID("owner") : null, tag.getString("ownerName"),
                tag.getString("name"), tag.getInt("height"));
        if (tag.hasUUID("mothership")) {
            record.mothership = tag.getUUID("mothership");
        }
        record.mobile = tag.getBoolean("mobile");
        record.blockPos = NbtUtils.readBlockPos(tag, "blockPos").orElse(null);
        try {
            record.access = AccessMode.valueOf(tag.getString("access"));
        } catch (IllegalArgumentException ignored) {
            record.access = AccessMode.PUBLIC;
        }
        for (Tag t : tag.getList("allowed", Tag.TAG_INT_ARRAY)) {
            record.allowedShips.add(NbtUtils.loadUUID(t));
        }
        for (Tag t : tag.getList("known", Tag.TAG_COMPOUND)) {
            final CompoundTag entry = (CompoundTag) t;
            if (entry.hasUUID("id")) {
                record.knownShips.put(entry.getUUID("id"), entry.getString("name"));
            }
        }
        return record;
    }
}
