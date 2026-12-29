package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.QuarterContent;
import fr.luc.therift.dimension.village.ServiceBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Teintes des bornes : 0 le fanion, 1 le cristal. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class DistrictColors {
    private DistrictColors() {
    }

    @SubscribeEvent
    public static void blocks(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, layer) -> layer < 0 || pos == null ? 0xFFFFFF : Districts.colorNear(pos, layer == 1), QuarterContent.POST.get());
        // filet du socle : couleur du quartier, eteint quand le service ne rend rien
        event.register((state, level, pos, layer) -> {
            if (layer < 0 || pos == null) {
                return 0xFFFFFF;
            }
            final int color = Districts.colorNear(pos, true);
            return state.getValue(ServiceBlock.STAGE) > 0 ? color : DistrictHud.mix(color, 0x15101C, 0.6f);
        }, QuarterContent.all());
    }
}
