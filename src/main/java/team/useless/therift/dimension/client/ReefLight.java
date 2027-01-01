package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/**
 * Bright light of the reefs (the team, 27 December 2026: the brighter look of their pictures "fits the mood of the biome better"): pale mauve sky
 * and fog, soft shadows. Only in the calm phase and without a storm, only if the camera is in the reefs; two seconds to go from one light
 * to the other.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ReefLight {
    /** Sky colours: zenith, horizon (and fog), below the horizon. */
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
        if (last != mc.level) { // arriving in the world: no fade
            last = mc.level;
            before = amount = reefs ? 1f : 0f;
        }
    }

    /** 0: The Rift's ordinary light; 1: full reef light. {@code dark}: current darkness. */
    static float amount(float partialTick, float dark) {
        return reefs(partialTick) * (1f - dark);
    }

    /** 1 if the camera is in the reefs, 0 elsewhere. */
    static float reefs(float partialTick) {
        return Mth.lerp(partialTick, before, amount);
    }

    /** Sky light: shadows brighten, the green lost to The Rift's tint comes back. Nothing without sky light (caves). */
    static void lightmap(Vector3f colors, float sky, float k) {
        if (k <= 0f || sky <= 0f) {
            return;
        }
        final float open = 0.1f * sky + 0.95f * sky * Mth.sqrt(sky);
        colors.set(Mth.lerp(k, colors.x(), Math.max(colors.x(), Math.min(1f, open))),
                Mth.lerp(k, colors.y(), Math.max(colors.y(), Math.min(1f, open * 0.96f))),
                Mth.lerp(k, colors.z(), Math.max(colors.z(), Math.min(1f, open))));
    }

    /** Dome at height {@code e} (-1 at the bottom, 1 at the zenith). */
    static void sky(float[] out, float e, float wave, float k) {
        final float t = e >= 0f ? Math.min(1f, e * 1.9f) : Math.min(1f, -e * 2.2f);
        final float[] end = e >= 0f ? TOP : LOW;
        // very close to the horizon, exactly the fog colour: distant islands melt into it
        final float w = Mth.lerp(t, 1f, wave);
        for (int i = 0; i < 3; i++) {
            out[i] = Mth.lerp(k, out[i], Math.min(1f, Mth.lerp(t, HORIZON[i], end[i]) * w));
        }
    }

    static float fog(int i, float color, float k) {
        return Mth.lerp(k, color, HORIZON[i]);
    }
}
