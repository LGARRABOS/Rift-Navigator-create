package fr.luc.therift.dimension.compat;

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
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.client.SceneCamera;
import fr.luc.therift.dimension.client.SteadyFog;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Distant Horizons (facultatif, client seulement) : son terrain lointain a son propre brouillard, regle en part de sa distance d'affichage.
 * Quand le mod epaissit le sien (nuit, tempete, regard, biome, voix), le lointain prend le meme, puis n'est plus montre du tout : sans cela,
 * il resterait en silhouettes unies sur le ciel, qui est dessine sans brouillard. Rien d'autre ne doit nommer cette classe.
 */
public final class DimensionDistantHorizons {
    /** Son brouillard (exponentiel au carre, densite 2,5) etire pour suivre au plus pres celui de Minecraft entre les memes distances. */
    private static final float STRETCH = 1.3f, DENSITY = 2.5f;
    /** Terrain de Minecraft complet jusqu'a cette part de sa distance d'affichage : rien a boucher ; plus petite valeur que le mod accepte. */
    private static final float FULL = 0.85f, NEAREST = 0.05f;
    /** Brouillard du lointain coupe par le joueur dans ses reglages : remis le temps de l'effet. */
    private static boolean forced;
    /** Distance d'ou commence son terrain, en part de la distance d'affichage de Minecraft, changee le temps d'une cinematique ; -1 : son reglage. */
    private static float from = -1f;
    /** Fondu du vrai terrain vers le sien coupe le temps d'une cinematique ({@link #solid}) ; impossible avec cette version du mod. */
    private static boolean solid, stuck;

    private DimensionDistantHorizons() {
    }

    public static void register() {
        DhApi.events.bind(DhApiBeforeRenderEvent.class, new Before());
        DhApi.events.bind(DhApiBeforeRenderPassEvent.class, new Pass());
        DhApi.events.bind(DhApiBeforeFogRenderEvent.class, new Fog());
        SteadyFog.farTerrain = DimensionDistantHorizons::range;
    }

    /** Distance d'affichage du lointain, en blocs ; 0 s'il n'est pas dessine. */
    private static float range() {
        if (DhApi.Delayed.configs == null) {
            return 0f;
        }
        final IDhApiGraphicsConfig graphics = DhApi.Delayed.configs.graphics();
        return graphics.renderingEnabled().getValue() ? graphics.chunkRenderDistance().getValue() * 16f : 0f;
    }

    /**
     * Il laisse vide autour de la camera, ou il compte sur les troncons de Minecraft. Pendant une cinematique, tant qu'il en manque pres de la
     * camera, son terrain commence la ou ils s'arretent : jamais de trou.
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
     * Il remplace peu a peu le vrai terrain par le sien, a partir d'une distance qui depend de la precedente et de la vitesse de la camera : au
     * plus pres, tout disparaissait a 30 blocs. Pendant une cinematique, le vrai terrain reste entier et le sien ne se voit que la ou il en
     * manque. Ces deux reglages ne sont pas dans son API : sans eux, tout le reste marche encore.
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

    /** Il efface lui-meme ce reglage au debut de chaque image, apres nous (sa liste de dimensions ignorees) : on le remet avant le dessin. */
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
