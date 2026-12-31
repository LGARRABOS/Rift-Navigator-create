package fr.luc.therift.dimension.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.rift.NaturalRifts;
import fr.luc.therift.dimension.rift.RiftVoice;
import fr.luc.therift.dimension.world.CrashIsland;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Commandes de debug de la dimension (operateurs de niveau 4, commandes de test permises : {@link TheRift#testCommands()}).
 * Elles s'ajoutent sous {@code /rift} (Brigadier fusionne les noeuds de meme nom avec ceux de la navigation).
 * <ul>
 *     <li>{@code /rift blocks [clear]} : galerie de tous les blocs du mod devant le joueur, ou son retrait ;</li>
 *     <li>{@code /rift stands [clear]} : porte-armures (armures, planeur, grappin) sur des blocs devant le joueur ;</li>
 *     <li>{@code /rift gate ruined|repaired} : porte de faille (arche 5 x 7) a 3 blocs devant le joueur, tournee vers lui ;</li>
 *     <li>{@code /rift island place <origine> [edit]} : pose l'ile de crash de la Dechirure (coin nord-ouest du bas) ;
 *     avec {@code edit}, les blocs de structure des reperes restent poses, pour retoucher puis exporter ;</li>
 *     <li>{@code /rift island export <origine> [sx sy sz]} : enregistre l'ile retouchee en tuiles (taille par defaut :
 *     celle des tuiles actuelles), dans {@code <monde>/generated/therift/structures/crash_island/}.</li>
 *     <li>{@code /rift visit [landing|village]} : envoie le joueur dans The Rift, au centre de l'aire d'atterrissage
 *     de l'ile de crash ou a la colonie ;</li>
 *     <li>{@code /rift natural open|attempt|status} : ouvre une faille naturelle 8 blocs devant le joueur sans condition,
 *     en tente une avec toutes les conditions, ou affiche ces conditions et la derniere tentative ;</li>
 *     <li>{@code /rift return} : ramene le joueur a son point d'entree, comme la balise de retour ;</li>
 *     <li>{@code /rift voice [scene]} : joue une scene de la voix du boss final, sans la compter comme entendue ;
 *     {@code /rift voice reset} les oublie toutes, pour les revoir en jeu ;</li>
 *     <li>{@code /rift scene <nom>} : rejoue une cinematique ({@link SceneCommands}) ;</li>
 *     <li>{@code /rift giants} : les tres grandes iles (biomes a donjons) les plus proches, avec leur centre ;</li>
 *     <li>{@code /rift map [rayon]} : carte PNG de The Rift (terrain et biomes), voir {@link RiftMap}.</li>
 * </ul>
 */
public final class DimensionCommands {

    private DimensionCommands() {
    }

    static boolean debug(CommandSourceStack source) {
        return source.hasPermission(4) && TheRift.testCommands();
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rift")
                .then(Commands.literal("blocks").requires(DimensionCommands::debug).executes(BlockGallery::run)
                        .then(Commands.literal("clear").executes(BlockGallery::clear)))
                .then(WakingCommands.node())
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
                .then(fr.luc.therift.dimension.town.TownCommands.node())
                .then(fr.luc.therift.dimension.invasion.InvasionCommands.node().requires(DimensionCommands::debug))
                .then(Commands.literal("return").requires(DimensionCommands::debug).executes(DimensionCommands::returnHome))
                .then(Commands.literal("networks").requires(DimensionCommands::debug).executes(DimensionCommands::networks))
                .then(Commands.literal("giants").requires(DimensionCommands::debug).executes(DimensionCommands::giants))
                .then(ReefCommands.node().requires(DimensionCommands::debug))
                .then(AbyssCommands.node())
                .then(fr.luc.therift.dimension.crystal.CrystalCommands.node().requires(DimensionCommands::debug))
                .then(fr.luc.therift.dimension.temple.TempleCommands.node().requires(DimensionCommands::debug))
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
        final BlockPos floor = fr.luc.therift.dimension.rift.SafeSpots.surface(player.serverLevel(), BlockPos.containing(ahead));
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
        if (!fr.luc.therift.dimension.rift.RiftTravel.returnHome(player)) {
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
        final int ci = fr.luc.therift.dimension.world.GiantIslands.cellX(at.getX());
        final int cj = fr.luc.therift.dimension.world.GiantIslands.cellZ(at.getZ());
        final java.util.List<fr.luc.therift.dimension.world.GiantIslands.Island> list = new java.util.ArrayList<>();
        for (int i = ci - 2; i <= ci + 2; i++) {
            for (int j = cj - 2; j <= cj + 2; j++) {
                final fr.luc.therift.dimension.world.GiantIslands.Island island =
                        fr.luc.therift.dimension.world.GiantIslands.inCell(i, j);
                if (island != null) {
                    list.add(island);
                }
            }
        }
        list.sort(java.util.Comparator.comparingDouble(g -> at.distSqr(new BlockPos(g.x(), at.getY(), g.z()))));
        for (fr.luc.therift.dimension.world.GiantIslands.Island g : list.subList(0, Math.min(8, list.size()))) {
            final int d = (int) Math.sqrt(at.distSqr(new BlockPos(g.x(), at.getY(), g.z())));
            source.sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT, "%s : %d %d (rayon %d, a %d blocs)",
                    g.kind(), g.x(), g.z(), (int) g.radius(), d)), false);
        }
        return list.size();
    }

    private static int visit(CommandContext<CommandSourceStack> ctx, boolean village) throws CommandSyntaxException {
        final net.minecraft.server.level.ServerPlayer player = ctx.getSource().getPlayerOrException();
        final ServerLevel rift = ctx.getSource().getServer().getLevel(fr.luc.therift.dimension.world.RiftWorld.LEVEL);
        if (rift == null) {
            ctx.getSource().sendFailure(Component.literal("Dimension therift:rift absente"));
            return 0;
        }
        final BlockPos guess = village ? fr.luc.therift.dimension.world.RiftWorld.VILLAGE
                : fr.luc.therift.dimension.world.RiftWorld.LANDING;
        // Genere le tronçon : la tuile de l'ile y est posee et son repere eventuel note
        rift.getChunk(guess.getX() >> 4, guess.getZ() >> 4);
        final String id = TheRift.MOD_ID + (village ? ":village_spawn" : ":landing_center");
        final BlockPos marker = fr.luc.therift.dimension.world.RiftWorldData.get(rift).marker(id).orElse(null);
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
        // coin bas gauche vu de face : la porte est centree devant le joueur
        final BlockPos origin = BlockPos.containing(source.getPosition()).relative(forward, 3)
                .relative(facing.getCounterClockWise(), 2);
        final int count = fr.luc.therift.dimension.world.RiftGate.place(source.getLevel(), origin, facing, repaired);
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
    /** Reseaux de conduits du monde : taille, debit, transport et duree du dernier tick. */
    private static int networks(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel level = ctx.getSource().getLevel();
        final var networks = fr.luc.therift.dimension.machine.RiftNetworks.of(level);
        final StringBuilder text = new StringBuilder(String.format(java.util.Locale.ROOT, "%d networks, last tick %.1f us",
                networks.size(), fr.luc.therift.dimension.machine.RiftNetworks.lastNanos(level) / 1000.0));
        networks.stream().limit(20).forEach(n -> text.append(String.format("%n%d conduits, %d nodes, %d/%d mUC/t",
                n.size(), n.nodes(), n.moved(), n.rate())));
        ctx.getSource().sendSuccess(() -> Component.literal(text.toString()), false);
        return networks.size();
    }
}
