package team.useless.therift.dimension.client;

import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/** Wind of the Guardian's well: stereo loop, without a position, as long as the server says the player is in it. */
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
