package fr.luc.therift.dimension.compat;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiFogFalloff;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiHeightFogMixMode;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue;
import com.seibel.distanthorizons.api.interfaces.config.client.IDhApiGraphicsConfig;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeFogRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiCancelableEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiMutableFogRenderParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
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

    private DimensionDistantHorizons() {
    }

    public static void register() {
        DhApi.events.bind(DhApiBeforeRenderEvent.class, new Before());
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

    public static final class Before extends DhApiBeforeRenderEvent {
        @Override
        public void beforeRender(DhApiCancelableEventParam<DhApiRenderParam> event) {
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
