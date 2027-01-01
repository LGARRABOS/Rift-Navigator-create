package team.useless.therift.navigation;

import team.useless.therift.navigation.anchor.AnchorProtection;
import team.useless.therift.navigation.command.RiftCommands;
import team.useless.therift.navigation.command.RiftTestRunner;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.network.RiftNetwork;
import team.useless.therift.navigation.warp.DeferredRiderMoves;
import team.useless.therift.navigation.warp.JumpInertia;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

import team.useless.therift.TheRift;

/**
 * "Navigation" part of The Rift (Create: Aeronautics, Sable): anchors, console, generator, emitters, jumps, rifts,
 * compatibilities. It may use {@code team.useless.therift.dimension}, never the other way round.
 * <p> Milestone 1: jump engine ({@link team.useless.therift.navigation.warp.ShipWarpService}) and test commands. Milestone 2:
 * anchor network, cells and jump cost, charging by rotation (Create), flywheels, server config. Milestone 3: visible
 * rifts and crossing, rift deadly outside a seat, lone travellers, End dragon, emergency snapshots and {@link
 * team.useless.therift.navigation.api.RiftJumpEvent}. Milestone 4: economy (dust, core, reinforced cell, charger), mothership
 * and connector anchors, Ponder.
 */
public final class RiftNavigation {

    private RiftNavigation() {
    }

    public static void register(IEventBus modBus, ModContainer container) {
        TheRift.testCommands = RiftConfig::testCommands;
        container.registerConfig(ModConfig.Type.SERVER, RiftConfig.SPEC);
        RiftContent.register(modBus);
        team.useless.therift.navigation.content.RiftSounds.register(modBus);
        modBus.addListener(RiftNetwork::register);
        modBus.addListener(RiftNavigation::registerCapabilities);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                event.enqueueWork(team.useless.therift.navigation.anchor.AnchorAssembly::register));
        // Create's Display Link (Create is mandatory)
        team.useless.therift.navigation.compat.create.RiftDisplaySources.register(modBus);
        // CC: Tweaked (optional): the compat class is loaded only if the mod is present.
        if (net.neoforged.fml.ModList.get().isLoaded("computercraft")) {
            team.useless.therift.navigation.compat.computercraft.RiftComputerCraft.init(modBus);
        }

        team.useless.therift.navigation.wreck.Shipwreck.register();
        team.useless.therift.navigation.progress.NavigationMilestones.register();
        team.useless.therift.navigation.drift.DriftingIslands.register();
        team.useless.therift.navigation.warp.LoginPoints.register();
        NeoForge.EVENT_BUS.addListener(RiftCommands::register);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerTick);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerStopping);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerTick);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerStopping);
        NeoForge.EVENT_BUS.addListener(JumpInertia::onServerTick);
        NeoForge.EVENT_BUS.addListener(JumpInertia::onServerStopping);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) ->
                team.useless.therift.navigation.jump.ArrivalAlert.clear());
        NeoForge.EVENT_BUS.addListener(team.useless.therift.navigation.content.AnchorKeyCopy::onUse);
        NeoForge.EVENT_BUS.addListener(AnchorProtection::onBreak);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true,
                AnchorProtection::onPlaceCanceled);
        NeoForge.EVENT_BUS.addListener(team.useless.therift.navigation.warp.ShipSnapshots::onServerStarted);

    }

    /** Hoppers and belts can load the generator's cells. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.GENERATOR_BE.get(),
                (generator, side) -> generator.cells());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.CELL_CHARGER_BE.get(),
                (charger, side) -> charger.automation());
    }
}
