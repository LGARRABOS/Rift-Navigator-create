package fr.luc.therift.navigation.compat.jade;

import fr.luc.therift.navigation.content.CellChargerBlock;
import fr.luc.therift.navigation.content.CellChargerBlockEntity;
import fr.luc.therift.navigation.content.ConnectorAnchorBlock;
import fr.luc.therift.navigation.content.ConnectorAnchorBlockEntity;
import fr.luc.therift.navigation.content.DimensionalAnchorBlock;
import fr.luc.therift.navigation.content.DimensionalAnchorBlockEntity;
import fr.luc.therift.navigation.content.FlywheelBearingBlock;
import fr.luc.therift.navigation.content.FlywheelBearingBlockEntity;
import fr.luc.therift.navigation.content.RiftConnectorBlock;
import fr.luc.therift.navigation.content.RiftConnectorBlockEntity;
import fr.luc.therift.navigation.content.RiftConsoleBlock;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.content.RiftEmitterBlock;
import fr.luc.therift.navigation.content.RiftEmitterBlockEntity;
import fr.luc.therift.navigation.content.RiftGeneratorBlock;
import fr.luc.therift.navigation.content.RiftGeneratorBlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Compat Jade (optionnelle). Jade trouve ce plugin seul grace a l'annotation, et seulement s'il est installe :
 * aucune autre classe du mod ne reference Jade. Les fournisseurs sont dans {@link RiftJadeProviders} ; chacun
 * envoie depuis le serveur ce que le client ne connait pas, puis l'affiche.
 */
@WailaPlugin("therift")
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
