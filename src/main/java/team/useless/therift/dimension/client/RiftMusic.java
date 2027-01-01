package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.client.menu.RiftMenu;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * Music in The Rift: only the mod's, in survival as in creative. The biome's music replaces the one Minecraft picks
 * (creative, game); without biome music, Minecraft falls back on its normal music ({@code Musics.GAME}) and silence is
 * put in its place. A track of the mod already playing is not cut.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftMusic {
    private RiftMusic() {
    }

    @SubscribeEvent
    public static void selectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        // title screen and its sub-screens
        if (RiftMenu.active() && event.getOriginalMusic() == Musics.MENU) {
            event.setMusic(RiftMenu.music());
            return;
        }
        if (mc.level == null || mc.level.dimension() != RiftWorld.LEVEL) {
            return;
        }
        // boss fight: its music, cut with the fight
        final var battle = team.useless.therift.dimension.content.SoundContent.MUSIC_FOREST_BOSS;
        final boolean fighting = mc.gui.getBossOverlay().shouldPlayMusic();
        final var reef = team.useless.therift.dimension.content.SoundContent.MUSIC_REEF_BOSS;
        if (fighting) {
            // the nearest boss says which one
            final boolean hermit = mc.player != null && !mc.level.getEntitiesOfClass(team.useless.therift.dimension.entity.HermitBoss.class,
                    mc.player.getBoundingBox().inflate(90)).isEmpty();
            event.overrideMusic(new Music(hermit ? reef : battle, 0, 0, true));
            return;
        }
        if (event.getPlayingMusic() != null && (event.getPlayingMusic().getLocation().equals(battle.getId())
                || event.getPlayingMusic().getLocation().equals(reef.getId()))) {
            event.overrideMusic(null);
            return;
        }
        // village invasion: its music is played separately
        if (InvasionMusicClient.playing()) {
            event.overrideMusic(null);
            return;
        }
        // under the gaze: silence, only the heart beats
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
