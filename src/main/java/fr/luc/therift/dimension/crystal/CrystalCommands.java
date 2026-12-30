package fr.luc.therift.dimension.crystal;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code /rift crystal build <centre>} pose le donjon des cristaux la ou on le demande, {@code visit <lieu>} y mene. Le jeu ne le genere jamais :
 * il n'existe que dans l'atelier tant que ses enigmes et son boss ne sont pas faits.
 */
public final class CrystalCommands {
    private static BlockPos origin = BlockPos.ZERO;
    private static ResourceKey<net.minecraft.world.level.Level> where;

    private CrystalCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("crystal")
                .then(Commands.literal("build").then(Commands.argument("center", BlockPosArgument.blockPos()).executes(CrystalCommands::build)))
                .then(Commands.literal("check").executes(CrystalCommands::check))
                .then(Commands.literal("visit").then(Commands.argument("stop", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(CrystalDungeon.plan(ctx.getSource().getLevel().getSeed()).stops.stream().map(CrystalPlan.Stop::id), builder))
                        .executes(CrystalCommands::visit)));
    }

    /** Pose colonne de troncons par colonne de troncons, quelques-unes par tick ; la hauteur du plan est gardee. */
    private static int build(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final ServerLevel level = source.getLevel();
        final BlockPos center = BlockPosArgument.getBlockPos(ctx, "center");
        final long seed = level.getSeed();
        source.sendSuccess(() -> Component.literal("Crystal dungeon: drawing the plan..."), true);
        CompletableFuture.supplyAsync(() -> CrystalDungeon.plan(seed)).thenAcceptAsync(plan -> {
            origin = new BlockPos(center.getX(), 0, center.getZ());
            where = level.dimension();
            step(source, level, plan, 0, 0);
        }, level.getServer());
        return 1;
    }

    private static void step(CommandSourceStack source, ServerLevel level, CrystalPlan plan, int done, int blocks) {
        final int x0 = origin.getX() + CrystalPlan.MIN_X >> 4, z0 = origin.getZ() + CrystalPlan.MIN_Z >> 4;
        final int nx = (origin.getX() + CrystalPlan.MIN_X + CrystalPlan.SIZE_X - 1 >> 4) - x0 + 1, nz = (origin.getZ() + CrystalPlan.MIN_Z + CrystalPlan.SIZE_Z - 1 >> 4) - z0 + 1;
        final long end = System.nanoTime() + 40_000_000L;
        int i = done, n = blocks;
        while (i < nx * nz && System.nanoTime() < end) {
            n += chunk(level, plan, x0 + i % nx, z0 + i / nx);
            i++;
        }
        final int next = i, count = n;
        if (next < nx * nz) {
            level.getServer().tell(new TickTask(level.getServer().getTickCount() + 1, () -> step(source, level, plan, next, count)));
        } else {
            source.sendSuccess(() -> Component.literal("Crystal dungeon: done, " + count + " blocks"), true);
        }
    }

    private static int chunk(ServerLevel level, CrystalPlan plan, int cx, int cz) {
        level.getChunk(cx, cz);
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int y = CrystalPlan.MIN_Y; y < CrystalPlan.MIN_Y + CrystalPlan.SIZE_Y; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    pos.set((cx << 4) + x, y, (cz << 4) + z);
                    final BlockState state = plan.state(pos.getX() - origin.getX(), y, pos.getZ() - origin.getZ());
                    if (state != null && level.getBlockState(pos) != state) {
                        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        n++;
                    }
                }
            }
        }
        for (Map.Entry<BlockPos, String> chest : plan.chests.entrySet()) {
            pos.setWithOffset(chest.getKey(), origin.getX(), 0, origin.getZ());
            if (pos.getX() >> 4 == cx && pos.getZ() >> 4 == cz && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity box) {
                box.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, net.minecraft.resources.ResourceLocation.parse(chest.getValue())), level.random.nextLong());
            }
        }
        return n;
    }

    /** Relit le donjon pose : blocs que le jeu voudrait changer, et endroits ou l'on marche avec moins de 8 de lumiere de bloc. */
    private static int check(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel level = ctx.getSource().getLevel();
        final CrystalPlan plan = CrystalDungeon.plan(level.getSeed());
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final Map<String, Integer> wrong = new java.util.TreeMap<>();
        int dark = 0, walk = 0;
        for (int y = CrystalPlan.MIN_Y; y < CrystalPlan.MIN_Y + CrystalPlan.SIZE_Y - 2; y++) {
            for (int z = CrystalPlan.MIN_Z; z < CrystalPlan.MIN_Z + CrystalPlan.SIZE_Z; z++) {
                for (int x = CrystalPlan.MIN_X; x < CrystalPlan.MIN_X + CrystalPlan.SIZE_X; x++) {
                    final BlockState state = plan.state(x, y, z);
                    if (state == null) {
                        continue;
                    }
                    pos.set(x + origin.getX(), y, z + origin.getZ());
                    if (state.isAir()) {
                        final BlockState under = plan.state(x, y - 1, z), over = plan.state(x, y + 1, z);
                        if (under != null && over != null && over.isAir() && under.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) && !level.canSeeSky(pos)) {
                            walk++;
                            dark += level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) < 8 ? 1 : 0;
                        }
                    } else if (level.getBlockState(pos) != state || !state.canSurvive(level, pos) || Block.updateFromNeighbourShapes(state, level, pos) != state) {
                        wrong.merge(state.getBlock().getDescriptionId() + " " + pos.toShortString(), 1, Integer::sum);
                    }
                }
            }
        }
        final String text = "Crystal dungeon: " + wrong.size() + " unstable blocks, " + dark + " dark places out of " + walk + ". " + wrong.keySet().stream().limit(12).toList();
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int visit(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final var player = ctx.getSource().getPlayerOrException();
        final ServerLevel level = where == null ? null : ctx.getSource().getServer().getLevel(where);
        final String id = StringArgumentType.getString(ctx, "stop");
        for (CrystalPlan.Stop stop : CrystalDungeon.plan(ctx.getSource().getLevel().getSeed()).stops) {
            if (level != null && stop.id().equals(id)) {
                player.teleportTo(level, origin.getX() + stop.pos().getX() + .5, stop.pos().getY(), origin.getZ() + stop.pos().getZ() + .5, stop.yaw(), 0);
                return 1;
            }
        }
        ctx.getSource().sendFailure(Component.literal(level == null ? "Build it first: /rift crystal build ~ ~ ~" : "Unknown place: " + id));
        return 0;
    }
}
