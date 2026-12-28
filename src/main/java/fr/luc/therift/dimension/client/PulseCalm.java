package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/** Part de la phase sombre retiree a ce joueur parce qu'il est dans un donjon : fondu de deux secondes a l'entree et a la sortie. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class PulseCalm {
    private static final float STEP = 1 / 40f;
    private static boolean inside;
    private static float amount, before;
    @Nullable
    private static Level last;

    private PulseCalm() {
    }

    public static void receive(boolean calm) {
        inside = calm;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level != last) {
            // autre monde : le serveur le redira, sans fondu a rattraper
            last = mc.level;
            inside = false;
            amount = before = 0;
        }
        if (mc.level != null && !mc.isPaused()) {
            before = amount;
            amount = Mth.approach(amount, inside ? 1 : 0, STEP);
        }
    }

    static boolean isInside() {
        return inside;
    }

    /** 0 dehors, 1 dans un donjon. */
    static float amount(float partialTick) {
        return Mth.lerp(partialTick, before, amount);
    }
}
