package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.quest.CompassGoal;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.GlobalPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Aiguille de la boussole de faille : meme calcul que la boussole de Minecraft, elle tourne au hasard sans destination. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class CompassClient {
    private CompassClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ItemContent.RIFT_COMPASS.get(), TheRift.id("angle"),
                new CompassItemPropertyFunction((level, stack, entity) -> {
                    final CompassGoal goal = stack.get(ItemContent.COMPASS_GOAL);
                    return goal == null ? null : GlobalPos.of(RiftWorld.LEVEL, goal.pos());
                })));
    }
}
