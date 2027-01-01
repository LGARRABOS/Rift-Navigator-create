package team.useless.therift.dimension.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Looping sounds on the client (charge, open rift, beam, charger, flywheel, vortex). The owner (block entity, entity)
 * calls {@link #keep} every client tick with the wanted position, volume and pitch; without news for 5 ticks, the sound
 * fades out. A single instance per key.
 */
public final class LoopSounds {

    private static final Map<Object, Loop> LOOPS = new HashMap<>();

    private LoopSounds() {
    }

    /** Keeps the sound {@code event} of key {@code key} running (world position, or null for an interface sound). */
    public static void keep(Object key, SoundEvent event, SoundSource source, Vec3 pos, float volume, float pitch) {
        final Minecraft mc = Minecraft.getInstance();
        // slider at zero: Minecraft cuts the sound before opening it and keeps its channel; restarted every tick, no music got through any
        // more
        if (mc.level == null || mc.options.getSoundSourceVolume(source) <= 0) {
            return;
        }
        Loop loop = LOOPS.get(key);
        if (loop == null || loop.isStopped() || !mc.getSoundManager().isActive(loop) && loop.started) {
            loop = new Loop(event, source, pos == null);
            LOOPS.put(key, loop);
            loop.update(pos, volume, pitch);
            loop.startQuiet();
            mc.getSoundManager().play(loop);
        }
        loop.update(pos, volume, pitch);
        loop.started = true;
        if (LOOPS.size() > 64) {
            LOOPS.values().removeIf(Loop::isStopped);
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {

        private float targetVolume;
        private float targetPitch = 1f;
        private int silentTicks;
        private boolean started;

        Loop(SoundEvent event, SoundSource source, boolean ui) {
            super(event, source, RandomSource.create());
            this.looping = true;
            this.delay = 0;
            this.relative = ui;
            this.attenuation = ui ? SoundInstance.Attenuation.NONE : SoundInstance.Attenuation.LINEAR;
        }

        void update(Vec3 pos, float volume, float pitch) {
            if (pos != null) {
                this.x = pos.x;
                this.y = pos.y;
                this.z = pos.z;
            }
            this.targetVolume = volume;
            this.targetPitch = pitch;
            this.silentTicks = 0;
        }

        /** Almost zero starting volume (fade in); {@code volume} is protected in AbstractSoundInstance. */
        void startQuiet() {
            this.volume = 0.01f;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            silentTicks++;
            final float goal = silentTicks > 5 ? 0f : targetVolume;
            // Short fade in and out: neither click nor abrupt cut.
            volume += (goal - volume) * 0.25f;
            pitch += (targetPitch - pitch) * 0.2f;
            if (silentTicks > 5 && volume < 0.01f) {
                stop();
            }
        }
    }
}
