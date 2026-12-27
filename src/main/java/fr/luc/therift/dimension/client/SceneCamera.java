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
    /** Moment du trajet montre a l'image precedente, moment vrai, et duree habituelle d'une image (ticks). */
    private static float shown, clock, frame;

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
        shown = clock = frame = 0;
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
        return away() ? view(scene.keys(), advance(age + (Minecraft.getInstance().isPaused() ? 0 : partial))) : null;
    }

    /**
     * Une image en retard (decor a dessiner derriere la porte) ne fait pas sauter la camera : elle garde son allure, puis rattrape le temps
     * perdu en allant un peu plus vite (Luc, 27 decembre 2026 : la cinematique saccadait).
     */
    static float advance(float now) {
        final float passed = now - clock;
        if (passed <= 0) {
            return shown;
        }
        clock = now;
        if (frame == 0) {
            // premiere image du trajet
            shown = now;
            frame = Math.min(passed, 1);
            return shown;
        }
        shown = Math.min(now, shown + Math.min(passed, frame * 1.5f) * 1.15f);
        frame += (Math.min(passed, 3) - frame) * 0.1f;
        return shown;
    }

    static View view(List<ScenePayload.Key> keys, float time) {
        int i = 0;
        while (i < keys.size() - 2 && time >= keys.get(i + 1).tick()) {
            i++;
        }
        final ScenePayload.Key a = keys.get(i), b = keys.get(Math.min(i + 1, keys.size() - 1));
        final float t = b.tick() <= a.tick() ? 1 : smooth(Mth.clamp((time - a.tick()) / (b.tick() - a.tick()), 0, 1));
        final float shake = Mth.lerp(t, a.shake(), b.shake());
        // grondement lent, qui deplace la camera sans tourner le regard : a huit battements par seconde, il passait pour des saccades
        final Vec3 at = a.at().lerp(b.at(), t), to = a.look().lerp(b.look(), t).subtract(at);
        return new View(at.add(shake * Mth.sin(time * 0.47f), shake * Mth.sin(time * 0.61f + 1), shake * Mth.sin(time * 0.53f + 2)),
                (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, (float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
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
