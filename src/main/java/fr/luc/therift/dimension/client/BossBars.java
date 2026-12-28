package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.luc.therift.TheRift;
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
 * Barres de vie des boss de The Rift (demande de Luc, 26 decembre 2026) a la place de celle de Minecraft. Une barre est reconnue a la
 * cle de son nom ({@code entity.therift.<id>}) : il suffit de poser {@code textures/gui/boss_bar/<id>_frame|_fill|_sealed.png}
 * pour habiller un nouveau boss. Barre blanche cote serveur : le boss est intouchable. Un temps qui passe (enigme,
 * fermeture de l'arene) n'est qu'un fil fin, pour ne pas ressembler a une vie (demande de Luc, le meme jour).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class BossBars {
    private static final int WIDTH = 224, HEIGHT = 40, FILL_X = 18, FILL_Y = 20, FILL_W = 188, FILL_H = 8;
    /** Temps des enigmes, et fermeture de l'arene. */
    private static final String TRIAL = "message.therift.trial_clock", FLOOD = "message.therift.flood_clock";
    private static final java.util.Set<String> CLOCKS = java.util.Set.of(TRIAL, FLOOD, "message.therift.arena_closing", "message.therift.arena_locked");
    /** Demi-longueur du fil du temps. */
    private static final int THREAD = 45;
    private static final ResourceLocation TITLE = TheRift.id("title");
    /** Seuils ou le combat change, en part de vie. */
    private static final Map<String, float[]> MARKS = Map.of("sylvan_guardian", new float[]{0.75f, 0.5f}, "sylvan_guardian_reactivated", new float[]{0.6f, 0.26f},
            "reef_hermit", new float[]{0.65f, 0.35f}, "deep_hermit", new float[]{0.7f, 0.35f});
    /** Vie que montre encore la trainee claire, et heure du dernier dessin. */
    private static final Map<UUID, float[]> TRAIL = new HashMap<>();
    private static long drawn;
    /** Pour l'image en cours : bas de la derniere barre, et fil d'une enigme deja dessine. */
    private static int bottom = 12;
    private static boolean timed;

    private BossBars() {
    }

    @SubscribeEvent
    public static void layers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, TheRift.id("trial_clock"), (graphics, delta) -> spare(graphics));
    }

    /**
     * Minecraft arrete les barres au tiers de l'ecran et ne les donne pas a tout le monde : si le temps d'une enigme n'a pas ete dessine
     * avec elles, il l'est ici, d'apres le cadran du mur (demande de Luc, 28 decembre 2026 : il a manque une fois).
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
        // la vie perdue reste claire un instant, puis fond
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

    /** Temps qui passe : le fil seul pour une enigme (le cadran au mur dit le reste), avec sa phrase pour la porte de l'arene. */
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

    /** Fil de deux pixels qui se retire vers son milieu ; il bat en rouge a la fin. */
    private static void thread(GuiGraphics g, int cx, int y, float left, boolean hurry, long now) {
        final int half = Math.round(left * THREAD);
        final int beat = (int) (40 * Math.sin(now / 90.0));
        final int color = hurry ? 0xFF000000 | 215 + beat << 16 | 70 + beat << 8 | 70 + beat : 0xFFC9BFD6;
        g.fill(cx - THREAD - 1, y - 1, cx + THREAD + 1, y + 3, 0x70100B16);
        g.fill(cx - half, y, cx + half, y + 2, color);
        for (int dy = -2; dy < 4; dy++) {
            // petit losange au milieu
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
