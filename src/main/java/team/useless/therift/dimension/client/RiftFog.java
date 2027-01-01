package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Fog per biome in The Rift: thick in the abyss, mist in the petrified forest, normal elsewhere. The distance slides in
 * about a second towards the target of the biome under the camera, so as not to jump when going from one biome to another.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftFog {
    /** Current factors of the far and near fog distance (1 = vanilla fog). */
    private static float current = 1f, currentNear = 1f;

    /** Share of the forest's mist and of the abyss's, from 0 to 1: they slide with the distance, for the sky veils (see RiftSky). */
    static float forest, abyss;

    /** Fog colour at the darkest of the dark phase: that of the bottom of the dome (see RiftSky). */
    private static final float NIGHT_R = 0.060f, NIGHT_G = 0.030f, NIGHT_B = 0.090f;

    /** Share of the view removed from which our fog completely replaces another mod's (see SteadyFog): a little less than the night alone. */
    private static final float FULL_CLAIM = 0.29f;

    /** Sliding speed, per second: counted in time and not in frames, otherwise a slow PC keeps the fog long after the night or the storm. */
    private static final float GLIDE = 2.4f;
    private static long lastTime;

    private RiftFog() {
    }

    /**
     * Dark phase: Minecraft mixes the biome's sky colour into the fog, and that one does not darken; distant islands became
     * light silhouettes on an almost black sky. The fog takes the colour of the night sky.
     */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != RiftWorld.LEVEL
                || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        final float reefs = ReefLight.amount((float) event.getPartialTick(), RiftSky.felt(mc.level, (float) event.getPartialTick()));
        if (reefs > 0f && mc.player != null && !mc.player.hasEffect(MobEffects.BLINDNESS) && !mc.player.hasEffect(MobEffects.DARKNESS)
                && mc.level.getSkyFlashTime() <= 0) {
            // not underground: the fog of a cave stays dark
            final float open = reefs * RiftStormClient.openSky((float) event.getPartialTick());
            event.setRed(ReefLight.fog(0, event.getRed(), open));
            event.setGreen(ReefLight.fog(1, event.getGreen(), open));
            event.setBlue(ReefLight.fog(2, event.getBlue(), open));
        }
        final float dark = RiftSky.pulse(mc.level, (float) event.getPartialTick());
        // never lighter than before: blindness and darkness stay black
        event.setRed(Mth.lerp(dark, event.getRed(), Math.min(event.getRed(), NIGHT_R)));
        event.setGreen(Mth.lerp(dark, event.getGreen(), Math.min(event.getGreen(), NIGHT_G)));
        event.setBlue(Mth.lerp(dark, event.getBlue(), Math.min(event.getBlue(), NIGHT_B)));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != RiftWorld.LEVEL
                || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        final Holder<Biome> biome = mc.level.getBiome(BlockPos.containing(event.getCamera().getPosition()));
        float far = 1f, near = 1f;
        if (biome.is(RiftWorld.ABYSS)) {
            far = 0.12f;
            near = 0f;
        } else if (biome.is(RiftWorld.PETRIFIED_FOREST)) {
            far = 0.35f;
            near = 0.05f;
        }
        // rift storm: much shorter fog, except underground
        final float storm = RiftStormClient.felt(mc.level, (float) event.getPartialTick());
        far *= 1f - 0.75f * storm;
        near *= 1f - 0.9f * storm;
        // dark phase: fog a little closer (its colour darkened in RiftSky)
        final float dark = RiftSky.felt(mc.level, (float) event.getPartialTick());
        far *= 1f - 0.35f * dark;
        near *= 1f - 0.5f * dark;
        final long now = System.nanoTime();
        final float k = 1f - (float) Math.exp(-GLIDE * Math.min(1f, (now - lastTime) / 1e9f));
        lastTime = now;
        current += (far - current) * k;
        currentNear += (near - currentNear) * k;
        forest += ((biome.is(RiftWorld.PETRIFIED_FOREST) ? 1f : 0f) - forest) * k;
        abyss += ((biome.is(RiftWorld.ABYSS) ? 1f : 0f) - abyss) * k;
        if (current > 0.995f && currentNear > 0.995f) {
            return;
        }
        SteadyFog.claim((1f - current) / FULL_CLAIM);
        final float newFar = Math.max(16f, event.getFarPlaneDistance() * current);
        event.setFarPlaneDistance(newFar);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), newFar * 0.9f) * Math.max(0f, currentNear));
        event.setCanceled(true);
    }
}
