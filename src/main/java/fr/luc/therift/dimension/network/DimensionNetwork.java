package fr.luc.therift.dimension.network;

import fr.luc.therift.dimension.client.RiftPassage;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Paquets de la dimension (le vortex sert aussi aux sauts de la navigation). */
public final class DimensionNetwork {
    private static final String VERSION = "1";

    private DimensionNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(PassagePayload.TYPE, PassagePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RiftPassage.start(payload.minMillis(), payload.otherLevel())));
    }
}
