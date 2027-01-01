package team.useless.therift.dimension.rift;

import net.minecraft.world.phys.Vec3;

/** Orientation of a rift, shared by rendering, measurements and crossings. */
public final class RiftShape {

    private RiftShape() {
    }

    /**
     * Axes of a rift's plane: [0] = width, [1] = height. The height follows the world's vertical, except for a
     * horizontal rift (ship going up or down), where it follows north.
     */
    public static Vec3[] axes(Vec3 normal) {
        final Vec3 reference = Math.abs(normal.y) > 0.9 ? new Vec3(0, 0, -1) : new Vec3(0, 1, 0);
        final Vec3 widthAxis = reference.cross(normal).normalize();
        final Vec3 heightAxis = normal.cross(widthAxis).normalize();
        return new Vec3[]{widthAxis, heightAxis};
    }
}
