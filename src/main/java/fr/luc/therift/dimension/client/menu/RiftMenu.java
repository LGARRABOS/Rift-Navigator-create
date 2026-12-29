package fr.luc.therift.dimension.client.menu;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.MenuConfig;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Remplace l'ecran titre de Minecraft par celui de The Rift (demande de Luc, 27 decembre 2026). Seul l'ecran exact de Minecraft est
 * remplace : celui d'un autre mod reste le sien. Un bouton en haut a droite passe de l'un a l'autre, et le choix est garde.
 * Meme principe pour l'ecran des succes ({@link JourneyScreen}).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftMenu {
    private RiftMenu() {
    }

    /** Le menu de The Rift est choisi, et aucun monde n'est ouvert. */
    public static boolean active() {
        final Minecraft mc = Minecraft.getInstance();
        return mc.level == null && !mc.isDemo() && MenuConfig.titleScreen();
    }

    /** « Celestial », choisie par Luc. */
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
            if (!broken && MenuConfig.advancements() && begun()) {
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
        } else if (event.getScreen().getClass() == AdvancementsScreen.class && begun()) {
            final Component name = Component.translatable("journey.therift.to_rift");
            final RiftMenuButton button = new RiftMenuButton(event.getScreen().width - 24, 6, 18, 18, "rift", name, null,
                    b -> chooseAdvancements(true, parent));
            button.setTooltip(Tooltip.create(name));
            event.addListener(button);
        }
    }

    // ------------------------------------------------------------------ succes

    /** Menu pause d'ou l'ecran des succes a ete ouvert, ou null. */
    private static Screen parent;
    private static boolean swapping;
    /** Carte illisible (pack de ressources) : l'ecran de Minecraft reste. */
    private static boolean broken;

    /** Le joueur a commence l'aventure : avant, l'ecran de Minecraft reste (ailleurs que dans The Rift, un joueur n'a peut-etre que ses succes). */
    private static boolean begun() {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        final ClientAdvancements known = mc.player.connection.getAdvancements();
        return RiftWorld.isRift(mc.player.level()) || known.get(TheRift.id("adventure/root")) != null || known.get(TheRift.id("life/root")) != null
                || known.get(TheRift.id("navigation/root")) != null;
    }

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
