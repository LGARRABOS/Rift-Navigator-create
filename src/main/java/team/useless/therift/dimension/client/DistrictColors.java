package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.QuarterContent;
import team.useless.therift.dimension.village.ServiceBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Tints of the posts: 0 the pennant, 1 the crystal. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class DistrictColors {
    private DistrictColors() {
    }

    @SubscribeEvent
    public static void blocks(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, layer) -> layer < 0 || pos == null ? 0xFFFFFF : Districts.colorNear(pos, layer == 1), QuarterContent.POST.get());
        // line of the base: colour of the quarter, off when the service gives nothing
        event.register((state, level, pos, layer) -> {
            if (layer < 0 || pos == null) {
                return 0xFFFFFF;
            }
            final int color = Districts.colorNear(pos, true);
            return state.getValue(ServiceBlock.STAGE) > 0 ? color : DistrictHud.mix(color, 0x15101C, 0.6f);
        }, QuarterContent.all());
    }
}
