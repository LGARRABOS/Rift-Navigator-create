package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.rift.NoFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Double saut avec un vol donne par un mod, refuse dans The Rift ({@link NoFlight}) : on dit pourquoi rien ne se passe. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class NoFlightClient {
    /** Delai entre les deux appuis, comme pour le vol creatif de Minecraft (ticks). */
    private static final int DOUBLE_JUMP = 7;
    private static boolean jumping;
    private static int sinceJump = DOUBLE_JUMP;

    private NoFlightClient() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.input == null) {
            return;
        }
        sinceJump = Math.min(DOUBLE_JUMP, sinceJump + 1);
        if (player.input.jumping && !jumping) {
            if (sinceJump < DOUBLE_JUMP && NoFlight.denied(player)) {
                NoFlight.tell(player);
            }
            sinceJump = 0;
        }
        jumping = player.input.jumping;
    }
}
