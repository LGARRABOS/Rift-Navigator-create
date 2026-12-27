package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.network.GazeEyesPayload;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Le regard, cote client ({@code rift/BiomeGaze}) : rien ne se voit du dehors (demande de Luc). Des qu'on entre dans un biome ferme, un oeil nait
 * dans le ciel au-dessus de l'ile, s'ouvre, le ciel s'assombrit, le coeur bat et les bords de l'ecran se referment tant qu'on y reste. Quand un
 * biome s'ouvre, l'oeil se ferme une derniere fois a l'ecran et s'efface.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class GazeClient {
    /** Ages de l'oeil, en ticks depuis sa naissance : paupieres formees, grand ouvert d'un coup, ouvert, fin de l'onde. */
    private static final float FORMED = 54, WIDE = 72, OPENED = 82, AGE_END = 110;
    /** Il regarde encore ce temps le joueur sorti (le vortex d'un rejet dure presque autant), puis se referme et se defait. */
    private static final int LINGER = 40;
    /** Hauteur de la fente dans le dessin. */
    private static final float SEAM = -6;
    /** Hauteur du centre de l'oeil, et taille d'une unite de dessin en blocs (l'oeil en fait 92 de large). */
    private static final double HEIGHT = 290, UNIT = 2.4;
    /** A cette distance de l'ile, en blocs, il a disparu. */
    private static final double LOST = 450;
    /** La musique reste coupee encore ce temps apres s'etre eloigne (ticks). */
    private static final int HUSH = 160;
    private static final float CELL = 1.6f;
    private static final float SKY = 92f;
    /** Scene d'ouverture : l'oeil s'ouvre, regarde, se ferme (ticks). */
    private static final int OPENING = 25, LOOK = 60, CLOSED = 90, END = 115;

    private static final class Eye {
        final GazeEyesPayload.Eye island;
        float age, ageBefore;
        int linger;
        boolean awake, gone;

        Eye(GazeEyesPayload.Eye island) {
            this.island = island;
        }

        /** Distance approchee a la cote : {@code depth} ne compte pas plus loin qu'un rayon. */
        double away(Vec3 at) {
            return Math.hypot(at.x - island.x(), at.z - island.z()) - island.radius();
        }
    }

    private static final List<Eye> EYES = new ArrayList<>();
    private static final ArrayDeque<String> FREED = new ArrayDeque<>();
    private static float strainTarget, strain, strainBefore;
    private static boolean strainRises;
    /** Malaise de l'approche et du regard, de 0 a 1. */
    private static float dread, dreadBefore;
    private static float beat, beatBefore;
    private static int scene = -1;
    private static int hush;
    private static String freed = "";

    private GazeClient() {
    }

    public static void receive(GazeEyesPayload payload) {
        for (Eye eye : EYES) {
            eye.gone = !payload.eyes().contains(eye.island);
        }
        for (GazeEyesPayload.Eye island : payload.eyes()) {
            if (EYES.stream().noneMatch(eye -> eye.island.equals(island))) {
                EYES.add(new Eye(island));
            }
        }
        if (!payload.freed().isEmpty()) {
            FREED.add(payload.freed());
        }
    }

    public static void strain(float value) {
        if (value != strainTarget) {
            strainRises = value > strainTarget;
        }
        strainTarget = value;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        EYES.clear();
        FREED.clear();
        strainTarget = strain = strainBefore = dread = dreadBefore = 0;
        strainRises = false;
        scene = -1;
        hush = 0;
    }

    /** Pas de musique des que l'oeil parait ({@link RiftMusic}) : il ne reste que le coeur. */
    static boolean silent() {
        return hush > 0;
    }

    /** Ciel, brouillard et lumiere s'assombrissent avec lui. */
    static float dread(float partial) {
        return Mth.lerp(partial, dreadBefore, dread);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        final LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) {
            return;
        }
        final boolean here = mc.level.dimension() == RiftWorld.LEVEL;
        final boolean spared = player.isCreative() || player.isSpectator();
        final Vec3 at = TheRift.worldPosition.apply(mc.level, player.position());
        boolean watched = false;
        for (Eye eye : EYES) {
            final double depth = eye.island.depth(at.x, at.z);
            // tout au bord, le serveur se fie au biome sous les pieds : le temps qui s'use le dit
            final boolean inside = here && !eye.gone && (depth > 0 || depth > -10 && strainRises);
            watched |= inside;
            eye.ageBefore = eye.age;
            eye.linger = inside ? LINGER : Math.max(0, eye.linger - 1);
            eye.awake = inside;
            if (inside) {
                // presse, il s'ouvre plus vite : on doit toujours l'avoir vu ouvert avant d'etre rejete
                final float left = Math.max(4, 0.6f * (1 - strainTarget) * BiomeGaze.LEAVE_TICKS);
                eye.age = Math.min(AGE_END, eye.age + Mth.clamp((OPENED - eye.age) / left, 1, 6));
                if (eye.ageBefore == 0) {
                    play(mc, SoundContent.RIFT_OPEN.get(), 0.5f, 0.8f);
                }
                if (eye.ageBefore < WIDE && eye.age >= WIDE) {
                    play(mc, SoundContent.VOICE.get(), 0.6f, 0.9f);
                }
            } else if (eye.linger == 0 || eye.gone) {
                // il se referme et se defait, comme il est venu
                eye.age = Math.max(0, Math.min(eye.age, OPENED) - 1.5f);
            }
            // teleporte au loin : il ne suit pas le joueur
            if (!here || eye.away(at) > LOST) {
                eye.age = eye.ageBefore = 0;
            }
        }
        EYES.removeIf(eye -> eye.gone && eye.age <= 0);
        hush = watched ? HUSH : Math.max(0, hush - 1);
        strainBefore = strain;
        strain += Mth.clamp((here ? strainTarget : 0) - strain, -0.03f, 0.03f);
        dreadBefore = dread;
        final float wanted = spared || !watched ? 0 : 0.6f + 0.4f * strain;
        dread += Mth.clamp(wanted - dread, -0.03f, 0.015f);
        heart(mc);
        playScene(mc);
    }

    /** Coeur de plus en plus rapide ; l'ombre des bords bat avec lui ({@link RiftVoiceOverlay#drawShadow}). */
    private static void heart(Minecraft mc) {
        beatBefore = beat;
        if (dread < 0.08f) {
            beat = beatBefore = 0;
            return;
        }
        final float cycle = RiftVoiceOverlay.HEART_TICKS;
        beat += 0.9f + 1.4f * strain;
        if (beatBefore == 0 || (int) (beat / cycle) != (int) (beatBefore / cycle)) {
            play(mc, SoundEvents.WARDEN_HEARTBEAT, 0.8f + 0.25f * strain, 0.3f + 0.7f * dread);
        }
    }

    private static void play(Minecraft mc, SoundEvent sound, float pitch, float volume) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static void playScene(Minecraft mc) {
        if (scene < 0) {
            if (FREED.isEmpty() || RiftPassage.active() || SceneHold.active() || RiftVoiceOverlay.holding() || mc.screen != null) {
                return;
            }
            freed = FREED.poll();
            play(mc, SoundContent.VOICE.get(), 1.1f, 0.7f);
        }
        scene++;
        if (scene == LOOK + 10) {
            NoticeOverlay.show(Component.translatable("message.therift.gaze_open_" + freed));
        }
        if (scene == CLOSED) {
            play(mc, SoundContent.RIFT_CLOSE.get(), 0.7f, 0.8f);
        }
        if (scene >= END) {
            scene = -1;
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (strain > 0) {
            event.setFOV(event.getFOV() * (1 - 0.12 * Mth.lerp((float) event.getPartialTick(), strainBefore, strain)));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        final GuiGraphics g = event.getGuiGraphics();
        final float partial = Minecraft.getInstance().isPaused() ? 0 : event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final int w = g.guiWidth(), h = g.guiHeight();
        final float s = Mth.lerp(partial, strainBefore, strain), d = dread(partial);
        // le temps deja passe se regagne lentement : dehors, l'ombre suit le malaise et s'en va avec lui
        final float inside = Mth.clamp((d - 0.55f) * 10, 0, 1);
        final float shadow = Math.max(0.3f * Math.max(0, d - 0.15f), inside * (0.25f + 0.75f * s));
        if (shadow > 0.01f) {
            RiftVoiceOverlay.drawShadow(g, w, h, Mth.lerp(partial, beatBefore, beat), shadow);
        }
        if (scene < 0) {
            return;
        }
        final float t = scene + partial;
        final float open = smooth(t / OPENING) * (1 - smooth((t - LOOK) / (CLOSED - LOOK)));
        final float veil = smooth(t / OPENING) * (1 - smooth((t - CLOSED) / (END - CLOSED)));
        g.pose().pushPose();
        g.pose().translate(0, 0, 900);
        g.fillGradient(0, 0, w, h * 2 / 3, (int) (190 * veil) << 24 | 0x07030D, 0x0007030D);
        final int unit = h >= 300 ? 2 : 1;
        final int y = Math.max(h / 5, (RiftVoiceOverlay.EYE_H + 6) * unit + 4);
        RiftVoiceOverlay.drawShards(g, w / 2, y, unit, t, veil);
        if (t < CLOSED) {
            RiftVoiceOverlay.drawEye(g, w / 2, y, unit, t, open);
        }
        g.flush();
        g.pose().popPose();
    }

    private static float smooth(float x) {
        final float c = Mth.clamp(x, 0, 1);
        return c * c * (3 - 2 * c);
    }

    // --- dans le ciel ------------------------------------------------------------------------------------------------

    /** Appele par {@link RiftSky} : dessines avec le ciel, donc derriere tout le terrain, et caches comme lui par une tempete. */
    static void sky(Matrix4f m, Vec3 cam, float partial) {
        for (Eye eye : EYES) {
            final Vec3 to = new Vec3(eye.island.x() + 0.5 - cam.x, HEIGHT - cam.y, eye.island.z() + 0.5 - cam.z);
            final float age = Mth.lerp(partial, eye.ageBefore, eye.age);
            if (age > 0 && to.horizontalDistance() > 1) {
                draw(m, to, to.length(), age, eye.awake);
            }
        }
    }

    private static void draw(Matrix4f m, Vec3 to, double distance, float age, boolean awake) {
        final Vector3f dir = to.normalize().toVector3f();
        final Vector3f right = new Vector3f(dir).cross(0, 1, 0).normalize();
        final Vector3f up = new Vector3f(right).cross(dir).normalize();
        final Vector3f center = new Vector3f(dir).mul(SKY);
        final float scale = (float) (SKY * UNIT / distance);
        right.mul(scale);
        up.mul(scale);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        eye(buffer, m, center, right, up, age, awake, (System.currentTimeMillis() % 1_000_000L) / 50f);
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    /** Ouverture d'apres l'age : il s'entrouvre, hesite, puis s'ouvre d'un coup. */
    private static float open(float age) {
        return 0.4f * smooth((age - FORMED) / 9) - 0.15f * smooth((age - FORMED - 9) / 6) + 0.75f * smooth((age - WIDE) / (OPENED - WIDE));
    }

    /** Un eclair qui monte vite et retombe. */
    private static float flash(float t) {
        return t <= 0 || t >= 1 ? 0 : t < 0.2f ? t / 0.2f : (1 - t) / 0.8f;
    }

    /**
     * L'oeil a cet age : des eclats de lumiere convergent, une fente s'allume et s'etire, les paupieres poussent autour d'elle, puis il
     * s'ouvre en jetant une onde. {@code awake} faux : il se defait, sans eclats ni onde.
     */
    static void eye(BufferBuilder buffer, Matrix4f m, Vector3f center, Vector3f right, Vector3f up, float age, boolean awake, float time) {
        final float open = open(age), line = smooth((age - 6) / 16), form = smooth((age - 18) / 30);
        final float birth = awake ? flash((age - 4) / 26) : 0, burst = awake ? flash((age - WIDE) / 26) : 0;
        final int glow = 0xF066F0;
        final float light = Math.min(1, Math.max(line * 0.16f + 0.3f * open, 0.55f * birth) + 0.5f * burst);
        final float wide = 66 * (0.35f + 0.65f * line) * (1 + 0.5f * burst), high = 42 * (0.35f + 0.65f * line) * (1 + 0.7f * burst);
        for (int i = 0; i < 24; i++) {
            final float a = Mth.TWO_PI * i / 24, b = Mth.TWO_PI * (i + 1) / 24;
            point(buffer, m, center, right, up, 0, 0, glow, light);
            point(buffer, m, center, right, up, wide * Mth.cos(a), high * Mth.sin(a), glow, 0);
            point(buffer, m, center, right, up, wide * Mth.cos(b), high * Mth.sin(b), glow, 0);
            point(buffer, m, center, right, up, 0, 0, glow, light);
        }
        if (awake && age < 48) {
            for (int i = 0; i < 70; i++) {
                final float t = (age - 26 * RiftSky.hash(i, 11)) / 20;
                if (t > 0 && t < 1) {
                    final float angle = Mth.TWO_PI * RiftSky.hash(i, 12), far = 80 + 60 * RiftSky.hash(i, 13);
                    final float x = 44 * (2 * RiftSky.hash(i, 14) - 1) * line, r = far * (1 - t * t), tail = r + 5 + 16 * t;
                    streak(buffer, m, center, right, up, x + r * Mth.cos(angle), SEAM + r * 0.7f * Mth.sin(angle), x + tail * Mth.cos(angle),
                            SEAM + tail * 0.7f * Mth.sin(angle), 0.9f, i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xFF96F5 : 0xB06CFF, Math.min(1, 3 * t));
                }
            }
        }
        if (burst > 0) {
            // onde de l'ouverture
            final float t = (age - WIDE) / 26, r = 40 + 75 * smooth(t);
            for (int i = 0; i < 48; i++) {
                final float a = Mth.TWO_PI * i / 48, b = Mth.TWO_PI * (i + 1) / 48;
                for (int side = -1; side <= 1; side += 2) {
                    final float to = r + side * 5;
                    point(buffer, m, center, right, up, r * Mth.cos(a), r * 0.62f * Mth.sin(a), 0xFFB4FF, 0.8f * (1 - t));
                    point(buffer, m, center, right, up, to * Mth.cos(a), to * 0.62f * Mth.sin(a), glow, 0);
                    point(buffer, m, center, right, up, to * Mth.cos(b), to * 0.62f * Mth.sin(b), glow, 0);
                    point(buffer, m, center, right, up, r * Mth.cos(b), r * 0.62f * Mth.sin(b), 0xFFB4FF, 0.8f * (1 - t));
                }
            }
        }
        // l'oeil fait toujours face a la camera, donc une pupille au centre suit le joueur ; elle frissonne un peu
        final float gx = 1.5f * Mth.sin(time * 0.05f) * open, gy = -2 + Mth.sin(time * 0.031f);
        for (float x = -49.6f; x < 49; x += CELL) {
            for (float y = -20; y < 26; y += CELL) {
                final int color = pixel(x + CELL / 2, y + CELL / 2, open, gx, gy, time, line, form);
                if (color >>> 24 != 0) {
                    final float a = (color >>> 24) / 255f;
                    point(buffer, m, center, right, up, x, y, color, a);
                    point(buffer, m, center, right, up, x + CELL, y, color, a);
                    point(buffer, m, center, right, up, x + CELL, y + CELL, color, a);
                    point(buffer, m, center, right, up, x, y + CELL, color, a);
                }
            }
        }
    }

    /** Trait de lumiere, vif en (x, y) et eteint a l'autre bout. */
    private static void streak(BufferBuilder buffer, Matrix4f m, Vector3f c, Vector3f right, Vector3f up, float x, float y, float x2, float y2,
                               float half, int rgb, float alpha) {
        final float dx = x2 - x, dy = y2 - y, d = Math.max(0.01f, Mth.sqrt(dx * dx + dy * dy)), nx = -dy / d * half, ny = dx / d * half;
        point(buffer, m, c, right, up, x + nx, y + ny, rgb, alpha);
        point(buffer, m, c, right, up, x2 + nx, y2 + ny, rgb, 0);
        point(buffer, m, c, right, up, x2 - nx, y2 - ny, rgb, 0);
        point(buffer, m, c, right, up, x - nx, y - ny, rgb, alpha);
    }

    private static void point(BufferBuilder buffer, Matrix4f m, Vector3f c, Vector3f right, Vector3f up, float x, float y, int rgb, float alpha) {
        buffer.addVertex(m, c.x + right.x * x + up.x * y, c.y + right.y * x + up.y * y, c.z + right.z * x + up.z * y)
                .setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha);
    }

    /**
     * Couleur (ARGB) d'un point de l'oeil, 0 hors de lui : dessin de la maquette validee par Luc. {@code line} : longueur de la fente,
     * {@code form} : part des paupieres deja formee.
     */
    static int pixel(float x, float y, float open, float gx, float gy, float time, float line, float form) {
        final float e = Mth.sqrt(Math.max(0, 1 - x * x / (46f * 46f)));
        final float p = (float) Math.pow(e, 1.3);
        final float highest = 19 * p, lowest = -14 * p, seam = -6 * p;
        final float top = seam + (highest - seam) * open, bottom = seam + (lowest - seam) * open;
        if (Math.abs(x) < 46 && y < top && y > bottom && open > 0.02f) {
            if (y > top - 2.6f || y < bottom + 2) {
                return 0xFF9C5A8C;
            }
            final float ix = x - gx, iy = y - gy, d = Mth.sqrt(ix * ix + iy * iy);
            if (Math.abs(ix) < 2.6f * Mth.sqrt(Math.max(0, 1 - iy * iy / 169f))) {
                return 0xFF0B0612;
            }
            if (d < 14) {
                return d > 11.5f ? 0xFF7A3FD0 : Math.floorMod((int) Math.floor(Mth.atan2(iy, ix) * 9), 3) != 0 ? 0xFFB06CFF : 0xFFF066F0;
            }
            return shade(0xD2CDD8, 0.8f * Mth.clamp(1 - Math.abs(x) / 60, 0.3f, 1), 1);
        }
        // paupiere : peau violette fondue dans les nuages, plis courbes, cils et fente lumineuse
        final float w = Mth.sqrt(Math.max(0, 1 - x * x / (52f * 52f)));
        final float lidTop = highest + 4, lidBottom = lowest - 3;
        if (form <= 0) {
            return Math.abs(x) < 46 * line && Math.abs(y - SEAM) < 1.1f ? 0xFFFFC8FA : 0;
        }
        if (Math.abs(x) >= 50 || y >= lidTop || y <= lidBottom) {
            return 0;
        }
        final float under = y - seam;
        if (form < 1) {
            // la fente droite se courbe quand les paupieres se forment ; leur bord brule
            if (Math.abs(x) < 46 * line && Math.abs(y - Mth.lerp(form, SEAM, seam)) < 1.1f) {
                return shade(0xFFC8FA, 1, 1);
            }
            final float reach = Math.abs(under) / (under > 0 ? lidTop - seam : seam - lidBottom);
            final float edge = 1.3f * form - 0.3f * RiftSky.hash((int) (x * 3), (int) (y * 3) + 900) - reach * (0.75f + 0.25f * Math.abs(x) / 50);
            if (form <= 0 || edge < 0) {
                return 0;
            }
            if (edge < 0.1f) {
                return 0xFFF066F0;
            }
        }
        if (open < 0.05f) {
            if (Math.abs(under) < 1.1f) {
                return shade(0xFF96F5, 0.88f + 0.12f * Mth.sin(time * 0.08f), 1);
            }
            if (under < 0 && under > -7 * w && Math.abs((x + under * x * 0.012f) % 7.8f) < 1.2f) {
                return 0xFF280E3A;
            }
        }
        final float height = Mth.clamp((y - lowest) / Math.max(0.1f, highest - lowest), 0, 1);
        final float fold = under > 0 && Math.abs(under / Math.max(0.3f, e) % 6.5f) < 1.1f ? 0.68f : 1;
        final float rim = Math.min(1, Math.min(lidTop - y, y - lidBottom) / 7 + 0.25f);
        final float grain = 0.12f * RiftSky.hash((int) (x * 3), (int) (y * 3) + 500);
        return shade(0x763E8A, (0.6f + 0.6f * height + grain + 0.25f * open) * fold, 0.96f * Mth.clamp(rim * Math.min(1, w * 1.6f) + 0.1f, 0, 1));
    }

    private static int shade(int rgb, float light, float alpha) {
        final int r = Math.min(255, (int) ((rgb >> 16 & 255) * light)), g = Math.min(255, (int) ((rgb >> 8 & 255) * light)),
                b = Math.min(255, (int) ((rgb & 255) * light));
        return (int) (alpha * 255) << 24 | r << 16 | g << 8 | b;
    }
}
