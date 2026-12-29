package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.client.menu.WakingCompass;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Place de {@link WakingCompass} a l'ecran : par-dessus les mini-cartes des autres mods, donc en tout dernier, et les effets de potion pousses a sa gauche. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class WakingCompassHud {
    private static boolean moved;

    private WakingCompassHud() {
    }

    private static boolean hidden() {
        return Minecraft.getInstance().options.hideGui || SceneHold.active() || RiftPassage.active();
    }

    // ------------------------------------------------------------------ mini-cartes des autres mods

    /**
     * La mini-carte de JourneyMap touche la notre : elle ne se dessine pas, sinon ses bords depassent autour du cadran. Placee ailleurs, elle reste.
     * Lu par son nom : JourneyMap n'est pas une dependance.
     */
    public static boolean coversJourneyMap(Object map) {
        if (hidden() || WakingCompass.width() == 0) {
            return false;
        }
        try {
            final Object vars = map.getClass().getMethod("getDisplayVars").invoke(map);
            final var window = Minecraft.getInstance().getWindow();
            return vars != null && covers(number(vars, "textureX") / window.getWidth(), number(vars, "textureY") / window.getHeight(),
                    number(vars, "minimapWidth") / window.getWidth());
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    public static boolean coversXaero(Object place) {
        if (hidden() || WakingCompass.width() == 0) {
            return false;
        }
        try {
            return covers(number(place, "x") / number(place, "screenWidth"), number(place, "y") / number(place, "screenHeight"),
                    number(place, "w") / number(place, "screenWidth"));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static float number(Object from, String field) throws ReflectiveOperationException {
        return from.getClass().getField(field).getInt(from);
    }

    /** Place d'une mini-carte, en parts de l'ecran. */
    private static boolean covers(float left, float top, float wide) {
        final var window = Minecraft.getInstance().getWindow();
        return left + wide > 1 - WakingCompass.width() / window.getGuiScaledWidth() && top < WakingCompass.height() / window.getGuiScaledHeight();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGui(RenderGuiEvent.Post event) {
        if (!hidden()) {
            WakingCompass.draw(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeEffects(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.EFFECTS) && !event.isCanceled() && !hidden()) {
            final float width = WakingCompass.width();
            moved = width > 0;
            if (moved) {
                event.getGuiGraphics().pose().pushPose();
                event.getGuiGraphics().pose().translate(-width, 0, 0);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterEffects(RenderGuiLayerEvent.Post event) {
        if (moved && event.getName().equals(VanillaGuiLayers.EFFECTS)) {
            moved = false;
            event.getGuiGraphics().pose().popPose();
        }
    }
}
