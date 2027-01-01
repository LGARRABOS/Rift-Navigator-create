package team.useless.therift.navigation.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;

import java.util.UUID;

/**
 * Posted on {@code NeoForge.EVENT_BUS} after each successful jump of a ship, so that other mods update the positions
 * they keep (dockings, cables, waypoints...). Server side only.
 * <p> After a jump to another dimension, the ship's Sable object changes: find it again with {@link #shipId()} in
 * {@link #to()}.
 */
public class RiftJumpEvent extends Event {

    private final UUID shipId;
    private final ServerLevel from;
    private final ServerLevel to;
    private final Vec3 fromPos;
    private final Vec3 toPos;
    private final UUID anchorId;
    private final int distance;
    private final int cost;

    public RiftJumpEvent(UUID shipId, ServerLevel from, ServerLevel to, Vec3 fromPos, Vec3 toPos, UUID anchorId,
                         int distance, int cost) {
        this.shipId = shipId;
        this.from = from;
        this.to = to;
        this.fromPos = fromPos;
        this.toPos = toPos;
        this.anchorId = anchorId;
        this.distance = distance;
        this.cost = cost;
    }

    /** Sable identifier of the ship (stable from one dimension to another). */
    public UUID shipId() {
        return shipId;
    }

    /** Departure world. */
    public ServerLevel from() {
        return from;
    }

    /** World of arrival (the same, or another dimension). */
    public ServerLevel to() {
        return to;
    }

    /** Centre of the ship's bounding box before the jump. */
    public Vec3 fromPos() {
        return fromPos;
    }

    /** Point of arrival (centre of the arrival rift). */
    public Vec3 toPos() {
        return toPos;
    }

    /** Target anchor. */
    public UUID anchorId() {
        return anchorId;
    }

    /** Distance in Overworld equivalent. */
    public int distance() {
        return distance;
    }

    /** Charge units used. */
    public int cost() {
        return cost;
    }

    /** True if the jump changed dimension. */
    public boolean changedDimension() {
        return from != to;
    }
}
