package team.useless.therift.dimension.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.dimension.dungeon.DungeonSite;
import team.useless.therift.dimension.dungeon.GuardianScene;
import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.rift.ArrivalScene;
import team.useless.therift.dimension.rift.Cinematic;
import team.useless.therift.dimension.rift.RiftTravel;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /rift scene <name>}: see a cinematic again. {@code guardian} and {@code victory} reset the fight of the nearest dungeon, {@code
 * machine} places you in front of the lever, {@code arrival} takes you to the landing area, {@code crossing} plays again at the next ship
 * jump. The shipwreck plays every time ({@code /rift wreck force}).
 */
final class SceneCommands {
    private SceneCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        final LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("scene");
        for (Cinematic.Id id : Cinematic.Id.values()) {
            node.then(Commands.literal(id.name().toLowerCase(Locale.ROOT)).executes(ctx -> replay(ctx, id)));
        }
        return node;
    }

    private static int replay(CommandContext<CommandSourceStack> ctx, Cinematic.Id id) throws CommandSyntaxException {
        final CommandSourceStack source = ctx.getSource();
        final ServerPlayer player = source.getPlayerOrException();
        final ServerLevel rift = source.getServer().getLevel(RiftWorld.LEVEL);
        if (rift == null) {
            source.sendFailure(Component.literal("No therift:rift dimension"));
            return 0;
        }
        final String done;
        switch (id) {
            case WRECK -> done = "The shipwreck scene always plays: /rift wreck force, then jump";
            case CROSSING -> {
                Cinematic.mark(player, id, false);
                done = "It will play at your next jump, seated aboard a ship";
            }
            case ARRIVAL -> {
                final Vec3 at = Vec3.atBottomCenterOf(RiftTravel.landingCenter(rift));
                player.stopRiding();
                player.teleportTo(rift, at.x, at.y, at.z, -90, 0);
                Cinematic.later(rift, 40, () -> ArrivalScene.play(player, ScenePayload.Entry.FADE, 0));
                done = "First arrival";
            }
            case REEF_DISCOVERY, REEF_VALVE_1, REEF_VALVE_2, REEF_VALVE_3, REEF_LAKE, REEF_GEARS_1, REEF_GEARS_2, REEF_GEARS_3, REEF_BELL, REEF_GONG, HERMIT, HERMIT_VICTORY, DEEP_HERMIT, DEEP_VICTORY -> {
                final team.useless.therift.dimension.reef.ReefSite site = ReefCommands.closest(net.minecraft.core.BlockPos.containing(source.getPosition()));
                if (site == null) {
                    source.sendFailure(Component.literal("No reef dungeon nearby"));
                    return 0;
                }
                team.useless.therift.dimension.reef.ReefScene.replay(rift, site, player, id);
                done = "Scene coming in three seconds, or once the lake is back to its level (half a minute at most)";
            }
            case ENTRANCE, CLIMB, SUMMIT, FORGE, HEARTH -> {
                team.useless.therift.dimension.temple.TempleScene.replay(rift, player, id);
                done = "Scene coming in three seconds";
            }
            default -> {
                final DungeonSite site = DungeonCommands.closest(net.minecraft.core.BlockPos.containing(source.getPosition()));
                if (site == null || DungeonCommands.busy()) {
                    source.sendFailure(Component.literal("No forest dungeon nearby, or still rebuilding"));
                    return 0;
                }
                GuardianScene.replay(rift, site, player, id);
                done = id == Cinematic.Id.MACHINE ? "Pull the lever twice" : "Scene coming in two seconds";
            }
        }
        source.sendSuccess(() -> Component.literal(done), true);
        return 1;
    }
}
