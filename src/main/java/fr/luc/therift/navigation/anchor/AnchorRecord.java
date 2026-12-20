package fr.luc.therift.navigation.anchor;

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
    /** 1 ou 2 ; 3 pour une ancre de vaisseau-mere ; 4 pour une ancre connecteur. */
    public final int tier;
    /** Monde et position de l'ancre. Pour un vaisseau-mere : position dans le monde, mise a jour quand il bouge. */
    public ResourceKey<Level> dimension;
    public BlockPos pos;
    /** Ancre de vaisseau-mere : identifiant du sous-niveau Sable qui la porte (null sinon, ou pas encore vue). */
    @Nullable
    public UUID mothership;
    /** Ancre connecteur posee sur un vaisseau : elle le suit comme une ancre de vaisseau-mere. */
    public boolean mobile;
    /** Position du bloc lui-meme (dans le plot Sable pour une ancre embarquee), ou null : {@link #pos}. */
    @Nullable
    public BlockPos blockPos;
    /** Vaisseau-mere : heure de la derniere mise a jour (temps de jeu de l'Overworld), -1 si jamais vue. Non sauvegarde. */
    public transient long lastSeen = -1;
    /** Vaisseau-mere : altitude du haut de sa boite englobante, dans le monde. Non sauvegarde. */
    public transient double topY;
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

    /** Ancre de vaisseau-mere (tier 3) : elle suit le vaisseau qui la porte. */
    public boolean isMothership() {
        return tier == 3 || mobile;
    }

    /** Ancre connecteur : le vaisseau arrive amarre a elle (connecteur de faille). */
    public boolean isConnector() {
        return tier == 4;
    }

    /** Position du bloc de l'ancre, pour retrouver son entite de bloc. */
    public BlockPos blockPos() {
        return blockPos != null ? blockPos : pos;
    }

    /**
     * Altitude de reference de la hauteur d'ouverture : l'ancre elle-meme, ou le haut du vaisseau-mere
     * (le portail s'ouvre au-dessus de sa boite englobante).
     */
    public int baseY() {
        return isMothership() && lastSeen >= 0 ? (int) Math.ceil(topY) : pos.getY();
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
