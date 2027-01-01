package team.useless.therift.dimension.temple;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.command.DimensionCommands;
import team.useless.therift.dimension.content.MachineContent;
import team.useless.therift.dimension.content.TempleContent;
import team.useless.therift.dimension.content.TerrainContent;
import team.useless.therift.dimension.invasion.Invasion;
import team.useless.therift.dimension.world.CrashIsland;
import team.useless.therift.dimension.world.RiftWorld;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * {@code /rift temple}: state of the temple; {@code renew} (level 2) makes it playable again, chests included, without touching the forge or the town; {@code build} places or updates it, with the village forge, on a crash island already generated, without touching
 * players' blocks; {@code reset} starts everything again.
 */
public final class TempleCommands {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_temple", Comparator.comparingLong(ChunkPos::toLong));
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, AT_ONCE = 12;
    private static final int W = RiftWorld.ISLAND_SX, D = RiftWorld.ISLAND_SZ;

    /** Plants that grow by themselves, and grates that the old temple opened or placed while running. */
    private static final Set<String> GROWN = Set.of("hanging_roots", "hanging_roots_plant", "rift_ivy", "brass_grate");
    /** Blocks of a micro-island of this region. */
    private static final Set<String> ISLET = Set.of("riftstone", "mossy_riftstone", "rift_dirt", "rift_grass_block", "rift_log", "rift_leaves", "rift_ivy",
            "hanging_roots", "hanging_roots_plant", "glow_mushroom");
    /** Second pass: the water that was flowing has no source any more, it must be told so. */
    private static final Set<ChunkPos> WET = new LinkedHashSet<>();
    private static final ArrayDeque<ChunkPos> TODO = new ArrayDeque<>(), ASKED = new ArrayDeque<>();
    /** Cells to change, per chunk: place in the island, then the blocks it could have in earlier versions. */
    private static Map<Long, List<Cell>> changes = Map.of();
    private static final Map<Long, CompletableFuture<StructureTemplate>> TILES = new HashMap<>();
    private static int replaced, kept;

    private record Cell(int index, Block[] were) {
    }
    private static ServerLevel world;
    private static long started;

    private TempleCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("temple").executes(TempleCommands::status)
                .then(Commands.literal("build").requires(DimensionCommands::debug).executes(TempleCommands::build))
                .then(Commands.literal("check").requires(DimensionCommands::debug).executes(ctx -> say(ctx, TempleScene.check(rift(ctx)))))
                .then(Commands.literal("visit").requires(DimensionCommands::debug).executes(ctx -> {
                    final BlockPos to = TempleLayout.get().entrance;
                    ctx.getSource().getPlayerOrException().teleportTo(rift(ctx), to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 180, 0);
                    return 1;
                }))
                .then(Commands.literal("renew").executes(ctx -> {
                    TempleRenewal.renew(rift(ctx));
                    return say(ctx, "Temple renewed: trials closed, chests refilled; the village forge and the town stay as they are");
                }))
                .then(Commands.literal("reset").requires(DimensionCommands::debug).executes(ctx -> {
                    Temple.reset(rift(ctx));
                    rift(ctx).players().forEach(player -> player.setData(TempleContent.DONE, false));
                    // the town is reborn from the forge: it starts again with it
                    Invasion.reset(rift(ctx));
                    return say(ctx, "Temple, town and invasions reset (chests are not refilled)");
                }));
    }

    private static ServerLevel rift(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getServer().getLevel(RiftWorld.LEVEL);
    }

    private static int say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        final TempleLayout plan = TempleLayout.get();
        return say(ctx, "Entrance " + plan.entrance.toShortString() + ", forge " + plan.forge.toShortString() + "; " + Temple.status(rift(ctx)));
    }

    /** Reads {@code update.bin.gz}, written by {@code tools/temple_update.js}. */
    private static Map<Long, List<Cell>> read() {
        final ByteBuffer in = ByteBuffer.wrap(TempleLayout.unzip("update.bin.gz"));
        final byte[] head = new byte[in.getInt()];
        in.get(head);
        final JsonObject o = JsonParser.parseString(new String(head, StandardCharsets.UTF_8)).getAsJsonObject();
        final List<Block> blocks = new ArrayList<>();
        o.getAsJsonArray("blocks").forEach(b -> blocks.add(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(b.getAsString()))));
        final int versions = o.get("versions").getAsInt(), size = W * D * o.getAsJsonArray("size").get(1).getAsInt();
        final byte[] bits = new byte[(size + 7) / 8];
        in.get(bits);
        final Map<Long, List<Cell>> out = new HashMap<>();
        final Map<String, Block[]> shared = new HashMap<>();
        final BlockPos origin = RiftWorld.ISLAND_ORIGIN;
        for (int i = 0; i < size; i++) {
            if (bits[i >> 3] == 0) {
                i |= 7;
            } else if ((bits[i >> 3] >> (i & 7) & 1) != 0) {
                final byte[] key = new byte[versions];
                in.get(key);
                out.computeIfAbsent(ChunkPos.asLong(origin.getX() + i % W >> 4, origin.getZ() + i / W % D >> 4), k -> new ArrayList<>())
                        .add(new Cell(i, shared.computeIfAbsent(new String(key, StandardCharsets.ISO_8859_1), k -> {
                            final Block[] were = new Block[versions];
                            for (int v = 0; v < versions; v++) {
                                were[v] = blocks.get(key[v] & 255);
                            }
                            return were;
                        })));
            }
        }
        return out;
    }

    private static BlockPos at(int index) {
        return RiftWorld.ISLAND_ORIGIN.offset(index % W, index / W / D, index / W % D);
    }

    /**
     * This block comes from the earlier island, or from the running temple (fires, conduits, doors, flowing water): it can be
     * replaced.
     */
    private static boolean ours(ServerLevel level, BlockPos pos, BlockState now, Cell cell) {
        if (now.isAir()) {
            return true;
        }
        if (now.getBlock() instanceof AbstractChestBlock && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest
                && chest.getLootTable() == null && !chest.isEmpty()) {
            return false;
        }
        final boolean soil = now.is(TerrainContent.RIFT_DIRT.get()) || now.is(TerrainContent.RIFT_GRASS_BLOCK.get());
        for (Block b : cell.were()) {
            // rift grass spreads to neighbouring dirt, or dies under a block
            if (now.is(b) || soil && (b == TerrainContent.RIFT_DIRT.get() || b == TerrainContent.RIFT_GRASS_BLOCK.get())) {
                return true;
            }
        }
        return GROWN.contains(BuiltInRegistries.BLOCK.getKey(now.getBlock()).getPath()) || now.getBlock() instanceof LiquidBlock || now.is(TempleContent.EMBER_CHANNEL.get()) || now.is(MachineContent.RIFT_CONDUIT_T2.get())
                || now.is(TempleContent.HEART_PLINTH.get());
    }

    private static int build(CommandContext<CommandSourceStack> ctx) {
        if (world != null) {
            ctx.getSource().sendFailure(Component.literal("Already building"));
            return 0;
        }
        changes = read();
        replaced = 0;
        kept = 0;
        final BlockPos o = RiftWorld.ISLAND_ORIGIN;
        // tile by tile: one template at a time in memory
        final List<ChunkPos> order = new ArrayList<>(changes.keySet().stream().map(ChunkPos::new).toList());
        order.sort(Comparator.<ChunkPos>comparingInt(c -> tile(c.getMinBlockX(), o.getX())).thenComparingInt(c -> tile(c.getMinBlockZ(), o.getZ())));
        TODO.addAll(order);
        world = rift(ctx);
        started = System.currentTimeMillis();
        return say(ctx, "Building the temple and the forge: " + order.size() + " chunks");
    }

    private static int tile(int at, int origin) {
        return Math.floorDiv(at - origin, CrashIsland.TILE);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (world == null) {
            return;
        }
        if (world != event.getServer().getLevel(RiftWorld.LEVEL)) {
            TODO.clear();
            ASKED.clear();
            WET.clear();
            TILES.clear();
            changes = Map.of();
            world = null;
            return;
        }
        while (ASKED.size() < AT_ONCE && !TODO.isEmpty()) {
            final ChunkPos c = TODO.poll();
            world.getChunkSource().addRegionTicket(TICKET, c, 1, c);
            ASKED.add(c);
            if (!changes.isEmpty()) {
                read(world, c);
            }
        }
        TILES.keySet().removeIf(k -> ASKED.stream().noneMatch(a -> tileKey(a) == k));
        final ChunkPos c = ASKED.peek();
        if (c != null) {
            if (RiftWorld.settled(world, c.x, c.z)) {
                if (changes.isEmpty()) {
                    drain(world, c);
                } else if (TILES.get(tileKey(c)).isDone()) {
                    chunk(world, c, TILES.get(tileKey(c)).join());
                } else {
                    return;
                }
                world.getChunkSource().removeRegionTicket(TICKET, c, 1, c);
                ASKED.poll();
            }
            return;
        }
        changes = Map.of();
        if (!WET.isEmpty()) {
            TODO.addAll(WET);
            WET.clear();
            return;
        }
        Temple.rebuilt();
        team.useless.therift.dimension.town.Town.again(world);
        world = null;
        TheRift.LOGGER.info("Temple pose en {} s : {} blocs changes, {} blocs de joueurs gardes", (System.currentTimeMillis() - started) / 1000, replaced, kept);
        event.getServer().getPlayerList().broadcastSystemMessage(Component.literal("Temple built"), false);
    }

    /** Keeps only the cells to change from the template. */
    private static final class Mask extends StructureProcessor {
        private final Set<BlockPos> cells;

        private Mask(Set<BlockPos> cells) {
            this.cells = cells;
        }

        @Override
        public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos a, BlockPos b, StructureTemplate.StructureBlockInfo raw,
                                                                 StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
            return cells.contains(info.pos()) && !info.state().is(Blocks.STRUCTURE_BLOCK) ? info : null;
        }

        @Override
        protected StructureProcessorType<?> getType() {
            return StructureProcessorType.BLOCK_IGNORE;
        }
    }

    /**
     * An island generated before the temple may have a micro-island where the mountain now rises: it would float in front of the face. A chunk
     * where a player has built is left intact.
     */
    private static void islets(ServerLevel level, ChunkPos c) {
        final BlockPos o = RiftWorld.ISLAND_ORIGIN;
        final List<BlockPos> found = new ArrayList<>();
        for (int x = c.getMinBlockX(); x <= c.getMaxBlockX(); x++) {
            for (int z = c.getMinBlockZ(); z <= c.getMaxBlockZ(); z++) {
                if (x < o.getX() + 140 || x > o.getX() + 256 || z < o.getZ() + 100 || z > o.getZ() + 262) {
                    continue;
                }
                for (int y = Math.max(o.getY(), CrashIsland.islandTop(level.getStructureManager(), x, z) + 1); y < level.getMaxBuildHeight(); y++) {
                    final BlockPos p = new BlockPos(x, y, z);
                    final BlockState now = level.getBlockState(p);
                    if (now.isAir()) {
                        continue;
                    }
                    if (!now.canBeReplaced() && !(now.getBlock() instanceof BushBlock) && !ISLET.contains(BuiltInRegistries.BLOCK.getKey(now.getBlock()).getPath())) {
                        return;
                    }
                    found.add(p);
                }
            }
        }
        final BlockState air = Blocks.AIR.defaultBlockState();
        found.reversed().forEach(p -> level.setBlock(p, air, STILL));
    }

    /** Secret islet to the west: the trees and grass nature had put there would grow through the ruin. */
    private static void wild(ServerLevel level, ChunkPos c) {
        final BlockPos o = RiftWorld.ISLAND_ORIGIN;
        final BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = Math.max(c.getMinBlockX(), o.getX() + 44); x <= Math.min(c.getMaxBlockX(), o.getX() + 82); x++) {
            for (int z = Math.max(c.getMinBlockZ(), o.getZ() + 132); z <= Math.min(c.getMaxBlockZ(), o.getZ() + 168); z++) {
                for (int y = o.getY() + 145; y > o.getY() + 118; y--) {
                    final BlockPos p = new BlockPos(x, y, z);
                    final BlockState now = level.getBlockState(p);
                    if (now.is(BlockTags.LOGS) || now.is(BlockTags.LEAVES) || now.getBlock() instanceof BushBlock) {
                        level.setBlock(p, air, STILL);
                    }
                }
            }
        }
    }

    private static void drain(ServerLevel level, ChunkPos c) {
        final int y0 = RiftWorld.ISLAND_ORIGIN.getY();
        for (BlockPos p : BlockPos.betweenClosed(c.getMinBlockX(), y0, c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight() - 1, c.getMaxBlockZ())) {
            final var fluid = level.getFluidState(p);
            if (!fluid.isEmpty() && !fluid.isSource()) {
                level.scheduleTick(p.immutable(), fluid.getType(), 1 + level.random.nextInt(10));
            }
        }
    }

    private static long tileKey(ChunkPos c) {
        return ChunkPos.asLong(tile(c.getMinBlockX(), RiftWorld.ISLAND_ORIGIN.getX()), tile(c.getMinBlockZ(), RiftWorld.ISLAND_ORIGIN.getZ()));
    }

    /** The tile of this chunk, and the height of the island above it, read on the side: the server goes on. */
    private static void read(ServerLevel level, ChunkPos c) {
        TILES.computeIfAbsent(tileKey(c), k -> CompletableFuture.supplyAsync(() -> {
            CrashIsland.islandTop(level.getStructureManager(), c.getMinBlockX(), c.getMinBlockZ());
            return CrashIsland.tileForGeneration(level.getStructureManager(), ChunkPos.getX(k), ChunkPos.getZ(k));
        }, Util.backgroundExecutor()));
    }

    private static void chunk(ServerLevel level, ChunkPos c, StructureTemplate template) {
        WET.add(c);
        wild(level, c);
        final BlockPos o = RiftWorld.ISLAND_ORIGIN;
        final Set<BlockPos> cells = new LinkedHashSet<>();
        for (Cell cell : changes.getOrDefault(c.toLong(), List.of()).reversed()) {
            final BlockPos p = at(cell.index());
            if (ours(level, p, level.getBlockState(p), cell)) {
                cells.add(p);
            } else {
                kept++;
            }
        }
        replaced += cells.size();
        // first emptiness, from top to bottom, then the template: air is not written in it
        final BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : cells) {
            // a chest never opened would roll its loot while disappearing
            if (level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity chest) {
                chest.setLootTable(null);
            }
            if (level.getBlockEntity(p) instanceof Clearable full) {
                full.clearContent();
            }
            level.setBlock(p, air, STILL);
        }
        final int i = tile(c.getMinBlockX(), o.getX()), j = tile(c.getMinBlockZ(), o.getZ());
        if (template == null) {
            return;
        }
        final BlockPos at = o.offset(i * CrashIsland.TILE, 0, j * CrashIsland.TILE);
        template.placeInWorld(level, at, at, new StructurePlaceSettings().setKnownShape(true).setIgnoreEntities(true).addProcessor(new Mask(cells))
                .setBoundingBox(new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(),
                        c.getMaxBlockZ())), level.random, STILL);
        islets(level, c);
        for (BlockPos p : cells) {
            final var fluid = level.getFluidState(p);
            if (!fluid.isEmpty()) {
                level.scheduleTick(p, fluid.getType(), 1);
            }
        }
        CrashIsland.chunkDone(i, j);
    }
}
