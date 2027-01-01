package team.useless.therift.dimension.command;

import com.mojang.brigadier.context.CommandContext;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.dungeon.DungeonData;
import team.useless.therift.dimension.dungeon.DungeonSite;
import team.useless.therift.dimension.dungeon.ForestDungeon;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Dungeon debug: {@code /rift dungeon} (the nearest: landmarks, thickness of the island underneath) and {@code /rift
 * dungeon generate} (generates all its chunks, a few per tick).
 */
public final class DungeonCommands {
    private static final ArrayDeque<int[]> TODO = new ArrayDeque<>();
    private static final ArrayDeque<net.minecraft.world.level.ChunkPos> REBUILD = new ArrayDeque<>();
    /** Chunks already rebuilt: on the second pass, their walls connect. */
    private static final java.util.List<net.minecraft.world.level.ChunkPos> JOIN = new java.util.ArrayList<>();
    /** Chunks where the tree's mound must be joined to the terrain, before everything else. */
    private static final ArrayDeque<net.minecraft.world.level.ChunkPos> RAISE = new ArrayDeque<>();
    /** Underside of the island to bring down around the dungeon. */
    private static final ArrayDeque<net.minecraft.world.level.ChunkPos> DEEPEN = new ArrayDeque<>();
    /** Chunks needed before starting: requested without waiting, otherwise never-explored terrain blocks the server. */
    private static final ArrayDeque<net.minecraft.world.level.ChunkPos> NEEDED = new ArrayDeque<>();
    private static final java.util.List<net.minecraft.world.level.ChunkPos> ASKED = new java.util.ArrayList<>(), COMING = new java.util.ArrayList<>();
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> TICKET =
            net.minecraft.server.level.TicketType.create("therift_rebuild", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
    private static final int AT_ONCE = 10;
    private static ServerLevel world;
    private static boolean begun;
    private static int joins;
    private static DungeonSite rebuilt;
    private static long started;

    private DungeonCommands() {
    }

    @Nullable
    static DungeonSite closest(BlockPos at) {
        DungeonSite best = null;
        double distance = Double.MAX_VALUE;
        final int ci = GiantIslands.cellX(at.getX()), cj = GiantIslands.cellZ(at.getZ());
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

    public static boolean busy() {
        return !REBUILD.isEmpty() || !RAISE.isEmpty();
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

    /** Replay the fight: the guardian comes back, asleep, as soon as a player approaches the arena. */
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
        data.of(site).rematch = false;
        data.setDirty();
        source.sendSuccess(() -> Component.literal("Guardian ready again in the dungeon at " + site.cx() + " " + site.cz()), true);
        return 1;
    }

    /** Try the second guardian without beating the first: stairs open, player in front of the workshop. */
    static int skip(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final DungeonSite site = closest(BlockPos.containing(source.getPosition()));
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        if (site == null || level == null || !REBUILD.isEmpty() || !RAISE.isEmpty()) {
            source.sendFailure(Component.literal("No forest dungeon nearby, or still rebuilding"));
            return 0;
        }
        final net.minecraft.world.phys.Vec3 at = team.useless.therift.dimension.dungeon.CryptArena.skipFirst(level, site);
        if (source.getPlayer() != null) {
            source.getPlayer().teleportTo(level, at.x, at.y, at.z, source.getPlayer().getYRot(), 0);
        }
        source.sendSuccess(() -> Component.literal("First Guardian beaten, second one ready in the dungeon at " + site.cx() + " " + site.cz()), true);
        return 1;
    }

    /** See the great door's cinematic again: door closed, player in front. The temple puzzle counts as done. */
    static int door(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final DungeonSite site = closest(BlockPos.containing(source.getPosition()));
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        if (site == null || level == null || !REBUILD.isEmpty() || !RAISE.isEmpty()
                || !team.useless.therift.dimension.dungeon.DungeonMechanismBlockEntity.replay(level, site)) {
            source.sendFailure(Component.literal("No forest dungeon nearby, or still rebuilding"));
            return 0;
        }
        if (source.getPlayer() != null) {
            final var at = net.minecraft.world.phys.Vec3.atBottomCenterOf(site.toWorld(118, ForestDungeon.H2 + 1, 118));
            final var to = net.minecraft.world.phys.Vec3.atCenterOf(site.toWorld(127, ForestDungeon.H2 + 5, 127)).subtract(at.add(0, 1.62, 0));
            source.getPlayer().stopRiding();
            source.getPlayer().teleportTo(level, at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                    (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
        }
        source.sendSuccess(() -> Component.literal("Great door shut again in the dungeon at " + site.cx() + " " + site.cz() + ", look at it"), true);
        return 1;
    }

    /**
     * Rebuilds the nearest dungeon in place with the current plan, one chunk per tick: walls, chests and spawners made new
     * again, fight and mechanism to be done again. Erases what players placed within its bounds.
     */
    /** The nearest dungeon is the reef one. */
    private static boolean isReef(CommandSourceStack source, @Nullable DungeonSite forest) {
        return ReefCommands.isCloser(BlockPos.containing(source.getPosition()), forest == null ? null : new BlockPos(forest.cx(), 0, forest.cz()));
    }

    static int rebuild(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final DungeonSite site = closest(BlockPos.containing(source.getPosition()));
        if (isReef(source, site)) {
            return ReefCommands.rebuild(ctx);
        }
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        if (site == null || level == null || !REBUILD.isEmpty() || team.useless.therift.dimension.dungeon.DungeonRenewal.isWorking()) {
            source.sendFailure(Component.literal("No forest dungeon nearby, or already rebuilding"));
            return 0;
        }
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
        DEEPEN.clear();
        for (int x = site.cx() - 2 * DungeonSite.REACH >> 4; x <= site.cx() + 2 * DungeonSite.REACH >> 4; x++) {
            for (int z = site.cz() - 2 * DungeonSite.REACH >> 4; z <= site.cz() + 2 * DungeonSite.REACH >> 4; z++) {
                final var chunk = new net.minecraft.world.level.ChunkPos(x, z);
                if (team.useless.therift.dimension.dungeon.DungeonRebuild.deep(site, chunk)) {
                    DEEPEN.add(chunk);
                }
            }
        }
        final java.util.Set<net.minecraft.world.level.ChunkPos> needed = new java.util.LinkedHashSet<>(RAISE);
        needed.addAll(DEEPEN);
        // walls at the edge look at the neighbouring chunk
        REBUILD.forEach(c -> net.minecraft.world.level.ChunkPos.rangeClosed(c, 1).forEach(needed::add));
        NEEDED.clear();
        NEEDED.addAll(needed);
        world = level;
        begun = false;
        rebuilt = site;
        JOIN.clear();
        joins = REBUILD.size();
        started = System.currentTimeMillis();
        source.sendSuccess(() -> Component.literal("Rebuilding the dungeon at " + site.cx() + " " + site.cz() + ", about "
                + (REBUILD.size() + RAISE.size() + DEEPEN.size() / 2) / 10 + " s"), true);
        return 1;
    }

    static int generate(CommandContext<CommandSourceStack> ctx) {
        final DungeonSite site = closest(BlockPos.containing(ctx.getSource().getPosition()));
        if (isReef(ctx.getSource(), site)) {
            return ReefCommands.generate(ctx);
        }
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

    /**
     * Requests the chunks of the work site, a few at a time; they are generated on the side, the server keeps going.
     */
    private static boolean loaded(ServerLevel level) {
        COMING.removeIf(c -> level.getChunkSource().getChunkNow(c.x, c.z) != null);
        while (COMING.size() < AT_ONCE && !NEEDED.isEmpty()) {
            final var c = NEEDED.poll();
            level.getChunkSource().addRegionTicket(TICKET, c, 0, c);
            ASKED.add(c);
            COMING.add(c);
        }
        return COMING.isEmpty() && NEEDED.isEmpty();
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        final ServerLevel level = event.getServer().getLevel(RiftWorld.LEVEL);
        if (world != null && world != level) {
            // another save opened meanwhile: the work site was for the previous one
            java.util.List.of(RAISE, DEEPEN, REBUILD, NEEDED).forEach(ArrayDeque::clear);
            java.util.List.of(ASKED, COMING, JOIN).forEach(java.util.List::clear);
            world = null;
        }
        if (world != null && !loaded(level)) {
            return;
        }
        if (world != null && !begun) {
            begun = true;
            team.useless.therift.dimension.dungeon.DungeonRebuild.begin(level, rebuilt);
        } else if (!RAISE.isEmpty() && level != null) {
            team.useless.therift.dimension.dungeon.DungeonRebuild.raise(level, rebuilt, RAISE.poll());
        } else if (!DEEPEN.isEmpty() && level != null) {
            for (int k = 0; k < 2 && !DEEPEN.isEmpty(); k++) {
                team.useless.therift.dimension.dungeon.DungeonRebuild.deepen(level, rebuilt, DEEPEN.poll());
            }
        } else if (!REBUILD.isEmpty() && level != null) {
            final var chunk = REBUILD.poll();
            if (JOIN.size() < joins) {
                team.useless.therift.dimension.dungeon.DungeonRebuild.chunk(level, rebuilt, chunk);
                JOIN.add(chunk);
                if (JOIN.size() == joins) {
                    REBUILD.addAll(JOIN);
                }
            } else {
                team.useless.therift.dimension.dungeon.DungeonRebuild.join(level, rebuilt, chunk);
            }
            if (REBUILD.isEmpty()) {
                ASKED.forEach(c -> level.getChunkSource().removeRegionTicket(TICKET, c, 0, c));
                ASKED.clear();
                world = null;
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
