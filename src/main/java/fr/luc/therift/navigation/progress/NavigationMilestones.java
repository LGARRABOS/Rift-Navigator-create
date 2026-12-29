package fr.luc.therift.navigation.progress;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.dimension.progress.Milestones;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.content.ConnectorAnchorBlockEntity;
import fr.luc.therift.navigation.content.RiftConnectorBlockEntity;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.drift.DriftingIslands;
import fr.luc.therift.navigation.jump.Fleet;
import fr.luc.therift.navigation.jump.JumpService;
import fr.luc.therift.navigation.jump.Passage;
import fr.luc.therift.navigation.rift.RiftPassengers;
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

/** Progres de la navigation ({@link Milestones}) : sauts, amarrages, ancres, iles qui derivent. */
public final class NavigationMilestones {
    private static final int FAR = 10_000;

    private NavigationMilestones() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(NavigationMilestones::onPlayerTick);
    }

    /** Une fois par seconde : ancre a son nom (celles d'avant les progres comprises), ile a la derive sous les pieds. */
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
            // la terre juste sous ses pieds : Sable ne rattache pas toujours un joueur au sol qui le porte
            final Vec3 feet = player.position();
            final BlockHitResult below = player.level().clip(new ClipContext(feet.add(0, 0.2, 0), feet.add(0, -0.4, 0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            if (below.getType() != HitResult.Type.MISS
                    && DriftingIslands.isDrifting(Sable.HELPER.getContaining(player.level(), Vec3.atCenterOf(below.getBlockPos())))) {
                Milestones.award(player, "life/drift");
            }
        }
    }

    /** Deux connecteurs viennent de s'amarrer ; seul compte l'arrivee d'un vaisseau a une ancre connecteur. */
    public static void docked(RiftConnectorBlockEntity a, @Nullable ServerSubLevel shipA, RiftConnectorBlockEntity b, @Nullable ServerSubLevel shipB) {
        final ServerSubLevel ship = b instanceof ConnectorAnchorBlockEntity ? shipA : a instanceof ConnectorAnchorBlockEntity ? shipB : null;
        if (ship != null) {
            Passage.aboard(ship.getLevel(), ship).forEach(p -> Milestones.award(p, "navigation/dock"));
        }
    }

    /** Joueurs a bord juste avant un saut, apres la mort de ceux que la faille a pris. */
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
