package team.useless.therift.navigation.compat.computercraft;

import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.api.RiftJumpEvent;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CC: Tweaked compat (optional). Only entry point: {@link #init}, called by {@code TheRift} only if the mod {@code
 * computercraft} is loaded; no class outside this package references CC: Tweaked.
 * <p> Peripherals: console ({@code rift_console}), generator ({@code rift_generator}), anchors ({@code rift_anchor})
 * and flywheel bearing ({@code flywheel_bearing}). Event {@code rift_jump} sent to the computers connected to the
 * console of a ship that has just jumped. See {@code docs/computercraft.md}.
 */
public final class RiftComputerCraft {

    /** Computers connected to a console, by ship identifier (that of the console, which travels with it). */
    private static final Map<UUID, Set<IComputerAccess>> CONSOLE_COMPUTERS = new ConcurrentHashMap<>();

    private RiftComputerCraft() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(RiftComputerCraft::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(RiftComputerCraft::onJump);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(PeripheralCapability.get(), RiftContent.CONSOLE_BE.get(),
                (console, side) -> new ConsolePeripheral(console));
        event.registerBlockEntity(PeripheralCapability.get(), RiftContent.GENERATOR_BE.get(),
                (generator, side) -> new GeneratorPeripheral(generator));
        event.registerBlockEntity(PeripheralCapability.get(), RiftContent.ANCHOR_BE.get(),
                (anchor, side) -> new AnchorPeripheral(anchor));
        event.registerBlockEntity(PeripheralCapability.get(), RiftContent.CONNECTOR_ANCHOR_BE.get(),
                (anchor, side) -> new AnchorPeripheral(anchor));
        event.registerBlockEntity(PeripheralCapability.get(), RiftContent.FLYWHEEL_BEARING_BE.get(),
                (bearing, side) -> new FlywheelPeripheral(bearing));
    }

    static void attach(UUID shipId, IComputerAccess computer) {
        CONSOLE_COMPUTERS.computeIfAbsent(shipId, id -> ConcurrentHashMap.newKeySet()).add(computer);
    }

    static void detach(UUID shipId, IComputerAccess computer) {
        CONSOLE_COMPUTERS.computeIfPresent(shipId, (id, set) -> {
            set.remove(computer);
            return set.isEmpty() ? null : set;
        });
    }

    /**
     * After a successful jump: {@code rift_jump} on each computer connected to the ship's console. Arguments: name of
     * the peripheral, code of the anchor, name of the anchor, dimension of arrival, distance, cost in units.
     */
    private static void onJump(RiftJumpEvent event) {
        if (CONSOLE_COMPUTERS.isEmpty()) {
            return;
        }
        final ServerLevel to = event.to();
        final var ship = JumpService.findShip(to, event.shipId());
        final RiftConsoleBlockEntity console = ship == null ? null : JumpService.findConsole(ship);
        if (console == null) {
            return;
        }
        final Set<IComputerAccess> computers = CONSOLE_COMPUTERS.get(console.shipId());
        if (computers == null) {
            return;
        }
        final AnchorRecord anchor = AnchorRegistry.get(to.getServer()).get(event.anchorId());
        final String code = anchor == null ? null : anchor.code;
        final String name = anchor == null ? null : anchor.name;
        for (IComputerAccess computer : computers) {
            try {
                computer.queueEvent("rift_jump", computer.getAttachmentName(), code, name,
                        to.dimension().location().toString(), event.distance(), event.cost());
            } catch (RuntimeException ignored) {
                // Computer detached in the meantime: CC reports it with an exception, it will be removed on detach.
            }
        }
    }
}
