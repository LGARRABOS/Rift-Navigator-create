package team.useless.therift.navigation.compat.jade;

import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AccessMode;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.anchor.AnchorRules;
import team.useless.therift.navigation.content.AnchorHolder;
import team.useless.therift.navigation.content.CellChargerBlockEntity;
import team.useless.therift.navigation.content.ConnectorAnchorBlockEntity;
import team.useless.therift.navigation.content.FlywheelBearingBlockEntity;
import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.navigation.content.RiftConnectorBlockEntity;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.content.RiftEmitterBlockEntity;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Jade providers of the mod's blocks. Each writes on the server a small {@link CompoundTag} (Jade synchronises it) and
 * displays it on the client. Labels in grey, values in colour, like Create's engineer's goggles.
 */
final class RiftJadeProviders {

    private RiftJadeProviders() {
    }

    /** Colour of the values (rift violet). */
    private static final ChatFormatting VALUE = ChatFormatting.LIGHT_PURPLE;
    private static final ChatFormatting LABEL = ChatFormatting.GRAY;

    private static ResourceLocation uid(String path) {
        return TheRift.id(path);
    }

    private static MutableComponent line(String key, Object... args) {
        return Component.translatable("jade.therift." + key, args).withStyle(LABEL);
    }

    private static MutableComponent value(Object text) {
        return Component.literal(String.valueOf(text)).withStyle(VALUE);
    }

    private static int percent(double part, double whole) {
        return whole <= 0 ? 0 : (int) Math.round(Math.min(1.0, part / whole) * 100.0);
    }

    @Nullable
    private static AnchorRecord anchor(BlockEntity be, @Nullable UUID id) {
        return id != null && be.getLevel() instanceof ServerLevel level ? AnchorRegistry.get(level.getServer()).get(id) : null;
    }

    /** "RFT-XXXX" or "Name (RFT-XXXX)". */
    private static String anchorLabel(AnchorRecord record) {
        return record.name == null || record.name.isBlank() ? record.code : record.name + " (" + record.code + ")";
    }

    // --- Generator ---

    enum Generator implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return uid("generator");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof RiftGeneratorBlockEntity generator)) {
                return;
            }
            data.putBoolean("charging", generator.isCharging());
            if (generator.isCharging()) {
                data.putDouble("stored", generator.chargeStored());
                data.putDouble("required", generator.chargeRequired());
                final AnchorRecord target = anchor(generator, generator.chargeTarget());
                data.putString("target", target == null ? "?" : anchorLabel(target));
            }
            final ItemStackHandler cells = generator.cells();
            int count = 0;
            for (int i = 0; i < cells.getSlots(); i++) {
                if (!cells.getStackInSlot(i).isEmpty()) {
                    count++;
                }
            }
            data.putInt("cells", count);
            data.putInt("charge", generator.totalCharge());
            data.putInt("capacity", generator.totalCapacity());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            final CompoundTag data = accessor.getServerData();
            if (!data.contains("cells")) {
                return;
            }
            if (data.getBoolean("charging")) {
                final double stored = data.getDouble("stored");
                final double required = data.getDouble("required");
                tooltip.add(line("generator.charging", value(JumpService.kilo(stored)), value(JumpService.kilo(required)),
                        value(percent(stored, required))));
                tooltip.add(line("generator.target", value(data.getString("target"))));
            } else {
                tooltip.add(line("generator.idle"));
            }
            tooltip.add(line("generator.cells", value(data.getInt("cells")), value(data.getInt("charge")),
                    value(data.getInt("capacity"))));
        }
    }

    // --- Console ---

    enum Console implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return uid("console");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof RiftConsoleBlockEntity console)
                    || !(console.getLevel() instanceof ServerLevel level)) {
                return;
            }
            data.putString("code", console.shipCode());
            data.putString("name", console.shipName());
            if (console.owner() != null) {
                data.putString("owner", console.ownerName());
            }
            final AnchorRecord selected = anchor(console, console.selected());
            if (selected != null) {
                data.putString("selected", anchorLabel(selected));
            }
            final long remaining = console.lastJumpTick() + AnchorRules.cooldownTicks()
                    - level.getServer().overworld().getGameTime();
            data.putInt("cooldown", (int) Math.max(0, (remaining + 19) / 20));
            if (selected != null && remaining <= 0) {
                // Refusal of the jump to the chosen anchor (protected zone, blocked space...), recomputed at most once
                // a second: the preview scans the arrival volume.
                final var preview = JumpProblems.get(level, console);
                if (preview != null && preview.failure() != null) {
                    data.putString("problem", Component.Serializer.toJson(preview.failure(), level.registryAccess()));
                } else if (preview != null) {
                    data.putInt("cost", preview.cost());
                }
            }
            data.putInt("known", console.knownAnchors().size());
            data.putInt("daughters", console.daughters().size());
            data.putBoolean("daughter", console.mother() != null);
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            final CompoundTag data = accessor.getServerData();
            if (!data.contains("code")) {
                return;
            }
            tooltip.add(line("console.ship", value(data.getString("name")), value(data.getString("code"))));
            if (data.contains("owner")) {
                tooltip.add(line("console.owner", value(data.getString("owner"))));
            }
            tooltip.add(data.contains("selected")
                    ? line("console.selected", value(data.getString("selected")))
                    : line("console.no_selection"));
            final int cooldown = data.getInt("cooldown");
            final Component problem = data.contains("problem") && accessor.getLevel() != null
                    ? Component.Serializer.fromJson(data.getString("problem"), accessor.getLevel().registryAccess())
                    : null;
            if (cooldown > 0) {
                tooltip.add(line("console.cooldown", value(cooldown)));
            } else if (problem != null) {
                tooltip.add(problem.copy().withStyle(ChatFormatting.RED));
            } else {
                tooltip.add(line("console.ready").withStyle(ChatFormatting.GREEN));
                if (data.contains("cost")) {
                    tooltip.add(line("console.cost", value(data.getInt("cost"))));
                }
            }
            tooltip.add(line("console.known", value(data.getInt("known"))));
            if (data.getInt("daughters") > 0) {
                tooltip.add(line("console.mothership", value(data.getInt("daughters"))));
            }
            if (data.getBoolean("daughter")) {
                tooltip.add(line("console.daughter"));
            }
        }
    }

    // --- Anchors: T1, T2, mothership, connector ---

    enum Anchor implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return uid("anchor");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof AnchorHolder holder)) {
                return;
            }
            final AnchorRecord record = holder.record();
            data.putInt("tier", holder.tier());
            if (record == null) {
                return;
            }
            data.putString("code", record.code);
            if (record.name != null && !record.name.isBlank()) {
                data.putString("name", record.name);
            }
            if (record.owner != null) {
                data.putString("owner", record.ownerName);
            }
            data.putInt("access", record.access.ordinal());
            if (holder instanceof ConnectorAnchorBlockEntity connector) {
                data.putBoolean("occupied", connector.isOccupied());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            final CompoundTag data = accessor.getServerData();
            if (!data.contains("tier")) {
                return;
            }
            if (data.contains("code")) {
                tooltip.add(line("anchor.code", value(data.getString("code"))));
            } else {
                tooltip.add(line("anchor.unregistered"));
            }
            if (data.contains("name")) {
                tooltip.add(line("anchor.name", value(data.getString("name"))));
            }
            tooltip.add(line("anchor.tier." + data.getInt("tier")));
            if (!data.contains("code")) {
                return;
            }
            tooltip.add(data.contains("owner")
                    ? line("anchor.owner", value(data.getString("owner")))
                    : line("anchor.no_owner"));
            final AccessMode access = AccessMode.byOrdinal(data.getInt("access"));
            tooltip.add(line("anchor.access", Component.translatable(access == AccessMode.PRIVATE
                    ? "gui.therift.anchor.access.private" : "gui.therift.anchor.access.public").withStyle(VALUE)));
            if (data.contains("occupied")) {
                tooltip.add(data.getBoolean("occupied")
                        ? line("anchor.occupied").withStyle(ChatFormatting.GOLD)
                        : line("anchor.free").withStyle(ChatFormatting.GREEN));
            }
        }
    }

    // --- Emitters ---

    enum Emitter implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return uid("emitter");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof RiftEmitterBlockEntity emitter) {
                data.putInt("tier", emitter.tier());
                data.putInt("beam", emitter.beamMode());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            final CompoundTag data = accessor.getServerData();
            if (!data.contains("tier")) {
                return;
            }
            tooltip.add(line("emitter.tier", value(data.getInt("tier"))));
            final String beam = switch (data.getInt("beam")) {
                case RiftEmitterBlockEntity.BEAM_CHARGING -> "charging";
                case RiftEmitterBlockEntity.BEAM_RIFT -> "rift";
                default -> "off";
            };
            tooltip.add(line("emitter.beam", Component.translatable("jade.therift.emitter.beam." + beam)
                    .withStyle(VALUE)));
        }
    }

    // --- Flywheel bearing ---

    enum Flywheel implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return uid("flywheel");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof FlywheelBearingBlockEntity flywheel) {
                data.putDouble("stored", flywheel.stored());
                data.putDouble("capacity", flywheel.storageCapacity());
                data.putInt("masses", flywheel.masses());
                data.putBoolean("releasing", flywheel.isReleasing());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            final CompoundTag data = accessor.getServerData();
            if (!data.contains("masses")) {
                return;
            }
            final double stored = data.getDouble("stored");
            final double capacity = data.getDouble("capacity");
            tooltip.add(line("flywheel.stored", value(JumpService.kilo(stored)), value(JumpService.kilo(capacity)),
                    value(percent(stored, capacity))));
            tooltip.add(line("flywheel.masses", value(data.getInt("masses"))));
            tooltip.add(data.getBoolean("releasing")
                    ? line("flywheel.releasing").withStyle(ChatFormatting.GOLD)
                    : line("flywheel.filling"));
        }
    }

    // --- Cell charger ---

    enum Charger implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return uid("charger");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof CellChargerBlockEntity charger)) {
                return;
            }
            final ItemStack cell = charger.inventory().getStackInSlot(CellChargerBlockEntity.CELL_SLOT);
            data.putBoolean("hasCell", !cell.isEmpty());
            if (cell.getItem() instanceof RiftCellItem item) {
                data.putInt("charge", RiftCellItem.charge(cell));
                data.putInt("capacity", item.capacity());
            }
            data.putFloat("progress", charger.progressFraction());
            data.putBoolean("working", charger.canWork());
            data.putInt("dust", charger.inventory().getStackInSlot(CellChargerBlockEntity.DUST_SLOT).getCount());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            final CompoundTag data = accessor.getServerData();
            if (!data.contains("hasCell")) {
                return;
            }
            if (data.getBoolean("hasCell")) {
                final int charge = data.getInt("charge");
                final int capacity = data.getInt("capacity");
                tooltip.add(line("charger.cell", value(charge), value(capacity)));
                if (charge >= capacity) {
                    tooltip.add(line("charger.full").withStyle(ChatFormatting.GREEN));
                } else if (data.getBoolean("working")) {
                    tooltip.add(line("charger.progress", value(Math.round(data.getFloat("progress") * 100f))));
                }
            } else {
                tooltip.add(line("charger.no_cell"));
            }
            tooltip.add(line("charger.dust", value(data.getInt("dust"))));
        }
    }

    // --- Rift connector (the connector anchor has its own line in Anchor) ---

    enum Connector implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return uid("connector");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof RiftConnectorBlockEntity connector && !(connector instanceof AnchorHolder)) {
                data.putBoolean("docked", connector.isDocked());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            final CompoundTag data = accessor.getServerData();
            if (!data.contains("docked")) {
                return;
            }
            tooltip.add(data.getBoolean("docked")
                    ? line("connector.docked").withStyle(ChatFormatting.GOLD)
                    : line("connector.free").withStyle(ChatFormatting.GREEN));
        }
    }
}
