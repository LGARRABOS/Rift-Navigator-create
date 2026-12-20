package fr.luc.therift.navigation.compat.computercraft;

import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.api.RiftJumpEvent;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.content.RiftContent;
import fr.luc.therift.navigation.jump.JumpService;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Compat CC: Tweaked (optionnelle). Seule porte d'entree : {@link #init}, appelee par {@code TheRift} seulement
 * si le mod {@code computercraft} est charge ; aucune classe hors de ce package ne reference CC: Tweaked.
 * <p>
 * Peripheriques : console ({@code rift_console}), generateur ({@code rift_generator}), ancres
 * ({@code rift_anchor}) et palier de volant ({@code flywheel_bearing}). Evenement {@code rift_jump} envoye aux
 * ordinateurs relies a la console d'un vaisseau qui vient de sauter. Voir {@code docs/computercraft.md}.
 */
public final class RiftComputerCraft {

    /** Ordinateurs relies a une console, par identifiant de vaisseau (celui de la console, qui voyage avec elle). */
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
     * Apres un saut reussi : {@code rift_jump} sur chaque ordinateur relie a la console du vaisseau.
     * Arguments : nom du peripherique, code de l'ancre, nom de l'ancre, dimension d'arrivee, distance, cout en UC.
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
                // Ordinateur detache entre-temps : CC le signale par une exception, il sera retire au detach.
            }
        }
    }
}
