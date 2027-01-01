package team.useless.therift.navigation.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.EnergyContent;
import team.useless.therift.navigation.content.RiftContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import team.useless.therift.dimension.content.RiftCellItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Registrations specific to the client. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftClient {

    private RiftClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(RiftContent.GENERATOR_MENU.get(), GeneratorScreen::new);
        event.register(RiftContent.CONSOLE_MENU.get(), ConsoleScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RiftContent.RIFT.get(), RiftRenderer::new);
        event.registerBlockEntityRenderer(RiftContent.EMITTER_BE.get(), EmitterBeamRenderer::new);
        event.registerBlockEntityRenderer(RiftContent.CELL_CHARGER_BE.get(), CellChargerRenderer::new);
        event.registerBlockEntityRenderer(RiftContent.GENERATOR_BE.get(), KineticRotorRenderer.generator());
        event.registerBlockEntityRenderer(RiftContent.FLYWHEEL_BEARING_BE.get(), KineticRotorRenderer.flywheel());
        event.registerBlockEntityRenderer(RiftContent.RIFT_CONNECTOR_BE.get(), ConnectorArmRenderer::new);
        event.registerBlockEntityRenderer(RiftContent.CONNECTOR_ANCHOR_BE.get(), ConnectorArmRenderer::new);
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        // Crystal of the emitter, drawn separately so that it turns while charging.
        event.register(EmitterBeamRenderer.CRYSTAL);
        event.register(EmitterBeamRenderer.CRYSTAL_T2);
        event.register(EmitterBeamRenderer.CRYSTAL_T3);
        // Rotors of the generator and the flywheel bearing (the blockstate draws only the frame).
        event.register(KineticRotorRenderer.GENERATOR_ROTOR);
        event.register(KineticRotorRenderer.GENERATOR_ROTOR_CHARGING);
        event.register(KineticRotorRenderer.FLYWHEEL_ROTOR);
        event.register(ConnectorArmRenderer.ARM);
    }

    /** Icons by state: blank or engraved key, empty or charged cell (item model overrides). */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            net.createmod.ponder.foundation.PonderIndex.addPlugin(new team.useless.therift.navigation.client.ponder.RiftPonderPlugin());
            ItemProperties.register(RiftContent.ANCHOR_KEY.get(),
                    ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "blank"),
                    (stack, level, entity, seed) -> stack.has(RiftContent.ANCHOR_KEY_DATA.get()) ? 0f : 1f);
            ItemProperties.register(EnergyContent.RIFT_CELL.get(),
                    ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "empty"),
                    (stack, level, entity, seed) -> RiftCellItem.charge(stack) == 0 ? 1f : 0f);
            ItemProperties.register(EnergyContent.RIFT_CELL_REINFORCED.get(),
                    ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "empty"),
                    (stack, level, entity, seed) -> RiftCellItem.charge(stack) == 0 ? 1f : 0f);
        });
    }
}
