package team.useless.therift.dimension.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import team.useless.therift.TheRift;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.function.DoubleSupplier;

/**
 * Keeps the mod's fog when another mod erases Minecraft's (the team, 27 December 2026: with Distant Horizons, night and storm no longer hid
 * anything). Distant Horizons pushes the fog to infinity at the end of {@code FogRenderer.setupFog}, after NeoForge's event: {@code
 * mixin/FogRendererMixin} notes here the distances coming out of that event, then puts them back last of all. Only when an effect of the
 * mod needs it ({@link #claim}): the rest of the time, the other mod's choice is respected.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SteadyFog {
    /**
     * Distance in blocks of the distant terrain drawn by another mod, 0 without one (see {@code
     * compat/DimensionDistantHorizons}).
     */
    public static DoubleSupplier farTerrain = () -> 0;

    /** Fog need of the current frame: 0 none, 1 the mod's fog as is. */
    private static float claim;
    private static boolean noted;
    private static float start, end;
    private static FogShape shape = FogShape.SPHERE;
    /** For the distant terrain: same fog as the blocks. */
    private static float farClaim, farStart, farEnd;

    private SteadyFog() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("distanthorizons")) {
            event.enqueueWork(() -> {
                try {
                    team.useless.therift.dimension.compat.DimensionDistantHorizons.register();
                } catch (LinkageError | RuntimeException e) {
                    TheRift.LOGGER.warn("Distant Horizons : version inconnue, son terrain lointain ne suivra pas la nuit ni les tempetes", e);
                }
            });
        }
    }

    /** To call in {@code ViewportEvent.RenderFog}, on every frame where the mod sets the fog; the strongest wins. */
    static void claim(float strength) {
        claim = Math.max(claim, Mth.clamp(strength, 0f, 1f));
    }

    /** The terrain's need for fog, from 0 to 1; at 1, nothing shows beyond the blocks. */
    public static float farClaim() {
        return farClaim;
    }

    public static float farStart() {
        return farStart;
    }

    public static float farEnd() {
        return farEnd;
    }

    // ---- called by mixin/FogRendererMixin, in this order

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
            // night falls: the fog comes from the end of the distant terrain, instead of springing up at the edge of
            // the blocks
            farEnd = slide(range, end);
            farStart = slide(range * 0.4f, Math.max(1f, start));
        }
        if (RenderSystem.getShaderFogEnd() > end + 0.5f || RenderSystem.getShaderFogStart() > end) { // erased or pushed away by another mod
            RenderSystem.setShaderFogStart(farStart);
            RenderSystem.setShaderFogEnd(farEnd);
            RenderSystem.setShaderFogShape(shape);
        }
    }

    /**
     * From {@code from} to {@code to} depending on the need, proportionally: each instant removes the same share of the
     * view.
     */
    private static float slide(float from, float to) {
        return to * (float) Math.pow(from / to, 1f - farClaim);
    }
}
