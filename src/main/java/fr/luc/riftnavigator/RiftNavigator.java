package fr.luc.riftnavigator;

import com.mojang.logging.LogUtils;
import fr.luc.riftnavigator.anchor.AnchorProtection;
import fr.luc.riftnavigator.command.RiftCommands;
import fr.luc.riftnavigator.command.RiftTestRunner;
import fr.luc.riftnavigator.content.RiftContent;
import fr.luc.riftnavigator.network.RiftNetwork;
import fr.luc.riftnavigator.warp.DeferredRiderMoves;
import fr.luc.riftnavigator.warp.JumpInertia;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Point d'entree du mod Create: Rift Navigator.
 * <p>
 * Jalon 1 : moteur de saut ({@link fr.luc.riftnavigator.warp.ShipWarpService}) et commandes de test.
 * Jalon 2a : reseau d'ancres (registre, ancres T1/T2, cle, generateur, emetteur) et saut vers une ancre.
 * Jalon 2b : minerai de faille dans l'End, cellules d'energie et cout du saut en unites de charge.
 * Jalon 2c : charge du generateur en rotation (Create), volants d'inertie, configuration serveur.
 * Jalon 3 : failles visibles et traversee, faille mortelle hors siege, voyageurs isoles, dragon de l'End,
 * instantanes de secours et {@link fr.luc.riftnavigator.api.RiftJumpEvent}.
 * Jalon 4a : poussiere et noyau de faille, cellule renforcee, chargeur de cellules, recettes Create.
 */
@Mod(RiftNavigator.MOD_ID)
public final class RiftNavigator {
    public static final String MOD_ID = "riftnavigator";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RiftNavigator(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, RiftConfig.SPEC);
        RiftContent.register(modBus);
        fr.luc.riftnavigator.content.DecoContent.register(modBus);
        fr.luc.riftnavigator.content.TerrainContent.register(modBus);
        fr.luc.riftnavigator.content.WoodContent.register(modBus);
        fr.luc.riftnavigator.content.CrystalContent.register(modBus);
        fr.luc.riftnavigator.content.FloraContent.register(modBus);
        fr.luc.riftnavigator.content.MechanicsContent.register(modBus);
        modBus.addListener(RiftNetwork::register);
        modBus.addListener(RiftNavigator::registerCapabilities);
        // Display Link de Create (Create est obligatoire)
        fr.luc.riftnavigator.compat.create.RiftDisplaySources.register(modBus);
        // CC: Tweaked (optionnel) : la classe de compat n'est chargee que si le mod est present.
        if (net.neoforged.fml.ModList.get().isLoaded("computercraft")) {
            fr.luc.riftnavigator.compat.computercraft.RiftComputerCraft.init(modBus);
        }

        NeoForge.EVENT_BUS.addListener(RiftCommands::register);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerTick);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerStopping);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerTick);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerStopping);
        NeoForge.EVENT_BUS.addListener(JumpInertia::onServerTick);
        NeoForge.EVENT_BUS.addListener(JumpInertia::onServerStopping);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) ->
                fr.luc.riftnavigator.jump.ArrivalAlert.clear());
        NeoForge.EVENT_BUS.addListener(AnchorProtection::onBreak);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true,
                AnchorProtection::onPlaceCanceled);
        NeoForge.EVENT_BUS.addListener(fr.luc.riftnavigator.warp.ShipSnapshots::onServerStarted);
        LOGGER.info("Create: Rift Navigator charge");
    }

    /** Les entonnoirs et tapis peuvent charger les cellules du generateur. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.GENERATOR_BE.get(),
                (generator, side) -> generator.cells());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RiftContent.CELL_CHARGER_BE.get(),
                (charger, side) -> charger.automation());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
