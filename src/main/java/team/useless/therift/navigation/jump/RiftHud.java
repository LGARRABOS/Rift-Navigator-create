package team.useless.therift.navigation.jump;

import team.useless.therift.navigation.network.BannerPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * On-screen announcements, identical at departure and arrival: an announcement in the middle of the screen
 * (client/RiftBanner: readable without covering the screen) at key moments, and the action bar for continuous tracking. The
 * chat keeps only the reports (charge started, jump successful or refused).
 */
public final class RiftHud {

    private RiftHud() {
    }

    /** Line in the middle of the screen for {@code seconds} seconds. */
    public static void banner(Player player, Component text, int seconds) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        PacketDistributor.sendToPlayer(serverPlayer, new BannerPayload(text, seconds * 20));
    }

    /** Continuous tracking above the hotbar. */
    public static void status(Player player, Component text) {
        player.displayClientMessage(text, true);
    }
}
