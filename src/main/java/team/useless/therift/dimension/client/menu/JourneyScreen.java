package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWorld;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.lwjgl.glfw.GLFW;

/**
 * Advancement screen of The Rift (asked by the team, 29 December 2026): the adventure is a map of places, each opening its page with its advancements; the other
 * two tabs have a single page. Everything is placed in a 1920 x 1080 frame scaled to the window, in real pixels: Minecraft's interface size changes nothing.
 * Content: {@link Journey}. The advancements themselves remain Minecraft's.
 */
public final class JourneyScreen extends FrameScreen implements ClientAdvancements.Listener {
    private static final float LABEL = 56;

    private enum State {DONE, NEXT, TODO, SECRET}

    /** Kept from one opening to the next: tab, and advancements whose light has already travelled the path. */
    private static String lastTab;
    private static final Set<ResourceLocation> SEEN = new HashSet<>();

    private final ClientAdvancements advancements;
    private final Screen parent;
    private final Map<ResourceLocation, AdvancementProgress> progress = new HashMap<>();
    /** Start of the lighting of each advancement, in milliseconds. */
    private final Map<ResourceLocation, Long> lighting = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    private final JourneyArt art = new JourneyArt();
    private Journey journey;
    private Journey.Tab tab;
    private Journey.Node selected, hovered, next;
    /**
     * Open place (null: the map), the one whose island is drawn large, the one under the mouse or chosen with the
     * keyboard.
     */
    private Journey.Place place, large, hoveredPlace, focus;
    /** Middle of the view, current and wanted; transition from the map (0) to the page (1); opening of the card. */
    private float camX = W / 2, toX = W / 2, enter, sheet;
    private long last;
    private boolean pressed;

    public JourneyScreen(ClientAdvancements advancements, Screen parent) {
        super(Component.translatable("gui.advancements"));
        this.advancements = advancements;
        this.parent = parent;
    }

    static void forget() {
        SEEN.clear();
        lastTab = null;
    }

    @Override
    protected void init() {
        if (journey == null) {
            try {
                journey = Journey.load();
            } catch (IOException | RuntimeException e) {
                TheRift.LOGGER.error("Carte des succes illisible", e);
                RiftMenu.journeyBroken(parent);
                return;
            }
        }
        advancements.setListener(this);
        tab = tabs().stream().filter(t -> t.id.equals(lastTab)).findFirst().orElse(tabs().getFirst());
        refresh();
    }

    // ------------------------------------------------------------------ advancements

    /** Before the first entry into The Rift, only the navigation is played: the other pages do not exist yet (asked by the team). */
    private List<Journey.Tab> tabs() {
        return RiftWorld.isRift(minecraft.player.level()) || Journey.done(progress.get(TheRift.id("adventure/root"))) ? journey.tabs
                : journey.tabs.stream().filter(t -> t.id.equals("navigation")).toList();
    }

    private boolean done(Journey.Node node) {
        return Journey.done(progress.get(node.id));
    }

    private State state(Journey.Node node) {
        return done(node) ? State.DONE : node == next ? State.NEXT : node.secret ? State.SECRET : State.TODO;
    }

    /** What is drawn: the page of the open place, otherwise the tab. */
    private Journey.Tab view() {
        return place == null ? tab : place.page();
    }

    /** Next step, and light travelling along the lines not seen yet. */
    private void refresh() {
        next = null;
        if (tab == null) {
            return;
        }
        for (Journey.Node node : tab.nodes) {
            if (node.main && !done(node)) {
                next = node;
                break;
            }
        }
        long at = Util.getMillis() + 350;
        if (place == null && tab.map()) {
            for (Journey.Place to : tab.places) {
                if (open(to) && SEEN.add(road(to))) {
                    lighting.put(road(to), at);
                    at += 300;
                }
            }
            return;
        }
        for (Journey.Trail trail : view().trails) {
            if (joined(trail) && SEEN.add(trail.to().id)) {
                lighting.put(trail.to().id, at);
                at += 110;
            }
        }
        if (next != null) {
            lighting.putIfAbsent(next.id, at);
        }
    }

    private static ResourceLocation road(Journey.Place to) {
        return TheRift.id("road/" + to.id());
    }

    /** The road to this place lights up when the steps of the previous place are done. */
    private boolean open(Journey.Place to) {
        final int at = tab.places.indexOf(to);
        return at > 0 && tab.group(tab.places.get(at - 1).id()).stream().allMatch(node -> !node.main || done(node));
    }

    /** A line only lights up from an obtained advancement: never a lit path starting from a missing one. */
    private boolean joined(Journey.Trail trail) {
        return done(trail.to()) && done(trail.from());
    }

    /** Share of the line already lit, from 0 to 1. */
    private float lit(boolean on, ResourceLocation id) {
        final Long from = lighting.get(id);
        return !on ? 0 : from == null ? 1 : Mth.clamp((Util.getMillis() - from) / 450f, 0, 1);
    }

    @Override
    public void onUpdateAdvancementProgress(AdvancementNode node, AdvancementProgress value) {
        progress.put(node.holder().id(), value);
        if (last != 0) {
            refresh();
        }
    }

    @Override
    public void onSelectedTabChanged(AdvancementHolder holder) {
    }

    @Override
    public void onAddAdvancementRoot(AdvancementNode node) {
    }

    @Override
    public void onRemoveAdvancementRoot(AdvancementNode node) {
        progress.remove(node.holder().id());
    }

    @Override
    public void onAddAdvancementTask(AdvancementNode node) {
    }

    @Override
    public void onRemoveAdvancementTask(AdvancementNode node) {
        progress.remove(node.holder().id());
    }

    @Override
    public void onAdvancementsCleared() {
        progress.clear();
    }

    // ------------------------------------------------------------------ view

    private float sx(float x) {
        return ww / 2f + (x - camX) * s;
    }

    private float sy(float y) {
        return wh / 2f + (y - H / 2) * s;
    }

    private void select(Journey.Node node) {
        selected = node;
        // an advancement the card would hide shifts to the left
        toX = W / 2 + (node == null ? 0 : Math.max(0, node.x - 1100));
        if (node != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f + 0.05f * (node.rank % 5), 0.6f));
            minecraft.getNarrator().sayNow(name(node).copy().append(". ").append(text(node)));
        }
    }

    /** Opens the page of a place, or returns to the map (null). */
    private void enter(Journey.Place to) {
        select(null);
        focus = to == null ? place : null;
        place = to;
        if (to != null) {
            large = to;
            minecraft.getNarrator().sayNow(Component.translatable("journey.therift.place." + to.id()));
        }
        hovered = null;
        refresh();
        click();
    }

    private void open(int index) {
        final Journey.Tab to = tabs().get(index);
        if (tab == to && place != null) {
            enter(null);
            return;
        }
        if (tab != to) {
            tab = to;
            lastTab = tab.id;
            place = focus = null;
            select(null);
            camX = toX;
            sheet = enter = 0;
            refresh();
        }
        click();
    }

    private void step(int way) {
        if (view().map()) {
            final Journey.Place from = focus != null ? focus : next == null ? null : placeOf(next);
            final int at = from == null ? 0 : tab.places.indexOf(from) - (focus == null ? way : 0);
            focus = tab.places.get(Math.floorMod(at + way, tab.places.size()));
            minecraft.getNarrator().sayNow(Component.translatable("journey.therift.place." + focus.id()));
            return;
        }
        final List<Journey.Node> nodes = view().nodes;
        final int at = selected != null ? nodes.indexOf(selected) : nodes.contains(next) ? nodes.indexOf(next) - way : way > 0 ? -1 : 0;
        select(nodes.get(Math.floorMod(at + way, nodes.size())));
    }

    private Journey.Place placeOf(Journey.Node node) {
        return tab.places.stream().filter(p -> p.id().equals(node.group)).findFirst().orElse(null);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyAdvancements.matches(key, scan)) {
            onClose();
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> {
                if (selected != null) {
                    select(null);
                } else if (place != null) {
                    enter(null);
                } else {
                    onClose();
                }
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                if (view().map() && focus != null) {
                    enter(focus);
                }
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_DOWN -> step(1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_UP -> step(-1);
            case GLFW.GLFW_KEY_TAB -> open(Math.floorMod(tabs().indexOf(tab) + (hasShiftDown() ? -1 : 1), tabs().size()));
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        pressed = false;
        focus = null;
        if (button != 0) {
            return false;
        }
        final double mx = mouseX(), my = mouseY();
        for (Hit hit : List.copyOf(hits)) {
            if (hit.at(mx, my)) {
                hit.action().run();
                return true;
            }
        }
        pressed = true;
        return true;
    }

    /** The mouse takes over from the keyboard. */
    @Override
    public void mouseMoved(double x, double y) {
        focus = null;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        // click on a place or an advancement, or beside it to close the card
        if (button == 0 && pressed && !overSheet()) {
            if (hoveredPlace != null) {
                enter(hoveredPlace);
            } else if (hovered != null) {
                select(hovered);
            } else if (selected != null) {
                select(null);
            }
        }
        pressed = false;
        return true;
    }

    private boolean overSheet() {
        return selected != null && mouseX() >= sheetX();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        advancements.setListener(null);
        art.close();
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        if (tab == null) {
            return;
        }
        g = graphics;
        measure();
        final List<Journey.Node> all = new ArrayList<>();
        journey.tabs.forEach(t -> all.addAll(t.nodes));
        art.bake(g, all.stream().map(node -> node.icon).toList(), 16 * Math.max(3, Math.round(6 * s)));
        animate();
        hits.clear();
        begin();
        backdrop();
        hovered = null;
        hoveredPlace = null;
        if (tab.map() && enter > 0.02f && enter < 0.98f) {
            // the island grows from the map to its page, or goes back there
            island(large, enter);
            bar();
            end();
            return;
        }
        if (view().map()) {
            map();
            bar();
            end();
            return;
        }
        if (place != null) {
            island(place, 1);
        } else {
            scenery();
        }
        bands();
        trails();
        findHovered();
        for (Journey.Node node : view().nodes) {
            node(node, state(node), sx(node.x), sy(node.y), nodeSize(node), node == selected || node == hovered);
        }
        labels();
        if (place != null) {
            header();
        }
        if (sheet > 0.01f) {
            sheet();
        } else {
            tip();
        }
        bar();
        end();
    }

    private void animate() {
        final long now = Util.getMillis();
        final float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f), ease = 1 - (float) Math.exp(-dt * 7);
        last = now;
        time += dt * Math.min(1, minecraft.options.panoramaSpeed().get());
        camX += (toX - camX) * ease;
        sheet += ((selected == null ? 0 : 1) - sheet) * (1 - (float) Math.exp(-dt * 10));
        enter = Mth.clamp(enter + (place == null ? -dt : dt) / 0.32f, 0, 1);
    }

    private void backdrop() {
        sky((W / 2 - camX) * 0.03f, 0);
    }

    private void rift(float x, float y, float high) {
        JourneyArt.glow(m, x, y, high * 1.3f, 0xE282FF, 0.62f);
        final float mx = (float) (mouseX() / ww * 2 - 1), my = (float) (mouseY() / wh * 2 - 1);
        RiftBackdrop.rift(g, m, time, x, y, high / 58, Mth.clamp(mx, -1, 1), Mth.clamp(my, -1, 1));
        state();
    }

    /** Island of a place, at its spot on the map (0), on its page (1) or in between. */
    private void island(Journey.Place p, float way) {
        final float t = way * way * (3 - 2 * way), shift = tab.places.indexOf(p) * 0.27f;
        final float x = Mth.lerp(t, p.x(), 1545), y = Mth.lerp(t, p.y(), 560), w = Mth.lerp(t, p.w(), p.close()), by = sy(y + Mth.lerp(t, 2.5f, 7) * wave(13, shift));
        if (p.rift()) {
            rift(sx(x), by, w * s);
            return;
        }
        final boolean dim = tab.group(p.id()).stream().noneMatch(this::done);
        JourneyArt.glow(m, sx(x), by, w * 0.75f * s, dim ? 0x462C6E : 0x9654DC, 0.45f);
        art.image(m, p.image(), dim, sx(x), by, w * s, 0, 1);
    }

    /** The map: the places, the road linking them in the order of the journey, and under each what is earned there. */
    private void map() {
        art.image(m, "whale", false, sx(1095 + 14 * wave(31, 0)), sy(250 + 9 * wave(9, 0.3)), 310 * s, 1.6f * wave(15, 0.1), 1);
        JourneyArt.glow(m, sx(1790), sy(875), 170 * s, 0x9654DC, 0.3f);
        art.image(m, "unknown", false, sx(1790), sy(875 + 2.5f * wave(13, 0.5)), 220 * s, 0, 1);
        text("?", sx(1790), sy(875 + 2.5f * wave(13, 0.5)), 5, 0xD6BEFA, 0x34165C, 0.5f, null);
        final double mx = mouseX(), my = mouseY();
        for (Journey.Place p : tab.places) {
            final double dx = mx - sx(p.x()), dy = my - sy(p.y()), reach = p.w() * 0.52 * s;
            if (dx * dx + dy * dy < reach * reach || plate(p).at(mx, my)) {
                hoveredPlace = p;
            }
        }
        if (focus != null) {
            hoveredPlace = null;
        }
        for (Journey.Place p : tab.places) {
            if (p == hoveredPlace || p == focus) {
                JourneyArt.glow(m, sx(p.x()), sy(p.y()), p.w() * s, 0xC07CFF, 0.55f);
            }
            island(p, 0);
        }
        final List<Line> lines = new ArrayList<>();
        for (Journey.Place p : tab.places) {
            lines.add(new Line(p.road(), lit(open(p), road(p))));
        }
        dots(lines, List.of());
        final Journey.Place goal = next == null ? null : placeOf(next);
        for (Journey.Place p : tab.places) {
            plate(p, p == goal, p == hoveredPlace || p == focus);
        }
    }

    /** One thumbnail per advancement of the place. */
    private static final float ICON = 42;

    private Hit plate(Journey.Place p) {
        final int count = p.page().nodes.size();
        final float k = px(2), w = Math.max(count * ICON * s, font.width(title(placeName(p))) * k + font.width(count + " / " + count) * k + 34 * s) + 40 * s,
                h = 62 * s + 15 * k;
        return new Hit(Mth.clamp(sx(p.plate().x) - w / 2, 8 * s, ww - w - 8 * s), sy(p.plate().y) - h / 2, w, h, null);
    }

    private static Component placeName(Journey.Place p) {
        return Component.translatable("journey.therift.place." + p.id());
    }

    private void plate(Journey.Place p, boolean goal, boolean picked) {
        final Hit box = plate(p);
        final List<Journey.Node> nodes = p.page().nodes;
        final long got = nodes.stream().filter(this::done).count();
        final float k = px(2), beat = 0.85f + 0.15f * wave(1.9, 0);
        if (goal) {
            JourneyArt.glow(m, box.x() + box.w() / 2, box.y() + box.h() / 2, box.w() * 0.75f, 0xEC96FF, 0.6f * beat);
        }
        panel(box.x(), box.y(), box.w(), box.h(), 0.95f, picked ? 0xFFFFFF : goal ? PINK : got > 0 ? GOLD : 0x786096);
        if (picked) {
            final BufferBuilder buffer = colors();
            box(buffer, box.x() + 4 * s, box.y() + 4 * s, box.w() - 8 * s, box.h() - 8 * s, 0x7A4CC0, 90);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
        final int color = got > 0 || goal ? 0xFFE296 : 0xA490CC;
        text(title(placeName(p)), box.x() + 20 * s, box.y() + 12 * s, 2, color, DARK, 0);
        text(got + " / " + nodes.size(), box.x() + box.w() - 20 * s, box.y() + 12 * s + 2.5f * k, 2, color, DARK, 1, null);
        for (int i = 0; i < nodes.size(); i++) {
            final Journey.Node node = nodes.get(i);
            node(node, state(node), box.x() + 20 * s + (i + 0.5f) * ICON * s, box.y() + box.h() - 31 * s, 1.42f * s, false);
        }
        if (goal) {
            final Component tag = Component.translatable("journey.therift.next_tag", name(next));
            final float w = font.width(tag) * k + 32 * s, h = 7 * k + 22 * s, x = Math.max(8 * s, box.x() + box.w() / 2 - w / 2), y = box.y() - h - 8 * s;
            panel(x, y, w, h, 1, PINK);
            text(tag, x + 16 * s, y + 11 * s, 2, 0xFFE2FF, DARK, 0);
        }
    }

    /** Top of a place's page: back to the map, name and count. */
    private void header() {
        final float k = px(2), y = 124 * s, h = Math.max(50 * s, 17 * k);
        final Component back = Component.literal("< ").append(Component.translatable("journey.therift.back"));
        final Hit hit = new Hit(sx(40), y, font.width(back) * k + 44 * s, h, () -> enter(null));
        hits.add(hit);
        panel(hit.x(), hit.y(), hit.w(), h, 0.95f, hit.at(mouseX(), mouseY()) ? 0xFFFFFF : BRASS);
        text(back, hit.x() + 22 * s, y + h / 2 - 3.5f * k, 2, 0xFFF6FF, DARK, 0);
        final Component name = title(placeName(place));
        final float x = Math.max(sx(310), hit.x() + hit.w() + 30 * s), big = px(4) * 13 > h * 1.3f ? 3 : 4;
        text(name, x, y + h / 2 - 6 * px(big), big, 0xFFE296, DARK, 0);
        text(place.page().nodes.stream().filter(this::done).count() + " / " + place.page().nodes.size(), x + font.width(name) * px(big) + 26 * s,
                y + h / 2 - 3.5f * px(3), 3, 0xD6C4F0, DARK, 0, null);
    }

    /** Scenery of the tabs without a map. */
    private void scenery() {
        if (tab.id.equals("life")) {
            JourneyArt.glow(m, sx(1530), sy(560), 470 * s, 0xAA60EB, 0.6f);
            art.image(m, "whale_close", false, sx(1535 + 10 * wave(23, 0)), sy(560 + 12 * wave(9, 0.2)), 760 * s, 1.2f * wave(14, 0), 1);
        } else {
            rift(sx(1720), sy(815), 380 * s);
            JourneyArt.glow(m, sx(1290), sy(840), 420 * s, 0xAA60EB, 0.45f);
            art.image(m, "ship", false, sx(1290 - 8 * wave(19, 0)), sy(840 + 7 * wave(8, 0.2)), 620 * s, 0.8f * wave(13, 0), 1);
        }
    }

    /** Themes: one banner per family of advancements, its name on the left. */
    private void bands() {
        final float k = px(2);
        for (Journey.Band band : view().bands) {
            final float x = sx(40), y = sy(band.y()), h = band.h() * s;
            final boolean on = view().nodes.stream().filter(node -> node.band.equals(band.id())).anyMatch(this::done);
            panel(x, y, band.w() * s, h, 0.42f, on ? 0x8A6CB4 : 0x55427E);
            // small window: the title font would not fit
            final Component name = Component.translatable("journey.therift.place." + band.id());
            final List<FormattedCharSequence> lines = font.split(s >= 0.6f ? title(name) : name, (int) (250 * s / k));
            float at = y + h / 2 - lines.size() * 6.5f * k + k;
            for (FormattedCharSequence line : lines) {
                text(line, x + 26 * s, at, 2, on ? 0xFFE296 : 0xA490CC, DARK, 0);
                at += 13 * k;
            }
        }
    }

    private float nodeUnit() {
        return Math.max(1.6f, 3 * s);
    }

    /** Size of a frame pixel of this advancement. */
    private float nodeSize(Journey.Node node) {
        return nodeUnit() * (node == hovered && node != selected ? 1.08f : 1);
    }

    private void findHovered() {
        hovered = null;
        if (overSheet()) {
            return;
        }
        final double mx = mouseX(), my = mouseY(), reach = nodeUnit() * 13;
        double best = reach * reach;
        for (Journey.Node node : view().nodes) {
            final double dx = mx - sx(node.x), dy = my - sy(node.y), d = dx * dx + dy * dy;
            if (d < best) {
                best = d;
                hovered = node;
            }
        }
    }

    /** Dotted line to draw, and its lit share. */
    private record Line(List<Vec2> dots, float lit) {
    }

    private void trails() {
        final List<Line> lines = new ArrayList<>();
        for (Journey.Trail trail : view().trails) {
            lines.add(new Line(trail.dots(), lit(joined(trail) || trail.to() == next && done(trail.from()), trail.to().id)));
        }
        dots(lines, labelBoxes());
    }

    private void dots(List<Line> lines, List<float[]> covered) {
        final float r = Math.max(1, Math.round(nodeUnit())), edge = Math.max(1, Math.round(2 * s));
        final List<float[]> halos = new ArrayList<>();
        // glow of the lit parts
        for (Line line : lines) {
            for (int i = 0; i < line.lit() * line.dots().size(); i += 2) {
                final Vec2 p = line.dots().get(i);
                halos.add(new float[]{sx(p.x), sy(p.y), r * 11, 0.42f});
            }
        }
        JourneyArt.glows(m, halos, 0xEE96FF);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Line line : lines) {
            final List<Vec2> dots = line.dots();
            for (int i = 0; i < dots.size(); i++) {
                final float x = Math.round(sx(dots.get(i).x)), y = Math.round(sy(dots.get(i).y));
                if (covered.stream().anyMatch(b -> x > b[0] && x < b[2] && y > b[1] && y < b[3])) {
                    continue;
                }
                final boolean lit = i < line.lit() * dots.size();
                // a light wave travels up the path
                final float shine = lit ? (float) Math.pow(Math.max(0, wave(2.6, -i * 0.045)), 6) : 0;
                box(buffer, x - r - edge, y - r - edge, 2 * (r + edge), 2 * (r + edge), 0x1C0C30, 255);
                box(buffer, x - r, y - r, 2 * r, 2 * r, lit ? mix(0xFFE296, 0xFFFFFF, shine) : 0x705C9C, 255);
                if (lit) {
                    box(buffer, x - r, y - r, r, r, 0xFFFAE1, 255);
                }
            }
        }
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private void node(Journey.Node node, State state, float x, float y, float k, boolean picked) {
        x = Math.round(x);
        y = Math.round(y);
        if (state == State.DONE) {
            JourneyArt.glow(m, x, y, k * 20, 0xFFBE6E, 0.35f);
            final Long from = lighting.get(node.id);
            final float burst = from == null ? 1 : (Util.getMillis() - from - 400) / 600f;
            if (burst > 0 && burst < 1) {
                JourneyArt.glow(m, x, y, k * (18 + 30 * burst), 0xFFE8C0, 1 - burst);
            }
        } else if (state == State.NEXT) {
            final float beat = 0.85f + 0.15f * wave(1.9, 0);
            JourneyArt.glow(m, x, y, k * 42 * beat, 0xEC96FF, 0.9f * beat);
            JourneyArt.glow(m, x, y, k * 24, 0xFFEBFF, 0.75f * beat);
        }
        final int row = state == State.DONE ? 0 : state == State.NEXT ? 1 : 2, column = node.kind == 't' ? 1 : node.kind == 'g' ? 3 : 5;
        RenderSystem.setShaderTexture(0, JourneyArt.FRAMES);
        final float light = picked && row != 1 ? 1.25f : 1, left = Math.round(x - 13.5f * k), top = Math.round(y - 13.5f * k);
        JourneyArt.quad(m, left, top, 28 * k, 28 * k, column / 6f, row / 3f, (column + 1) / 6f, (row + 1) / 3f, 0, Math.min(1, light), Math.min(1, light),
                Math.min(1, light), 1);
        if (state == State.SECRET) {
            text("?", x, y - 3.5f * k, k / s, 0xAA94D6, DARK, 0.5f, null);
        } else {
            art.icon(m, node.rank, state == State.TODO, x, y, 16 * k);
        }
        if (picked) {
            final float r = Math.round(13.5f * k + 3 * k), t = Math.max(1, Math.round(k)), l = 5 * t;
            final BufferBuilder buffer = colors();
            for (int i = 0; i < 4; i++) {
                final float ax = (i & 1) == 0 ? x - r : x + r, ay = i < 2 ? y - r : y + r;
                box(buffer, (i & 1) == 0 ? ax : ax - l, i < 2 ? ay : ay - t, l, t, 0xFFEBFF, 255);
                box(buffer, (i & 1) == 0 ? ax : ax - t, i < 2 ? ay : ay - l, t, l, 0xFFEBFF, 255);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
    }

    /** Window too small for the names under the advancements: the tooltip gives them. */
    private boolean labelled() {
        return s >= 0.6f;
    }

    private List<FormattedCharSequence> label(Journey.Node node) {
        return font.split(name(node), (int) (195 * s / px(2)));
    }

    /** Places of the names: the dotted lines break there. */
    private List<float[]> labelBoxes() {
        final List<float[]> out = new ArrayList<>();
        if (labelled()) {
            final float k = px(2);
            for (Journey.Node node : view().nodes) {
                final List<FormattedCharSequence> lines = label(node);
                final float half = lines.stream().mapToInt(font::width).max().orElse(0) * k / 2 + 8 * s, y = sy(node.y) + LABEL * s;
                out.add(new float[]{sx(node.x) - half, y - 10 * s, sx(node.x) + half, y + lines.size() * 10 * k + 4 * s});
            }
        }
        return out;
    }

    /** Names under the advancements. */
    private void labels() {
        if (!labelled()) {
            return;
        }
        for (Journey.Node node : view().nodes) {
            final State state = state(node);
            float y = sy(node.y) + LABEL * s;
            for (FormattedCharSequence line : label(node)) {
                text(line, sx(node.x), y, 2, state == State.DONE ? 0xFFF0CD : state == State.SECRET ? 0xA490CC : SOFT, DARK, 0.5f);
                y += 10 * px(2);
            }
        }
    }

    private Component name(Journey.Node node) {
        return state(node) == State.SECRET ? Component.translatable("journey.therift.secret") : node.title();
    }

    private Component text(Journey.Node node) {
        return state(node) == State.SECRET ? Component.translatable("journey.therift.secret_text") : node.text();
    }

    /** Tooltip of the hovered advancement. */
    private void tip() {
        final Journey.Node node = hovered;
        if (node == null) {
            return;
        }
        final float k = px(2), pad = 16 * s;
        final List<FormattedCharSequence> lines = new ArrayList<>();
        final boolean step = node == next;
        if (step) {
            lines.add(Component.translatable("journey.therift.next").getVisualOrderText());
        }
        lines.add(name(node).getVisualOrderText());
        lines.addAll(font.split(text(node), (int) Math.max(120, 330 * s / k)));
        float w = 0;
        for (FormattedCharSequence line : lines) {
            w = Math.max(w, font.width(line) * k);
        }
        w += pad * 2;
        final float h = lines.size() * 11 * k + pad * 1.5f, lift = nodeUnit() * 18;
        final float x = Mth.clamp(sx(node.x) - w / 2, 6 * s, ww - w - 6 * s);
        float y = sy(node.y) - lift - h;
        if (y < 90 * s) {
            y = sy(node.y) + lift;
        }
        panel(x, y, w, h, 1, step ? PINK : BRASS);
        for (int i = 0; i < lines.size(); i++) {
            final int color = step && i == 0 ? PINK : i == (step ? 1 : 0) ? 0xFFFFFF : PALE;
            text(lines.get(i), x + pad, y + pad + i * 11 * k, 2, color, DARK, 0);
        }
    }

    // ------------------------------------------------------------------ details card

    private float sheetWidth() {
        return Math.min(Math.max(570 * s, 190 * px(2)), ww * 0.6f);
    }

    private float sheetX() {
        return ww - 50 * s - sheetWidth();
    }

    /** Advancement of the closing card. */
    private Journey.Node shown;

    private void sheet() {
        if (selected != null) {
            shown = selected;
        }
        if (shown == null || !tab.nodes.contains(shown)) {
            return;
        }
        final Journey.Node node = shown;
        final State state = state(node);
        final float w = sheetWidth(), x = sheetX() + (1 - sheet) * (w + 60 * s), top = 104 * s, h = wh - top - 50 * s, mid = x + w / 2;
        panel(x, top, w, h, 0.95f, state == State.NEXT ? PINK : BRASS);
        final boolean low = wh < 620;
        final float k = (low ? 4 : 6) * s;
        float y = top + (low ? 80 : 125) * s;
        JourneyArt.glow(m, mid, y, 190 * s, state == State.DONE ? 0xE8963C : 0xD678FF, state == State.DONE || state == State.NEXT ? 0.45f : 0.2f);
        node(node, state, mid, y, k, false);
        y += (low ? 75 : 110) * s;
        final int room = (int) (w - 60 * s);
        float big = 4;
        if (font.width(name(node)) * px(big) > room) {
            big = 3;
        }
        for (FormattedCharSequence line : font.split(name(node), (int) (room / px(big)))) {
            text(line, mid, y, big, 0xFFFFFF, DARK, 0.5f);
            y += 11 * px(big);
        }
        y += 8 * s;
        MutableComponent under = Component.translatable("journey.therift.place." + node.group);
        if (node.kind != 't' && state != State.SECRET) {
            under = under.append(" - ").append(Component.translatable("journey.therift." + (node.kind == 'g' ? "goal" : "challenge")));
        }
        text(title(under), mid, y, 2, BRASS, DARK, 0.5f);
        y += 14 * px(2) + 16 * s;
        line(x + 60 * s, y, w - 120 * s);
        y += 26 * s;
        for (FormattedCharSequence line : font.split(text(node), (int) (room / px(3)))) {
            text(line, mid, y, 3, PALE, DARK, 0.5f);
            y += 11 * px(3);
        }
        y += 16 * s;
        final Component chip = status(node, state);
        final float cw = font.width(chip) * px(2) + 40 * s, ch = 7 * px(2) + 24 * s;
        panel(mid - cw / 2, y, cw, ch, 1, state == State.DONE ? GOLD : state == State.NEXT ? PINK : 0x6E5A96);
        text(chip, mid, y + 12 * s, 2, state == State.DONE ? 0xFFEBBE : state == State.NEXT ? 0xFFDCFF : SOFT, DARK, 0.5f);
        y += ch + 30 * s;
        list(node, x, y, w, top + h - 20 * s);
    }

    private Component status(Journey.Node node, State state) {
        final AdvancementProgress p = progress.get(node.id);
        if (state == State.DONE) {
            Instant when = null;
            for (String one : p.getCompletedCriteria()) {
                final Instant at = p.getCriterion(one).getObtained();
                when = when == null || at != null && at.isAfter(when) ? at : when;
            }
            if (when == null) {
                return Component.translatable("journey.therift.done");
            }
            final Locale locale = Locale.forLanguageTag(minecraft.getLanguageManager().getSelected().replace('_', '-'));
            return Component.translatable("journey.therift.done_on",
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(when.atZone(ZoneId.systemDefault())));
        }
        if (state == State.NEXT) {
            return Component.translatable("journey.therift.next_long");
        }
        if (p != null && p.hasProgress() && state != State.SECRET) {
            int got = 0, left = 0;
            for (String ignored : p.getCompletedCriteria()) {
                got++;
            }
            for (String ignored : p.getRemainingCriteria()) {
                left++;
            }
            return Component.translatable("journey.therift.part", got, got + left);
        }
        return Component.translatable("journey.therift.todo");
    }

    /** The advancements of the same place, or of the same branch. */
    private void list(Journey.Node node, float x, float y, float w, float bottom) {
        final List<Journey.Node> group = tab.group(node.group);
        final float k = px(2), least = 14 * k;
        if (y + 34 * s + least > bottom) {
            return;
        }
        line(x + 60 * s, y, w - 120 * s);
        y += 24 * s;
        text(Component.translatable("journey.therift.place." + node.group), x + 44 * s, y, 2, 0xFFE296, DARK, 0);
        text(group.stream().filter(this::done).count() + " / " + group.size(), x + w - 44 * s, y, 2, 0xFFE296, DARK, 1, null);
        y += 7 * k + 20 * s;
        final float row = Math.max(least, Math.min(48 * s, (bottom - y) / group.size()));
        // low window: the list follows the chosen advancement
        final int fits = Math.min(group.size(), (int) ((bottom - y) / row)), first = Mth.clamp(group.indexOf(node) - fits / 2, 0, group.size() - fits);
        for (Journey.Node one : group.subList(first, first + fits)) {
            final State state = state(one);
            final Hit hit = new Hit(x + 20 * s, y, w - 40 * s, row, () -> select(one));
            if (selected != null) {
                hits.add(hit);
            }
            if (one == node || hit.at(mouseX(), mouseY())) {
                final BufferBuilder buffer = colors();
                box(buffer, hit.x(), hit.y(), hit.w(), hit.h(), one == node ? 0x5A3896 : 0x46296E, 150);
                BufferUploader.drawWithShader(buffer.buildOrThrow());
            }
            node(one, state, x + 66 * s, y + row / 2, Math.min(1.75f * s, row / 28), false);
            final Component name = name(one);
            final boolean said = state == State.DONE;
            final Component mark = Component.translatable("journey.therift.done");
            final float room = w - 148 * s - (said ? font.width(mark) * k + 12 * s : 0), fit = Math.min(1, room / (font.width(name) * k));
            text(name, x + 104 * s, y + row / 2 - 3.5f * k * fit, 2 * fit, said ? 0xFFF0CD : state == State.NEXT ? 0xFFBEFF : 0x9684BC, DARK, 0);
            if (said) {
                text(mark, x + w - 44 * s, y + row / 2 - 3.5f * k, 2, 0xAADC96, DARK, 1);
            }
            y += row;
        }
    }

    // ------------------------------------------------------------------ banner

    private void bar() {
        final double mx = mouseX(), my = mouseY();
        final float k = px(2), high = Math.max(50 * s, 17 * k), y = 28 * s;
        float x = 40 * s;
        final List<Journey.Tab> tabs = tabs();
        for (int i = 0; i < tabs.size(); i++) {
            final int index = i;
            final Component name = title(Component.translatable("journey.therift.tab." + tabs.get(i).id));
            final float w = font.width(name) * k + 76 * s;
            final Hit hit = new Hit(x, y, w, high, () -> open(index));
            hits.add(hit);
            final boolean on = tabs.get(i) == tab, over = hit.at(mx, my);
            panel(x, y, w, high, on ? 0.98f : 0.75f, on ? GOLD : over ? BRASS : 0x786096);
            final BufferBuilder buffer = colors();
            if (on) {
                box(buffer, x + 16 * s, y + high + 2 * s, w - 32 * s, Math.max(1, Math.round(4 * s)), GOLD, 255);
            }
            final float dot = Math.max(1, Math.round(2 * s)), cx = Math.round(x + 24 * s), cy = Math.round(y + high / 2);
            for (int q = -5; q <= 5; q++) {
                final float r = Math.abs(q) < 3 ? 1.5f * dot : 0.5f * dot;
                box(buffer, cx - r, cy + (q - 0.5f) * dot, 2 * r, dot, on ? 0xEE96FF : 0x785AA0, 255);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
            text(name, x + 42 * s, y + high / 2 - 5.5f * k, 2, on || over ? 0xFFF6FF : 0xB29ED6, DARK, 0);
            x += w + 14 * s;
        }
        final float tabsEnd = x;
        // back to Minecraft's screen
        final float size = high, bx = ww - 40 * s - size;
        final Hit back = new Hit(bx, y, size, size, () -> {
            click();
            RiftMenu.chooseAdvancements(false, parent);
        });
        hits.add(back);
        final boolean over = back.at(mx, my);
        RenderSystem.setShaderTexture(0, RiftBackdrop.texture("button_menu"));
        JourneyArt.quad(m, bx, y, size, size, 0, over ? 0.5f : 0, 1, over ? 1 : 0.5f, 0, 1, 1, 1, 1);
        // progress
        final int total = tab.nodes.size(), got = (int) tab.nodes.stream().filter(this::done).count();
        final float right = bx - 30 * s, wide = Math.min(300 * s, right - tabsEnd);
        if (wide > 40 * px(3)) {
            text(got + " / " + total, right, y + high / 2 - 19 * s, 3, 0xFFE296, DARK, 1, null);
            final Component label = Component.translatable("journey.therift.tab." + tab.id);
            if (font.width(label) * k + font.width(got + " / " + total) * px(3) + 12 * s < wide) {
                text(label, right - wide, y + high / 2 - 11 * s, 2, 0xD6C4F0, DARK, 0);
            }
            final BufferBuilder buffer = colors();
            final float by = y + high / 2 + 13 * s, bh = Math.max(4, Math.round(9 * s)), e = Math.max(1, Math.round(2 * s));
            box(buffer, right - wide, by, wide, bh, 0x140826, 255);
            box(buffer, right - wide + e, by + e, wide - 2 * e, bh - 2 * e, 0x3E2864, 255);
            box(buffer, right - wide + e, by + e, (wide - 2 * e) * got / total, bh - 2 * e, 0xECA0FF, 255);
            box(buffer, right - wide + e, by + e, (wide - 2 * e) * got / total, Math.max(1, e / 2), 0xFFE2FF, 255);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
        if (over) {
            final Component name = Component.translatable("journey.therift.to_minecraft");
            final float w = font.width(name) * k + 32 * s, h = 7 * k + 24 * s;
            panel(ww - 40 * s - w, y + size + 10 * s, w, h, 1, BRASS);
            text(name, ww - 24 * s - w, y + size + 22 * s, 2, 0xFFFFFF, DARK, 0);
        }
        final Component hint = Component.translatable("journey.therift." + (selected != null ? "hint_sheet" : place != null ? "hint_page" : tab.map() ? "hint_map" : "hint_free"));
        text(hint, 44 * s, wh - 34 * s - 5 * k / 2, 2, SOFT, DARK, 0);
        final Component more = Component.translatable("journey.therift.hint_free");
        final float after = 74 * s + font.width(hint) * k;
        if (place != null && selected == null && after + font.width(more) * k < ww) {
            text(more, after, wh - 34 * s - 5 * k / 2, 2, SOFT, DARK, 0);
        }
    }
}
