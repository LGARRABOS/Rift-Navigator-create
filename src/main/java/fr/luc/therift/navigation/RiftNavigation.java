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
 * Partie « navigation » de The Rift (Create: Aeronautics, Sable) : ancres, console, generateur, emetteurs, sauts,
 * failles, compatibilites. Elle peut utiliser {@code fr.luc.therift.dimension}, jamais l'inverse.
 * <p>
 * Jalon 1 : moteur de saut ({@link fr.luc.therift.navigation.warp.ShipWarpService}) et commandes de test.
 * Jalon 2 : reseau d'ancres, cellules et cout du saut, charge en rotation (Create), volants d'inertie, config serveur.
 * Jalon 3 : failles visibles et traversee, faille mortelle hors siege, voyageurs isoles, dragon de l'End,
 * instantanes de secours et {@link fr.luc.therift.navigation.api.RiftJumpEvent}.
 * Jalon 4 : economie (poussiere, noyau, cellule renforcee, chargeur), ancres de vaisseau-mere et connecteur, Ponder.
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
        // Display Link de Create (Create est obligatoire)
        fr.luc.therift.navigation.compat.create.RiftDisplaySources.register(modBus);
        // CC: Tweaked (optionnel) : la classe de compat n'est chargee que si le mod est present.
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

    /** Les entonnoirs et tapis peuvent charger les cellules du generateur. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.GENERATOR_BE.get(),
                (generator, side) -> generator.cells());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.CELL_CHARGER_BE.get(),
                (charger, side) -> charger.automation());
    }
}
