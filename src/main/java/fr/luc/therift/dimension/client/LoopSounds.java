package fr.luc.therift.dimension.client;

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
 * Sons en boucle cote client (charge, faille ouverte, rayon, chargeur, volant, vortex). Le proprietaire (entite de
 * bloc, entite) appelle {@link #keep} a chaque tick client avec la position, le volume et la hauteur voulus ; sans
 * nouvelle depuis 5 ticks, le son s'eteint en fondu. Une seule instance par cle.
 */
public final class LoopSounds {

    private static final Map<Object, Loop> LOOPS = new HashMap<>();

    private LoopSounds() {
    }

    /** Garde le son {@code event} de la cle {@code key} en marche (position monde, ou null pour un son d'interface). */
    public static void keep(Object key, SoundEvent event, SoundSource source, Vec3 pos, float volume, float pitch) {
        final Minecraft mc = Minecraft.getInstance();
        // curseur a zero : Minecraft coupe le son avant de l'avoir ouvert et garde son canal ; relance a chaque tick, plus aucune musique ne passait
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

        /** Volume de depart presque nul (fondu d'entree) ; {@code volume} est protege dans AbstractSoundInstance. */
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
            // Fondu court a l'entree et a la sortie : ni clic ni coupure seche.
            volume += (goal - volume) * 0.25f;
            pitch += (targetPitch - pitch) * 0.2f;
            if (silentTicks > 5 && volume < 0.01f) {
                stop();
            }
        }
    }
}
