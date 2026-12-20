package fr.luc.therift.navigation.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.anchor.AnchorRules;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.jump.Fleet;
import fr.luc.therift.navigation.jump.JumpService;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Peripherique {@code rift_console} : la console de navigation d'un vaisseau. Lecture de l'etat, choix de l'ancre,
 * apercu et lancement du saut. {@link #jump} passe par {@link JumpService#startCharge} comme le bouton de l'ecran :
 * memes controles (acces de l'ancre, cout, recharge, espace libre), aucune modification d'ancre possible.
 * Toutes les methodes s'executent sur le fil du serveur ({@code mainThread = true}).
 */
public class ConsolePeripheral implements IPeripheral {

    private final RiftConsoleBlockEntity console;

    ConsolePeripheral(RiftConsoleBlockEntity console) {
        this.console = console;
    }

    @Override
    public String getType() {
        return "rift_console";
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof ConsolePeripheral p && p.console == console;
    }

    @Override
    public Object getTarget() {
        return console;
    }

    @Override
    public void attach(IComputerAccess computer) {
        RiftComputerCraft.attach(console.shipId(), computer);
    }

    @Override
    public void detach(IComputerAccess computer) {
        RiftComputerCraft.detach(console.shipId(), computer);
    }

    // --- Identite ---

    @LuaFunction(mainThread = true)
    public final String getShipId() {
        return console.shipCode();
    }

    @LuaFunction(mainThread = true)
    public final String getName() {
        return console.shipName();
    }

    @LuaFunction(mainThread = true)
    @Nullable
    public final String getOwner() {
        return console.ownerName().isEmpty() ? null : console.ownerName();
    }

    @LuaFunction(mainThread = true)
    public final boolean isOnShip() {
        return console.ship() != null;
    }

    // --- Ancres ---

    /** Ancres apprises, avec la distance depuis le vaisseau (-1 si inconnue) ; une ancre disparue a {@code missing}. */
    @LuaFunction(mainThread = true)
    public final List<Map<String, Object>> getKnownAnchors() throws LuaException {
        final MinecraftServer server = server();
        final AnchorRegistry registry = AnchorRegistry.get(server);
        final List<Map<String, Object>> list = new ArrayList<>();
        for (UUID id : console.knownAnchors()) {
            final AnchorRecord record = registry.get(id);
            if (record == null) {
                final Map<String, Object> missing = new LinkedHashMap<>();
                missing.put("missing", true);
                list.add(missing);
                continue;
            }
            final Map<String, Object> table = LuaTables.anchor(record);
            table.put("distance", distanceTo(server, record));
            table.put("selected", id.equals(console.selected()));
            list.add(table);
        }
        return list;
    }

    @LuaFunction(mainThread = true)
    @Nullable
    public final Map<String, Object> getSelected() throws LuaException {
        final MinecraftServer server = server();
        final AnchorRecord record = console.selected() == null ? null : AnchorRegistry.get(server).get(console.selected());
        if (record == null) {
            return null;
        }
        final Map<String, Object> table = LuaTables.anchor(record);
        table.put("distance", distanceTo(server, record));
        return table;
    }

    /** Selectionne une ancre apprise par son code (RFT-XXXX). Renvoie true, ou false si le code est inconnu. */
    @LuaFunction(mainThread = true)
    public final boolean selectAnchor(String code) throws LuaException {
        final UUID id = findKnown(code);
        if (id == null) {
            return false;
        }
        console.select(id);
        return true;
    }

    /** Secondes de recharge restantes avant le prochain saut (0 = pret). */
    @LuaFunction(mainThread = true)
    public final int getCooldown() throws LuaException {
        return JumpService.cooldownSeconds(server(), console);
    }

    /** Portee maximale d'un saut, en blocs (equivalent Overworld). */
    @LuaFunction(mainThread = true)
    public final int getMaxRange() {
        return AnchorRules.maxRange();
    }

    // --- Saut ---

    /**
     * Apercu du saut vers l'ancre donnee (ou l'ancre selectionnee) : {@code ok}, {@code reason} et {@code reasonKey}
     * si impossible, {@code cost} (UC), {@code charge} (UC dans les cellules), {@code distance}, {@code range},
     * {@code cooldown}. Ne lance rien.
     */
    @LuaFunction(mainThread = true)
    public final Map<String, Object> inspect(Optional<String> code) throws LuaException {
        final MinecraftServer server = server();
        final UUID anchorId = target(code);
        final JumpService.Preview preview = JumpService.preview(server, console, anchorId);
        final JumpService.ShipState state = JumpService.inspect(console);
        final Map<String, Object> table = new LinkedHashMap<>();
        table.put("ok", preview.failure() == null);
        if (preview.failure() != null) {
            final Component reason = LuaTables.reason(preview.failure());
            table.put("reason", reason.getString());
            table.put("reasonKey", LuaTables.reasonKey(reason));
        }
        final AnchorRecord record = anchorId == null ? null : AnchorRegistry.get(server).get(anchorId);
        if (record != null) {
            table.put("anchor", record.code);
        }
        table.put("cost", preview.cost());
        table.put("distance", preview.distance());
        table.put("range", AnchorRules.maxRange());
        table.put("charge", state.generator() == null ? 0 : state.generator().totalCharge());
        table.put("cooldown", JumpService.cooldownSeconds(server, console));
        table.put("blocks", state.blocks());
        table.put("emitterTier", state.emitterTier());
        return table;
    }

    /** {@code true}, ou {@code false} et le motif. */
    @LuaFunction(mainThread = true)
    public final MethodResult canJump(Optional<String> code) throws LuaException {
        final JumpService.Preview preview = JumpService.preview(server(), console, target(code));
        if (preview.failure() == null) {
            return MethodResult.of(true);
        }
        return MethodResult.of(false, LuaTables.reason(preview.failure()).getString());
    }

    /**
     * Lance le saut comme le bouton de la console : charge en rotation du generateur, puis faille. Renvoie
     * {@code true} si la charge a commence, sinon {@code false} et le motif.
     */
    @LuaFunction(mainThread = true)
    public final MethodResult jump(Optional<String> code) throws LuaException {
        final MinecraftServer server = server();
        final UUID anchorId = target(code);
        if (anchorId == null) {
            return MethodResult.of(false, Component.translatable("status.therift.anchor_unknown").getString());
        }
        final Component[] feedback = new Component[1];
        final boolean started = JumpService.startCharge(server, console, anchorId, null, message -> feedback[0] = message);
        if (started) {
            return MethodResult.of(true);
        }
        return MethodResult.of(false, feedback[0] == null ? null : LuaTables.reason(feedback[0]).getString());
    }

    /** Annule la charge en cours. Renvoie true si une charge a ete annulee. */
    @LuaFunction(mainThread = true)
    public final boolean cancel() {
        final var generator = JumpService.inspect(console).generator();
        if (generator == null || !generator.isCharging()) {
            return false;
        }
        generator.stopCharge();
        return true;
    }

    // --- Flotte ---

    /**
     * Flotte : {@code dockedTo} (nom de ce a quoi le vaisseau est amarre), {@code mother} (vaisseau-mere amarre),
     * {@code daughters} (vaisseaux fille amarres), {@code linked} (vaisseaux lies a cette console : name, linked,
     * state, dimension, distance).
     */
    @LuaFunction(mainThread = true)
    public final Map<String, Object> getFleet() throws LuaException {
        final MinecraftServer server = server();
        final Map<String, Object> table = new LinkedHashMap<>();
        final ServerSubLevel ship = console.ship();
        if (ship != null) {
            table.put("dockedTo", Fleet.dockedTo(ship));
            final RiftConsoleBlockEntity mother = Fleet.dockedMother(ship);
            if (mother != null) {
                table.put("mother", mother.shipName());
            }
            final List<String> daughters = new ArrayList<>();
            for (RiftConsoleBlockEntity daughter : Fleet.dockedDaughters(ship)) {
                daughters.add(daughter.shipName());
            }
            table.put("daughters", daughters);
        }
        final List<Map<String, Object>> linked = new ArrayList<>();
        for (Fleet.Member member : Fleet.members(server, console)) {
            final Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", member.name());
            m.put("linked", member.linked());
            m.put("state", member.state()); // docked, away ou unloaded
            m.put("dimension", member.dimension());
            m.put("distance", member.distance());
            linked.add(m);
        }
        table.put("linked", linked);
        return table;
    }

    // --- Outils ---

    private MinecraftServer server() throws LuaException {
        if (console.isRemoved() || console.getLevel() == null || console.getLevel().getServer() == null) {
            throw new LuaException("Console is no longer loaded");
        }
        return console.getLevel().getServer();
    }

    private int distanceTo(MinecraftServer server, AnchorRecord record) {
        if (!(console.getLevel() instanceof ServerLevel from)) {
            return -1;
        }
        final Vec3 pos = JumpService.worldPosition(console);
        return JumpService.distance(server, from, pos, record);
    }

    /** Ancre visee : le code donne (doit etre appris), sinon l'ancre selectionnee. */
    @Nullable
    private UUID target(Optional<String> code) throws LuaException {
        if (code.isPresent()) {
            final UUID id = findKnown(code.get());
            if (id == null) {
                throw new LuaException("Unknown anchor code: " + code.get());
            }
            return id;
        }
        return console.selected();
    }

    @Nullable
    private UUID findKnown(String code) throws LuaException {
        final AnchorRegistry registry = AnchorRegistry.get(server());
        for (UUID id : console.knownAnchors()) {
            final AnchorRecord record = registry.get(id);
            if (record != null && record.code.equalsIgnoreCase(code.trim())) {
                return id;
            }
        }
        return null;
    }
}
