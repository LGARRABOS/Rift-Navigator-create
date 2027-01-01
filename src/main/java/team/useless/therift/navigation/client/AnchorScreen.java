package team.useless.therift.navigation.client;

import com.simibubi.create.foundation.gui.AllIcons;
import net.createmod.catnip.gui.widget.AbstractSimiWidget;
import com.simibubi.create.foundation.gui.widget.IconButton;
import com.simibubi.create.foundation.gui.widget.Label;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import com.simibubi.create.foundation.gui.widget.SelectionScrollInput;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.network.AnchorSettingsPayload;
import team.useless.therift.navigation.network.AnchorViewPayload;
import net.createmod.catnip.gui.AbstractSimiScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Settings screen of an anchor in the style of Create: name in a field, opening height and access with the scroll wheel
 * (like the settings of Create blocks), list of allowed ships to tick, validation in the footer and 3D preview of the
 * anchor on the right.
 */
public class AnchorScreen extends AbstractSimiScreen {

    private static final int WIDTH = 220;
    private static final int HEIGHT = 216;
    private static final int FOOTER_Y = HEIGHT - CreateStyle.FOOTER_H;
    private static final int PAD = 14;
    private static final int NAME_Y = 30;
    private static final int HEIGHT_Y = 52;
    private static final int ACCESS_Y = 80;
    private static final int SHIPS_Y = 112;
    private static final int ROW_H = 14;
    private static final int ROWS = 5;

    private final AnchorViewPayload view;
    private String name;
    private int openHeight;
    private boolean privateMode;
    private final Set<UUID> allowed = new LinkedHashSet<>();
    private int page;

    public AnchorScreen(AnchorViewPayload view) {
        super(Component.translatable("gui.therift.anchor.title", view.tier(), view.code()));
        this.view = view;
        this.name = view.name();
        this.openHeight = view.height();
        this.privateMode = view.privateMode();
        for (AnchorViewPayload.Ship ship : view.ships()) {
            if (ship.allowed()) {
                allowed.add(ship.id());
            }
        }
    }

    private int maxHeight() {
        return Math.max(view.minHeight(), view.maxHeight());
    }

    private int pages() {
        return Math.max(1, (view.ships().size() + ROWS - 1) / ROWS);
    }

    @Override
    protected void init() {
        setWindowSize(WIDTH, HEIGHT);
        setWindowOffset(-20, 0);
        super.init();
        clearWidgets();
        final int x = guiLeft;
        final int y = guiTop;

        final IconButton cancel = new IconButton(x + WIDTH - 50, y + FOOTER_Y + 4, AllIcons.I_DISABLE);
        cancel.withCallback(this::onClose);
        cancel.setToolTip(Component.translatable("gui.cancel"));
        addRenderableWidget(cancel);
        if (view.rescue()) {
            // Shipwrecks in The Rift: rift on foot to go and help them, open to all.
            final IconButton rescue = new IconButton(x + WIDTH - 72, y + FOOTER_Y + 4, AllIcons.I_TARGET);
            rescue.withCallback(() -> {
                PacketDistributor.sendToServer(new team.useless.therift.navigation.network.AnchorRescuePayload(view.pos()));
                onClose();
            });
            rescue.setToolTip(Component.translatable("gui.therift.anchor.rescue"));
            rescue.getToolTip().add(Component.translatable("gui.therift.anchor.rescue_hint").withStyle(net.minecraft.ChatFormatting.GRAY));
            addRenderableWidget(rescue);
        }
        if (!view.editable()) {
            return;
        }

        // Name: borderless text field laid on a Create field.
        final EditBox nameBox = new EditBox(font, x + PAD + 4, y + NAME_Y + 4, WIDTH - 2 * PAD - 8, 10,
                Component.translatable("gui.therift.anchor.name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(32);
        nameBox.setTextColor(0xFFFFFF);
        nameBox.setValue(name);
        nameBox.setResponder(value -> name = value);
        addRenderableWidget(nameBox);

        // Height: scroll wheel, Shift to go in steps of 10.
        final Label heightLabel = new Label(x + PAD + 4, y + HEIGHT_Y + 4, Component.empty()).withShadow();
        final ScrollInput height = new ScrollInput(x + PAD, y + HEIGHT_Y, WIDTH - 2 * PAD, 14)
                .withRange(view.minHeight(), maxHeight() + 1)
                .withShiftStep(10)
                .titled(Component.translatable("gui.therift.anchor.height_title"))
                .format(h -> Component.translatable("gui.therift.anchor.height", h, view.pos().getY() + h))
                .calling(h -> openHeight = h)
                .writingTo(heightLabel);
        height.setState(Math.max(view.minHeight(), Math.min(maxHeight(), openHeight)));
        height.onChanged();
        addRenderableWidget(heightLabel);
        addRenderableWidget(height);

        // Access: public or allowed ships.
        final Label accessLabel = new Label(x + PAD + 4, y + ACCESS_Y + 4, Component.empty()).withShadow();
        final ScrollInput access = new SelectionScrollInput(x + PAD, y + ACCESS_Y, WIDTH - 2 * PAD, 14)
                .forOptions(List.of(Component.translatable("gui.therift.anchor.access.public"),
                        Component.translatable("gui.therift.anchor.access.private")))
                .titled(Component.translatable("gui.therift.anchor.access_title"))
                .format(i -> Component.translatable("gui.therift.anchor.access",
                        Component.translatable(i == 1 ? "gui.therift.anchor.access.private"
                                : "gui.therift.anchor.access.public")))
                .writingTo(accessLabel);
        access.setState(privateMode ? 1 : 0);
        access.onChanged();
        access.calling(i -> {
            final boolean value = i == 1;
            if (value != privateMode) {
                privateMode = value;
                rebuildWidgets();
            }
        });
        addRenderableWidget(accessLabel);
        addRenderableWidget(access);

        if (privateMode && pages() > 1) {
            page = Math.min(page, pages() - 1);
            final IconButton prev = new IconButton(x + WIDTH - PAD - 36, y + SHIPS_Y - 18, AllIcons.I_CONFIG_PREV);
            prev.withCallback(() -> {
                page = (page + pages() - 1) % pages();
            });
            final IconButton next = new IconButton(x + WIDTH - PAD - 18, y + SHIPS_Y - 18, AllIcons.I_CONFIG_NEXT);
            next.withCallback(() -> {
                page = (page + 1) % pages();
            });
            addRenderableWidget(prev);
            addRenderableWidget(next);
        }

        final IconButton confirm = new IconButton(x + WIDTH - 28, y + FOOTER_Y + 4, AllIcons.I_CONFIRM);
        confirm.withCallback(this::save);
        confirm.green = true;
        confirm.setToolTip(Component.translatable("gui.therift.save"));
        addRenderableWidget(confirm);
    }

    private void save() {
        PacketDistributor.sendToServer(new AnchorSettingsPayload(view.pos(), name, openHeight, privateMode,
                new ArrayList<>(allowed)));
        onClose();
    }

    // --- Rendering ---

    @Override
    protected void renderWindow(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        final int x = guiLeft;
        final int y = guiTop;
        CreateStyle.window(graphics, font, x, y, WIDTH, HEIGHT, title);
        CreateStyle.rail(graphics, x + 3, y + CreateStyle.HEADER_H + 2, x + 9, y + FOOTER_Y - 2);
        CreateStyle.rail(graphics, x + WIDTH - 9, y + CreateStyle.HEADER_H + 2, x + WIDTH - 3, y + FOOTER_Y - 2);

        if (!view.editable()) {
            // Another player's anchor, which can only be consulted for its rescue entrance.
            CreateStyle.field(graphics, x + PAD, y + NAME_Y, x + WIDTH - PAD, y + NAME_Y + 16, false);
            graphics.drawString(font, view.name(), x + PAD + 4, y + NAME_Y + 4, CreateStyle.TEXT_ON_LIGHT, false);
            CreateStyle.inset(graphics, x + PAD, y + HEIGHT_Y + 4, x + WIDTH - PAD, y + HEIGHT_Y + 64);
            graphics.drawWordWrap(font, Component.translatable("gui.therift.anchor.rescue_only"), x + PAD + 4, y + HEIGHT_Y + 9,
                    WIDTH - 2 * PAD - 8, CreateStyle.TEXT);
            renderFooter(graphics, x, y);
            return;
        }
        graphics.drawString(font, Component.translatable("gui.therift.anchor.name"), x + PAD, y + NAME_Y - 10,
                CreateStyle.TEXT_DIM, false);
        CreateStyle.field(graphics, x + PAD, y + NAME_Y, x + WIDTH - PAD, y + NAME_Y + 16, false);
        CreateStyle.field(graphics, x + PAD, y + HEIGHT_Y, x + WIDTH - PAD, y + HEIGHT_Y + 16, false);
        if (view.maxHeight() < view.minHeight()) {
            graphics.drawString(font, Component.translatable("status.therift.too_high"), x + PAD,
                    y + HEIGHT_Y + 18, CreateStyle.BAD, false);
        }
        CreateStyle.field(graphics, x + PAD, y + ACCESS_Y, x + WIDTH - PAD, y + ACCESS_Y + 16, false);

        if (privateMode) {
            graphics.drawString(font, Component.translatable("gui.therift.anchor.ships"), x + PAD,
                    y + SHIPS_Y - 12, CreateStyle.TEXT_DIM, false);
            CreateStyle.inset(graphics, x + PAD, y + SHIPS_Y, x + WIDTH - PAD, y + SHIPS_Y + ROWS * ROW_H + 4);
            final List<AnchorViewPayload.Ship> ships = view.ships();
            if (ships.isEmpty()) {
                graphics.drawWordWrap(font, Component.translatable("gui.therift.anchor.no_ships"),
                        x + PAD + 4, y + SHIPS_Y + 5, WIDTH - 2 * PAD - 8, CreateStyle.TEXT_DIM);
            }
            for (int i = 0; i < ROWS; i++) {
                final int index = page * ROWS + i;
                if (index >= ships.size()) {
                    break;
                }
                final AnchorViewPayload.Ship ship = ships.get(index);
                final boolean on = allowed.contains(ship.id());
                final int ry = y + SHIPS_Y + 2 + i * ROW_H;
                final boolean hovered = isOverRow(mouseX, mouseY, i);
                CreateStyle.field(graphics, x + PAD + 2, ry, x + WIDTH - PAD - 2, ry + ROW_H - 1, on);
                graphics.drawString(font, on ? "✔" : "✘", x + PAD + 6, ry + 3,
                        on ? 0xFF2E7D32 : 0xFF7A2020, false);
                graphics.drawString(font, ship.name(), x + PAD + 18, ry + 3,
                        hovered ? 0xFFFFFFFF : CreateStyle.TEXT_ON_LIGHT, hovered);
            }
            if (pages() > 1) {
                graphics.drawString(font, (page + 1) + "/" + pages(), x + WIDTH - PAD - 60, y + SHIPS_Y - 12,
                        CreateStyle.TEXT_DIM, false);
            }
        } else {
            CreateStyle.inset(graphics, x + PAD, y + SHIPS_Y - 12, x + WIDTH - PAD, y + SHIPS_Y + 20);
            graphics.drawWordWrap(font, Component.translatable("gui.therift.anchor.public_hint"),
                    x + PAD + 4, y + SHIPS_Y - 8, WIDTH - 2 * PAD - 8, CreateStyle.TEXT_DIM);
        }

        renderFooter(graphics, x, y);
    }

    private void renderFooter(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, Component.translatable("gui.therift.anchor.footer", view.code()),
                x + 10, y + FOOTER_Y + 9, CreateStyle.TEXT_ON_LIGHT, false);

        final BlockState state = (view.tier() >= 2 ? RiftContent.ANCHOR_T2 : RiftContent.ANCHOR_T1).get()
                .defaultBlockState();
        CreateStyle.blockPreview(graphics, state, x + WIDTH + 6, y + HEIGHT - 40, 40f);
    }

    @Override
    protected void renderWindowForeground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        // Tooltips of Create's widgets (scroll inputs, buttons), as in its own screens.
        for (Renderable renderable : renderables) {
            if (renderable instanceof AbstractSimiWidget widget && widget.isHovered()) {
                final List<Component> tooltip = widget.getToolTip();
                if (!tooltip.isEmpty()) {
                    graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
                }
            }
        }
    }

    private boolean isOverRow(double mouseX, double mouseY, int row) {
        final int ry = guiTop + SHIPS_Y + 2 + row * ROW_H;
        return mouseX >= guiLeft + PAD + 2 && mouseX < guiLeft + WIDTH - PAD - 2 && mouseY >= ry && mouseY < ry + ROW_H - 1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (view.editable() && privateMode && button == 0) {
            final List<AnchorViewPayload.Ship> ships = view.ships();
            for (int i = 0; i < ROWS; i++) {
                final int index = page * ROWS + i;
                if (index < ships.size() && isOverRow(mouseX, mouseY, i)) {
                    final UUID id = ships.get(index).id();
                    if (!allowed.remove(id)) {
                        allowed.add(id);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
