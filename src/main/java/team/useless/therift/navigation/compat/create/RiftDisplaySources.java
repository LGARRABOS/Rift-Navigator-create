package team.useless.therift.navigation.compat.create;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.content.RiftContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sources of Create's Display Link (Create is a mandatory dependency: no guard). Each source is registered in the
 * registry {@code create:display_source}, then attached to the mod's block entity types ({@link
 * DisplaySource#BY_BLOCK_ENTITY}) at startup. Names in the Display Link list: {@code therift.display_source.<name>}.
 */
public final class RiftDisplaySources {

    private static final DeferredRegister<DisplaySource> SOURCES =
            DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, TheRift.MOD_ID);

    public static final DeferredHolder<DisplaySource, ConsoleSources.Destination> CONSOLE_DESTINATION =
            SOURCES.register("console_destination", ConsoleSources.Destination::new);
    public static final DeferredHolder<DisplaySource, ConsoleSources.Status> CONSOLE_STATUS =
            SOURCES.register("console_status", ConsoleSources.Status::new);
    public static final DeferredHolder<DisplaySource, ConsoleSources.KnownAnchors> CONSOLE_ANCHORS =
            SOURCES.register("console_anchors", ConsoleSources.KnownAnchors::new);
    public static final DeferredHolder<DisplaySource, GeneratorSources.Charge> GENERATOR_CHARGE =
            SOURCES.register("generator_charge", GeneratorSources.Charge::new);
    public static final DeferredHolder<DisplaySource, GeneratorSources.Cells> GENERATOR_CELLS =
            SOURCES.register("generator_cells", GeneratorSources.Cells::new);
    public static final DeferredHolder<DisplaySource, AnchorCodeSource> ANCHOR_CODE =
            SOURCES.register("anchor_code", AnchorCodeSource::new);
    public static final DeferredHolder<DisplaySource, FlywheelEnergySource> FLYWHEEL_ENERGY =
            SOURCES.register("flywheel_energy", FlywheelEnergySource::new);

    private RiftDisplaySources() {
    }

    public static void register(IEventBus modBus) {
        SOURCES.register(modBus);
        modBus.addListener(RiftDisplaySources::link);
    }

    /** Attaches the sources to the block entities; Create's registries are not thread safe. */
    private static void link(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            final var byType = DisplaySource.BY_BLOCK_ENTITY;
            byType.add(RiftContent.CONSOLE_BE.get(), CONSOLE_DESTINATION.get());
            byType.add(RiftContent.CONSOLE_BE.get(), CONSOLE_STATUS.get());
            byType.add(RiftContent.CONSOLE_BE.get(), CONSOLE_ANCHORS.get());
            byType.add(RiftContent.GENERATOR_BE.get(), GENERATOR_CHARGE.get());
            byType.add(RiftContent.GENERATOR_BE.get(), GENERATOR_CELLS.get());
            byType.add(RiftContent.ANCHOR_BE.get(), ANCHOR_CODE.get());
            byType.add(RiftContent.CONNECTOR_ANCHOR_BE.get(), ANCHOR_CODE.get());
            byType.add(RiftContent.FLYWHEEL_BEARING_BE.get(), FLYWHEEL_ENERGY.get());
        });
    }
}
