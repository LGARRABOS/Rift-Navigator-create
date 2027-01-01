package team.useless.therift.dimension.client.menu;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.MenuConfig;
import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.Music;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Replaces Minecraft's title screen with The Rift's (asked by the team, 27 December 2026). Only Minecraft's exact screen is replaced:
 * another mod's stays its own. A button at the top right switches between the two, and the choice is kept. Same principle for the
 * advancement screen ({@link JourneyScreen}).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftMenu {
    private RiftMenu() {
    }

    /** The Rift's menu is chosen, and no world is open. */
    public static boolean active() {
        final Minecraft mc = Minecraft.getInstance();
        return mc.level == null && !mc.isDemo() && MenuConfig.titleScreen();
    }

    /** "Celestial", chosen by the team. */
    public static Music music() {
        return new Music(SoundContent.MUSIC_TITLE, 20, 600, true);
    }

    static void choose(boolean rift) {
        MenuConfig.setTitleScreen(rift);
        Minecraft.getInstance().setScreen(new TitleScreen());
    }

    private static boolean vanilla(Screen screen) {
        return screen != null && screen.getClass() == TitleScreen.class;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void open(ScreenEvent.Opening event) {
        if (vanilla(event.getNewScreen()) && active()) {
            event.setNewScreen(new RiftTitleScreen());
        } else if (event.getNewScreen() != null && event.getNewScreen().getClass() == AdvancementsScreen.class) {
            final Minecraft mc = Minecraft.getInstance();
            if (!swapping) {
                parent = event.getCurrentScreen() instanceof PauseScreen pause ? pause : null;
            }
            if (!broken && MenuConfig.advancements() && mc.player != null) {
                event.setNewScreen(new JourneyScreen(mc.player.connection.getAdvancements(), parent));
            }
        }
    }

    @SubscribeEvent
    public static void addSwitch(ScreenEvent.Init.Post event) {
        if (vanilla(event.getScreen()) && !Minecraft.getInstance().isDemo()) {
            final Component name = Component.translatable("menu.therift.to_rift");
            final RiftMenuButton button = new RiftMenuButton(event.getScreen().width - 24, 6, 18, 18, "rift", name, null, b -> choose(true));
            button.setTooltip(Tooltip.create(name));
            event.addListener(button);
        } else if (event.getScreen().getClass() == AdvancementsScreen.class && !broken) {
            final Component name = Component.translatable("journey.therift.to_rift");
            final RiftMenuButton button = new RiftMenuButton(event.getScreen().width - 24, 6, 18, 18, "rift", name, null,
                    b -> chooseAdvancements(true, parent));
            button.setTooltip(Tooltip.create(name));
            event.addListener(button);
        }
    }

    /** "Config" button of the mod list. */
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        ModList.get().getModContainerById(TheRift.MOD_ID).orElseThrow().registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (mod, from) -> new SettingsScreen(from));
    }

    /** Settings of the mod in the pause menu, left of the mod list: Create has the left of the options. */
    @SubscribeEvent
    public static void addSettings(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof PauseScreen pause) || !pause.showsPauseMenu()) {
            return;
        }
        int x = pause.width - 24, y = 6;
        for (GuiEventListener child : event.getListenersList()) {
            if (child instanceof AbstractWidget widget && widget.getMessage().getContents() instanceof TranslatableContents text
                    && text.getKey().equals("fml.menu.mods")) {
                x = widget.getX() - 23;
                y = widget.getY() + 1;
            }
        }
        event.addListener(settings(x, y, pause));
    }

    static RiftMenuButton settings(int x, int y, Screen from) {
        final Component name = Component.translatable("settings.therift.open");
        final RiftMenuButton button = new RiftMenuButton(x, y, 18, 18, "settings", name, null,
                b -> Minecraft.getInstance().setScreen(new SettingsScreen(from)));
        button.setTooltip(Tooltip.create(name));
        return button;
    }

    // ------------------------------------------------------------------ advancements

    /** Pause menu from which the advancement screen was opened, or null. */
    private static Screen parent;
    private static boolean swapping;
    /** Unreadable map (resource pack): Minecraft's screen stays. */
    private static boolean broken;

    private static Screen vanillaAdvancements(Screen parent) {
        return new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements(), parent);
    }

    static void journeyBroken(Screen parent) {
        broken = true;
        Minecraft.getInstance().setScreen(vanillaAdvancements(parent));
    }

    static void chooseAdvancements(boolean rift, Screen parent) {
        MenuConfig.setAdvancements(rift);
        swapping = true;
        Minecraft.getInstance().setScreen(vanillaAdvancements(parent));
        swapping = false;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        parent = null;
        broken = false;
        JourneyScreen.forget();
    }
}
