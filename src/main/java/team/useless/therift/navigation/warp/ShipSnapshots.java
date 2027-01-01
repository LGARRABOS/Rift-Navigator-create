package team.useless.therift.navigation.warp;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.TheRift;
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
 * Rescue snapshots: before each jump, the ship (and the sub-levels attached to it) is written to disk, in {@code
 * <world>/therift/snapshots/<ship>.nbt}, then the file is erased if the jump succeeds.
 * <ul>
 * <li>If the move fails and the ship has disappeared (removed from the departure world without arriving), it is
 * restored at once at its starting position.</li>
 * <li>A file still present at startup means that the server stopped in the middle of a jump. The world then usually
 * comes back to the last save, ship included: nothing is restored automatically (risk of a duplicate), the operators
 * are told and can restore with {@code /rift snapshot restore}.</li>
 * </ul>
 */
public final class ShipSnapshots {

    private ShipSnapshots() {
    }

    static Path dir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("therift").resolve("snapshots");
    }

    private static Path file(MinecraftServer server, UUID shipId) {
        return dir(server).resolve(shipId + ".nbt");
    }

    /** Writes the snapshot of the group (the ship first). Returns false if writing failed. */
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
            TheRift.LOGGER.error("Instantane du vaisseau {} impossible", ship.getUniqueId(), e);
            return false;
        }
    }

    /** Successful jump: the snapshot is no longer needed. */
    static void discard(MinecraftServer server, UUID shipId) {
        try {
            Files.deleteIfExists(file(server, shipId));
        } catch (IOException e) {
            TheRift.LOGGER.warn("Instantane {} non efface", shipId, e);
        }
    }

    /** Does the ship still exist, in any dimension (among the loaded sub-levels)? */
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
     * Restores a ship from its snapshot, at its starting position. Sub-levels still present are not duplicated.
     * @return number of sub-levels recreated, or -1 if the snapshot is missing or unreadable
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
                TheRift.LOGGER.error("Instantane {} : dimension {} absente", shipId, dimension.location());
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
            TheRift.LOGGER.warn("Vaisseau {} restaure depuis son instantane ({} sous-niveau(x))", shipId, restored);
            Files.move(path, path.resolveSibling(shipId + ".restored-" + System.currentTimeMillis() + ".nbt"));
            return restored;
        } catch (IOException | RuntimeException e) {
            TheRift.LOGGER.error("Restauration de l'instantane {} impossible", shipId, e);
            return -1;
        }
    }

    /** Ships with a pending snapshot (interrupted jump). */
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
                            // another file
                        }
                    });
        } catch (IOException e) {
            TheRift.LOGGER.warn("Lecture des instantanes impossible", e);
        }
        return ids;
    }

    /** Deletes a ship's snapshot without restoring it (operator). */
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
            TheRift.LOGGER.warn("{} saut(s) interrompu(s) par un arret du serveur : {}. Verifier les vaisseaux, puis "
                    + "/rift snapshot restore <id> ou /rift snapshot forget <id>", pending.size(), pending);
        }
    }

    /** For messages: a ship's snapshot, if it exists. */
    @Nullable
    public static Path find(MinecraftServer server, UUID shipId) {
        final Path path = file(server, shipId);
        return Files.exists(path) ? path : null;
    }
}
