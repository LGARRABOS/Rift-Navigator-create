package fr.luc.riftnavigator.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * Passage de la faille, cote client : remplace le sous-espace et l'ecran de chargement (demande de Luc, 19 decembre
 * 2026, d'apres une video de porte des etoiles : portail, eclat blanc, vortex, eclat blanc, arrivee).
 *
 * <p>Juste avant un saut, le serveur envoie {@code PassagePayload} aux joueurs a bord (ou au voyageur qui traverse a
 * pied). Le client couvre alors l'ecran : eclat blanc-violet, puis vortex anime dans une couche de HUD au-dessus de
 * tout. Pour un changement de monde, l'ecran {@link ReceivingLevelScreen} de Minecraft n'est pas ouvert (il releverait
 * la souris et couperait le jeu). Le vortex s'ouvre sur le monde d'arrivee quand la duree minimale (selon la distance)
 * est passee et que la section du joueur est dessinee (meme test que Minecraft, {@code LevelLoadStatusManager}) :
 * nouvel eclat, fondu, champ de vision qui s'etire et roulis.
 */
@EventBusSubscriber(modid = RiftNavigator.MOD_ID, value = Dist.CLIENT)
public final class RiftPassage {

    /** Duree de l'effet de camera a l'arrivee, en ticks. */
    private static final float CAMERA_TICKS = 30f;
    /** Securite : 30 s apres la duree minimale, on ouvre quoi qu'il arrive (Minecraft attend 30 s). */
    private static final long MAX_TUNNEL_MS = 30_000L;
    /** Changement de monde annonce mais jamais venu (saut refuse au dernier moment) : on rouvre. */
    private static final long NO_CHANGE_MS = 5_000L;
    /** Meme monde : le joueur doit s'etre deplace d'au moins ce nombre de blocs (le saut a eu lieu). */
    private static final double MOVED = 8.0;
    /** Ticks consecutifs ou le monde doit etre pret (laisse a Sable le temps d'envoyer le vaisseau). */
    private static final int READY_TICKS = 6;
    /** Montee de l'eclat d'arrivee puis fondu sur le monde (ms). */
    private static final long FLASH_IN_MS = 180L;
    private static final long FADE_OUT_MS = 750L;

    /** Debut du passage (horloge reelle), -1 hors passage. */
    private static long passageStart = -1;
    private static long minMillis;
    private static boolean otherLevel;
    /** Monde et position de depart. */
    private static ClientLevel passageFrom;
    private static Vec3 startPos = Vec3.ZERO;
    /** Moment ou le monde d'arrivee est pret (debut du fondu), -1 avant. */
    private static long revealAt = -1;
    private static int readyTicks;
    /** Debut de l'effet de camera (temps de jeu). */
    private static long cameraStart = -100;

    private RiftPassage() {
    }

    /** Le joueur va traverser une faille : le vortex couvre l'ecran tout de suite. */
    public static void start(int minDuration, boolean changesLevel) {
        final Minecraft mc = Minecraft.getInstance();
        passageStart = System.currentTimeMillis();
        minMillis = minDuration;
        otherLevel = changesLevel;
        passageFrom = mc.level;
        startPos = mc.player == null ? Vec3.ZERO : mc.player.position();
        revealAt = -1;
        readyTicks = 0;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PORTAL_TRAVEL, 1.6f, 0.35f));
    }

    private static boolean covering() {
        return passageStart >= 0 && revealAt < 0;
    }

    /**
     * Minecraft ouvre {@link ReceivingLevelScreen} deux fois a chaque changement de monde ({@code Minecraft.setLevel}
     * puis {@code ClientPacketListener.startWaitingForNewLevel}). Pendant un passage, les deux sont refusees.
     */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof ReceivingLevelScreen && covering()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (passageStart < 0) {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        final long now = System.currentTimeMillis();
        if (revealAt < 0) {
            // Minecraft aurait remplace l'ecran ouvert (console, inventaire...) par celui du chargement : on le ferme.
            if (otherLevel && mc.level != passageFrom && mc.screen != null && !(mc.screen instanceof ChatScreen)) {
                if (mc.screen instanceof AbstractContainerScreen<?> && mc.player != null) {
                    mc.player.closeContainer();
                } else {
                    mc.setScreen(null);
                }
            }
            readyTicks = arrived(mc) ? readyTicks + 1 : 0;
            final long age = now - passageStart;
            final boolean lost = otherLevel && mc.level == passageFrom && age >= NO_CHANGE_MS;
            if ((readyTicks >= READY_TICKS && age >= minMillis) || age >= minMillis + MAX_TUNNEL_MS || lost) {
                revealAt = now;
                passageFrom = null;
                cameraStart = mc.level == null ? 0 : mc.level.getGameTime();
            }
        } else if (now - revealAt > FLASH_IN_MS + FADE_OUT_MS) {
            passageStart = -1;
        }
    }

    /** Le joueur est-il arrive, et le monde dessine autour de lui ? (comme {@code LevelLoadStatusManager}) */
    private static boolean arrived(Minecraft mc) {
        final var player = mc.player;
        final ClientLevel level = mc.level;
        if (player == null || level == null) {
            return false;
        }
        if (otherLevel ? level == passageFrom : player.position().distanceToSqr(startPos) < MOVED * MOVED
                && System.currentTimeMillis() - passageStart < 3_000L) {
            return false;
        }
        final BlockPos pos = player.blockPosition();
        return player.isSpectator() || !player.isAlive() || level.isOutsideBuildHeight(pos.getY())
                || mc.levelRenderer.isSectionCompiled(pos);
    }

    /**
     * Dessine apres tout le HUD, y compris ce que d'autres mods ajoutent a la fin (mini-carte de JourneyMap, qui
     * trahissait le saut en montrant la position) : priorite la plus basse, et devant tout en profondeur.
     */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onRenderGui(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
        if (passageStart < 0) {
            return;
        }
        final GuiGraphics graphics = event.getGuiGraphics();
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 2000);
        renderPassage(graphics, event.getPartialTick());
        graphics.flush();
        graphics.pose().popPose();
    }

    /**
     * Passage : eclat blanc-violet, qui s'ouvre sur le vortex en 0,4 s ; le vortex tourne tant que le monde charge ;
     * puis nouvel eclat (0,18 s) et fondu sur le monde d'arrivee (0,75 s).
     */
    private static void renderPassage(GuiGraphics graphics, DeltaTracker delta) {
        if (passageStart < 0) {
            return;
        }
        final long now = System.currentTimeMillis();
        final float seconds = (now - passageStart) / 1000f;
        final float tunnel;
        final float white;
        if (revealAt < 0) {
            tunnel = 1f;
            white = 1f - Mth.clamp((now - passageStart - 60f) / 400f, 0f, 1f);
        } else {
            final long e = now - revealAt;
            if (e < FLASH_IN_MS) {
                tunnel = 1f;
                white = e / (float) FLASH_IN_MS;
            } else {
                tunnel = 0f;
                white = 1f - Mth.clamp((e - FLASH_IN_MS) / (float) FADE_OUT_MS, 0f, 1f);
            }
        }
        if (tunnel > 0f) {
            drawTunnel(graphics, seconds);
        }
        if (white > 0f) {
            final int alpha = (int) (Mth.clamp(white, 0f, 1f) * 255);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (alpha << 24) | 0xF4ECFF);
        }
    }

    // --- Vortex ----------------------------------------------------------------------------------------------------

    private static final int RINGS = 40;
    private static final int SEGMENTS = 64;
    private static final float NEAR = 1.0f;
    private static final float STEP = 0.18f;
    /** Anneaux traverses par seconde. */
    private static final float SPEED = 9.0f;
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIN = new float[SEGMENTS + 1];

    static {
        for (int j = 0; j <= SEGMENTS; j++) {
            final float a = j * Mth.TWO_PI / SEGMENTS;
            COS[j] = Mth.cos(a);
            SIN[j] = Mth.sin(a);
        }
    }

    /**
     * Tunnel en perspective : anneaux qui viennent vers la camera, bandes en spirale violettes et bleutees, coeur
     * clair au fond, tunnel qui serpente doucement ; traînees de lumiere par-dessus.
     */
    private static void drawTunnel(GuiGraphics graphics, float seconds) {
        graphics.flush();
        final int w = graphics.guiWidth();
        final int h = graphics.guiHeight();
        final float cx = w / 2f;
        final float cy = h / 2f;
        final float reach = (float) Math.hypot(w, h) / 2f * 1.15f;
        // Le fond du tunnel se deplace : il serpente.
        final float ox = Mth.sin(seconds * 1.1f) * w * 0.08f;
        final float oy = Mth.cos(seconds * 0.8f) * h * 0.06f;
        final float travel = seconds * SPEED;
        final int first = Mth.floor(travel);
        final float frac = travel - first;

        final Matrix4f m = graphics.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES,
                DefaultVertexFormat.POSITION_COLOR);
        final float[] px = new float[(SEGMENTS + 1) * 2];
        final float[] py = new float[(SEGMENTS + 1) * 2];
        final int[] col = new int[(SEGMENTS + 1) * 2];
        ring(0, first, frac, seconds, cx, cy, ox, oy, reach, px, py, col, 0);
        for (int k = 0; k < RINGS; k++) {
            final int a = (k & 1) * (SEGMENTS + 1);
            final int b = ((k + 1) & 1) * (SEGMENTS + 1);
            ring(k + 1, first, frac, seconds, cx, cy, ox, oy, reach, px, py, col, b);
            for (int j = 0; j < SEGMENTS; j++) {
                vertex(buffer, m, px[a + j], py[a + j], col[a + j]);
                vertex(buffer, m, px[b + j], py[b + j], col[b + j]);
                vertex(buffer, m, px[a + j + 1], py[a + j + 1], col[a + j + 1]);
                vertex(buffer, m, px[a + j + 1], py[a + j + 1], col[a + j + 1]);
                vertex(buffer, m, px[b + j], py[b + j], col[b + j]);
                vertex(buffer, m, px[b + j + 1], py[b + j + 1], col[b + j + 1]);
            }
        }
        // Coeur : disque clair au fond.
        final int last = (RINGS & 1) * (SEGMENTS + 1);
        final int core = 0xFFEAE0FF;
        for (int j = 0; j < SEGMENTS; j++) {
            vertex(buffer, m, cx + ox, cy + oy, core);
            vertex(buffer, m, px[last + j], py[last + j], core);
            vertex(buffer, m, px[last + j + 1], py[last + j + 1], core);
        }
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();

        // Traînees qui jaillissent du fond.
        final float time = seconds * 20f;
        final java.util.Random random = new java.util.Random(0x5EED);
        for (int i = 0; i < 120; i++) {
            final float angle = random.nextFloat() * 360f;
            final float rate = 0.01f + random.nextFloat() * 0.02f;
            final float t = (random.nextFloat() + time * rate) % 1f;
            final float d0 = t * t * reach;
            final float d1 = Math.min(reach, d0 + 6f + 60f * t);
            final int alpha = (int) (220 * Math.min(1f, t * 3f));
            final int color = (alpha << 24) | (i % 4 == 0 ? 0x99D8FF : 0xE6D2FF);
            graphics.pose().pushPose();
            graphics.pose().translate(cx + ox * (1f - t), cy + oy * (1f - t), 0);
            graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle));
            graphics.fill((int) d0, 0, (int) d1, 1 + (int) (t * 2), color);
            graphics.pose().popPose();
        }
    }

    /** Points et couleurs de l'anneau {@code k} (0 = le plus proche), ecrits a partir de {@code offset}. */
    private static void ring(int k, int first, float frac, float seconds, float cx, float cy, float ox, float oy,
                             float reach, float[] px, float[] py, int[] col, int offset) {
        final float z = NEAR + (k - frac) * STEP;
        final float radius = reach * NEAR / z;
        final float depth = (float) k / RINGS;
        final float bend = depth * depth;
        final float centerX = cx + ox * bend;
        final float centerY = cy + oy * bend;
        final int id = first + k;
        final float twist = id * 0.22f + seconds * 0.6f;
        final float band = 0.6f + 0.4f * (0.5f + 0.5f * Mth.sin(id * 1.3f));
        final float coreMix = (float) Math.pow(depth, 1.6) * 0.85f;
        for (int j = 0; j <= SEGMENTS; j++) {
            final float theta = j * Mth.TWO_PI / SEGMENTS;
            final float swirl = 0.5f + 0.5f * Mth.sin(3f * theta + twist);
            final float light = 0.2f + 0.6f * swirl * band;
            float r = Mth.lerp(light, 38f, 190f);
            float g = Mth.lerp(light, 12f, 140f);
            float b = Mth.lerp(light, 78f, 255f);
            final float cyan = 0.35f * Math.max(0f, Mth.sin(2f * theta - twist * 1.3f));
            r = Mth.lerp(cyan, r, 150f);
            g = Mth.lerp(cyan, g, 215f);
            b = Mth.lerp(cyan, b, 255f);
            r = Mth.lerp(coreMix, r, 234f);
            g = Mth.lerp(coreMix, g, 224f);
            b = Mth.lerp(coreMix, b, 255f);
            px[offset + j] = centerX + COS[j] * radius;
            py[offset + j] = centerY + SIN[j] * radius;
            col[offset + j] = 0xFF000000 | ((int) r << 16) | ((int) g << 8) | (int) b;
        }
    }

    private static void vertex(BufferBuilder buffer, Matrix4f m, float x, float y, int argb) {
        buffer.addVertex(m, x, y, 0f).setColor((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, argb >>> 24);
    }

    // --- Effet de camera a l'arrivee ------------------------------------------------------------------------------

    /** Intensite de 0 a 1 : montee en 4 ticks, puis fondu. */
    private static float cameraIntensity(float partialTick) {
        final var level = Minecraft.getInstance().level;
        if (level == null) {
            return 0f;
        }
        final float age = level.getGameTime() - cameraStart + partialTick;
        if (age < 0 || age > CAMERA_TICKS) {
            return 0f;
        }
        return age < 4f ? age / 4f : 1f - (age - 4f) / (CAMERA_TICKS - 4f);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        final float k = cameraIntensity((float) event.getPartialTick());
        if (k > 0f) {
            event.setFOV(event.getFOV() * (1.0 + 0.35 * k));
        }
    }

    @SubscribeEvent
    public static void angles(ViewportEvent.ComputeCameraAngles event) {
        final float k = cameraIntensity((float) event.getPartialTick());
        if (k > 0f) {
            final var level = Minecraft.getInstance().level;
            final float t = level == null ? 0f : level.getGameTime() + (float) event.getPartialTick();
            event.setRoll(event.getRoll() + Mth.sin(t * 0.9f) * 6f * k);
        }
    }
}
