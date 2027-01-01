package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.network.InvasionMusicPayload;
import team.useless.therift.dimension.network.InvasionMusicPayload.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Invasion music, on the Music slider: a thirty-second build-up ending with the alert, a loop during the waves, then an ending depending on the
 * outcome. Each track starts on a sharp hit that covers the fade of the previous one. {@link RiftMusic} silences the biome's music meanwhile.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class InvasionMusicClient {
    /** Duration of the build-up; fades (ticks); silence before the biome's music returns. */
    private static final int RISE = 600, CUT = 8, LEAVE = 60, REST = 100;
    private static Cue cue = Cue.NONE;
    private static boolean hunt;
    private static int left, rest;
    @Nullable
    private static Track track;
    @Nullable
    private static Level last;

    private InvasionMusicClient() {
    }

    public static void receive(InvasionMusicPayload payload) {
        hunt = payload.hunt();
        left = payload.left();
        if (payload.cue() == cue) {
            return;
        }
        cue = payload.cue();
        switch (cue) {
            case FIGHT -> play(Cue.FIGHT);
            case WON, LOST -> play(cue);
            case NONE -> leave(LEAVE);
            default -> { }
        }
    }

    /** Must the biome's music stay silent? */
    static boolean playing() {
        return track != null || rest > 0;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level != last) {
            // another world, or disconnected: the server will say it again
            last = mc.level;
            cue = Cue.NONE;
            leave(CUT);
        }
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        if (cue == Cue.ALERT) {
            left--;
            if (left > 0 && left <= RISE && (track == null || track.cue != Cue.ALERT)) {
                play(Cue.ALERT);
            }
        }
        rest = Math.max(0, rest - 1);
        if (track == null) {
            return;
        }
        track.quiet = SceneHold.active() || mc.gui.getBossOverlay().shouldPlayMusic();
        // a sound cut by the slider at zero stays "active" for Minecraft: we note it ourselves
        final boolean muted = mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0;
        track.cut |= muted;
        if (!track.cut && mc.getSoundManager().isActive(track)) {
            track.heard = true;
        } else if (++track.lost > 20) {
            // loop cut by the slider at zero or a sound reload: it starts again; a finished track gives way
            if (track.cue == Cue.FIGHT) {
                if (!muted) {
                    play(Cue.FIGHT);
                }
            } else if (track.cut || track.heard || track.lost > 100) {
                if (track.cue != Cue.ALERT) {
                    cue = Cue.NONE;
                    rest = REST;
                    track = null;
                }
            }
        }
    }

    private static void play(Cue what) {
        leave(CUT);
        rest = 0;
        track = new Track(sound(what), what);
        final Minecraft mc = Minecraft.getInstance();
        // slider at zero: Minecraft would cut the track before opening it, and keep its channel forever
        if (mc.options.getSoundSourceVolume(SoundSource.MUSIC) > 0) {
            mc.getSoundManager().play(track);
        }
    }

    private static void leave(int ticks) {
        if (track != null) {
            track.fade = 1f / ticks;
            track = null;
            rest = REST;
        }
    }

    private static SoundEvent sound(Cue what) {
        final SoundContent.Battle battle = hunt ? SoundContent.MUSIC_HUNT : SoundContent.MUSIC_SIEGE;
        return switch (what) {
            case ALERT -> battle.alert().get();
            case WON -> battle.won().get();
            case LOST -> battle.lost().get();
            default -> battle.fight().get();
        };
    }

    private static final class Track extends AbstractTickableSoundInstance {
        private final Cue cue;
        /** Share of volume lost each tick, once replaced. */
        private float fade;
        private boolean quiet, heard, cut;
        private int lost;

        Track(SoundEvent sound, Cue cue) {
            super(sound, SoundSource.MUSIC, RandomSource.create());
            this.cue = cue;
            this.looping = cue == Cue.FIGHT;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            volume = Mth.clamp(fade > 0 ? volume - fade : Mth.approach(volume, quiet ? 0 : 1, 0.05f), 0, 1);
            if (fade > 0 && volume <= 0) {
                stop();
            }
        }
    }
}
