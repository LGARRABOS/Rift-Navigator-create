package fr.luc.therift.dimension.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.abyss.AbyssDungeon;
import fr.luc.therift.dimension.abyss.AbyssPlan;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Developpement seulement ({@code -Dtherift.testCommands=true}, donc jamais sur un vrai serveur : le donjon de l'abime ne doit exister que
 * dans l'atelier). {@code /rift abyss build} pose le donjon autour de 0 0 dans le monde ou l'on est, {@code check} cherche les blocs qui
 * tomberaient ou se relieraient autrement, {@code visit <lieu>} y mene.
 */
final class AbyssCommands {
    private static final long SEED = 2026;
    private static boolean listening;
    private static Job job;

    private AbyssCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("abyss").requires(s -> s.hasPermission(4) && Boolean.getBoolean("therift.testCommands"))
                .then(Commands.literal("build").executes(ctx -> start(ctx.getSource(), false)))
                .then(Commands.literal("check").executes(ctx -> start(ctx.getSource(), true)))
                .then(Commands.literal("visit").then(Commands.argument("place", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(AbyssDungeon.plan(SEED).stops.stream().map(AbyssPlan.Stop::id), b))
                        .executes(ctx -> visit(ctx.getSource(), StringArgumentType.getString(ctx, "place")))));
    }

    private static int visit(CommandSourceStack source, String id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        for (AbyssPlan.Stop s : AbyssDungeon.plan(SEED).stops) {
            if (s.id().equals(id)) {
                source.getPlayerOrException().teleportTo(source.getLevel(), s.pos().getX() + 0.5, s.pos().getY(), s.pos().getZ() + 0.5, s.yaw(), 0);
                source.sendSuccess(() -> Component.literal(s.en() + " : " + s.pos().toShortString()), false);
                return 1;
            }
        }
        source.sendFailure(Component.literal("Unknown place"));
        return 0;
    }

    private static int start(CommandSourceStack source, boolean check) {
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
        job = new Job(source, source.getLevel(), check);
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
                                one(state, new BlockPos(x, y, z));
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
                p.chests.forEach((at, table) -> RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(at.asLong()), at, ResourceKey.create(Registries.LOOT_TABLE, table)));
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
