package fr.luc.therift.dimension.client.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.client.TalkOverlay;
import fr.luc.therift.dimension.client.TownTableRenderer;
import fr.luc.therift.dimension.content.RiftPulse;
import fr.luc.therift.dimension.network.TownActionPayload;
import fr.luc.therift.dimension.network.TownPayload;
import fr.luc.therift.dimension.network.TownPayload.Person;
import fr.luc.therift.dimension.network.TownPayload.Site;
import fr.luc.therift.dimension.town.Activity;
import fr.luc.therift.dimension.town.Job;
import fr.luc.therift.dimension.town.Resource;
import fr.luc.therift.dimension.town.Town;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Gestion de la ville, ouverte par la table du dirigeable : la ville vue de haut et ses chantiers, les habitants et leur journee, le journal. Maquettes
 * validees par Luc le 30 decembre 2026. Tout est place dans le cadre de {@link FrameScreen} ; les images viennent de {@code blockbench/town/images.py}.
 */
public final class TownScreen extends FrameScreen {
    private static final int GREEN = 0x78E0A2, RED = 0xFF7A78, WHITE = 0xFFFFFF, DIM = 0x8474AC, DEEP = 0x2A184C, LILAC = 0xC79CFF;
    private static final String KEY = "town.therift.";
    private static final List<String> TABS = List.of("town", "store", "people", "journal");
    /** Ordre de reouverture (plan valide par Luc), et embleme de chacun. */
    private static final String[][] QUARTERS = {{"lumber", "timber"}, {"inn", "meal"}, {"warehouse", "store"}, {"gardens", "growth"}, {"port", "salvage"}, {"quarry", "ore"}, {"artisans", "repair"},
            {"watch", "lookout"}, {"market", "trade"}, {"chapel", "healing"}, {"observatory", "forecast"}};
    private static final String[] ICONS = {"block/rift_log", "block/riftstone", "item/shard_wheat", "item/rift_alloy_ingot", "block/airship_canvas_0"};
    private static final int CARD = 1330, ROW = 92, SHOWN = 6, LINES = 13;

    private static String tab = "town", chosen = "lumber";

    private final JourneyArt art = new JourneyArt();
    private final List<Hit> hits = new ArrayList<>();
    /** Etiquettes de la carte : gauche, haut, droite, bas. */
    private final List<float[]> plates = new ArrayList<>();
    private TownPayload town;
    @Nullable
    private JsonObject view;
    @Nullable
    private Component hint;
    private int first;
    private long last;
    private float ox, oy;

    private TownScreen(TownPayload town) {
        super(Component.translatable("block.therift.town_desk"));
        this.town = town;
        try (Reader in = Minecraft.getInstance().getResourceManager().openAsReader(TheRift.id("town_view.json"))) {
            view = JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            TheRift.LOGGER.error("Vue de la ville illisible", e);
        }
        // d'abord ce qui demande un choix : le quartier en travaux, sinon le premier qui peut avancer
        town.sites().stream().filter(s -> s.progress() >= 0).findFirst().or(() -> town.sites().stream().filter(s -> s.why().isEmpty() || s.why().equals("missing")).findFirst())
                .ifPresent(s -> chosen = s.id());
        // la grande table du conseil : le quartier qu'on y visait
        final String aimed = TownTableRenderer.aimed();
        chosen = aimed == null ? chosen : aimed;
    }

    public static void receive(TownPayload payload) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TownScreen screen) {
            screen.town = payload;
            tab = payload.open() && payload.taking() ? "store" : tab;
        } else if (payload.open()) {
            tab = payload.unread() > 1 && TownTableRenderer.aimed() == null ? "journal" : "town";
            mc.setScreen(new TownScreen(payload));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        } else {
            // une reponse arrivee apres la fermeture
            PacketDistributor.sendToServer(new TownActionPayload("close", "", ""));
        }
    }

    private void send(String what, String who, String value) {
        click();
        PacketDistributor.sendToServer(new TownActionPayload(what, who, value));
    }

    private void go(String to) {
        if (tab.equals("journal") && !to.equals("journal") && town.unread() > 0) {
            PacketDistributor.sendToServer(new TownActionPayload("read", "", ""));
        }
        tab = to;
        first = 0;
        click();
    }

    @Override
    public void removed() {
        if (minecraft.getConnection() != null) {
            if (tab.equals("journal")) {
                PacketDistributor.sendToServer(new TownActionPayload("read", "", ""));
            }
            PacketDistributor.sendToServer(new TownActionPayload("close", "", ""));
        }
        art.close();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
        } else if (key == GLFW.GLFW_KEY_TAB) {
            go(TABS.get(Math.floorMod(TABS.indexOf(tab) + (hasShiftDown() ? -1 : 1), TABS.size())));
        } else if ((key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) && tab.equals("town")) {
            int at = 0;
            while (at < QUARTERS.length - 1 && !QUARTERS[at][0].equals(chosen)) {
                at++;
            }
            choose(QUARTERS[Math.floorMod(at + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1), QUARTERS.length)][0]);
        } else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            first += key == GLFW.GLFW_KEY_UP ? -1 : 1;
        } else {
            return false;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                if (hits.get(i).at(mouseX(), mouseY())) {
                    hits.get(i).action().run();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        first -= (int) Math.signum(vertical);
        return true;
    }

    private void choose(String id) {
        chosen = id;
        click();
    }

    // ------------------------------------------------------------------ outils, en pixels du cadre

    private static Component tr(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    private float x(float x) {
        return ox + x * s;
    }

    private float y(float y) {
        return oy + y * s;
    }

    /** Texte sans jamais depasser {@code most} : {@code y} est le haut des lettres. */
    private float say(Component text, float x, float y, float size, int color, float align, float most) {
        return say(text.getVisualOrderText(), x, y, size, color, align, most);
    }

    private float say(FormattedCharSequence text, float x, float y, float size, int color, float align, float most) {
        final float wide = Math.max(1, font.width(text)), k = Math.min(px(size), most * s / wide);
        g.pose().pushPose();
        g.pose().translate(Math.round(x(x) - (wide - 1) * k * align), Math.round(y(y)), 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, text, 1, 1, 0xFF000000 | DARK, false);
        g.drawString(font, text, 0, 0, 0xFF000000 | color, false);
        g.pose().popPose();
        g.flush();
        state();
        return wide * k / s;
    }

    private void head(Component text, float x, float y, int color, float align, float most) {
        say(title(text), x, y + 8, 2, color, align, most);
    }

    private void frame(float x, float y, float w, float h, int corner) {
        panel(x(x), y(y), w * s, h * s, 0.94f, corner);
    }

    private void fill(float x, float y, float w, float h, int rgb, int alpha) {
        final BufferBuilder buffer = colors();
        box(buffer, Math.round(x(x)), Math.round(y(y)), Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s)), rgb, alpha);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private void edge(float x, float y, float w, float h, float thick, int rgb) {
        fill(x, y, w, thick, rgb, 255);
        fill(x, y + h - thick, w, thick, rgb, 255);
        fill(x, y, thick, h, rgb, 255);
        fill(x + w - thick, y, thick, h, rgb, 255);
    }

    private void bar(float x, float y, float w, float h, float part, int rgb) {
        fill(x, y, w, h, 0x6E4EA0, 255);
        fill(x + 2, y + 2, w - 4, h - 4, 0x0E061E, 255);
        final float full = (w - 6) * Mth.clamp(part, 0, 1);
        if (full > 0) {
            fill(x + 3, y + 3, full, h - 6, rgb, 255);
            fill(x + 3, y + 3, full, Math.max(2, (h - 6) / 4), mix(rgb, WHITE, 0.45f), 255);
        }
    }

    /** Texture du jeu, pixels nets. */
    private void icon(ResourceLocation id, float x, float y, float size, float light) {
        RenderSystem.setShaderTexture(0, id);
        JourneyArt.quad(m, Math.round(x(x)), Math.round(y(y)), Math.round(size * s), Math.round(size * s), 0, 0, 1, 1, 0, light, light, light, 1);
    }

    private void emblem(String[] quarter, float x, float y, float size, boolean open) {
        icon(TheRift.id("textures/gui/quarter/" + quarter[1] + ".png"), x, y, size, open ? 1 : 0.5f);
    }

    private void face(String who, float x, float y, float size, int rgb) {
        icon(TalkOverlay.portrait(who), x, y, size, 1);
        edge(x - 3, y - 3, size + 6, size + 6, 3, rgb);
    }

    private boolean hit(float x, float y, float w, float h, Runnable action) {
        final Hit hit = new Hit(x(x), y(y), w * s, h * s, action);
        hits.add(hit);
        return hit.at(mouseX(), mouseY());
    }

    private boolean over(float x, float y, float w, float h) {
        return new Hit(x(x), y(y), w * s, h * s, null).at(mouseX(), mouseY());
    }

    private void button(Component label, float x, float y, float w, float h, Runnable action) {
        final boolean on = hit(x, y, w, h, action);
        frame(x, y, w, h, GOLD);
        fill(x + 5, y + 5, w - 10, h - 10, on ? 0x7A46C4 : 0x5A2F9C, 255);
        fill(x + 5, y + 5, w - 10, 4, on ? 0xA070E8 : 0x7C4CC4, 255);
        head(label, x + w / 2, y + h / 2 - 15, WHITE, 0.5f, w - 30);
    }

    private int lines(Component text, float x, float y, float size, int color, float most, int at) {
        for (FormattedCharSequence line : font.split((FormattedText) text, (int) (most * s / px(size)))) {
            say(line, x, y + at * size * 10, size, color, 0, most);
            at++;
        }
        return at;
    }

    @Nullable
    private Site site(String id) {
        return town.sites().stream().filter(s -> s.id().equals(id)).findFirst().orElse(null);
    }

    private static int minutes(int seconds) {
        return Math.max(1, Mth.ceil(seconds / 60f));
    }

    // ------------------------------------------------------------------ dessin

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        if (minecraft.player == null) {
            return;
        }
        g = graphics;
        measure();
        ox = (ww - W * s) / 2;
        oy = (wh - H * s) / 2;
        final long now = Util.getMillis();
        time += last == 0 ? 0 : Math.min(100, now - last) / 1000.0;
        last = now;
        hits.clear();
        hint = null;
        begin();
        sky(0, 0);
        switch (tab) {
            case "store" -> store();
            case "people" -> people();
            case "journal" -> journal();
            default -> {
                map();
                card();
                strip();
            }
        }
        tabs();
        stores();
        mood();
        if (hint != null) {
            final float k = px(3) / s, w = font.width(hint) * k + 36, hx = (float) Mth.clamp((mouseX() - ox) / s + 24, 10, W - w - 10), hy = (float) Mth.clamp((mouseY() - oy) / s + 24, 10, H - 60);
            frame(hx, hy, w, 48, GOLD);
            say(hint, hx + 18, hy + 13, 3, PALE, 0, w);
        }
        end();
    }

    private void tabs() {
        float x = 40;
        for (String one : TABS) {
            final Component label = title(tr("screen.tab_" + one));
            final boolean on = one.equals(tab);
            final float w = font.width(label) * px(2) / s + 54;
            final boolean lit = hit(x, 28, w, 50, () -> go(one));
            frame(x, 28, w, 50, on ? GOLD : lit ? PALE : LILAC);
            say(label, x + w / 2, 46, 2, on ? WHITE : lit ? PALE : SOFT, 0.5f, w);
            if (on) {
                fill(x + 16, 82, w - 32, 4, GOLD, 255);
            } else if (one.equals("journal") && town.unread() > 0) {
                fill(x + w - 20, 20, 26, 26, 0xD84A78, 255);
                say(Component.literal(String.valueOf(Math.min(99, town.unread()))), x + w - 7, 26, 2, WHITE, 0.5f, 24);
            }
            x += w + 16;
        }
        if (town.operator()) {
            final Component label = tr(town.everyone() ? "screen.rights_all" : "screen.rights_some");
            final boolean lit = hit(x + 14, 36, 460, 34, () -> send("rights", "", ""));
            fill(x + 14, 40, 26, 26, DEEP, 255);
            edge(x + 14, 40, 26, 26, 2, lit ? GOLD : LILAC);
            if (town.everyone()) {
                fill(x + 20, 46, 14, 14, GOLD, 255);
            }
            say(label, x + 52, 45, 2, lit ? PALE : SOFT, 0, 420);
        }
    }

    private void stores() {
        frame(40, 104, 1252, 62, LILAC);
        for (Resource resource : Resource.values()) {
            final int i = resource.ordinal(), gain = town.perCycle()[i];
            final float x = 62 + i * 246;
            final int held = held(resource);
            final boolean lit = held > 0 ? hit(x - 12, 108, 238, 54, () -> send("store", resource.id(), "")) : over(x - 12, 108, 238, 54);
            if (lit) {
                fill(x - 12, 110, 236, 50, PURPLE, 170);
                hint = held > 0 ? tr("screen.store", held) : tr("screen.gain");
            }
            icon(TheRift.id("textures/" + ICONS[i] + ".png"), x, 116, 36, 1);
            say(tr("screen." + resource.id()), x + 48, 114, 2, SOFT, 0, 170);
            final int have = town.reserve()[i];
            final float w = say(Component.literal(String.valueOf(have)), x + 48, 134, 3, i == 2 && town.shortage() ? RED : have >= town.store() ? GOLD : WHITE, 0, 90);
            say(Component.literal((gain < 0 ? "" : "+") + gain), x + 58 + w, 140, 2, gain > 0 ? GREEN : gain < 0 ? RED : DIM, 0, 60);
            if (held > 0) {
                fill(x + 206, 118, 14, 4, GOLD, 255);
                fill(x + 211, 113, 4, 14, GOLD, 255);
            }
        }
    }

    /** Ce que le sac verserait ; la barre d'objets n'est jamais prise. */
    private int held(Resource resource) {
        final Inventory bag = minecraft.player.getInventory();
        double sum = 0;
        for (int i = 9; i < 36; i++) {
            sum += resource.worth(bag.getItem(i)) * bag.getItem(i).getCount();
        }
        return (int) sum;
    }

    private void mood() {
        final int mood = town.morale() < 30 ? 0 : town.morale() < 50 ? 1 : town.morale() < 78 ? 2 : 3;
        say(tr("screen.morale"), 1398, 40, 3, WHITE, 0, 200);
        head(tr("screen.mood_" + mood), 1880, 38, mood < 2 ? RED : GOLD, 1, 240);
        bar(1398, 72, 482, 18, town.morale() / 100f, mood == 0 ? RED : LILAC);
        say(tr("screen.folks", town.people().size(), town.beds()), 1398, 104, 3, PALE, 0, 250);
        final boolean dark = !RiftPulse.lit(minecraft.level);
        say(tr(dark ? "screen.calm_in" : "screen.dark_in", minutes(RiftPulse.untilChange(minecraft.level) / 20)), 1880, 108, 2, SOFT, 1, 230);
    }

    // ------------------------------------------------------------------ la ville

    private void map() {
        plates.clear();
        if (view == null) {
            return;
        }
        final JsonArray size = view.getAsJsonArray("size");
        final float left = 30, top = 150, w = size.get(0).getAsFloat(), h = size.get(1).getAsFloat();
        picture("town/ruin", left, top, w, h);
        for (Site site : town.sites()) {
            final JsonElement at = view.getAsJsonObject("over").get(site.id() + "_" + site.level());
            if (at != null) {
                final JsonArray b = at.getAsJsonArray();
                picture("town/" + site.id() + "_" + site.level(), left + b.get(0).getAsFloat(), top + b.get(1).getAsFloat(), b.get(2).getAsFloat(), b.get(3).getAsFloat());
            }
        }
        final Site ship = site("airship");
        if (ship != null && view.getAsJsonObject("labels").has("airship")) {
            final JsonArray at = view.getAsJsonObject("labels").getAsJsonArray("airship");
            final Component name = title(tr("short.airship"));
            final float wide = font.width(name) * px(2) / s + 44, x = left + at.get(0).getAsFloat() - wide / 2, y = top + at.get(1).getAsFloat() - 30;
            final boolean lit = hit(x, y, wide, 58, () -> choose("airship"));
            plates.add(new float[]{x, y, x + wide, y + 58});
            frame(x, y, wide, 58, chosen.equals("airship") ? WHITE : lit ? PALE : LILAC);
            say(name, x + wide / 2, y + 16, 2, WHITE, 0.5f, wide);
            for (int i = 0; i < ship.top(); i++) {
                fill(x + wide / 2 - ship.top() * 8 + i * 16 + 2, y + 38, 11, 11, i < ship.level() ? GOLD : 0x4A3870, 255);
            }
        }
        for (String[] quarter : QUARTERS) {
            final JsonArray at = view.getAsJsonObject("labels").getAsJsonArray(quarter[0]);
            plate(quarter, left + at.get(0).getAsFloat(), top + at.get(1).getAsFloat());
        }
        crowd(left, top, w, h);
    }

    /** Chaque habitant la ou il est en ce moment, sans cacher les noms ni les autres. */
    private void crowd(float left, float top, float w, float h) {
        final JsonArray at = view.getAsJsonArray("world");
        final List<float[]> taken = new ArrayList<>(plates);
        for (Person person : town.people()) {
            final BlockPos p = person.at();
            final double[] v = {p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 1};
            float x = left, y = top;
            for (int i = 0; i < 4; i++) {
                x += (float) (at.get(i).getAsDouble() * v[i]);
                y += (float) (at.get(i + 4).getAsDouble() * v[i]);
            }
            x = Mth.clamp(x, left + 26, left + w - 26);
            y = Mth.clamp(y, top + 26, top + h - 26);
            // la place libre la plus proche, en tournant autour de la vraie
            final float cx = x, cy = y;
            for (int turn = 0; turn < 240; turn++) {
                final double angle = turn * 2.4, far = 5 * Math.sqrt(turn);
                x = Mth.clamp(cx + (float) (Math.cos(angle) * far), left + 26, left + w - 26);
                y = Mth.clamp(cy + (float) (Math.sin(angle) * far), top + 26, top + h - 26);
                final float fx = x, fy = y;
                if (taken.stream().noneMatch(o -> fx + 24 > o[0] && fx - 24 < o[2] && fy + 24 > o[1] && fy - 24 < o[3])) {
                    break;
                }
            }
            taken.add(new float[]{x - 24, y - 24, x + 24, y + 24});
            face(person.id(), x - 20, y - 20, 40, person.healed() > 0 ? RED : GOLD);
            if (over(x - 23, y - 23, 46, 46)) {
                hint = Component.translatable("resident.therift." + person.id()).append(" : ").append(tr("activity." + person.activity()));
            }
        }
    }

    private void picture(String name, float x, float y, float w, float h) {
        art.image(m, name, false, x(x + w / 2), y(y + h / 2), w * s, 0, 1);
    }

    private void plate(String[] quarter, float cx, float cy) {
        final Site site = site(quarter[0]);
        final boolean on = quarter[0].equals(chosen);
        final Component name = site == null ? tr("short." + quarter[0]) : title(tr("short." + quarter[0]));
        final float w = font.width(name) * px(2) / s + (site == null ? 60 : 76), h = site == null ? 40 : 64, x = Mth.clamp(cx - w / 2, 40, 1285 - w), y = cy - h / 2;
        final boolean lit = hit(x, y, w, h, () -> choose(quarter[0]));
        plates.add(new float[]{x, y, x + w, y + h});
        final boolean alarm = site != null && site.danger() > 0 && (site.danger() == 2 || time % 1 < 0.5);
        frame(x, y, w, h, alarm ? RED : on ? WHITE : site == null ? DIM : GOLD);
        if (on || lit) {
            fill(x + 6, y + 6, w - 12, h - 12, 0x6A3CB0, on ? 150 : 80);
        }
        if (site == null) {
            emblem(quarter, x + 10, y + 6, 28, false);
            say(name, x + 46, y + 13, 2, on ? PALE : 0xAC98D4, 0, w);
            return;
        }
        emblem(quarter, x + 12, y + 12, 40, true);
        say(name, x + 60, y + 19, 2, alarm ? RED : GOLD, 0, w);
        if (site.progress() >= 0) {
            bar(x + 60, y + 42, w - 76, 12, site.progress() / 1000f, GREEN);
        } else {
            for (int i = 0; i < 4; i++) {
                fill(x + 60 + i * 16, y + 43, 11, 11, i < site.level() ? GOLD : i < site.top() ? 0x9A74D8 : 0x4A3870, 255);
                if (i >= site.level()) {
                    fill(x + 62 + i * 16, y + 45, 7, 7, 0x180A2C, 255);
                }
            }
        }
    }

    private void card() {
        frame(CARD, 150, 550, 708, GOLD);
        final Site site = site(chosen);
        head(Component.translatable("quarter.therift." + chosen), CARD + 28, 172, GOLD, 0, 300);
        if (site == null) {
            say(tr("screen.later"), 1852, 180, 3, SOFT, 1, 200);
            lines(tr("screen.closed"), CARD + 28, 240, 3, PALE, 494, 0);
            for (String[] one : QUARTERS) {
                if (one[0].equals(chosen)) {
                    emblem(one, CARD + 195, 440, 160, false);
                }
            }
            return;
        }
        final boolean ship = site.id().equals("airship");
        final int next = Math.min(site.level() + 1, site.top());
        final boolean top = site.level() >= site.top();
        say(top ? tr("screen.level", site.level()) : site.level() == 0 ? tr("screen.ruin") : tr("screen.to", site.level(), next), 1852, 180, 3, WHITE, 1, 200);
        if (top) {
            close(site, site.level(), CARD + 28, 494, GOLD);
        } else {
            close(site, site.level(), CARD + 28, 240, LILAC);
            close(site, next, CARD + 282, 240, GOLD);
        }
        final int used = lines(tr("effect." + site.id() + "_" + (ship && !top ? Math.max(1, site.level()) : next)), CARD + 28, top ? 545 : 384, 3, WHITE, 494, 0);
        if (site.danger() > 0) {
            say(tr(site.danger() == 2 ? "screen.taken" : "screen.attacked"), CARD + 28, 800, 3, RED, 0, 494);
            return;
        }
        if (ship) {
            if (!top) {
                fill(CARD + 28, 552, 494, 3, 0x4A3870, 255);
                say(tr("screen.level", next), CARD + 28, 574, 3, GOLD, 0, 494);
                lines(tr("effect.airship_" + next), CARD + 28, 608, 3, WHITE, 494, 0);
                lines(tr("why." + site.why()), CARD + 28, 738, 3, SOFT, 494, 0);
            }
            return;
        }
        if (top) {
            lines(tr("why.top"), CARD + 28, 560 + used * 30, 3, SOFT, 494, 0);
            return;
        }
        if (site.progress() >= 0) {
            yard(site);
            return;
        }
        say(tr("screen.materials"), CARD + 28, 484, 2, SOFT, 0, 300);
        int row = 0;
        for (Resource resource : Resource.values()) {
            final int cost = site.cost()[resource.ordinal()], have = town.reserve()[resource.ordinal()];
            if (cost > 0) {
                final float y = 510 + row++ * 46;
                final int color = have >= cost ? GREEN : GOLD;
                icon(TheRift.id("textures/" + ICONS[resource.ordinal()] + ".png"), CARD + 28, y, 32, 1);
                say(tr("screen." + resource.id()), CARD + 72, y + 5, 3, WHITE, 0, 112);
                bar(CARD + 190, y + 5, 190, 22, have / (float) cost, color);
                say(Component.literal(Math.min(have, 999) + " / " + cost), 1852, y + 5, 3, have >= cost ? GREEN : WHITE, 1, 128);
            }
        }
        if (row == 0) {
            say(tr("screen.free"), CARD + 28, 512, 3, PALE, 0, 494);
        }
        if (site.why().isEmpty() && town.manages()) {
            button(tr("screen.start"), CARD + 28, 770, 494, 62, () -> {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_USE, 1.2f, 0.4f));
                send("start", site.id(), "");
            });
        } else {
            lines(site.why().isEmpty() ? tr("screen.no_rights") : tr("why." + site.why()), CARD + 28, 762, 3, site.why().equals("missing") ? GOLD : SOFT, 494, 0);
        }
    }

    private void close(Site site, int level, float x, float w, int rgb) {
        final float h = w * 0.625f;
        fill(x, 216, w, h, 0x2E1854, 255);
        picture("town/" + site.id() + "_" + level + "_close", x, 216, w, h);
        edge(x, 216, w, h, 3, rgb);
        if (level == site.level() && site.full() > 0) {
            // recoltes que personne n'a encore rapportees
            final boolean full = site.waiting() >= site.full();
            final Component text = tr("screen.waiting", site.waiting(), site.full());
            fill(x + 3, 219, Math.min(w - 6, font.width(text) * px(2) / s + 20), 26, 0x180A2C, 210);
            say(text, x + 12, 225, 2, full ? GOLD : site.waiting() > 0 ? WHITE : SOFT, 0, w - 24);
            if (full && over(x, 216, w, h)) {
                hint = tr("screen.waiting_full");
            }
        }
        say(level == 0 ? tr("screen.today") : tr("screen.level", level), x + 10, 216 + h - 26, 2, rgb == GOLD ? GOLD : WHITE, 0, w - 20);
    }

    private void yard(Site site) {
        say(tr("screen.yard", site.progress() / 10), CARD + 28, 492, 3, WHITE, 0, 400);
        bar(CARD + 28, 526, 494, 26, site.progress() / 1000f, GREEN);
        final List<Person> crew = town.people().stream().filter(p -> p.job().equals("build")).toList();
        for (int i = 0; i < Math.min(4, crew.size()); i++) {
            face(crew.get(i).id(), CARD + 31 + i * 90, 584, 72, crew.get(i).activity().equals("work") ? GOLD : DIM);
        }
        if (crew.isEmpty()) {
            lines(tr("screen.no_builder"), CARD + 28, 584, 3, GOLD, 330, 0);
        }
        say(tr("screen.done_in"), 1852, 590, 2, SOFT, 1, 130);
        say(tr("screen.minutes", minutes(site.left())), 1852, 614, 3, GOLD, 1, 130);
        if (!site.stuck().isEmpty()) {
            lines(tr("screen.stuck", site.stuck()), CARD + 28, 700, 3, RED, 494, 0);
        }
        button(tr("screen.tab_people"), CARD + 28, 770, 494, 62, () -> go("people"));
    }

    private void strip() {
        frame(40, 880, 1840, 172, LILAC);
        head(tr("screen.strip"), 64, 894, WHITE, 0, 500);
        for (int i = 0; i < QUARTERS.length; i++) {
            final String[] quarter = QUARTERS[i];
            final Site site = site(quarter[0]);
            final float x = 84 + i * 168;
            final boolean open = site != null && site.level() > 0;
            if (i < QUARTERS.length - 1) {
                for (int j = 0; j < 5; j++) {
                    fill(x + 69 + j * 20, 962, 9, 9, open ? GOLD : 0x5A4688, 255);
                }
            }
            final boolean lit = hit(x - 30, 930, 116, 112, () -> choose(quarter[0]));
            fill(x, 936, 58, 60, site == null ? 0x180E2E : 0x281650, 255);
            edge(x, 936, 58, 60, 4, quarter[0].equals(chosen) ? WHITE : open ? GOLD : site != null || lit ? LILAC : 0x604E8E);
            emblem(quarter, x + 9, 946, 40, site != null);
            say(tr("gives." + quarter[0]), x + 29, 1010, 2, open ? GOLD : site != null ? WHITE : DIM, 0.5f, 158);
        }
    }

    // ------------------------------------------------------------------ la reserve

    /** Tout ce que la ville garde : on y depose de partout, on n'y reprend qu'a l'entrepot. */
    private void store() {
        frame(40, 190, 1840, 862, LILAC);
        head(tr("screen.stock"), 68, 206, GOLD, 0, 700);
        say(tr("screen.room", town.store()), 1852, 214, 3, SOFT, 1, 900);
        final boolean may = town.taking() && town.manages();
        for (Resource resource : Resource.values()) {
            final int i = resource.ordinal(), have = town.reserve()[i], gain = town.perCycle()[i], held = held(resource);
            final float y = 272 + i * 136;
            fill(64, y, 1792, 120, 0x1C0F38, 255);
            icon(TheRift.id("textures/" + ICONS[i] + ".png"), 84, y + 24, 72, 1);
            say(tr("screen." + resource.id()), 182, y + 22, 3, WHITE, 0, 300);
            say(Component.literal(have + " / " + town.store()), 1010, y + 22, 3, have >= town.store() ? GOLD : WHITE, 1, 300);
            bar(182, y + 56, 828, 26, have / (float) Math.max(1, town.store()), have >= town.store() ? GOLD : LILAC);
            say(tr("screen.per_cycle", (gain < 0 ? "" : "+") + gain), 182, y + 92, 2, gain > 0 ? GREEN : gain < 0 ? RED : DIM, 0, 820);
            if (held > 0) {
                button(tr("screen.put", held), 1050, y + 32, 290, 58, () -> send("store", resource.id(), ""));
            }
            if (may) {
                final net.minecraft.world.item.ItemStack good = new net.minecraft.world.item.ItemStack(fr.luc.therift.dimension.town.Town.good(resource));
                final boolean any = have >= resource.worth(good);
                say(good.getHoverName(), 1604, y + 10, 2, any ? SOFT : DIM, 0.5f, 460);
                if (any) {
                    button(tr("screen.take", 8), 1366, y + 32, 230, 58, () -> send("take", resource.id(), "8"));
                    button(tr("screen.take", 64), 1612, y + 32, 230, 58, () -> send("take", resource.id(), "64"));
                }
            }
        }
        final Site site = site("warehouse");
        final String note = may ? "screen.taking" : town.taking() ? "screen.no_rights_take" : site == null || site.level() == 0 ? "screen.no_warehouse" : "screen.take_there";
        say(tr(note), 68, 976, 3, may ? GREEN : SOFT, 0, 1780);
        say(tr("screen.good"), 68, 1010, 2, DIM, 0, 1780);
    }

    // ------------------------------------------------------------------ les habitants

    private void people() {
        final List<Person> all = town.people();
        first = Mth.clamp(first, 0, Math.max(0, all.size() - SHOWN));
        frame(40, 190, 1840, 662, LILAC);
        head(tr("screen.cycle"), 68, 204, GOLD, 0, 460);
        head(tr("screen.attack"), 1500, 204, GOLD, 0, 340);
        final float x0 = 620, wide = 850, dark = x0 + wide * (RiftPulse.PERIOD - RiftPulse.DARK) / RiftPulse.PERIOD;
        fill(dark, 244, x0 + wide - dark, 592, 0x0A041A, 255);
        say(tr("screen.calm"), (x0 + dark) / 2, 252, 2, SOFT, 0.5f, 400);
        say(tr("screen.dark"), (x0 + wide + dark) / 2, 252, 2, SOFT, 0.5f, 190);
        for (int i = first; i < Math.min(all.size(), first + SHOWN); i++) {
            person(all.get(i), 286 + (i - first) * ROW, x0, wide);
        }
        final float now = x0 + wide * Math.floorMod(RiftPulse.time(minecraft.level), RiftPulse.PERIOD) / RiftPulse.PERIOD;
        fill(now - 2, 276, 4, 560, WHITE, 255);
        if (all.size() > SHOWN) {
            final float h = 556f * SHOWN / all.size();
            fill(1864, 280, 6, 556, 0x0E061E, 255);
            fill(1864, 280 + (556 - h) * first / (all.size() - SHOWN), 6, h, LILAC, 255);
        }
        frame(40, 876, 1840, 176, LILAC);
        float x = 68;
        for (Activity one : new Activity[]{Activity.WORK, Activity.EAT, Activity.FREE, Activity.SLEEP}) {
            fill(x, 902, 22, 22, color(one), 255);
            x += 34 + say(tr("activity." + one.id()), x + 34, 902, 3, WHITE, 0, 300) + 44;
        }
        say(tr("screen.mouths"), 68, 950, 3, SOFT, 0, 1300);
        final boolean short_ = town.people().size() > town.beds();
        say(tr(town.shortage() ? "screen.shortage" : short_ ? "screen.beds_short" : "screen.fine"), 68, 998, 3, town.shortage() ? RED : short_ ? GOLD : GREEN, 0, 1300);
        if (town.manages()) {
            button(tr("screen.share"), 1460, 932, 392, 64, () -> send("share", "", ""));
        }
    }

    private static int color(Activity activity) {
        return switch (activity) {
            case WORK -> 0xECB054;
            case EAT -> 0x78D296;
            case FREE -> 0x82AAF0;
            case SLEEP -> 0x4A367C;
            default -> 0xE8606E;
        };
    }

    private void person(Person person, float y, float x0, float wide) {
        final boolean captain = person.id().equals("varga");
        face(person.id(), 72, y, 72, person.healed() > 0 ? RED : LILAC);
        say(Component.translatable("resident.therift." + person.id()), 164, y + 8, 3, WHITE, 0, 226);
        say(person.healed() > 0 ? tr("screen.wounded", minutes(person.healed())) : tr("activity." + person.activity()), 164, y + 44, 2, person.healed() > 0 ? RED : SOFT, 0, 226);
        final boolean may = town.manages() && !captain, gifted = person.gift().equals(person.job()) && !captain;
        final boolean lit = may ? hit(400, y + 12, 204, 48, () -> swap(person)) : over(400, y + 12, 204, 48);
        frame(400, y + 12, 204, 48, may ? lit ? GOLD : LILAC : 0x604E8E);
        say(tr("job." + (captain ? "captain" : person.job())), 502, y + 27, 2, gifted ? GOLD : PALE, 0.5f, 186);
        if (lit && !captain) {
            hint = gifted ? tr("screen.gift") : tr("screen.gift_for", tr("job." + person.gift()));
            if (may) {
                hint = hint.copy().append(". ").append(tr("screen.change"));
            }
        }
        // la journee, partie par partie
        int from = 0;
        Activity doing = at(person, 0);
        for (int t = 100; t <= RiftPulse.PERIOD; t += 100) {
            final Activity next = t == RiftPulse.PERIOD ? null : at(person, t);
            if (next != doing) {
                final float a = x0 + wide * from / RiftPulse.PERIOD, b = x0 + wide * t / RiftPulse.PERIOD;
                fill(a + 2, y + 14, b - a - 4, 44, color(doing), 255);
                fill(a + 2, y + 14, b - a - 4, 6, mix(color(doing), WHITE, 0.3f), 255);
                from = t;
                doing = next;
            }
        }
        final boolean fights = switch (person.job()) {
            case "lumber", "inn", "gardens", "warehouse", "build" -> true;
            default -> false;
        };
        say(tr(captain ? "screen.role_captain" : fights ? "screen.role_defend" : "screen.role_shelter"), 1500, y + 28, 2, fights ? GOLD : LILAC, 0, 350);
    }

    private static Activity at(Person person, int phase) {
        final Activity now = Activity.at(phase);
        return now == Activity.WORK && person.job().equals("none") && !person.id().equals("varga") ? Activity.FREE : now;
    }

    /** Metier suivant ou il reste une place. */
    private void swap(Person person) {
        final Job[] all = Job.values();
        int at = 0;
        while (!all[at].id().equals(person.job())) {
            at++;
        }
        for (int i = 1; i < all.length; i++) {
            final Job job = all[(at + i) % all.length];
            final Site site = job.quarter == null ? null : site(job.quarter);
            final Site ship = site("airship");
            if (job == Job.COURIER) {
                if (ship == null || town.people().stream().filter(p -> p.job().equals(job.id())).count() >= Town.couriers(ship.level())) {
                    continue;
                }
                send("job", person.id(), job.id());
                return;
            }
            if (job.quarter == null || site != null && town.people().stream().filter(p -> p.job().equals(job.id())).count() < site.jobs()) {
                send("job", person.id(), job.id());
                return;
            }
        }
    }

    // ------------------------------------------------------------------ le journal

    private void journal() {
        final List<Component> pages = town.journal();
        first = Mth.clamp(first, 0, Math.max(0, pages.size() - LINES));
        frame(40, 190, 1840, 862, LILAC);
        head(tr("screen.book"), 68, 206, GOLD, 0, 700);
        if (town.unread() > 0) {
            say(tr("screen.new_pages", town.unread()), 1852, 214, 3, SOFT, 1, 800);
        }
        if (pages.isEmpty()) {
            say(tr("screen.no_pages"), 68, 290, 3, SOFT, 0, 1700);
        }
        for (int i = first; i < Math.min(pages.size(), first + LINES); i++) {
            final float y = 268 + (i - first) * 59;
            final boolean fresh = i < town.unread();
            fill(72, y + 6, 12, 12, fresh ? GOLD : 0x6E4EA0, 255);
            if (i < Math.min(pages.size(), first + LINES) - 1) {
                fill(76, y + 22, 4, 39, 0x4A3870, 255);
            }
            say(pages.get(i), 108, y, 3, fresh ? WHITE : SOFT, 0, 1720);
        }
        if (pages.size() > LINES) {
            final float h = 760f * LINES / pages.size();
            fill(1864, 268, 6, 760, 0x0E061E, 255);
            fill(1864, 268 + (760 - h) * first / (pages.size() - LINES), 6, h, LILAC, 255);
        }
    }
}
