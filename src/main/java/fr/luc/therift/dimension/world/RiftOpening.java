package fr.luc.therift.dimension.world;

import fr.luc.therift.TheRift;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Prepare les iles geantes d'un monde avant sa creation : la graine ({@link RiftSeed}), puis, si The Rift n'y a jamais ete genere, les
 * premieres iles de l'aventure ({@link GiantIslands#open}). Un fichier dans le dossier du monde garde ce choix ; un monde deja explore ne
 * l'a pas et ses iles ne changent jamais de biome.
 */
public final class RiftOpening {
    private static final String MARK = "therift/first_islands";

    private RiftOpening() {
    }

    public static void prepare(MinecraftServer server) {
        RiftSeed.set(server.getWorldData().worldGenOptions().seed());
        final Path world = server.getWorldPath(LevelResource.ROOT), mark = world.resolve(MARK);
        boolean guided = Files.exists(mark);
        if (!guided && !explored(DimensionType.getStorageFolder(RiftWorld.LEVEL, world).resolve("region"))) {
            try {
                Files.createDirectories(mark.getParent());
                Files.writeString(mark, "reefs, then petrified forest\n");
                guided = true;
            } catch (IOException e) {
                TheRift.LOGGER.error("Premieres iles non notees : elles restent au hasard", e);
            }
        }
        GiantIslands.open(guided);
        TheRift.LOGGER.info("Premieres iles geantes : {}", guided ? "un recif puis une foret" : "au hasard (monde deja explore)");
    }

    private static boolean explored(Path region) {
        if (!Files.isDirectory(region)) {
            return false;
        }
        try (Stream<Path> files = Files.list(region)) {
            return files.findAny().isPresent();
        } catch (IOException e) {
            // dans le doute, ne rien changer
            return true;
        }
    }
}
