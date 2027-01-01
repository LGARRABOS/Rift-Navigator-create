package team.useless.therift.navigation.client;

import team.useless.therift.navigation.network.AnchorViewPayload;
import team.useless.therift.navigation.network.ConsoleViewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client entry point of the server packets (never loaded on a dedicated server). */
public final class ClientHooks {

    private ClientHooks() {
    }

    public static void openAnchor(AnchorViewPayload payload) {
        Minecraft.getInstance().setScreen(new AnchorScreen(payload));
    }

    public static void showConsole(ConsoleViewPayload payload) {
        // The screen opens with the menu; this packet fills it then updates it.
        if (Minecraft.getInstance().screen instanceof ConsoleScreen screen && screen.pos().equals(payload.pos())) {
            screen.update(payload);
        }
    }

    public static void showBanner(team.useless.therift.navigation.network.BannerPayload payload) {
        RiftBanner.show(payload);
    }

    public static void showAnchorScan(team.useless.therift.navigation.network.AnchorScanPayload payload) {
        AnchorScanClient.show(payload);
    }

    /** Looping sound at a position of the world (see {@link team.useless.therift.dimension.client.LoopSounds}). */
    public static void loop(Object key, net.minecraft.sounds.SoundEvent event, net.minecraft.world.phys.Vec3 pos,
                            float volume, float pitch) {
        team.useless.therift.dimension.client.LoopSounds.keep(key, event, net.minecraft.sounds.SoundSource.BLOCKS, pos, volume, pitch);
    }

    public static void settleAfterJump(int ticks) {
        JumpSettleClient.start(ticks);
    }

    /** Readable name of a dimension: translation if it exists, otherwise its identifier. */
    public static Component dimensionName(String id) {
        if (id.isEmpty()) {
            return Component.literal("?");
        }
        return Component.translatableWithFallback("dimension." + id.replace(':', '.'), id);
    }
}
