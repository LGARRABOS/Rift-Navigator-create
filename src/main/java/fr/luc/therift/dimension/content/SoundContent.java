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

    /** Musique de l'ecran titre : « Celestial » (choix de Luc, 27 decembre 2026). */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_TITLE = sound("music.title");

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

    // Cris des creatures paisibles (voix synthetiques, tools/creature_voices/ ; 4 cris habituels, 2 coups, 1 mort).
    public static final Cries CLOUD_BIRD = cries("cloud_bird");
    public static final Cries CRYSTAL_TURTLE = cries("crystal_turtle");
    public static final Cries ISLE_GLIDER = cries("isle_glider");
    public static final Cries PRISM_MOTH = cries("prism_moth");
    public static final Cries FIREFLY = cries("firefly");
    public static final Cries RIFT_FISH = cries("rift_fish");
    public static final Cries GLEANER = cries("gleaner");
    public static final Cries RIFT_RAY = cries("rift_ray");
    public static final Cries SKY_WHALE = cries("sky_whale");

    // Gardien sylvestre et donjon de la foret petrifiee (valides par Luc le 24 decembre 2026).
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_AMBIENT = sound("creature.sylvan_guardian.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_WAKE = sound("creature.sylvan_guardian.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_SLAM = sound("creature.sylvan_guardian.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_SWEEP = sound("creature.sylvan_guardian.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_ROOTS = sound("creature.sylvan_guardian.roots");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_EXHAUSTED = sound("creature.sylvan_guardian.exhausted");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_HURT_HEART = sound("creature.sylvan_guardian.hurt_heart");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_HURT_BARK = sound("creature.sylvan_guardian.hurt_bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_CRIT_HEART = sound("creature.sylvan_guardian.crit_heart");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_CRIT_BARK = sound("creature.sylvan_guardian.crit_bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_ROAR = sound("creature.sylvan_guardian.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_STEP = sound("creature.sylvan_guardian.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_DEATH = sound("creature.sylvan_guardian.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_IMMORTAL = sound("creature.sylvan_guardian.immortal");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_SHIELD_HIT = sound("creature.sylvan_guardian.shield_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_SHIELD_BREAK = sound("creature.sylvan_guardian.shield_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARENA_LOCK = sound("dungeon.arena_lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARENA_UNLOCK = sound("dungeon.arena_unlock");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARENA_WARNING = sound("dungeon.arena_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUZZLE_NOTE_1 = sound("dungeon.puzzle_note_1");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUZZLE_NOTE_2 = sound("dungeon.puzzle_note_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUZZLE_NOTE_3 = sound("dungeon.puzzle_note_3");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUZZLE_NOTE_4 = sound("dungeon.puzzle_note_4");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUZZLE_TURN = sound("dungeon.puzzle_turn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUZZLE_WRONG = sound("dungeon.puzzle_wrong");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUZZLE_SOLVED = sound("dungeon.puzzle_solved");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRAZIER_LIGHT = sound("dungeon.brazier_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_AMBIENT = sound("dungeon.well_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOLEM_AMBIENT = sound("creature.bark_golem.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOLEM_HURT = sound("creature.bark_golem.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOLEM_DEATH = sound("creature.bark_golem.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOLEM_SPAWN = sound("creature.bark_golem.spawn");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNGEON_PART_PLACED = sound("dungeon.part_placed");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNGEON_MECHANISM_REPAIRED = sound("dungeon.mechanism_repaired");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNGEON_MECHANISM_CHARGE = sound("dungeon.mechanism_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNGEON_DOOR_OPEN = sound("dungeon.door_open");
    /** Musique du combat : « Juggernaut ». */
    /** Donjon des recifs (tools/make_reef_dungeon.py). */
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_BELL = sound("dungeon.tide_bell"), REEF_GONG = sound("dungeon.reef_gong"),
            LAKE_DRAIN = sound("dungeon.lake_drain"), HERMIT_AMBIENT = sound("creature.reef_hermit.ambient"),
            HERMIT_ROAR = sound("creature.reef_hermit.roar"), HERMIT_CLAW = sound("creature.reef_hermit.claw"),
            MOSS_CRAB_AMBIENT = sound("creature.moss_crab.ambient"), MUSIC_REEF_BOSS = sound("music.reef_boss");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_FOREST_BOSS = sound("music.forest_boss");

    /** Musique d'une invasion : montee pendant l'alerte, boucle pendant les vagues, fin selon l'issue ({@code tools/invasion_music}). */
    public record Battle(DeferredHolder<SoundEvent, SoundEvent> alert, DeferredHolder<SoundEvent, SoundEvent> fight, DeferredHolder<SoundEvent, SoundEvent> won,
                         DeferredHolder<SoundEvent, SoundEvent> lost) {
    }

    /** Recifs et foret : un quartier a defendre ; cristaux : la chasse aux joueurs. */
    public static final Battle MUSIC_SIEGE = battle("siege"), MUSIC_HUNT = battle("hunt");

    /** Les trois sons d'une creature : cri habituel, coup recu, mort. */
    public record Cries(DeferredHolder<SoundEvent, SoundEvent> ambient, DeferredHolder<SoundEvent, SoundEvent> hurt,
                        DeferredHolder<SoundEvent, SoundEvent> death) {
    }

    private SoundContent() {
    }

    /** Pierre de reapparition qui s'ouvre. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WAKING_STONE = sound("waking_stone");
    public static final DeferredHolder<SoundEvent, SoundEvent> WAKING_COCOON = sound("waking_cocoon");
    public static final DeferredHolder<SoundEvent, SoundEvent> WAKING_COCOON_OPEN = sound("waking_cocoon_open");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return register("dimension." + name);
    }

    private static Battle battle(String id) {
        final String name = "music.invasion_" + id;
        return new Battle(sound(name + "_alert"), sound(name + "_fight"), sound(name + "_won"), sound(name + "_lost"));
    }

    private static Cries cries(String id) {
        return new Cries(sound("creature." + id + ".ambient"), sound("creature." + id + ".hurt"),
                sound("creature." + id + ".death"));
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
