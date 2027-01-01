package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.quest.CompassGoal;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.GlobalPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Needle of the rift compass: same computation as Minecraft's compass, it spins randomly without a destination. */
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
