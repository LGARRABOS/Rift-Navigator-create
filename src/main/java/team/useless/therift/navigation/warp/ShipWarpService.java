package team.useless.therift.navigation.warp;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3dc;

/**
 * Only point of contact between The Rift and the physics engine of the ships.
 * <p> All the rest of the mod goes through this interface. The day the Simulated Team publishes its official movement
 * API, writing a second implementation will be enough.
 */
public interface ShipWarpService {

    /**
     * Moves a ship, and everything attached to it, to a position.
     * @param ship     the Sable sub-level of the ship
     * @param target   the world of arrival (the same or another dimension)
     * @param position the arrival position of the ship's logical centre
     */
    default WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position) {
        return warp(ship, target, position, null);
    }

    /**
     * Like {@link #warp(ServerSubLevel, ServerLevel, Vector3dc)}, with the linear speed given to the ship on arrival
     * ({@code null} = it keeps its own).
     */
    default WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position,
                            @javax.annotation.Nullable Vector3dc velocity) {
        return warp(ship, target, position, velocity, null);
    }

    /**
     * Like {@link #warp(ServerSubLevel, ServerLevel, Vector3dc, Vector3dc)}, also turning the ship (and its group) by
     * {@code rotation} around its logical position. With a rotation (docking to a connector anchor), the ship arrives
     * motionless and is not levelled.
     */
    WarpResult warp(ServerSubLevel ship, ServerLevel target, Vector3dc position,
                    @javax.annotation.Nullable Vector3dc velocity,
                    @javax.annotation.Nullable org.joml.Quaterniondc rotation);

    /** Current linear speed of the ship (blocks/s), or null. */
    @javax.annotation.Nullable
    org.joml.Vector3d linearVelocity(ServerSubLevel ship);

    /**
     * Identifier of another ship (outside the group of {@code self}: ropes, dockings) whose bounding box touches the
     * given area in this world, or null if the area is free.
     */
    @javax.annotation.Nullable
    java.util.UUID otherShipIn(ServerLevel level, net.minecraft.world.phys.AABB area, ServerSubLevel self);

    static ShipWarpService get() {
        return SableShipWarpService.INSTANCE;
    }
}
