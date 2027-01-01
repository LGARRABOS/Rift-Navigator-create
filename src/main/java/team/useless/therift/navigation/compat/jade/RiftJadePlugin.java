package team.useless.therift.navigation.compat.jade;

import team.useless.therift.navigation.content.CellChargerBlock;
import team.useless.therift.navigation.content.CellChargerBlockEntity;
import team.useless.therift.navigation.content.ConnectorAnchorBlock;
import team.useless.therift.navigation.content.ConnectorAnchorBlockEntity;
import team.useless.therift.navigation.content.DimensionalAnchorBlock;
import team.useless.therift.navigation.content.DimensionalAnchorBlockEntity;
import team.useless.therift.navigation.content.FlywheelBearingBlock;
import team.useless.therift.navigation.content.FlywheelBearingBlockEntity;
import team.useless.therift.navigation.content.RiftConnectorBlock;
import team.useless.therift.navigation.content.RiftConnectorBlockEntity;
import team.useless.therift.navigation.content.RiftConsoleBlock;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.content.RiftEmitterBlock;
import team.useless.therift.navigation.content.RiftEmitterBlockEntity;
import team.useless.therift.navigation.content.RiftGeneratorBlock;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade compat (optional). Jade finds this plugin by itself thanks to the annotation, and only if it is installed: no
 * other class of the mod references Jade. The providers are in {@link RiftJadeProviders}; each sends from the server
 * what the client does not know, then displays it.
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
