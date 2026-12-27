package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Brouillard par biome dans The Rift : epais dans l'abime, brume dans la foret petrifiee, normal ailleurs. La distance
 * glisse en une seconde environ vers la cible du biome sous la camera, pour ne pas sauter en passant d'un biome a l'autre.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftFog {
    /** Facteurs actuels de la distance lointaine et proche du brouillard (1 = brouillard vanilla). */
    private static float current = 1f, currentNear = 1f;

    /** Part de la brume de la foret et de celle de l'abime, de 0 a 1 : elles glissent avec la distance, pour les voiles du ciel (voir RiftSky). */
    static float forest, abyss;

    /** Couleur du brouillard au plus noir de la phase sombre : celle du bas de la voute (voir RiftSky). */
    private static final float NIGHT_R = 0.060f, NIGHT_G = 0.030f, NIGHT_B = 0.090f;

    /** Part de la vue retiree a partir de laquelle notre brouillard remplace entierement celui d'un autre mod (voir SteadyFog) : un peu moins que la nuit seule. */
    private static final float FULL_CLAIM = 0.29f;

    /** Vitesse du glissement, par seconde : comptee en temps et non en images, sinon un PC lent garde le brouillard bien apres la nuit ou la tempete. */
    private static final float GLIDE = 2.4f;
    private static long lastTime;

    private RiftFog() {
    }

    /**
     * Phase sombre : Minecraft melange au brouillard la couleur de ciel du biome, qui, elle, ne s'assombrit pas ; les iles
     * lointaines devenaient des silhouettes claires sur un ciel presque noir. Le brouillard prend la couleur du ciel de nuit.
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
            // pas sous terre : le brouillard d'une grotte reste sombre
            final float open = reefs * RiftStormClient.openSky((float) event.getPartialTick());
            event.setRed(ReefLight.fog(0, event.getRed(), open));
            event.setGreen(ReefLight.fog(1, event.getGreen(), open));
            event.setBlue(ReefLight.fog(2, event.getBlue(), open));
        }
        final float dark = RiftSky.pulse(mc.level, (float) event.getPartialTick());
        // jamais plus clair qu'avant : cecite et obscurite restent noires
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
        // tempete de faille : brouillard bien plus court, sauf sous terre
        final float storm = RiftStormClient.felt(mc.level, (float) event.getPartialTick());
        far *= 1f - 0.75f * storm;
        near *= 1f - 0.9f * storm;
        // phase sombre : brouillard un peu plus proche (sa couleur assombrie dans RiftSky)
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
