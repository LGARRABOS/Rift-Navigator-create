package fr.luc.therift.navigation.content;

import fr.luc.therift.TheRift;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sons de la navigation ({@code therift:navigation.<nom>}). Fichiers, {@code sounds.json} et sous-titres generes par
 * {@code tools/make_sounds.py} : ajouter un son la-bas (fonction de synthese + sous-titre) puis ici.
 */
public final class RiftSounds {

    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, TheRift.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> GENERATOR_CHARGE_START = sound("generator_charge_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> GENERATOR_CHARGE_LOOP = sound("generator_charge_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> GENERATOR_CHARGE_READY = sound("generator_charge_ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> JUMP_COUNTDOWN = sound("jump_countdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_WARNING = sound("rift_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_OPEN = sound("rift_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_AMBIENT = sound("rift_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_CLOSE = sound("rift_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> JUMP_DEPART = sound("jump_depart");
    public static final DeferredHolder<SoundEvent, SoundEvent> JUMP_ARRIVE = sound("jump_arrive");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARRIVAL_SIREN = sound("arrival_siren");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARRIVAL_BELL = sound("arrival_bell");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_TEAR = sound("rift_tear");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_TRANSIT = sound("rift_transit");
    public static final DeferredHolder<SoundEvent, SoundEvent> PASSAGE_VORTEX = sound("passage_vortex");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMITTER_BEAM = sound("emitter_beam");
    public static final DeferredHolder<SoundEvent, SoundEvent> CONSOLE_LEARN = sound("console_learn");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_ENGRAVE = sound("anchor_engrave");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_SCAN = sound("anchor_scan");
    public static final DeferredHolder<SoundEvent, SoundEvent> CONNECTOR_EXTEND = sound("connector_extend");
    public static final DeferredHolder<SoundEvent, SoundEvent> CONNECTOR_DOCK = sound("connector_dock");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGER_WORK = sound("charger_work");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLYWHEEL_SPIN = sound("flywheel_spin");

    private RiftSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        final String path = "navigation." + name;
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(TheRift.id(path)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
