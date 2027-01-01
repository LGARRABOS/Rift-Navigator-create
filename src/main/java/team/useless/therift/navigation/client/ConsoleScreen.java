package team.useless.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;
import team.useless.therift.navigation.content.ConsoleMenu;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.network.ConsoleActionPayload;
import team.useless.therift.navigation.network.ConsoleViewPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Screen of the navigation console, in the style of Create's screens.
 * <ul>
 * <li>on the left, the radar: ship in the centre (heading arrow), cardinal points, numbered distance circles, named
 * anchors, dotted line to the target; scroll wheel to zoom, click to choose;</li>
 * <li>on the right, the target's sheet (distance, direction relative to the heading, cost, state) and the list of
 * anchors;</li>
 * <li>below the radar, the legend, the anchors of other dimensions and the state of the generator;</li>
 * <li>in the footer, the cells and the rotation, and the buttons Forget and Charge (or Cancel while charging).</li>
 * </ul> All the rules stay on the server.
 */
public class ConsoleScreen extends AbstractSimiContainerScreen<ConsoleMenu> {

    private static final int WIDTH = 340;
    private static final int HEIGHT = 236;
    /** Radar: square on the left. */
    private static final int RADAR_X = 14;
    private static final int RADAR_Y = 22;
    private static final int RADAR_SIZE = 130;
    /** Right column: details card then list. */
    private static final int COL_X = RADAR_X + RADAR_SIZE + 8;
    private static final int COL_W = WIDTH - COL_X - 14;
    private static final int CARD_Y = 22;
    private static final int LIST_Y = 102;
    private static final int ROWS = 7;
    private static final int ROW_H = 14;
    /** Below the radar: legend, other dimensions, state of the generator. */
    private static final int LEGEND_Y = RADAR_Y + RADAR_SIZE + 5;
    private static final int DIMS_Y = LEGEND_Y + 11;
    private static final int STATE_Y = DIMS_Y + 14;
    private static final int FOOTER_Y = HEIGHT - CreateStyle.FOOTER_H;
    /** Radar radii (in blocks) offered by the scroll wheel. */
    /** Fleet tab: docking state and daughter ships, in place of the sheet and the list of anchors. */
    private static final int FLEET_Y = CARD_Y + 40;
    private static final int FLEET_ROW_H = 19;
    private static final int FLEET_ROWS = 7;

    private static boolean fleetTab;

    private static final int[] RANGES = {32, 64, 128, 256, 512, 1024, 2048, 4096, 8192, 16384};
    private static final int DOT = 2;

    private ConsoleViewPayload view;
    private int page;
    private int refreshTimer;
    private int shownCharge = -1;
    private boolean shownCharging;
    /** Selected anchor, updated at once on click (without waiting for the server's answer). */
    @Nullable
    private UUID selected;
    /** Index in {@link #RANGES}; -1 as long as the zoom has not been fitted to the anchors. */
    private int range = -1;

    public ConsoleScreen(ConsoleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.view = new ConsoleViewPayload(menu.pos(), "...", "", "", 0, 0, 0f, null, List.of(), "", "", List.of(), 0);
    }

    public BlockPos pos() {
        return menu.pos();
    }

    void update(ConsoleViewPayload view) {
        this.view = view;
        this.selected = view.selected();
        if (range < 0) {
            fitRange();
        }
        rebuildWidgets();
    }

    private void send(ConsoleActionPayload.Action action, @Nullable UUID anchor) {
        PacketDistributor.sendToServer(new ConsoleActionPayload(menu.pos(), action, anchor));
    }

    /** Reason that prevents jumping to this anchor, taking the cells in place into account; empty if possible. */
    private String status(ConsoleViewPayload.Entry e) {
        if (!e.status().isEmpty()) {
            return e.status();
        }
        return e.cost() > menu.cells() ? "status.therift.not_enough_charge" : "";
    }

    @Nullable
    private ConsoleViewPayload.Entry selectedEntry() {
        for (ConsoleViewPayload.Entry e : view.anchors()) {
            if (e.id().equals(selected)) {
                return e;
            }
        }
        return null;
    }

    private int pages() {
        return Math.max(1, (view.anchors().size() + ROWS - 1) / ROWS);
    }

    @Override
    protected void init() {
        setWindowSize(WIDTH, HEIGHT);
        // Room for the 3D preview of the console on the right.
        setWindowOffset(-20, 0);
        super.init();
        clearWidgets();
        shownCharge = menu.cells();
        shownCharging = menu.charging();
        page = Math.min(page, pages() - 1);

        if (pages() > 1) {
            final IconButton prev = new IconButton(leftPos + COL_X + COL_W - 36, topPos + LIST_Y - 16, AllIcons.I_CONFIG_PREV);
            prev.withCallback(() -> {
                page = (page + pages() - 1) % pages();
                rebuildWidgets();
            });
            final IconButton next = new IconButton(leftPos + COL_X + COL_W - 18, topPos + LIST_Y - 16, AllIcons.I_CONFIG_NEXT);
            next.withCallback(() -> {
                page = (page + 1) % pages();
                rebuildWidgets();
            });
            addRenderableWidget(prev);
            addRenderableWidget(next);
        }

        final int by = topPos + FOOTER_Y + 4;
        final IconButton tab = new IconButton(leftPos + WIDTH - 72, by, fleetTab ? AllIcons.I_TARGET : AllIcons.I_ATTACHED);
        tab.withCallback(() -> {
            fleetTab = !fleetTab;
            rebuildWidgets();
        });
        tab.setToolTip(Component.translatable(fleetTab ? "gui.therift.console.tab_anchors"
                : "gui.therift.console.tab_fleet"));
        addRenderableWidget(tab);
        if (fleetTab) {
            initFleet();
        }

        final ConsoleViewPayload.Entry target = selectedEntry();
        final IconButton forget = new IconButton(leftPos + WIDTH - 50, by, AllIcons.I_TRASH);
        forget.withCallback(() -> {
            if (this.selected != null) {
                send(ConsoleActionPayload.Action.FORGET, this.selected);
            }
        });
        forget.active = target != null;
        forget.visible = !fleetTab;
        forget.setToolTip(Component.translatable("gui.therift.console.forget"));
        addRenderableWidget(forget);

        if (menu.charging()) {
            final IconButton cancel = new IconButton(leftPos + WIDTH - 28, by, AllIcons.I_STOP);
            cancel.withCallback(() -> send(ConsoleActionPayload.Action.CANCEL, null));
            cancel.setToolTip(Component.translatable("gui.therift.console.cancel"));
            addRenderableWidget(cancel);
            return;
        }
        final IconButton jump = new IconButton(leftPos + WIDTH - 28, by, AllIcons.I_CONFIRM);
        jump.withCallback(() -> {
            if (this.selected != null) {
                send(ConsoleActionPayload.Action.JUMP, this.selected);
            }
        });
        jump.active = target != null && status(target).isEmpty() && view.shipProblem().isEmpty() && view.cooldown() == 0;
        jump.green = jump.active;
        jump.setToolTip(target == null ? Component.translatable("gui.therift.console.jump")
                : Component.translatable("gui.therift.console.jump_to", target.name()));
        if (target != null) {
            jump.getToolTip().add(jump.active
                    ? Component.translatable("gui.therift.console.jump_tooltip", target.energy(), target.cost())
                            .withStyle(ChatFormatting.GRAY)
                    : blockingReason(target).copy().withStyle(ChatFormatting.RED));
        }
        addRenderableWidget(jump);
    }

    /** Buttons of the fleet rows: recall and unlink (linked ship), link (docked ship not linked). */
    private void initFleet() {
        final List<ConsoleViewPayload.Member> fleet = view.fleet();
        for (int i = 0; i < Math.min(FLEET_ROWS, fleet.size()); i++) {
            final ConsoleViewPayload.Member m = fleet.get(i);
            final int ry = topPos + FLEET_Y + i * FLEET_ROW_H;
            final int rx = leftPos + COL_X + COL_W - 19;
            if (!m.linked()) {
                final IconButton link = new IconButton(rx, ry, AllIcons.I_ADD);
                link.withCallback(() -> send(ConsoleActionPayload.Action.LINK, m.id()));
                link.setToolTip(Component.translatable("gui.therift.console.fleet_link", m.name()));
                addRenderableWidget(link);
                continue;
            }
            final IconButton unlink = new IconButton(rx, ry, AllIcons.I_TRASH);
            unlink.withCallback(() -> send(ConsoleActionPayload.Action.UNLINK, m.id()));
            unlink.setToolTip(Component.translatable("gui.therift.console.fleet_unlink", m.name()));
            addRenderableWidget(unlink);
            final IconButton recall = new IconButton(rx - 19, ry, AllIcons.I_MOVE_PLACE_RETURNED);
            recall.withCallback(() -> send(ConsoleActionPayload.Action.RECALL, m.id()));
            recall.active = !"docked".equals(m.state());
            recall.green = recall.active;
            recall.setToolTip(Component.translatable("gui.therift.console.fleet_recall", m.name()));
            recall.getToolTip().add(Component.translatable("gui.therift.console.fleet_recall_tooltip")
                    .withStyle(ChatFormatting.GRAY));
            addRenderableWidget(recall);
        }
    }

    private void select(UUID id) {
        selected = id;
        send(ConsoleActionPayload.Action.SELECT, id);
        rebuildWidgets();
    }

    private Component blockingReason(ConsoleViewPayload.Entry target) {
        if (!view.shipProblem().isEmpty()) {
            return Component.translatable(view.shipProblem());
        }
        if (view.cooldown() > 0) {
            return Component.translatable("status.therift.cooldown", view.cooldown());
        }
        return Component.translatable(status(target));
    }

    private static List<Component> tooltipLines(ConsoleViewPayload.Entry e, String status) {
        final List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(e.name()).withStyle(ChatFormatting.GOLD)
                .append(Component.literal(e.name().contains(e.code()) ? "" : "  [" + e.code() + "]")
                        .withStyle(ChatFormatting.DARK_GRAY)));
        if (e.tier() > 0) {
            lines.add(Component.translatable("gui.therift.console.tooltip",
                    e.tier(), ClientHooks.dimensionName(e.dimension()), e.distance(), e.arrivalY())
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.therift.console.cost_tooltip", e.cost())
                    .withStyle(ChatFormatting.GRAY));
        }
        lines.add(status.isEmpty()
                ? Component.translatable("status.therift.ready").withStyle(ChatFormatting.GREEN)
                : Component.translatable(status).withStyle(ChatFormatting.RED));
        return lines;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        // Cells added or removed: the state of the rows and of the button is recomputed, and the costs are requested
        // again (the units withdrawn depend on the cells in place).
        if (menu.cells() != shownCharge) {
            send(ConsoleActionPayload.Action.REFRESH, null);
            rebuildWidgets();
        }
        // Start or end of charging: Cancel / Charge button, and state of the ship (cooldown) to request again.
        if (menu.charging() != shownCharging) {
            if (!menu.charging()) {
                send(ConsoleActionPayload.Action.REFRESH, null);
            }
            rebuildWidgets();
        }
        // During the cooldown, the state is requested again every second to make the countdown run.
        if (view.cooldown() > 0 && ++refreshTimer >= 20) {
            refreshTimer = 0;
            send(ConsoleActionPayload.Action.REFRESH, null);
        }
    }

    // --- Rendering ---

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        final int x = leftPos;
        final int y = topPos;
        final Component ship = view.shipName().contains(view.shipCode())
                ? Component.literal(view.shipName())
                : Component.translatable("gui.therift.console.ship", view.shipName(), view.shipCode());
        final Component title = Component.translatable("gui.therift.console.title").append(" · ").append(ship);
        CreateStyle.window(graphics, font, x, y, WIDTH, HEIGHT, title);
        CreateStyle.rail(graphics, x + 3, y + CreateStyle.HEADER_H + 2, x + 9, y + FOOTER_Y - 2);
        CreateStyle.rail(graphics, x + WIDTH - 9, y + CreateStyle.HEADER_H + 2, x + WIDTH - 3, y + FOOTER_Y - 2);

        renderRadar(graphics, mouseX, mouseY);
        renderLegend(graphics);
        renderDimensions(graphics);
        renderState(graphics);
        if (fleetTab) {
            renderFleet(graphics);
        } else {
            renderCard(graphics);
            renderList(graphics, mouseX, mouseY);
        }
        renderFooter(graphics);
        renderPreview(graphics);
    }

    private void renderPreview(GuiGraphics graphics) {
        BlockState state = Minecraft.getInstance().level == null ? null
                : Minecraft.getInstance().level.getBlockState(menu.pos());
        if (state == null || !state.is(RiftContent.CONSOLE.get())) {
            state = RiftContent.CONSOLE.get().defaultBlockState();
        }
        CreateStyle.blockPreview(graphics, state, leftPos + WIDTH + 6, topPos + HEIGHT - 20, 40f);
    }

    // --- Radar ---

    private int radarCenterX() {
        return leftPos + RADAR_X + RADAR_SIZE / 2;
    }

    private int radarCenterY() {
        return topPos + RADAR_Y + RADAR_SIZE / 2;
    }

    /** Radius of the outer circle, in pixels. */
    private static int ringPixels() {
        return RADAR_SIZE / 2 - 6;
    }

    private int radius() {
        return RANGES[Math.max(0, range)];
    }

    /** First zoom: the smallest radius that shows all the anchors of the dimension. */
    private void fitRange() {
        int far = 0;
        for (ConsoleViewPayload.Entry e : view.anchors()) {
            if (e.local()) {
                far = Math.max(far, (int) Math.ceil(Math.sqrt((double) e.dx() * e.dx() + (double) e.dz() * e.dz())));
            }
        }
        range = RANGES.length - 1;
        for (int i = 0; i < RANGES.length; i++) {
            if (RANGES[i] >= far * 1.1) {
                range = i;
                break;
            }
        }
        if (view.anchors().isEmpty()) {
            range = 3;
        }
    }

    /** Position of an anchor on the radar, brought back to the outer circle if it is out of view. */
    private int[] dotPosition(ConsoleViewPayload.Entry e) {
        final double ring = ringPixels();
        final double scale = ring / radius();
        double px = e.dx() * scale;
        double py = e.dz() * scale;
        final double over = Math.sqrt(px * px + py * py) / ring;
        final boolean outside = over > 1.0;
        if (outside) {
            px /= over;
            py /= over;
        }
        return new int[]{radarCenterX() + (int) Math.round(px), radarCenterY() + (int) Math.round(py), outside ? 1 : 0};
    }

    @Nullable
    private ConsoleViewPayload.Entry entryAt(double mouseX, double mouseY) {
        ConsoleViewPayload.Entry best = null;
        double bestDist = 5 * 5;
        for (ConsoleViewPayload.Entry e : view.anchors()) {
            if (!e.local() || e.tier() == 0) {
                continue;
            }
            final int[] p = dotPosition(e);
            final double d = (p[0] - mouseX) * (p[0] - mouseX) + (p[1] - mouseY) * (p[1] - mouseY);
            if (d <= bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    private boolean inRadar(double mouseX, double mouseY) {
        final int rx = leftPos + RADAR_X;
        final int ry = topPos + RADAR_Y;
        return mouseX >= rx && mouseX < rx + RADAR_SIZE && mouseY >= ry && mouseY < ry + RADAR_SIZE;
    }

    private static void ring(GuiGraphics g, int cx, int cy, int r, int color, boolean dashed) {
        final int steps = Math.max(24, (int) (r * 2 * Math.PI));
        for (int i = 0; i < steps; i++) {
            if (dashed && (i / 3) % 2 == 1) {
                continue;
            }
            final double a = i * Math.PI * 2 / steps;
            final int px = cx + (int) Math.round(Math.cos(a) * r);
            final int py = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    private static void dashedLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        final int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            if ((i / 3) % 2 == 1) {
                continue;
            }
            final int px = x0 + (x1 - x0) * i / Math.max(1, steps);
            final int py = y0 + (y1 - y0) * i / Math.max(1, steps);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    private void renderRadar(GuiGraphics graphics, int mouseX, int mouseY) {
        final int rx0 = leftPos + RADAR_X;
        final int ry0 = topPos + RADAR_Y;
        final int rx1 = rx0 + RADAR_SIZE;
        final int ry1 = ry0 + RADAR_SIZE;
        final int cx = radarCenterX();
        final int cy = radarCenterY();
        final int ring = ringPixels();
        CreateStyle.inset(graphics, rx0, ry0, rx1, ry1);
        graphics.enableScissor(rx0, ry0, rx1, ry1);

        // Distance circles (outer one solid, half and quarter dotted) and axes.
        ring(graphics, cx, cy, ring, 0xFF8A7448, false);
        ring(graphics, cx, cy, ring / 2, 0xFF5E5644, true);
        ring(graphics, cx, cy, ring / 4, 0xFF4F4A40, true);
        graphics.fill(cx, ry0 + 3, cx + 1, ry1 - 3, 0xFF403D3A);
        graphics.fill(rx0 + 3, cy, rx1 - 3, cy + 1, 0xFF403D3A);
        // Scale: figures of the circles on the south axis, away from the names (the heading and the anchors are often
        // to the north).
        CreateStyle.small(graphics, font, Component.literal(blocks(radius())), cx + 3, cy + ring - 6, 0xFF9C8A60, 0.6f);
        CreateStyle.small(graphics, font, Component.literal(blocks(radius() / 2)), cx + 3, cy + ring / 2 - 6,
                0xFF7E7258, 0.6f);
        // Cardinal points.
        graphics.drawString(font, Component.translatable("gui.therift.compass.n"), cx - 2, ry0 + 2,
                CreateStyle.BRASS, false);
        graphics.drawString(font, Component.translatable("gui.therift.compass.s"), cx - 2, ry1 - 10,
                0xFF9C8A60, false);
        graphics.drawString(font, Component.translatable("gui.therift.compass.e"), rx1 - 8, cy - 4,
                0xFF9C8A60, false);
        graphics.drawString(font, Component.translatable("gui.therift.compass.w"), rx0 + 3, cy - 4,
                0xFF9C8A60, false);

        // Dotted line to the target.
        final ConsoleViewPayload.Entry target = selectedEntry();
        if (target != null && target.local() && target.tier() > 0) {
            final int[] p = dotPosition(target);
            dashedLine(graphics, cx, cy, p[0], p[1], 0xFFD9A2FF);
        }

        // Anchors of the ship's dimension. Out of view: small arrow on the edge, without a name (except the target).
        // Names are placed without overlapping (target first, then from nearest to farthest).
        final ConsoleViewPayload.Entry hovered = inRadar(mouseX, mouseY) ? entryAt(mouseX, mouseY) : null;
        final List<ConsoleViewPayload.Entry> shown = new ArrayList<>();
        for (ConsoleViewPayload.Entry e : view.anchors()) {
            if (e.local() && e.tier() > 0) {
                shown.add(e);
            }
        }
        shown.sort((a, b) -> {
            final boolean ta = a.id().equals(selected);
            final boolean tb = b.id().equals(selected);
            if (ta != tb) {
                return ta ? -1 : 1;
            }
            return Integer.compare(a.distance(), b.distance());
        });
        // Zones already taken: the ship's arrow.
        final List<int[]> taken = new ArrayList<>();
        taken.add(new int[]{cx - 7, cy - 7, cx + 8, cy + 8});
        for (ConsoleViewPayload.Entry e : shown) {
            final int[] p = dotPosition(e);
            final boolean outside = p[2] == 1;
            final int color = status(e).isEmpty() ? CreateStyle.GOOD : CreateStyle.BAD;
            final boolean isTarget = e.id().equals(selected);
            if (outside) {
                edgeArrow(graphics, cx, cy, p[0], p[1], isTarget ? CreateStyle.RIFT : color);
                taken.add(new int[]{p[0] - 3, p[1] - 3, p[0] + 4, p[1] + 4});
                if (isTarget || e == hovered) {
                    placeLabel(graphics, taken, rx0, ry0, rx1, ry1, p, e.name() + " · " + blocks(e.distance()),
                            isTarget ? CreateStyle.RIFT : 0xFFFFFFFF, true);
                }
                continue;
            }
            if (isTarget) {
                graphics.fill(p[0] - DOT - 2, p[1] - DOT - 2, p[0] + DOT + 3, p[1] + DOT + 3, CreateStyle.RIFT);
                graphics.fill(p[0] - DOT - 1, p[1] - DOT - 1, p[0] + DOT + 2, p[1] + DOT + 2, CreateStyle.DARK);
            }
            if (e.tier() >= 2) {
                graphics.fill(p[0], p[1] - DOT - 1, p[0] + 1, p[1] + DOT + 2, color);
                graphics.fill(p[0] - DOT - 1, p[1], p[0] + DOT + 2, p[1] + 1, color);
            } else {
                graphics.fill(p[0] - DOT, p[1] - DOT, p[0] + DOT + 1, p[1] + DOT + 1, color);
            }
            taken.add(new int[]{p[0] - DOT - 2, p[1] - DOT - 2, p[0] + DOT + 3, p[1] + DOT + 3});
            final int labelColor = isTarget ? CreateStyle.RIFT : e == hovered ? 0xFFFFFFFF : 0xFFCFC6B8;
            final String text = isTarget ? e.name() + " · " + blocks(e.distance()) : e.name();
            placeLabel(graphics, taken, rx0, ry0, rx1, ry1, p, text, labelColor, isTarget || e == hovered);
        }

        // Ship in the centre: arrow turned according to the heading.
        final PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(cx + 0.5f, cy + 0.5f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(view.heading()));
        for (int i = 0; i < 6; i++) {
            graphics.fill(-i, -6 + i, i + 1, -5 + i, CreateStyle.WARN);
        }
        graphics.fill(-2, 0, 3, 3, CreateStyle.WARN);
        graphics.fill(-1, 3, 2, 5, 0xFFB07A20);
        pose.popPose();
        graphics.disableScissor();
    }

    /** Small arrow on the edge of the radar, pointing to the anchor out of view. */
    private static void edgeArrow(GuiGraphics g, int cx, int cy, int x, int y, int color) {
        final double angle = Math.atan2(y - cy, x - cx);
        final PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + 0.5f, y + 0.5f, 0);
        pose.mulPose(Axis.ZP.rotation((float) angle + (float) Math.PI / 2f));
        for (int i = 0; i < 4; i++) {
            g.fill(-i, -2 + i, i + 1, -1 + i, color);
        }
        pose.popPose();
    }

    /**
     * Puts a name next to a point, on the right, left, above or below, at the first free place in the radar. Without a
     * free place, the name is not shown (the tooltip gives it), unless it is forced (target, hover).
     */
    private void placeLabel(GuiGraphics g, List<int[]> taken, int rx0, int ry0, int rx1, int ry1, int[] p,
                            String text, int color, boolean force) {
        final float scale = 0.7f;
        final String clipped = font.plainSubstrByWidth(text, (int) ((RADAR_SIZE - 10) / scale));
        final int w = (int) Math.ceil(font.width(clipped) * scale);
        final int h = 6;
        final int[][] spots = {
                {p[0] + 5, p[1] - 3}, {p[0] - 5 - w, p[1] - 3}, {p[0] - w / 2, p[1] - 10}, {p[0] - w / 2, p[1] + 5},
                // One notch further: an anchor at the edge, at the height of the ship, has a name that would pass under
                // its arrow.
                {p[0] - w / 2, p[1] - 16}, {p[0] - w / 2, p[1] + 11}};
        int[] chosen = null;
        for (int[] spot : spots) {
            final int[] box = {Math.max(rx0 + 2, Math.min(rx1 - 2 - w, spot[0])),
                    Math.max(ry0 + 2, Math.min(ry1 - 2 - h, spot[1]))};
            final int[] rect = {box[0], box[1], box[0] + w, box[1] + h};
            boolean free = true;
            for (int[] t : taken) {
                if (rect[0] < t[2] && rect[2] > t[0] && rect[1] < t[3] && rect[3] > t[1]) {
                    free = false;
                    break;
                }
            }
            if (free) {
                chosen = rect;
                break;
            }
            if (chosen == null && force) {
                chosen = rect;
            }
        }
        if (chosen == null) {
            return;
        }
        taken.add(chosen);
        if (force) {
            g.fill(chosen[0] - 1, chosen[1] - 1, chosen[2] + 1, chosen[3] + 1, 0xC0252424);
        }
        CreateStyle.small(g, font, Component.literal(clipped), chosen[0], chosen[1], color, scale);
    }

    private void renderLegend(GuiGraphics graphics) {
        int x = leftPos + RADAR_X;
        final int y = topPos + LEGEND_Y;
        x = legendItem(graphics, x, y, 0, CreateStyle.GOOD, "gui.therift.console.legend_ok");
        x = legendItem(graphics, x, y, 0, CreateStyle.BAD, "gui.therift.console.legend_blocked");
        x = legendItem(graphics, x, y, 1, CreateStyle.GOOD, "gui.therift.console.legend_t2");
        legendItem(graphics, x, y, 2, CreateStyle.WARN, "gui.therift.console.legend_you");
    }

    /** @param shape 0 = dot, 1 = cross, 2 = arrow */
    private int legendItem(GuiGraphics graphics, int x, int y, int shape, int color, String key) {
        final int cx = x + 2;
        final int cy = y + 3;
        switch (shape) {
            case 1 -> {
                graphics.fill(cx, cy - 3, cx + 1, cy + 4, color);
                graphics.fill(cx - 3, cy, cx + 4, cy + 1, color);
            }
            case 2 -> {
                for (int i = 0; i < 4; i++) {
                    graphics.fill(cx - i, cy - 3 + i, cx + i + 1, cy - 2 + i, color);
                }
            }
            default -> graphics.fill(cx - 2, cy - 2, cx + 3, cy + 3, color);
        }
        final Component label = Component.translatable(key);
        CreateStyle.small(graphics, font, label, x + 8, y, CreateStyle.TEXT_DIM, 0.7f);
        return x + 12 + (int) (font.width(label) * 0.7f);
    }

    /** Tier 2 anchors of other dimensions: one badge per dimension. */
    private void renderDimensions(GuiGraphics graphics) {
        int x = leftPos + RADAR_X;
        final int y = topPos + DIMS_Y;
        for (Map.Entry<String, Integer> dim : otherDimensions().entrySet()) {
            final Component label = dimensionChip(dim);
            final int w = (int) (font.width(label) * 0.75f) + 8;
            CreateStyle.field(graphics, x, y, x + w, y + 11, false);
            CreateStyle.small(graphics, font, label, x + 4, y + 2, CreateStyle.TEXT_ON_LIGHT, 0.75f);
            x += w + 3;
        }
    }

    private static Component dimensionChip(Map.Entry<String, Integer> dim) {
        return Component.literal("◈ ").append(ClientHooks.dimensionName(dim.getKey())).append(" · " + dim.getValue());
    }

    private Map<String, Integer> otherDimensions() {
        final Map<String, Integer> dims = new LinkedHashMap<>();
        for (ConsoleViewPayload.Entry e : view.anchors()) {
            if (!e.local() && e.tier() >= 2) {
                dims.merge(e.dimension(), 1, Integer::sum);
            }
        }
        return dims;
    }

    /** State of the ship and the generator, with the charge bar. */
    private void renderState(GuiGraphics graphics) {
        final Component state;
        final int color;
        if (menu.charging()) {
            final int percent = (int) (menu.chargeProgress() * 100);
            if (menu.overstressed()) {
                state = Component.translatable("status.therift.charge_overstressed", percent);
                color = CreateStyle.BAD;
            } else if (menu.speed() == 0) {
                state = Component.translatable("status.therift.charge_no_rotation", percent);
                color = CreateStyle.WARN;
            } else {
                state = Component.translatable("status.therift.charging", percent, menu.speed());
                color = CreateStyle.RIFT;
            }
        } else if (!view.shipProblem().isEmpty()) {
            state = Component.translatable(view.shipProblem());
            color = CreateStyle.BAD;
        } else if (view.cooldown() > 0) {
            state = Component.translatable("status.therift.cooldown", view.cooldown());
            color = CreateStyle.WARN;
        } else if (selectedEntry() != null && !status(selectedEntry()).isEmpty()) {
            // The ship is fine but the target cannot be reached: we say so rather than "ready".
            state = Component.translatable("gui.therift.console.target_blocked",
                    Component.translatable(status(selectedEntry())));
            color = CreateStyle.WARN;
        } else {
            state = Component.translatable("status.therift.ship_ready");
            color = CreateStyle.GOOD;
        }
        final int x = leftPos + RADAR_X;
        final int y = topPos + (otherDimensions().isEmpty() ? DIMS_Y : STATE_Y);
        final int barY = y + 2 + CreateStyle.fitted(graphics, font, state, x, y, RADAR_SIZE, 2, color, 0.8f);
        // State on two lines and other dimensions: the bar and the gauge compete for the same place.
        final int gaugeY = topPos + FOOTER_Y - 11;
        final boolean room = barY + 7 <= gaugeY;
        if (room || menu.charging()) {
            CreateStyle.progress(graphics, x, barY, x + RADAR_SIZE, barY + 6,
                    menu.charging() ? menu.chargeProgress() : 0f, 0xFFB46AE8);
        }
        if (room || !menu.charging()) {
            renderInstability(graphics, x, gaugeY);
        }
    }

    /** Shipwreck risk, deliberately vague: three indicators and a word, without a figure. */
    private void renderInstability(GuiGraphics graphics, int x, int y) {
        final int level = Math.max(0, Math.min(2, view.instability()));
        final int color = level == 0 ? CreateStyle.GOOD : level == 1 ? CreateStyle.WARN : CreateStyle.BAD;
        for (int i = 0; i < 3; i++) {
            final int x0 = x + i * 9;
            graphics.fill(x0, y, x0 + 8, y + 7, CreateStyle.OUTLINE);
            graphics.fill(x0 + 1, y + 1, x0 + 7, y + 6, i <= level ? color : CreateStyle.DARK);
            if (i <= level) {
                graphics.fill(x0 + 1, y + 1, x0 + 7, y + 2, 0x60FFFFFF);
            }
        }
        CreateStyle.small(graphics, font, Component.translatable("gui.therift.console.rift_" + level), x + 31, y, color, 0.8f);
    }

    // --- Target sheet ---

    private void renderCard(GuiGraphics graphics) {
        final int x = leftPos + COL_X;
        final int y = topPos + CARD_Y;
        final ConsoleViewPayload.Entry target = selectedEntry();
        CreateStyle.field(graphics, x, y, x + COL_W, y + 14, target != null);
        if (target == null) {
            graphics.drawString(font, Component.translatable("gui.therift.console.no_target_title"), x + 4, y + 3,
                    CreateStyle.TEXT_ON_LIGHT, false);
            graphics.drawWordWrap(font, Component.translatable("gui.therift.console.no_target"), x + 2, y + 20,
                    COL_W - 4, CreateStyle.TEXT_DIM);
            return;
        }
        final String code = target.name().contains(target.code()) ? "" : " [" + target.code() + "]";
        final String name = font.plainSubstrByWidth(target.name(), COL_W - 10 - font.width(code));
        graphics.drawString(font, Component.literal(name).append(Component.literal(code)
                .withStyle(ChatFormatting.DARK_GRAY)), x + 4, y + 3, CreateStyle.TITLE, false);

        final List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.therift.console.card_distance", target.distance()));
        if (target.local()) {
            lines.add(Component.translatable("gui.therift.console.card_direction", direction(target)));
        } else {
            lines.add(Component.translatable("gui.therift.console.card_other_dim",
                    ClientHooks.dimensionName(target.dimension())));
        }
        lines.add(Component.translatable("gui.therift.console.card_cost", target.cost(), menu.cells()));
        lines.add(Component.translatable("gui.therift.console.card_where", target.tier(),
                ClientHooks.dimensionName(target.dimension()), target.arrivalY()));
        int ly = y + 18;
        for (Component line : lines) {
            CreateStyle.small(graphics, font, line, x + 2, ly, CreateStyle.TEXT, 0.85f);
            ly += 10;
        }
        final String status = status(target);
        final boolean ok = status.isEmpty() && view.shipProblem().isEmpty() && view.cooldown() == 0;
        final Component state = ok ? Component.translatable("status.therift.ready")
                : blockingReason(target);
        graphics.fill(x + 3, ly + 2, x + 8, ly + 7, ok ? CreateStyle.GOOD : CreateStyle.BAD);
        CreateStyle.fitted(graphics, font, state, x + 11, ly + 1, COL_W - 12, 1,
                ok ? CreateStyle.GOOD : CreateStyle.BAD, 0.85f);
    }

    /** Direction of the anchor: compass rose and difference from the ship's heading. */
    private Component direction(ConsoleViewPayload.Entry e) {
        final double bearing = (Math.toDegrees(Math.atan2(e.dx(), -e.dz())) + 360) % 360;
        final String[] points = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
        final Component compass = Component.translatable("gui.therift.compass."
                + points[(int) Math.round(bearing / 45) % 8]);
        double relative = bearing - view.heading();
        relative = ((relative + 540) % 360) - 180;
        final int degrees = (int) Math.round(Math.abs(relative));
        final Component side;
        if (degrees <= 5) {
            side = Component.translatable("gui.therift.console.dir_ahead");
        } else if (degrees >= 175) {
            side = Component.translatable("gui.therift.console.dir_behind");
        } else if (relative > 0) {
            side = Component.translatable("gui.therift.console.dir_right", degrees);
        } else {
            side = Component.translatable("gui.therift.console.dir_left", degrees);
        }
        return Component.empty().append(compass).append(", ").append(side);
    }

    // --- Fleet ---

    private void renderFleet(GuiGraphics graphics) {
        final int x = leftPos + COL_X;
        final int y = topPos + CARD_Y;
        final boolean docked = !view.dockedTo().isEmpty();
        CreateStyle.field(graphics, x, y, x + COL_W, y + 14, docked);
        graphics.fill(x + 4, y + 5, x + 8, y + 9, docked ? 0xFF2E8B2E : 0xFF8B8B8B);
        final Component dock = docked
                ? Component.translatable("gui.therift.console.docked_to", view.dockedTo())
                : Component.translatable("gui.therift.console.not_docked");
        graphics.drawString(font, font.plainSubstrByWidth(dock.getString(), COL_W - 14), x + 11, y + 3,
                docked ? CreateStyle.TITLE : CreateStyle.TEXT_ON_LIGHT, false);
        final Component mother = view.motherName().isEmpty()
                ? Component.translatable("gui.therift.console.no_mother")
                : Component.translatable("gui.therift.console.mother", view.motherName());
        CreateStyle.small(graphics, font, Component.literal(font.plainSubstrByWidth(mother.getString(),
                (int) ((COL_W - 4) / 0.85f))), x + 2, y + 18, CreateStyle.TEXT, 0.85f);

        graphics.drawString(font, Component.translatable("gui.therift.console.fleet"), x, topPos + FLEET_Y - 11,
                CreateStyle.TEXT, false);
        final List<ConsoleViewPayload.Member> fleet = view.fleet();
        if (fleet.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("gui.therift.console.fleet_empty"), x + 2,
                    topPos + FLEET_Y + 2, COL_W - 4, CreateStyle.TEXT_DIM);
            return;
        }
        for (int i = 0; i < Math.min(FLEET_ROWS, fleet.size()); i++) {
            final ConsoleViewPayload.Member m = fleet.get(i);
            final int ry = topPos + FLEET_Y + i * FLEET_ROW_H;
            final int buttons = m.linked() ? 40 : 21;
            CreateStyle.field(graphics, x, ry, x + COL_W - buttons, ry + FLEET_ROW_H - 1, false);
            final int color = switch (m.state()) {
                case "docked" -> 0xFF2E8B2E;
                case "away" -> 0xFFC08A1E;
                default -> 0xFF6A6A6A;
            };
            graphics.fill(x + 3, ry + 4, x + 7, ry + 8, color);
            final int w = COL_W - buttons - 12;
            graphics.drawString(font, font.plainSubstrByWidth(m.name(), w), x + 10, ry + 1, CreateStyle.TEXT_ON_LIGHT,
                    false);
            final Component state = switch (m.state()) {
                case "docked" -> Component.translatable(m.linked() ? "gui.therift.console.fleet_docked"
                        : "gui.therift.console.fleet_docked_unlinked");
                case "away" -> m.distance() > 0
                        ? Component.translatable("gui.therift.console.fleet_away", blocks(m.distance()))
                        : Component.translatable("gui.therift.console.fleet_away_dim",
                                ClientHooks.dimensionName(m.dimension()));
                default -> Component.translatable("gui.therift.console.fleet_unloaded");
            };
            CreateStyle.small(graphics, font, Component.literal(font.plainSubstrByWidth(state.getString(),
                    (int) (w / 0.7f))), x + 10, ry + 10, 0xFF4A4A4A, 0.7f);
        }
    }

    // --- List ---

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        final int x = leftPos + COL_X;
        final int top = topPos + LIST_Y;
        graphics.drawString(font, Component.translatable("gui.therift.console.known"), x, top - 12,
                CreateStyle.TEXT, false);
        if (pages() > 1) {
            final Component pageText = Component.literal((page + 1) + "/" + pages());
            graphics.drawString(font, pageText, x + COL_W - 40 - font.width(pageText), top - 12, CreateStyle.TEXT_DIM,
                    false);
        }
        if (view.anchors().isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("gui.therift.console.empty"), x + 2, top + 2,
                    COL_W - 4, CreateStyle.TEXT_DIM);
            return;
        }
        for (int i = 0; i < ROWS; i++) {
            final int index = page * ROWS + i;
            if (index >= view.anchors().size()) {
                break;
            }
            final ConsoleViewPayload.Entry e = view.anchors().get(index);
            final int ry = top + i * ROW_H;
            final boolean isTarget = e.id().equals(selected);
            final boolean hover = mouseX >= x && mouseX < x + COL_W && mouseY >= ry && mouseY < ry + ROW_H - 1;
            CreateStyle.field(graphics, x, ry, x + COL_W, ry + ROW_H - 1, isTarget);
            if (hover && !isTarget) {
                graphics.fill(x + 1, ry + 2, x + COL_W - 1, ry + ROW_H - 2, 0x30FFFFFF);
            }
            final boolean ok = status(e).isEmpty();
            graphics.fill(x + 3, ry + 4, x + 7, ry + 8, ok ? 0xFF2E8B2E : 0xFFB03030);
            final Component right = e.tier() > 0
                    ? Component.literal("T" + e.tier() + " · " + blocks(e.distance()))
                    : Component.empty();
            final int rightW = (int) (font.width(right) * 0.75f);
            CreateStyle.small(graphics, font, right, x + COL_W - 4 - rightW, ry + 4, 0xFF4A4A4A, 0.75f);
            final String name = font.plainSubstrByWidth(e.name(), COL_W - 18 - rightW);
            graphics.drawString(font, name, x + 10, ry + 3, isTarget ? CreateStyle.TITLE : CreateStyle.TEXT_ON_LIGHT,
                    false);
        }
    }

    @Nullable
    private ConsoleViewPayload.Entry rowAt(double mouseX, double mouseY) {
        final int x = leftPos + COL_X;
        final int top = topPos + LIST_Y;
        if (mouseX < x || mouseX >= x + COL_W || mouseY < top) {
            return null;
        }
        final int i = (int) ((mouseY - top) / ROW_H);
        final int index = page * ROWS + i;
        if (i >= ROWS || index >= view.anchors().size()) {
            return null;
        }
        return view.anchors().get(index);
    }

    private void renderFooter(GuiGraphics graphics) {
        final int x = leftPos + 8;
        final int y = topPos + FOOTER_Y;
        CreateStyle.small(graphics, font, Component.translatable("gui.therift.console.charge",
                menu.cells(), view.shipBlocks()), x, y + 5, CreateStyle.TEXT_ON_LIGHT, 0.85f);
        final ConsoleViewPayload.Entry target = selectedEntry();
        if (target != null) {
            CreateStyle.small(graphics, font, Component.translatable("gui.therift.console.energy", target.energy()),
                    x, y + 15, 0xFF5A5A5A, 0.85f);
        }
        // Docking state, to the left of the buttons.
        final boolean docked = !view.dockedTo().isEmpty();
        final Component dock = docked
                ? Component.translatable("gui.therift.console.docked_short", view.dockedTo())
                : Component.translatable("gui.therift.console.not_docked_short");
        final String text = font.plainSubstrByWidth(dock.getString(), (int) (90 / 0.75f));
        final int right = leftPos + WIDTH - 76;
        CreateStyle.small(graphics, font, Component.literal(text), right - (int) (font.width(text) * 0.75f), y + 10,
                docked ? 0xFF2E7D2E : 0xFF5A5A5A, 0.75f);
    }

    private String blocks(int n) {
        return Component.translatable("gui.therift.console.blocks", n).getString();
    }

    // --- Mouse ---

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && (!fleetTab || inRadar(mouseX, mouseY))) {
            final ConsoleViewPayload.Entry e = inRadar(mouseX, mouseY) ? entryAt(mouseX, mouseY) : rowAt(mouseX, mouseY);
            if (e != null) {
                select(e.id());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inRadar(mouseX, mouseY) && scrollY != 0) {
            range = Math.max(0, Math.min(RANGES.length - 1, Math.max(0, range) + (scrollY > 0 ? -1 : 1)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (inRadar(mouseX, mouseY)) {
            final ConsoleViewPayload.Entry e = entryAt(mouseX, mouseY);
            if (e != null) {
                graphics.renderComponentTooltip(font, tooltipLines(e, status(e)), mouseX, mouseY);
            }
            return;
        }
        final ConsoleViewPayload.Entry row = fleetTab ? null : rowAt(mouseX, mouseY);
        if (row != null) {
            graphics.renderComponentTooltip(font, tooltipLines(row, status(row)), mouseX, mouseY);
            return;
        }
        renderDimensionTooltip(graphics, mouseX, mouseY);
    }

    private void renderDimensionTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        final int y = topPos + DIMS_Y;
        if (mouseY < y || mouseY >= y + 11) {
            return;
        }
        int x = leftPos + RADAR_X;
        for (Map.Entry<String, Integer> dim : otherDimensions().entrySet()) {
            final int w = (int) (font.width(dimensionChip(dim)) * 0.75f) + 8;
            if (mouseX >= x && mouseX < x + w) {
                final List<Component> lines = new ArrayList<>();
                lines.add(ClientHooks.dimensionName(dim.getKey()).copy().withStyle(ChatFormatting.GOLD));
                for (ConsoleViewPayload.Entry e : view.anchors()) {
                    if (!e.local() && e.tier() >= 2 && e.dimension().equals(dim.getKey())) {
                        final MutableComponent line = Component.literal(e.name() + " · " + blocks(e.distance()));
                        lines.add(line.withStyle(status(e).isEmpty() ? ChatFormatting.GREEN : ChatFormatting.RED));
                    }
                }
                graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
                return;
            }
            x += w + 3;
        }
    }
}
