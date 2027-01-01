package fr.luc.therift.navigation;

import fr.luc.therift.navigation.anchor.AnchorProtection;
import fr.luc.therift.navigation.command.RiftCommands;
import fr.luc.therift.navigation.command.RiftTestRunner;
import fr.luc.therift.navigation.content.RiftContent;
import fr.luc.therift.navigation.network.RiftNetwork;
import fr.luc.therift.navigation.warp.DeferredRiderMoves;
import fr.luc.therift.navigation.warp.JumpInertia;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

import fr.luc.therift.TheRift;

/**
 * "Navigation" part of The Rift (Create: Aeronautics, Sable): anchors, console, generator, emitters, jumps, rifts,
 * compatibilities. It may use {@code fr.luc.therift.dimension}, never the other way round.
 * <p> Milestone 1: jump engine ({@link fr.luc.therift.navigation.warp.ShipWarpService}) and test commands. Milestone 2:
 * anchor network, cells and jump cost, charging by rotation (Create), flywheels, server config. Milestone 3: visible
 * rifts and crossing, rift deadly outside a seat, lone travellers, End dragon, emergency snapshots and {@link
 * fr.luc.therift.navigation.api.RiftJumpEvent}. Milestone 4: economy (dust, core, reinforced cell, charger), mothership
 * and connector anchors, Ponder.
 */
public final class RiftNavigation {

    private RiftNavigation() {
    }

    public static void register(IEventBus modBus, ModContainer container) {
        TheRift.testCommands = RiftConfig::testCommands;
        container.registerConfig(ModConfig.Type.SERVER, RiftConfig.SPEC);
        RiftContent.register(modBus);
        fr.luc.therift.navigation.content.RiftSounds.register(modBus);
        modBus.addListener(RiftNetwork::register);
        modBus.addListener(RiftNavigation::registerCapabilities);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                event.enqueueWork(fr.luc.therift.navigation.anchor.AnchorAssembly::register));
        // Create's Display Link (Create is mandatory)
        fr.luc.therift.navigation.compat.create.RiftDisplaySources.register(modBus);
        // CC: Tweaked (optional): the compat class is loaded only if the mod is present.
        if (net.neoforged.fml.ModList.get().isLoaded("computercraft")) {
            fr.luc.therift.navigation.compat.computercraft.RiftComputerCraft.init(modBus);
        }

        fr.luc.therift.navigation.wreck.Shipwreck.register();
        fr.luc.therift.navigation.progress.NavigationMilestones.register();
        fr.luc.therift.navigation.drift.DriftingIslands.register();
        fr.luc.therift.navigation.warp.LoginPoints.register();
        NeoForge.EVENT_BUS.addListener(RiftCommands::register);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerTick);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerStopping);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerTick);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerStopping);
        NeoForge.EVENT_BUS.addListener(JumpInertia::onServerTick);
        NeoForge.EVENT_BUS.addListener(JumpInertia::onServerStopping);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) ->
                fr.luc.therift.navigation.jump.ArrivalAlert.clear());
        NeoForge.EVENT_BUS.addListener(AnchorProtection::onBreak);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true,
                AnchorProtection::onPlaceCanceled);
        NeoForge.EVENT_BUS.addListener(fr.luc.therift.navigation.warp.ShipSnapshots::onServerStarted);

    }

    /** Hoppers and belts can load the generator's cells. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.GENERATOR_BE.get(),
                (generator, side) -> generator.cells());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.CELL_CHARGER_BE.get(),
                (charger, side) -> charger.automation());
    }
}
