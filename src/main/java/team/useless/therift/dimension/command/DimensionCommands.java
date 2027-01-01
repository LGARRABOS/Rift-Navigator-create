package team.useless.therift.dimension.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.rift.NaturalRifts;
import team.useless.therift.dimension.rift.RiftVoice;
import team.useless.therift.dimension.world.CrashIsland;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Debug commands of the dimension (level 4 operators, test commands allowed: {@link TheRift#testCommands()}). They are added
 * under {@code /rift} (Brigadier merges nodes of the same name with the navigation's).
 * <ul>
 * <li>{@code /rift blocks [clear]}: gallery of every block of the mod in front of the player, or its removal;</li>
 * <li>{@code /rift stands [clear]}: armour stands (armours, glider, grapple) on blocks in front of the player;</li>
 * <li>{@code /rift gate ruined|repaired}: rift gate (5 x 7 arch) 3 blocks in front of the player, turned towards them;</li>
 * <li>{@code /rift island place <origin> [edit]}: places the crash island (lower north-west corner); with {@code edit}, the
 * structure blocks of the markers stay in place, for retouching then exporting;</li>
 * <li>{@code /rift island export <origin> [sx sy sz]}: saves the retouched island as tiles (default size: that of the current
 * tiles), in {@code <world>/generated/therift/structures/crash_island/}.</li>
 * <li>{@code /rift visit [landing|village]}: sends the player into The Rift, to the centre of the crash island's landing area or
 * to the colony;</li>
 * <li>{@code /rift natural open|attempt|status}: opens a natural rift 8 blocks in front of the player unconditionally, attempts
 * one with every condition, or shows these conditions and the last attempt;</li>
 * <li>{@code /rift return}: takes the player back to their entry point, like the return beacon;</li>
 * <li>{@code /rift voice [scene]}: plays a scene of the final boss's voice, without counting it as heard; {@code /rift voice
 * reset} forgets them all, to see them again in play;</li>
 * <li>{@code /rift scene <name>}: replays a cinematic ({@link SceneCommands});</li>
 * <li>{@code /rift giants}: the nearest giant islands (dungeon biomes), with their centre;</li>
 * <li>{@code /rift map [radius]}: PNG map of The Rift (terrain and biomes), see {@link RiftMap}.</li>
 * </ul>
 */
public final class DimensionCommands {

    private DimensionCommands() {
    }

    public static boolean debug(CommandSourceStack source) {
        return source.hasPermission(4) && TheRift.testCommands();
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rift")
                .then(Commands.literal("blocks").requires(DimensionCommands::debug).executes(BlockGallery::run)
                        .then(Commands.literal("clear").executes(BlockGallery::clear)))
                .then(WakingCommands.node())
                .then(team.useless.therift.dimension.dungeon.DungeonRenewal.node())
                .then(Commands.literal("stands").requires(DimensionCommands::debug).executes(StandShowcase::run)
                        .then(Commands.literal("clear").executes(StandShowcase::clear)))
                .then(Commands.literal("gate").requires(DimensionCommands::debug)
                        .then(Commands.literal("ruined").executes(ctx -> gate(ctx, false)))
                        .then(Commands.literal("repaired").executes(ctx -> gate(ctx, true))))
                .then(Commands.literal("visit").requires(DimensionCommands::debug)
                        .executes(ctx -> visit(ctx, false))
                        .then(Commands.literal("landing").executes(ctx -> visit(ctx, false)))
                        .then(Commands.literal("village").executes(ctx -> visit(ctx, true))))
                .then(Commands.literal("natural").requires(DimensionCommands::debug)
                        .then(Commands.literal("open").executes(DimensionCommands::naturalOpen))
                        .then(Commands.literal("attempt").executes(DimensionCommands::naturalAttempt))
                        .then(Commands.literal("status").executes(DimensionCommands::naturalStatus)))
                .then(voice())
                .then(SceneCommands.node().requires(DimensionCommands::debug))
                .then(BiomeCommands.node())
                .then(team.useless.therift.dimension.town.TownCommands.node())
                .then(team.useless.therift.dimension.invasion.InvasionCommands.node().requires(DimensionCommands::debug))
                .then(Commands.literal("return").requires(DimensionCommands::debug).executes(DimensionCommands::returnHome))
                .then(Commands.literal("networks").requires(DimensionCommands::debug).executes(DimensionCommands::networks))
                .then(Commands.literal("giants").requires(DimensionCommands::debug).executes(DimensionCommands::giants))
                .then(ReefCommands.node().requires(DimensionCommands::debug))
                .then(AbyssCommands.node())
                .then(team.useless.therift.dimension.crystal.CrystalCommands.node().requires(DimensionCommands::debug))
                .then(team.useless.therift.dimension.temple.TempleCommands.node().requires(s -> s.hasPermission(2)))
                .then(Commands.literal("dungeon").requires(DimensionCommands::debug).executes(DungeonCommands::nearest)
                        .then(Commands.literal("reset").executes(DungeonCommands::reset))
                        .then(Commands.literal("skip").executes(DungeonCommands::skip))
                        .then(Commands.literal("door").executes(DungeonCommands::door))
                        .then(Commands.literal("rebuild").executes(DungeonCommands::rebuild))
                        .then(Commands.literal("generate").executes(DungeonCommands::generate)))
                .then(WeatherCommands.storm().requires(DimensionCommands::debug))
                .then(WeatherCommands.strike().requires(DimensionCommands::debug))
                .then(WeatherCommands.pulse().requires(DimensionCommands::debug))
                .then(Commands.literal("map").requires(DimensionCommands::debug)
                        .executes(ctx -> RiftMap.run(ctx, 256))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(16, 1024))
                                .executes(ctx -> RiftMap.run(ctx, IntegerArgumentType.getInteger(ctx, "radius")))))
                .then(Commands.literal("island").requires(DimensionCommands::debug)
                        .then(Commands.literal("place")
                                .then(Commands.argument("origin", BlockPosArgument.blockPos())
                                        .executes(ctx -> islandPlace(ctx, false))
                                        .then(Commands.literal("edit").executes(ctx -> islandPlace(ctx, true)))))
                        .then(Commands.literal("export")
                                .then(Commands.argument("origin", BlockPosArgument.blockPos())
                                        .executes(ctx -> islandExport(ctx, null))
                                        .then(Commands.argument("sx", IntegerArgumentType.integer(1, 4096))
                                                .then(Commands.argument("sy", IntegerArgumentType.integer(1, 4064))
                                                        .then(Commands.argument("sz", IntegerArgumentType.integer(1, 4096))
                                                                .executes(ctx -> islandExport(ctx, new Vec3i(
                                                                        IntegerArgumentType.getInteger(ctx, "sx"),
                                                                        IntegerArgumentType.getInteger(ctx, "sy"),
                                                                        IntegerArgumentType.getInteger(ctx, "sz")))))))))));
    }

    private static int naturalOpen(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final var player = ctx.getSource().getPlayerOrException();
        final net.minecraft.world.phys.Vec3 ahead = player.position()
                .add(net.minecraft.world.phys.Vec3.directionFromRotation(0, player.getYRot()).scale(8));
        final BlockPos floor = team.useless.therift.dimension.rift.SafeSpots.surface(player.serverLevel(), BlockPos.containing(ahead));
        NaturalRifts.openFor(player, net.minecraft.world.phys.Vec3.atBottomCenterOf(floor));
        ctx.getSource().sendSuccess(() -> Component.literal("Rift opened at " + floor.toShortString()), true);
        return 1;
    }

    private static int naturalAttempt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final var player = ctx.getSource().getPlayerOrException();
        final boolean opened = NaturalRifts.attempt(player);
        ctx.getSource().sendSuccess(() -> Component.literal(NaturalRifts.status(player)), false);
        return opened ? 1 : 0;
    }

    private static int naturalStatus(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final var player = ctx.getSource().getPlayerOrException();
        ctx.getSource().sendSuccess(() -> Component.literal(NaturalRifts.status(player)), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> voice() {
        final LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("voice").requires(DimensionCommands::debug)
                .executes(ctx -> speak(ctx, RiftVoice.Scene.DRAGON))
                .then(Commands.literal("reset").executes(ctx -> {
                    RiftVoice.forget(ctx.getSource().getPlayerOrException());
                    ctx.getSource().sendSuccess(() -> Component.literal("Voice scenes forgotten"), false);
                    return 1;
                }));
        for (RiftVoice.Scene scene : RiftVoice.Scene.values()) {
            node.then(Commands.literal(scene.id()).executes(ctx -> speak(ctx, scene)));
        }
        return node;
    }

    private static int speak(CommandContext<CommandSourceStack> ctx, RiftVoice.Scene scene) throws CommandSyntaxException {
        RiftVoice.speak(ctx.getSource().getPlayerOrException(), scene);
        return 1;
    }

    private static int returnHome(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final var player = ctx.getSource().getPlayerOrException();
        if (!team.useless.therift.dimension.rift.RiftTravel.returnHome(player)) {
            ctx.getSource().sendFailure(Component.literal("Not in The Rift, or no safe place found"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Returned to " + player.serverLevel().dimension().location() + " "
                + player.blockPosition().toShortString()), true);
        return 1;
    }

    private static int giants(CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        final BlockPos at = BlockPos.containing(source.getPosition());
        final int ci = team.useless.therift.dimension.world.GiantIslands.cellX(at.getX());
        final int cj = team.useless.therift.dimension.world.GiantIslands.cellZ(at.getZ());
        final java.util.List<team.useless.therift.dimension.world.GiantIslands.Island> list = new java.util.ArrayList<>();
        for (int i = ci - 2; i <= ci + 2; i++) {
            for (int j = cj - 2; j <= cj + 2; j++) {
                final team.useless.therift.dimension.world.GiantIslands.Island island =
                        team.useless.therift.dimension.world.GiantIslands.inCell(i, j);
                if (island != null) {
                    list.add(island);
                }
            }
        }
        list.sort(java.util.Comparator.comparingDouble(g -> at.distSqr(new BlockPos(g.x(), at.getY(), g.z()))));
        for (team.useless.therift.dimension.world.GiantIslands.Island g : list.subList(0, Math.min(8, list.size()))) {
            final int d = (int) Math.sqrt(at.distSqr(new BlockPos(g.x(), at.getY(), g.z())));
            source.sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT, "%s : %d %d (rayon %d, a %d blocs)",
                    g.kind(), g.x(), g.z(), (int) g.radius(), d)), false);
        }
        return list.size();
    }

    private static int visit(CommandContext<CommandSourceStack> ctx, boolean village) throws CommandSyntaxException {
        final net.minecraft.server.level.ServerPlayer player = ctx.getSource().getPlayerOrException();
        final ServerLevel rift = ctx.getSource().getServer().getLevel(team.useless.therift.dimension.world.RiftWorld.LEVEL);
        if (rift == null) {
            ctx.getSource().sendFailure(Component.literal("Dimension therift:rift absente"));
            return 0;
        }
        final BlockPos guess = village ? team.useless.therift.dimension.world.RiftWorld.VILLAGE
                : team.useless.therift.dimension.world.RiftWorld.LANDING;
        // Generates the chunk: the island tile is placed there and its marker, if any, is noted
        rift.getChunk(guess.getX() >> 4, guess.getZ() >> 4);
        final String id = TheRift.MOD_ID + (village ? ":village_spawn" : ":landing_center");
        final BlockPos marker = team.useless.therift.dimension.world.RiftWorldData.get(rift).marker(id).orElse(null);
        BlockPos target = marker != null ? marker.above() : guess;
        if (marker == null) {
            final int top = rift.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    guess.getX(), guess.getZ());
            if (top > rift.getMinBuildHeight()) {
                target = new BlockPos(guess.getX(), top, guess.getZ());
            }
        }
        player.teleportTo(rift, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, player.getYRot(), player.getXRot());
        final BlockPos at = target;
        ctx.getSource().sendSuccess(() -> Component.literal("The Rift : " + at.getX() + " " + at.getY() + " " + at.getZ()
                + (marker != null ? " (repere " + id + ")" : " (repere pas encore note)")), true);
        return 1;
    }

    private static int gate(CommandContext<CommandSourceStack> ctx, boolean repaired) {
        final CommandSourceStack source = ctx.getSource();
        final net.minecraft.core.Direction forward = source.getEntity() != null ? source.getEntity().getDirection()
                : net.minecraft.core.Direction.NORTH;
        final net.minecraft.core.Direction facing = forward.getOpposite();
        // lower left corner seen from the front: the gate is centred in front of the player
        final BlockPos origin = BlockPos.containing(source.getPosition()).relative(forward, 3)
                .relative(facing.getCounterClockWise(), 2);
        final int count = team.useless.therift.dimension.world.RiftGate.place(source.getLevel(), origin, facing, repaired);
        source.sendSuccess(() -> Component.literal((repaired ? "Repaired" : "Ruined") + " rift gate placed (" + count
                + " blocks)"), true);
        return count;
    }

    private static int islandPlace(CommandContext<CommandSourceStack> ctx, boolean edit) throws CommandSyntaxException {
        final ServerLevel level = ctx.getSource().getLevel();
        final BlockPos origin = BlockPosArgument.getBlockPos(ctx, "origin");
        final int height = CrashIsland.size(level).getY();
        if (origin.getY() < level.getMinBuildHeight() || origin.getY() + height > level.getMaxBuildHeight()) {
            ctx.getSource().sendFailure(Component.literal("L'ile fait " + height + " blocs de haut : origine entre Y "
                    + level.getMinBuildHeight() + " et " + (level.getMaxBuildHeight() - height)));
            return 0;
        }
        final long start = System.nanoTime();
        final CrashIsland.Placed placed = CrashIsland.place(level, origin, edit);
        final long ms = (System.nanoTime() - start) / 1_000_000L;
        if (placed.tiles() == 0) {
            ctx.getSource().sendFailure(Component.literal("Aucune tuile crash_island trouvee"));
            return 0;
        }
        final Vec3i size = placed.size();
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                "Ile posee : %d tuiles, %d x %d x %d, de %d %d %d a %d %d %d (%d ms)", placed.tiles(),
                size.getX(), size.getY(), size.getZ(), origin.getX(), origin.getY(), origin.getZ(),
                origin.getX() + size.getX() - 1, origin.getY() + size.getY() - 1, origin.getZ() + size.getZ() - 1, ms)), true);
        for (CrashIsland.Marker marker : placed.markers()) {
            final BlockPos p = marker.pos();
            ctx.getSource().sendSuccess(() -> Component.literal("- " + marker.id() + " : " + p.getX() + " " + p.getY() + " " + p.getZ()), false);
        }
        return placed.tiles();
    }

    private static int islandExport(CommandContext<CommandSourceStack> ctx, Vec3i given) throws CommandSyntaxException {
        final ServerLevel level = ctx.getSource().getLevel();
        final BlockPos origin = BlockPosArgument.getBlockPos(ctx, "origin");
        final Vec3i size = given != null ? given : CrashIsland.size(level);
        if (size.getX() == 0) {
            ctx.getSource().sendFailure(Component.literal("Taille inconnue : donner sx sy sz"));
            return 0;
        }
        final int tiles = CrashIsland.export(level, origin, size);
        final String dir = ctx.getSource().getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.GENERATED_DIR)
                .resolve("therift").resolve("structures").resolve("crash_island").toString();
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                "%d tuiles enregistrees (%d x %d x %d) dans %s", tiles, size.getX(), size.getY(), size.getZ(), dir)), true);
        return tiles;
    }
    /** Conduit networks of the world: size, throughput, transport and duration of the last tick. */
    private static int networks(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel level = ctx.getSource().getLevel();
        final var networks = team.useless.therift.dimension.machine.RiftNetworks.of(level);
        final StringBuilder text = new StringBuilder(String.format(java.util.Locale.ROOT, "%d networks, last tick %.1f us",
                networks.size(), team.useless.therift.dimension.machine.RiftNetworks.lastNanos(level) / 1000.0));
        networks.stream().limit(20).forEach(n -> text.append(String.format("%n%d conduits, %d nodes, %d/%d mUC/t",
                n.size(), n.nodes(), n.moved(), n.rate())));
        ctx.getSource().sendSuccess(() -> Component.literal(text.toString()), false);
        return networks.size();
    }
}
