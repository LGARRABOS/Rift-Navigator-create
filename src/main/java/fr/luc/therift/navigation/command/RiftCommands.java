package fr.luc.therift.navigation.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.jump.JumpService;
import fr.luc.therift.navigation.warp.ShipWarpService;
import fr.luc.therift.navigation.warp.WarpResult;
import fr.luc.therift.navigation.wreck.Shipwreck;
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
 * Commandes de test (operateurs uniquement).
 * <ul>
 *     <li>{@code /rift anchors} : liste le registre des ancres.</li>
 *     <li>{@code /rift jump <vaisseau> <code>} : saut immediat vers une ancre (memes verifications, sans charge).</li>
 *     <li>{@code /rift charge <vaisseau> <code>} : lance la charge en rotation, comme le bouton du generateur.</li>
 *     <li>{@code /rift warp <vaisseau> <position> [dimension]} : un saut.</li>
 *     <li>{@code /rift test <vaisseau> <sauts> <distance> [dimension]} : une serie de sauts aller-retour,
 *     un toutes les 3 secondes, avec la mesure du temps de chaque saut.</li>
 *     <li>{@code /rift wreck status|force|chance|end|release} : naufrages.</li>
 * </ul>
 * Le vaisseau se designe avec les selecteurs de Sable, par exemple {@code @s} quand on est a bord,
 * ou {@code @n} pour le plus proche.
 */
public final class RiftCommands {

    private RiftCommands() {
    }

    /**
     * Commandes de test (warp, jump, charge, push, level, velocity, wreck, test) : operateurs de niveau 4, et seulement si
     * l'option {@code debug.testCommands} est activee (ou en developpement, propriete therift.testCommands).
     * anchors et snapshot restent aux operateurs (niveau 2) : utiles sur un vrai serveur.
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
                            final Vec3 top = fr.luc.therift.navigation.drift.DriftingIslands.nearest(player.serverLevel(), player.position());
                            if (top == null) {
                                return say(ctx, "No drifting island within 12 chunks, move on and try again");
                            }
                            player.teleportTo(top.x, top.y, top.z);
                            player.resetFallDistance();
                            return say(ctx, "Drifting island at " + BlockPos.containing(top).toShortString());
                        }))
                        .then(Commands.literal("status").executes(ctx -> say(ctx, String.join("\n",
                                fr.luc.therift.navigation.drift.DriftingIslands.status(ctx.getSource().getLevel())))))
                        .then(Commands.literal("start").then(Commands.argument("core", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(ctx -> say(ctx, fr.luc.therift.navigation.drift.DriftingIslands.start(ctx.getSource().getLevel(),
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

    /** Debug : donne une vitesse (blocs/s) au vaisseau, pour tester la traversee d'une faille sans pilote. */
    /** Debug : remet le vaisseau a plat comme apres un saut (5 s). */
    private static int level(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        fr.luc.therift.navigation.warp.ShipStabilizer.hold(ship.getLevel(), ship.getUniqueId(),
                fr.luc.therift.navigation.warp.ShipStabilizer.AFTER_JUMP_TICKS);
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

    /** Debug : position et vitesse du vaisseau. */
    private static int velocity(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final ServerSubLevel ship = SubLevelArgumentType.getSingleSubLevel(ctx, "ship");
        final var system = dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem.get(ship.getLevel());
        if (system == null) {
            return 0;
        }
        final Vector3d v = system.getPipeline().getLinearVelocity(ship, new Vector3d());
        final Vector3d w = system.getPipeline().getAngularVelocity(ship, new Vector3d());
        final var p = ship.logicalPose().position();
        // Inclinaison : angle entre le haut du vaisseau et la verticale.
        final Vector3d up = ship.logicalPose().orientation().transform(new Vector3d(0, 1, 0));
        final double tilt = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, up.y))));
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                "%s %s pos %.1f %.1f %.1f vit %.2f %.2f %.2f rot %.2f %.2f %.2f incl %.1f plot %s", ship.getUniqueId(),
                ship.getLevel().dimension().location(), p.x(), p.y(), p.z(), v.x, v.y, v.z,
                w == null ? 0 : w.x, w == null ? 0 : w.y, w == null ? 0 : w.z, tilt,
                ship.getPlot().getCenterBlock().toShortString())), false);
        return 1;
    }

    /** Instantanes de vaisseaux en attente (saut interrompu par un arret du serveur). */
    private static int snapshots(CommandContext<CommandSourceStack> ctx) {
        final var pending = fr.luc.therift.navigation.warp.ShipSnapshots.pending(ctx.getSource().getServer());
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
            final boolean done = fr.luc.therift.navigation.warp.ShipSnapshots.forget(server, id);
            ctx.getSource().sendSuccess(() -> Component.literal(done ? "Instantane supprime" : "Aucun instantane"), true);
            return done ? 1 : 0;
        }
        final int restored = fr.luc.therift.navigation.warp.ShipSnapshots.restore(server, id);
        if (restored < 0) {
            ctx.getSource().sendFailure(Component.literal("Instantane absent ou illisible (voir le journal)"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(restored + " sous-niveau(x) restaure(s)"
                + (restored == 0 ? " : le vaisseau existe deja" : "")), true);
        return restored;
    }

    /** Liste le registre des ancres (jalon 2a, pour verifier les poses et les retraits). */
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

    /** Lance la charge en rotation vers une ancre, comme le bouton du generateur. */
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
     * Saut immediat d'un vaisseau vers une ancre par son code (memes verifications que le bouton, sans charge).
     * Le generateur du vaisseau apprend l'ancre au passage.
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
