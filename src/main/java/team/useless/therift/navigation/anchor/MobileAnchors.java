package team.useless.therift.navigation.anchor;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Anchors aboard (mothership, connector anchor on a ship): copies into the record the position of the block in the
 * world, the top of the ship and its Sable identifier. Jumps read the record at the moment of the jump: so the arrival
 * follows the ship. Without an update (ship unloaded or disassembled), the anchor becomes unavailable after {@link
 * AnchorRules#MOTHERSHIP_STALE_TICKS}.
 */
public final class MobileAnchors {

    private MobileAnchors() {
    }

    /**
     * Connector anchor on the ground: if its ship has just been disassembled, it becomes a fixed anchor again, at this
     * spot.
     */
    public static void landed(ServerLevel level, BlockPos pos, @Nullable AnchorRecord record) {
        if (record == null || !record.mobile && record.mothership == null && record.pos.equals(pos)
                && record.dimension == level.dimension()) {
            return;
        }
        record.mobile = false;
        record.mothership = null;
        record.dimension = level.dimension();
        record.pos = pos.immutable();
        record.blockPos = pos.immutable();
        AnchorRegistry.get(level.getServer()).setDirty();
    }

    /** To be called twice a second on the server for an anchor block aboard a ship. */
    public static void track(ServerLevel level, BlockPos blockPos, @Nullable AnchorRecord record) {
        if (record == null || !(Sable.HELPER.getContaining(level, blockPos) instanceof ServerSubLevel ship)
                || ship.isRemoved()) {
            return;
        }
        final Vec3 world = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(blockPos));
        final BlockPos pos = BlockPos.containing(world);
        final boolean moved = record.dimension != level.dimension() || !record.pos.equals(pos)
                || !ship.getUniqueId().equals(record.mothership) || !blockPos.equals(record.blockPos);
        record.dimension = level.dimension();
        record.pos = pos;
        record.blockPos = blockPos.immutable();
        record.mothership = ship.getUniqueId();
        record.topY = ship.boundingBox().maxY();
        record.lastSeen = level.getServer().overworld().getGameTime();
        if (moved) {
            AnchorRegistry.get(level.getServer()).setDirty();
        }
    }
}
