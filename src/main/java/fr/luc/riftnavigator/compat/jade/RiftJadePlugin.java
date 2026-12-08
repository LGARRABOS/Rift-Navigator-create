package fr.luc.riftnavigator.compat.jade;

import fr.luc.riftnavigator.content.CellChargerBlock;
import fr.luc.riftnavigator.content.CellChargerBlockEntity;
import fr.luc.riftnavigator.content.ConnectorAnchorBlock;
import fr.luc.riftnavigator.content.ConnectorAnchorBlockEntity;
import fr.luc.riftnavigator.content.DimensionalAnchorBlock;
import fr.luc.riftnavigator.content.DimensionalAnchorBlockEntity;
import fr.luc.riftnavigator.content.FlywheelBearingBlock;
import fr.luc.riftnavigator.content.FlywheelBearingBlockEntity;
import fr.luc.riftnavigator.content.RiftConnectorBlock;
import fr.luc.riftnavigator.content.RiftConnectorBlockEntity;
import fr.luc.riftnavigator.content.RiftConsoleBlock;
import fr.luc.riftnavigator.content.RiftConsoleBlockEntity;
import fr.luc.riftnavigator.content.RiftEmitterBlock;
import fr.luc.riftnavigator.content.RiftEmitterBlockEntity;
import fr.luc.riftnavigator.content.RiftGeneratorBlock;
import fr.luc.riftnavigator.content.RiftGeneratorBlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Compat Jade (optionnelle). Jade trouve ce plugin seul grace a l'annotation, et seulement s'il est installe :
 * aucune autre classe du mod ne reference Jade. Les fournisseurs sont dans {@link RiftJadeProviders} ; chacun
 * envoie depuis le serveur ce que le client ne connait pas, puis l'affiche.
 */
@WailaPlugin("riftnavigator")
public class RiftJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(RiftJadeProviders.Generator.INSTANCE, RiftGeneratorBlockEntity.class);
        registration.registerBlockDataProvider(RiftJadeProviders.Console.INSTANCE, RiftConsoleBlockEntity.class);
        registration.registerBlockDataProvider(RiftJadeProviders.Anchor.INSTANCE, DimensionalAnchorBlockEntity.class);
        registration.registerBlockDataProvider(RiftJadeProviders.Anchor.INSTANCE, ConnectorAnchorBlockEntity.class);
        registration.registerBlockDataProvider(RiftJadeProviders.Emitter.INSTANCE, RiftEmitterBlockEntity.class);
        registration.registerBlockDataProvider(RiftJadeProviders.Flywheel.INSTANCE, FlywheelBearingBlockEntity.class);
        registration.registerBlockDataProvider(RiftJadeProviders.Charger.INSTANCE, CellChargerBlockEntity.class);
        registration.registerBlockDataProvider(RiftJadeProviders.Connector.INSTANCE, RiftConnectorBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(RiftJadeProviders.Generator.INSTANCE, RiftGeneratorBlock.class);
        registration.registerBlockComponent(RiftJadeProviders.Console.INSTANCE, RiftConsoleBlock.class);
        registration.registerBlockComponent(RiftJadeProviders.Anchor.INSTANCE, DimensionalAnchorBlock.class);
        registration.registerBlockComponent(RiftJadeProviders.Anchor.INSTANCE, ConnectorAnchorBlock.class);
        registration.registerBlockComponent(RiftJadeProviders.Emitter.INSTANCE, RiftEmitterBlock.class);
        registration.registerBlockComponent(RiftJadeProviders.Flywheel.INSTANCE, FlywheelBearingBlock.class);
        registration.registerBlockComponent(RiftJadeProviders.Charger.INSTANCE, CellChargerBlock.class);
        registration.registerBlockComponent(RiftJadeProviders.Connector.INSTANCE, RiftConnectorBlock.class);
    }
}
