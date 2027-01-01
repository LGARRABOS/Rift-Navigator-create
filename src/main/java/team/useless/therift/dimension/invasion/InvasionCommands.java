package team.useless.therift.dimension.invasion;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import team.useless.therift.dimension.village.Quarter;
import team.useless.therift.dimension.village.QuarterServices;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/** Debug : {@code /rift invasion [status|start|take|free|stop|reset]}. */
public final class InvasionCommands {
    private InvasionCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        final LiteralArgumentBuilder<CommandSourceStack> start = Commands.literal("start"), take = Commands.literal("take");
        for (Attacker attacker : Attacker.values()) {
            start.then(Commands.literal(attacker.getSerializedName()).then(quarter().executes(ctx -> say(ctx, Invasion.start(rift(ctx), chosen(ctx), attacker)))));
            if (!attacker.hunts()) {
                take.then(Commands.literal(attacker.getSerializedName()).then(quarter().executes(ctx -> say(ctx, Invasion.seize(rift(ctx), chosen(ctx), attacker)))));
            }
        }
        start.then(Commands.literal("both").then(quarter().executes(ctx -> say(ctx, Invasion.both(rift(ctx), chosen(ctx))))));
        return Commands.literal("invasion").executes(ctx -> say(ctx, null))
                .then(Commands.literal("status").executes(ctx -> say(ctx, null)))
                .then(start).then(take)
                .then(Commands.literal("free").then(quarter().executes(ctx -> say(ctx, Invasion.release(rift(ctx), chosen(ctx).id()) ? null : "This quarter is not taken"))))
                .then(Commands.literal("stop").executes(ctx -> {
                    Invasion.stop(rift(ctx));
                    return say(ctx, null);
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    Invasion.reset(rift(ctx));
                    return say(ctx, null);
                }));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> quarter() {
        return Commands.argument("quarter", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Quarter.all().stream().map(Quarter::id), builder));
    }

    private static Quarter chosen(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        final Quarter quarter = Quarter.byId(StringArgumentType.getString(ctx, "quarter"));
        if (quarter == null) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Component.literal("Unknown quarter")).create();
        }
        return quarter;
    }

    private static ServerLevel rift(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getServer().getLevel(RiftWorld.LEVEL);
    }

    private static int say(CommandContext<CommandSourceStack> ctx, @Nullable String refusal) {
        if (refusal != null) {
            ctx.getSource().sendFailure(Component.literal(refusal));
            return 0;
        }
        final String text = Invasion.status(rift(ctx)) + "\n" + QuarterServices.status(rift(ctx));
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
