package team.useless.therift.dimension.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.abyss.AbyssDungeon;
import team.useless.therift.dimension.abyss.AbyssPlan;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /rift abyss build <centre>} places the abyss dungeon in an empty or flat world (heights of the plan kept), {@code check} looks for
 * blocks that would fall or connect differently, {@code visit <place>} takes you there. The game never generates it: it only exists in the
 * workshop until its trials and its boss are made, so placing it is refused in a normal world.
 */
final class AbyssCommands {
    private static final long SEED = 2026;
    private static boolean listening;
    private static Job job;
    private static BlockPos origin = BlockPos.ZERO;
    @Nullable
    private static ResourceKey<Level> where;

    private AbyssCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("abyss").requires(s -> s.hasPermission(4) && TheRift.testCommands())
                .then(Commands.literal("build").then(Commands.argument("center", BlockPosArgument.blockPos()).executes(ctx -> {
                    final BlockPos center = BlockPosArgument.getBlockPos(ctx, "center");
                    return start(ctx.getSource(), new BlockPos(center.getX(), 0, center.getZ()));
                })))
                .then(Commands.literal("check").executes(ctx -> start(ctx.getSource(), null)))
                .then(Commands.literal("visit").then(Commands.argument("place", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(AbyssDungeon.plan(SEED).stops.stream().map(AbyssPlan.Stop::id), b))
                        .executes(ctx -> visit(ctx.getSource(), StringArgumentType.getString(ctx, "place")))));
    }

    private static int visit(CommandSourceStack source, String id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        final ServerLevel level = where == null ? null : source.getServer().getLevel(where);
        if (level == null) {
            source.sendFailure(Component.literal("Build it first: /rift abyss build ~ ~ ~"));
            return 0;
        }
        for (AbyssPlan.Stop s : AbyssDungeon.plan(SEED).stops) {
            if (s.id().equals(id)) {
                source.getPlayerOrException().teleportTo(level, origin.getX() + s.pos().getX() + 0.5, s.pos().getY(), origin.getZ() + s.pos().getZ() + 0.5, s.yaw(), 0);
                source.sendSuccess(() -> Component.literal(s.en() + " : " + s.pos().toShortString()), false);
                return 1;
            }
        }
        source.sendFailure(Component.literal("Unknown place"));
        return 0;
    }

    private static int start(CommandSourceStack source, @Nullable BlockPos center) {
        final boolean check = center == null;
        final ServerLevel level = check ? where == null ? null : source.getServer().getLevel(where) : source.getLevel();
        if (level == null) {
            source.sendFailure(Component.literal("Build it first: /rift abyss build ~ ~ ~"));
            return 0;
        }
        final String owner = level.dimension().location().getNamespace();
        if (!check && !(level.getChunkSource().getGenerator() instanceof FlatLevelSource) && (owner.equals("minecraft") || owner.equals(TheRift.MOD_ID))) {
            source.sendFailure(Component.literal("Only in an empty or flat world: this dungeon is not part of the game yet"));
            return 0;
        }
        if (job != null) {
            source.sendFailure(Component.literal("Already working"));
            return 0;
        }
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
                if (job != null && job.step()) {
                    job = null;
                }
            });
        }
        if (!check) {
            origin = center;
            where = level.dimension();
        }
        job = new Job(source, level, check);
        source.sendSuccess(() -> Component.literal("Abyss dungeon: working"), true);
        return 1;
    }

    private static final class Job {
        private final CommandSourceStack source;
        private final ServerLevel level;
        private final boolean check;
        private final CompletableFuture<AbyssPlan> plan = CompletableFuture.supplyAsync(() -> AbyssDungeon.plan(SEED));
        private final Map<String, Integer> wrong = new TreeMap<>();
        private int column;
        private int blocks;

        Job(CommandSourceStack source, ServerLevel level, boolean check) {
            this.source = source;
            this.level = level;
            this.check = check;
        }

        boolean step() {
            if (!plan.isDone()) {
                return false;
            }
            final AbyssPlan p = plan.join();
            final long end = System.nanoTime() + 45_000_000L;
            final int wide = (AbyssPlan.SIZE_X + 15) / 16;
            final int count = wide * ((AbyssPlan.SIZE_Z + 15) / 16);
            while (column < count && System.nanoTime() < end) {
                final int x0 = AbyssPlan.MIN_X + column % wide * 16;
                final int z0 = AbyssPlan.MIN_Z + column / wide * 16;
                for (int x = x0; x < x0 + 16; x++) {
                    for (int z = z0; z < z0 + 16; z++) {
                        for (int y = AbyssPlan.MIN_Y; y < AbyssPlan.MIN_Y + AbyssPlan.SIZE_Y; y++) {
                            final BlockState state = p.state(x, y, z);
                            if (state != null) {
                                one(state, origin.offset(x, y, z));
                            }
                        }
                    }
                }
                column++;
            }
            if (column < count) {
                return false;
            }
            if (!check) {
                p.chests.forEach((at, table) -> RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(at.asLong()), origin.offset(at), ResourceKey.create(Registries.LOOT_TABLE, table)));
            }
            final String said = check ? "Abyss dungeon checked: " + blocks + " blocks, wrong " + wrong : "Abyss dungeon built: " + blocks + " blocks, " + p.chests.size() + " chests";
            TheRift.LOGGER.info(said);
            source.sendSuccess(() -> Component.literal(said), true);
            return true;
        }

        private void one(BlockState state, BlockPos at) {
            blocks += state.isAir() ? 0 : 1;
            if (!check) {
                level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                return;
            }
            if (state.isAir() || state.isSolidRender(level, at) || state.getBlock() instanceof LiquidBlock) {
                return;
            }
            final BlockState now = level.getBlockState(at);
            final BlockState joined = Block.updateFromNeighbourShapes(state, level, at);
            if (now != state || joined != state || !state.canSurvive(level, at)) {
                final String what = state.getBlock().getDescriptionId() + (now != state ? " changed" : !state.canSurvive(level, at) ? " falls" : " joins");
                if (wrong.merge(what, 1, Integer::sum) <= 3) {
                    TheRift.LOGGER.info("{} at {} : {} / {}", what, at.toShortString(), state, joined);
                }
            }
        }
    }
}
