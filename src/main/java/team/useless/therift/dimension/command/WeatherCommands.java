package team.useless.therift.dimension.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import team.useless.therift.dimension.content.RiftPulse;
import team.useless.therift.dimension.world.RiftWeather;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.world.RiftWorldData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Debug of The Rift's weather: {@code /rift storm start|stop|status}, {@code /rift strike}, {@code /rift pulse [dark|skip]}.
 */
final class WeatherCommands {
    private WeatherCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> storm() {
        return Commands.literal("storm")
                .then(Commands.literal("start").executes(ctx -> start(ctx, 0))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(10, 3600))
                                .executes(ctx -> start(ctx, IntegerArgumentType.getInteger(ctx, "seconds")))))
                .then(Commands.literal("stop").executes(ctx -> {
                    RiftWeather.stop(rift(ctx));
                    ctx.getSource().sendSuccess(() -> Component.literal("Storm ending"), true);
                    return 1;
                }))
                .then(Commands.literal("status").executes(WeatherCommands::status));
    }

    static LiteralArgumentBuilder<CommandSourceStack> strike() {
        return Commands.literal("strike").executes(ctx -> {
            final ServerLevel level = ctx.getSource().getLevel();
            if (level.dimension() != RiftWorld.LEVEL) {
                ctx.getSource().sendFailure(Component.literal("Not in The Rift"));
                return 0;
            }
            final BlockPos at = BlockPos.containing(ctx.getSource().getPosition());
            final BlockPos ground = new BlockPos(at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ());
            RiftWeather.strike(level, ground);
            ctx.getSource().sendSuccess(() -> Component.literal("Strike at " + ground.toShortString()), true);
            return 1;
        });
    }

    static LiteralArgumentBuilder<CommandSourceStack> pulse() {
        return Commands.literal("pulse").executes(WeatherCommands::pulseStatus)
                .then(Commands.literal("dark").executes(ctx -> {
                    RiftWeather.toDark(rift(ctx));
                    return pulseStatus(ctx);
                }))
                .then(Commands.literal("skip").executes(ctx -> {
                    RiftWeather.skipDark(rift(ctx));
                    return pulseStatus(ctx);
                }));
    }

    private static ServerLevel rift(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getServer().getLevel(RiftWorld.LEVEL);
    }

    private static int start(CommandContext<CommandSourceStack> ctx, int seconds) {
        RiftWeather.start(rift(ctx), seconds);
        return status(ctx);
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel rift = rift(ctx);
        final RiftWorldData data = RiftWorldData.get(rift);
        final long now = rift.getGameTime();
        final String text = RiftWeather.stormActive(rift)
                ? "Storm: " + (data.stormEnd - now) / 20 + " s left, strength " + Math.round(RiftWeather.storm(rift, 0) * 100) + " %"
                : "No storm";
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int pulseStatus(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel rift = rift(ctx);
        final long phase = Math.floorMod(RiftPulse.time(rift), RiftPulse.PERIOD);
        final String text = (RiftPulse.lit(rift) ? "Calm phase" : "Dark phase") + ", tick " + phase + "/" + RiftPulse.PERIOD
                + ", offset " + RiftWorldData.get(rift).pulseOffset;
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
