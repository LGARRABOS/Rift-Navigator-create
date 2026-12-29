package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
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

import java.util.concurrent.CompletableFuture;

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
    /** Entree dans la faille du bout, sous l'eclat qui monte a partir de {@link #WHITE_AFTER_MS}, puis fondu sur le monde (ms). */
    private static final long FLASH_IN_MS = 480L;
    private static final long WHITE_AFTER_MS = 220L;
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
    /** La faille du bout, refermee, se rouvre sur The Rift. */
    private static final float REOPEN_FROM = 4.3f;
    /** Nombre de coups deja entendus. */
    private static int jolts;
    private static int alarm;
    /** Monde et position de depart. */
    private static ClientLevel passageFrom;
    private static ResourceKey<Level> passageWorld;
    /** Moment (secondes) ou le monde d'arrivee est connu, -1 avant. */
    private static float exitAt = -1;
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
        passageWorld = mc.level == null ? null : mc.level.dimension();
        exitAt = -1;
        startPos = mc.player == null ? Vec3.ZERO : mc.player.position();
        revealAt = -1;
        readyTicks = 0;
        SceneCamera.cut();
    }

    /** Le vortex cache encore tout : l'eclat d'arrivee n'est pas a son plus fort. */
    static boolean hides() {
        return WakingCocoonClient.covers() || passageStart >= 0 && (revealAt < 0 || System.currentTimeMillis() - revealAt < FLASH_IN_MS);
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

    /** Le vortex, ou son fondu, est encore a l'ecran ; ou le cocon du voyage par la carte. */
    static boolean active() {
        return passageStart >= 0 || WakingCocoonClient.covers();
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
     * puis on entre dans la faille du bout, nouvel eclat (0,5 s en tout) et fondu sur le monde d'arrivee (0,75 s).
     */
    private static void renderPassage(GuiGraphics graphics, DeltaTracker delta) {
        if (passageStart < 0) {
            return;
        }
        final long now = System.currentTimeMillis();
        final float seconds = (now - passageStart) / 1000f;
        final float tunnel;
        final float white;
        float rush = 0f;
        if (revealAt < 0) {
            tunnel = 1f;
            white = 1f - Mth.clamp((now - passageStart - 60f) / 400f, 0f, 1f);
        } else {
            // une scene attend : l'eclat reste plein jusqu'a sa premiere image, sinon on voit un instant par les yeux du joueur
            final long e = SceneCamera.waiting() ? Math.min(now - revealAt, FLASH_IN_MS - 1) : now - revealAt;
            if (e < FLASH_IN_MS) {
                tunnel = 1f;
                white = smooth((e - WHITE_AFTER_MS) / (float) (FLASH_IN_MS - WHITE_AFTER_MS - 20));
                rush = e / (float) FLASH_IN_MS;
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
            drawTunnel(graphics, seconds, red, exit(seconds, rush));
            if (wreck) {
                drawGlass(graphics, seconds);
            }
            graphics.pose().popPose();
            if (red > 0f) {
                drawWarning(graphics, seconds, red * (1f - white));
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
        graphics.pose().translate(w / 2f, h * 0.84f, 0);
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(font, text, -font.width(text) / 2, 0, (alpha << 24) | 0xFFD8D0, true);
        graphics.pose().popPose();
    }

    // --- Vortex ----------------------------------------------------------------------------------------------------

    /** Images de nuages de {@link RiftVortex}, calculees en arriere-plan des l'entree dans un monde. */
    private static CompletableFuture<int[][]> clouds;
    private static final ResourceLocation[] CLOUDS = new ResourceLocation[3];

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        prepareClouds();
    }

    private static void prepareClouds() {
        if (clouds == null && CLOUDS[0] == null) {
            clouds = CompletableFuture.supplyAsync(RiftVortex::images, Util.backgroundExecutor());
        }
    }

    private static ResourceLocation cloud(int image) {
        if (CLOUDS[0] == null) {
            prepareClouds();
            final int[][] images = clouds.join();
            clouds = null;
            for (int i = 0; i < images.length; i++) {
                final NativeImage pixels = new NativeImage(RiftVortex.SIZE, RiftVortex.SIZE, false);
                for (int p = 0; p < images[i].length; p++) {
                    final int c = images[i][p];
                    // NativeImage range les couleurs dans l'ordre alpha, bleu, vert, rouge
                    pixels.setPixelRGBA(p % RiftVortex.SIZE, p / RiftVortex.SIZE, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255);
                }
                final DynamicTexture texture = new DynamicTexture(pixels);
                texture.setFilter(true, false);
                CLOUDS[i] = TheRift.id("vortex_clouds_" + i);
                Minecraft.getInstance().getTextureManager().register(CLOUDS[i], texture);
            }
        }
        return CLOUDS[image];
    }

    /**
     * La sortie au bout du vortex : une fente tant que le monde d'arrivee n'est pas connu, puis la faille s'ouvre dessus. Saut devie : elle
     * montre le monde que l'on quitte (rien ne doit trahir le naufrage), se referme quand la vitre eclate et se rouvre sur The Rift.
     */
    private static RiftVortex.Exit exit(float seconds, float rush) {
        final Level level = Minecraft.getInstance().level;
        if (exitAt < 0 && level != null && (!otherLevel || level != passageFrom || revealAt >= 0)) {
            exitAt = seconds;
        }
        final boolean lured = wreck && seconds < REOPEN_FROM;
        final ResourceKey<Level> world = lured ? passageWorld : level == null ? null : level.dimension();
        final boolean home = world == Level.OVERWORLD;
        final int color = world == Level.NETHER ? 0xFF4A2A : world == Level.END ? 0xB8F0C0 : 0xB44CFF;
        final float since = lured ? seconds - 0.3f : wreck ? seconds - REOPEN_FROM : exitAt < 0 ? 0f : seconds - Math.max(exitAt, 0.3f);
        final float open = Mth.lerp(smooth(since / 1.1f), RiftVortex.SLIT, 1f);
        // le vortex s'ouvre sur l'arrivee : la faille est ouverte, meme si le monde vient seulement d'etre connu
        return new RiftVortex.Exit(color, home, Math.max(open, Mth.lerp(smooth(rush * 2f), 0f, 1f)),
                lured ? Mth.clamp((seconds - RED_FROM) / (REOPEN_FROM - RED_FROM), 0f, 0.99f) : 0f,
                1f - (float) Math.exp(-1600f * seconds / Math.max(1000, minMillis)), rush);
    }

    private static void drawTunnel(GuiGraphics graphics, float seconds, float red, RiftVortex.Exit exit) {
        graphics.flush();
        final Screen screen = new Screen(graphics);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        new RiftVortex(screen, graphics.guiWidth(), graphics.guiHeight(), seconds, red, exit).draw();
        screen.flush();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    /** Couches du vortex, avec les shaders de Minecraft seulement. */
    private static final class Screen implements RiftVortex.Canvas {
        private final GuiGraphics graphics;
        private final Matrix4f matrix;
        private BufferBuilder buffer;
        private boolean textured;
        private boolean light;

        Screen(GuiGraphics graphics) {
            this.graphics = graphics;
            matrix = graphics.pose().last().pose();
        }

        @Override
        public void clouds(int image, boolean added) {
            flush();
            textured = true;
            light = added;
            buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, cloud(image));
        }

        @Override
        public void color() {
            flush();
            textured = light = false;
            buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }

        @Override
        public void rift(RiftMesh.Look look, float x, float y, float scale) {
            flush();
            // la faille teste et ecrit la profondeur : epaisseur ecrasee, et un peu en retrait pour que l'eclat passe devant. Celle du HUD,
            // deja recouvert, est effacee : sinon les coeurs et la barre d'objets se decoupent dans la faille
            RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.enableDepthTest();
            RiftMesh.draw(look, new Matrix4f(matrix).translate(x, y, -40).scale(scale, -scale, 0.5f), graphics.bufferSource(), RiftLayers.GLOW);
            graphics.flush();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
        }

        void flush() {
            final MeshData mesh = buffer == null ? null : buffer.build();
            buffer = null;
            if (mesh == null) {
                return;
            }
            if (light) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            } else {
                RenderSystem.defaultBlendFunc();
            }
            BufferUploader.drawWithShader(mesh);
        }

        @Override
        public void point(float x, float y, float u, float v, int rgb, float alpha) {
            final var point = buffer.addVertex(matrix, x, y, 0f);
            if (textured) {
                point.setUv(u, v);
            }
            point.setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, Mth.clamp((int) (255 * alpha), 0, 255));
        }
    }

    /** Nombre pseudo-aleatoire stable entre 0 et 1. */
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
