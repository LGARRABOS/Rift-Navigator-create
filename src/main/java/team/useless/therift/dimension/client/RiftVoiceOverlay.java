package team.useless.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * The final boss speaks to the player: the top of the screen darkens, its eye opens (same colours as the {@code
 * rift_creature} model), the lines {@code voice.therift.<scene>_<n>} are written letter by letter, then the eye closes.
 * The world disappears in a black mist and a living shadow gnaws at the edges of the screen to the heartbeat of the music.
 * A sinister track replaces the game's music, each letter has its beep, and the player is frozen ({@link SceneHold}).
 * Pause and chat remain possible; the scene stops while the game is paused.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftVoiceOverlay {
    /** Durations in ticks. */
    static final int OPENING = 40;
    private static final int CLOSING = 30;
    private static final int HOLD = 40;
    private static final int FADE = 8;
    private static final float CHARS_PER_TICK = 0.7f;

    /** Eye, in drawing pixels: half-width and half-height. */
    private static final int EYE_W = 26;
    static final int EYE_H = 13;
    private static final int LID = 0xE39CCB;
    private static final int LID_DARK = 0x9C5A8C;
    private static final int VOID = 0x0B0612;
    private static final int WHITE = 0xD2CDD8;
    private static final int IRIS = 0xB06CFF;
    private static final int IRIS_DARK = 0x7A3FD0;
    private static final int TEXT = 0xF0C8FF;
    /** Shadow of the edges: segments of the outline, and heartbeat of {@code dimension.voice_music} (ticks). */
    private static final int SEGMENTS = 72;
    static final int HEART_TICKS = 40;
    /** View distance, in blocks, when the mist has closed in. */
    private static final float SIGHT = 9f;

    /** Ticks since the start of the scene, -1 outside a scene. */
    private static int age = -1;
    private static int line;
    private static int lineAge;
    /** Keys of the current scene's lines, and chat message at the end (or empty). */
    private static List<String> lines = List.of();
    private static String chat = "";
    /** Scene received during the vortex: it waits until the arrival is visible. */
    private static boolean waiting;

    private RiftVoiceOverlay() {
    }

    /** The player skips the scene: the eye closes from where it is. */
    private static void skip() {
        lineAge = line < 0 ? Math.max(0, CLOSING - lineAge * CLOSING / OPENING) : 0;
        line = lines.size();
        Minecraft.getInstance().getSoundManager().stop(SoundContent.VOICE.get().getLocation(), SoundSource.AMBIENT);
        play(SoundContent.RIFT_CLOSE.get(), 1f, 0.7f);
    }

    /** The mist closes in around the player, a little more with each beat (also when {@link RiftFog} has already set its own). */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onFog(ViewportEvent.RenderFog event) {
        if (holding()) {
            final float partial = (float) event.getPartialTick();
            final float close = openness(partial);
            final float sight = SIGHT - 1.5f * heart(age + partial);
            SteadyFog.claim(close);
            event.setNearPlaneDistance(Mth.lerp(close, event.getNearPlaneDistance(), 0f));
            event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), Mth.lerp(close, event.getFarPlaneDistance(), sight)));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (holding()) {
            final float close = openness((float) event.getPartialTick());
            event.setRed(Mth.lerp(close, event.getRed(), 0.030f));
            event.setGreen(Mth.lerp(close, event.getGreen(), 0.008f));
            event.setBlue(Mth.lerp(close, event.getBlue(), 0.050f));
        }
    }

    /** The sky is drawn without fog: without this veil, islands and terrain drowned in the mist stood out in black against it. In every world. */
    @SubscribeEvent
    public static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || !holding()) {
            return;
        }
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RiftSky.veil(event.getModelViewMatrix(), openness(event.getPartialTick().getGameTimeDeltaPartialTick(false)));
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    /**
     * @param keys     translation keys of the lines
     * @param chatLine key of the chat message at the end, or empty
     */
    public static void start(List<String> keys, String chatLine) {
        if (keys.isEmpty()) {
            return;
        }
        lines = List.copyOf(keys);
        chat = chatLine;
        waiting = true;
        SceneHold.prepare();
        age = -1;
    }

    private static void open() {
        waiting = false;
        age = 0;
        line = -1;
        lineAge = 0;
        SceneHold.begin(RiftVoiceOverlay::skip);
        play(SoundContent.RIFT_OPEN.get(), 1f, 0.7f);
    }

    /** Is the player frozen by the scene? */
    static boolean holding() {
        return age >= 0;
    }

    /** The game's music goes silent: only the scene's remains. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMusic(SelectMusicEvent event) {
        if (holding()) {
            event.setMusic(null);
        }
    }

    /** The field of view narrows slowly, as if the player were being drawn in. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (holding()) {
            event.setFOV(event.getFOV() * (1.0 - 0.15 * openness((float) event.getPartialTick())));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        waiting = false;
        age = -1;
    }

    private static void play(SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.getLocation(), SoundSource.AMBIENT, volume,
                pitch, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** Beep for a letter that appeared during this tick (only one per tick, none for spaces and punctuation). */
    private static void speakLetters() {
        final String full = text(line);
        final int before = Math.min(full.length(), (int) ((lineAge - 1) * CHARS_PER_TICK));
        final int now = Math.min(full.length(), (int) (lineAge * CHARS_PER_TICK));
        if (full.substring(before, now).chars().anyMatch(Character::isLetterOrDigit)) {
            play(SoundContent.VOICE_LETTER.get(), 0.8f, 0.85f + Minecraft.getInstance().level.random.nextFloat() * 0.25f);
        }
    }

    private static String text(int index) {
        return I18n.get(lines.get(index));
    }

    private static int lineLength(int index) {
        return Mth.ceil(text(index).length() / CHARS_PER_TICK) + HOLD;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (waiting && mc.player != null && !mc.isPaused() && !RiftPassage.active() && !SceneHold.active()) {
            open();
        }
        if (age < 0 || mc.isPaused() || mc.player == null) {
            return;
        }
        age++;
        lineAge++;
        if (line < lines.size()) {
            LoopSounds.keep(RiftVoiceOverlay.class, SoundContent.VOICE_MUSIC.get(), SoundSource.AMBIENT, null, 0.9f, 1f);
        }
        if (line >= 0 && line < lines.size()) {
            speakLetters();
        }
        if (line < lines.size()) {
            if (lineAge < (line < 0 ? OPENING : lineLength(line))) {
                return;
            }
            line++;
            lineAge = 0;
            if (line == 0 || line == lines.size() - 1) {
                play(SoundContent.VOICE.get(), 0.8f, line == 0 ? 1f : 0.85f);
            } else if (line == lines.size()) {
                SceneHold.closing();
                play(SoundContent.RIFT_CLOSE.get(), 1f, 0.7f);
            }
        } else if (lineAge >= CLOSING) {
            age = -1;
            SceneHold.end();
            if (!chat.isEmpty()) {
                mc.gui.getChat().addMessage(Component.translatable(chat)
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (age < 0) {
            return;
        }
        final float partial = Minecraft.getInstance().isPaused() ? 0f : event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final float time = age + partial;
        final float phase = lineAge + partial;
        final float open = openness(partial);
        final GuiGraphics g = event.getGuiGraphics();
        g.pose().pushPose();
        g.pose().translate(0, 0, 1000);
        final int w = g.guiWidth();
        final int h = g.guiHeight();
        // Shadow: dense at the top, behind the eye and the text; light on the rest.
        final float pulse = 0.93f + 0.07f * Mth.sin(time * 0.12f);
        g.fillGradient(0, 0, w, h * 3 / 4, argb(0.88f * open * pulse, 0x07030D), argb(0.12f * open, 0x1A0830));
        g.fillGradient(0, h * 3 / 4, w, h, argb(0.12f * open, 0x1A0830), argb(0.45f * open * pulse, 0x1A0830));

        drawShadow(g, w, h, time, open);

        final int unit = h >= 300 ? 2 : 1;
        final int eyeY = Math.max(h / 5, (EYE_H + 6) * unit + 4);
        // closed in the middle of opening (scene skipped): the pane mends from where it was
        final float left = line < lines.size() ? 1 : 1 - smooth(phase / CLOSING);
        drawBrokenEye(g, w / 2, eyeY, unit, time, time, left, Math.max(0, 1.7f * left - 0.7f) * blink(time));
        if (line >= 0 && line < lines.size()) {
            drawLine(g, w, eyeY + (EYE_H + 7) * unit, phase, time);
        }
        SceneHold.drawSkip(g, w, h, open, partial);
        g.flush();
        g.pose().popPose();
    }

    /** Opening of the eye, from 0 to 1. */
    private static float openness(float partial) {
        final float phase = lineAge + partial;
        return line < 0 ? smooth(phase / OPENING) : line < lines.size() ? 1f : 1f - smooth(phase / CLOSING);
    }

    private static float smooth(float x) {
        final float c = Mth.clamp(x, 0f, 1f);
        return c * c * (3f - 2f * c);
    }

    private static int argb(float alpha, int rgb) {
        return Mth.clamp((int) (alpha * 255f), 0, 255) << 24 | rgb;
    }

    /** Double heartbeat, from 0 to 1, in time with the music (0 and 0.34 s, every 2 s). */
    private static float heart(float time) {
        final float t = time % HEART_TICKS;
        return Math.max((float) Math.exp(-t / 4f), t < 6.8f ? 0f : 0.7f * (float) Math.exp(-(t - 6.8f) / 5f));
    }

    /** Shadow gnawing at the screen from the edges: irregular rippling outline, tighter with each beat. */
    static void drawShadow(GuiGraphics g, int w, int h, float time, float open) {
        if (open <= 0f) {
            return;
        }
        g.flush();
        final Matrix4f m = g.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        final float size = 1.45f - 0.6f * open - 0.05f * heart(time) * open;
        for (int j = 0; j < SEGMENTS; j++) {
            final float a = j * Mth.TWO_PI / SEGMENTS;
            final float b = (j + 1) * Mth.TWO_PI / SEGMENTS;
            final float ra = size * tendrils(a, time);
            final float rb = size * tendrils((j + 1) % SEGMENTS * Mth.TWO_PI / SEGMENTS, time);
            shadowBand(buffer, m, w, h, a, b, ra * 0.62f, rb * 0.62f, ra, rb, argb(0f, VOID), argb(0.72f * open, VOID));
            shadowBand(buffer, m, w, h, a, b, ra, rb, 2.2f, 2.2f, argb(0.72f * open, VOID), argb(open, 0x030106));
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static float tendrils(float angle, float time) {
        return 1f + 0.07f * Mth.sin(angle * 5f + time * 0.05f) + 0.05f * Mth.sin(angle * 11f - time * 0.08f)
                + 0.04f * Mth.sin(angle * 23f + time * 0.11f);
    }

    /** Band between two radii (1 = edge of the screen), from angle a to angle b. */
    private static void shadowBand(BufferBuilder buffer, Matrix4f m, int w, int h, float a, float b, float inA, float inB,
                                   float outA, float outB, int inner, int outer) {
        shadowPoint(buffer, m, w, h, a, inA, inner);
        shadowPoint(buffer, m, w, h, a, outA, outer);
        shadowPoint(buffer, m, w, h, b, inB, inner);
        shadowPoint(buffer, m, w, h, b, inB, inner);
        shadowPoint(buffer, m, w, h, a, outA, outer);
        shadowPoint(buffer, m, w, h, b, outB, outer);
    }

    private static void shadowPoint(BufferBuilder buffer, Matrix4f m, int w, int h, float angle, float radius, int color) {
        buffer.addVertex(m, w / 2f * (1f + Mth.cos(angle) * radius), h / 2f * (1f + Mth.sin(angle) * radius), 0f).setColor(color);
    }

    /** One brief blink about every 6 s. */
    private static float blink(float time) {
        final float t = time % 117f - 104f;
        return t < 0f || t > 8f ? 1f : Math.max(0.08f, Math.abs(t - 4f) / 4f);
    }

    /** Almond-shaped eye, drawn column by column; the iris drifts slowly, as if searching for the player. */
    static void drawEye(GuiGraphics g, int cx, int cy, int unit, float time, float open) {
        final int lookX = Math.round(Mth.sin(time * 0.045f) * 3f + Mth.sin(time * 0.017f) * 2f);
        final int lookY = Math.round(Mth.sin(time * 0.031f) * 1.5f);
        for (int x = -EYE_W; x <= EYE_W; x++) {
            final float side = x / (float) EYE_W;
            final int half = Math.round(EYE_H * open * (1f - side * side));
            final int lid = Math.abs(x) % 5 == 2 ? 4 : 3;
            column(g, cx, cy, unit, x, -half - lid, -half, LID);
            column(g, cx, cy, unit, x, half, half + lid, LID_DARK);
            column(g, cx, cy, unit, x, -half, half, VOID);
            if (Math.abs(x) <= 17) {
                clipped(g, cx, cy, unit, x, half - 1, -8, 9, WHITE);
            }
            final int ix = Math.abs(x - lookX);
            if (ix <= 7) {
                clipped(g, cx, cy, unit, x, half - 1, lookY - 7, lookY, IRIS_DARK);
                clipped(g, cx, cy, unit, x, half - 1, lookY, lookY + 8, IRIS);
            }
            if (ix <= 2) {
                final int pupil = ix <= 1 ? 5 : 2;
                clipped(g, cx, cy, unit, x, half - 1, lookY - pupil, lookY + pupil + 1, VOID);
            }
        }
    }

    private static void clipped(GuiGraphics g, int cx, int cy, int unit, int x, int half, int y0, int y1, int rgb) {
        column(g, cx, cy, unit, x, Math.max(y0, -half), Math.min(y1, half), rgb);
    }

    private static void column(GuiGraphics g, int cx, int cy, int unit, int x, int y0, int y1, int rgb) {
        if (y1 > y0) {
            g.fill(cx + x * unit, cy + y0 * unit, cx + (x + 1) * unit, cy + y1 * unit, 0xFF000000 | rgb);
        }
    }

    /** Birth of the eye: the pane cracks for this long (ticks) before it opens. */
    private static final float CRACKING = 13;

    /**
     * The eye in the split screen, like the gaze's: the pane cracks, pieces fall, the eye opens in the hole and the shards float around it. {@code
     * birth}: ticks since it appeared, {@code left}: 1, then towards 0 when it closes and the pane mends.
     */
    static void drawBrokenEye(GuiGraphics g, int cx, int cy, int unit, float time, float birth, float left, float open) {
        final float age = Math.min(1, birth / OPENING) * 110 * left, scale = 0.7f * unit;
        final Matrix4f m = g.pose().last().pose();
        final BrokenSky[] glass = new BrokenSky[1];
        glass(g, buffer -> {
            glass[0] = glass(buffer, m, cx, cy, scale, age, time, birth);
            glass[0].behind();
        });
        final float born = smooth((birth - CRACKING) / (OPENING - CRACKING)), reveal = Math.min(1, 2.5f * born * left);
        if (reveal > 0 && open > 0) {
            // the slit stretches from the middle to the corners
            final int half = Math.round((EYE_W + 1) * unit * reveal);
            g.enableScissor(cx - half, 0, cx + half + unit, g.guiHeight());
            drawEye(g, cx, cy, unit, time, open * born);
            g.disableScissor();
        }
        glass(g, buffer -> glass(buffer, m, cx, cy, scale, age, time, birth).front());
    }

    private static BrokenSky glass(BufferBuilder buffer, Matrix4f m, int cx, int cy, float scale, float age, float time, float birth) {
        // under the eye, where the line is written, the cracks fade once the pane is broken
        final float quiet = smooth((birth - OPENING) / 10);
        return new BrokenSky((x, y, rgb, alpha) -> buffer.addVertex(m, cx + x * scale, cy - y * scale, 0)
                .setColor(argb(alpha * (1 - quiet * (y < 0 ? 0.35f + 0.5f * smooth(-(y + 14) / 14) : 0.35f)), rgb)), age, time);
    }

    private static void glass(GuiGraphics g, java.util.function.Consumer<BufferBuilder> drawing) {
        g.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        drawing.accept(buffer);
        final var mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    /** Lines of similar length: the smallest width that keeps the same number of lines. */
    private static List<FormattedText> balancedRows(Font font, String full, int maxWidth) {
        List<FormattedText> rows = font.getSplitter().splitLines(full, maxWidth, Style.EMPTY);
        final int count = rows.size();
        for (int w = maxWidth - 8; count > 1 && w >= maxWidth / 2; w -= 8) {
            final List<FormattedText> narrower = font.getSplitter().splitLines(full, w, Style.EMPTY);
            if (narrower.size() > count) {
                break;
            }
            rows = narrower;
        }
        return rows;
    }

    /** Current line: letters written one by one, the last two still unreadable, slight shiver. */
    private static void drawLine(GuiGraphics g, int width, int top, float phase, float time) {
        final Font font = Minecraft.getInstance().font;
        final String full = text(line);
        final float left = lineLength(line) - phase;
        final float alpha = Mth.clamp(left / FADE, 0f, 1f);
        if (alpha < 0.05f) {
            return;
        }
        final float scale = 1.5f;
        int shown = Math.min(full.length(), (int) (phase * CHARS_PER_TICK));
        final boolean typing = shown < full.length();
        final List<FormattedText> rows = balancedRows(font, full, (int) (Math.min(width - 20, 360) / scale));
        final int shake = Mth.floor(time * 0.5f);
        final float dx = typing ? (shake * 31 % 3 - 1) * 0.5f : 0f;
        final float dy = typing ? (shake * 17 % 3 - 1) * 0.5f : 0f;
        g.pose().pushPose();
        g.pose().translate(width / 2f + dx, top + dy, 0);
        g.pose().scale(scale, scale, 1f);
        int y = 0;
        for (FormattedText row : rows) {
            final String s = row.getString();
            final int n = Math.min(s.length(), shown);
            if (n <= 0) {
                break;
            }
            final int clear = typing && n == shown ? Math.max(0, n - 2) : n;
            final MutableComponent visible = Component.literal(s.substring(0, clear))
                    .append(Component.literal(s.substring(clear, n)).withStyle(ChatFormatting.OBFUSCATED));
            g.drawString(font, visible, -font.width(s) / 2, y, argb(alpha, TEXT), true);
            shown -= s.length() + 1;
            y += font.lineHeight + 2;
        }
        g.pose().popPose();
    }
}
