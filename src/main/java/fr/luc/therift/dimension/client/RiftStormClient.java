package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWeather;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.dimension.content.RiftPulse;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Tempete de faille cote client (le brouillard et le ciel sont dans {@link RiftFog} et {@link RiftSky}) : poussiere et
 * etincelles violettes portees par le vent autour du joueur, souffle du vent (son de Minecraft en attendant un son propre).
 * Sous terre, la tempete ne se sent pas : {@link #felt} suit la lumiere du ciel a l'endroit de la camera.
 * Annonce aussi le debut et la fin de la phase sombre (barre d'action et son grave).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftStormClient {
    private static Boolean lastLit;
    /** Part de la tempete qui atteint la camera : 1 a l'air libre, 0 la ou la lumiere du ciel n'arrive plus. */
    private static float open = 1f, openBefore = 1f;

    private RiftStormClient() {
    }

    /** Force de la tempete telle qu'on la ressent a l'endroit de la camera (0 dans un souterrain). */
    static float felt(Level level, float partialTick) {
        return RiftWeather.storm(level, partialTick) * openSky(partialTick);
    }

    /** 1 a l'air libre, 0 dans un souterrain. */
    static float openSky(float partialTick) {
        return Mth.lerp(partialTick, openBefore, open);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.dimension() != RiftWorld.LEVEL) {
            lastLit = null;
            return;
        }
        // annonce discrete du changement de phase, avec un son grave
        final boolean lit = RiftPulse.lit(mc.level);
        if (lastLit != null && lastLit != lit) {
            mc.player.displayClientMessage(Component.translatable(lit ? "message.therift.dark_ends" : "message.therift.dark_begins"), true);
            mc.player.playSound(lit ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 0.6f, 0.5f);
        }
        lastLit = lit;
        WellWind.tick(mc);
        // une seconde pour passer de l'air libre au souterrain, et l'inverse
        final int sky = mc.level.getBrightness(LightLayer.SKY, mc.gameRenderer.getMainCamera().getBlockPosition());
        openBefore = open;
        open = Mth.approach(open, Mth.clamp(sky / 8f, 0f, 1f), 0.05f);
        final float storm = felt(mc.level, 0f);
        if (storm <= 0f) {
            return;
        }
        final Vec3 eye = mc.player.getEyePosition();
        final RandomSource random = mc.level.getRandom();
        final int count = Math.round(14 * storm);
        for (int i = 0; i < count; i++) {
            final double x = eye.x + (random.nextDouble() - 0.5) * 32, y = eye.y + (random.nextDouble() - 0.4) * 16;
            final double z = eye.z + (random.nextDouble() - 0.5) * 32;
            // vent : derive commune vers l'est, rafales verticales
            final double vx = 0.25 + random.nextDouble() * 0.2, vy = (random.nextDouble() - 0.5) * 0.08, vz = 0.06;
            mc.level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.WHITE_ASH, x, y, z, vx, vy, vz);
        }
        LoopSounds.keep("rift_storm_wind", SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, null, 0.35f * storm, 0.55f);
    }
}
