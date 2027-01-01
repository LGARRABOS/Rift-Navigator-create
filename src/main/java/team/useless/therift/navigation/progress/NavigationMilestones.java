package team.useless.therift.navigation.progress;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.dimension.progress.Milestones;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.content.ConnectorAnchorBlockEntity;
import team.useless.therift.navigation.content.RiftConnectorBlockEntity;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.drift.DriftingIslands;
import team.useless.therift.navigation.jump.Fleet;
import team.useless.therift.navigation.jump.JumpService;
import team.useless.therift.navigation.jump.Passage;
import team.useless.therift.navigation.rift.RiftPassengers;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Navigation advancements ({@link Milestones}): jumps, dockings, anchors, drifting islands. */
public final class NavigationMilestones {
    private static final int FAR = 10_000;

    private NavigationMilestones() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(NavigationMilestones::onPlayerTick);
    }

    /** Once a second: anchor in their name (those from before the advancements included), drifting island underfoot. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % 20 != 0 || !player.isAlive()
                || player.isSpectator()) {
            return;
        }
        final UUID id = player.getUUID();
        if (!Milestones.has(player, "navigation/anchor") && AnchorRegistry.get(player.server).all().stream().anyMatch(a -> id.equals(a.owner))) {
            Milestones.award(player, "navigation/anchor");
        }
        if (RiftWorld.isRift(player.level()) && !Milestones.has(player, "life/drift")) {
            // the land just under their feet: Sable does not always attach a player to the ground carrying them
            final Vec3 feet = player.position();
            final BlockHitResult below = player.level().clip(new ClipContext(feet.add(0, 0.2, 0), feet.add(0, -0.4, 0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            if (below.getType() != HitResult.Type.MISS
                    && DriftingIslands.isDrifting(Sable.HELPER.getContaining(player.level(), Vec3.atCenterOf(below.getBlockPos())))) {
                Milestones.award(player, "life/drift");
            }
        }
    }

    /** Two connectors have just docked; only the arrival of a ship at a connector anchor counts. */
    public static void docked(RiftConnectorBlockEntity a, @Nullable ServerSubLevel shipA, RiftConnectorBlockEntity b, @Nullable ServerSubLevel shipB) {
        final ServerSubLevel ship = b instanceof ConnectorAnchorBlockEntity ? shipA : a instanceof ConnectorAnchorBlockEntity ? shipB : null;
        if (ship != null) {
            Passage.aboard(ship.getLevel(), ship).forEach(p -> Milestones.award(p, "navigation/dock"));
        }
    }

    /** Players aboard just before a jump, after the death of those the rift has taken. */
    public record Crew(List<ServerPlayer> seated, List<ServerPlayer> standing, boolean fleet) {
        public void jumped(ServerLevel from, ServerLevel to, int distance, int emitterTier, int delay) {
            standing.forEach(p -> {
                if (emitterTier >= 3) {
                    Milestones.award(p, "navigation/stand_t3", delay);
                }
            });
            for (List<ServerPlayer> part : List.of(seated, standing)) {
                for (ServerPlayer player : part) {
                    Milestones.award(player, "navigation/jump", delay);
                    if (from != to) {
                        Milestones.award(player, "navigation/dimension", delay);
                    }
                    if (distance >= FAR) {
                        Milestones.award(player, "navigation/far", delay);
                    }
                    if (fleet) {
                        Milestones.award(player, "navigation/fleet", delay);
                    }
                }
            }
        }
    }

    public static Crew crew(ServerLevel level, ServerSubLevel ship) {
        final List<ServerPlayer> aboard = Passage.aboard(level, ship).stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
        final RiftConsoleBlockEntity console = JumpService.inspect(ship).console();
        return new Crew(aboard.stream().filter(RiftPassengers::isSeated).toList(), aboard.stream().filter(p -> !RiftPassengers.isSeated(p)).toList(),
                console != null && Fleet.dockedDaughters(ship).stream().anyMatch(d -> console.daughters().containsKey(d.shipId())));
    }
}
