package team.useless.therift.dimension.compat;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.config.EDhApiMcRenderingFadeMode;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiFogFalloff;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiHeightFogMixMode;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue;
import com.seibel.distanthorizons.api.interfaces.config.client.IDhApiGraphicsConfig;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeFogRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderPassEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiCancelableEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiMutableFogRenderParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.core.config.Config;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.client.SceneCamera;
import team.useless.therift.dimension.client.SteadyFog;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Distant Horizons (optional, client only): its distant terrain has its own fog, set as a share of its render distance. When the mod
 * thickens its own (night, storm, gaze, biome, voice), the distance takes the same one, then is no longer shown at all: otherwise it would
 * remain as flat silhouettes against the sky, which is drawn without fog. Nothing else may name this class.
 */
public final class DimensionDistantHorizons {
    /** Its fog (exponential squared, density 2.5) stretched to follow Minecraft's as closely as possible between the same distances. */
    private static final float STRETCH = 1.3f, DENSITY = 2.5f;
    /** Minecraft's terrain complete up to this share of its render distance: nothing to fill; smallest value the mod accepts. */
    private static final float FULL = 0.85f, NEAREST = 0.05f;
    /** Distance fog turned off by the player in their settings: put back for the duration of the effect. */
    private static boolean forced;
    /**
     * Distance at which its terrain starts, as a share of Minecraft's render distance, changed for the duration of a cinematic; -1: its own
     * setting.
     */
    private static float from = -1f;
    /**
     * Fade from the real terrain to its own turned off for the duration of a cinematic ({@link #solid}); impossible with this
     * version of the mod.
     */
    private static boolean solid, stuck;

    private DimensionDistantHorizons() {
    }

    public static void register() {
        DhApi.events.bind(DhApiBeforeRenderEvent.class, new Before());
        DhApi.events.bind(DhApiBeforeRenderPassEvent.class, new Pass());
        DhApi.events.bind(DhApiBeforeFogRenderEvent.class, new Fog());
        SteadyFog.farTerrain = DimensionDistantHorizons::range;
    }

    /** Render distance of the distant terrain, in blocks; 0 if it is not drawn. */
    private static float range() {
        if (DhApi.Delayed.configs == null) {
            return 0f;
        }
        final IDhApiGraphicsConfig graphics = DhApi.Delayed.configs.graphics();
        return graphics.renderingEnabled().getValue() ? graphics.chunkRenderDistance().getValue() * 16f : 0f;
    }

    /**
     * It leaves the area around the camera empty, where it relies on Minecraft's chunks. During a cinematic, as long as some are missing near
     * the camera, its terrain starts where they stop: never a hole.
     */
    private static void fill() {
        if (DhApi.Delayed.configs == null) {
            return;
        }
        final int whole = SceneCamera.whole();
        final float view = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16f;
        final float wanted = whole < 0 || whole >= view * FULL ? -1f : Math.max(NEAREST, whole / view);
        if (wanted == from) {
            return;
        }
        from = wanted;
        final IDhApiConfigValue<Float> start = DhApi.Delayed.configs.graphics().overdrawPreventionRadius();
        if (wanted < 0f) {
            start.clearValue();
        } else {
            start.setValue(wanted, "The Rift");
        }
    }

    /**
     * It gradually replaces the real terrain with its own, from a distance that depends on the previous one and on the camera's speed: at the
     * closest, everything vanished at 30 blocks. During a cinematic, the real terrain stays whole and its own only shows where some is missing.
     * These two settings are not in its API: without them, everything else still works.
     */
    private static void solid() {
        final boolean wanted = SceneCamera.recent();
        if (wanted == solid || stuck) {
            return;
        }
        solid = wanted;
        try {
            Internal.set(wanted);
        } catch (LinkageError | RuntimeException e) {
            stuck = true;
            TheRift.LOGGER.warn("Distant Horizons : fondu du terrain impossible a couper pendant les cinematiques", e);
        }
    }

    private static final class Internal {
        static void set(boolean solid) {
            Config.Client.Advanced.Graphics.Quality.vanillaFadeMode.setApiValue(solid ? EDhApiMcRenderingFadeMode.NONE : null, solid ? "The Rift" : null);
            Config.Client.Advanced.Graphics.Culling.reduceOverdrawWithFastMovement.setApiValue(solid ? false : null, solid ? "The Rift" : null);
        }

        static void keep() {
            if (Config.Client.Advanced.Graphics.Quality.vanillaFadeMode.get() != EDhApiMcRenderingFadeMode.NONE) {
                Config.Client.Advanced.Graphics.Quality.vanillaFadeMode.setApiValue(EDhApiMcRenderingFadeMode.NONE, "The Rift");
            }
        }
    }

    /**
     * It erases this setting itself at the start of each frame, after us (its list of ignored dimensions): it is put back before the
     * drawing.
     */
    public static final class Pass extends DhApiBeforeRenderPassEvent {
        @Override
        public void beforeRender(DhApiEventParam<DhApiRenderParam> event) {
            if (solid && !stuck) {
                Internal.keep();
            }
        }
    }

    public static final class Before extends DhApiBeforeRenderEvent {
        @Override
        public void beforeRender(DhApiCancelableEventParam<DhApiRenderParam> event) {
            solid();
            fill();
            final boolean wanted = SteadyFog.farClaim() > 0f;
            if (wanted == forced || DhApi.Delayed.configs == null) {
                return;
            }
            forced = wanted;
            final IDhApiConfigValue<Boolean> fog = DhApi.Delayed.configs.graphics().fog().enableDhFog();
            if (wanted) {
                fog.setValue(true, "The Rift");
            } else {
                fog.clearValue();
            }
        }
    }

    public static final class Fog extends DhApiBeforeFogRenderEvent {
        @Override
        public void beforeRender(DhApiCancelableEventParam<DhApiBeforeFogRenderEvent.EventParam> event) {
            final float k = SteadyFog.farClaim(), range = range();
            if (k <= 0f || range <= 0f) {
                return;
            }
            final DhApiMutableFogRenderParam fog = event.value.getFogRenderParam();
            final float start = SteadyFog.farStart(), length = (SteadyFog.farEnd() - start) * Mth.lerp(Math.min(1f, 3f * k), 1f, STRETCH);
            fog.setFarFogFalloff(EDhApiFogFalloff.EXPONENTIAL_SQUARED);
            fog.setFarFogDensity(DENSITY);
            fog.setFarFogStartPercent(start / range);
            fog.setFarFogEndPercent((start + Math.max(1f, length)) / range);
            fog.setFarFogMinThickness(Mth.lerp(k, fog.getFarFogMinThickness(), 0f));
            fog.setFarFogMaxThickness(Mth.lerp(k, fog.getFarFogMaxThickness(), 1f));
            fog.setHeightFogMixingMode(EDhApiHeightFogMixMode.SPHERICAL);
        }
    }
}
