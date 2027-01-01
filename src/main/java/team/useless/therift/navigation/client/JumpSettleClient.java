package team.useless.therift.navigation.client;

import team.useless.therift.TheRift;
import team.useless.therift.navigation.warp.JumpInertia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Client side of {@link JumpInertia}: after a jump, erases every tick the speed Sable makes the local player inherit
 * from their ship, so that they are not flung when standing up from their seat.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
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
            // Dimension change in progress: we wait for the player to be back.
            return;
        }
        JumpInertia.clear(player);
        ticksLeft--;
    }
}
