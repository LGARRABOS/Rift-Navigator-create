package fr.luc.riftnavigator.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.riftnavigator.warp.ShipWarpService;
import fr.luc.riftnavigator.warp.WarpResult;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.joml.Vector3d;

/**
 * Commandes de test du jalon 1 (operateurs uniquement).
 * <ul>
 *     <li>{@code /rift warp <vaisseau> <position> [dimension]} : un saut.</li>
 *     <li>{@code /rift test <vaisseau> <sauts> <distance> [dimension]} : une serie de sauts aller-retour,
 *     un toutes les 3 secondes, avec la mesure du temps de chaque saut.</li>
 * </ul>
 * Le vaisseau se designe avec les selecteurs de Sable, par exemple {@code @s} quand on est a bord,
 * ou {@code @n} pour le plus proche.
 */
public final class RiftCommands {

    private RiftCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rift")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("warp")
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .then(Commands.argument("position", Vec3Argument.vec3())
                                        .executes(ctx -> warp(ctx, null))
                                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                                .executes(ctx -> warp(ctx, DimensionArgument.getDimension(ctx, "dimension")))))))
                .then(Commands.literal("test")
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .then(Commands.argument("jumps", IntegerArgumentType.integer(1, 100))
                                        .then(Commands.argument("distance", IntegerArgumentType.integer(16, 100_000))
                                                .executes(ctx -> test(ctx, null))
                                                .then(Commands.argument("dimension", DimensionArgument.dimension())
                                                        .executes(ctx -> test(ctx, DimensionArgument.getDimension(ctx, "dimension")))))))));
    }

    private static int warp(CommandContext<CommandSourceStack> ctx, ServerLevel dimension) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final ServerLevel target = dimension != null ? dimension : ship.getLevel();
        final Vec3 pos = Vec3Argument.getVec3(ctx, "position");

        final long start = System.nanoTime();
        final WarpResult result = ShipWarpService.get().warp(ship, target, new Vector3d(pos.x, pos.y, pos.z));
        final long ms = (System.nanoTime() - start) / 1_000_000L;

        if (result.success()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.riftnavigator.warp.success",
                    result.subLevels(), target.dimension().location().toString(), ms), true);
            return result.subLevels();
        }
        ctx.getSource().sendFailure(Component.translatable("commands.riftnavigator.warp.failure", result.error()));
        return 0;
    }

    private static int test(CommandContext<CommandSourceStack> ctx, ServerLevel dimension) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final int jumps = IntegerArgumentType.getInteger(ctx, "jumps");
        final int distance = IntegerArgumentType.getInteger(ctx, "distance");
        RiftTestRunner.start(ctx.getSource(), ship, jumps, distance, dimension);
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.riftnavigator.test.start", jumps, distance), true);
        return 1;
    }
}
