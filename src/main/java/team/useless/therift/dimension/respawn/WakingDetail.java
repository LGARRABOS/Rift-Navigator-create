package team.useless.therift.dimension.respawn;

import com.mojang.serialization.Codec;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.WakingStoneContent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntFunction;
import java.util.zip.CRC32;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Terrain of the waking map seen up close (asked by the team, 29 December 2026: the same detail everywhere as in the village): the top of each column of blocks,
 * its material ({@link WakingMatter}) and its height. Surveyed at the same time as {@link WakingChart}, shared by the world; each player receives only the
 * chunks they have seen, and only the tiles their map shows.
 * <p> One tile = 128 x 128 blocks: a plane of materials, then a plane of heights. One file per 512-block sheet, kept compressed in memory. A place visited
 * before this survey is read again from the saved chunks, off the server thread, the first time it is looked at.
 */
public final class WakingDetail {
    public static final int PLATE = 128, AREA = PLATE * PLATE;
    private static final int CHUNKS = PLATE / 16, SIDE = WakingChart.SHEET * WakingChart.CELL / PLATE;
    /** Tiles sent per tick and per player; tiles read back from disk at once. */
    private static final int PER_TICK = 4, READING = 2;
    private static final Codec<PalettedContainer<BlockState>> STATES = PalettedContainer.codecRW(Block.BLOCK_STATE_REGISTRY, BlockState.CODEC,
            PalettedContainer.Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState());
    private static final Map<ServerPlayer, ArrayDeque<WakingDetailPayload.Wanted>> ASKED = new WeakHashMap<>(), BEHIND = new WeakHashMap<>();
    private static int reading;

    private WakingDetail() {
    }

    /** A sheet: sixteen tiles. */
    private static final class Sheet extends SavedData {
        final byte[][] packed = new byte[SIDE * SIDE][];
        /** Tiles changed since the last save, uncompressed. */
        final Map<Integer, byte[]> open = new HashMap<>();
        /** One bit per chunk: surveyed, and those already looked for on disk. */
        final long[] known = new long[SIDE * SIDE], tried = new long[SIDE * SIDE];

        static Sheet get(ServerLevel level, int x, int z) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Sheet::new, (tag, registries) -> {
                final Sheet data = new Sheet();
                final long[] known = tag.getLongArray("known");
                for (int i = 0; i < data.packed.length && i < known.length; i++) {
                    final byte[] plate = tag.getByteArray(Integer.toString(i));
                    if (plate.length > 0) {
                        data.packed[i] = plate;
                        data.known[i] = known[i];
                    }
                }
                return data;
            }, null), "therift_waking_detail_" + x + "_" + z);
        }

        /** Sheet containing this tile. */
        static Sheet of(ServerLevel level, long plate) {
            return get(level, Math.floorDiv(ChunkPos.getX(plate), SIDE), Math.floorDiv(ChunkPos.getZ(plate), SIDE));
        }

        void put(ChunkPos at, byte[] columns) {
            final int p = plate(at.x, at.z);
            final byte[] raw = open.computeIfAbsent(p, key -> {
                final byte[] before = packed[key] == null ? null : inflate(packed[key]);
                return before == null ? new byte[AREA * 2] : before;
            });
            final int from = Math.floorMod(at.z, CHUNKS) * 16 * PLATE + Math.floorMod(at.x, CHUNKS) * 16;
            boolean changed = (known[p] & bit(at.x, at.z)) == 0;
            for (int z = 0; z < 16; z++) {
                for (int plane = 0; plane < 2; plane++) {
                    final int to = plane * AREA + from + z * PLATE, start = plane * 256 + z * 16;
                    if (!Arrays.equals(raw, to, to + 16, columns, start, start + 16)) {
                        System.arraycopy(columns, start, raw, to, 16);
                        changed = true;
                    }
                }
            }
            known[p] |= bit(at.x, at.z);
            if (changed) {
                setDirty();
            }
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            open.forEach((p, raw) -> packed[p] = WakingChart.deflate(raw));
            open.clear();
            tag.putLongArray("known", known.clone());
            for (int i = 0; i < packed.length; i++) {
                if (packed[i] != null) {
                    tag.putByteArray(Integer.toString(i), packed[i]);
                }
            }
            return tag;
        }
    }

    private static int plate(int chunkX, int chunkZ) {
        return Math.floorMod(Math.floorDiv(chunkZ, CHUNKS), SIDE) * SIDE + Math.floorMod(Math.floorDiv(chunkX, CHUNKS), SIDE);
    }

    private static long bit(int chunkX, int chunkZ) {
        return 1L << Math.floorMod(chunkZ, CHUNKS) * CHUNKS + Math.floorMod(chunkX, CHUNKS);
    }

    @Nullable
    public static byte[] inflate(byte[] packed) {
        return WakingChart.inflate(packed, AREA * 2);
    }

    /** Never 0, which means "nothing". */
    public static int print(byte[] raw) {
        final CRC32 crc = new CRC32();
        crc.update(raw);
        return (int) crc.getValue() | 1;
    }

    // --- survey ------------------------------------------------------------------------------------------------------

    static boolean has(ServerLevel level, int chunkX, int chunkZ) {
        final Sheet sheet = Sheet.get(level, Math.floorDiv(chunkX, CHUNKS * SIDE), Math.floorDiv(chunkZ, CHUNKS * SIDE));
        return (sheet.known[plate(chunkX, chunkZ)] & bit(chunkX, chunkZ)) != 0;
    }

    static void draw(ServerLevel level, LevelChunk chunk) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        put(level, chunk.getPos(), columns(level, i -> chunk.getHeight(Heightmap.Types.WORLD_SURFACE, i & 15, i >> 4),
                (i, y) -> chunk.getBlockState(pos.set(x0 + (i & 15), y, z0 + (i >> 4)))));
    }

    private static void put(ServerLevel level, ChunkPos at, byte[] columns) {
        Sheet.get(level, Math.floorDiv(at.x, CHUNKS * SIDE), Math.floorDiv(at.z, CHUNKS * SIDE)).put(at, columns);
    }

    @FunctionalInterface
    private interface Column {
        BlockState at(int column, int y);
    }

    /** 256 materials, then 256 heights. */
    private static byte[] columns(ServerLevel level, IntFunction<Integer> top, Column blocks) {
        final byte[] out = new byte[512];
        final int bottom = level.getMinBuildHeight();
        for (int i = 0; i < 256; i++) {
            int y = top.apply(i);
            byte code = WakingMatter.VOID;
            while (y >= bottom && (code = WakingMatter.code(blocks.at(i, y))) == WakingMatter.VOID) {
                y--;
            }
            out[i] = code;
            out[256 + i] = code == WakingMatter.VOID ? 0 : WakingChart.height(level, y);
        }
        return out;
    }

    /** From a saved chunk; {@code null} if it is not finished. */
    @Nullable
    private static byte[] columns(ServerLevel level, CompoundTag tag) {
        final long[] heights = tag.getCompound("Heightmaps").getLongArray("WORLD_SURFACE");
        final int bits = net.minecraft.util.Mth.ceillog2(level.getHeight() + 1), bottom = level.getMinBuildHeight();
        if (!tag.getString("Status").endsWith("full") || heights.length != (256 + 64 / bits - 1) / (64 / bits)) {
            return null;
        }
        final SimpleBitStorage tops = new SimpleBitStorage(bits, 256, heights);
        final Map<Integer, CompoundTag> sections = new HashMap<>();
        for (Tag one : tag.getList("sections", Tag.TAG_COMPOUND)) {
            sections.put((int) ((CompoundTag) one).getByte("Y"), ((CompoundTag) one).getCompound("block_states"));
        }
        final Map<Integer, PalettedContainer<BlockState>> blocks = new HashMap<>();
        return columns(level, i -> tops.get(i) + bottom - 1, (i, y) -> {
            final PalettedContainer<BlockState> section = blocks.computeIfAbsent(y >> 4, key -> STATES.parse(NbtOps.INSTANCE, sections.getOrDefault(key, new CompoundTag()))
                    .result().orElseGet(() -> new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(), PalettedContainer.Strategy.SECTION_STATES)));
            return section.get(i & 15, y & 15, i >> 4);
        });
    }

    // --- sending
    // -------------------------------------------------------------------------------------------------------

    public static void asked(ServerPlayer player, WakingDetailPayload.Ask ask) {
        final ArrayDeque<WakingDetailPayload.Wanted> queue = ASKED.computeIfAbsent(player, key -> new ArrayDeque<>());
        if (queue.size() < 2 * WakingDetailPayload.Ask.MOST && WakingMapItem.carries(player)) {
            queue.addAll(ask.plates());
        }
    }

    /** Every tick. */
    static void tick(ServerPlayer player) {
        final ArrayDeque<WakingDetailPayload.Wanted> queue = ASKED.get(player), behind = BEHIND.get(player);
        for (int i = 0; queue != null && i < PER_TICK && !queue.isEmpty(); i++) {
            final WakingDetailPayload.Wanted wanted = queue.poll();
            send(player, wanted);
            if (missing(player.serverLevel(), player, wanted.plate()) != 0) {
                BEHIND.computeIfAbsent(player, key -> new ArrayDeque<>()).add(wanted);
            }
        }
        while (behind != null && reading < READING && !behind.isEmpty()) {
            read(player, behind.poll());
        }
    }

    /** Chunks of a tile this player has seen. */
    private static long seen(ServerPlayer player, long plate) {
        final int px = ChunkPos.getX(plate), pz = ChunkPos.getZ(plate);
        final byte[] mask = player.getData(WakingStoneContent.SEEN).getCompound(player.level().dimension().location().toString())
                .getByteArray(Long.toString(ChunkPos.asLong(Math.floorDiv(px, SIDE), Math.floorDiv(pz, SIDE))));
        final int all = CHUNKS * SIDE;
        long out = 0;
        for (int i = 0; mask.length == all * all / 8 && i < 64; i++) {
            final int bit = (Math.floorMod(pz, SIDE) * CHUNKS + i / CHUNKS) * all + Math.floorMod(px, SIDE) * CHUNKS + i % CHUNKS;
            out |= (long) (mask[bit >> 3] >> (bit & 7) & 1) << i;
        }
        return out;
    }

    private static int rank(long plate) {
        return Math.floorMod(ChunkPos.getZ(plate), SIDE) * SIDE + Math.floorMod(ChunkPos.getX(plate), SIDE);
    }

    private static long missing(ServerLevel level, ServerPlayer player, long plate) {
        final Sheet sheet = Sheet.of(level, plate);
        return seen(player, plate) & ~sheet.known[rank(plate)] & ~sheet.tried[rank(plate)];
    }

    private static void send(ServerPlayer player, WakingDetailPayload.Wanted wanted) {
        final Sheet sheet = Sheet.of(player.serverLevel(), wanted.plate());
        final int p = rank(wanted.plate());
        final long mask = seen(player, wanted.plate()) & sheet.known[p];
        if (mask == 0) {
            return;
        }
        final byte[] open = sheet.open.containsKey(p) ? sheet.open.get(p).clone() : null, packed = sheet.packed[p];
        final ResourceLocation world = player.level().dimension().location();
        CompletableFuture.supplyAsync(() -> {
            final byte[] raw = open != null ? open : inflate(packed);
            if (raw == null) {
                return null;
            }
            for (int i = 0; i < 64; i++) {
                for (int z = 0; (mask >> i & 1) == 0 && z < 16; z++) {
                    final int from = (i / CHUNKS * 16 + z) * PLATE + i % CHUNKS * 16;
                    Arrays.fill(raw, from, from + 16, (byte) 0);
                    Arrays.fill(raw, AREA + from, AREA + from + 16, (byte) 0);
                }
            }
            return print(raw) == wanted.print() ? null : new WakingDetailPayload(world, wanted.plate(), WakingChart.deflate(raw));
        }, Util.backgroundExecutor()).thenAcceptAsync(payload -> {
            if (payload != null && !player.hasDisconnected()) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }, player.server);
    }

    /** Surveys what this player had seen before the map had this detail, then sends it to them. */
    private static void read(ServerPlayer player, WakingDetailPayload.Wanted wanted) {
        final ServerLevel level = player.serverLevel();
        final long plate = wanted.plate(), missing = missing(level, player, plate);
        if (missing == 0) {
            return;
        }
        final List<CompletableFuture<?>> work = new ArrayList<>();
        final Map<ChunkPos, byte[]> found = new java.util.concurrent.ConcurrentHashMap<>();
        Sheet.of(level, plate).tried[rank(plate)] |= missing;
        for (int i = 0; i < 64; i++) {
            if ((missing >> i & 1) == 0) {
                continue;
            }
            final ChunkPos at = new ChunkPos(ChunkPos.getX(plate) * CHUNKS + i % CHUNKS, ChunkPos.getZ(plate) * CHUNKS + i / CHUNKS);
            final LevelChunk loaded = level.getChunkSource().getChunkNow(at.x, at.z);
            if (loaded != null) {
                draw(level, loaded);
                continue;
            }
            work.add(level.getChunkSource().chunkMap.read(at).thenAcceptAsync(tag -> tag.map(one -> columns(level, one)).ifPresent(one -> found.put(at, one)),
                    Util.backgroundExecutor()));
        }
        reading++;
        CompletableFuture.allOf(work.toArray(CompletableFuture[]::new)).whenCompleteAsync((done, error) -> {
            reading--;
            if (error != null) {
                TheRift.LOGGER.warn("Carte des eveils : terrain sauvegarde illisible", error);
            }
            found.forEach((at, one) -> {
                if (!has(level, at.x, at.z)) {
                    put(level, at, one);
                }
            });
            if (!player.hasDisconnected() && player.level() == level) {
                send(player, wanted);
            }
        }, level.getServer());
    }

    static void stop() {
        ASKED.clear();
        BEHIND.clear();
        reading = 0;
    }
}
