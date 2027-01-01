package team.useless.therift.dimension.town;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import java.util.Arrays;

/** {@code /rift town}: opening or closing the town, rights over the reserve, for operators; the rest is for tests. */
public final class TownCommands {
    private TownCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        final LiteralArgumentBuilder<CommandSourceStack> give = debug("give"), level = debug("level");
        for (Resource resource : Resource.values()) {
            give.then(Commands.literal(resource.id()).then(Commands.argument("amount", IntegerArgumentType.integer(-999, 999)).executes(ctx -> {
                final TownData data = TownData.get(rift(ctx));
                data.reserve[resource.ordinal()] = Math.clamp(data.reserve[resource.ordinal()] + IntegerArgumentType.getInteger(ctx, "amount"), 0, 999);
                data.setDirty();
                return say(ctx);
            })));
        }
        // the whole town at once: 1 rebuilds it for free, 0 puts it back in ruins; the airship follows, and a closed town stays closed
        level.then(Commands.literal("all").then(Commands.argument("level", IntegerArgumentType.integer(0, 1)).executes(ctx -> {
            if (!Town.isOn()) {
                return off(ctx);
            }
            TownPlan.ids().forEach(id -> raise(TownData.get(rift(ctx)), id, IntegerArgumentType.getInteger(ctx, "level")));
            return say(ctx);
        })));
        level.then(Commands.argument("quarter", StringArgumentType.word()).suggests((ctx, b) -> SharedSuggestionProvider.suggest(TownPlan.ids(), b))
                .then(Commands.argument("level", IntegerArgumentType.integer(0, 1)).executes(ctx -> {
                    if (!Town.isOn()) {
                        return off(ctx);
                    }
                    raise(TownData.get(rift(ctx)), StringArgumentType.getString(ctx, "quarter"), IntegerArgumentType.getInteger(ctx, "level"));
                    return say(ctx);
                })));
        return Commands.literal("town").requires(s -> s.hasPermission(2)).executes(TownCommands::say)
                .then(Commands.literal("status").executes(TownCommands::say))
                .then(Commands.literal("open").executes(ctx -> open(ctx, true))).then(Commands.literal("close").executes(ctx -> open(ctx, false)))
                .then(Commands.literal("rights").then(Commands.literal("all").executes(ctx -> rights(ctx, d -> d.everyone = true)))
                        .then(Commands.literal("list").executes(ctx -> rights(ctx, d -> d.everyone = false)))
                        .then(Commands.literal("add").then(Commands.argument("player", StringArgumentType.word()).executes(ctx -> rights(ctx, d -> d.trusted.add(StringArgumentType.getString(ctx, "player"))))))
                        .then(Commands.literal("remove").then(Commands.argument("player", StringArgumentType.word()).executes(ctx -> rights(ctx, d -> d.trusted.remove(StringArgumentType.getString(ctx, "player")))))))
                .then(give).then(level)
                .then(debug("start").then(Commands.argument("quarter", StringArgumentType.word()).suggests((ctx, b) -> SharedSuggestionProvider.suggest(TownPlan.ids(), b)).executes(ctx -> {
                    final TownData data = TownData.get(rift(ctx));
                    final String id = StringArgumentType.getString(ctx, "quarter"), why = Town.refusal(rift(ctx), data, id);
                    if (why != null) {
                        ctx.getSource().sendFailure(Component.literal("Refused: " + why));
                        return 0;
                    }
                    Town.start(rift(ctx), data, id);
                    return say(ctx);
                })))
                .then(debug("hurry").then(Commands.argument("seconds", IntegerArgumentType.integer(1, 100_000)).executes(ctx -> {
                    // moves the waits forward: construction, arrival, request, convalescence
                    final TownData data = TownData.get(rift(ctx));
                    data.seconds += IntegerArgumentType.getInteger(ctx, "seconds");
                    if (data.yard != null) {
                        data.yard.done += IntegerArgumentType.getInteger(ctx, "seconds");
                    }
                    return say(ctx);
                })))
                .then(debug("share").executes(ctx -> {
                    Town.share(TownData.get(rift(ctx)));
                    return say(ctx);
                }))
                .then(debug("free").then(Commands.argument("who", StringArgumentType.word()).suggests((ctx, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(Roster.CAPTIVES.stream(), java.util.stream.Stream.of("abyss")), b)).executes(ctx -> {
                    if (!Town.isOn()) {
                        return off(ctx);
                    }
                    final String who = StringArgumentType.getString(ctx, "who");
                    for (String id : who.equals("abyss") ? Roster.CAPTIVES.subList(0, 3) : java.util.List.of(who)) {
                        Captives.free(rift(ctx), id);
                    }
                    return say(ctx);
                })))
                .then(debug("captive").then(Commands.argument("who", StringArgumentType.word()).suggests((ctx, b) -> SharedSuggestionProvider.suggest(Roster.CAPTIVES, b)).executes(ctx -> {
                    // rehearses a release in front of the player
                    final net.minecraft.server.level.ServerPlayer player = ctx.getSource().getPlayerOrException();
                    final net.minecraft.core.Direction front = player.getDirection();
                    final net.minecraft.core.BlockPos at = player.blockPosition().relative(front, 4);
                    final String who = StringArgumentType.getString(ctx, "who");
                    Captives.hold(player.serverLevel(), who, at, front.getOpposite());
                    Captives.release(player.serverLevel(), who, at, front.getOpposite(), at.relative(front.getClockWise(), 3).getBottomCenter());
                    return 1;
                })))
                .then(debug("screen").executes(ctx -> {
                    TownView.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(debug("reset").executes(ctx -> {
                    Town.reset(rift(ctx));
                    return say(ctx);
                }));
    }

    private static int off(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendFailure(Component.literal("Village management is turned off: set town.enabled = true in config/therift-dimension-server.toml"));
        return 0;
    }

    private static void raise(TownData data, String id, int level) {
        data.site(id).level = Math.min(TownPlan.top(id), level);
        data.yard = data.yard != null && data.yard.quarter.equals(id) ? null : data.yard;
        data.setDirty();
    }

    private static int open(CommandContext<CommandSourceStack> ctx, boolean open) {
        if (open && !Town.isOn()) {
            return off(ctx);
        }
        Town.open(rift(ctx), open);
        return say(ctx);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> debug(String name) {
        return Commands.literal(name).requires(s -> s.hasPermission(4) && TheRift.testCommands());
    }

    private static int rights(CommandContext<CommandSourceStack> ctx, java.util.function.Consumer<TownData> change) {
        final TownData data = TownData.get(rift(ctx));
        change.accept(data);
        data.setDirty();
        return say(ctx);
    }

    private static ServerLevel rift(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getServer().getLevel(RiftWorld.LEVEL);
    }

    private static int say(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel level = rift(ctx);
        final TownData data = TownData.get(level);
        final StringBuilder out = new StringBuilder(Town.isOn() ? "" : "Village management is turned off in the config\n").append("Town: ").append(data.isAwake() ? "open, " : "closed, ").append(data.started ? "started" : "waiting").append(", ").append(data.seconds).append(" s, morale ").append(Math.round(data.morale))
                .append(data.shortage ? ", hungry" : "").append(", next arrival in ").append(data.nextArrival - data.seconds).append(" s, desk ").append(TownDesk.place(level))
                .append("\nReserve ").append(Arrays.toString(Arrays.stream(data.reserve).mapToLong(Math::round).toArray())).append(", per cycle ")
                .append(Arrays.toString(Arrays.stream(Town.income(data)).mapToLong(Math::round).toArray())).append(", spending: ").append(data.everyone ? "everyone" : "operators and " + data.trusted);
        for (String id : TownPlan.ids()) {
            final TownData.Site site = data.site(id);
            out.append("\n- ").append(id).append(" level ").append(site.level).append(", blocks ").append(site.shown).append('+').append(site.step);
            if (data.yard != null && data.yard.quarter.equals(id)) {
                out.append(", works ").append(Math.round(data.yard.done)).append('/').append(TownPlan.level(id, data.yard.level).work());
            }
            if (TownPlan.piles().containsKey(id)) {
                out.append(", waiting ").append(Math.round(Arrays.stream(data.pile(id)).sum())).append('/').append(Town.heap(data, id));
            }
            out.append(Builder.obstacle(id) == null ? "" : ", blocked at " + Builder.obstacle(id).toShortString());
        }
        final TownData.Site ship = data.site(TownPlan.AIRSHIP);
        out.append("\nAirship tier ").append(ship.level).append(", blocks ").append(ship.shown).append('+').append(ship.step);
        for (TownData.Folk folk : data.folks) {
            final Resident body = Residents.live().stream().filter(r -> r.folk().equals(folk.id)).findFirst().orElse(null);
            out.append("\n* ").append(folk.id).append(' ').append(folk.job.id()).append(' ').append(Residents.activity(level, data, folk).id())
                    .append(body == null ? " (unseen)" : " at " + body.blockPosition().toShortString() + " " + body.describe())
                    .append(folk.job == Job.COURIER ? ", from " + folk.from + " carries " + Math.round(Arrays.stream(folk.load).sum()) : "");
        }
        out.append("\nFreed: ").append(data.freed);
        if (data.request != null) {
            out.append("\nRequest: ").append(data.request);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(out.toString()), false);
        return 1;
    }
}
