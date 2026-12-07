package fr.luc.riftnavigator.client;

import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.warp.JumpInertia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Cote client de {@link JumpInertia} : apres un saut, efface chaque tick la vitesse que Sable fait heriter
 * au joueur local de son vaisseau, pour qu'il ne soit pas projete en se levant de son siege.
 */
@EventBusSubscriber(modid = RiftNavigator.MOD_ID, value = Dist.CLIENT)
public final class JumpSettleClient {

    private static int ticksLeft;

    private JumpSettleClient() {
    }

    public static void start(int ticks) {
        ticksLeft = Math.max(ticksLeft, ticks);
        tick();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (ticksLeft > 0) {
            tick();
        }
    }

    private static void tick() {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            // Changement de dimension en cours : on attend que le joueur soit de retour.
            return;
        }
        JumpInertia.clear(player);
        ticksLeft--;
    }
}
