package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.network.ScenePayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Cinematique : fondu au noir, la camera suit un trajet donne par le serveur ({@link ScenePayload}), bandes noires et interface cachee, puis
 * retour au joueur, fige pendant ce temps ({@link SceneHold}). Seule la camera bouge ({@code mixin/CameraMixin}) : le joueur reste aux
 * commandes de son corps pour le serveur, sinon il serait expulse pour vol s'il etait en plein saut.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class SceneCamera {
    /** Fondu, et noir garde ensuite le temps que le decor de la-bas se dessine (ticks). */
    private static final int FADE = 8, BLACK = 10;
    /** Champ de vision, le meme pour tout le monde ; hauteur des bandes noires, en part de l'ecran. */
    private static final double FOV = 70;
    private static final float BARS = 0.11f;

    /** Vue de la camera a cet instant. */
    public record View(Vec3 at, float yaw, float pitch) {
    }

    @Nullable
    private static ScenePayload scene;
    private static ClientLevel level;
    private static int age;

    private SceneCamera() {
    }

    /** {@link SceneHold#keepsEscape}, pour {@code mixin/MinecraftPauseMixin}. */
    public static boolean keepsEscape() {
        return SceneHold.keepsEscape();
    }

    public static void start(ScenePayload payload) {
        final Minecraft mc = Minecraft.getInstance();
        if (payload.keys().isEmpty() || mc.level == null || SceneHold.active()) {
            return;
        }
        scene = payload;
        level = mc.level;
        age = 0;
        SceneHold.begin(SceneCamera::leave);
    }

    /** Fondu de sortie, tout de suite. */
    private static void leave() {
        age = Math.max(age, scene.length() - FADE);
    }

    private static boolean away() {
        return scene != null && age >= FADE && age < scene.length();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (scene == null || mc.isPaused()) {
            return;
        }
        age++;
        if (age == scene.length() - FADE) {
            SceneHold.closing();
        }
        if (age >= scene.length() + FADE || mc.level != level || mc.player == null || !mc.player.isAlive()) {
            stop();
        }
    }

    private static void stop() {
        if (scene != null) {
            scene = null;
            level = null;
            SceneHold.end();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        scene = null;
        level = null;
    }

    /** Vue a donner a la camera de Minecraft, ou null hors cinematique. */
    @Nullable
    public static View view(float partial) {
        return away() ? view(scene.keys(), age + (Minecraft.getInstance().isPaused() ? 0 : partial)) : null;
    }

    static View view(List<ScenePayload.Key> keys, float time) {
        int i = 0;
        while (i < keys.size() - 2 && time >= keys.get(i + 1).tick()) {
            i++;
        }
        final ScenePayload.Key a = keys.get(i), b = keys.get(Math.min(i + 1, keys.size() - 1));
        final float t = b.tick() <= a.tick() ? 1 : smooth(Mth.clamp((time - a.tick()) / (b.tick() - a.tick()), 0, 1));
        final float shake = Mth.lerp(t, a.shake(), b.shake());
        final Vec3 at = a.at().lerp(b.at(), t).add(shake * Mth.sin(time * 2.1f), shake * Mth.sin(time * 2.7f + 1), shake * Mth.sin(time * 2.4f + 2));
        final Vec3 to = a.look().lerp(b.look(), t).subtract(at);
        return new View(at, (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, (float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Depart et arrivee en douceur. */
    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (away()) {
            event.setFOV(FOV);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (away()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        if (away()) {
            event.setCanceled(true);
        }
    }

    /** Pendant le trajet, rien d'autre a l'ecran que l'image. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGui(RenderGuiEvent.Pre event) {
        if (away()) {
            draw(event.getGuiGraphics(), partial(event));
            event.setCanceled(true);
        }
    }

    /** Les deux fondus, chez le joueur, couvrent aussi l'interface. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void afterGui(RenderGuiEvent.Post event) {
        if (scene != null && !away()) {
            draw(event.getGuiGraphics(), partial(event));
        }
    }

    private static float partial(RenderGuiEvent event) {
        return Minecraft.getInstance().isPaused() ? 0 : event.getPartialTick().getGameTimeDeltaPartialTick(false);
    }

    /** Noir de l'ecran, de 0 a 1. */
    private static float darkness(float time) {
        final int end = scene.length();
        if (time < FADE + BLACK) {
            return Math.min(1, time / FADE);
        }
        return Mth.clamp(Math.max(1 - (time - FADE - BLACK) / FADE, 1 - Math.abs(time - end) / FADE), 0, 1);
    }

    private static void draw(GuiGraphics g, float partial) {
        final int w = g.guiWidth(), h = g.guiHeight();
        final float dark = darkness(age + partial);
        g.pose().pushPose();
        g.pose().translate(0, 0, 1000);
        if (away()) {
            final int bar = Math.round(h * BARS);
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
            SceneHold.drawSkip(g, w, h, 1 - dark, partial);
        }
        if (dark > 0.004f) {
            g.fill(0, 0, w, h, SceneHold.argb(dark, 0x000000));
        }
        g.flush();
        g.pose().popPose();
    }
}
