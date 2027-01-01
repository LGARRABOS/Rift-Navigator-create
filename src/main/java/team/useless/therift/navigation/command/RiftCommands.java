package team.useless.therift.navigation.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.jump.JumpService;
import team.useless.therift.navigation.warp.ShipWarpService;
import team.useless.therift.navigation.warp.WarpResult;
import team.useless.therift.navigation.wreck.Shipwreck;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.joml.Vector3d;

/**
 * Test commands (operators only).
 * <ul>
 * <li>{@code /rift anchors}: lists the anchor registry.</li>
 * <li>{@code /rift jump <ship> <code>}: immediate jump to an anchor (same checks, without charging).</li>
 * <li>{@code /rift charge <ship> <code>}: starts charging by rotation, like the generator's button.</li>
 * <li>{@code /rift warp <ship> <position> [dimension]}: one jump.</li>
 * <li>{@code /rift test <ship> <jumps> <distance> [dimension]}: a series of return jumps, one every 3 seconds, with the
 * time of each jump measured.</li>
 * <li>{@code /rift wreck status|force|chance|end|release}: shipwrecks.</li>
 * </ul> The ship is designated with Sable's selectors, for example {@code @s} when aboard, or {@code @n} for the
 * nearest.
 */
public final class RiftCommands {

    private RiftCommands() {
    }

    /**
     * Test commands (warp, jump, charge, push, level, velocity, wreck, test): level 4 operators, and only if the option
     * {@code debug.testCommands} is enabled (or in development, property therift.testCommands). anchors and snapshot stay
     * with operators (level 2): useful on a real server.
     */
    private static boolean debug(CommandSourceStack source) {
        return source.hasPermission(4) && TheRift.testCommands();
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rift")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("warp").requires(RiftCommands::debug)
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .then(Commands.argument("position", Vec3Argument.vec3())
                                        .executes(ctx -> warp(ctx, null))
                                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                                .executes(ctx -> warp(ctx, DimensionArgument.getDimension(ctx, "dimension")))))))
                .then(Commands.literal("anchors").executes(RiftCommands::anchors))
                .then(Commands.literal("snapshot")
                        .then(Commands.literal("list").executes(RiftCommands::snapshots))
                        .then(Commands.literal("restore")
                                .then(Commands.argument("id", net.minecraft.commands.arguments.UuidArgument.uuid())
                                        .executes(ctx -> snapshot(ctx, true))))
                        .then(Commands.literal("forget")
                                .then(Commands.argument("id", net.minecraft.commands.arguments.UuidArgument.uuid())
                                        .executes(ctx -> snapshot(ctx, false)))))
                .then(Commands.literal("jump").requires(RiftCommands::debug)
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .then(Commands.argument("code", StringArgumentType.word())
                                        .executes(RiftCommands::jump))))
                .then(Commands.literal("charge").requires(RiftCommands::debug)
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .then(Commands.argument("code", StringArgumentType.word())
                                        .executes(RiftCommands::charge))))
                .then(Commands.literal("push").requires(RiftCommands::debug)
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .then(Commands.argument("velocity", Vec3Argument.vec3(false))
                                        .executes(ctx -> push(ctx, false))
                                        .then(Commands.argument("spin", Vec3Argument.vec3(false))
                                                .executes(ctx -> push(ctx, true))))))
                .then(Commands.literal("level").requires(RiftCommands::debug)
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .executes(RiftCommands::level)))
                .then(Commands.literal("velocity").requires(RiftCommands::debug)
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .executes(RiftCommands::velocity)))
                .then(Commands.literal("wreck").requires(RiftCommands::debug)
                        .then(Commands.literal("status").executes(ctx -> say(ctx, Shipwreck.status(ctx.getSource().getServer()))))
                        .then(Commands.literal("force").executes(ctx -> {
                            final String idle = Shipwreck.force(ctx.getSource().getServer());
                            return say(ctx, "The next jump will be diverted, crew or not"
                                    + (idle == null ? "" : ", but not yet: " + idle + (Shipwreck.underWay(ctx.getSource().getServer()) ? " (/rift wreck end stops it)" : "")));
                        }))
                        .then(Commands.literal("chance")
                                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                                    Shipwreck.chance(ctx.getSource().getServer(), IntegerArgumentType.getInteger(ctx, "percent") / 100.0);
                                    return say(ctx, Shipwreck.status(ctx.getSource().getServer()));
                                })))
                        .then(Commands.literal("end").executes(ctx ->
                                say(ctx, Shipwreck.stop(ctx.getSource().getServer()) ? "Expedition ended" : "No expedition")))
                        .then(Commands.literal("release")
                                .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel()).executes(ctx ->
                                        say(ctx, Shipwreck.release(SubLevelArgumentType.getSingleSubLevel(ctx, "ship"))
                                                ? "Ship released" : "This ship is not nailed")))))
                .then(Commands.literal("drift").requires(RiftCommands::debug)
                        .then(Commands.literal("visit").executes(ctx -> {
                            final var player = ctx.getSource().getPlayerOrException();
                            final Vec3 top = team.useless.therift.navigation.drift.DriftingIslands.nearest(player.serverLevel(), player.position());
                            if (top == null) {
                                return say(ctx, "No drifting island within 12 chunks, move on and try again");
                            }
                            player.teleportTo(top.x, top.y, top.z);
                            player.resetFallDistance();
                            return say(ctx, "Drifting island at " + BlockPos.containing(top).toShortString());
                        }))
                        .then(Commands.literal("status").executes(ctx -> say(ctx, String.join("\n",
                                team.useless.therift.navigation.drift.DriftingIslands.status(ctx.getSource().getLevel())))))
                        .then(Commands.literal("start").then(Commands.argument("core", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(ctx -> say(ctx, team.useless.therift.navigation.drift.DriftingIslands.start(ctx.getSource().getLevel(),
                                        net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(ctx, "core")))))))
                .then(Commands.literal("test").requires(RiftCommands::debug)
                        .then(Commands.argument("ship", SubLevelArgumentType.singleSubLevel())
                                .then(Commands.argument("jumps", IntegerArgumentType.integer(1, 100))
                                        .then(Commands.argument("distance", IntegerArgumentType.integer(16, 100_000))
                                                .executes(ctx -> test(ctx, null))
                                                .then(Commands.argument("dimension", DimensionArgument.dimension())
                                                        .executes(ctx -> test(ctx, DimensionArgument.getDimension(ctx, "dimension")))))))));
    }

    private static int say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int warp(CommandContext<CommandSourceStack> ctx, ServerLevel dimension) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final ServerLevel target = dimension != null ? dimension : ship.getLevel();
        final Vec3 pos = Vec3Argument.getVec3(ctx, "position");

        final long start = System.nanoTime();
        final WarpResult result = ShipWarpService.get().warp(ship, target, new Vector3d(pos.x, pos.y, pos.z));
        final long ms = (System.nanoTime() - start) / 1_000_000L;

        if (result.success()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.therift.warp.success",
                    result.subLevels(), target.dimension().location().toString(), ms), true);
            return result.subLevels();
        }
        ctx.getSource().sendFailure(Component.translatable("commands.therift.warp.failure", result.error()));
        return 0;
    }

    /** Debug: gives a speed (blocks/s) to the ship, to test crossing a rift without a pilot. */
    /** Debug: levels the ship as after a jump (5 s). */
    private static int level(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        team.useless.therift.navigation.warp.ShipStabilizer.hold(ship.getLevel(), ship.getUniqueId(),
                team.useless.therift.navigation.warp.ShipStabilizer.AFTER_JUMP_TICKS);
        ctx.getSource().sendSuccess(() -> Component.literal("Stabilisation lancee"), false);
        return 1;
    }

    private static int push(CommandContext<CommandSourceStack> ctx, boolean withSpin) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final Vec3 v = Vec3Argument.getVec3(ctx, "velocity");
        final Vec3 w = withSpin ? Vec3Argument.getVec3(ctx, "spin") : Vec3.ZERO;
        final var system = dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem.get(ship.getLevel());
        if (system == null) {
            return 0;
        }
        system.getPipeline().resetVelocity(ship);
        system.getPipeline().addLinearAndAngularVelocity(ship, new Vector3d(v.x, v.y, v.z), new Vector3d(w.x, w.y, w.z));
        system.getPipeline().wakeUp(ship);
        ctx.getSource().sendSuccess(() -> Component.literal("Vitesse " + v), false);
        return 1;
    }

    /** Debug: position and speed of the ship. */
    private static int velocity(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final var system = dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem.get(ship.getLevel());
        if (system == null) {
            return 0;
        }
        final Vector3d v = system.getPipeline().getLinearVelocity(ship, new Vector3d());
        final Vector3d w = system.getPipeline().getAngularVelocity(ship, new Vector3d());
        final var p = ship.logicalPose().position();
        // Tilt: angle between the top of the ship and the vertical.
        final Vector3d up = ship.logicalPose().orientation().transform(new Vector3d(0, 1, 0));
        final double tilt = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, up.y))));
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                "%s %s pos %.1f %.1f %.1f vit %.2f %.2f %.2f rot %.2f %.2f %.2f incl %.1f plot %s", ship.getUniqueId(),
                ship.getLevel().dimension().location(), p.x(), p.y(), p.z(), v.x, v.y, v.z,
                w == null ? 0 : w.x, w == null ? 0 : w.y, w == null ? 0 : w.z, tilt,
                ship.getPlot().getCenterBlock().toShortString())), false);
        return 1;
    }

    /** Pending ship snapshots (jump interrupted by a server stop). */
    private static int snapshots(CommandContext<CommandSourceStack> ctx) {
        final var pending = team.useless.therift.navigation.warp.ShipSnapshots.pending(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.literal(pending.size() + " instantane(s) en attente"), false);
        for (java.util.UUID id : pending) {
            ctx.getSource().sendSuccess(() -> Component.literal("- " + id), false);
        }
        return pending.size();
    }

    private static int snapshot(CommandContext<CommandSourceStack> ctx, boolean restore) {
        final java.util.UUID id = net.minecraft.commands.arguments.UuidArgument.getUuid(ctx, "id");
        final var server = ctx.getSource().getServer();
        if (!restore) {
            final boolean done = team.useless.therift.navigation.warp.ShipSnapshots.forget(server, id);
            ctx.getSource().sendSuccess(() -> Component.literal(done ? "Instantane supprime" : "Aucun instantane"), true);
            return done ? 1 : 0;
        }
        final int restored = team.useless.therift.navigation.warp.ShipSnapshots.restore(server, id);
        if (restored < 0) {
            ctx.getSource().sendFailure(Component.literal("Instantane absent ou illisible (voir le journal)"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(restored + " sous-niveau(x) restaure(s)"
                + (restored == 0 ? " : le vaisseau existe deja" : "")), true);
        return restored;
    }

    /** Lists the anchor registry (milestone 2a, to check placements and removals). */
    private static int anchors(CommandContext<CommandSourceStack> ctx) {
        final var registry = AnchorRegistry.get(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.therift.anchors.header",
                registry.all().size()), false);
        for (AnchorRecord r : registry.all()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.therift.anchors.entry",
                    r.code, r.name, r.tier, r.dimension.location().toString(),
                    r.pos.getX() + " " + r.pos.getY() + " " + r.pos.getZ(), r.height, r.access.name(),
                    r.ownerName.isEmpty() ? "-" : r.ownerName), false);
        }
        return registry.all().size();
    }

    /** Starts charging by rotation towards an anchor, like the generator's button. */
    private static int charge(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final String code = StringArgumentType.getString(ctx, "code").toUpperCase(java.util.Locale.ROOT);
        final AnchorRecord anchor = AnchorRegistry.get(ctx.getSource().getServer()).byCode(code);
        if (anchor == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.therift.jump.no_anchor", code));
            return 0;
        }
        final RiftConsoleBlockEntity console = JumpService.findConsole(ship);
        if (console == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.therift.jump.no_console"));
            return 0;
        }
        console.learn(anchor.id);
        final var player = ctx.getSource().getPlayer();
        return JumpService.startCharge(ctx.getSource().getServer(), console, anchor.id,
                player != null ? player.getUUID() : null, message -> ctx.getSource().sendSystemMessage(message)) ? 1 : 0;
    }

    /**
     * Immediate jump of a ship to an anchor by its code (same checks as the button, without charging). The ship's
     * generator learns the anchor along the way.
     */
    private static int jump(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final String code = StringArgumentType.getString(ctx, "code").toUpperCase(java.util.Locale.ROOT);
        final AnchorRecord anchor = AnchorRegistry.get(ctx.getSource().getServer()).byCode(code);
        if (anchor == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.therift.jump.no_anchor", code));
            return 0;
        }
        final RiftConsoleBlockEntity console = JumpService.findConsole(ship);
        if (console == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.therift.jump.no_console"));
            return 0;
        }
        console.learn(anchor.id);
        final long start = System.nanoTime();
        final JumpService.Outcome outcome = JumpService.jump(ctx.getSource().getServer(), console, anchor.id);
        final long ms = (System.nanoTime() - start) / 1_000_000L;
        if (outcome.success()) {
            ctx.getSource().sendSuccess(() -> outcome.message().copy().append(" (" + ms + " ms)"), true);
            return 1;
        }
        ctx.getSource().sendFailure(outcome.message());
        return 0;
    }

    private static int test(CommandContext<CommandSourceStack> ctx, ServerLevel dimension) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final int jumps = IntegerArgumentType.getInteger(ctx, "jumps");
        final int distance = IntegerArgumentType.getInteger(ctx, "distance");
        RiftTestRunner.start(ctx.getSource(), ship, jumps, distance, dimension);
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.therift.test.start", jumps, distance), true);
        return 1;
    }
}
