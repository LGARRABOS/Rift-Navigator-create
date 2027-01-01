package team.useless.therift.navigation.content;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Navigation console. Its identifier serves as the identity of the ship that carries it: it travels with it in the
 * block's data (Sable assembly, inter-dimension jump). It keeps the learnt anchors, the selection and the time of the
 * last jump; energy (rotation and cells) is the rift generator's business.
 */
public class RiftConsoleBlockEntity extends BlockEntity {

    private UUID shipId = UUID.randomUUID();
    @Nullable
    private UUID owner;
    private String ownerName = "";
    @Nullable
    private String customName;
    private final Set<UUID> knownAnchors = new LinkedHashSet<>();
    @Nullable
    private UUID selected;
    /** Game time (Overworld) of the last jump. */
    private long lastJumpTick = Long.MIN_VALUE / 2;
    /** Linked daughter ships (console identifier -> last known name). */
    private final Map<UUID, String> daughters = new LinkedHashMap<>();
    /** Mothership this ship is linked to, or null. */
    @Nullable
    private UUID mother;

    public RiftConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.CONSOLE_BE.get(), pos, state);
    }

    public UUID shipId() {
        return shipId;
    }

    /** Short code of the ship, shown in the lists of private anchors. */
    public String shipCode() {
        return "VSX-" + shipId.toString().substring(0, 4).toUpperCase(Locale.ROOT);
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    void setOwner(UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = ownerName;
        setChanged();
    }

    /** The Sable ship that carries this console, or null if it is placed on the ground. */
    @Nullable
    public ServerSubLevel ship() {
        final SubLevel subLevel = level == null || level.isClientSide ? null : Sable.HELPER.getContaining(this);
        return subLevel instanceof ServerSubLevel server && !server.isRemoved() ? server : null;
    }

    /** Name of the ship: Sable name, otherwise name given to the console on an anvil, otherwise "Vaisseau XXXX". */
    public String shipName() {
        final ServerSubLevel ship = ship();
        if (ship != null && ship.getName() != null && !ship.getName().isBlank()) {
            return ship.getName();
        }
        if (customName != null && !customName.isBlank()) {
            return customName;
        }
        return Component.translatable("gui.therift.console.default_ship_name", shipCode()).getString();
    }

    public Set<UUID> knownAnchors() {
        return Collections.unmodifiableSet(knownAnchors);
    }

    /** @return true if the anchor was unknown */
    public boolean learn(UUID anchor) {
        final boolean added = knownAnchors.add(anchor);
        if (selected == null) {
            selected = anchor;
        }
        setChanged();
        return added;
    }

    public void forget(UUID anchor) {
        knownAnchors.remove(anchor);
        if (anchor.equals(selected)) {
            selected = null;
        }
        setChanged();
    }

    @Nullable
    public UUID selected() {
        return selected;
    }

    public void select(@Nullable UUID anchor) {
        if (anchor == null || knownAnchors.contains(anchor)) {
            selected = anchor;
            setChanged();
        }
    }

    public Map<UUID, String> daughters() {
        return Collections.unmodifiableMap(daughters);
    }

    public void addDaughter(UUID id, String name) {
        if (!name.equals(daughters.put(id, name))) {
            setChanged();
        }
    }

    public void removeDaughter(UUID id) {
        if (daughters.remove(id) != null) {
            setChanged();
        }
    }

    @Nullable
    public UUID mother() {
        return mother;
    }

    public void setMother(@Nullable UUID mother) {
        this.mother = mother;
        setChanged();
    }

    public long lastJumpTick() {
        return lastJumpTick;
    }

    public void setLastJumpTick(long tick) {
        lastJumpTick = tick;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putUUID("ship", shipId);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putString("ownerName", ownerName);
        if (customName != null) {
            tag.putString("customName", customName);
        }
        final ListTag known = new ListTag();
        for (UUID id : knownAnchors) {
            known.add(NbtUtils.createUUID(id));
        }
        tag.put("known", known);
        if (selected != null) {
            tag.putUUID("selected", selected);
        }
        tag.putLong("lastJump", lastJumpTick);
        if (!daughters.isEmpty()) {
            final ListTag list = new ListTag();
            for (Map.Entry<UUID, String> e : daughters.entrySet()) {
                final CompoundTag d = new CompoundTag();
                d.putUUID("id", e.getKey());
                d.putString("name", e.getValue());
                list.add(d);
            }
            tag.put("daughters", list);
        }
        if (mother != null) {
            tag.putUUID("mother", mother);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("ship")) {
            shipId = tag.getUUID("ship");
        }
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("ownerName");
        customName = tag.contains("customName") ? tag.getString("customName") : null;
        knownAnchors.clear();
        for (Tag t : tag.getList("known", Tag.TAG_INT_ARRAY)) {
            knownAnchors.add(NbtUtils.loadUUID(t));
        }
        selected = tag.hasUUID("selected") ? tag.getUUID("selected") : null;
        if (tag.contains("lastJump")) {
            lastJumpTick = tag.getLong("lastJump");
        }
        daughters.clear();
        for (Tag t : tag.getList("daughters", Tag.TAG_COMPOUND)) {
            final CompoundTag d = (CompoundTag) t;
            if (d.hasUUID("id")) {
                daughters.put(d.getUUID("id"), d.getString("name"));
            }
        }
        mother = tag.hasUUID("mother") ? tag.getUUID("mother") : null;
    }

    /** Retrieves the name given to the console item on an anvil. */
    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        final Component name = input.get(DataComponents.CUSTOM_NAME);
        customName = name != null ? name.getString() : null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (customName != null) {
            components.set(DataComponents.CUSTOM_NAME, Component.literal(customName));
        }
    }
}
