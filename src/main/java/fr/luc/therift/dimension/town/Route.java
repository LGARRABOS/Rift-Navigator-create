package fr.luc.therift.dimension.town;

import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Chemin a pied d'un habitant a travers la ville, bien plus long que ceux de Minecraft : cherche par petits bouts, tick apres tick. Portes de bois
 * franchies, cultures contournees, jamais d'eau.
 */
final class Route {
    private static final int MOST = 24_000;

    private record Node(BlockPos pos, double cost, double left) {
    }

    final BlockPos goal;
    private final PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.cost + a.left, b.cost + b.left));
    private final Map<BlockPos, BlockPos> from = new HashMap<>();
    private final Map<BlockPos, Double> costs = new HashMap<>();
    /** Cases a franchir, une fois le chemin trouve. */
    final Deque<BlockPos> steps = new ArrayDeque<>();
    boolean found, failed;

    Route(BlockPos start, BlockPos goal) {
        this.goal = goal;
        costs.put(start, 0.0);
        open.add(new Node(start, 0, start.distManhattan(goal)));
    }

    boolean done() {
        return found || failed;
    }

    /** Rend le nombre de cases regardees. */
    int advance(ServerLevel level, int budget) {
        int seen = 0;
        while (!done() && seen < budget) {
            final Node node = open.poll();
            if (node == null || costs.size() > MOST) {
                failed = true;
                break;
            }
            if (node.cost > costs.get(node.pos)) {
                continue;
            }
            seen++;
            if (node.pos.equals(goal)) {
                for (BlockPos p = node.pos; p != null; p = from.get(p)) {
                    steps.addFirst(p);
                }
                found = true;
                break;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -2; dy--) {
                    final BlockPos next = node.pos.relative(side).above(dy);
                    if (!standable(level, next)) {
                        continue;
                    }
                    // la tete passe : au-dessus de soi pour monter, au-dessus de l'arrivee pour descendre
                    if (dy == 1 && !clear(level, node.pos.above(2)) || dy < 0 && !clear(level, next.above(2)) || dy < -1 && !clear(level, next.above(3))) {
                        continue;
                    }
                    final double cost = node.cost + 1 + (dy == 0 ? 0 : 0.5) + (level.getBlockState(next.below()).getBlock() instanceof FarmBlock ? 6 : 0);
                    if (cost < costs.getOrDefault(next, Double.MAX_VALUE)) {
                        costs.put(next, cost);
                        from.put(next, node.pos);
                        open.add(new Node(next, cost, next.distManhattan(goal)));
                    }
                    break;
                }
            }
        }
        if (done()) {
            open.clear();
            from.clear();
            costs.clear();
        }
        return seen;
    }

    /** Hauteur de ce qui gene le passage a cette case. */
    private static double height(ServerLevel level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()) {
            return 0;
        }
        // on contourne les meubles, on ne monte pas dessus
        if (!state.getFluidState().isEmpty() || state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof BaseEntityBlock || state.getBlock() instanceof CraftingTableBlock
                || state.getBlock() instanceof CartographyTableBlock || state.getBlock() instanceof TownDesk) {
            return 2;
        }
        final VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
    }

    private static boolean clear(ServerLevel level, BlockPos pos) {
        return height(level, pos) == 0;
    }

    /** Un habitant tient-il debout ici ? */
    static boolean standable(ServerLevel level, BlockPos pos) {
        if (!RiftWorld.here(level, pos)) {
            return false;
        }
        final double floor = height(level, pos);
        if (floor > 0.5 || !clear(level, pos.above()) || floor > 0.2 && !clear(level, pos.above(2))) {
            return false;
        }
        if (floor > 0.2) {
            return true;
        }
        final double under = height(level, pos.below());
        return under > 0.85 && under <= 1;
    }

    /** Hauteur exacte des pieds a cette case. */
    static double feet(ServerLevel level, BlockPos pos) {
        final double floor = height(level, pos);
        return floor > 0 && floor <= 0.5 ? pos.getY() + floor : pos.getY() - 1 + Math.min(1, height(level, pos.below()));
    }
}
