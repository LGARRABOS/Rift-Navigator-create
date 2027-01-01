package team.useless.therift.dimension.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.rift.BiomeGaze;
import team.useless.therift.dimension.rift.SafeSpots;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.GiantIslands.Island;
import team.useless.therift.dimension.world.GiantIslands.Kind;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Biomes guarded by the gaze ({@link BiomeGaze}): {@code /rift biome [status <player>]}, {@code /rift biome unlock|lock
 * <forest|crystal|abyss|all> [players] [quiet]} (level 2 operators) and, for tests, {@code /rift biome edge <biome>}: on
 * the ground, just off the coast of the nearest island of that biome.
 */
final class BiomeCommands {
    private static final List<Kind> KINDS = List.of(Kind.FOREST, Kind.CRYSTAL, Kind.ABYSS);

    private BiomeCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        final LiteralArgumentBuilder<CommandSourceStack> edge = Commands.literal("edge").requires(s -> s.hasPermission(4) && TheRift.testCommands());
        KINDS.forEach(kind -> edge.then(Commands.literal(BiomeGaze.id(kind)).executes(ctx -> edge(ctx, kind))));
        return Commands.literal("biome").requires(s -> s.hasPermission(2))
                .executes(ctx -> status(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.literal("status").then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> status(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(change("unlock", true)).then(change("lock", false)).then(edge);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> change(String name, boolean open) {
        final LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal(name);
        for (String which : Stream.concat(KINDS.stream().map(BiomeGaze::id), Stream.of("all")).toList()) {
            node.then(Commands.literal(which)
                    .executes(ctx -> set(ctx, which, List.of(ctx.getSource().getPlayerOrException()), open, true))
                    .then(Commands.argument("players", EntityArgument.players())
                            .executes(ctx -> set(ctx, which, EntityArgument.getPlayers(ctx, "players"), open, true))
                            .then(Commands.literal("quiet")
                                    .executes(ctx -> set(ctx, which, EntityArgument.getPlayers(ctx, "players"), open, false)))));
        }
        return node;
    }

    private static int set(CommandContext<CommandSourceStack> ctx, String which, Collection<ServerPlayer> players, boolean open, boolean scene) {
        for (ServerPlayer player : players) {
            for (Kind kind : KINDS) {
                if (!which.equals("all") && !which.equals(BiomeGaze.id(kind))) {
                    continue;
                }
                if (open) {
                    BiomeGaze.unlock(player, kind, scene);
                } else {
                    BiomeGaze.lock(player, kind);
                }
            }
            status(ctx, player);
        }
        return players.size();
    }

    private static int status(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        final String text = KINDS.stream().map(k -> BiomeGaze.id(k) + (BiomeGaze.isOpen(player, k) ? " open" : " closed")
                + (BiomeGaze.isGuarded(k) ? "" : " (config)")).collect(Collectors.joining(", "));
        ctx.getSource().sendSuccess(() -> Component.literal(player.getScoreboardName() + ": " + text), false);
        return 1;
    }

    private static int edge(CommandContext<CommandSourceStack> ctx, Kind kind) throws CommandSyntaxException {
        final ServerPlayer player = ctx.getSource().getPlayerOrException();
        final ServerLevel rift = ctx.getSource().getServer().getLevel(RiftWorld.LEVEL);
        final Vec3 from = ctx.getSource().getPosition();
        final int ci = GiantIslands.cellX((int) from.x), cj = GiantIslands.cellZ((int) from.z);
        final List<Island> islands = Stream.iterate(0, n -> n + 1).limit(81)
                .map(n -> GiantIslands.inCell(ci - 4 + n % 9, cj - 4 + n / 9)).filter(i -> i != null && i.kind() == kind)
                .sorted(java.util.Comparator.comparingDouble(i -> Math.hypot(i.x() - from.x, i.z() - from.z))).toList();
        if (rift != null) {
            final var generator = rift.getChunkSource().getGenerator();
            final var random = rift.getChunkSource().randomState();
            for (Island island : islands) {
                // land nearest to the coast, searched in the terrain noise (no chunk generated)
                for (int out = 8; out <= 180; out += 12) {
                    for (int k = 0; k < 48; k++) {
                        final double a = k * Math.PI / 24;
                        double r = island.radius() * 0.6;
                        while (island.depth(island.x() + Math.cos(a) * r, island.z() + Math.sin(a) * r) > -out) {
                            r += 4;
                        }
                        final int x = (int) (island.x() + Math.cos(a) * r), z = (int) (island.z() + Math.sin(a) * r);
                        if (generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, rift, random) < 45) {
                            continue;
                        }
                        final Vec3 at = SafeSpots.near(rift, SafeSpots.surface(rift, new BlockPos(x, 0, z)), 5).orElse(null);
                        if (at == null || island.depth(at.x, at.z) >= 0) {
                            continue;
                        }
                        final float yaw = (float) Math.toDegrees(Math.atan2(-(island.x() - at.x), island.z() - at.z));
                        player.teleportTo(rift, at.x, at.y, at.z, yaw, -10);
                        final int blocks = (int) -island.depth(at.x, at.z);
                        ctx.getSource().sendSuccess(() -> Component.literal(BiomeGaze.id(kind) + " : ile en " + island.x() + " " + island.z()
                                + ", limite du biome a " + blocks + " blocs"), false);
                        return 1;
                    }
                }
            }
        }
        ctx.getSource().sendFailure(Component.literal("No ground found near the coast"));
        return 0;
    }
}
