package team.useless.therift.dimension.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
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
 * Crossing of the rift, client side: replaces the subspace and the loading screen (asked by the team, 19 December 2026,
 * after a stargate video: portal, white flash, vortex, white flash, arrival).
 * <p>Just before a jump, the server sends {@code PassagePayload} to the players on board (or to the traveller crossing
 * on foot). The client then covers the screen: purplish white flash, then an animated vortex in a HUD layer above
 * everything. For a change of world, Minecraft's {@link ReceivingLevelScreen} is not opened (it would release the mouse
 * and interrupt the game). The vortex opens onto the arrival world once the minimum duration (depending on distance)
 * has passed and the player's section is drawn (same test as Minecraft, {@code LevelLoadStatusManager}): another flash,
 * fade, stretching field of view and roll.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftPassage {

    /** Duration of the camera effect on arrival, in ticks. */
    private static final float CAMERA_TICKS = 30f;
    /** Safety: 30 s after the minimum duration, it opens whatever happens (Minecraft waits 30 s). */
    private static final long MAX_TUNNEL_MS = 30_000L;
    /** Change of world announced but never come (jump refused at the last moment): it reopens. */
    private static final long NO_CHANGE_MS = 5_000L;
    /** Same world: the player must have moved by at least this many blocks (the jump has happened). */
    private static final double MOVED = 8.0;
    /** Consecutive ticks during which the world must be ready (gives Sable time to send the ship). */
    private static final int READY_TICKS = 6;
    /** Entering the world at the end, under the flash rising from {@link #WHITE_AFTER_MS}, then fade to the world (ms). */
    private static final long FLASH_IN_MS = 480L;
    private static final long WHITE_AFTER_MS = 220L;
    private static final long FADE_OUT_MS = 750L;

    /** Start of the crossing (real clock), -1 outside a crossing. */
    private static long passageStart = -1;
    private static long minMillis;
    private static boolean otherLevel;
    /**
     * Diverted jump: the pane cracks at each of {@link #JOLTS}, shatters at {@link #RED_FROM}, and the vortex is red at {@link #RED_TO}
     * (seconds).
     */
    private static boolean wreck;
    private static final float[] JOLTS = {1.7f, 2.2f, 2.65f};
    private static final float RED_FROM = 3.1f;
    private static final float RED_TO = 3.6f;
    /** The world at the end, wiped out by the red, gives way to The Rift. */
    private static final float REOPEN_FROM = 4.3f;
    /** Number of beats already heard. */
    private static int jolts;
    private static int alarm;
    /** World and position of departure. */
    private static ClientLevel passageFrom;
    private static ResourceKey<Level> passageWorld;
    /** Moment (seconds) when the arrival world is known, -1 before. */
    private static float exitAt = -1;
    private static Vec3 startPos = Vec3.ZERO;
    /** Moment when the arrival world is ready (start of the fade), -1 before. */
    private static long revealAt = -1;
    private static int readyTicks;
    /** Start of the camera effect (game time). */
    private static long cameraStart = -100;

    private RiftPassage() {
    }

    /** The player is about to cross a rift: the vortex covers the screen at once. */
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

    /** The vortex still hides everything: the arrival flash is not at its strongest. */
    static boolean hides() {
        return WakingCocoonClient.covers() || passageStart >= 0 && (revealAt < 0 || System.currentTimeMillis() - revealAt < FLASH_IN_MS);
    }

    /** The scene waiting under the vortex starts: the fade of the flash runs from now. */
    static void uncover() {
        if (passageStart >= 0 && revealAt >= 0) {
            revealAt = Math.max(revealAt, System.currentTimeMillis() - FLASH_IN_MS);
        }
    }

    /** Disconnection during a crossing: nothing must stay on the menu screen or in the next world. */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        passageStart = -1;
        passageFrom = null;
        revealAt = -1;
    }

    /** The vortex, or its fade, is still on screen; or the cocoon of travel by map. */
    static boolean active() {
        return passageStart >= 0 || WakingCocoonClient.covers();
    }

    private static boolean covering() {
        return passageStart >= 0 && revealAt < 0;
    }

    /**
     * Minecraft opens {@link ReceivingLevelScreen} twice at each change of world ({@code Minecraft.setLevel} then
     * {@code ClientPacketListener.startWaitingForNewLevel}). During a crossing, both are refused.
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
            // Wind of the tunnel (stereo, no position); it fades out as soon as the vortex opens onto the arrival.
            LoopSounds.keep(RiftPassage.class, team.useless.therift.dimension.content.SoundContent.PASSAGE_VORTEX.get(),
                    net.minecraft.sounds.SoundSource.AMBIENT, null, 1.0f, 1.0f - 0.3f * red((now - passageStart) / 1000f));
            if (red((now - passageStart) / 1000f) > 0f && mc.player != null && alarm++ % 14 == 0) {
                mc.player.playNotifySound(team.useless.therift.dimension.content.SoundContent.RIFT_WARNING.get(),
                        net.minecraft.sounds.SoundSource.AMBIENT, 1.0f, alarm % 28 == 1 ? 1.0f : 0.75f);
            }
            // one crack per hit, then the crash
            while (wreck && jolts <= JOLTS.length && now - passageStart >= 1000 * (jolts < JOLTS.length ? JOLTS[jolts] : RED_FROM)) {
                final boolean last = jolts++ == JOLTS.length;
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.GLASS_BREAK, last ? 0.5f : 0.7f + 0.1f * jolts, last ? 1.0f : 0.5f));
            }
            // Minecraft would have replaced the open screen (console, inventory...) with the loading one: it is closed.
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

    /** Has the player arrived, and is the world drawn around them? (like {@code LevelLoadStatusManager}) */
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
     * Drawn after the whole HUD, including what other mods add at the end (JourneyMap's minimap, which gave the jump
     * away by showing the position): lowest priority, and in front of everything in depth.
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
     * Crossing: purplish white flash, opening onto the vortex in 0.4 s; the vortex turns while the world loads; then
     * you enter the world at the end, another flash (0.5 s in all) and fade to the arrival world (0.75 s).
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
            // a scene is waiting: the flash stays full until its first frame, otherwise you see through the player's
            // eyes for an instant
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
                // Jolts: the whole vortex shakes, enlarged so as not to uncover the edge of the screen.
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
     * Diverted jump: the vortex was being seen through a pane. It cracks in three hits, then its pieces fly towards the player and
     * uncover the red vortex; those at the edges stay in place, split.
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
        // the pane covers the whole screen: 2.7 eye sizes to the corners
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
                // from the centre to the edges, fast then slower and slower
                final float t = Mth.clamp((seconds - RED_FROM - 0.07f * k - 0.12f * chance) / 1.3f, 0f, 1f);
                return 1f - (1f - t) * (1f - t);
            }

            @Override
            boolean floats(int j, int k) {
                return false;
            }

            @Override
            float[] place(int j, int k, float u, float cx, float cy) {
                // towards the camera: it moves away from the centre and grows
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

    /** Share of red (0 to 1) of a diverted jump. */
    private static float red(float seconds) {
        return wreck ? smooth((seconds - RED_FROM) / (RED_TO - RED_FROM)) : 0f;
    }

    /** Edges pulsing to the rhythm of the alarm, and warning message. */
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

    /** Cloud images of {@link RiftVortex}, computed in the background as soon as a world is entered. */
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
                    // NativeImage stores colours in the order alpha, blue, green, red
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
     * The end of the vortex: a glow while the arrival world is not known, then that world, caught in the clouds. Diverted jump: the world
     * being left is shown (nothing must give the shipwreck away), the red wipes it out when the pane shatters, then The Rift appears.
     */
    private static RiftVortex.Exit exit(float seconds, float rush) {
        final Level level = Minecraft.getInstance().level;
        if (exitAt < 0 && level != null && (!otherLevel || level != passageFrom || revealAt >= 0)) {
            exitAt = seconds;
        }
        final boolean lured = wreck && seconds < REOPEN_FROM;
        final ResourceKey<Level> world = lured ? passageWorld : level == null ? null : level.dimension();
        final String name = world == Level.OVERWORLD ? "overworld" : world == Level.NETHER ? "nether" : world == Level.END ? "end" : "rift";
        final float since = wreck ? seconds - (lured ? 0.1f : REOPEN_FROM) : exitAt < 0 ? 0f : seconds - Math.max(exitAt, 0.1f);
        final float seen = smooth(since / 0.7f) * (lured ? 1f - smooth((seconds - RED_FROM) / 0.6f) : 1f);
        // the vortex opens onto the arrival: it is shown, even if the world has only just become known
        return new RiftVortex.Exit(name, Math.max(seen, smooth(rush * 2f)), 1f - (float) Math.exp(-1600f * seconds / Math.max(1000, minMillis)), rush);
    }

    private static void drawTunnel(GuiGraphics graphics, float seconds, float red, RiftVortex.Exit exit) {
        graphics.flush();
        // the HUD, already covered, keeps its depth: otherwise the hearts and the hotbar are cut out in the flash
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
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

    /** Layers of the vortex, with Minecraft shaders only. */
    private static final class Screen implements RiftVortex.Canvas {
        private final GuiGraphics graphics;
        private final Matrix4f matrix;
        private BufferBuilder buffer;
        private boolean textured;
        private boolean light;
        private boolean dark;

        Screen(GuiGraphics graphics) {
            this.graphics = graphics;
            matrix = graphics.pose().last().pose();
        }

        @Override
        public void clouds(int image, boolean added) {
            flush();
            textured = true;
            light = added;
            dark = false;
            buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, cloud(image));
        }

        @Override
        public void color() {
            flush();
            textured = light = dark = false;
            buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }

        @Override
        public void shade(int image) {
            clouds(image, false);
            dark = true;
        }

        @Override
        public void decor(String image) {
            clouds(RiftVortex.SMOKE, false);
            RenderSystem.setShaderTexture(0, TheRift.id("textures/misc/rift/" + image + ".png"));
        }

        void flush() {
            final MeshData mesh = buffer == null ? null : buffer.build();
            buffer = null;
            if (mesh == null) {
                return;
            }
            if (dark) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
            } else if (light) {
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

    /** Stable pseudo-random number between 0 and 1. */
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

    // --- Camera effect on arrival ------------------------------------------------------------------------------

    /** Intensity from 0 to 1: rises in 4 ticks, then fades. */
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
