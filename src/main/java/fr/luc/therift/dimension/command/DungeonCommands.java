package fr.luc.therift.dimension.command;

import com.mojang.brigadier.context.CommandContext;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.dungeon.DungeonData;
import fr.luc.therift.dimension.dungeon.DungeonSite;
import fr.luc.therift.dimension.dungeon.ForestDungeon;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Debug des donjons : {@code /rift dungeon} (le plus proche : reperes, epaisseur de l'ile dessous) et
 * {@code /rift dungeon generate} (genere tous ses tronçons, quelques-uns par tick).
 */
public final class DungeonCommands {
    private static final ArrayDeque<int[]> TODO = new ArrayDeque<>();
    private static final ArrayDeque<net.minecraft.world.level.ChunkPos> REBUILD = new ArrayDeque<>();
    /** Tronçons deja refaits : au second passage, leurs murets se relient. */
    private static final java.util.List<net.minecraft.world.level.ChunkPos> JOIN = new java.util.ArrayList<>();
    /** Tronçons ou la butte de l'arbre est a raccorder au terrain, avant tout le reste. */
    private static final ArrayDeque<net.minecraft.world.level.ChunkPos> RAISE = new ArrayDeque<>();
    private static int joins;
    private static DungeonSite rebuilt;
    private static long started;

    private DungeonCommands() {
    }

    @Nullable
    private static DungeonSite closest(BlockPos at) {
        DungeonSite best = null;
        double distance = Double.MAX_VALUE;
        final int ci = Math.floorDiv(at.getX(), GiantIslands.CELL), cj = Math.floorDiv(at.getZ(), GiantIslands.CELL);
        for (int i = ci - 4; i <= ci + 4; i++) {
            for (int j = cj - 4; j <= cj + 4; j++) {
                final DungeonSite site = DungeonSite.of(GiantIslands.inCell(i, j));
                if (site != null) {
                    final double d = Math.hypot(site.cx() - at.getX(), site.cz() - at.getZ());
                    if (d < distance) {
                        distance = d;
                        best = site;
                    }
                }
            }
        }
        return best;
    }

    static int nearest(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final DungeonSite site = closest(BlockPos.containing(source.getPosition()));
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        if (site == null || level == null) {
            source.sendFailure(Component.literal("No forest dungeon nearby"));
            return 0;
        }
        final var generator = level.getChunkSource().getGenerator();
        final var random = level.getChunkSource().randomState();
        int thinnest = Integer.MAX_VALUE, missing = 0, lowest = Integer.MAX_VALUE, highest = 0;
        for (int dx = -96; dx <= 96; dx += 16) {
            for (int dz = -96; dz <= 96; dz += 16) {
                final int x = site.cx() + dx, z = site.cz() + dz;
                final int top = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                final var column = generator.getBaseColumn(x, z, level, random);
                int bottom = top;
                while (bottom > level.getMinBuildHeight() && !column.getBlock(bottom - 1).isAir()) {
                    bottom--;
                }
                thinnest = Math.min(thinnest, top - bottom);
                lowest = Math.min(lowest, top);
                highest = Math.max(highest, top);
                if (site.rockBottom(x, z) < bottom) {
                    missing++;
                }
            }
        }
        final String text = String.format(java.util.Locale.ROOT, "centre %d %d, orientation %d, surface %d a %d, epaisseur min %d, %d/169 colonnes trop minces",
                site.cx(), site.cz(), site.orientation(), lowest, highest, thinnest, missing);
        source.sendSuccess(() -> Component.literal(text), false);
        mark(source, "arbre", site.toWorld(ForestDungeon.TREE + 7, ForestDungeon.SURFACE + 1, ForestDungeon.TREE + 6));
        mark(source, "caverne", site.toWorld(60, ForestDungeon.H1, 34));
        mark(source, "temple", site.toWorld(108, ForestDungeon.H2, 120));
        mark(source, "arene", site.toWorld(ForestDungeon.ARENA_X - 12, ForestDungeon.ARENA_Y, ForestDungeon.ARENA_Z - 6));
        return 1;
    }

    private static void mark(CommandSourceStack source, String name, BlockPos pos) {
        source.sendSuccess(() -> Component.literal(name + " : /execute in therift:rift run tp @s " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
    }

    /** Rejouer le combat : le gardien revient, endormi, des qu'un joueur approche de l'arene. */
    static int reset(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final DungeonSite site = closest(BlockPos.containing(source.getPosition()));
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        if (site == null || level == null) {
            source.sendFailure(Component.literal("No forest dungeon nearby"));
            return 0;
        }
        final DungeonData data = DungeonData.get(level);
        data.of(site).defeated = false;
        data.setDirty();
        source.sendSuccess(() -> Component.literal("Guardian ready again in the dungeon at " + site.cx() + " " + site.cz()), true);
        return 1;
    }

    /**
     * Refait sur place le donjon le plus proche avec le plan actuel, un tronçon par tick : murs, coffres et generateurs remis a
     * neuf, combat et mecanisme a refaire. Efface ce que les joueurs ont pose dans son emprise.
     */
    static int rebuild(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final DungeonSite site = closest(BlockPos.containing(source.getPosition()));
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        if (site == null || level == null || !REBUILD.isEmpty()) {
            source.sendFailure(Component.literal("No forest dungeon nearby, or already rebuilding"));
            return 0;
        }
        fr.luc.therift.dimension.dungeon.DungeonRebuild.begin(level, site);
        for (int x = site.cx() - DungeonSite.REACH >> 4; x <= site.cx() + DungeonSite.REACH >> 4; x++) {
            for (int z = site.cz() - DungeonSite.REACH >> 4; z <= site.cz() + DungeonSite.REACH >> 4; z++) {
                REBUILD.add(new net.minecraft.world.level.ChunkPos(x, z));
            }
        }
        for (int x = site.cx() - 2 * DungeonSite.REACH >> 4; x <= site.cx() + 2 * DungeonSite.REACH >> 4; x++) {
            for (int z = site.cz() - 2 * DungeonSite.REACH >> 4; z <= site.cz() + 2 * DungeonSite.REACH >> 4; z++) {
                if (site.hillDistance(x * 16 + 8, z * 16 + 8) < 137) {
                    RAISE.add(new net.minecraft.world.level.ChunkPos(x, z));
                }
            }
        }
        rebuilt = site;
        JOIN.clear();
        joins = REBUILD.size();
        started = System.currentTimeMillis();
        source.sendSuccess(() -> Component.literal("Rebuilding the dungeon at " + site.cx() + " " + site.cz() + ", about "
                + (REBUILD.size() + RAISE.size()) / 10 + " s"), true);
        return 1;
    }

    static int generate(CommandContext<CommandSourceStack> ctx) {
        final DungeonSite site = closest(BlockPos.containing(ctx.getSource().getPosition()));
        if (site == null || !TODO.isEmpty()) {
            return 0;
        }
        for (int i = -8; i <= 8; i++) {
            for (int j = -8; j <= 8; j++) {
                TODO.add(new int[]{(site.cx() >> 4) + i, (site.cz() >> 4) + j});
            }
        }
        started = System.currentTimeMillis();
        return TODO.size();
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        final ServerLevel level = event.getServer().getLevel(RiftWorld.LEVEL);
        if (!RAISE.isEmpty() && level != null) {
            fr.luc.therift.dimension.dungeon.DungeonRebuild.raise(level, rebuilt, RAISE.poll());
        } else if (!REBUILD.isEmpty() && level != null) {
            final var chunk = REBUILD.poll();
            if (JOIN.size() < joins) {
                fr.luc.therift.dimension.dungeon.DungeonRebuild.chunk(level, rebuilt, chunk);
                JOIN.add(chunk);
                if (JOIN.size() == joins) {
                    REBUILD.addAll(JOIN);
                }
            } else {
                fr.luc.therift.dimension.dungeon.DungeonRebuild.join(level, rebuilt, chunk);
            }
            if (REBUILD.isEmpty()) {
                TheRift.LOGGER.info("Donjon refait en {} s", (System.currentTimeMillis() - started) / 1000);
                event.getServer().getPlayerList().broadcastSystemMessage(Component.literal("Dungeon rebuilt"), false);
            }
        }
        if (TODO.isEmpty()) {
            return;
        }
        for (int k = 0; k < 3 && !TODO.isEmpty(); k++) {
            final int[] c = TODO.poll();
            level.getChunk(c[0], c[1]);
        }
        if (TODO.isEmpty()) {
            TheRift.LOGGER.info("Donjon genere en {} s", (System.currentTimeMillis() - started) / 1000);
        }
    }
}
