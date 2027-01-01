package team.useless.therift.navigation.network;

import team.useless.therift.navigation.anchor.AccessMode;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.anchor.AnchorRules;
import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.navigation.content.RiftConsoleBlock;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import net.minecraft.core.Direction;
import org.joml.Vector3d;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import team.useless.therift.navigation.jump.JumpCost;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Builds the views sent to the clients' screens. */
public final class ServerViews {

    private ServerViews() {
    }

    /** @param blockPos position of the block (in the Sable plot for a mothership anchor), sent back by the screen. */
    public static void openAnchor(ServerPlayer player, AnchorRecord record, net.minecraft.core.BlockPos blockPos) {
        final MinecraftServer server = player.server;
        final List<AnchorViewPayload.Ship> ships = new ArrayList<>();
        for (Map.Entry<UUID, String> e : record.knownShips.entrySet()) {
            ships.add(new AnchorViewPayload.Ship(e.getKey(), e.getValue(), record.allowedShips.contains(e.getKey())));
        }
        PacketDistributor.sendToPlayer(player, new AnchorViewPayload(blockPos, record.code, record.tier, record.name,
                record.height, AnchorRules.minHeight(record), AnchorRules.maxHeight(server, record),
                record.access == AccessMode.PRIVATE, ships,
                team.useless.therift.navigation.content.DimensionalAnchorBlock.canEdit(player, record),
                team.useless.therift.navigation.wreck.Shipwreck.rescueOpen(server, record)));
    }

    public static void sendConsole(ServerPlayer player, RiftConsoleBlockEntity console) {
        if (!(console.getLevel() instanceof ServerLevel from)) {
            return;
        }
        final MinecraftServer server = player.server;
        final AnchorRegistry registry = AnchorRegistry.get(server);
        final JumpService.ShipState ship = JumpService.inspect(console);
        final Vec3 shipPos = JumpService.worldPosition(console);

        final List<ConsoleViewPayload.Entry> entries = new ArrayList<>();
        for (UUID id : console.knownAnchors()) {
            final AnchorRecord anchor = registry.get(id);
            if (anchor == null) {
                entries.add(new ConsoleViewPayload.Entry(id, "?", "-", 0, "", 0, 0, 0,
                        "status.therift.anchor_missing", false, 0, 0, 0));
                continue;
            }
            final int distance = JumpService.distance(server, from, shipPos, anchor);
            final int cost = JumpService.cost(from, anchor, distance, ship.blocks());
            String problem = JumpService.anchorProblem(server, console, from, anchor, distance);
            if (problem == null) {
                problem = ship.emitterProblem(from, anchor);
            }
            if (problem == null && cost > RiftGeneratorBlockEntity.CELL_SLOTS * team.useless.therift.dimension.content.RiftCellItem.REINFORCED_CAPACITY) {
                problem = "status.therift.beyond_capacity";
            }
            final int height = AnchorRules.effectiveHeight(server, anchor);
            entries.add(new ConsoleViewPayload.Entry(id, anchor.name, anchor.code, anchor.tier,
                    anchor.dimension.location().toString(), distance, anchor.baseY() + Math.max(height, 0),
                    JumpService.billed(ship, cost), problem == null ? "" : problem, anchor.dimension == from.dimension(),
                    (int) Math.round(anchor.pos.getX() + 0.5 - shipPos.x),
                    (int) Math.round(anchor.pos.getZ() + 0.5 - shipPos.z),
                    (int) Math.ceil(JumpCost.energy(distance, ship.blocks()) / 1000.0)));
        }
        // Reachable ones first, then by distance.
        entries.sort(Comparator.comparing((ConsoleViewPayload.Entry e) -> !e.available())
                .thenComparingInt(ConsoleViewPayload.Entry::distance));

        final String shipProblem = ship.problem();
        // Fleet: docking of the ship, linked mothership, daughter ships.
        final dev.ryanhcode.sable.sublevel.ServerSubLevel sub = console.ship();
        final String dockedTo = sub == null ? "" : team.useless.therift.navigation.jump.Fleet.dockedTo(sub);
        String motherName = "";
        if (console.mother() != null) {
            final RiftConsoleBlockEntity mother = team.useless.therift.navigation.jump.Fleet.find(server, console.mother());
            if (mother == null) {
                motherName = "?";
            } else if (mother.daughters().containsKey(console.shipId())) {
                motherName = mother.shipName();
            } else {
                console.setMother(null);
            }
        }
        final List<ConsoleViewPayload.Member> fleet = new ArrayList<>();
        for (team.useless.therift.navigation.jump.Fleet.Member m : team.useless.therift.navigation.jump.Fleet.members(server, console)) {
            fleet.add(new ConsoleViewPayload.Member(m.id(), m.name(), m.linked(), m.state(), m.dimension(), m.distance()));
        }
        PacketDistributor.sendToPlayer(player, new ConsoleViewPayload(console.getBlockPos(),
                console.shipName(), console.shipCode(), shipProblem == null ? "" : shipProblem,
                JumpService.cooldownSeconds(server, console), ship.blocks(),
                heading(console, ship), console.selected(),
                entries, dockedTo, motherName, fleet, team.useless.therift.navigation.wreck.Shipwreck.instability(server)));
    }

    /**
     * Heading of the ship: the direction the pilot facing the console looks in (opposite of the console's front face),
     * turned with the ship. 0 = north, 90 = east.
     */
    private static float heading(RiftConsoleBlockEntity console, JumpService.ShipState ship) {
        final Direction facing = console.getBlockState().hasProperty(RiftConsoleBlock.FACING)
                ? console.getBlockState().getValue(RiftConsoleBlock.FACING) : Direction.NORTH;
        final Vector3d forward = new Vector3d(-facing.getStepX(), 0, -facing.getStepZ());
        if (ship.ship() != null) {
            ship.ship().logicalPose().orientation().transform(forward);
        }
        return (float) Math.toDegrees(Math.atan2(forward.x, -forward.z));
    }
}
