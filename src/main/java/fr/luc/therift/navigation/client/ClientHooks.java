package fr.luc.therift.navigation.client;

import fr.luc.therift.navigation.network.AnchorViewPayload;
import fr.luc.therift.navigation.network.ConsoleViewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Point d'entree client des paquets serveur (n'est jamais charge sur un serveur dedie). */
public final class ClientHooks {

    private ClientHooks() {
    }

    public static void openAnchor(AnchorViewPayload payload) {
        Minecraft.getInstance().setScreen(new AnchorScreen(payload));
    }

    public static void showConsole(ConsoleViewPayload payload) {
        // L'ecran s'ouvre avec le menu ; ce paquet le remplit puis le met a jour.
        if (Minecraft.getInstance().screen instanceof ConsoleScreen screen && screen.pos().equals(payload.pos())) {
            screen.update(payload);
        }
    }

    public static void showBanner(fr.luc.therift.navigation.network.BannerPayload payload) {
        RiftBanner.show(payload);
    }

    public static void showAnchorScan(fr.luc.therift.navigation.network.AnchorScanPayload payload) {
        AnchorScanClient.show(payload);
    }

    /** Son en boucle a une position du monde (voir {@link fr.luc.therift.dimension.client.LoopSounds}). */
    public static void loop(Object key, net.minecraft.sounds.SoundEvent event, net.minecraft.world.phys.Vec3 pos,
                            float volume, float pitch) {
        fr.luc.therift.dimension.client.LoopSounds.keep(key, event, net.minecraft.sounds.SoundSource.BLOCKS, pos, volume, pitch);
    }

    public static void settleAfterJump(int ticks) {
        JumpSettleClient.start(ticks);
    }

    /** Nom lisible d'une dimension : traduction si elle existe, sinon son identifiant. */
    public static Component dimensionName(String id) {
        if (id.isEmpty()) {
            return Component.literal("?");
        }
        return Component.translatableWithFallback("dimension." + id.replace(':', '.'), id);
    }
}
