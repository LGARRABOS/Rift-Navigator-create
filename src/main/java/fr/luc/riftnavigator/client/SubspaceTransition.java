package fr.luc.riftnavigator.client;

import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Passage de la faille, cote client : eclat violet en fondu, champ de vision qui s'etire et camera qui tangue un
 * instant, a l'entree dans le sous-espace et a la sortie. Fait maison (pas d'Immersive Portals, choix de Luc).
 */
@EventBusSubscriber(modid = RiftNavigator.MOD_ID, value = Dist.CLIENT)
public final class SubspaceTransition {

    /** Duree de l'effet, en ticks. */
    private static final float DURATION = 30f;
    private static long start = -100;
    /** Jusqu'a quand (horloge reelle) un ecran de chargement est attendu pour un passage de faille. */
    private static long expectUntil;

    private SubspaceTransition() {
    }

    /** Declenche l'effet (entree ou sortie). */
    public static void trigger() {
        final var level = Minecraft.getInstance().level;
        start = level == null ? 0 : level.getGameTime();
    }

    /** Intensite de 0 a 1 : montee en 4 ticks, puis fondu. */
    private static float intensity(float partialTick) {
        final var level = Minecraft.getInstance().level;
        if (level == null) {
            return 0f;
        }
        final float age = level.getGameTime() - start + partialTick;
        if (age < 0 || age > DURATION) {
            return 0f;
        }
        return age < 4f ? age / 4f : 1f - (age - 4f) / (DURATION - 4f);
    }

    public static void expectLoading() {
        expectUntil = System.currentTimeMillis() + 15_000L;
    }

    /**
     * L'ecran « Chargement du terrain » d'un changement de monde pendant un passage de faille est remplace par le
     * tunnel du sous-espace : traînees de lumiere qui jaillissent du centre de l'ecran. Le chargement dure autant,
     * mais il fait partie du voyage.
     */
    @SubscribeEvent
    public static void loadingScreen(net.neoforged.neoforge.client.event.ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)
                || System.currentTimeMillis() > expectUntil) {
            return;
        }
        event.setCanceled(true);
        final GuiGraphics g = event.getGuiGraphics();
        final int w = g.guiWidth();
        final int h = g.guiHeight();
        g.fill(0, 0, w, h, 0xFF0A0414);
        final float time = (System.currentTimeMillis() % 1_000_000L) / 50f;
        final float reach = (float) Math.hypot(w, h) / 2f;
        final java.util.Random random = new java.util.Random(0x5EED);
        for (int i = 0; i < 160; i++) {
            final float angle = random.nextFloat() * 360f;
            final float rate = 0.01f + random.nextFloat() * 0.02f;
            final float t = (random.nextFloat() + time * rate) % 1f;
            final float d0 = t * t * reach;
            final float d1 = Math.min(reach, d0 + 6f + 60f * t);
            final int alpha = (int) (255 * Math.min(1f, t * 3f));
            final int color = (alpha << 24) | (i % 4 == 0 ? 0x99D8FF : 0xD2B4FF);
            g.pose().pushPose();
            g.pose().translate(w / 2f, h / 2f, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle));
            g.fill((int) d0, 0, (int) d1, 1 + (int) (t * 2), color);
            g.pose().popPose();
        }
        g.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font,
                net.minecraft.network.chat.Component.translatable("message.riftnavigator.subspace.entered"),
                w / 2, h - 30, 0xFFC8A0FF);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, RiftNavigator.id("subspace_flash"),
                SubspaceTransition::renderFlash);
    }

    private static void renderFlash(GuiGraphics graphics, DeltaTracker delta) {
        final float k = intensity(delta.getGameTimeDeltaPartialTick(false));
        if (k <= 0f) {
            return;
        }
        final int alpha = (int) (Mth.clamp(k, 0f, 1f) * 230);
        // Coeur blanc-violet, bord plus sombre.
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (alpha << 24) | 0xC8A0FF);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        final float k = intensity((float) event.getPartialTick());
        if (k > 0f) {
            event.setFOV(event.getFOV() * (1.0 + 0.35 * k));
        }
    }

    @SubscribeEvent
    public static void angles(ViewportEvent.ComputeCameraAngles event) {
        final float k = intensity((float) event.getPartialTick());
        if (k > 0f) {
            final var level = Minecraft.getInstance().level;
            final float t = level == null ? 0f : level.getGameTime() + (float) event.getPartialTick();
            event.setRoll(event.getRoll() + Mth.sin(t * 0.9f) * 6f * k);
        }
    }
}
