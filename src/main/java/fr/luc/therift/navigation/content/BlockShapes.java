package fr.luc.therift.navigation.content;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Formes de collision et de selection qui suivent les modeles : decrites face au nord (comme les modeles), puis
 * tournees comme le blockstate (y pour les quatre faces horizontales, x pour le haut et le bas).
 */
public final class BlockShapes {

    private BlockShapes() {
    }

    /** Une forme par direction, a partir de boites en pixels {x0, y0, z0, x1, y1, z1} face au nord. */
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

    /** Meme rotation que le blockstate : y 90/180/270 pour est/sud/ouest, x 270 pour le haut, x 90 pour le bas. */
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
