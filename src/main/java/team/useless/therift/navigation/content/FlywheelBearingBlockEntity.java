package team.useless.therift.navigation.content;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Flywheel bearing. It counts the flywheel masses placed around it, in the plane perpendicular to its axis (9 x 9 square),
 * and serves as a battery of rotation:
 * <ul>
 * <li>without a redstone signal, it <b>fills up</b>: it takes up to 90% of the network's free capacity (at most {@code
 * masses x outputPerMass} SU) and stores the energy, {@code masses x storagePerMass} kSU.s at most;</li>
 * <li>with a redstone signal (for example that of the charging generator), it <b>releases</b>: it becomes a source that
 * adds {@code masses x outputPerMass} SU to the network as long as it has energy left.</li>
 * </ul> A small source (windmill, modest engine) can thus fill the flywheels between two jumps, and the flywheels provide
 * at once the 16,384 SU of the charge.
 */
public class FlywheelBearingBlockEntity extends GeneratingKineticBlockEntity {

    /** Release speed when the network is not turning. */
    public static final float IDLE_RELEASE_SPEED = 64f;
    /** Radius of the square of masses around the bearing (9 x 9). */
    public static final int RADIUS = 4;

    /** Stored energy, in SU.s. */
    private double stored;
    private int masses;
    private boolean releasing;
    /** Speed (signed) at which the bearing releases. */
    private float releaseSpeed;
    /** Last non-zero speed of the network, to release in the same direction. */
    private float lastNetworkSpeed;
    private int timer;
    private int lastComparator = -1;

    public FlywheelBearingBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.FLYWHEEL_BEARING_BE.get(), pos, state);
    }

    public int masses() {
        return masses;
    }

    public double stored() {
        return stored;
    }

    /** Storage capacity, in SU.s. */
    public double storageCapacity() {
        return masses * RiftConfig.FLYWHEEL_STORAGE_PER_MASS.get() * 1000.0;
    }

    /** Maximum power, in SU. */
    public float maxOutput() {
        return masses * (float) RiftConfig.FLYWHEEL_OUTPUT_PER_MASS.get();
    }

    public boolean isReleasing() {
        return releasing;
    }

    /** Comparator signal: fill from 0 to 15. */
    public int comparatorSignal() {
        final double capacity = storageCapacity();
        if (capacity <= 0 || stored <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.floor(stored / capacity * 15));
    }

    // --- Kinetics ---

    @Override
    public float getGeneratedSpeed() {
        return releasing ? releaseSpeed : 0f;
    }

    @Override
    public float calculateAddedStressCapacity() {
        if (level != null && level.isClientSide) {
            return lastCapacityProvided;
        }
        final float speed = Math.abs(getGeneratedSpeed());
        final float capacity = releasing && speed > 0 ? maxOutput() / speed : 0f;
        lastCapacityProvided = capacity;
        return capacity;
    }

    @Override
    public float calculateStressApplied() {
        if (level != null && level.isClientSide) {
            return lastStressApplied;
        }
        final float speed = Math.abs(getTheoreticalSpeed());
        float impact = 0f;
        if (!releasing && speed > 0 && stored < storageCapacity()) {
            // Free capacity of the network, without counting what the bearing already takes.
            final float own = lastStressApplied * speed;
            final float free = Math.max(0f, capacity - (stress - own));
            impact = Math.min(maxOutput(), free * 0.9f) / speed;
        }
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide) {
            final float spin = Math.abs(getSpeed());
            if (spin != 0) {
                // Humming that follows the speed: 64 rpm = normal pitch.
                team.useless.therift.navigation.client.ClientHooks.loop(this, RiftSounds.FLYWHEEL_SPIN.get(),
                        dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,
                                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition)),
                        0.8f, Math.max(0.5f, Math.min(2.0f, 0.6f + spin / 160f)));
            }
            return;
        }
        if (level == null) {
            return;
        }
        final float speed = getTheoreticalSpeed();
        if (speed != 0 && !releasing) {
            lastNetworkSpeed = speed;
        }

        if (++timer >= 10) {
            timer = 0;
            refresh();
            if (storageCapacity() > 0 && stored >= storageCapacity() && level instanceof net.minecraft.server.level.ServerLevel server) {
                team.useless.therift.dimension.progress.Milestones.awardAround(server, team.useless.therift.TheRift.worldPosition.apply(level,
                        worldPosition.getCenter()), 16, "navigation/flywheel");
            }
        }

        if (releasing) {
            // Energy really provided: share of the network's load that falls to the bearing.
            if (getSpeed() != 0 && capacity > 0) {
                final double share = Math.min(1.0, maxOutput() / capacity);
                stored = Math.max(0, stored - Math.min(stress, capacity) * share / 20.0);
                setChanged();
                if (stored <= 0) {
                    refresh();
                }
            }
        } else if (getSpeed() != 0 && lastStressApplied > 0) {
            stored = Math.min(storageCapacity(), stored + lastStressApplied * Math.abs(speed) / 20.0);
            setChanged();
        }

        final int comparator = comparatorSignal();
        if (comparator != lastComparator) {
            lastComparator = comparator;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /** Neighbour modified (redstone signal, mass placed): re-evaluation at the next tick. */
    public void refreshSoon() {
        timer = 10;
    }

    /** Counts the masses again, chooses the mode and updates the network (twice a second). */
    private void refresh() {
        masses = countMasses();
        stored = Math.min(stored, storageCapacity());
        final boolean wantRelease = level.hasNeighborSignal(worldPosition) && stored > 0 && masses > 0;
        if (wantRelease != releasing) {
            releasing = wantRelease;
            if (releasing) {
                final float current = getTheoreticalSpeed();
                final float reference = current != 0 ? current : lastNetworkSpeed;
                releaseSpeed = reference != 0 ? reference : IDLE_RELEASE_SPEED;
            }
            updateGeneratedRotation();
            sendData();
            return;
        }
        if (hasNetwork()) {
            if (releasing) {
                notifyStressCapacityChange(calculateAddedStressCapacity());
            }
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            getOrCreateNetwork().updateStress();
        }
        sendData();
    }

    private int countMasses() {
        final Direction.Axis axis = getBlockState().getValue(FlywheelBearingBlock.AXIS);
        final int max = RiftConfig.FLYWHEEL_MAX_MASSES.get();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int count = 0;
        for (int a = -RADIUS; a <= RADIUS; a++) {
            for (int b = -RADIUS; b <= RADIUS; b++) {
                if (a == 0 && b == 0) {
                    continue;
                }
                switch (axis) {
                    case X -> pos.setWithOffset(worldPosition, 0, a, b);
                    case Y -> pos.setWithOffset(worldPosition, a, 0, b);
                    case Z -> pos.setWithOffset(worldPosition, a, b, 0);
                }
                if (level.getBlockState(pos).is(RiftContent.FLYWHEEL_MASS.get()) && ++count >= max) {
                    return count;
                }
            }
        }
        return count;
    }

    // --- Engineer's goggles ---

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.flywheel.title")
                .withStyle(ChatFormatting.WHITE)));
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.flywheel.masses",
                masses, (int) maxOutput()).withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.flywheel.stored",
                JumpService.kilo(stored), JumpService.kilo(storageCapacity())).withStyle(ChatFormatting.AQUA)));
        tooltip.add(Component.literal("    ").append(Component.translatable(releasing
                ? "goggles.therift.flywheel.releasing" : "goggles.therift.flywheel.filling")
                .withStyle(releasing ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY)));
        return true;
    }

    // --- Saving ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putDouble("stored", stored);
        tag.putInt("masses", masses);
        tag.putBoolean("releasing", releasing);
        tag.putFloat("releaseSpeed", releaseSpeed);
        tag.putFloat("lastNetworkSpeed", lastNetworkSpeed);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        stored = tag.getDouble("stored");
        masses = tag.getInt("masses");
        releasing = tag.getBoolean("releasing");
        releaseSpeed = tag.getFloat("releaseSpeed");
        lastNetworkSpeed = tag.getFloat("lastNetworkSpeed");
    }
}
