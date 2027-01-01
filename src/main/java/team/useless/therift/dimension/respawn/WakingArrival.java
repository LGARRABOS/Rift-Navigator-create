package team.useless.therift.dimension.respawn;

import team.useless.therift.dimension.dungeon.DungeonRules;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Where one arrives in front of a waking stone, through the map or after a death (asked by the team, 31 December 2026: have room, without being
 * stuck to a wall). Minecraft took the first free cell against the stone, so often the back of an alcove. Here we search on foot, from the
 * stone, for the clearest cell, two or three blocks from it, then turn the player towards the open space.
 */
public final class WakingArrival {
    /** Steps from the stone. */
    private static final int REACH = 6;
    /** Half-widths tried around the player, from {@link #LOW} to {@link #HIGH} above their feet: a step is no hindrance. */
    private static final double[] ROOMS = {0.3, 0.8, 1.3, 1.8, 2.3};
    private static final double LOW = 0.6, HIGH = 2.6, EYES = 1.62;
    /** Wanted distance to the middle of the stone. */
    private static final double AWAY = 3, TIE = 2;
    private static final int VIEW = 16, TURNS = 16;

    /**
     * {@code room}: free half-width around the player; {@code ground}: neighbouring cells where one can step, out of eight; {@code view}: free blocks in front
     * of them; {@code open}: score of the look.
     */
    public record Spot(Vec3 at, float yaw, double room, int ground, double view, double open) {
    }

    private WakingArrival() {
    }

    public static Optional<Spot> find(LevelReader level, BlockPos stone) {
        final Vec3 middle = Vec3.atBottomCenterOf(stone);
        final Vec3 goal = level instanceof ServerLevel server ? DungeonRules.arrivalGoal(server, stone) : null;
        final Map<Long, Integer> steps = new HashMap<>();
        final ArrayDeque<Vec3> queue = new ArrayDeque<>();
        steps.put(column(middle), 0);
        queue.add(middle);
        final Map<Vec3, Double> places = new LinkedHashMap<>();
        while (!queue.isEmpty()) {
            final Vec3 from = queue.poll();
            final int step = steps.get(column(from));
            if (from != middle && !refused(level, BlockPos.containing(from))) {
                places.put(from, 10 * Math.min(room(level, from), 1.8) + 1.5 * ground(level, from)
                        - Math.abs(Math.hypot(from.x - middle.x, from.z - middle.z) - AWAY) - 0.5 * Math.abs(from.y - middle.y));
            }
            if (step == REACH) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                final double x = from.x + side.getStepX(), z = from.z + side.getStepZ();
                if (!steps.containsKey(BlockPos.asLong(Mth.floor(x), 0, Mth.floor(z)))) {
                    final double y = floor(level, x, from.y, z);
                    if (!Double.isNaN(y)) {
                        final Vec3 to = new Vec3(x, y, z);
                        steps.put(column(to), step + 1);
                        queue.add(to);
                    }
                }
            }
        }
        // at nearly equal room, the one with the best view
        final double top = places.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        return places.entrySet().stream().filter(place -> place.getValue() > top - TIE).map(place -> spot(level, place.getKey(), middle, goal))
                .max(Comparator.comparingDouble(Spot::open))
                .or(() -> RespawnAnchorBlock.findStandUpPosition(EntityType.PLAYER, level, stone).map(at -> spot(level, at, middle, goal)));
    }

    /**
     * What a place gives: looking towards the open space, back to the stone at equal clearance, or straight to {@code
     * goal}.
     */
    private static Spot spot(LevelReader level, Vec3 at, Vec3 stone, @Nullable Vec3 goal) {
        final double[] free = new double[TURNS];
        for (int i = 0; i < TURNS; i++) {
            final Vec3 eyes = at.add(0, EYES, 0), to = eyes.add(Vec3.directionFromRotation(0, i * 360f / TURNS).scale(VIEW));
            final HitResult hit = level.clip(new ClipContext(eyes, to, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, CollisionContext.empty()));
            free[i] = hit.getType() == HitResult.Type.MISS ? VIEW : hit.getLocation().distanceTo(eyes);
        }
        final Vec3 out = (goal == null ? at.subtract(stone) : goal.subtract(at)).multiply(1, 0, 1).normalize().scale(goal == null ? 8 : 40);
        int best = 0;
        double score = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < TURNS; i++) {
            // everything the screen shows counts, otherwise the look ran along a wall
            double found = 0;
            for (int j = -2; j <= 2; j++) {
                found += free[(i + j + TURNS) % TURNS] / (1 + 0.5 * Math.abs(j));
            }
            found += Vec3.directionFromRotation(0, i * 360f / TURNS).dot(out);
            if (found > score) {
                best = i;
                score = found;
            }
        }
        final float yaw = goal == null ? best * 360f / TURNS : (float) Mth.atan2(goal.z - at.z, goal.x - at.x) * Mth.RAD_TO_DEG - 90;
        return new Spot(at, Mth.wrapDegrees(yaw), room(level, at), ground(level, at), free[best], score);
    }

    private static boolean refused(LevelReader level, BlockPos pos) {
        return level instanceof ServerLevel server && DungeonRules.refusesArrival(server, pos);
    }

    private static long column(Vec3 at) {
        return BlockPos.asLong(Mth.floor(at.x), 0, Mth.floor(at.z));
    }

    private static double room(LevelReader level, Vec3 at) {
        double room = 0;
        for (double half : ROOMS) {
            final AABB box = new AABB(at.x - half, at.y + LOW, at.z - half, at.x + half, at.y + HIGH, at.z + half);
            if (!level.noCollision(box) || level.containsAnyLiquid(box)) {
                break;
            }
            room = half;
        }
        return room;
    }

    private static int ground(LevelReader level, Vec3 at) {
        int count = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if ((i != 0 || j != 0) && !Double.isNaN(floor(level, at.x + i, at.y, at.z + j))) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Height to stand at in this column, within one step, otherwise {@code NaN}. */
    private static double floor(LevelReader level, double x, double from, double z) {
        for (int y = Mth.floor(from) + 1; y >= Mth.floor(from) - 2; y--) {
            final BlockPos pos = BlockPos.containing(x, y, z);
            final VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (shape.isEmpty()) {
                continue;
            }
            final double top = y + shape.max(Direction.Axis.Y);
            if (top > from + 1.01) {
                return Double.NaN; // a wall
            }
            return top >= from - 1.01 && level.getFluidState(BlockPos.containing(x, top + 0.1, z)).isEmpty()
                    && level.noCollision(new AABB(x - 0.3, top + 1.0E-3, z - 0.3, x + 0.3, top + 1.8, z + 0.3)) ? top : Double.NaN;
        }
        return Double.NaN;
    }
}
