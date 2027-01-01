package team.useless.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.client.Districts.District;
import team.useless.therift.dimension.invasion.District.State;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;

/**
 * What can be read of a quarter on screen: its name and use when entering it, what is happening to it at the top of the screen (attack, capture
 * under way, graft to destroy), and a marker with the distance to where you must go.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class DistrictHud {
    private static final ResourceLocation TITLE = TheRift.id("title");
    private static final int EDGE = 0x100B16, BACK = 0x1A1424, PALE = 0xE8F4F2;
    /** Banner: duration, and time before saying the same name again. */
    private static final int SHOWN = 3400, IN = 350, OUT = 700, AGAIN = 20_000;
    /** Farther from the village, nothing is shown any more. */
    private static final double REACH = 280;
    private static final int BAR = 96;

    @Nullable
    private static District last, named;
    private static long since;
    private static final Map<String, Long> SAID = new HashMap<>();
    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 eye = Vec3.ZERO;

    private DistrictHud() {
    }

    @SubscribeEvent
    public static void layers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.BOSS_OVERLAY, TheRift.id("districts"), (graphics, delta) -> draw(graphics, delta.getGameTimeDeltaPartialTick(false)));
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            VIEW.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
            eye = event.getCamera().getPosition();
        }
    }

    private static void draw(GuiGraphics g, float partial) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || Districts.all().isEmpty() || SceneHold.active() || PulseCalm.isInside()) {
            return;
        }
        final District here = DistrictLights.here();
        final long now = Util.getMillis();
        if (here != last) {
            last = here;
            if (here != null && now - SAID.getOrDefault(here.id, -AGAIN * 2L) > AGAIN) {
                named = here;
                since = now;
            }
        }
        if (here != null) {
            SAID.put(here.id, now);
        }
        RenderSystem.enableBlend();
        final District hot = hottest(mc.player.position(), here);
        if (hot != null) {
            plate(g, mc.font, hot, partial);
            marker(g, mc.font, hot, mc.player.position(), here == hot);
        }
        if (named != null) {
            if (now - since < SHOWN) {
                banner(g, mc.font, named, now - since, hot == named);
            } else {
                named = null;
            }
        }
        RenderSystem.disableBlend();
    }

    /** The one to talk about: the attack first, otherwise the captured quarter you are in. */
    @Nullable
    private static District hottest(Vec3 at, @Nullable District here) {
        for (District one : Districts.all()) {
            if ((one.state().isFight() || one.state() == State.ALERT) && Vec3.atCenterOf(one.heart).subtract(at).horizontalDistance() < REACH) {
                return one;
            }
        }
        return here != null && here.state().isTaken() ? here : null;
    }

    // ------------------------------------------------------------------ the name, on entering

    private static void banner(GuiGraphics g, Font font, District one, long age, boolean told) {
        final float alpha = Math.min(Mth.clamp(age / (float) IN, 0, 1), Mth.clamp((SHOWN - age) / (float) OUT, 0, 1));
        final int a = (int) (alpha * 255);
        if (a < 8) {
            return;
        }
        final int y = Math.max(g.guiHeight() / 5, 74), x = g.guiWidth() / 2;
        final float open = 1 - (float) Math.pow(1 - Mth.clamp(age / 600f, 0, 1), 3);
        final int color = one.stateColor();
        final Component name = title(one.name());
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(2, 2, 1);
        text(g, font, name, -font.width(name) / 2, 0, a, PALE);
        g.pose().popPose();
        final int half = (int) (Math.max(font.width(name), 60) * open);
        // coloured line, solid in the middle and faded at the ends
        for (int i = 0; i < half; i += 2) {
            final int fade = (int) (a * (1 - i / (float) half));
            g.fill(x + i, y + 20, x + i + 2, y + 22, fade << 24 | color);
            g.fill(x - i - 2, y + 20, x - i, y + 22, fade << 24 | color);
        }
        // the quarter's emblem, above its name
        g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha);
        g.blit(one.emblem(), x - 12, y - 28, 24, 24, 0, 0, 16, 16, 16, 16);
        g.setColor(1, 1, 1, 1);
        diamond(g, x, y + 21, 3, a, color);
        if (!told) {
            final Component line = title(Component.translatable("quarter.therift." + one.id + ".about"));
            text(g, font, line, x - font.width(line) / 2, y + 32, a, mix(color, 0xFFFFFF, 0.45f));
        }
    }

    // ------------------------------------------------------------------ what is happening to it

    private static void plate(GuiGraphics g, Font font, District one, float partial) {
        final State state = one.state();
        final int color = one.stateColor(), x = g.guiWidth() / 2, y = 14;
        final Component head = title(Component.empty().append(one.name()).append(" : ").append(Component.translatable("district.therift." + state.name().toLowerCase(java.util.Locale.ROOT))));
        final int w = Math.max(font.width(head), BAR) + 24;
        g.fill(x - w / 2, y - 7, x + w / 2, y + 25, 0xB0000000 | BACK);
        g.fill(x - w / 2, y - 8, x + w / 2, y - 7, 0xFF000000 | color);
        g.fill(x - w / 2, y + 25, x + w / 2, y + 26, 0xFF000000 | mix(color, 0, 0.5f));
        text(g, font, head, x - font.width(head) / 2, y + 1, 255, PALE);
        final int by = y + 16;
        if (state == State.ATTACKED) {
            // the waves: one diamond each
            for (int i = 0; i < 3; i++) {
                diamond(g, x - 14 + i * 14, by + 1, 4, 255, i < one.status().amount() ? color : 0x4A4358);
            }
            return;
        }
        final float full = state.isTaken() ? one.status().amount() : one.progress(partial);
        final float blink = state == State.CAPTURING && full > 0.66f ? 0.5f + 0.5f * Mth.sin(Util.getMillis() / 90f) : 0;
        g.fill(x - BAR / 2 - 1, by - 1, x + BAR / 2 + 1, by + 5, 0xFF000000 | EDGE);
        g.fill(x - BAR / 2, by, x + BAR / 2, by + 4, 0xFF352C45);
        final int filled = Math.round(BAR * full), tint = state == State.TAKEN ? 0x8A8496 : mix(color, 0xFFFFFF, blink * 0.7f);
        g.fill(x - BAR / 2, by, x - BAR / 2 + filled, by + 4, 0xFF000000 | tint);
        g.fill(x - BAR / 2, by, x - BAR / 2 + filled, by + 1, 0xFF000000 | mix(tint, 0xFFFFFF, 0.45f));
    }

    // ------------------------------------------------------------------ where to go

    private static void marker(GuiGraphics g, Font font, District one, Vec3 at, boolean inside) {
        final BlockPos goal = one.status().focus();
        final double far = Vec3.atCenterOf(goal).distanceTo(at);
        if (far < (inside ? 9 : 4)) {
            return;
        }
        final int color = one.stateColor(), w = g.guiWidth(), h = g.guiHeight();
        final Vector4f p = new Vector4f((float) (goal.getX() + 0.5 - eye.x), (float) (goal.getY() + 3.2 - eye.y), (float) (goal.getZ() + 0.5 - eye.z), 1).mul(VIEW);
        double x = p.x / Math.abs(p.w), y = -p.y / Math.abs(p.w);
        final boolean behind = p.w <= 0;
        final double edgeX = 1 - 44.0 / w, edgeY = 0.62;
        boolean out = behind || Math.abs(x) > edgeX || Math.abs(y) > edgeY;
        if (behind) {
            // behind you: straight to the nearest edge
            y = edgeY * 0.6;
            x = Math.abs(x) < 0.05 ? edgeX : Math.signum(x) * edgeX;
        }
        x = Mth.clamp(x, -edgeX, edgeX);
        y = Mth.clamp(y, -edgeY, edgeY);
        final int sx = (int) ((x + 1) / 2 * w), sy = (int) ((y + 1) / 2 * h);
        final float beat = one.state().isFight() ? 0.5f + 0.5f * Mth.sin(Util.getMillis() / 160f) : 0;
        diamond(g, sx, sy, 10, 255, EDGE);
        diamond(g, sx, sy, 8, 255, mix(mix(color, 0, 0.45f), 0xFFFFFF, beat * 0.4f));
        g.blit(one.emblem(), sx - 5, sy - 5, 11, 11, 0, 0, 16, 16, 16, 16);
        if (out) {
            final int way = x < 0 ? -1 : 1;
            for (int i = 0; i < 6; i++) {
                g.fill(sx + way * (13 + i) + (way < 0 ? 0 : -1), sy - (5 - i), sx + way * (13 + i) + (way < 0 ? 1 : 0), sy + (6 - i), 0xFF000000 | color);
            }
        }
        final Component text = title(Component.translatable("district.therift.distance", (int) Math.round(far)));
        final int tx = Mth.clamp(sx - font.width(text) / 2, 4, w - font.width(text) - 4);
        text(g, font, text, tx, sy + 17, 255, PALE);
    }

    // ------------------------------------------------------------------ drawing

    static Component title(Component text) {
        return text.copy().withStyle(style -> style.withFont(TITLE));
    }

    static void text(GuiGraphics g, Font font, Component text, int x, int y, int alpha, int color) {
        for (int[] side : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            g.drawString(font, text, x + side[0], y + side[1], alpha << 24 | EDGE, false);
        }
        g.drawString(font, text, x, y, alpha << 24 | color, false);
    }

    private static void diamond(GuiGraphics g, int x, int y, int size, int alpha, int color) {
        for (int d = -size; d <= size; d++) {
            final int half = size - Math.abs(d);
            g.fill(x - half, y + d, x + half + 1, y + d + 1, alpha << 24 | (d < 0 ? mix(color, 0xFFFFFF, 0.25f) : color));
        }
    }

    static int mix(int a, int b, float part) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) Mth.lerp(part, a >> shift & 255, b >> shift & 255) << shift;
        }
        return out;
    }
}
