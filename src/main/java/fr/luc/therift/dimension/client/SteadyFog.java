package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import fr.luc.therift.TheRift;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.function.DoubleSupplier;

/**
 * Garde le brouillard du mod quand un autre mod efface celui de Minecraft (Luc, 27 decembre 2026 : avec Distant Horizons, la nuit et la
 * tempete ne cachaient plus rien). Distant Horizons repousse le brouillard a l'infini a la fin de {@code FogRenderer.setupFog}, apres
 * l'evenement de NeoForge : {@code mixin/FogRendererMixin} note ici les distances sorties de cet evenement, puis les remet en tout dernier.
 * Seulement quand un effet du mod en a besoin ({@link #claim}) : le reste du temps, le choix de l'autre mod est respecte.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SteadyFog {
    /** Distance en blocs du terrain lointain dessine par un autre mod, 0 sans lui (voir {@code compat/DimensionDistantHorizons}). */
    public static DoubleSupplier farTerrain = () -> 0;

    /** Besoin de brouillard de l'image en cours : 0 aucun, 1 le brouillard du mod tel quel. */
    private static float claim;
    private static boolean noted;
    private static float start, end;
    private static FogShape shape = FogShape.SPHERE;
    /** Pour le terrain lointain : meme brouillard que les blocs. */
    private static float farClaim, farStart, farEnd;

    private SteadyFog() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("distanthorizons")) {
            event.enqueueWork(() -> {
                try {
                    fr.luc.therift.dimension.compat.DimensionDistantHorizons.register();
                } catch (LinkageError | RuntimeException e) {
                    TheRift.LOGGER.warn("Distant Horizons : version inconnue, son terrain lointain ne suivra pas la nuit ni les tempetes", e);
                }
            });
        }
    }

    /** A appeler dans {@code ViewportEvent.RenderFog}, a chaque image ou le mod regle le brouillard ; le plus fort l'emporte. */
    static void claim(float strength) {
        claim = Math.max(claim, Mth.clamp(strength, 0f, 1f));
    }

    /** Besoin de brouillard du terrain, de 0 a 1 ; a 1, rien ne se voit au-dela des blocs. */
    public static float farClaim() {
        return farClaim;
    }

    public static float farStart() {
        return farStart;
    }

    public static float farEnd() {
        return farEnd;
    }

    // ---- appeles par mixin/FogRendererMixin, dans cet ordre

    public static void begin() {
        claim = 0f;
        noted = false;
    }

    public static void note() {
        noted = true;
        start = RenderSystem.getShaderFogStart();
        end = RenderSystem.getShaderFogEnd();
        shape = RenderSystem.getShaderFogShape();
    }

    public static void restore(boolean terrain) {
        if (!terrain) {
            return;
        }
        farClaim = noted ? claim : 0f;
        if (farClaim <= 0f) {
            return;
        }
        farStart = start;
        farEnd = end;
        final float range = (float) farTerrain.getAsDouble();
        if (range > end && farClaim < 1f) {
            // la nuit tombe : le brouillard arrive du bout du terrain lointain, au lieu de surgir au bord des blocs
            farEnd = slide(range, end);
            farStart = slide(range * 0.4f, Math.max(1f, start));
        }
        if (RenderSystem.getShaderFogEnd() > end + 0.5f || RenderSystem.getShaderFogStart() > end) { // efface ou repousse par un autre mod
            RenderSystem.setShaderFogStart(farStart);
            RenderSystem.setShaderFogEnd(farEnd);
            RenderSystem.setShaderFogShape(shape);
        }
    }

    /** De {@code from} a {@code to} selon le besoin, en proportion : chaque instant retire la meme part de la vue. */
    private static float slide(float from, float to) {
        return to * (float) Math.pow(from / to, 1f - farClaim);
    }
}
