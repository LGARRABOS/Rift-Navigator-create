package team.useless.therift.navigation.content;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Collision and selection shapes that follow the models: described facing north (like the models), then turned like the
 * blockstate (y for the four horizontal faces, x for up and down).
 */
public final class BlockShapes {

    private BlockShapes() {
    }

    /** One shape per direction, from boxes in pixels {x0, y0, z0, x1, y1, z1} facing north. */
    public static Map<Direction, VoxelShape> rotations(double[]... boxes) {
        final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction d : Direction.values()) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                shape = Shapes.or(shape, rotate(b, d));
            }
            shapes.put(d, shape.optimize());
        }
        return shapes;
    }

    private static VoxelShape rotate(double[] b, Direction facing) {
        final double[] p = point(b[0], b[1], b[2], facing);
        final double[] q = point(b[3], b[4], b[5], facing);
        return Block.box(Math.min(p[0], q[0]), Math.min(p[1], q[1]), Math.min(p[2], q[2]),
                Math.max(p[0], q[0]), Math.max(p[1], q[1]), Math.max(p[2], q[2]));
    }

    /** Same rotation as the blockstate: y 90/180/270 for east/south/west, x 270 for up, x 90 for down. */
    private static double[] point(double x, double y, double z, Direction facing) {
        return switch (facing) {
            case EAST -> new double[]{16 - z, y, x};
            case SOUTH -> new double[]{16 - x, y, 16 - z};
            case WEST -> new double[]{z, y, 16 - x};
            case UP -> new double[]{x, 16 - z, y};
            case DOWN -> new double[]{x, z, 16 - y};
            default -> new double[]{x, y, z};
        };
    }
}
