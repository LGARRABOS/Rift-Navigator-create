package fr.luc.riftnavigator.warp;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Instantanes de secours : avant chaque saut, le vaisseau (et les sous-niveaux qui lui sont attaches) est ecrit sur le
 * disque, dans {@code <monde>/riftnavigator/snapshots/<vaisseau>.nbt}, puis le fichier est efface si le saut reussit.
 * <ul>
 *     <li>Si le deplacement echoue et que le vaisseau a disparu (retire du monde de depart sans arriver), il est
 *     restaure tout de suite a sa position de depart.</li>
 *     <li>Un fichier encore present au demarrage veut dire que le serveur s'est arrete en plein saut. Le monde revient
 *     alors en general a la derniere sauvegarde, vaisseau compris : on ne restaure rien automatiquement (risque de
 *     doublon), on previent les operateurs, qui peuvent restaurer avec {@code /rift snapshot restore}.</li>
 * </ul>
 */
public final class ShipSnapshots {

    private ShipSnapshots() {
    }

    static Path dir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("riftnavigator").resolve("snapshots");
    }

    private static Path file(MinecraftServer server, UUID shipId) {
        return dir(server).resolve(shipId + ".nbt");
    }

    /** Ecrit l'instantane du groupe (le vaisseau en premier). Renvoie faux si l'ecriture a echoue. */
    static boolean save(ServerSubLevel ship, List<ServerSubLevel> group) {
        final ServerLevel level = ship.getLevel();
        final MinecraftServer server = level.getServer();
        final CompoundTag root = new CompoundTag();
        root.putUUID("ship", ship.getUniqueId());
        root.putString("dimension", level.dimension().location().toString());
        root.putLong("gameTime", server.overworld().getGameTime());
        root.putLong("realTime", System.currentTimeMillis());
        final ListTag list = new ListTag();
        try {
            for (ServerSubLevel subLevel : group) {
                final CompoundTag entry = new CompoundTag();
                entry.putUUID("id", subLevel.getUniqueId());
                entry.put("data", SableSnapshotIO.write(subLevel));
                list.add(entry);
            }
            root.put("subLevels", list);
            final Path path = file(server, ship.getUniqueId());
            Files.createDirectories(path.getParent());
            NbtIo.writeCompressed(root, path);
            return true;
        } catch (IOException | RuntimeException e) {
            RiftNavigator.LOGGER.error("Instantane du vaisseau {} impossible", ship.getUniqueId(), e);
            return false;
        }
    }

    /** Saut reussi : l'instantane ne sert plus. */
    static void discard(MinecraftServer server, UUID shipId) {
        try {
            Files.deleteIfExists(file(server, shipId));
        } catch (IOException e) {
            RiftNavigator.LOGGER.warn("Instantane {} non efface", shipId, e);
        }
    }

    /** Le vaisseau existe-t-il encore, dans une dimension quelconque (parmi les sous-niveaux charges) ? */
    static boolean existsAnywhere(MinecraftServer server, UUID shipId) {
        for (ServerLevel level : server.getAllLevels()) {
            final var container = SubLevelContainer.getContainer(level);
            if (container != null && container.getSubLevel(shipId) instanceof ServerSubLevel ship && !ship.isRemoved()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Restaure un vaisseau depuis son instantane, a sa position de depart. Les sous-niveaux encore presents ne sont
     * pas dupliques.
     *
     * @return nombre de sous-niveaux recrees, ou -1 si l'instantane est absent ou illisible
     */
    public static int restore(MinecraftServer server, UUID shipId) {
        final Path path = file(server, shipId);
        if (!Files.exists(path)) {
            return -1;
        }
        try {
            final CompoundTag root = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
            final ResourceKey<net.minecraft.world.level.Level> dimension = ResourceKey.create(Registries.DIMENSION,
                    ResourceLocation.parse(root.getString("dimension")));
            final ServerLevel level = server.getLevel(dimension);
            if (level == null) {
                RiftNavigator.LOGGER.error("Instantane {} : dimension {} absente", shipId, dimension.location());
                return -1;
            }
            int restored = 0;
            for (Tag tag : root.getList("subLevels", Tag.TAG_COMPOUND)) {
                final CompoundTag entry = (CompoundTag) tag;
                if (existsAnywhere(server, entry.getUUID("id"))) {
                    continue;
                }
                if (SableSnapshotIO.read(level, entry.getCompound("data"))) {
                    restored++;
                }
            }
            RiftNavigator.LOGGER.warn("Vaisseau {} restaure depuis son instantane ({} sous-niveau(x))", shipId, restored);
            Files.move(path, path.resolveSibling(shipId + ".restored-" + System.currentTimeMillis() + ".nbt"));
            return restored;
        } catch (IOException | RuntimeException e) {
            RiftNavigator.LOGGER.error("Restauration de l'instantane {} impossible", shipId, e);
            return -1;
        }
    }

    /** Vaisseaux dont un instantane attend (saut interrompu). */
    public static List<UUID> pending(MinecraftServer server) {
        final List<UUID> ids = new ArrayList<>();
        final Path dir = dir(server);
        if (!Files.isDirectory(dir)) {
            return ids;
        }
        try (Stream<Path> files = Files.list(dir)) {
            files.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".nbt") && name.length() == 36 + 4)
                    .forEach(name -> {
                        try {
                            ids.add(UUID.fromString(name.substring(0, 36)));
                        } catch (IllegalArgumentException ignored) {
                            // autre fichier
                        }
                    });
        } catch (IOException e) {
            RiftNavigator.LOGGER.warn("Lecture des instantanes impossible", e);
        }
        return ids;
    }

    /** Supprime l'instantane d'un vaisseau sans le restaurer (operateur). */
    public static boolean forget(MinecraftServer server, UUID shipId) {
        try {
            return Files.deleteIfExists(file(server, shipId));
        } catch (IOException e) {
            return false;
        }
    }

    public static void onServerStarted(ServerStartedEvent event) {
        final List<UUID> pending = pending(event.getServer());
        if (!pending.isEmpty()) {
            RiftNavigator.LOGGER.warn("{} saut(s) interrompu(s) par un arret du serveur : {}. Verifier les vaisseaux, puis "
                    + "/rift snapshot restore <id> ou /rift snapshot forget <id>", pending.size(), pending);
        }
    }

    /** Pour les messages : l'instantane d'un vaisseau, s'il existe. */
    @Nullable
    public static Path find(MinecraftServer server, UUID shipId) {
        final Path path = file(server, shipId);
        return Files.exists(path) ? path : null;
    }
}
