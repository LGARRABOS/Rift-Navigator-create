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

    private SoundContent() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        final String path = "dimension." + name;
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(TheRift.id(path)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
