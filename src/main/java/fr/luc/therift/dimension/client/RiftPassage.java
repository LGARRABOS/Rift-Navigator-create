package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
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
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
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
    /**
     * Saut devie : la vitre se fissure a chaque {@link #JOLTS}, vole en eclats a {@link #RED_FROM}, et le vortex est rouge a {@link #RED_TO}
     * (secondes).
     */
    private static boolean wreck;
    private static final float[] JOLTS = {1.7f, 2.2f, 2.65f};
    private static final float RED_FROM = 3.1f;
    private static final float RED_TO = 3.6f;
    /** Nombre de coups deja entendus. */
    private static int jolts;
    private static int alarm;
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
    public static void start(int minDuration, boolean changesLevel, boolean diverted) {
        final Minecraft mc = Minecraft.getInstance();
        passageStart = System.currentTimeMillis();
        minMillis = minDuration;
        otherLevel = changesLevel;
        wreck = diverted;
        jolts = 0;
        alarm = 0;
        passageFrom = mc.level;
        startPos = mc.player == null ? Vec3.ZERO : mc.player.position();
        revealAt = -1;
        readyTicks = 0;
        SceneCamera.cut();
    }

    /** Le vortex cache encore tout : l'eclat d'arrivee n'est pas a son plus fort. */
    static boolean hides() {
        return passageStart >= 0 && (revealAt < 0 || System.currentTimeMillis() - revealAt < FLASH_IN_MS);
    }

    /** La scene qui attendait sous le vortex commence : le fondu de l'eclat part de maintenant. */
    static void uncover() {
        if (passageStart >= 0 && revealAt >= 0) {
            revealAt = Math.max(revealAt, System.currentTimeMillis() - FLASH_IN_MS);
        }
    }

    /** Deconnexion pendant un passage : rien ne doit rester a l'ecran du menu ou du prochain monde. */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        passageStart = -1;
        passageFrom = null;
        revealAt = -1;
    }

    /** Le vortex, ou son fondu, est encore a l'ecran. */
    static boolean active() {
        return passageStart >= 0;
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
            // Vent du tunnel (stereo, sans position) ; il s'eteint en fondu des que le vortex s'ouvre sur l'arrivee.
            LoopSounds.keep(RiftPassage.class, fr.luc.therift.dimension.content.SoundContent.PASSAGE_VORTEX.get(),
                    net.minecraft.sounds.SoundSource.AMBIENT, null, 1.0f, 1.0f - 0.3f * red((now - passageStart) / 1000f));
            if (red((now - passageStart) / 1000f) > 0f && mc.player != null && alarm++ % 14 == 0) {
                mc.player.playNotifySound(fr.luc.therift.dimension.content.SoundContent.RIFT_WARNING.get(),
                        net.minecraft.sounds.SoundSource.AMBIENT, 1.0f, alarm % 28 == 1 ? 1.0f : 0.75f);
            }
            // un craquement par coup, puis le fracas
            while (wreck && jolts <= JOLTS.length && now - passageStart >= 1000 * (jolts < JOLTS.length ? JOLTS[jolts] : RED_FROM)) {
                final boolean last = jolts++ == JOLTS.length;
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.GLASS_BREAK, last ? 0.5f : 0.7f + 0.1f * jolts, last ? 1.0f : 0.5f));
            }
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
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
        overlay(event.getGuiGraphics(), event.getPartialTick());
    }

    static void overlay(GuiGraphics graphics, DeltaTracker delta) {
        if (passageStart < 0) {
            return;
        }
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 2000);
        renderPassage(graphics, delta);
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
            // une scene attend : l'eclat reste plein jusqu'a sa premiere image, sinon on voit un instant par les yeux du joueur
            final long e = SceneCamera.waiting() ? Math.min(now - revealAt, FLASH_IN_MS - 1) : now - revealAt;
            if (e < FLASH_IN_MS) {
                tunnel = 1f;
                white = e / (float) FLASH_IN_MS;
            } else {
                tunnel = 0f;
                white = 1f - Mth.clamp((e - FLASH_IN_MS) / (float) FADE_OUT_MS, 0f, 1f);
            }
        }
        if (tunnel > 0f) {
            final float red = red(seconds);
            graphics.pose().pushPose();
            if (red > 0f) {
                // Secousses : tout le vortex tremble, agrandi pour ne pas decouvrir le bord de l'ecran.
                final float shake = red * graphics.guiHeight() * 0.018f;
                final float w = graphics.guiWidth() / 2f;
                final float h = graphics.guiHeight() / 2f;
                graphics.pose().translate(w + shake * Mth.sin(seconds * 47f) + shake * 0.6f * Mth.sin(seconds * 83f),
                        h + shake * Mth.sin(seconds * 59f + 1f) + shake * 0.6f * Mth.sin(seconds * 71f), 0);
                graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(red * 1.4f * Mth.sin(seconds * 13f)));
                graphics.pose().scale(1f + 0.12f * red, 1f + 0.12f * red, 1f);
                graphics.pose().translate(-w, -h, 0);
            }
            drawTunnel(graphics, seconds, red);
            if (wreck) {
                drawGlass(graphics, seconds);
            }
            graphics.pose().popPose();
            if (red > 0f) {
                drawWarning(graphics, seconds, red);
            }
        }
        if (white > 0f) {
            final int alpha = (int) (Mth.clamp(white, 0f, 1f) * 255);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (alpha << 24) | 0xE8F0FF);
        }
    }

    /**
     * Saut devie : le vortex etait vu a travers une vitre. Elle se fissure en trois coups, puis ses morceaux volent vers le joueur et
     * decouvrent le vortex rouge ; ceux des bords restent en place, fendus.
     */
    private static void drawGlass(GuiGraphics graphics, float seconds) {
        if (seconds < JOLTS[0]) {
            return;
        }
        graphics.flush();
        final int w = graphics.guiWidth();
        final int h = graphics.guiHeight();
        final Matrix4f m = graphics.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        shatter(buffer, m, w, h, seconds);
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        final float flash = seconds < RED_FROM ? 0f : 1f - Mth.clamp((seconds - RED_FROM) / 0.35f, 0f, 1f);
        if (flash > 0f) {
            graphics.fill(-w, -h, 2 * w, 2 * h, ((int) (150 * flash) << 24) | 0xFFE0E8);
        }
    }

    static void shatter(BufferBuilder buffer, Matrix4f m, int w, int h, float seconds) {
        float reached = 0f;
        for (float jolt : JOLTS) {
            reached += 0.95f * smooth((seconds - jolt) / 0.12f);
        }
        // la vitre couvre tout l'ecran : 2,7 tailles d'oeil jusqu'aux coins
        final float sx = w / 2f / 105f;
        final float sy = h / 2f / 72f;
        final BrokenSky glass = new BrokenSky((x, y, rgb, alpha) -> vertex(buffer, m, w / 2f + x * sx, h / 2f - y * sy,
                (Mth.clamp((int) (255 * alpha), 0, 255) << 24) | rgb), 0f, seconds * 20f, reached) {
            @Override
            float away(int j, int k) {
                final float chance = hash(j * 7 + k + 1, 5);
                if (k >= 4 || k == 3 && chance < 0.45f) {
                    return 0f;
                }
                // du centre vers les bords, vite puis de moins en moins
                final float t = Mth.clamp((seconds - RED_FROM - 0.07f * k - 0.12f * chance) / 1.3f, 0f, 1f);
                return 1f - (1f - t) * (1f - t);
            }

            @Override
            boolean floats(int j, int k) {
                return false;
            }

            @Override
            float[] place(int j, int k, float u, float cx, float cy) {
                // vers la camera : il s'ecarte du centre et grandit
                final float near = 1f + (1.6f + 1.4f * hash(j * 7 + k + 1, 6)) * u;
                return new float[]{cx * near, cy * near - 14f * u * u, 0.92f + 0.55f * u};
            }
        };
        glass.hot = mix(0xE79BFF, 0xFF4030, smooth((seconds - JOLTS[1]) / 0.8f));
        glass.pane = 0x5A6C94;
        glass.hollow = false;
        glass.behind();
        glass.front();
    }

    /** Part de rouge (0 a 1) d'un saut devie. */
    private static float red(float seconds) {
        return wreck ? smooth((seconds - RED_FROM) / (RED_TO - RED_FROM)) : 0f;
    }

    /** Bords qui battent au rythme de l'alarme et message d'alerte. */
    private static void drawWarning(GuiGraphics graphics, float seconds, float red) {
        final int w = graphics.guiWidth();
        final int h = graphics.guiHeight();
        final float beat = 0.5f + 0.5f * Mth.sin(seconds * Mth.TWO_PI / 1.4f);
        final int edge = ((int) (150 * red * beat) << 24) | 0xC01020;
        graphics.fillGradient(0, 0, w, h / 4, edge, 0x00C01020);
        graphics.fillGradient(0, h - h / 4, w, h, 0x00C01020, edge);
        final var font = Minecraft.getInstance().font;
        final var text = net.minecraft.network.chat.Component.translatable("message.therift.wreck.diverted");
        final int alpha = (int) (255 * red * (0.7f + 0.3f * beat));
        if (alpha < 8) {
            return;
        }
        final float scale = Math.min(2f, (w - 20f) / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(w / 2f, h * 0.68f, 0);
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(font, text, -font.width(text) / 2, 0, (alpha << 24) | 0xFFD8D0, true);
        graphics.pose().popPose();
    }

    // --- Vortex ----------------------------------------------------------------------------------------------------

    private static final int RINGS = 48;
    private static final int SEGMENTS = 96;
    private static final float NEAR = 1.0f;
    private static final float STEP = 0.16f;
    /** Anneaux traverses par seconde. */
    private static final float SPEED = 6.0f;
    /** Eclairs : un creneau toutes les 1,8 s, dont une partie seulement s'allume ; chaque eclair dure 0,3 s. */
    private static final float BOLT_SLOT = 1.8f;
    private static final float BOLT_TIME = 0.3f;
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
     * Tunnel de nuages en perspective (d'apres la video envoyee par Luc le 19 decembre 2026) : fumee bleu-gris qui
     * tourbillonne et vient vers la camera, bords sombres, nuages violets et reflets roses vers le fond, trou violet
     * au centre, eclairs de temps en temps.
     */
    private static void drawTunnel(GuiGraphics graphics, float seconds, float red) {
        graphics.flush();
        final int w = graphics.guiWidth();
        final int h = graphics.guiHeight();
        final float cx = w / 2f;
        final float cy = h / 2f;
        final float reach = (float) Math.hypot(w, h) / 2f * 1.15f;
        // Le fond du tunnel se deplace lentement : il serpente.
        final float ox = Mth.sin(seconds * 0.7f) * w * 0.07f;
        final float oy = Mth.cos(seconds * 0.5f) * h * 0.05f;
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
        ring(0, first, frac, seconds, red, cx, cy, ox, oy, reach, px, py, col, 0);
        for (int k = 0; k < RINGS; k++) {
            final int a = (k & 1) * (SEGMENTS + 1);
            final int b = ((k + 1) & 1) * (SEGMENTS + 1);
            ring(k + 1, first, frac, seconds, red, cx, cy, ox, oy, reach, px, py, col, b);
            for (int j = 0; j < SEGMENTS; j++) {
                vertex(buffer, m, px[a + j], py[a + j], col[a + j]);
                vertex(buffer, m, px[b + j], py[b + j], col[b + j]);
                vertex(buffer, m, px[a + j + 1], py[a + j + 1], col[a + j + 1]);
                vertex(buffer, m, px[a + j + 1], py[a + j + 1], col[a + j + 1]);
                vertex(buffer, m, px[b + j], py[b + j], col[b + j]);
                vertex(buffer, m, px[b + j + 1], py[b + j + 1], col[b + j + 1]);
            }
        }
        // Fond : le trou violet, qui reprend les couleurs du dernier anneau.
        final int last = (RINGS & 1) * (SEGMENTS + 1);
        final int hole = 0xFF000000 | mix(0x281E5F, 0x50060C, red);
        for (int j = 0; j < SEGMENTS; j++) {
            vertex(buffer, m, cx + ox, cy + oy, hole);
            vertex(buffer, m, px[last + j], py[last + j], col[last + j]);
            vertex(buffer, m, px[last + j + 1], py[last + j + 1], col[last + j + 1]);
        }
        // Eclair du creneau en cours, s'il y en a un.
        final int slot = Mth.floor(seconds / BOLT_SLOT);
        final float boltAge = seconds - slot * BOLT_SLOT - hash(slot, 1) * (BOLT_SLOT - BOLT_TIME);
        float boltFlash = 0f;
        if (slot > 0 && hash(slot, 0) < 0.6f && boltAge >= 0f && boltAge < BOLT_TIME) {
            // Scintille : deux ou trois battements pendant sa courte vie.
            final float life = 1f - boltAge / BOLT_TIME;
            final float flicker = 0.55f + 0.45f * Mth.sin(boltAge * 90f);
            boltFlash = life * flicker;
            bolt(buffer, m, slot, cx + ox * 0.3f, cy + oy * 0.3f, reach, boltFlash, red);
        }
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        if (boltFlash > 0f) {
            // L'eclair eclaire tout le tunnel un instant.
            final int alpha = (int) (70 * boltFlash);
            graphics.fill(0, 0, w, h, (alpha << 24) | mix(0xC8D8FF, 0xFFB0A0, red));
        }
    }

    /** Points et couleurs de l'anneau {@code k} (0 = le plus proche), ecrits a partir de {@code offset}. */
    private static void ring(int k, int first, float frac, float seconds, float red, float cx, float cy, float ox, float oy,
                             float reach, float[] px, float[] py, int[] col, int offset) {
        final float z = NEAR + (k - frac) * STEP;
        final float radius = reach * NEAR / z;
        final float depth = Mth.clamp((k - frac) / RINGS, 0f, 1f);
        final float bend = depth * depth;
        final float centerX = cx + ox * bend;
        final float centerY = cy + oy * bend;
        // Position le long du tunnel : les nuages restent attaches a l'anneau qui avance.
        final float along = first + k;
        // Vers le fond : nuages violets ; tout au fond : le trou ; au bord de l'ecran : l'ombre.
        final float violetMix = smooth((depth - 0.3f) / 0.5f) * 0.85f;
        final float pinkZone = violetMix * Mth.clamp((1f - depth) * 3f, 0f, 1f);
        final float holeMix = Mth.clamp((depth - 0.8f) / 0.2f, 0f, 1f);
        final float vignette = 0.25f + 0.75f * Mth.clamp(depth / 0.22f, 0f, 1f);
        for (int j = 0; j <= SEGMENTS; j++) {
            final float theta = j * Mth.TWO_PI / SEGMENTS;
            // Le tourbillon : l'angle tourne avec le temps et le long du tunnel, puis il est deforme par un bruit.
            final float swirl = theta - 0.06f * along + 0.25f * seconds;
            final float bent = swirl + 0.45f * cloud(swirl + 3.1f, along * 0.7f + 5f, seconds);
            final float a = cloud(bent, along, seconds) * 0.6f + cloud(2f * bent + 0.4f, along * 2.1f + 3f, seconds) * 0.4f;
            final float b = cloud(bent + 1.7f, along * 1.3f + 11f, seconds);
            final float density = smooth(0.5f + 0.75f * (a * 0.8f + b * 0.35f));
            // Fumee : bleu nuit -> bleu-gris -> presque blanc sur les crêtes.
            float r = Mth.lerp(density, 8f, 105f);
            float g = Mth.lerp(density, 12f, 126f);
            float bl = Mth.lerp(density, 24f, 155f);
            final float crest = (float) Math.pow(Mth.clamp((density - 0.72f) / 0.28f, 0f, 1f), 1.5);
            r = Mth.lerp(crest, r, 175f);
            g = Mth.lerp(crest, g, 190f);
            bl = Mth.lerp(crest, bl, 215f);
            final float shade = 0.45f + 0.75f * density;
            r = Mth.lerp(violetMix, r, 92f * shade);
            g = Mth.lerp(violetMix, g, 78f * shade);
            bl = Mth.lerp(violetMix, bl, Math.min(255f, 205f * shade));
            final float pink = Mth.clamp((b - 0.45f) / 0.4f, 0f, 1f) * pinkZone * 0.7f;
            r = Mth.lerp(pink, r, 200f);
            g = Mth.lerp(pink, g, 110f);
            bl = Mth.lerp(pink, bl, 205f);
            final float holeHere = holeMix * (0.55f + 0.45f * (1f - density));
            r = Mth.lerp(holeHere, r, 40f) * vignette;
            g = Mth.lerp(holeHere, g, 30f) * vignette;
            bl = Mth.lerp(holeHere, bl, 95f) * vignette;
            if (red > 0f) {
                // La fumee garde son relief, sa couleur passe au rouge sang.
                final float light = Math.max(r, Math.max(g, bl));
                r = Mth.lerp(red, r, Math.min(255f, light * 1.15f));
                g = Mth.lerp(red, g, light * light / 255f * 0.42f);
                bl = Mth.lerp(red, bl, light * light / 255f * 0.38f);
            }
            px[offset + j] = centerX + COS[j] * radius;
            py[offset + j] = centerY + SIN[j] * radius;
            col[offset + j] = 0xFF000000 | (channel(r) << 16) | (channel(g) << 8) | channel(bl);
        }
    }

    /**
     * Bruit de nuage entre -1 et 1 : somme de sinus dont les frequences en angle sont entieres (le tour se referme
     * sans couture), qui derivent le long du tunnel et avec le temps.
     */
    private static float cloud(float theta, float along, float t) {
        final float s = 0.50f * Mth.sin(2f * theta + 0.21f * along + 0.9f * t + 0.3f)
                + 0.35f * Mth.sin(3f * theta - 0.33f * along + 1.7f)
                + 0.30f * Mth.sin(5f * theta + 0.47f * along - 0.6f * t + 4.1f)
                + 0.18f * Mth.sin(7f * theta - 0.71f * along + 0.8f * t + 2.2f)
                + 0.12f * Mth.sin(11f * theta + 1.13f * along + 5.3f)
                + 0.08f * Mth.sin(17f * theta - 1.57f * along + 1.1f * t);
        return s / 1.53f;
    }

    /** Eclair en zigzag qui part du fond vers le bord de l'ecran, avec un halo. */
    private static void bolt(BufferBuilder buffer, Matrix4f m, int slot, float cx, float cy, float reach,
                             float intensity, float red) {
        final java.util.Random random = new java.util.Random(slot * 0x9E3779B97F4A7C15L);
        final float angle = random.nextFloat() * Mth.TWO_PI;
        float x = cx + Mth.cos(angle) * reach * 0.12f;
        float y = cy + Mth.sin(angle) * reach * 0.12f;
        final int pieces = 9;
        final float length = reach * (0.45f + random.nextFloat() * 0.35f) / pieces;
        final int core = ((int) (255 * intensity) << 24) | 0xEEF4FF;
        final int glow = ((int) (70 * intensity) << 24) | mix(0xA9C4FF, 0xFF6048, red);
        float heading = angle;
        for (int i = 0; i < pieces; i++) {
            heading += (random.nextFloat() - 0.5f) * 1.1f;
            final float nx = x + Mth.cos(heading) * length;
            final float ny = y + Mth.sin(heading) * length;
            final float thin = 1f - i / (float) pieces;
            line(buffer, m, x, y, nx, ny, 7f * thin + 2f, glow);
            line(buffer, m, x, y, nx, ny, 1.6f * thin + 0.6f, core);
            x = nx;
            y = ny;
        }
    }

    private static void line(BufferBuilder buffer, Matrix4f m, float x0, float y0, float x1, float y1, float width,
                             int argb) {
        final float dx = x1 - x0;
        final float dy = y1 - y0;
        final float len = Math.max(0.001f, Mth.sqrt(dx * dx + dy * dy));
        final float nx = -dy / len * width / 2f;
        final float ny = dx / len * width / 2f;
        vertex(buffer, m, x0 + nx, y0 + ny, argb);
        vertex(buffer, m, x0 - nx, y0 - ny, argb);
        vertex(buffer, m, x1 + nx, y1 + ny, argb);
        vertex(buffer, m, x1 + nx, y1 + ny, argb);
        vertex(buffer, m, x0 - nx, y0 - ny, argb);
        vertex(buffer, m, x1 - nx, y1 - ny, argb);
    }

    /** Nombre pseudo-aleatoire stable entre 0 et 1 pour un creneau d'eclair. */
    private static float hash(int slot, int salt) {
        int x = slot * 0x27D4EB2D + salt * 0x165667B1;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        return (x & 0xFFFFFF) / (float) 0x1000000;
    }

    private static int mix(int a, int b, float t) {
        return (channel(Mth.lerp(t, a >> 16 & 0xFF, b >> 16 & 0xFF)) << 16) | (channel(Mth.lerp(t, a >> 8 & 0xFF, b >> 8 & 0xFF)) << 8)
                | channel(Mth.lerp(t, a & 0xFF, b & 0xFF));
    }

    private static float smooth(float v) {
        final float c = Mth.clamp(v, 0f, 1f);
        return c * c * (3f - 2f * c);
    }

    private static int channel(float v) {
        return Mth.clamp((int) v, 0, 255);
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
