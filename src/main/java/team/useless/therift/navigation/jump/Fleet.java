package team.useless.therift.navigation.jump;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.content.ConnectorAnchorBlockEntity;
import team.useless.therift.navigation.content.RiftConnectorBlockEntity;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fleet of a mothership (asked by the team, 7 December 2026): the console shows what the ship is docked to; a daughter ship
 * docked to a connector anchor of the mother can be linked to it from the mother's console, which can then recall it.
 * The recall starts the daughter ship's charge towards a free connector anchor of the mother: it is an ordinary jump,
 * paid by the daughter with its own cells. Ships are recognised by the identifier of their console.
 */
public final class Fleet {

    private Fleet() {
    }

    /** Loaded rift connectors (excluding anchors) or connector anchors of the ship. */
    private static List<RiftConnectorBlockEntity> connectors(ServerSubLevel ship, boolean anchors) {
        final List<RiftConnectorBlockEntity> list = new ArrayList<>();
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            final LevelChunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (be instanceof RiftConnectorBlockEntity c && (be instanceof ConnectorAnchorBlockEntity) == anchors) {
                    list.add(c);
                }
            }
        }
        return list;
    }

    /** Console of the ship that carries this connector, or null (placed on the ground, ship without a console). */
    @Nullable
    private static RiftConsoleBlockEntity consoleOf(RiftConnectorBlockEntity be) {
        final ServerSubLevel sub = be.ownSub();
        return sub == null ? null : JumpService.findConsole(sub);
    }

    /**
     * What the ship is docked to through its rift connectors: name of the mothership or of the anchor on the ground, or
     * empty if it is free.
     */
    public static String dockedTo(ServerSubLevel ship) {
        for (RiftConnectorBlockEntity c : connectors(ship, false)) {
            final RiftConnectorBlockEntity partner = c.partner();
            if (partner == null) {
                continue;
            }
            final RiftConsoleBlockEntity console = consoleOf(partner);
            if (console != null) {
                return console.shipName();
            }
            if (partner instanceof ConnectorAnchorBlockEntity anchor) {
                final AnchorRecord record = anchor.record();
                return record == null ? "?" : record.name;
            }
            return "?";
        }
        return "";
    }

    /** Mothership the ship is docked to (the mother's console), or null. */
    @Nullable
    public static RiftConsoleBlockEntity dockedMother(ServerSubLevel ship) {
        for (RiftConnectorBlockEntity c : connectors(ship, false)) {
            final RiftConnectorBlockEntity partner = c.partner();
            if (partner instanceof ConnectorAnchorBlockEntity) {
                final RiftConsoleBlockEntity console = consoleOf(partner);
                if (console != null) {
                    return console;
                }
            }
        }
        return null;
    }

    /** Consoles of the ships docked to the connector anchors of this ship. */
    public static List<RiftConsoleBlockEntity> dockedDaughters(ServerSubLevel mother) {
        final List<RiftConsoleBlockEntity> list = new ArrayList<>();
        for (RiftConnectorBlockEntity anchor : connectors(mother, true)) {
            final RiftConnectorBlockEntity partner = anchor.partner();
            final RiftConsoleBlockEntity console = partner == null ? null : consoleOf(partner);
            if (console != null && !list.contains(console)) {
                list.add(console);
            }
        }
        return list;
    }

    /** Console of the ship with identifier {@code shipId}, if it is loaded in a world. */
    @Nullable
    public static RiftConsoleBlockEntity find(MinecraftServer server, UUID shipId) {
        for (ServerLevel level : server.getAllLevels()) {
            final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null) {
                continue;
            }
            for (ServerSubLevel sub : container.getAllSubLevels()) {
                if (sub.isRemoved()) {
                    continue;
                }
                final RiftConsoleBlockEntity console = JumpService.findConsole(sub);
                if (console != null && console.shipId().equals(shipId)) {
                    return console;
                }
            }
        }
        return null;
    }

    /** Free and registered connector anchor of the mothership, or null. */
    @Nullable
    public static ConnectorAnchorBlockEntity freeAnchor(ServerSubLevel mother) {
        for (RiftConnectorBlockEntity c : connectors(mother, true)) {
            if (c instanceof ConnectorAnchorBlockEntity anchor && !anchor.isDocked() && anchor.getAnchorId() != null
                    && anchor.record() != null) {
                return anchor;
            }
        }
        return null;
    }

    /** Links a docked ship to the mother. */
    public static void link(ServerPlayer player, RiftConsoleBlockEntity mother, UUID daughterId) {
        final ServerSubLevel ship = mother.ship();
        if (ship == null) {
            return;
        }
        for (RiftConsoleBlockEntity daughter : dockedDaughters(ship)) {
            if (daughter.shipId().equals(daughterId)) {
                mother.addDaughter(daughterId, daughter.shipName());
                daughter.setMother(mother.shipId());
                player.displayClientMessage(Component.translatable("message.therift.fleet.linked",
                        daughter.shipName(), mother.shipName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("status.therift.fleet.not_docked")
                .withStyle(ChatFormatting.RED), true);
    }

    public static void unlink(ServerPlayer player, RiftConsoleBlockEntity mother, UUID daughterId) {
        final String name = mother.daughters().getOrDefault(daughterId, "?");
        mother.removeDaughter(daughterId);
        final RiftConsoleBlockEntity daughter = find(player.server, daughterId);
        if (daughter != null && mother.shipId().equals(daughter.mother())) {
            daughter.setMother(null);
        }
        player.displayClientMessage(Component.translatable("message.therift.fleet.unlinked", name)
                .withStyle(ChatFormatting.GRAY), true);
    }

    /** Recall: the daughter charges a jump to a free connector anchor of the mother. */
    public static void recall(ServerPlayer player, RiftConsoleBlockEntity mother, UUID daughterId) {
        final ServerSubLevel motherShip = mother.ship();
        final String name = mother.daughters().get(daughterId);
        if (motherShip == null || name == null) {
            return;
        }
        final RiftConsoleBlockEntity daughter = find(player.server, daughterId);
        if (daughter == null || daughter.ship() == null) {
            player.sendSystemMessage(Component.translatable("message.therift.fleet.recall_failed", name,
                    Component.translatable("status.therift.fleet.unloaded")).withStyle(ChatFormatting.RED));
            return;
        }
        final RiftConsoleBlockEntity dockedTo = dockedMother(daughter.ship());
        if (dockedTo != null && dockedTo.shipId().equals(mother.shipId())) {
            player.sendSystemMessage(Component.translatable("message.therift.fleet.recall_failed", name,
                    Component.translatable("status.therift.fleet.already_docked")).withStyle(ChatFormatting.RED));
            return;
        }
        final ConnectorAnchorBlockEntity anchor = freeAnchor(motherShip);
        if (anchor == null) {
            player.sendSystemMessage(Component.translatable("message.therift.fleet.recall_failed", name,
                    Component.translatable("status.therift.fleet.no_free_anchor")).withStyle(ChatFormatting.RED));
            return;
        }
        daughter.learn(anchor.getAnchorId());
        daughter.select(anchor.getAnchorId());
        TheRift.LOGGER.info("Rappel du vaisseau {} vers la mere {} (ancre {})", daughter.shipCode(),
                mother.shipCode(), anchor.getAnchorId());
        JumpService.startCharge(player.server, daughter, anchor.getAnchorId(), player.getUUID(),
                message -> player.sendSystemMessage(Component.literal("[" + name + "] ")
                        .withStyle(ChatFormatting.GOLD).append(message)));
    }

    /** State of a linked ship, for the mother's screen. */
    public record Member(UUID id, String name, boolean linked, String state, String dimension, int distance) {
    }

    /** Ships linked to the mother, then docked ships not linked. */
    public static List<Member> members(MinecraftServer server, RiftConsoleBlockEntity mother) {
        final List<Member> list = new ArrayList<>();
        final ServerSubLevel ship = mother.ship();
        final List<RiftConsoleBlockEntity> docked = ship == null ? List.of() : dockedDaughters(ship);
        final Vec3 motherPos = JumpService.worldPosition(mother);
        for (var e : mother.daughters().entrySet()) {
            RiftConsoleBlockEntity daughter = null;
            for (RiftConsoleBlockEntity d : docked) {
                if (d.shipId().equals(e.getKey())) {
                    daughter = d;
                }
            }
            if (daughter != null) {
                mother.addDaughter(e.getKey(), daughter.shipName());
                list.add(new Member(e.getKey(), daughter.shipName(), true, "docked", "", 0));
                continue;
            }
            daughter = find(server, e.getKey());
            if (daughter == null || daughter.ship() == null) {
                list.add(new Member(e.getKey(), e.getValue(), true, "unloaded", "", 0));
                continue;
            }
            final ServerLevel level = (ServerLevel) daughter.getLevel();
            final boolean sameDim = level == mother.getLevel();
            final int distance = sameDim ? (int) JumpService.worldPosition(daughter).distanceTo(motherPos) : 0;
            list.add(new Member(e.getKey(), daughter.shipName(), true, "away",
                    level.dimension().location().toString(), distance));
        }
        for (RiftConsoleBlockEntity d : docked) {
            if (!mother.daughters().containsKey(d.shipId())) {
                list.add(new Member(d.shipId(), d.shipName(), false, "docked", "", 0));
            }
        }
        return list;
    }
}
