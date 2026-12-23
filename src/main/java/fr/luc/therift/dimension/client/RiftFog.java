package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Brouillard par biome dans The Rift : epais dans l'abime, brume dans la foret petrifiee, normal ailleurs. La distance
 * glisse de 2 % par image vers la cible du biome sous la camera, pour ne pas sauter en passant d'un biome a l'autre.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftFog {
    /** Facteurs actuels de la distance lointaine et proche du brouillard (1 = brouillard vanilla). */
    private static float current = 1f, currentNear = 1f;

    private RiftFog() {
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
        // tempete de faille : brouillard bien plus court
        final float storm = fr.luc.therift.dimension.world.RiftWeather.storm(mc.level, (float) event.getPartialTick());
        far *= 1f - 0.75f * storm;
        near *= 1f - 0.9f * storm;
        // phase sombre : brouillard un peu plus proche (sa couleur assombrie dans RiftSky)
        final float dark = RiftSky.darkness(mc.level, (float) event.getPartialTick());
        far *= 1f - 0.35f * dark;
        near *= 1f - 0.5f * dark;
        current += (far - current) * 0.02f;
        currentNear += (near - currentNear) * 0.02f;
        if (current > 0.995f && currentNear > 0.995f) {
            return;
        }
        final float newFar = Math.max(16f, event.getFarPlaneDistance() * current);
        event.setFarPlaneDistance(newFar);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), newFar * 0.9f) * Math.max(0f, currentNear));
        event.setCanceled(true);
    }
}
