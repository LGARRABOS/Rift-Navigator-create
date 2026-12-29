package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.client.menu.RiftMenu;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * Musique dans The Rift : seulement celle du mod, en survie comme en créatif. La musique du biome remplace celle que
 * Minecraft choisit (créatif, jeu) ; sans musique de biome, Minecraft retombe sur sa musique normale
 * ({@code Musics.GAME}) et on met le silence à la place. Un morceau du mod en cours n'est pas coupé.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftMusic {
    private RiftMusic() {
    }

    @SubscribeEvent
    public static void selectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        // ecran titre et ses sous-ecrans
        if (RiftMenu.active() && event.getOriginalMusic() == Musics.MENU) {
            event.setMusic(RiftMenu.music());
            return;
        }
        if (mc.level == null || mc.level.dimension() != RiftWorld.LEVEL) {
            return;
        }
        // combat de boss : sa musique, coupee avec le combat
        final var battle = fr.luc.therift.dimension.content.SoundContent.MUSIC_FOREST_BOSS;
        final boolean fighting = mc.gui.getBossOverlay().shouldPlayMusic();
        final var reef = fr.luc.therift.dimension.content.SoundContent.MUSIC_REEF_BOSS;
        if (fighting) {
            // le boss le plus proche dit laquelle
            final boolean hermit = mc.player != null && !mc.level.getEntitiesOfClass(fr.luc.therift.dimension.entity.HermitBoss.class,
                    mc.player.getBoundingBox().inflate(90)).isEmpty();
            event.overrideMusic(new Music(hermit ? reef : battle, 0, 0, true));
            return;
        }
        if (event.getPlayingMusic() != null && (event.getPlayingMusic().getLocation().equals(battle.getId())
                || event.getPlayingMusic().getLocation().equals(reef.getId()))) {
            event.overrideMusic(null);
            return;
        }
        // invasion du village : sa musique est jouee a part
        if (InvasionMusicClient.playing()) {
            event.overrideMusic(null);
            return;
        }
        // sous le regard : silence, seul le coeur bat
        if (GazeClient.silent()) {
            event.overrideMusic(null);
            return;
        }
        Music music = event.getMusic();
        if (music != null && ours(music)) {
            return;
        }
        Music biome = mc.player == null ? null
                : mc.level.getBiome(mc.player.blockPosition()).value().getBackgroundMusic().orElse(null);
        if (biome != null && ours(biome)) {
            event.setMusic(biome);
            return;
        }
        if (music == null) {
            return;
        }
        SoundInstance playing = event.getPlayingMusic();
        if (playing != null && TheRift.MOD_ID.equals(playing.getLocation().getNamespace())) {
            return;
        }
        event.setMusic(null);
    }

    private static boolean ours(Music music) {
        return music.getEvent().unwrapKey()
                .map(key -> TheRift.MOD_ID.equals(key.location().getNamespace()))
                .orElse(TheRift.MOD_ID.equals(music.getEvent().value().getLocation().getNamespace()));
    }
}
