package fr.luc.therift.dimension.command;

import com.mojang.brigadier.context.CommandContext;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Map;

/**
 * {@code /rift map [rayon]} (debug) : genere les tronçons de The Rift autour du point donne (quelques-uns par tick, pour
 * ne pas figer le serveur) et ecrit une carte vue de dessus dans {@code <monde>/therift/maps/}. A gauche le terrain
 * (couleur de carte du bloc du dessus, ombree par la hauteur, vide teinte par le biome), a droite les biomes.
 */
public final class RiftMap {
    private static final int CHUNKS_PER_TICK = 4;
    private static final Map<net.minecraft.resources.ResourceKey<Biome>, Integer> BIOME_COLORS = Map.of(
            RiftWorld.REEFS, 0x8a5ad8, RiftWorld.PETRIFIED_FOREST, 0x8c8496, RiftWorld.CRYSTAL_FIELDS, 0xe070f0,
            RiftWorld.ABYSS, 0x241638, RiftWorld.CRASH_ISLAND, 0x50c070);

    private static Job job;

    private RiftMap() {
    }

    private static final class Job {
        final CommandSourceStack source;
        final ServerLevel level;
        final int cx0, cz0, size;
        final ArrayDeque<int[]> todo = new ArrayDeque<>();
        final BufferedImage image;
        final long start = System.currentTimeMillis();
        int done;

        Job(CommandSourceStack source, ServerLevel level, int cx0, int cz0, int size) {
            this.source = source;
            this.level = level;
            this.cx0 = cx0;
            this.cz0 = cz0;
            this.size = size;
            this.image = new BufferedImage(size * 32 + 4, size * 16, BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < size; i++) {
                for (int j = 0; j < size; j++) {
                    todo.add(new int[]{cx0 + i, cz0 + j});
                }
            }
        }
    }

    static int run(CommandContext<CommandSourceStack> ctx, int radius) {
        final CommandSourceStack source = ctx.getSource();
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        if (level == null) {
            source.sendFailure(Component.literal("Dimension therift:rift absente"));
            return 0;
        }
        if (job != null) {
            source.sendFailure(Component.literal("Une carte est deja en cours (" + job.done + " / " + job.size * job.size + ")"));
            return 0;
        }
        final BlockPos center = source.getLevel() == level ? BlockPos.containing(source.getPosition()) : RiftWorld.LANDING;
        final int size = Math.max(1, radius * 2 / 16);
        job = new Job(source, level, (center.getX() >> 4) - size / 2, (center.getZ() >> 4) - size / 2, size);
        source.sendSuccess(() -> Component.literal("Carte de " + size * 16 + " x " + size * 16 + " blocs autour de "
                + center.getX() + " " + center.getZ() + " : " + size * size + " tronçons a generer"), true);
        return size * size;
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        final Job j = job;
        if (j == null) {
            return;
        }
        for (int n = 0; n < CHUNKS_PER_TICK && !j.todo.isEmpty(); n++) {
            final int[] c = j.todo.poll();
            draw(j, j.level.getChunk(c[0], c[1], ChunkStatus.FULL, true), c[0] - j.cx0, c[1] - j.cz0);
            j.done++;
            if (j.done % 256 == 0) {
                j.source.sendSystemMessage(Component.literal("Carte : " + j.done + " / " + j.size * j.size));
            }
        }
        if (j.todo.isEmpty()) {
            job = null;
            finish(j);
        }
    }

    private static void draw(Job j, ChunkAccess chunk, int ci, int cj) {
        final int minY = j.level.getMinBuildHeight();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                final int wx = chunk.getPos().getMinBlockX() + x, wz = chunk.getPos().getMinBlockZ() + z;
                final int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                final int biomeY = top >= minY ? top : 100;
                final Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(wx), QuartPos.fromBlock(biomeY), QuartPos.fromBlock(wz));
                final int bc = biome.unwrapKey().map(k -> BIOME_COLORS.getOrDefault(k, 0x808080)).orElse(0x808080);
                int rgb;
                if (top < minY) {
                    rgb = scale(bc, 0.18f);
                } else {
                    pos.set(wx, top, wz);
                    final MapColor color = chunk.getBlockState(pos).getMapColor(j.level, pos);
                    final float shade = 0.45f + 0.55f * Math.min(1f, Math.max(0f, (top - 40) / 160f));
                    rgb = scale(color.col, shade);
                }
                final int px = ci * 16 + x, py = cj * 16 + z;
                j.image.setRGB(px, py, rgb);
                j.image.setRGB(j.size * 16 + 4 + px, py, top < minY ? scale(bc, 0.5f) : bc);
            }
        }
    }

    private static int scale(int rgb, float k) {
        final int r = Math.min(255, (int) (((rgb >> 16) & 0xff) * k));
        final int g = Math.min(255, (int) (((rgb >> 8) & 0xff) * k));
        final int b = Math.min(255, (int) ((rgb & 0xff) * k));
        return (r << 16) | (g << 8) | b;
    }

    private static void finish(Job j) {
        final Path dir = j.level.getServer().getWorldPath(LevelResource.ROOT).resolve(TheRift.MOD_ID).resolve("maps");
        final Path file = dir.resolve("map_" + (j.cx0 * 16) + "_" + (j.cz0 * 16) + "_" + (j.size * 16) + ".png");
        try {
            Files.createDirectories(dir);
            ImageIO.write(j.image, "png", file.toFile());
            final long seconds = (System.currentTimeMillis() - j.start) / 1000;
            j.source.sendSuccess(() -> Component.literal("Carte ecrite (" + seconds + " s) : " + file.toAbsolutePath().normalize()), true);
        } catch (IOException e) {
            TheRift.LOGGER.error("Carte de The Rift non ecrite", e);
            j.source.sendFailure(Component.literal("Carte non ecrite : " + e.getMessage()));
        }
    }
}
