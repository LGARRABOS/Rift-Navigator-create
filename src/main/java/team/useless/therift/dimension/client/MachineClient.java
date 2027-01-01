package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.MachineContent;
import team.useless.therift.dimension.machine.MachineRecipes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client of the rift machines: screen, renderers, models of the animated parts. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class MachineClient {
    private MachineClient() {
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(MachineContent.MACHINE_MENU.get(), MachineScreen::new);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MachineContent.PROCESSOR_BE.get(), MachineRenderer::new);
        event.registerBlockEntityRenderer(MachineContent.DRILL_BE.get(), MachineRenderer::new);
        event.registerBlockEntityRenderer(team.useless.therift.dimension.content.DungeonContent.CREATURE_GENERATOR_BE.get(), GeneratorCageRenderer::new);
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        MachineRenderer.PARTS.values().forEach(event::register);
    }

    @EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
    public static final class Recipes {
        @SubscribeEvent
        public static void updated(RecipesUpdatedEvent event) {
            MachineRecipes.clear();
        }
    }
}
