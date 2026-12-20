package fr.luc.therift.dimension.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.luc.therift.TheRift;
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
 *     <li>{@code /rift island place <origine> [edit]} : pose l'ile de crash de la Dechirure (coin nord-ouest du bas) ;
 *     avec {@code edit}, les blocs de structure des reperes restent poses, pour retoucher puis exporter ;</li>
 *     <li>{@code /rift island export <origine> [sx sy sz]} : enregistre l'ile retouchee en tuiles (taille par defaut :
 *     celle des tuiles actuelles), dans {@code <monde>/generated/therift/structures/crash_island/}.</li>
 * </ul>
 */
public final class DimensionCommands {

    private DimensionCommands() {
    }

    private static boolean debug(CommandSourceStack source) {
        return source.hasPermission(4) && TheRift.testCommands();
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rift")
                .then(Commands.literal("blocks").requires(DimensionCommands::debug).executes(BlockGallery::run)
                        .then(Commands.literal("clear").executes(BlockGallery::clear)))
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
    }}
