package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.MenuConfig;
import team.useless.therift.dimension.client.Districts;
import team.useless.therift.dimension.respawn.WakingChart;
import team.useless.therift.dimension.respawn.WakingDetail;
import team.useless.therift.dimension.respawn.WakingMapItem;
import team.useless.therift.dimension.respawn.WakingMapPayload.Stone;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * The waking map as a compass, at the top right, as long as it is carried (asked by the team, 29 December 2026): the same terrain as {@link WakingMapScreen},
 * in a brass dial that turns with the look. Ahead is always up. The dial comes from {@code blockbench/items/waking_map/waking_compass.bbmodel}.
 * <p> Everything is in big pixels ({@code u} real pixels), like the large map: Minecraft's interface size changes nothing.
 */
public final class WakingCompass {
    private static final ResourceLocation DIAL = TheRift.id("textures/gui/waking_map/compass.png");
    private static final int DIAL_WIDE = 128, DIAL_TALL = 96, SIZE = 80, TALL = 88, MIDDLE = 48, RIGHT = 5, TOP = 3;
    /** Radius of the glass and of the ring, in big pixels; blocks shown from the middle to the edge. */
    private static final float GLASS = 32, RING = 36, REACH = 76;
    /** Stones too far for the glass, shown on its edge: how many, and how far. */
    private static final int FAR_STONES = 5, FAR = 1500;
    private static final int CORNERS = 64;
    /** The terrain shown is requested again at this pace: it fills in as you walk. */
    private static final long AGAIN = 3000;

    private static List<Stone> stones = List.of();
    @Nullable
    private static ClientLevel stonesOf, level;
    private static long asked;
    private static float cos, sin;
    private static Matrix4f m;

    private WakingCompass() {
    }

    static void receive(List<Stone> list) {
        stones = list;
        stonesOf = Minecraft.getInstance().level;
    }

    /** Width taken at the top right, in interface pixels; 0: nothing is shown. */
    public static float width() {
        final Minecraft mc = Minecraft.getInstance();
        return isShown(mc) ? (SIZE + RIGHT) * unit(mc) / (float) mc.getWindow().getGuiScale() : 0;
    }

    public static float height() {
        final Minecraft mc = Minecraft.getInstance();
        return (TALL + TOP) * unit(mc) / (float) mc.getWindow().getGuiScale();
    }

    private static boolean isShown(Minecraft mc) {
        return mc.player != null && mc.level != null && MenuConfig.compass() && !mc.player.isSpectator() && !mc.getDebugOverlay().showDebugScreen()
                && !(mc.screen instanceof FrameScreen) && WakingMapItem.carries(mc.player);
    }

    private static int unit(Minecraft mc) {
        return Math.max(1, Math.round(3 * Math.min(mc.getWindow().getWidth() / FrameScreen.W, mc.getWindow().getHeight() / FrameScreen.H)));
    }

    /** Small compass of a button. */
    static void icon(Matrix4f matrix, int x, int y) {
        RenderSystem.setShaderTexture(0, DIAL);
        JourneyArt.quad(matrix, x, y, 9, 9, 112f / DIAL_WIDE, 16f / DIAL_TALL, 121f / DIAL_WIDE, 25f / DIAL_TALL, 0, 1, 1, 1, 1);
    }

    public static void draw(GuiGraphics g, float partial) {
        final Minecraft mc = Minecraft.getInstance();
        if (!isShown(mc)) {
            return;
        }
        if (level != mc.level) {
            level = mc.level;
            WakingChartClient.open();
        }
        // on board a ship, a seat is stored elsewhere in the world
        final Vec3 at = TheRift.worldPosition.apply(mc.level, mc.player.getPosition(partial));
        final float yaw = (mc.gameRenderer.getMainCamera().getYRot() + (mc.options.getCameraType().isMirrored() ? 180 : 0)) * Mth.DEG_TO_RAD;
        cos = Mth.cos(yaw);
        sin = Mth.sin(yaw);
        final int u = unit(mc);
        final float gui = (float) mc.getWindow().getGuiScale();
        g.flush();
        g.pose().pushPose();
        g.pose().scale(u / gui, u / gui, 1);
        g.pose().translate(mc.getWindow().getWidth() / (float) u - RIGHT - SIZE / 2f, TOP + MIDDLE, 0);
        m = g.pose().last().pose();
        FrameScreen.state();
        final boolean night = MenuConfig.nightMap();
        RenderSystem.setShaderTexture(0, night ? WakingMapScreen.NIGHT : WakingMapScreen.CANVAS);
        disc(0, 0, -REACH, -REACH, REACH, REACH, 0, 0, GLASS / 128, true);
        ground(mc, at, night);
        for (Stone stone : near(mc, at)) {
            stone(stone, at);
        }
        sprite(-4.5f, -6, 112, 0, 9, 10);
        sprite(-SIZE / 2f, -MIDDLE, 0, 0, SIZE, TALL);
        cardinal(0, -1, "north", 96);
        cardinal(1, 0, "east", 80);
        cardinal(0, 1, "south", 80);
        cardinal(-1, 0, "west", 80);
        g.pose().popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    // ------------------------------------------------------------------ terrain

    private static void ground(Minecraft mc, Vec3 at, boolean night) {
        final long now = Util.getMillis();
        if (now - asked > AGAIN) {
            asked = now;
            WakingDetailClient.again();
        }
        final Map<Long, ResourceLocation> images = WakingChartClient.images(night);
        final int sheet = WakingChart.SHEET * WakingChart.CELL, per = sheet / WakingDetail.PLATE, side = WakingDetail.PLATE;
        WakingDetailClient.begin(night);
        for (int z = Mth.floor((at.z - REACH) / side); z * side < at.z + REACH; z++) {
            for (int x = Mth.floor((at.x - REACH) / side); x * side < at.x + REACH; x++) {
                final ResourceLocation near = WakingDetailClient.image(x, z, WakingChartClient::sheet);
                final int sx = Math.floorDiv(x, per), sz = Math.floorDiv(z, per);
                final ResourceLocation image = near != null ? near : images.get(ChunkPos.asLong(sx, sz));
                if (image != null) {
                    mc.getTextureManager().getTexture(image).setFilter(near != null, false);
                    RenderSystem.setShaderTexture(0, image);
                    final int size = near != null ? side : sheet;
                    disc(at.x, at.z, x * side, z * side, (x + 1) * side, (z + 1) * side, near != null ? x * side : sx * sheet, near != null ? z * side : sz * sheet, size, false);
                }
            }
        }
        WakingDetailClient.end();
        if (RiftWorld.isRift(mc.level) && !Districts.all().isEmpty()) {
            // the starting island, as on the large map
            final BlockPos from = RiftWorld.ISLAND_ORIGIN;
            final ResourceLocation island = night ? WakingMapScreen.ISLAND_NIGHT : WakingMapScreen.ISLAND_DAY;
            mc.getTextureManager().getTexture(island).setFilter(true, false);
            RenderSystem.setShaderTexture(0, island);
            final int x1 = from.getX() + WakingMapScreen.ISLAND_WIDE, z1 = from.getZ() + WakingMapScreen.ISLAND_TALL;
            piece(at.x, at.z, from.getX(), from.getZ(), x1, z1, from.getX(), from.getZ(), WakingMapScreen.ISLAND_WIDE, WakingMapScreen.ISLAND_TALL);
        }
    }

    /**
     * @param still image laid on the glass, which does not turn; {@code size} is then the share of the image from the middle
     * to the edge
     */
    private static void disc(double cx, double cz, double x0, double z0, double x1, double z1, double u0, double v0, float size, boolean still) {
        if (!still) {
            piece(cx, cz, x0, z0, x1, z1, u0, v0, size, size);
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = CORNERS; i > 0; i--) {
            final float a = i * Mth.TWO_PI / CORNERS, x = Mth.cos(a), y = Mth.sin(a);
            buffer.addVertex(m, x * GLASS, y * GLASS, 0).setUv(0.5f + x * size, 0.5f + y * size).setColor(1f, 1f, 1f, 1f);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /**
     * The part of a ground image that falls under the glass: the circle, cut by the rectangle, then turned with the
     * look.
     */
    private static void piece(double cx, double cz, double x0, double z0, double x1, double z1, double u0, double v0, float wide, float tall) {
        double[] shape = new double[CORNERS * 2];
        for (int i = 0; i < CORNERS; i++) {
            shape[i * 2] = cx + Math.cos(i * Math.PI * 2 / CORNERS) * REACH;
            shape[i * 2 + 1] = cz + Math.sin(i * Math.PI * 2 / CORNERS) * REACH;
        }
        shape = cut(cut(cut(cut(shape, 0, x0, 1), 0, x1, -1), 1, z0, 1), 1, z1, -1);
        if (shape.length < 6) {
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_TEX_COLOR);
        final float k = GLASS / REACH;
        for (int i = shape.length - 2; i >= 0; i -= 2) {
            final float dx = (float) (shape[i] - cx), dz = (float) (shape[i + 1] - cz);
            buffer.addVertex(m, turnX(dx, dz) * k, turnY(dx, dz) * k, 0).setUv((float) (shape[i] - u0) / wide, (float) (shape[i + 1] - v0) / tall).setColor(1f, 1f, 1f, 1f);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Keeps the part of a convex shape on the right side of the line. */
    private static double[] cut(double[] shape, int axis, double line, int side) {
        final double[] out = new double[shape.length + 4];
        int n = 0;
        for (int i = 0; i < shape.length; i += 2) {
            final int j = (i + 2) % shape.length;
            final double a = (shape[i + axis] - line) * side, b = (shape[j + axis] - line) * side;
            if (a >= 0) {
                out[n++] = shape[i];
                out[n++] = shape[i + 1];
            }
            if (a >= 0 != b >= 0) {
                final double t = a / (a - b);
                out[n++] = Mth.lerp(t, shape[i], shape[j]);
                out[n++] = Mth.lerp(t, shape[i + 1], shape[j + 1]);
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    private static float turnX(float dx, float dz) {
        return -cos * dx - sin * dz;
    }

    private static float turnY(float dx, float dz) {
        return sin * dx - cos * dz;
    }

    // ------------------------------------------------------------------ markers

    /**
     * Under the glass, all of them; farther away, the player's own stone, the temple to be done and the nearest ones. The nearest are drawn
     * last.
     */
    private static List<Stone> near(Minecraft mc, Vec3 at) {
        if (stonesOf != mc.level) {
            return List.of();
        }
        final List<Stone> sorted = stones.stream().filter(stone -> stone.home() || stone.goal() || far(stone, at) < FAR).sorted(Comparator.comparingDouble(stone -> far(stone, at))).toList();
        final long inside = sorted.stream().filter(stone -> far(stone, at) < REACH).count();
        return java.util.stream.IntStream.range(0, sorted.size()).filter(i -> i < inside + FAR_STONES || sorted.get(i).home() || sorted.get(i).goal()).mapToObj(sorted::get).toList().reversed();
    }

    private static double far(Stone stone, Vec3 at) {
        return Math.hypot(stone.pos().getX() + 0.5 - at.x, stone.pos().getZ() + 0.5 - at.z);
    }

    private static void stone(Stone stone, Vec3 at) {
        final float dx = (float) (stone.pos().getX() + 0.5 - at.x), dz = (float) (stone.pos().getZ() + 0.5 - at.z), d = Mth.sqrt(dx * dx + dz * dz);
        final int from = stone.key().startsWith(WakingMapScreen.MADE) ? 96 : 80;
        final boolean out = d > REACH * 0.84f;
        final float k = out ? (GLASS - (stone.goal() ? 6 : 4.5f)) / d : GLASS / REACH, x = turnX(dx, dz) * k, y = turnY(dx, dz) * k;
        if (stone.goal()) { // the temple still to be done
            sprite(x - 5.5f, y - 5.5f, 112, 32, 11, 11);
        } else if (out) {
            sprite(x - 3.5f, y - 3.5f, from, stone.home() ? 56 : 48, 7, 7);
        } else {
            sprite(x - 5.5f, y - 5.5f, from, stone.home() ? 32 : 16, 11, 11);
        }
    }

    private static void cardinal(int dx, int dz, String way, int from) {
        final float x = snap(turnX(dx, dz) * RING), y = snap(turnY(dx, dz) * RING);
        sprite(x - 6.5f, y - 6.5f, from, 0, 13, 13);
        final int letter = Math.max(0, "NSEOW".indexOf(I18n.get("waking.therift." + way)));
        sprite(x - 2.5f, y - 2.5f, 80 + 6 * letter, 72, 5, 5);
    }

    /** At the real pixel: the letter stays sharp while it turns. */
    private static float snap(float v) {
        final int u = unit(Minecraft.getInstance());
        return Math.round(v * u) / (float) u;
    }

    private static void sprite(float x, float y, int from, int row, int wide, int tall) {
        RenderSystem.setShaderTexture(0, DIAL);
        JourneyArt.quad(m, x, y, wide, tall, from / (float) DIAL_WIDE, row / (float) DIAL_TALL, (from + wide) / (float) DIAL_WIDE, (row + tall) / (float) DIAL_TALL, 0, 1, 1, 1, 1);
    }
}
