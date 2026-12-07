package fr.luc.riftnavigator.anchor;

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
 * Une ancre dimensionnelle, telle que le serveur la connait. Gardee dans {@link AnchorRegistry} pour que
 * les generateurs la trouvent meme si le chunk de l'ancre n'est pas charge.
 */
public final class AnchorRecord {

    public final UUID id;
    /** Identifiant court affiche aux joueurs, par exemple RFT-7K2Q. */
    public final String code;
    /** 1 ou 2. */
    public final int tier;
    public final ResourceKey<Level> dimension;
    public final BlockPos pos;
    /** Proprietaire (le joueur qui l'a posee), ou null si inconnu : tout le monde peut alors la regler. */
    @Nullable
    public final UUID owner;
    public final String ownerName;

    public String name;
    /** Hauteur d'ouverture du portail d'arrivee, en blocs au-dessus de l'ancre. */
    public int height;
    public AccessMode access = AccessMode.PUBLIC;
    /** Vaisseaux autorises en mode prive (identifiants de generateur). */
    public final Set<UUID> allowedShips = new LinkedHashSet<>();
    /** Vaisseaux qui ont appris l'ancre : identifiant de generateur vers nom du vaisseau. */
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

    public boolean isOwner(UUID player) {
        return owner == null || owner.equals(player);
    }

    /** Le vaisseau (identifiant de generateur, proprietaire du generateur) peut-il venir ? */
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
