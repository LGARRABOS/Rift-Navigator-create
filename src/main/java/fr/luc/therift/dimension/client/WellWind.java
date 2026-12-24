package fr.luc.therift.dimension.client;

import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/** Vent du puits du Gardien : boucle stereo, sans position, tant que le serveur dit que le joueur y est. */
public final class WellWind {
    private static int left;

    private WellWind() {
    }

    public static void hear() {
        left = 30;
    }

    static void tick(Minecraft mc) {
        if (left > 0 && mc.level != null) {
            left--;
            LoopSounds.keep(WellWind.class, SoundContent.WELL_AMBIENT.get(), SoundSource.AMBIENT, null, 0.6f, 1f);
        } else {
            left = 0;
        }
    }
}
