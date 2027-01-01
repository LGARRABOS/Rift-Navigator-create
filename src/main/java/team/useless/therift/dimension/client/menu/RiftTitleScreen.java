package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import team.useless.therift.TheRift;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;

/**
 * Title screen of The Rift (mock-up A chosen by the team, 27 December 2026). It inherits from Minecraft's and keeps its buttons, only redrawn
 * and moved: their actions, states and names remain Minecraft's, and other mods find theirs there.
 */
public final class RiftTitleScreen extends TitleScreen {
    private static final ResourceLocation LOGO = RiftBackdrop.texture("logo");
    /** The "I" of the title is a small rift, animated over the image. */
    private static final RiftSwirl LETTER = new RiftSwirl("letter", 19, 74, 3, 0x6018A0, 0xBE50F5, 0xFAB0FF, 0xFFFAFF);
    private static final int WIDE = 143, HIGH = 21, PALE = 0xD6C4EC;
    /** The start-up fade only happens once. */
    private static boolean shown;

    private final boolean fades;
    private long opened;
    private int left, top;

    public RiftTitleScreen() {
        super(false);
        fades = !shown;
        shown = true;
    }

    @Override
    protected void init() {
        super.init();
        left = Math.max(8, width * 26 / 480);
        top = Math.max(2, (height - 226) / 2);
        final Map<String, Button> vanilla = new HashMap<>();
        PlainTextButton copyright = null;
        for (GuiEventListener child : List.copyOf(children())) {
            if (child instanceof PlainTextButton plain) {
                copyright = plain;
            } else if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents text) {
                vanilla.put(text.getKey(), button);
            }
        }
        final int rows = top + 82, half = (WIDE - 5) / 2;
        place(vanilla.get("menu.singleplayer"), left, rows, WIDE, HIGH, "wide", null);
        place(vanilla.get("menu.multiplayer"), left, rows + 25, WIDE, HIGH, "wide", null);
        place(vanilla.get("fml.menu.mods"), left, rows + 50, WIDE, HIGH, "wide", null);
        place(vanilla.get("menu.options"), left, rows + 81, half, HIGH, "left", null);
        place(vanilla.get("menu.quit"), left + half + 5, rows + 81, WIDE - 5 - half, HIGH, "right", Component.translatable("menu.therift.quit"));
        final Component back = Component.translatable("menu.therift.to_minecraft");
        final RiftMenuButton menu = new RiftMenuButton(width - 24, 6, 18, 18, "menu", back, null, button -> RiftMenu.choose(false));
        menu.setTooltip(Tooltip.create(back));
        icon(vanilla.get("options.accessibility"), 2, "accessibility");
        icon(vanilla.get("options.language"), 1, "language");
        addRenderableWidget(RiftMenu.settings(width - 24 - 3 * 22, 6, this));
        addRenderableWidget(menu);
        // Realms have no place in this menu
        if (vanilla.get("menu.online") != null) {
            removeWidget(vanilla.get("menu.online"));
        }
        if (copyright != null) {
            // last with the keyboard, as in Minecraft
            removeWidget(copyright);
            final PlainTextButton credits = copyright;
            addRenderableWidget(new PlainTextButton(width - credits.getWidth() - 4, height - 12, credits.getWidth(), 10,
                    credits.getMessage().copy().withColor(PALE), button -> credits.onPress(), font));
        }
    }

    private void icon(Button button, int rank, String texture) {
        final RiftMenuButton icon = place(button, width - 24 - rank * 22, 6, 18, 18, texture, null);
        if (icon != null && icon.getTooltip() == null) {
            icon.setTooltip(Tooltip.create(plain(icon.getMessage())));
        }
    }

    /** Without Minecraft's ellipsis. */
    private static Component plain(Component name) {
        return Component.literal(name.getString().replaceAll("[.…\\s]+$", ""));
    }

    /** Puts one of our buttons in place of Minecraft's, which keeps its action. */
    private RiftMenuButton place(Button button, int x, int y, int w, int h, String texture, Component label) {
        if (button == null) {
            return null;
        }
        removeWidget(button);
        final Component text = w < 30 ? null : label != null ? label : plain(button.getMessage());
        final RiftMenuButton ours = new RiftMenuButton(x, y, w, h, texture, button.getMessage(), text, b -> button.onPress());
        if (w == WIDE) {
            ours.textAt(20);
        }
        ours.active = button.active;
        ours.setTooltip(button.getTooltip());
        return addRenderableWidget(ours);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (opened == 0) {
            opened = Util.getMillis();
        }
        final float age = fades ? Math.min(1, (Util.getMillis() - opened) / 2000f) : 1;
        final float alpha = Mth.clamp(age * 2 - 1, 0, 1);
        renderPanorama(g, partial);
        if (age < 0.5f) {
            g.fill(0, 0, width, height, (int) ((1 - age * 2) * 255) << 24);
        }
        for (GuiEventListener child : children()) {
            if (child instanceof AbstractWidget widget) {
                widget.setAlpha(alpha);
            }
        }
        if (alpha < 0.03f) {
            return;
        }
        logo(g, alpha);
        for (Renderable part : renderables) {
            part.render(g, mouseX, mouseY, partial);
        }
        versions(g, alpha);
    }

    private void logo(GuiGraphics g, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1, 1, 1, alpha);
        g.blit(LOGO, left - 2, top + 3, 0, 0, 148, 80, 148, 80);
        g.blit(LETTER.at(RiftBackdrop.time()), left + 52 - LETTER.width / 2, top + 42 - LETTER.height / 2, 0, 0, LETTER.width, LETTER.height,
                LETTER.width, LETTER.height);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    private void versions(GuiGraphics g, float alpha) {
        final int a = (int) (alpha * 255) << 24;
        final String version = ModList.get().getModContainerById(TheRift.MOD_ID)
                .map(mod -> mod.getModInfo().getVersion().toString()).orElse("");
        final String game = "Minecraft " + SharedConstants.getCurrentVersion().getName() + " / NeoForge";
        // narrow window: above the copyright
        final boolean narrow = left + font.width(game) + 8 > width - font.width(Component.translatable("title.credits"));
        final int y = height - (narrow ? 22 : 12);
        g.drawString(font, "The Rift " + version, left, y - 10, a | 0xFFE1AA);
        g.drawString(font, game, left, y, a | PALE);
    }

    @Override
    protected void renderPanorama(GuiGraphics g, float partial) {
        RiftBackdrop.draw(g, width, height);
    }
}
