package team.useless.therift.dimension.world;

import team.useless.therift.TheRift;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Prepares the giant islands of a world before its creation: the seed ({@link RiftSeed}), then, if The Rift has never been generated there,
 * their placement without a visible grid and the first islands of the adventure ({@link GiantIslands#open}). One file per rule in the world
 * folder keeps this choice; an already explored world without the file keeps its islands where they are.
 */
public final class RiftOpening {
    private static final String FIRST = "therift/first_islands", SCATTERED = "therift/scattered_islands";
    /** Separate seed for new worlds: what is kept in memory for a seed never serves the other placement of the islands. */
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

    /** True if the world follows the rule recorded in this file; a new world adopts it. */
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
            // when in doubt, change nothing
            return true;
        }
    }
}
