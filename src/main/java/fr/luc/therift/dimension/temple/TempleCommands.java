package fr.luc.therift.dimension.temple;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.CrashIsland;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** {@code /rift temple} : etat du temple ; {@code build} le pose, avec la forge du village, sur une ile de crash generee avant lui ; {@code reset} recommence tout. */
public final class TempleCommands {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_temple", Comparator.comparingLong(ChunkPos::toLong));
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, AT_ONCE = 12;
    private static final int W = RiftWorld.ISLAND_SX, D = RiftWorld.ISLAND_SZ;

    private static final ArrayDeque<ChunkPos> TODO = new ArrayDeque<>(), ASKED = new ArrayDeque<>();
    private static byte[] changed;
    private static ServerLevel world;
    private static long started;

    private TempleCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("temple").executes(TempleCommands::status)
                .then(Commands.literal("build").executes(TempleCommands::build))
                .then(Commands.literal("check").executes(ctx -> say(ctx, TempleScene.check(rift(ctx)))))
                .then(Commands.literal("visit").executes(ctx -> {
                    final BlockPos to = TempleLayout.get().entrance;
                    ctx.getSource().getPlayerOrException().teleportTo(rift(ctx), to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 180, 0);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    Temple.reset(rift(ctx));
                    return say(ctx, "Temple reset (chests are not refilled)");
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

    private static boolean isChanged(int x, int y, int z) {
        if (x < 0 || z < 0 || x >= W || z >= D || y < 0) {
            return false;
        }
        final int i = (y * D + z) * W + x;
        return i >> 3 < changed.length && (changed[i >> 3] >> (i & 7) & 1) != 0;
    }

    private static int build(CommandContext<CommandSourceStack> ctx) {
        if (world != null) {
            ctx.getSource().sendFailure(Component.literal("Already building"));
            return 0;
        }
        changed = TempleLayout.unzip("changed.bits.gz");
        final Set<Long> chunks = new HashSet<>();
        final BlockPos o = RiftWorld.ISLAND_ORIGIN;
        for (int i = 0; i < changed.length * 8; i++) {
            if (changed[i >> 3] == 0) {
                i |= 7;
            } else if ((changed[i >> 3] >> (i & 7) & 1) != 0) {
                chunks.add(ChunkPos.asLong(o.getX() + i % W >> 4, o.getZ() + i / W % D >> 4));
            }
        }
        // tuile par tuile : un gabarit a la fois en memoire
        final List<ChunkPos> order = new ArrayList<>(chunks.stream().map(ChunkPos::new).toList());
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
            world = null;
            return;
        }
        while (ASKED.size() < AT_ONCE && !TODO.isEmpty()) {
            final ChunkPos c = TODO.poll();
            world.getChunkSource().addRegionTicket(TICKET, c, 1, c);
            ASKED.add(c);
        }
        final ChunkPos c = ASKED.peek();
        if (c != null) {
            if (world.getChunkSource().getChunkNow(c.x, c.z) != null) {
                chunk(world, c);
                world.getChunkSource().removeRegionTicket(TICKET, c, 1, c);
                ASKED.poll();
            }
            return;
        }
        changed = null;
        world = null;
        TheRift.LOGGER.info("Temple pose en {} s", (System.currentTimeMillis() - started) / 1000);
        event.getServer().getPlayerList().broadcastSystemMessage(Component.literal("Temple built"), false);
    }

    /** Ne garde du gabarit que les cases du temple et de la forge. */
    private static final class Mask extends StructureProcessor {
        @Override
        public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos a, BlockPos b, StructureTemplate.StructureBlockInfo raw,
                                                                 StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
            final BlockPos p = info.pos().subtract(RiftWorld.ISLAND_ORIGIN);
            return isChanged(p.getX(), p.getY(), p.getZ()) && !info.state().is(Blocks.STRUCTURE_BLOCK) ? info : null;
        }

        @Override
        protected StructureProcessorType<?> getType() {
            return StructureProcessorType.BLOCK_IGNORE;
        }
    }

    private static void chunk(ServerLevel level, ChunkPos c) {
        final BlockPos o = RiftWorld.ISLAND_ORIGIN;
        final List<BlockPos> cells = new ArrayList<>();
        for (int y = 0; y * D * W < changed.length * 8; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    final BlockPos p = new BlockPos(c.getMinBlockX() + x, o.getY() + y, c.getMinBlockZ() + z);
                    if (isChanged(p.getX() - o.getX(), y, p.getZ() - o.getZ())) {
                        cells.add(p);
                    }
                }
            }
        }
        // d'abord du vide, puis le gabarit : l'air n'y est pas ecrit
        final BlockState air = Blocks.AIR.defaultBlockState();
        for (int i = cells.size() - 1; i >= 0; i--) {
            level.setBlock(cells.get(i), air, STILL);
        }
        final int i = tile(c.getMinBlockX(), o.getX()), j = tile(c.getMinBlockZ(), o.getZ());
        final StructureTemplate template = CrashIsland.tileForGeneration(level.getStructureManager(), i, j);
        if (template == null) {
            return;
        }
        final BlockPos at = o.offset(i * CrashIsland.TILE, 0, j * CrashIsland.TILE);
        template.placeInWorld(level, at, at, new StructurePlaceSettings().setKnownShape(true).setIgnoreEntities(true).addProcessor(new Mask())
                .setBoundingBox(new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(),
                        c.getMaxBlockZ())), level.random, STILL);
        for (BlockPos p : cells) {
            final var fluid = level.getFluidState(p);
            if (!fluid.isEmpty()) {
                level.scheduleTick(p, fluid.getType(), 1);
            }
        }
        CrashIsland.chunkDone(i, j);
    }
}
