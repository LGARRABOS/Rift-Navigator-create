package fr.luc.therift.navigation.wreck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Naufrages ({@code therift_shipwrecks}, dans les donnees de l'Overworld) : chance commune au serveur, expedition en
 * cours, epaves posees et vaisseaux encore en descente.
 */
public final class ShipwreckData extends SavedData {
    private static final String FILE = "therift_shipwrecks";

    /** Pose finale d'un sous-niveau : position logique (centre de masse) et orientation. */
    public record Goal(Vector3d pos, Quaterniond rot) {
        CompoundTag save() {
            final CompoundTag tag = new CompoundTag();
            tag.putDouble("x", pos.x);
            tag.putDouble("y", pos.y);
            tag.putDouble("z", pos.z);
            tag.putDouble("qx", rot.x);
            tag.putDouble("qy", rot.y);
            tag.putDouble("qz", rot.z);
            tag.putDouble("qw", rot.w);
            return tag;
        }

        static Goal load(CompoundTag tag) {
            return new Goal(new Vector3d(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")),
                    new Quaterniond(tag.getDouble("qx"), tag.getDouble("qy"), tag.getDouble("qz"), tag.getDouble("qw")));
        }
    }

    /** Expedition : une a la fois sur le serveur. */
    public static final class Expedition {
        public final UUID ship;
        public final Set<UUID> ships = new HashSet<>();
        /** Ancre visee et ancre de depart (la plus proche du vaisseau au saut), entrees de secours. */
        @Nullable
        public UUID targetAnchor;
        @Nullable
        public UUID departureAnchor;
        /** Une balise de detresse a servi : les deux ancres ouvrent des failles vers l'ile. */
        public boolean rescueOpen;
        /** Naufrage force sans equipage (commande de test) : l'expedition dure jusqu'a /rift wreck end. */
        public boolean crewless;
        /** Membres : 0 s'ils sont connectes, sinon l'heure reelle (ms) de leur deconnexion dans The Rift. */
        public final Map<UUID, Long> members = new HashMap<>();

        public Expedition(UUID ship) {
            this.ship = ship;
        }
    }

    /** Chance actuelle (0 a 1), negative tant que rien ne l'a changee : chance de base de la config. */
    double chance = -1;
    /** Le prochain saut possible finira en naufrage (commande de test). */
    boolean forced;
    @Nullable
    Expedition expedition;
    /** Joueurs deconnectes a bord d'un vaisseau : sous-niveaux ou ils se trouvaient. */
    final Map<UUID, List<UUID>> leftAboard = new HashMap<>();
    /** Epaves : place prise sur l'aire d'atterrissage, meme quand elles ne sont pas chargees. */
    final Map<UUID, AABB> wrecks = new HashMap<>();
    /** Vaisseaux devies pas encore cloues (attente dans la faille, descente, ou serveur arrete entre-temps). */
    final Map<UUID, Goal> landings = new HashMap<>();

    public static ShipwreckData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ShipwreckData::new, ShipwreckData::load, null), FILE);
    }

    private static ShipwreckData load(CompoundTag tag, HolderLookup.Provider registries) {
        final ShipwreckData data = new ShipwreckData();
        data.chance = tag.getDouble("chance");
        data.forced = tag.getBoolean("forced");
        if (tag.contains("expedition", Tag.TAG_COMPOUND)) {
            final CompoundTag e = tag.getCompound("expedition");
            final Expedition expedition = new Expedition(e.getUUID("ship"));
            expedition.ships.addAll(ids(e.getList("ships", Tag.TAG_INT_ARRAY)));
            expedition.targetAnchor = e.hasUUID("targetAnchor") ? e.getUUID("targetAnchor") : null;
            expedition.departureAnchor = e.hasUUID("departureAnchor") ? e.getUUID("departureAnchor") : null;
            expedition.rescueOpen = e.getBoolean("rescueOpen");
            expedition.crewless = e.getBoolean("crewless");
            for (Tag t : e.getList("members", Tag.TAG_COMPOUND)) {
                expedition.members.put(((CompoundTag) t).getUUID("id"), ((CompoundTag) t).getLong("offlineSince"));
            }
            data.expedition = expedition;
        }
        for (Tag t : tag.getList("leftAboard", Tag.TAG_COMPOUND)) {
            data.leftAboard.put(((CompoundTag) t).getUUID("id"), ids(((CompoundTag) t).getList("ships", Tag.TAG_INT_ARRAY)));
        }
        for (Tag t : tag.getList("wrecks", Tag.TAG_COMPOUND)) {
            final CompoundTag w = (CompoundTag) t;
            data.wrecks.put(w.getUUID("id"), new AABB(w.getDouble("x0"), w.getDouble("y0"), w.getDouble("z0"),
                    w.getDouble("x1"), w.getDouble("y1"), w.getDouble("z1")));
        }
        for (Tag t : tag.getList("landings", Tag.TAG_COMPOUND)) {
            data.landings.put(((CompoundTag) t).getUUID("id"), Goal.load((CompoundTag) t));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putDouble("chance", chance);
        tag.putBoolean("forced", forced);
        if (expedition != null) {
            final CompoundTag e = new CompoundTag();
            e.putUUID("ship", expedition.ship);
            e.put("ships", ids(expedition.ships));
            if (expedition.targetAnchor != null) {
                e.putUUID("targetAnchor", expedition.targetAnchor);
            }
            if (expedition.departureAnchor != null) {
                e.putUUID("departureAnchor", expedition.departureAnchor);
            }
            e.putBoolean("rescueOpen", expedition.rescueOpen);
            e.putBoolean("crewless", expedition.crewless);
            final ListTag members = new ListTag();
            expedition.members.forEach((id, since) -> {
                final CompoundTag m = new CompoundTag();
                m.putUUID("id", id);
                m.putLong("offlineSince", since);
                members.add(m);
            });
            e.put("members", members);
            tag.put("expedition", e);
        }
        final ListTag left = new ListTag();
        leftAboard.forEach((id, ships) -> {
            final CompoundTag t = new CompoundTag();
            t.putUUID("id", id);
            t.put("ships", ids(ships));
            left.add(t);
        });
        tag.put("leftAboard", left);
        final ListTag boxes = new ListTag();
        wrecks.forEach((id, box) -> {
            final CompoundTag t = new CompoundTag();
            t.putUUID("id", id);
            t.putDouble("x0", box.minX);
            t.putDouble("y0", box.minY);
            t.putDouble("z0", box.minZ);
            t.putDouble("x1", box.maxX);
            t.putDouble("y1", box.maxY);
            t.putDouble("z1", box.maxZ);
            boxes.add(t);
        });
        tag.put("wrecks", boxes);
        final ListTag goals = new ListTag();
        landings.forEach((id, goal) -> {
            final CompoundTag t = goal.save();
            t.putUUID("id", id);
            goals.add(t);
        });
        tag.put("landings", goals);
        return tag;
    }

    private static ListTag ids(Iterable<UUID> ids) {
        final ListTag list = new ListTag();
        ids.forEach(id -> list.add(NbtUtils.createUUID(id)));
        return list;
    }

    private static List<UUID> ids(ListTag list) {
        final List<UUID> ids = new ArrayList<>();
        list.forEach(t -> ids.add(NbtUtils.loadUUID(t)));
        return ids;
    }
}
