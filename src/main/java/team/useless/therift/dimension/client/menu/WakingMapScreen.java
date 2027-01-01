package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.MenuConfig;
import team.useless.therift.dimension.client.Districts;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.respawn.WakingChart;
import team.useless.therift.dimension.respawn.WakingDetail;
import team.useless.therift.dimension.respawn.WakingMapActionPayload;
import team.useless.therift.dimension.respawn.WakingMapPayload;
import team.useless.therift.dimension.respawn.WakingMapPayload.Stone;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Waking map (asked by the team, 29 December 2026): a real map, on a canvas stretched between two brass rods. The terrain is what the player has travelled
 * ({@link WakingChartClient}); known stones are at their place on it, pick one and go. Two drawings to choose from, ink on canvas or light on the night,
 * kept in {@link MenuConfig}.
 * <p> Everything is in whole big pixels ({@code u} real pixels); the atlas comes from {@code blockbench/items/waking_map/waking_map_screen.bbmodel}.
 */
public final class WakingMapScreen extends FrameScreen {
    static final String MADE = "@";
    private static final int NAME_LENGTH = 32;
    static final ResourceLocation ATLAS = TheRift.id("textures/gui/waking_map/atlas.png"), CANVAS = TheRift.id("textures/gui/waking_map/canvas.png"),
            NIGHT = TheRift.id("textures/gui/waking_map/night.png"), ISLAND_DAY = TheRift.id("textures/gui/waking_map/island_day.png"),
            ISLAND_NIGHT = TheRift.id("textures/gui/waking_map/island_night.png");
    static final int ISLAND_WIDE = 832, ISLAND_TALL = 768;
    /** Real pixels per 8-block cell. */
    private static final double[] ZOOMS = {0.5, 1, 2, 3, 4, 6, 8, 16, 24, 32, 48};
    /** From this notch on, the terrain is drawn block by block. */
    private static final double DETAIL = 6;
    private static final int AROUND_HOME = 800;
    private static final int BOARD = 172, ROW = 31, INK = 0x4A2338, WOOD = 0x1D0F1C, COPPER = 0xA8732E;
    /** Drawn places: spot in the atlas (column, width, height). */
    private static final Map<String, int[]> PLACES = Map.of("village", new int[]{0, 60, 21}, "reef", new int[]{64, 34, 26}, "temple", new int[]{100, 38, 40},
            "forest", new int[]{140, 46, 40});

    /** Stones of one place. */
    private static final class Spot {
        final String kind;
        final List<Stone> stones = new ArrayList<>();
        float worldX, worldZ;
        /** Spot on screen, pushed away from its neighbours when the map is seen from afar. */
        float x, y;

        Spot(String kind) {
            this.kind = kind;
        }

        boolean made() {
            return kind.equals(MADE);
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private List<Stone> stones = List.of();
    private List<Spot> spots = List.of();
    @Nullable
    private String selected, hovered;
    /** Name being typed. */
    @Nullable
    private StringBuilder typing;
    /** Middle of the view, in blocks: current and wanted. */
    private double camX, camZ, toX, toZ;
    private int zoom = 2, first;
    private long last;
    private boolean placed, dragged, night;
    /** Real pixels per big pixel; window and canvas in big pixels. */
    private int u, w, h, left, top, wide, tall;

    private WakingMapScreen(List<Stone> stones) {
        super(Component.translatable("item.therift.waking_map"));
        night = MenuConfig.nightMap();
        WakingChartClient.open();
        fill(stones);
    }

    public static void receive(WakingMapPayload payload) {
        final Minecraft mc = Minecraft.getInstance();
        WakingCompass.receive(payload.stones());
        if (mc.screen instanceof WakingMapScreen map) {
            map.fill(payload.stones());
        } else if (payload.open() && mc.screen == null) {
            mc.setScreen(new WakingMapScreen(payload.stones()));
        }
    }

    private void fill(List<Stone> list) {
        final Map<String, Spot> groups = new LinkedHashMap<>();
        for (Stone stone : list) {
            final boolean made = stone.key().startsWith(MADE);
            final int cut = made ? -1 : lastWord(stone.key());
            final String group = cut < 0 ? stone.key() : stone.key().substring(0, cut);
            final String kind = made ? MADE : group.contains("_") ? group.substring(0, group.indexOf('_')) : group;
            groups.computeIfAbsent(group, key -> new Spot(kind)).stones.add(stone);
        }
        spots = new ArrayList<>(groups.values());
        for (Spot spot : spots) {
            spot.worldX = (float) spot.stones.stream().mapToInt(one -> one.pos().getX()).average().orElse(0);
            spot.worldZ = (float) spot.stones.stream().mapToInt(one -> one.pos().getZ()).average().orElse(0);
            spot.stones.sort(Comparator.comparingInt(WakingMapScreen::rank));
        }
        spots.sort(Comparator.comparingDouble((Spot spot) -> spot.stones.stream().mapToDouble(WakingMapScreen::distance).min().orElse(0)));
        stones = spots.stream().flatMap(spot -> spot.stones.stream()).sorted(Comparator.comparing((Stone stone) -> !stone.goal())).toList();
        if (stones.stream().noneMatch(stone -> stone.key().equals(selected))) {
            selected = null;
        }
    }

    /** {@code forest_812_-340_guardian}: start of "guardian"; nothing after the place for "village". */
    private static int lastWord(String key) {
        for (String word : new String[]{"_deep_hermit", "_hermit", "_entrance", "_guardian", "_machine", "_heart"}) {
            if (key.endsWith(word)) {
                return key.length() - word.length();
            }
        }
        return key.contains("_") ? key.lastIndexOf('_') : -1;
    }

    /** Entrance first, boss next, last boss at the end. */
    private static int rank(Stone stone) {
        return stone.key().endsWith("_entrance") ? 0 : stone.key().endsWith("_deep_hermit") || stone.key().endsWith("_machine") ? 2 : 1;
    }

    private static double distance(Stone stone) {
        final var player = Minecraft.getInstance().player;
        return player == null ? 0 : Math.hypot(stone.pos().getX() + 0.5 - player.getX(), stone.pos().getZ() + 0.5 - player.getZ());
    }

    private static Component name(Stone stone) {
        if (stone.key().startsWith(MADE)) {
            return stone.name().isEmpty() ? Component.translatable("waking.therift.of", stone.owner()) : Component.literal(stone.name());
        }
        final int cut = lastWord(stone.key());
        final String kind = stone.key().contains("_") ? stone.key().substring(0, stone.key().indexOf('_')) : stone.key();
        return Component.translatable("waking.therift.place." + kind + (cut < 0 ? "" : stone.key().substring(cut)));
    }

    /** "342 blocks, north-east". */
    private Component where(Stone stone) {
        final int blocks = (int) Math.round(distance(stone));
        if (blocks < 12) {
            return Component.translatable("waking.therift.here");
        }
        final double angle = Math.atan2(stone.pos().getX() + 0.5 - minecraft.player.getX(), minecraft.player.getZ() - stone.pos().getZ() - 0.5);
        return Component.translatable("waking.therift.far", blocks,
                Component.translatable("waking.therift.way." + Math.floorMod((int) Math.round(angle / (Math.PI / 4)), 8)));
    }

    @Nullable
    private Stone chosen() {
        return stones.stream().filter(stone -> stone.key().equals(selected)).findFirst().orElse(null);
    }

    // ------------------------------------------------------------------ view

    private void size() {
        u = Math.max(1, Math.round(3 * s));
        if (u == 1 && ww >= 800 && wh >= 440) {
            u = 2; // small screen: less map is better than unreadable letters
        }
        w = ww / u;
        h = wh / u;
        left = 18;
        top = 14;
        wide = w - BOARD - 50;
        tall = h - 28;
    }

    private double mx() {
        return mouseX() / u;
    }

    private double my() {
        return mouseY() / u;
    }

    private boolean onSheet() {
        return mx() >= left && mx() < left + wide && my() >= top && my() < top + tall;
    }

    /** Big pixels per block. */
    private double scale() {
        return ZOOMS[zoom] / (u * WakingChart.CELL);
    }

    private float sx(double x) {
        return left + wide / 2f + (float) ((x - camX) * scale());
    }

    private float sy(double z) {
        return top + tall / 2f + (float) ((z - camZ) * scale());
    }

    /** All the stones and the player if the terrain stays readable; otherwise around the player. */
    private void whole() {
        double x0 = minecraft.player.getX(), x1 = x0, z0 = minecraft.player.getZ(), z1 = z0;
        for (Stone stone : stones) {
            x0 = Math.min(x0, stone.pos().getX());
            x1 = Math.max(x1, stone.pos().getX());
            z0 = Math.min(z0, stone.pos().getZ());
            z1 = Math.max(z1, stone.pos().getZ());
        }
        final BlockPos home = RiftWorld.LANDING;
        if (minecraft.level.dimension() == RiftWorld.LEVEL && minecraft.player.blockPosition().distSqr(home) < 700 * 700) {
            // on the starting island: all of it, and what the explorer drew around it
            x0 = Math.min(x0, home.getX() - AROUND_HOME);
            x1 = Math.max(x1, home.getX() + AROUND_HOME);
            z0 = Math.min(z0, home.getZ() - AROUND_HOME);
            z1 = Math.max(z1, home.getZ() + AROUND_HOME);
        }
        zoom = ZOOMS.length - 1;
        while (ZOOMS[zoom] > 2 * u || ZOOMS[zoom] > u && !fits(x1 - x0, z1 - z0)) {
            zoom--;
        }
        final boolean all = fits(x1 - x0, z1 - z0);
        while (!all && ZOOMS[zoom + 1] <= 1.5 * u) {
            zoom++;
        }
        toX = all ? (x0 + x1) / 2 : minecraft.player.getX();
        toZ = all ? (z0 + z1) / 2 : minecraft.player.getZ();
    }

    private boolean fits(double x, double z) {
        return x * scale() <= wide - 110 && z * scale() <= tall - 120;
    }

    private void animate() {
        final long now = Util.getMillis();
        final float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f), ease = 1 - (float) Math.exp(-dt * 11);
        last = now;
        time += dt * Math.min(1, minecraft.options.panoramaSpeed().get());
        if (!placed) {
            placed = true;
            whole();
            camX = toX;
            camZ = toZ;
        }
        camX += (toX - camX) * ease;
        camZ += (toZ - camZ) * ease;
    }

    private void spread() {
        for (Spot spot : spots) {
            spot.x = sx(spot.worldX);
            spot.y = sy(spot.worldZ);
        }
        for (int turn = 0; turn < 16; turn++) {
            for (int i = 0; i < spots.size(); i++) {
                for (int j = i + 1; j < spots.size(); j++) {
                    final Spot a = spots.get(i), b = spots.get(j);
                    final float reachX = (a.made() ? 14 : 34) + (b.made() ? 14 : 34), reachY = (a.made() ? 14 : 30) + (b.made() ? 14 : 30);
                    float dx = (b.x - a.x) / reachX, dy = (b.y - a.y) / reachY, d = Mth.sqrt(dx * dx + dy * dy);
                    if (d < 0.01f) {
                        dx = 0.1f;
                        dy = 0.02f * (j - i);
                        d = Mth.sqrt(dx * dx + dy * dy);
                    }
                    if (d < 1) {
                        final float push = (1 - d) / d * 0.5f;
                        a.x -= dx * push * reachX;
                        a.y -= dy * push * reachY;
                        b.x += dx * push * reachX;
                        b.y += dy * push * reachY;
                    }
                }
            }
        }
    }

    /** Middle of a stone's medallion. */
    private int[] medal(Spot spot, int rank) {
        return spot.made() || real(spot) ? new int[]{Math.round(spot.x), Math.round(spot.y)}
                : new int[]{Math.round(spot.x + (rank - (spot.stones.size() - 1) / 2f) * 18), Math.round(spot.y + 9)};
    }

    // ------------------------------------------------------------------ actions

    private void select(@Nullable Stone stone) {
        typing = null;
        selected = stone == null ? null : stone.key();
        if (stone != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundContent.WAKING_STONE.get(), 1.6f, 0.35f));
            minecraft.getNarrator().sayNow(name(stone).copy().append(". ").append(where(stone)));
        }
    }

    /** Chosen in the list: the map goes to it if it is out of view. */
    private void reach(Stone stone) {
        select(stone);
        final float x = sx(stone.pos().getX()), y = sy(stone.pos().getZ());
        if (x < left + 24 || x > left + wide - 24 || y < top + 30 || y > top + tall - 30) {
            toX = stone.pos().getX();
            toZ = stone.pos().getZ();
        }
    }

    private void leave() {
        final Stone stone = chosen();
        if (stone != null && !stone.goal() && distance(stone) >= 12) {
            PacketDistributor.sendToServer(new WakingMapActionPayload(stone.key(), Optional.empty()));
            onClose();
        }
    }

    private void write() {
        final Stone stone = chosen();
        if (stone != null && typing != null) {
            PacketDistributor.sendToServer(new WakingMapActionPayload(stone.key(), Optional.of(typing.toString())));
            typing = null;
        }
    }

    private void redraw() {
        night = !night;
        MenuConfig.setNightMap(night);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (typing != null && typing.length() < NAME_LENGTH && StringUtil.isAllowedChatCharacter(c)) {
            typing.append(c);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (typing != null) {
            switch (key) {
                case GLFW.GLFW_KEY_ESCAPE -> typing = null;
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> write();
                case GLFW.GLFW_KEY_BACKSPACE -> typing.setLength(Math.max(0, typing.length() - 1));
                default -> {
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            leave();
        } else if ((key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) && !stones.isEmpty()) {
            final Stone now = chosen();
            final int way = key == GLFW.GLFW_KEY_DOWN ? 1 : -1, at = now == null ? way > 0 ? -1 : 0 : stones.indexOf(now);
            reach(stones.get(Math.floorMod(at + way, stones.size())));
            final int row = stones.indexOf(chosen());
            first = Mth.clamp(first, row - fits() + 1, row);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        dragged = false;
        if (button == 0) {
            for (Hit hit : List.copyOf(hits)) {
                if (hit.at(mx(), my())) {
                    hit.action().run();
                    dragged = true;
                    break;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && onSheet()) {
            final double k = minecraft.getWindow().getGuiScale() / (u * scale());
            toX -= dx * k;
            toZ -= dy * k;
            camX = toX;
            camZ = toZ;
            dragged |= Math.abs(dx) + Math.abs(dy) > 0.5;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && !dragged && onSheet()) {
            select(stones.stream().filter(stone -> stone.key().equals(hovered)).findFirst().orElse(null));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!onSheet()) {
            first -= (int) Math.signum(vertical);
            return true;
        }
        final double dx = mx() - left - wide / 2.0, dy = my() - top - tall / 2.0, before = scale();
        zoom = Mth.clamp(zoom + (int) Math.signum(vertical), 0, ZOOMS.length - 1);
        // the point under the mouse does not move
        toX = camX += dx / before - dx / scale();
        toZ = camZ += dy / before - dy / scale();
        return true;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        if (minecraft.player == null) {
            return;
        }
        g = graphics;
        measure();
        size();
        animate();
        hits.clear();
        begin();
        sky(0, 0);
        g.pose().scale(u, u, 1);
        sheet();
        clip(true);
        chart();
        island();
        spread();
        for (Spot spot : spots) {
            place(spot);
        }
        path();
        hover();
        for (Spot spot : spots) {
            for (int i = 0; i < spot.stones.size(); i++) {
                final int[] at = medal(spot, i);
                stone(spot.stones.get(i), at[0], at[1], true);
            }
            label(spot);
        }
        traveller();
        furniture();
        clip(false);
        rod(left - 6);
        rod(left + wide - 3);
        toggle();
        bubble();
        board();
        end();
    }

    private void clip(boolean on) {
        if (on) {
            RenderSystem.enableScissor(left * u, wh - (top + tall - 4) * u, wide * u, (tall - 8) * u);
        } else {
            RenderSystem.disableScissor();
        }
    }

    /** Piece of the atlas, at its size. */
    private void sprite(int x, int y, int from, int row, int wide, int tall) {
        sprite(x, y, wide, tall, from, row, wide, tall);
    }

    private void sprite(float x, float y, float w, float h, int from, int row, int wide, int tall) {
        RenderSystem.setShaderTexture(0, ATLAS);
        JourneyArt.quad(m, x, y, w, h, from / 256f, row / 256f, (from + wide) / 256f, (row + tall) / 256f, 0, 1, 1, 1, 1);
    }

    private void rect(float x, float y, float w, float h, int rgb) {
        rect(x, y, w, h, rgb, 255);
    }

    private void rect(float x, float y, float w, float h, int rgb, int alpha) {
        final BufferBuilder buffer = colors();
        box(buffer, x, y, w, h, rgb, alpha);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private void say(Component text, float x, float y, int color, int shadow, float align) {
        say(text.getVisualOrderText(), x, y + (TITLE.equals(text.getStyle().getFont()) ? 4 : 0), color, shadow, align);
    }

    /** @param shadow -1: none */
    private void say(FormattedCharSequence text, float x, float y, int color, int shadow, float align) {
        final int at = Math.round(x - (font.width(text) - 1) * align), line = Math.round(y);
        if (shadow >= 0) {
            g.drawString(font, text, at + 1, line + 1, 0xFF000000 | shadow, false);
        }
        g.drawString(font, text, at, line, 0xFF000000 | color, false);
        g.flush();
        state();
    }

    private int ink() {
        return night ? 0xFFE296 : INK;
    }

    /** Canvas with worn edges: each column has its own height. */
    private void sheet() {
        final BufferBuilder shadow = colors();
        for (int x = 0; x < wide; x++) {
            box(shadow, left + x + 3, top + fray(x, 0) + 4, 1, tall - fray(x, 0) - fray(x, 1), 0x0A0416, 150);
        }
        BufferUploader.drawWithShader(shadow.buildOrThrow());
        RenderSystem.setShaderTexture(0, night ? NIGHT : CANVAS);
        for (int y = 0; y < tall; y += 256) {
            for (int x = 0; x < wide; x += 256) {
                final int cw = Math.min(256, wide - x), ch = Math.min(256, tall - 8 - y);
                JourneyArt.quad(m, left + x, top + 4 + y, cw, ch, 0, 0, cw / 256f, ch / 256f, 0, 1, 1, 1, 1);
            }
        }
        final BufferBuilder edge = colors();
        final int cloth = night ? 0x1C1138 : 0xD8C9A9, rim = night ? 0x8A5CF0 : 0x8A6A4C;
        for (int x = 0; x < wide; x++) {
            final int a = fray(x, 0), b = fray(x, 1);
            box(edge, left + x, top + a, 1, 4 - a, cloth, 255);
            box(edge, left + x, top + tall - 4, 1, 4 - b, cloth, 255);
            box(edge, left + x, top + a, 1, 1, rim, 255);
            box(edge, left + x, top + tall - b - 1, 1, 1, rim, 255);
        }
        if (!night) {
            for (int i = 0; i < 3; i++) {
                box(edge, left, top + 4, wide, 12 - 4 * i, 0x4A2C1C, 14);
                box(edge, left, top + tall - 16 + 4 * i, wide, 12 - 4 * i, 0x4A2C1C, 14);
            }
        }
        BufferUploader.drawWithShader(edge.buildOrThrow());
    }

    private static int fray(int x, int side) {
        final double a = Math.sin(x * 0.31 + side * 2.1) + Math.sin(x * 0.117 + side) * 1.2 + Math.sin(x * 0.83) * 0.5;
        return Mth.clamp((int) Math.round(1.3 + a * 0.7), 0, 3);
    }

    /** The travelled terrain, one sheet at a time, accurate to the real pixel. */
    private void chart() {
        final double k = ZOOMS[zoom];
        final int side = (int) (WakingChart.SHEET * k);
        final long x0 = Math.round((left + wide / 2.0) * u - camX / WakingChart.CELL * k), y0 = Math.round((top + tall / 2.0) * u - camZ / WakingChart.CELL * k);
        final Map<Long, ResourceLocation> images = WakingChartClient.images(night);
        if (k >= DETAIL) {
            plates(images, k, x0, y0);
        } else images.forEach((sheet, image) -> {
            final long x = x0 + (long) ChunkPos.getX(sheet) * side, y = y0 + (long) ChunkPos.getZ(sheet) * side;
            if (x + side > left * u && y + side > top * u && x < (left + wide) * u && y < (top + tall) * u) {
                // from very far away, four cells per pixel: their average
                minecraft.getTextureManager().getTexture(image).setFilter(k < 1, false);
                RenderSystem.setShaderTexture(0, image);
                JourneyArt.quad(m, x / (float) u, y / (float) u, side / (float) u, side / (float) u, 0, 0, 1, 1, 0, 1, 1, 1, 1);
            }
        });
        // folds of the canvas
        if (!night) {
            final BufferBuilder folds = colors();
            for (int i = 1; i < 3; i++) {
                box(folds, left + wide * i / 3, top, 1, tall, 0x3A2338, 24);
                box(folds, left + wide * i / 3 + 1, top, 1, tall, 0xFFFFFF, 34);
            }
            box(folds, left, top + tall / 2, wide, 1, 0x3A2338, 24);
            box(folds, left, top + tall / 2 + 1, wide, 1, 0xFFFFFF, 34);
            BufferUploader.drawWithShader(folds.buildOrThrow());
        }
    }

    /** The same terrain up close, one pixel per block (asked by the team: the village's detail everywhere); the big cells in the meantime. */
    private void plates(Map<Long, ResourceLocation> images, double k, long x0, long y0) {
        final int side = (int) (WakingDetail.PLATE / WakingChart.CELL * k), per = WakingChart.SHEET * WakingChart.CELL / WakingDetail.PLATE;
        WakingDetailClient.begin(night);
        for (int z = (int) Math.floorDiv(top * u - y0, side); y0 + (long) z * side < (top + tall) * u; z++) {
            for (int x = (int) Math.floorDiv(left * u - x0, side); x0 + (long) x * side < (left + wide) * u; x++) {
                final ResourceLocation near = WakingDetailClient.image(x, z, WakingChartClient::sheet);
                final ResourceLocation image = near != null ? near : images.get(ChunkPos.asLong(Math.floorDiv(x, per), Math.floorDiv(z, per)));
                if (image != null) {
                    final float a = near != null ? 0 : Math.floorMod(x, per) / (float) per, b = near != null ? 0 : Math.floorMod(z, per) / (float) per, part = near != null ? 1 : 1f / per;
                    minecraft.getTextureManager().getTexture(image).setFilter(near != null && k < WakingChart.CELL, false);
                    RenderSystem.setShaderTexture(0, image);
                    JourneyArt.quad(m, (x0 + (long) x * side) / (float) u, (y0 + (long) z * side) / (float) u, side / (float) u, side / (float) u, a, b, a + part, b + part, 0, 1, 1, 1, 1);
                }
            }
        }
        WakingDetailClient.end();
    }

    /** The starting island up close, one pixel per block, as surveyed by {@code tools/make_waking_chart.js}: streets, roofs and airship. */
    private void island() {
        if (!close()) {
            return;
        }
        final double k = ZOOMS[zoom] / WakingChart.CELL;
        final BlockPos from = RiftWorld.ISLAND_ORIGIN;
        final long x = Math.round((left + wide / 2.0) * u + (from.getX() - camX) * k), y = Math.round((top + tall / 2.0) * u + (from.getZ() - camZ) * k);
        final ResourceLocation image = night ? ISLAND_NIGHT : ISLAND_DAY;
        minecraft.getTextureManager().getTexture(image).setFilter(k < 1, false);
        RenderSystem.setShaderTexture(0, image);
        JourneyArt.quad(m, x / (float) u, y / (float) u, (float) (ISLAND_WIDE * k / u), (float) (ISLAND_TALL * k / u), 0, 0, 1, 1, 0, 1, 1, 1, 1);
    }

    /** The real village is visible: its icon and ribbon fade. Not in a world that still has the old one. */
    private boolean close() {
        return ZOOMS[zoom] >= DETAIL && !Districts.all().isEmpty();
    }

    private boolean real(Spot spot) {
        return close() && spot.kind.equals("village");
    }

    private void place(Spot spot) {
        final int[] art = real(spot) ? null : PLACES.get(spot.kind);
        if (art != null) {
            sprite(Math.round(spot.x) - art[1] / 2, Math.round(spot.y) - art[2] + 3, art[0], night ? 188 : 124, art[1], art[2]);
        }
    }

    /** Close enough to see the village street by street. */
    private boolean near() {
        return scale() >= 0.7;
    }

    /** Text readable over the terrain. */
    private void outlined(Component text, int x, int y, int color) {
        final FormattedCharSequence line = text.getVisualOrderText();
        final int at = x - font.width(line) / 2;
        halo(line, at, y);
        say(line, at, y, color, -1, 0);
    }

    /** Outline in the colour of the sheet: the text can also be read over the terrain. */
    private void halo(FormattedCharSequence line, int x, int y) {
        for (int i = 0; i < 9; i++) {
            g.drawString(font, line, x + i % 3 - 1, y + i / 3 - 1, 0xFF000000 | (night ? 0x140A2A : 0xEFE3C8), false);
        }
    }

    /** Tip of the player's marker: their real place, above the stone if they are right next to it. */
    private int[] me() {
        final float x = sx(minecraft.player.getX()), y = sy(minecraft.player.getZ());
        for (Spot spot : spots) {
            for (int i = 0; i < spot.stones.size(); i++) {
                if (distance(spot.stones.get(i)) < 40 && distance(spot.stones.get(i)) * scale() < 20) {
                    final int[] at = medal(spot, i);
                    return new int[]{at[0], at[1] - 8};
                }
            }
        }
        return new int[]{Math.round(x), Math.round(y)};
    }

    /** Dotted line to the chosen stone; to the temple still to be done as long as none is chosen. */
    private void path() {
        for (Spot spot : spots) {
            for (int i = 0; i < spot.stones.size(); i++) {
                if (!(selected == null ? spot.stones.get(i).goal() : spot.stones.get(i).key().equals(selected)) || distance(spot.stones.get(i)) < 12) {
                    continue;
                }
                final int[] to = medal(spot, i), from = me();
                final float dx = to[0] - from[0], dy = to[1] - from[1], length = Mth.sqrt(dx * dx + dy * dy);
                final int count = Math.min(400, (int) (length / 6));
                final BufferBuilder buffer = colors();
                box(buffer, -10, -10, 1, 1, 0, 255);
                for (int n = 2; n < count - 1; n++) {
                    final float t = n / (float) count, shine = (float) Math.pow(Math.max(0, wave(1.6, -n * 0.06)), 4);
                    final int x = Math.round(from[0] + dx * t), y = Math.round(from[1] + dy * t - Mth.sin(t * Mth.PI) * length * 0.08f);
                    box(buffer, x - 1, y - 1, 4, 4, night ? 0x0B0618 : 0x33182E, 255);
                    box(buffer, x, y, 2, 2, mix(night ? 0xFF9CF0 : 0xC2357E, 0xFFFFFF, shine), 255);
                }
                BufferUploader.drawWithShader(buffer.buildOrThrow());
            }
        }
    }

    private void hover() {
        hovered = null;
        if (!onSheet()) {
            return;
        }
        double best = 100;
        for (Spot spot : spots) {
            for (int i = 0; i < spot.stones.size(); i++) {
                final int[] at = medal(spot, i);
                final double d = Math.pow(mx() - at[0], 2) + Math.pow(my() - at[1], 2);
                if (d < best) {
                    best = d;
                    hovered = spot.stones.get(i).key();
                }
            }
        }
    }

    private void stone(Stone stone, int x, int y, boolean onMap) {
        final boolean on = onMap && stone.key().equals(selected), over = onMap && stone.key().equals(hovered);
        if (on) {
            sprite(x - 11, y - 11, 68, 0, 23, 23);
        }
        if (stone.goal()) { // the temple still to be done: its flame, between four corners that beat
            if (onMap && !on) {
                final int reach = 9 + Math.round(wave(1.6, 0));
                for (int i = 0; i < 4; i++) {
                    final int right = i % 2, low = i / 2, cx = right == 0 ? x - reach : x + reach, cy = low == 0 ? y - reach : y + reach;
                    rect(cx - 1 - 3 * right, cy - 1, 6, 3, WOOD);
                    rect(cx - 1, cy - 1 - 3 * low, 3, 6, WOOD);
                    rect(cx - 3 * right, cy, 4, 1, 0xFFB03A);
                    rect(cx, cy - 3 * low, 1, 4, 0xFFB03A);
                }
            }
            sprite(x - 8, y - 8, on || over ? 166 : 148, 0, 17, 17);
            return;
        }
        sprite(x - 8, y - 8, (stone.key().startsWith(MADE) ? 17 : 0) + (on || over ? 34 : 0), 0, 17, 17);
    }

    private void label(Spot spot) {
        final int x = Math.round(spot.x);
        if (spot.made() || real(spot)) {
            outlined(name(spot.stones.getFirst()), x, Math.round(spot.y) + 11, night ? 0xFFFFFF : INK);
            return;
        }
        final Component text = title(Component.translatable("journey.therift.place." + (spot.kind.equals("reef") ? "reefs" : spot.kind)));
        final int half = (font.width(text) + 12) / 2, y = Math.round(spot.y) + 20, from = night ? 24 : 0;
        sprite(x - half - 6, y, from, 24, 10, 15);
        sprite(x - half + 4, y, 2 * half - 8, 15, from + 10, 24, 1, 15);
        sprite(x + half - 4, y, from + 11, 24, 10, 15);
        say(text, x + 0.5f, y + 2, 0xFFE9B8, 0x33184E, 0.5f);
    }

    private void traveller() {
        final int[] at = me();
        sprite(at[0] - 5, at[1] - 15, 96, 0, 12, 16);
        PlayerFaceRenderer.draw(g, minecraft.player.getSkin(), at[0] - 3, at[1] - 13, 8);
        g.flush();
        state();
    }

    /** Title, compass rose, scale. */
    private void furniture() {
        final Component name = title(Component.translatable("waking.therift.title"));
        final int line = night ? 0x8A5CF0 : 0x9B6A7A, wideName = font.width(name);
        halo(name.getVisualOrderText(), left + 22, top + 14);
        say(name, left + 22, top + 10, ink(), night ? 0x140A2A : -1, 0);
        rect(left + 22, top + 27, wideName, 1, line);
        rect(left + 22, top + 29, wideName * 0.66f, 1, line);
        final int rx = left + wide - 50, ry = top + tall - 50;
        if (wide >= 300 && tall >= 240 && !near()) { // small window, or close-up view: the room goes to the terrain
            sprite(rx - 31, ry - 31, 0, 48, 63, 63);
            say(title(Component.translatable("waking.therift.north")), rx + 1, ry - 45, ink(), -1, 0.5f);
        }
        // scale: the round number that fits in 60 pixels
        int blocks = 50;
        for (int step : new int[]{100, 200, 500, 1000, 2000, 5000}) {
            if (step * scale() <= 72) {
                blocks = step;
            }
        }
        final float part = (float) (blocks * scale() / 4), x = left + 22, y = top + tall - 22;
        rect(x - 1, y, part * 4 + 2, 4, 0x33182E);
        for (int i = 0; i < 4; i++) {
            rect(x + i * part, y + 1, part, 2, i % 2 == 1 ? 0xF3CF7A : night ? 0x8A5CF0 : 0x6B3F5C);
        }
        final Component length = Component.translatable("waking.therift.blocks", blocks);
        outlined(length, (int) x + font.width(length) / 2, (int) y - 11, night ? 0xCDB4F4 : 0x6B4A5A);
        if (known() == 0) {
            float ty = top + tall * 0.2f;
            for (var row : font.split(Component.translatable("waking.therift.empty"), (int) (wide * 0.7f))) {
                for (int i = 0; i < 9; i++) { // the terrain passes underneath
                    say(row, left + wide / 2f + i % 3 - 1, ty + i / 3 - 1, night ? 0x140A2A : 0xE9DCC0, -1, 0.5f);
                }
                say(row, left + wide / 2f, ty, ink(), -1, 0.5f);
                ty += 11;
            }
        }
    }

    private void rod(int x) {
        final int y0 = top - 8, y1 = top + tall + 8;
        for (int y = y0 + 12; y < y1 - 12; y += 38) {
            sprite(x - 1, y, 80, 48, 13, Math.min(38, y1 - 12 - y));
        }
        sprite(x - 2, y0, 64, 48, 13, 14);
        sprite(x - 2, y1 - 14, 64, 48, 13, 14);
    }

    /** Switches from one drawing to the other; shows or hides the compass map. */
    private void toggle() {
        final int x = left + wide - 34, y = top + 9;
        key(x, y, this::redraw, night ? "waking.therift.to_canvas" : "waking.therift.to_night");
        sprite(x + 6, y + 6, night ? 116 : 132, 0, 9, 9);
        final boolean shown = MenuConfig.compass();
        key(x - 24, y, () -> {
            click();
            MenuConfig.setCompass(!shown);
        }, shown ? "waking.therift.hide_compass" : "waking.therift.show_compass");
        WakingCompass.icon(m, x - 18, y + 6);
        if (!shown) { // crossed out: hidden
            for (int i = 0; i < 9; i++) {
                rect(x - 18 + i, y + 14 - i, 1, 1, 0xB0202E);
            }
        }
    }

    /** Brass button, and what it does when hovered. */
    private void key(int x, int y, Runnable action, String about) {
        final Hit hit = new Hit(x, y, 21, 21, action);
        hits.add(hit);
        final boolean over = hit.at(mx(), my());
        brass(x, y, 21, 21, over);
        if (over) {
            hovered = null;
            final Component text = Component.translatable(about);
            card(x + 21 - font.width(text) - 12, y + 24, font.width(text) + 12, 17);
            say(text, x + 21 - font.width(text) - 6, y + 29, 0x3A1F30, -1, 0);
        }
    }

    private void brass(float x, float y, float w, float h, boolean over) {
        rect(x, y, w, h, WOOD);
        rect(x + 1, y + 1, w - 2, h - 2, COPPER);
        rect(x + 1, y + 1, w - 2, 1, 0xFFF0C0);
        rect(x + 1, y + 1, 1, h - 2, 0xF3CF7A);
        rect(x + 3, y + 3, w - 6, h - 6, over ? 0xF0C878 : 0xD9A550);
        rect(x + 3, y + 3, w - 6, (h - 6) * 0.4f, over ? 0xFFE09A : 0xE8BC6C);
        rect(x + 1, y + h - 2, w - 2, 1, 0x6E4220);
    }

    private void card(float x, float y, float w, float h) {
        rect(x + 2, y + 2, w, h, 0x0A0416, 120);
        rect(x, y, w, h, WOOD);
        rect(x + 1, y + 1, w - 2, h - 2, COPPER);
        rect(x + 2, y + 2, w - 4, h - 4, 0xF6E8C6);
    }

    /** Name of the hovered stone. */
    private void bubble() {
        for (Spot spot : spots) {
            for (int i = 0; i < spot.stones.size(); i++) {
                final Stone stone = spot.stones.get(i);
                if (!stone.key().equals(hovered)) {
                    continue;
                }
                final Component name = name(stone), far = where(stone);
                final int w = Math.max(font.width(name), font.width(far)) + 14, h = 28;
                final int[] at = medal(spot, i);
                final int x = Mth.clamp(at[0] - w / 2, left + 8, Math.max(left + 8, left + wide - w - 8)), y = at[1] - 14 - h < top + 6 ? at[1] + 14 : at[1] - 14 - h;
                card(x, y, w, h);
                say(name, x + 7, y + 5, 0x3A1F30, -1, 0);
                say(far, x + 7, y + 15, 0x86647A, -1, 0);
            }
        }
    }

    // ------------------------------------------------------------------ list

    private long known() {
        return stones.stream().filter(stone -> !stone.goal()).count();
    }

    private int fits() {
        return Math.max(1, (h - 20 - 30 - 88) / ROW);
    }

    private void board() {
        final int x = w - BOARD - 14, y = 10, tall = h - 20;
        rect(x + 3, y + 4, BOARD, tall, 0x0A0416, 150);
        for (int j = 0; j < tall; j += 72) {
            final int part = Math.min(72, tall - j);
            sprite(x, y + j, 112, 48, 144, part);
            sprite(x + 144, y + j, 112, 48, BOARD - 144, part);
        }
        for (int i = 0; i < 2; i++) {
            final boolean far = i == 1;
            rect(x, far ? y + tall - 1 : y, BOARD, 1, WOOD);
            rect(far ? x + BOARD - 1 : x, y, 1, tall, WOOD);
            rect(x + 1, far ? y + tall - 3 : y + 1, BOARD - 2, 2, COPPER);
            rect(far ? x + BOARD - 3 : x + 1, y + 1, 2, tall - 2, COPPER);
        }
        rect(x + 1, y + 1, BOARD - 2, 1, 0xF3CF7A);
        rect(x + 1, y + 1, 1, tall - 2, 0xF3CF7A);
        rect(x + 3, y + 3, BOARD - 6, 1, WOOD);
        for (int i = 0; i < 4; i++) {
            sprite(x + i % 2 * (BOARD - 9), y + i / 2 * (tall - 9), 96, 48, 9, 9);
        }
        say(title(Component.translatable("waking.therift.list")), x + 14, y + 8, 0xFFE296, WOOD, 0);
        say(Component.literal(Long.toString(known())), x + BOARD - 14, y + 13, 0xC9A88A, -1, 1);
        final int fits = fits();
        first = Mth.clamp(first, 0, Math.max(0, stones.size() - fits));
        for (int i = first; i < Math.min(stones.size(), first + fits); i++) {
            row(stones.get(i), x + 9, y + 30 + (i - first) * ROW);
        }
        if (stones.size() > fits) {
            final int all = fits * ROW - 3;
            rect(x + BOARD - 7, y + 30, 2, all, WOOD);
            rect(x + BOARD - 7, y + 30 + all * first / (float) stones.size(), 2, all * fits / (float) stones.size(), 0xF3CF7A);
        }
        foot(x, y + tall - 80);
    }

    private void row(Stone stone, int x, int y) {
        final int w = BOARD - 18;
        final Hit hit = new Hit(x, y, w, 28, () -> reach(stone));
        hits.add(hit);
        final boolean on = stone.key().equals(selected), over = hit.at(mx(), my()) || stone.key().equals(hovered);
        rect(x, y, w, 28, on ? 0xC2357E : WOOD);
        rect(x + 1, y + 1, w - 2, 26, on || over ? 0xF6E8C6 : 0xD9C8A4);
        rect(x + 1, y + 26, w - 2, 1, 0xB89E74);
        stone(stone, x + 13, y + 13, false);
        fitted(name(stone), x + 25, y + 5, w - 29, 0x3A1F30, -1);
        say(where(stone), x + 25, y + 16, 0x86647A, -1, 0);
        if (stone.home()) {
            final Component tag = Component.translatable("waking.therift.wake");
            if (font.width(tag) + font.width(where(stone)) + 36 < w) {
                say(tag, x + w - 5, y + 16, 0xC05A10, -1, 1);
            }
        }
    }

    /** Text cut if it is too long. */
    private void fitted(Component text, int x, int y, int room, int color, int shadow) {
        say(font.width(text) <= room ? text : Component.literal(font.substrByWidth(text, room - font.width("...")).getString() + "..."), x, y, color, shadow, 0);
    }

    private void foot(int x, int y) {
        rect(x + 9, y, BOARD - 18, 1, COPPER);
        final Stone stone = chosen();
        if (stone == null) {
            if (stones.isEmpty()) {
                return;
            }
            int ty = y + 10;
            for (String key : new String[]{"waking.therift.pick", "waking.therift.hint"}) {
                for (var line : font.split(Component.translatable(key), BOARD - 28)) {
                    say(line, x + 14, ty, 0xC9A88A, WOOD, 0);
                    ty += 10;
                }
                ty += 4;
            }
            return;
        }
        if (typing != null) {
            rect(x + 10, y + 7, BOARD - 20, 17, 0xF3CF7A);
            rect(x + 11, y + 8, BOARD - 22, 15, WOOD);
            final String shown = font.plainSubstrByWidth(typing.toString(), BOARD - 36, true) + (Util.getMillis() / 500 % 2 == 0 ? "_" : "");
            say(Component.literal(shown), x + 15, y + 12, 0xFFFFFF, -1, 0);
        } else {
            fitted(name(stone), x + 14, y + 8, BOARD - 28, 0xFFF2D6, WOOD);
            say(Component.translatable("waking.therift.at", stone.pos().getX(), stone.pos().getY(), stone.pos().getZ()), x + 14, y + 20, 0xC9A88A, WOOD, 0);
        }
        if (stone.goal()) {
            int ty = y + 42;
            for (var line : font.split(Component.translatable("waking.therift.on_foot"), BOARD - 28)) {
                say(line, x + 14, ty, 0xC9A88A, WOOD, 0);
                ty += 10;
            }
            return;
        }
        int half = 0;
        if (stone.mine()) {
            final Component label = title(Component.translatable(typing == null ? "waking.therift.rename" : "waking.therift.write"));
            half = font.width(label) + 16;
            button(label, x + BOARD - 11 - half, y + 40, half, true, () -> {
                click();
                if (typing == null) {
                    typing = new StringBuilder(stone.name());
                } else {
                    write();
                }
            });
            half += 3;
        }
        button(title(Component.translatable("waking.therift.go")), x + 11, y + 40, BOARD - 22 - half, distance(stone) >= 12 && typing == null, this::leave);
    }

    private void button(Component label, int x, int y, int w, boolean on, Runnable action) {
        final Hit hit = new Hit(x, y, w, 26, action);
        if (on) {
            hits.add(hit);
            brass(x, y, w, 26, hit.at(mx(), my()));
        } else {
            rect(x, y, w, 26, WOOD);
            rect(x + 1, y + 1, w - 2, 24, 0x6B4A44);
            rect(x + 3, y + 3, w - 6, 20, 0x5A3C40);
        }
        say(label, x + w / 2f, y + 6, on ? 0x3A1A28 : 0x8E6E68, -1, 0.5f);
    }
}
