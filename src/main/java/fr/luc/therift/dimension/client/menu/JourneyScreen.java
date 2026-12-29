package fr.luc.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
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
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * Ecran des succes de The Rift : l'aventure est une carte du voyage, les deux autres onglets sont des branches libres (maquette validee par
 * Luc, 29 decembre 2026). Tout est place dans un cadre de 1920 x 1080 agrandi ou reduit a la fenetre, en vrais pixels : la taille d'interface
 * de Minecraft ne change rien. Contenu : {@link Journey}. Les succes eux-memes restent ceux de Minecraft.
 */
public final class JourneyScreen extends Screen implements ClientAdvancements.Listener {
    private static final ResourceLocation TITLE = TheRift.id("title");
    private static final float W = 1920, H = 1080, CLOSE_UP = 1.62f, LABEL = 56;
    private static final int GOLD = 0xFFD678, BRASS = 0xE4B763, PALE = 0xE2D4F6, SOFT = 0xBEAAE0, DARK = 0x180A2C, PINK = 0xEC9CFF, PURPLE = 0x4A2E78;

    private enum State {DONE, NEXT, TODO, SECRET}

    private record Hit(float x, float y, float w, float h, Runnable action) {
        boolean at(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    /** Gardes d'une ouverture a l'autre : onglet, et succes dont la lumiere a deja parcouru le chemin. */
    private static int lastTab;
    private static final Set<ResourceLocation> SEEN = new HashSet<>();

    private final ClientAdvancements advancements;
    private final Screen parent;
    private final Map<ResourceLocation, AdvancementProgress> progress = new HashMap<>();
    /** Debut de l'allumage de chaque succes, en millisecondes. */
    private final Map<ResourceLocation, Long> lighting = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    private final JourneyArt art = new JourneyArt();
    private Journey journey;
    private Journey.Tab tab;
    private Journey.Node selected, hovered, next;
    /** Vue : milieu et agrandissement, actuels et voulus. */
    private float camX = W / 2, camY = H / 2, zoom = 1, toX = W / 2, toY = H / 2, toZoom = 1, sheet;
    private double time;
    private long last;
    private boolean dragged;
    /** Fenetre, en vrais pixels, et taille d'un pixel du cadre. */
    private int ww, wh;
    private float s;
    private GuiGraphics g;
    private Matrix4f m;

    public JourneyScreen(ClientAdvancements advancements, Screen parent) {
        super(Component.translatable("gui.advancements"));
        this.advancements = advancements;
        this.parent = parent;
    }

    static void forget() {
        SEEN.clear();
        lastTab = 0;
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
            tab = journey.tabs.get(Mth.clamp(lastTab, 0, journey.tabs.size() - 1));
        }
        advancements.setListener(this);
        refresh();
    }

    // ------------------------------------------------------------------ succes

    private boolean done(Journey.Node node) {
        return Journey.done(progress.get(node.id));
    }

    private State state(Journey.Node node) {
        return done(node) ? State.DONE : node == next ? State.NEXT : node.secret ? State.SECRET : State.TODO;
    }

    /** Prochaine etape, et lumiere qui parcourt le chemin des succes pas encore vus. */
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
        long at = Util.getMillis() + 250;
        for (Journey.Trail trail : tab.trails) {
            if (done(trail.to()) && SEEN.add(trail.to().id)) {
                lighting.put(trail.to().id, at);
                at += trail.main() && tab.map() ? 260 : 90;
            }
        }
        if (next != null) {
            lighting.putIfAbsent(next.id, at);
        }
    }

    /** Part du chemin vers ce succes deja allumee, de 0 a 1. */
    private float lit(Journey.Node node) {
        final Long from = lighting.get(node.id);
        return state(node) == State.DONE || node == next ? from == null ? 1 : Mth.clamp((Util.getMillis() - from) / 450f, 0, 1) : 0;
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

    // ------------------------------------------------------------------ vue

    private float sx(float x) {
        return ww / 2f + (x - camX) * zoom * s;
    }

    private float sy(float y) {
        return wh / 2f + (y - camY) * zoom * s;
    }

    private double mouseX() {
        return minecraft.mouseHandler.xpos() * ww / Math.max(1, minecraft.getWindow().getScreenWidth());
    }

    private double mouseY() {
        return minecraft.mouseHandler.ypos() * wh / Math.max(1, minecraft.getWindow().getScreenHeight());
    }

    private void measure() {
        ww = minecraft.getWindow().getWidth();
        wh = minecraft.getWindow().getHeight();
        s = Math.min(ww / W, wh / H);
    }

    private void whole() {
        toX = W / 2;
        toY = H / 2;
        toZoom = 1;
    }

    private void select(Journey.Node node) {
        selected = node;
        if (node == null) {
            whole();
            return;
        }
        final Journey.Place place = tab.place(node.group);
        if (place != null) {
            toZoom = CLOSE_UP;
            toX = place.x() + 152;
            toY = place.y() - 27;
        } else {
            toZoom = 1;
            toX = W / 2 + Math.max(0, node.x - 1100);
            toY = H / 2;
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f + 0.05f * (node.rank % 5), 0.6f));
        minecraft.getNarrator().sayNow(name(node).copy().append(". ").append(text(node)));
    }

    private void open(int index) {
        if (tab != journey.tabs.get(index)) {
            lastTab = index;
            tab = journey.tabs.get(index);
            selected = null;
            whole();
            camX = toX;
            camY = toY;
            zoom = toZoom;
            sheet = 0;
            refresh();
        }
        click();
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    private void step(int way) {
        final int at = selected == null ? next == null ? 0 : tab.nodes.indexOf(next) - way : tab.nodes.indexOf(selected);
        select(tab.nodes.get(Math.floorMod(at + way, tab.nodes.size())));
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyAdvancements.matches(key, scan)) {
            onClose();
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> {
                if (selected == null) {
                    onClose();
                } else {
                    select(null);
                }
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_DOWN -> step(1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_UP -> step(-1);
            case GLFW.GLFW_KEY_TAB -> open(Math.floorMod(journey.tabs.indexOf(tab) + (hasShiftDown() ? -1 : 1), journey.tabs.size()));
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        dragged = false;
        if (button != 0) {
            return false;
        }
        final double mx = mouseX(), my = mouseY();
        for (Hit hit : List.copyOf(hits)) {
            if (hit.at(mx, my)) {
                hit.action.run();
                dragged = true;
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && tab.map() && !overSheet() && toZoom > 1.001f) {
            final double k = minecraft.getWindow().getGuiScale() / (toZoom * s);
            toX = Mth.clamp((float) (toX - dx * k), 100, W);
            toY = Mth.clamp((float) (toY - dy * k), 100, H);
            camX = toX;
            camY = toY;
            dragged |= Math.abs(dx) + Math.abs(dy) > 0.5;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        // clic simple sur un succes, ou a cote pour fermer la fiche ; pas apres un glissement
        if (button == 0 && !dragged && !overSheet()) {
            if (hovered != null) {
                select(hovered);
            } else if (selected != null) {
                select(null);
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!tab.map() || overSheet()) {
            return true;
        }
        final float before = toZoom, wx = camX + (float) (mouseX() - ww / 2f) / (zoom * s), wy = camY + (float) (mouseY() - wh / 2f) / (zoom * s);
        toZoom = Mth.clamp(toZoom * (float) Math.pow(1.18, vertical), 1, 2.2f);
        if (toZoom <= 1.02f) {
            whole();
        } else {
            // le point sous la souris ne bouge pas
            toX = Mth.clamp(wx + (toX - wx) * before / toZoom, 100, W);
            toY = Mth.clamp(wy + (toY - wy) * before / toZoom, 100, H);
        }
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

    // ------------------------------------------------------------------ dessin

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        if (tab == null) {
            return;
        }
        g = graphics;
        measure();
        final List<Journey.Node> all = new ArrayList<>();
        journey.tabs.forEach(t -> all.addAll(t.nodes));
        art.bake(g, all, 16 * Math.max(3, Math.round(6 * s)));
        animate();
        hits.clear();
        final float gui = (float) minecraft.getWindow().getGuiScale();
        g.pose().pushPose();
        g.pose().scale(1 / gui, 1 / gui, 1);
        m = g.pose().last().pose();
        state();
        backdrop();
        if (tab.map()) {
            islands();
        } else {
            scenery();
        }
        trails();
        findHovered();
        for (Journey.Node node : tab.nodes) {
            node(node, state(node), sx(node.x), sy(node.y), nodeSize(node), node == selected || node == hovered);
        }
        if (tab.map()) {
            names();
        } else {
            labels();
        }
        if (sheet > 0.01f) {
            sheet();
        } else {
            tip();
        }
        bar();
        g.pose().popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void state() {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private void animate() {
        final long now = Util.getMillis();
        final float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f), ease = 1 - (float) Math.exp(-dt * 7);
        last = now;
        time += dt * Math.min(1, minecraft.options.panoramaSpeed().get());
        camX += (toX - camX) * ease;
        camY += (toY - camY) * ease;
        zoom += (toZoom - zoom) * ease;
        sheet += ((selected == null ? 0 : 1) - sheet) * (1 - (float) Math.exp(-dt * 10));
        if (Math.abs(toZoom - zoom) < 0.001f && Math.abs(toX - camX) + Math.abs(toY - camY) < 0.3f) {
            camX = toX;
            camY = toY;
            zoom = toZoom;
        }
    }

    private float wave(double period, double shift) {
        return Mth.sin((float) ((time / period + shift) % 1 * Mth.TWO_PI));
    }

    private void backdrop() {
        final float k = Math.max(ww / W, wh / H), dx = (W / 2 - camX) * 0.03f * k, dy = (H / 2 - camY) * 0.03f * k;
        RenderSystem.setShaderTexture(0, JourneyArt.SKY);
        final float w = 2016 * k, h = 1134 * k;
        JourneyArt.quad(m, (ww - w) / 2 + dx, (wh - h) / 2 + dy, w, h, 0, 0, 1, 1, 0, 0.62f, 0.62f, 0.62f, 1);
        g.pose().pushPose();
        g.pose().translate((ww - W * k) / 2 + dx, (wh - H * k) / 2 + dy, 0);
        g.pose().scale(k, k, 1);
        RiftBackdrop.stars(g.pose().last().pose(), time, 0, 0);
        g.pose().popPose();
        JourneyArt.shade(m, JourneyArt.VIGNETTE, 0, 0, ww, wh);
    }

    private void rift(float x, float y, float high) {
        JourneyArt.glow(m, x, y, high * 1.3f, 0xE282FF, 0.62f);
        final float mx = (float) (mouseX() / ww * 2 - 1), my = (float) (mouseY() / wh * 2 - 1);
        RiftBackdrop.rift(g, m, time, x, y, high / 58, Mth.clamp(mx, -1, 1), Mth.clamp(my, -1, 1));
        state();
    }

    private void islands() {
        final float k = zoom * s;
        rift(sx(journey.rift.x), sy(journey.rift.y), 185 * k);
        art.image(m, "whale", false, sx(1165 + 14 * wave(31, 0)), sy(255 + 9 * wave(9, 0.3)), 330 * k, 1.6f * wave(15, 0.1), 1);
        island("unknown", false, 1812, 905, 230, 0.7f, 0.5f);
        for (int i = 0; i < tab.places.size(); i++) {
            final Journey.Place p = tab.places.get(i);
            island(p.image(), tab.group(p.id()).stream().noneMatch(this::done), p.x(), p.y(), p.w(), 1, i * 0.27f);
        }
        text("?", sx(1812), sy(905 + 2.5f * wave(13, 0.5)), 5 * zoom, 0xD6BEFA, 0x34165C, 0.5f, null);
    }

    private void island(String image, boolean dim, float x, float y, float w, float power, float shift) {
        final float k = zoom * s, by = sy(y + 2.5f * wave(13, shift));
        JourneyArt.glow(m, sx(x), by, w * 0.75f * k, dim ? 0x462C6E : 0x9654DC, 0.45f * power);
        art.image(m, image, dim, sx(x), by, w * k, 0, 1);
    }

    /** Decor des onglets sans carte. */
    private void scenery() {
        if (tab.id.equals("life")) {
            JourneyArt.glow(m, sx(1530), sy(560), 470 * s, 0xAA60EB, 0.6f);
            art.image(m, "whale_close", false, sx(1535 + 10 * wave(23, 0)), sy(560 + 12 * wave(9, 0.2)), 760 * s, 1.2f * wave(14, 0), 1);
        } else {
            rift(sx(1600), sy(815), 400 * s);
            JourneyArt.glow(m, sx(1130), sy(850), 420 * s, 0xAA60EB, 0.45f);
            art.image(m, "ship", false, sx(1130 - 8 * wave(19, 0)), sy(850 + 7 * wave(8, 0.2)), 620 * s, 0.8f * wave(13, 0), 1);
        }
    }

    private float nodeUnit() {
        return Math.max(1.6f, (3 + (zoom - 1) * 1.6f) * s);
    }

    /** Taille d'un pixel du cadre de ce succes. */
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
        for (Journey.Node node : tab.nodes) {
            final double dx = mx - sx(node.x), dy = my - sy(node.y), d = dx * dx + dy * dy;
            if (d < best) {
                best = d;
                hovered = node;
            }
        }
    }

    private void trails() {
        final float unit = Math.max(1, Math.round(nodeUnit()));
        final List<float[]> halos = new ArrayList<>();
        final List<float[]> covered = labelBoxes();
        // lueur des parties allumees
        for (Journey.Trail trail : tab.trails) {
            final float on = lit(trail.to()) * trail.dots().size();
            for (int i = 0; i < on; i += 2) {
                final Vec2 p = trail.dots().get(i);
                halos.add(new float[]{sx(p.x), sy(p.y), unit * (trail.main() ? 11 : 8), trail.main() ? 0.42f : 0.22f});
            }
        }
        JourneyArt.glows(m, halos, 0xEE96FF);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        final float edge = Math.max(1, Math.round(2 * s));
        for (Journey.Trail trail : tab.trails) {
            final List<Vec2> dots = trail.dots();
            final float on = lit(trail.to()) * dots.size(), r = trail.main() ? unit : Math.max(1, Math.round(unit * 0.67f));
            for (int i = 0; i < dots.size(); i++) {
                final float x = Math.round(sx(dots.get(i).x)), y = Math.round(sy(dots.get(i).y));
                if (covered.stream().anyMatch(b -> x > b[0] && x < b[2] && y > b[1] && y < b[3])) {
                    continue;
                }
                final boolean lit = i < on;
                // une vague claire remonte le chemin
                final float shine = lit && trail.main() ? (float) Math.pow(Math.max(0, wave(2.6, -i * 0.045)), 6) : 0;
                final int color = lit ? trail.main() ? mix(0xFFE296, 0xFFFFFF, shine) : 0xD6AAEB : trail.main() ? 0x705C9C : 0x584682;
                box(buffer, x - r - edge, y - r - edge, 2 * (r + edge), 2 * (r + edge), 0x1C0C30, 255);
                box(buffer, x - r, y - r, 2 * r, 2 * r, color, 255);
                if (lit && trail.main()) {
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
        final int row = state == State.DONE ? 0 : state == State.NEXT ? 1 : 2, column = (node.kind == 't' ? 0 : node.kind == 'g' ? 2 : 4) + (node.big() ? 1 : 0);
        RenderSystem.setShaderTexture(0, JourneyArt.FRAMES);
        final float light = picked && row != 1 ? 1.25f : 1, left = Math.round(x - 13.5f * k), top = Math.round(y - 13.5f * k);
        JourneyArt.quad(m, left, top, 28 * k, 28 * k, column / 6f, row / 3f, (column + 1) / 6f, (row + 1) / 3f, 0, Math.min(1, light), Math.min(1, light),
                Math.min(1, light), 1);
        if (state == State.SECRET) {
            text("?", x, y - 3.5f * k, k / s, 0xAA94D6, DARK, 0.5f, null);
        } else {
            art.icon(m, node, state == State.TODO, x, y, 16 * k);
        }
        if (picked) {
            final float r = Math.round((node.big() ? 13.5f : 11.5f) * k + 3 * k), t = Math.max(1, Math.round(k)), l = 5 * t;
            final BufferBuilder buffer = colors();
            for (int i = 0; i < 4; i++) {
                final float ax = (i & 1) == 0 ? x - r : x + r, ay = i < 2 ? y - r : y + r;
                box(buffer, (i & 1) == 0 ? ax : ax - l, i < 2 ? ay : ay - t, l, t, 0xFFEBFF, 255);
                box(buffer, (i & 1) == 0 ? ax : ax - t, i < 2 ? ay : ay - l, t, l, 0xFFEBFF, 255);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
    }

    private void names() {
        final float size = 2 + (zoom - 1) * 1.6f, k = px(size);
        for (Journey.Place place : tab.places) {
            final boolean on = tab.group(place.id()).stream().anyMatch(this::done);
            final Component name = title(Component.translatable("journey.therift.place." + place.id()));
            final float x = sx(place.nameX()), y = sy(place.nameY()), half = font.width(name) * k / 2;
            JourneyArt.shade(m, JourneyArt.SHADOW, x - half - 60 * s, y - 14 * s, half * 2 + 120 * s, 12 * k + 32 * s);
            text(name, x, y, size, on ? 0xFFE296 : 0xA490CC, DARK, 0.5f);
            final BufferBuilder buffer = colors();
            final float h = Math.max(1, Math.round(2 * s)), gap = half + 16 * s;
            box(buffer, x - gap - 34 * s, y + 7 * k, 34 * s, h, on ? BRASS : 0x6E5A96, 255);
            box(buffer, x + gap, y + 7 * k, 34 * s, h, on ? BRASS : 0x6E5A96, 255);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
    }

    /** Fenetre trop petite pour les noms sous les succes : la bulle les donne. */
    private boolean labelled() {
        return !tab.map() && s >= 0.6f;
    }

    private List<FormattedCharSequence> label(Journey.Node node) {
        return font.split(name(node), (int) (195 * s / px(2)));
    }

    /** Places des noms : les lignes pointillees s'y interrompent. */
    private List<float[]> labelBoxes() {
        final List<float[]> out = new ArrayList<>();
        if (labelled()) {
            final float k = px(2);
            for (Journey.Node node : tab.nodes) {
                final List<FormattedCharSequence> lines = label(node);
                final float half = lines.stream().mapToInt(font::width).max().orElse(0) * k / 2 + 8 * s, y = sy(node.y) + LABEL * s;
                out.add(new float[]{sx(node.x) - half, y - 10 * s, sx(node.x) + half, y + lines.size() * 10 * k + 4 * s});
            }
        }
        return out;
    }

    /** Noms sous les succes des deux autres onglets. */
    private void labels() {
        if (!labelled()) {
            return;
        }
        for (Journey.Node node : tab.nodes) {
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

    /** Bulle du succes survole ; sinon, sur la carte, celle de la prochaine etape. */
    private void tip() {
        final Journey.Node node = hovered != null ? hovered : tab.map() && zoom < 1.05f ? next : null;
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
        if (node == hovered) {
            lines.addAll(font.split(text(node), (int) Math.max(120, 330 * s / k)));
        }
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

    // ------------------------------------------------------------------ fiche

    private float sheetWidth() {
        return Math.min(Math.max(570 * s, 190 * px(2)), ww * 0.6f);
    }

    private float sheetX() {
        return ww - 50 * s - sheetWidth();
    }

    /** Succes de la fiche qui se referme. */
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

    /** Les succes du meme lieu, ou de la meme branche. */
    private void list(Journey.Node node, float x, float y, float w, float bottom) {
        final List<Journey.Node> group = tab.group(node.group);
        final float k = px(2), row = Math.max(48 * s, 14 * k);
        if (y + 34 * s + row > bottom) {
            return;
        }
        line(x + 60 * s, y, w - 120 * s);
        y += 24 * s;
        text(Component.translatable("journey.therift.place." + node.group), x + 44 * s, y, 2, 0xFFE296, DARK, 0);
        text(group.stream().filter(this::done).count() + " / " + group.size(), x + w - 44 * s, y, 2, 0xFFE296, DARK, 1, null);
        y += 7 * k + 20 * s;
        // fenetre basse : la liste suit le succes choisi
        final int fits = Math.min(group.size(), (int) ((bottom - y) / row)), first = Mth.clamp(group.indexOf(node) - fits / 2, 0, group.size() - fits);
        for (Journey.Node one : group.subList(first, first + fits)) {
            final State state = state(one);
            final Hit hit = new Hit(x + 20 * s, y, w - 40 * s, row, () -> select(one));
            if (selected != null) {
                hits.add(hit);
            }
            if (one == node || hit.at(mouseX(), mouseY())) {
                final BufferBuilder buffer = colors();
                box(buffer, hit.x, hit.y, hit.w, hit.h, one == node ? 0x5A3896 : 0x46296E, 150);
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

    // ------------------------------------------------------------------ bandeau

    private void bar() {
        // le decor agrandi passe derriere le bandeau
        final float dark = Mth.clamp((zoom - 1) * 3, 0, 1) * 225;
        if (dark > 2) {
            final BufferBuilder buffer = colors();
            final Matrix4f p = m;
            final int full = (int) dark << 24 | 0x140828, none = 0x140828;
            buffer.addVertex(p, 0, 0, 0).setColor(full);
            buffer.addVertex(p, 0, 150 * s, 0).setColor(none);
            buffer.addVertex(p, ww, 150 * s, 0).setColor(none);
            buffer.addVertex(p, ww, 0, 0).setColor(full);
            buffer.addVertex(p, 0, wh - 110 * s, 0).setColor(none);
            buffer.addVertex(p, 0, wh, 0).setColor(full);
            buffer.addVertex(p, ww, wh, 0).setColor(full);
            buffer.addVertex(p, ww, wh - 110 * s, 0).setColor(none);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
        final double mx = mouseX(), my = mouseY();
        final float k = px(2), high = Math.max(50 * s, 17 * k), y = 28 * s;
        float x = 40 * s;
        for (int i = 0; i < journey.tabs.size(); i++) {
            final int index = i;
            final Component name = title(Component.translatable("journey.therift.tab." + journey.tabs.get(i).id));
            final float w = font.width(name) * k + 76 * s;
            final Hit hit = new Hit(x, y, w, high, () -> open(index));
            hits.add(hit);
            final boolean on = journey.tabs.get(i) == tab, over = hit.at(mx, my);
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
        // retour a l'ecran de Minecraft
        final float size = high, bx = ww - 40 * s - size;
        final Hit back = new Hit(bx, y, size, size, () -> {
            click();
            RiftMenu.chooseAdvancements(false, parent);
        });
        hits.add(back);
        final boolean over = back.at(mx, my);
        RenderSystem.setShaderTexture(0, RiftBackdrop.texture("button_menu"));
        JourneyArt.quad(m, bx, y, size, size, 0, over ? 0.5f : 0, 1, over ? 1 : 0.5f, 0, 1, 1, 1, 1);
        // avancement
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
        final Component hint = Component.translatable("journey.therift." + (selected != null ? "hint_sheet" : tab.map() ? "hint_map" : "hint_free"));
        text(hint, 44 * s, wh - 34 * s - 5 * k / 2, 2, SOFT, DARK, 0);
    }

    // ------------------------------------------------------------------ outils

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int c = 0; c < 24; c += 8) {
            out |= (int) Mth.lerp(t, a >> c & 255, b >> c & 255) << c;
        }
        return out;
    }

    private static BufferBuilder colors() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    private void box(BufferBuilder buffer, float x, float y, float w, float h, int rgb, int alpha) {
        final int color = alpha << 24 | rgb;
        buffer.addVertex(m, x, y, 0).setColor(color);
        buffer.addVertex(m, x, y + h, 0).setColor(color);
        buffer.addVertex(m, x + w, y + h, 0).setColor(color);
        buffer.addVertex(m, x + w, y, 0).setColor(color);
    }

    private void line(float x, float y, float w) {
        final BufferBuilder buffer = colors();
        box(buffer, x, Math.round(y), w, Math.max(1, Math.round(2 * s)), 0x6E4EA0, 255);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Verre violet a coins de laiton, comme les boutons du menu. */
    private void panel(float x, float y, float w, float h, float alpha, int corner) {
        x = Math.round(x);
        y = Math.round(y);
        w = Math.round(w);
        h = Math.round(h);
        final float e = Math.max(1, Math.round(2 * s)), l = 7 * e;
        final BufferBuilder buffer = colors();
        box(buffer, x, y, w, h, 0x0E061E, (int) (255 * alpha));
        box(buffer, x + e, y + e, w - 2 * e, h - 2 * e, PURPLE, (int) (255 * alpha));
        box(buffer, x + 2 * e, y + 2 * e, w - 4 * e, h - 4 * e, 0x1B0E34, (int) (255 * alpha));
        for (int i = 0; i < 4; i++) {
            final boolean r = (i & 1) == 1, b = i > 1;
            box(buffer, r ? x + w - l : x, b ? y + h - e : y, l, e, corner, 255);
            box(buffer, r ? x + w - e : x, b ? y + h - l : y, e, l, corner, 255);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Taille d'un pixel de texte : un nombre entier de vrais pixels, jamais illisible. */
    private float px(float size) {
        return size < 2 ? size * Math.max(2, Math.round(2 * s)) / 2f : Math.max(2, Math.round(size * s));
    }

    private static Component title(Component text) {
        return text.copy().withStyle(style -> style.withFont(TITLE));
    }

    private void text(Component text, float x, float y, float size, int color, int shadow, float align) {
        final boolean tall = TITLE.equals(text.getStyle().getFont());
        // la police des titres depasse de quatre pixels au-dessus de la ligne
        text(text.getVisualOrderText(), x, y + (tall ? 4 * px(size) : 0), size, color, shadow, align);
    }

    private void text(String text, float x, float y, float size, int color, int shadow, float align, Object ignored) {
        text(Component.literal(text).getVisualOrderText(), x, y, size, color, shadow, align);
    }

    private void text(FormattedCharSequence text, float x, float y, float size, int color, int shadow, float align) {
        final float k = px(size);
        g.pose().pushPose();
        g.pose().translate(Math.round(x - (font.width(text) - 1) * k * align), Math.round(y), 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, text, 1, 1, 0xFF000000 | shadow, false);
        g.drawString(font, text, 0, 0, 0xFF000000 | color, false);
        g.pose().popPose();
        g.flush();
        state();
    }
}
