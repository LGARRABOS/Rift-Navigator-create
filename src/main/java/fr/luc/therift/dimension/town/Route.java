package fr.luc.therift.dimension.town;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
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
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Chemin a pied d'un habitant a travers la ville, bien plus long que ceux de Minecraft : cherche par petits bouts, tick apres tick. Il prefere les rues et les
 * chemins, et coupe les angles. Portes de bois
 * franchies, cultures contournees, jamais d'eau.
 */
final class Route {
    private static final int MOST = 40_000, STRAIGHT = 12;
    /** Hors des rues, une case coute plus cher : on suit donc les chemins, sauf si le detour est vraiment long. */
    private static final double SOIL = 2.4, FIELD = 7, DOOR = 3, EDGE = 0.4;
    private static final TagKey<Block> SOFT = TagKey.create(Registries.BLOCK, TheRift.id("biome_soil"));

    private record Node(BlockPos pos, double cost, double left) {
    }

    final BlockPos goal;
    private final PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.cost + a.left, b.cost + b.left));
    private final Map<BlockPos, BlockPos> from = new HashMap<>();
    private final Map<BlockPos, Double> costs = new HashMap<>();
    /** Cases a franchir, une fois le chemin trouve. */
    final Deque<BlockPos> steps = new ArrayDeque<>();
    boolean found, failed, straight;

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
            int around = 0;
            final double here = node.cost + 1;
            final Map<BlockPos, Double> ways = new HashMap<>();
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
                    ways.put(next, here + (dy == 0 ? 0 : 0.5) + ground(level, next) - 1);
                    around++;
                    break;
                }
            }
            // au milieu de la rue plutot que contre ses murs
            final double edge = around < 4 ? EDGE : 0;
            ways.forEach((next, way) -> {
                final double cost = way + edge;
                if (cost < costs.getOrDefault(next, Double.MAX_VALUE)) {
                    costs.put(next, cost);
                    from.put(next, node.pos);
                    open.add(new Node(next, cost, next.distManhattan(goal) * 1.2));
                }
            });
        }
        if (done()) {
            open.clear();
            from.clear();
            costs.clear();
        }
        return seen;
    }

    private static double ground(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof DoorBlock) {
            return DOOR;
        }
        final BlockState under = level.getBlockState(pos.below());
        return under.getBlock() instanceof FarmBlock ? FIELD : under.is(SOFT) ? SOIL : 1;
    }

    /** Coupe les angles : la ou l'on va tout droit sans quitter la rue, il ne reste que le bout de la ligne. */
    void straighten(ServerLevel level) {
        final List<BlockPos> all = List.copyOf(steps);
        steps.clear();
        for (int i = 0; i < all.size(); ) {
            steps.add(all.get(i));
            int far = i + 1;
            for (int j = i + 2; j < all.size() && j <= i + STRAIGHT && direct(level, all.subList(i, j + 1)); j++) {
                far = j;
            }
            i = far;
        }
    }

    private static boolean direct(ServerLevel level, List<BlockPos> part) {
        final BlockPos a = part.getFirst(), b = part.getLast();
        double worst = 1;
        for (BlockPos pos : part) {
            if (pos.getY() != a.getY() || level.getBlockState(pos).getBlock() instanceof DoorBlock) {
                return false;
            }
            worst = Math.max(worst, ground(level, pos));
        }
        final double floor = feet(level, a);
        final int dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ(), n = 4 * Math.max(Math.abs(dx), Math.abs(dz));
        BlockPos last = null;
        for (int i = 0; i <= n; i++) {
            for (int corner = 0; corner < 4; corner++) {
                final BlockPos at = BlockPos.containing(a.getX() + 0.5 + (double) dx * i / n + (corner % 2 == 0 ? -0.35 : 0.35), a.getY(), a.getZ() + 0.5 + (double) dz * i / n + (corner < 2 ? -0.35 : 0.35));
                if (!at.equals(last) && (!standable(level, at) || ground(level, at) > worst || Math.abs(feet(level, at) - floor) > 0.1)) {
                    return false;
                }
                last = at;
            }
        }
        return true;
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
