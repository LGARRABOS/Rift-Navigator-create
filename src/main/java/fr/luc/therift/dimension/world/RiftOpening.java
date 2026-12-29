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
 * Prepare les iles geantes d'un monde avant sa creation : la graine ({@link RiftSeed}), puis, si The Rift n'y a jamais ete genere, leur place
 * sans quadrillage visible et les premieres iles de l'aventure ({@link GiantIslands#open}). Un fichier par regle dans le dossier du monde garde
 * ce choix ; un monde deja explore qui n'a pas le fichier garde ses iles ou elles sont.
 */
public final class RiftOpening {
    private static final String FIRST = "therift/first_islands", SCATTERED = "therift/scattered_islands";
    /** Graine a part pour les nouveaux mondes : ce qui est garde en memoire pour une graine ne sert jamais a l'autre place des iles. */
    private static final long SCATTER = 0x5CA7_7E2EDL;

    private RiftOpening() {
    }

    public static void prepare(MinecraftServer server) {
        final Path world = server.getWorldPath(LevelResource.ROOT);
        final boolean fresh = !explored(DimensionType.getStorageFolder(RiftWorld.LEVEL, world).resolve("region"));
        final boolean scattered = rule(world.resolve(SCATTERED), fresh, "giant islands anywhere, no visible grid\n");
        final boolean guided = rule(world.resolve(FIRST), fresh, "reefs, then petrified forest\n");
        final long seed = server.getWorldData().worldGenOptions().seed();
        RiftSeed.set(scattered ? seed ^ SCATTER : seed);
        GiantIslands.open(scattered, guided);
        TheRift.LOGGER.info("Iles geantes : {}, {}", scattered ? "placees librement" : "placees comme avant (monde deja explore)",
                guided ? "un recif puis une foret pour commencer" : "biomes au hasard");
    }

    /** Vrai si le monde suit la regle notee dans ce fichier ; un monde neuf l'adopte. */
    private static boolean rule(Path mark, boolean fresh, String text) {
        if (Files.exists(mark)) {
            return true;
        }
        if (!fresh) {
            return false;
        }
        try {
            Files.createDirectories(mark.getParent());
            Files.writeString(mark, text);
            return true;
        } catch (IOException e) {
            TheRift.LOGGER.error("Regle des iles geantes non notee : {}", mark, e);
            return false;
        }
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
