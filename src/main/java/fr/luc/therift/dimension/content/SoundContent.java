package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sons de la dimension ({@code therift:dimension.<nom>}). Fichiers et {@code sounds.json} generes par
 * {@code tools/make_sounds.py}. Musique : morceaux de Scott Buckley (CC BY 4.0, voir {@code CREDITS.md}), jouee par le
 * champ {@code music} des biomes ({@code tools/make_rift_world.py}).
 */
public final class SoundContent {

    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, TheRift.MOD_ID);

    /** Musique de l'abime : « Katabasis I ». */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_ABYSS = sound("music.abyss");

    /** Musique de l'ile de crash : « The Spaces Between ». */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_CRASH_ISLAND = sound("music.crash_island");

    /** Musique des recifs et des iles ordinaires : « Aurora ». */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_REEFS = sound("music.reefs");

    /** Voix du boss final, sans paroles ({@code client/RiftVoiceOverlay}). */
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE = sound("voice");
    /** Bip de chaque lettre qui s'ecrit pendant la scene de la voix. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_LETTER = sound("voice_letter");
    /** Musique sinistre de cette scene, en boucle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_MUSIC = sound("voice_music");

    // Sons de faille communs a la navigation et aux failles naturelles (identifiants navigation.* gardes).
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_WARNING = shared("rift_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_OPEN = shared("rift_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_AMBIENT = shared("rift_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_CLOSE = shared("rift_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_TRANSIT = shared("rift_transit");
    public static final DeferredHolder<SoundEvent, SoundEvent> PASSAGE_VORTEX = shared("passage_vortex");

    /** Boucle des machines de faille (la meme que le chargeur de cellules). */
    public static final DeferredHolder<SoundEvent, SoundEvent> MACHINE_WORK = shared("charger_work");

    private SoundContent() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return register("dimension." + name);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> shared(String name) {
        return register("navigation." + name);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(TheRift.id(path)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
