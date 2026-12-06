package fr.luc.riftnavigator;

import com.mojang.logging.LogUtils;
import fr.luc.riftnavigator.command.RiftCommands;
import fr.luc.riftnavigator.command.RiftTestRunner;
import fr.luc.riftnavigator.warp.DeferredRiderMoves;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Point d'entree du mod Create: Rift Navigator.
 * <p>
 * Jalon 1 : prototype de saut. Le mod n'ajoute encore aucun bloc ; il fournit
 * le service de deplacement des vaisseaux ({@link fr.luc.riftnavigator.warp.ShipWarpService})
 * et des commandes de test pour verifier que les dirigeables arrivent intacts.
 */
@Mod(RiftNavigator.MOD_ID)
public final class RiftNavigator {
    public static final String MOD_ID = "riftnavigator";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RiftNavigator(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(RiftCommands::register);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerTick);
        NeoForge.EVENT_BUS.addListener(RiftTestRunner::onServerStopping);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerTick);
        NeoForge.EVENT_BUS.addListener(DeferredRiderMoves::onServerStopping);
        LOGGER.info("Create: Rift Navigator charge");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
