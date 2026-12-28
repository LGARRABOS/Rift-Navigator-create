package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/**
 * Lumiere claire des recifs (Luc, 27 decembre 2026 : le rendu plus lumineux de ses images « colle mieux a l'ambiance du biome ») :
 * ciel et brouillard mauve pale, ombres douces. Seulement dans la phase calme et sans tempete, seulement si la camera est dans les recifs ;
 * deux secondes pour passer d'une lumiere a l'autre.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ReefLight {
    /** Couleurs du ciel : zenith, horizon (et brouillard), sous l'horizon. */
    private static final float[] TOP = {0.275f, 0.165f, 0.50f}, HORIZON = {0.69f, 0.53f, 0.81f}, LOW = {0.375f, 0.26f, 0.55f};
    private static final float STEP = 1 / 40f;
    private static float amount, before;
    private static Level last;

    private ReefLight() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        final boolean reefs = mc.level.dimension() == RiftWorld.LEVEL
                && mc.level.getBiome(mc.gameRenderer.getMainCamera().getBlockPosition()).is(RiftWorld.REEFS);
        before = amount;
        amount = Mth.approach(amount, reefs ? 1f : 0f, STEP);
        if (last != mc.level) { // arrivee dans le monde : pas de fondu
            last = mc.level;
            before = amount = reefs ? 1f : 0f;
        }
    }

    /** 0 : lumiere ordinaire de The Rift ; 1 : pleine lumiere des recifs. {@code dark} : noirceur du moment. */
    static float amount(float partialTick, float dark) {
        return Mth.lerp(partialTick, before, amount) * (1f - dark);
    }

    /** Lumiere du ciel : l'ombre s'eclaircit, le vert perdu par la teinte de The Rift revient. Rien sans lumiere du ciel (grottes). */
    static void lightmap(Vector3f colors, float sky, float k) {
        if (k <= 0f || sky <= 0f) {
            return;
        }
        final float open = 0.1f * sky + 0.95f * sky * Mth.sqrt(sky);
        colors.set(Mth.lerp(k, colors.x(), Math.max(colors.x(), Math.min(1f, open))),
                Mth.lerp(k, colors.y(), Math.max(colors.y(), Math.min(1f, open * 0.96f))),
                Mth.lerp(k, colors.z(), Math.max(colors.z(), Math.min(1f, open))));
    }

    /** Voute a la hauteur {@code e} (-1 en bas, 1 au zenith). */
    static void sky(float[] out, float e, float wave, float k) {
        final float t = e >= 0f ? Math.min(1f, e * 1.9f) : Math.min(1f, -e * 2.2f);
        final float[] end = e >= 0f ? TOP : LOW;
        // tout pres de l'horizon, exactement la couleur du brouillard : les iles lointaines s'y fondent
        final float w = Mth.lerp(t, 1f, wave);
        for (int i = 0; i < 3; i++) {
            out[i] = Mth.lerp(k, out[i], Math.min(1f, Mth.lerp(t, HORIZON[i], end[i]) * w));
        }
    }

    static float fog(int i, float color, float k) {
        return Mth.lerp(k, color, HORIZON[i]);
    }
}
