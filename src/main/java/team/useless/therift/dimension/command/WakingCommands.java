package team.useless.therift.dimension.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.dimension.respawn.WakingArrival;
import team.useless.therift.dimension.respawn.WakingStones;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** {@code /rift waking}: the room the player has on arriving at each waking stone placed by the game; {@code arrive}: go there, at the nearest one. */
final class WakingCommands {
    private WakingCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("waking").requires(DimensionCommands::debug).executes(WakingCommands::list)
                .then(Commands.literal("arrive").executes(WakingCommands::arrive));
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel level = ctx.getSource().getLevel();
        final Map<String, BlockPos> stones = WakingStones.placed(level);
        stones.forEach((id, pos) -> ctx.getSource().sendSuccess(() -> Component.literal(id + " " + pos.toShortString() + " : " + describe(level, pos)), false));
        return stones.size();
    }

    private static String describe(ServerLevel level, BlockPos pos) {
        if (!level.hasChunksAt(pos.offset(-16, 0, -16), pos.offset(16, 0, 16))) {
            return "not loaded";
        }
        return WakingArrival.find(level, pos).map(s -> String.format(Locale.ROOT, "arrival %.1f %.2f %.1f, facing %.0f, room %.1f, ground %d/8, view %.0f",
                s.at().x, s.at().y, s.at().z, s.yaw(), s.room(), s.ground(), s.view())).orElse("no room at all");
    }

    private static int arrive(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final ServerPlayer player = ctx.getSource().getPlayerOrException();
        final BlockPos pos = WakingStones.placed(player.serverLevel()).values().stream().filter(at -> at.closerToCenterThan(player.position(), 64))
                .min(Comparator.comparingDouble(at -> at.distToCenterSqr(player.position()))).orElse(null);
        if (pos == null) {
            ctx.getSource().sendFailure(Component.literal("No Waking Stone within 64 blocks"));
            return 0;
        }
        WakingArrival.find(player.serverLevel(), pos).ifPresent(s -> player.teleportTo(player.serverLevel(), s.at().x, s.at().y, s.at().z, s.yaw(), 0));
        ctx.getSource().sendSuccess(() -> Component.literal(describe(player.serverLevel(), pos)), false);
        return 1;
    }
}
