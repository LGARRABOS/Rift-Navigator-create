package team.useless.therift.navigation.warp;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelSerializer;
import team.useless.therift.TheRift;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * Reading and writing a complete Sable sub-level (pose, blocks, block entities, physics data) as NBT, for the rescue
 * snapshots ({@link ShipSnapshots}). The only place that depends on Sable's save format.
 * <p> We call Sable's serialiser ({@code SubLevelSerializer}), the one used for its own saves: the tag contains the
 * UUID, the plot (block sections, block entities, plot coordinates), the pose, the bounding box, the name and the user
 * data. On reading, Sable takes the same plot again ({@code plot_x}, {@code plot_z}): the restoration fails (and
 * returns false) if that plot is still occupied, that is if the ship still exists.
 */
final class SableSnapshotIO {

    private SableSnapshotIO() {
    }

    /** Serialises a sub-level, with its pose in the world. */
    static CompoundTag write(ServerSubLevel subLevel) {
        final SubLevelData data = SubLevelSerializer.toData(subLevel, List.of());
        return data.fullTag().copy();
    }

    /** Recreates a sub-level from {@link #write}, at the recorded pose, motionless. */
    static boolean read(ServerLevel level, CompoundTag data) {
        final CompoundTag tag = data.copy();
        // A restoration puts the ship back at rest.
        tag.remove("linear_velocity");
        tag.remove("angular_velocity");
        final ServerSubLevel subLevel = SubLevelSerializer.fullyLoad(level, SubLevelSerializer.fromData(tag));
        if (subLevel == null) {
            TheRift.LOGGER.error("Sous-niveau {} non recree (plot occupe ou donnees invalides)",
                    tag.hasUUID("uuid") ? tag.getUUID("uuid") : "?");
            return false;
        }
        return true;
    }
}
