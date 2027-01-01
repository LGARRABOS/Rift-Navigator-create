package team.useless.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import team.useless.therift.TheRift;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Health bars of The Rift's bosses (asked by the team, 26 December 2026) in place of Minecraft's. A bar is recognised by the key of its
 * name ({@code entity.therift.<id>}): adding {@code textures/gui/boss_bar/<id>_frame|_fill|_sealed.png} is enough to dress a new
 * boss. White bar on the server: the boss is untouchable. A running clock (puzzle, arena closing) is only a thin line, so that it
 * does not look like health (asked by the team, the same day).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class BossBars {
    private static final int WIDTH = 224, HEIGHT = 40, FILL_X = 18, FILL_Y = 20, FILL_W = 188, FILL_H = 8;
    /** Time of the puzzles, and closing of the arena. */
    private static final String TRIAL = "message.therift.trial_clock", FLOOD = "message.therift.flood_clock";
    private static final java.util.Set<String> CLOCKS = java.util.Set.of(TRIAL, FLOOD, "message.therift.arena_closing", "message.therift.arena_locked");
    /** Half-length of the time line. */
    private static final int THREAD = 45;
    private static final ResourceLocation TITLE = TheRift.id("title");
    /** Thresholds where the fight changes, as a share of health. */
    private static final Map<String, float[]> MARKS = Map.of("sylvan_guardian", new float[]{0.75f, 0.5f}, "sylvan_guardian_reactivated", new float[]{0.6f, 0.26f},
            "reef_hermit", new float[]{0.65f, 0.35f}, "deep_hermit", new float[]{0.7f, 0.35f});
    /** Health still shown by the light trail, and time of the last draw. */
    private static final Map<UUID, float[]> TRAIL = new HashMap<>();
    private static long drawn;
    /** For the current frame: bottom of the last bar, and line of a puzzle already drawn. */
    private static int bottom = 12;
    private static boolean timed;

    private BossBars() {
    }

    @SubscribeEvent
    public static void layers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, TheRift.id("trial_clock"), (graphics, delta) -> spare(graphics));
    }

    /**
     * Minecraft stops the bars at a third of the screen and does not give them to everyone: if a puzzle's time was not drawn with them,
     * it is drawn here, from the dial on the wall (asked by the team, 28 December 2026: it went missing once).
     */
    private static void spare(GuiGraphics g) {
        final int y = bottom - 5;
        final boolean done = timed;
        bottom = 12;
        timed = false;
        final Minecraft mc = Minecraft.getInstance();
        final int[] time = done || mc.options.hideGui || mc.player == null ? null : ZoneRenderer.clock(mc.player);
        if (time != null) {
            thread(g, g.guiWidth() / 2, y, Mth.clamp(time[0] / (float) Math.max(1, time[1]), 0, 1), time[0] <= 200, Util.getMillis());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void below(CustomizeGuiOverlayEvent.BossEventProgress event) {
        bottom = event.getY() + event.getIncrement();
        timed |= event.getBossEvent().getName().getContents() instanceof TranslatableContents name && name.getKey().equals(TRIAL);
    }

    @SubscribeEvent
    public static void draw(CustomizeGuiOverlayEvent.BossEventProgress event) {
        final BossEvent boss = event.getBossEvent();
        if (!(boss.getName().getContents() instanceof TranslatableContents name)) {
            return;
        }
        final String key = name.getKey();
        if (CLOCKS.contains(key)) {
            clock(event, key.equals(TRIAL) || key.equals(FLOOD));
            return;
        }
        final String id = key.startsWith("entity.therift.") ? key.substring("entity.therift.".length()) : null;
        final Minecraft mc = Minecraft.getInstance();
        final ResourceLocation frame = id == null ? null : TheRift.id("textures/gui/boss_bar/" + id + "_frame.png");
        if (frame == null || mc.getResourceManager().getResource(frame).isEmpty()) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(HEIGHT + 2);
        final long now = Util.getMillis();
        if (now - drawn > 5000) {
            TRAIL.clear();
        }
        drawn = now;
        final GuiGraphics g = event.getGuiGraphics();
        final int x = (g.guiWidth() - WIDTH) / 2, y = event.getY() - 10;
        final float life = Mth.clamp(boss.getProgress(), 0, 1);
        final boolean sealed = boss.getColor() == BossEvent.BossBarColor.WHITE;
        // lost health stays light for a moment, then melts away
        final float[] trail = TRAIL.computeIfAbsent(boss.getId(), k -> new float[]{life, now, now});
        if (life >= trail[0]) {
            trail[0] = life;
        }
        final float seconds = Math.min(0.1f, (now - (long) trail[1]) / 1000f);
        trail[1] = now;
        trail[0] = Math.max(life, trail[0] - seconds * Math.max(0.03f, (trail[0] - life) * 1.8f));

        RenderSystem.enableBlend();
        g.fill(x + FILL_X, y + FILL_Y, x + FILL_X + FILL_W, y + FILL_Y + FILL_H, 0xFF0E0A14);
        final int lit = Math.round(life * FILL_W), lost = Math.round(trail[0] * FILL_W);
        if (lost > lit) {
            g.fill(x + FILL_X + lit, y + FILL_Y, x + FILL_X + lost, y + FILL_Y + FILL_H, 0xFFFFE9C8);
        }
        final ResourceLocation fill = TheRift.id("textures/gui/boss_bar/" + id + (sealed ? "_sealed.png" : "_fill.png"));
        g.blit(fill, x + FILL_X, y + FILL_Y, 0, 0, lit, FILL_H, FILL_W, FILL_H);
        for (float mark : MARKS.getOrDefault(id, new float[0])) {
            final int at = x + FILL_X + Math.round(mark * FILL_W);
            g.fill(at - 1, y + FILL_Y, at + 1, y + FILL_Y + FILL_H, life > mark ? 0xD0180C1E : 0x60FFFFFF);
        }
        RenderSystem.enableBlend();
        g.blit(frame, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        RenderSystem.disableBlend();

        title(g, mc, boss.getName(), g.guiWidth() / 2, y + 5, id.equals("sylvan_guardian_reactivated") ? 0xFFFFCEA0 : 0xFFD6F0EE);
    }

    /** Running clock: the line alone for a puzzle (the dial on the wall says the rest), with its sentence for the arena door. */
    private static void clock(CustomizeGuiOverlayEvent.BossEventProgress event, boolean trial) {
        final BossEvent time = event.getBossEvent();
        final GuiGraphics g = event.getGuiGraphics();
        final int y = event.getY() + (trial ? -5 : 5);
        event.setCanceled(true);
        event.setIncrement(trial ? 14 : 24);
        if (!trial) {
            title(g, Minecraft.getInstance(), time.getName(), g.guiWidth() / 2, y - 13, 0xFFC9BFD6);
        }
        thread(g, g.guiWidth() / 2, y, Mth.clamp(time.getProgress(), 0, 1), trial && time.getColor() == BossEvent.BossBarColor.RED, Util.getMillis());
    }

    /** Two-pixel line shrinking towards its middle; it pulses red at the end. */
    private static void thread(GuiGraphics g, int cx, int y, float left, boolean hurry, long now) {
        final int half = Math.round(left * THREAD);
        final int beat = (int) (40 * Math.sin(now / 90.0));
        final int color = hurry ? 0xFF000000 | 215 + beat << 16 | 70 + beat << 8 | 70 + beat : 0xFFC9BFD6;
        g.fill(cx - THREAD - 1, y - 1, cx + THREAD + 1, y + 3, 0x70100B16);
        g.fill(cx - half, y, cx + half, y + 2, color);
        for (int dy = -2; dy < 4; dy++) {
            // small diamond in the middle
            final int wide = dy < 1 ? dy + 3 : 4 - dy;
            g.fill(cx - wide - 1, y + dy, cx + wide + 1, y + dy + 1, 0xFF100B16);
            g.fill(cx - wide, y + dy, cx + wide, y + dy + 1, color);
        }
    }

    private static void title(GuiGraphics g, Minecraft mc, Component name, int cx, int y, int color) {
        final Font font = mc.font;
        final Component title = mc.getResourceManager().getResource(TheRift.id("font/title.json")).isPresent()
                ? name.copy().withStyle(style -> style.withFont(TITLE)) : name;
        final int x = cx - font.width(title) / 2;
        for (int[] side : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            g.drawString(font, title, x + side[0], y + side[1], 0xFF140C1A, false);
        }
        g.drawString(font, title, x, y, color, false);
    }
}
