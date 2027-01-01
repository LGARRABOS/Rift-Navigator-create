package team.useless.therift.dimension.town;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.world.CrashIsland;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The challenge of the sky, part of the end-game quest of the town (the team, January 1st, 2027): Anton Sorel hangs in a cage under a high islet, off the
 * starting island. Stepping rocks lead up to it, out of reach of a jump: grapple and glider. The game builds all of it in empty air once the captain is
 * free, in any world, explored or not; nothing that stands is ever replaced.
 */
final class SkyCage {
    static final String WHO = "sorel";
    /** Rocks from the shore to the islet; steps outwards, upwards and sideways. The grapple reaches 50 blocks. */
    private static final int ROCKS = 5, OUT = 25, UP = 12, ASIDE = 9, FIRST = 20;
    private static final int RADIUS = 8, ROPE = 5, ANGLES = 24;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_sky_cage", java.util.Comparator.comparingLong(ChunkPos::toLong), 100);

    /** A way up: the rocks in order, then the islet, by the middle of their top. */
    private record Way(List<BlockPos> tops) {
        BlockPos islet() {
            return tops.getLast();
        }
    }

    @Nullable
    private static CompletableFuture<List<Way>> search;
    private static int tried;
    private static final Map<String, BlockState> STATES = new HashMap<>();

    private SkyCage() {
    }

    static void clear() {
        search = null;
        tried = 0;
    }

    /** For the compass; {@code null} while it is not built. */
    @Nullable
    static BlockPos place(ServerLevel level) {
        final TownData data = TownData.get(level);
        return data.cage;
    }

    static void tick(ServerLevel level, TownData data) {
        if (level.getGameTime() % 20 != 11 || !Captives.isQuestOn(level) || Captives.isFree(level, WHO)) {
            return;
        }
        if (data.cage == null) {
            build(level, data);
            return;
        }
        // middle of its floor
        final BlockPos spot = data.cage;
        if (!level.hasNearbyAlivePlayer(spot.getX(), spot.getY(), spot.getZ(), 90)) {
            return;
        }
        // put back after a reset of the town
        bars(level, spot, Blocks.AIR.defaultBlockState(), b("brass_grate"));
        Captives.hold(level, WHO, spot, Direction.SOUTH);
        for (ServerPlayer player : level.players()) {
            final Vec3 at = player.position().subtract(Vec3.atBottomCenterOf(spot));
            if (player.isAlive() && !player.isSpectator() && Math.abs(at.x) < 4 && Math.abs(at.z) < 4 && at.y > -1 && at.y < 6) {
                bars(level, spot, b("brass_grate"), Blocks.AIR.defaultBlockState());
                level.playSound(null, spot, SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 2f, 0.8f);
                Captives.release(level, WHO, spot, Direction.SOUTH, Vec3.atBottomCenterOf(spot.offset(0, 0, 3)));
                return;
            }
        }
    }

    /** The side that opens. */
    private static void bars(ServerLevel level, BlockPos spot, BlockState from, BlockState to) {
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) {
                if (level.getBlockState(spot.offset(x, y, 2)).is(from.getBlock())) {
                    level.setBlock(spot.offset(x, y, 2), to, Block.UPDATE_ALL);
                }
            }
        }
    }

    // ------------------------------------------------------------------ where

    private static void build(ServerLevel level, TownData data) {
        if (search == null) {
            final var manager = level.getStructureManager();
            final long seed = level.getSeed();
            search = CompletableFuture.supplyAsync(() -> ways((x, z) -> CrashIsland.islandTop(manager, x, z), seed), net.minecraft.Util.backgroundExecutor());
            return;
        }
        if (!search.isDone()) {
            return;
        }
        final List<Way> ways = search.join();
        if (tried >= ways.size()) {
            return;
        }
        final Way way = ways.get(tried);
        boolean ready = true;
        for (BlockPos top : way.tops) {
            final ChunkPos chunk = new ChunkPos(top);
            level.getChunkSource().addRegionTicket(TICKET, chunk, 3, chunk);
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    ready &= RiftWorld.settled(level, chunk.x + i, chunk.z + j);
                }
            }
        }
        if (!ready) {
            return;
        }
        final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        final BlockPos spot = draw(way, level.getSeed(), blocks);
        if (!free(level, way)) {
            tried++;
            return;
        }
        blocks.forEach((pos, state) -> {
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        data.cage = spot;
        data.setDirty();
        TheRift.LOGGER.info("Cage of {} hung at {}, {} blocks, rocks {}", WHO, spot.toShortString(), blocks.size(), way.tops);
    }

    /** Empty air all around each rock, and around the islet and its cage. */
    private static boolean free(ServerLevel level, Way way) {
        for (BlockPos top : way.tops) {
            final boolean islet = top == way.islet();
            final int wide = islet ? RADIUS + 5 : 7, low = islet ? 28 : 9;
            for (BlockPos p : BlockPos.betweenClosed(top.offset(-wide, -low, -wide), top.offset(wide, 8, wide))) {
                if (!level.getBlockState(p).isAir()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** All around the village, the side of its port first. */
    private static List<Way> ways(java.util.function.IntBinaryOperator tops, long seed) {
        final RandomSource random = RandomSource.create(seed ^ 0x50AE1L);
        final List<Way> out = new ArrayList<>();
        final BlockPos from = RiftWorld.VILLAGE;
        for (int k = 0; k < ANGLES; k++) {
            final double angle = (k % 2 == 0 ? k : -k - 1) * Math.PI / ANGLES, dx = Math.cos(angle), dz = Math.sin(angle);
            int shore = 0, high = 0;
            for (int d = 30; d < 420; d++) {
                final int top = tops.applyAsInt(from.getX() + (int) Math.round(dx * d), from.getZ() + (int) Math.round(dz * d));
                if (top > 40) {
                    shore = d;
                    high = top;
                }
            }
            if (shore == 0) {
                continue;
            }
            final List<BlockPos> way = new ArrayList<>();
            final int side = random.nextBoolean() ? 1 : -1;
            for (int i = 0; i <= ROCKS; i++) {
                final double d = shore + FIRST + i * OUT + (i == ROCKS ? 6 : 0), aside = i == ROCKS ? 0 : side * (i % 2 == 0 ? ASIDE : -ASIDE);
                final int y = high + 8 + i * UP + (i == ROCKS ? 14 : random.nextInt(4));
                way.add(BlockPos.containing(from.getX() + dx * d - dz * aside, Math.min(y, 236), from.getZ() + dz * d + dx * aside));
            }
            out.add(new Way(way));
        }
        return out;
    }

    // ------------------------------------------------------------------ what

    private static BlockState b(String id) {
        return STATES.computeIfAbsent(id, key -> {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), TheRift.MOD_ID + ":" + key, false).blockState();
            } catch (CommandSyntaxException e) {
                TheRift.LOGGER.error("Sky cage: unknown block {}", key, e);
                return Blocks.AIR.defaultBlockState();
            }
        });
    }

    /** Fills the map; gives the middle of the floor of the cage, where he stands. */
    private static BlockPos draw(Way way, long seed, Map<BlockPos, BlockState> out) {
        final RandomSource random = RandomSource.create(seed ^ 0xCA6EL);
        for (BlockPos top : way.tops) {
            final boolean islet = top == way.islet();
            rock(top, islet ? RADIUS : 3.2 + random.nextDouble(), islet ? 11 : 5 + random.nextInt(2), random, out);
        }
        final BlockPos top = way.islet();
        // four ropes, from the rock to the corners of the roof
        final BlockPos roof = top.offset(0, -11 - ROPE, 0);
        for (int[] c : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}, {0, 0}}) {
            for (BlockPos p = roof.offset(c[0], 1, c[1]); p.getY() < top.getY() && !out.containsKey(p); p = p.above()) {
                out.put(p, b("rigging_rope[axis=y]"));
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                final int far = Math.max(Math.abs(x), Math.abs(z));
                final boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                if (!corner) {
                    out.put(roof.offset(x, 0, z), b(far == 3 ? "violet_airship_canvas" : "dusk_planks"));
                    out.put(roof.offset(x, -5, z), b(far == 3 ? "brass_hull_plating" : "dusk_planks"));
                }
                if (far == 2) {
                    for (int y = -4; y < 0; y++) {
                        out.put(roof.offset(x, y, z), b(Math.abs(x) == 2 && Math.abs(z) == 2 || y == -1 ? "brass_hull_plating" : "brass_grate"));
                    }
                }
            }
        }
        out.put(roof.below(), b("rift_lantern[hanging=true]"));
        out.put(roof.offset(-1, -4, -1), b("castaway_stool"));
        out.put(roof.offset(1, -4, -1), b("castaway_crate"));
        return roof.offset(0, -4, 0);
    }

    /** Grass on top, a broken cone below. */
    private static void rock(BlockPos top, double radius, int depth, RandomSource random, Map<BlockPos, BlockState> out) {
        final double a = random.nextDouble() * 6.28, b = random.nextDouble() * 6.28;
        final int reach = (int) Math.ceil(radius) + 2;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                final double turn = Math.atan2(z, x), edge = radius * (1 + 0.14 * Math.sin(3 * turn + a) + 0.09 * Math.sin(5 * turn + b)), d = Math.hypot(x, z);
                if (d > edge) {
                    continue;
                }
                final double t = d / edge;
                final int down = (int) Math.round(depth * (1 - t * t) * (0.75 + 0.25 * Math.sin(x * 1.7 + a) * Math.cos(z * 1.3 + b))) + 1;
                for (int y = 0; y < Math.max(down, d < 3 && radius > 6 ? depth : 1); y++) {
                    out.put(top.offset(x, -y, z), b(y == 0 ? "rift_grass_block" : y == 1 ? "rift_dirt" : (x * 7 + y * 5 + z * 3) % 9 == 0 ? "mossy_riftstone" : "riftstone"));
                }
                if (t < 0.85 && random.nextInt(5) == 0) {
                    out.put(top.offset(x, 1, z), b("rift_short_grass"));
                }
            }
        }
    }
}
