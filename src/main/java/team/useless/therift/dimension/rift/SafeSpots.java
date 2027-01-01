package team.useless.therift.dimension.rift;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Places to set a player down safely: solid ground, two free blocks, no fluid, fire or harmful block. */
public final class SafeSpots {

    private SafeSpots() {
    }

    /** Can a player stand exactly at this spot? */
    public static boolean safe(ServerLevel level, Vec3 at) {
        final BlockPos feet = BlockPos.containing(at);
        if (level.isOutsideBuildHeight(feet.below()) || level.isOutsideBuildHeight(feet.above())
                || !level.getWorldBorder().isWithinBounds(feet)) {
            return false;
        }
        // ground underfoot: the block below, or a slab or carpet in the block of the feet
        final BlockPos ground = BlockPos.containing(at.x, at.y - 0.1, at.z);
        final BlockState floor = level.getBlockState(ground);
        if (floor.getCollisionShape(level, ground).isEmpty() || harmful(floor) || !floor.getFluidState().isEmpty()) {
            return false;
        }
        for (BlockPos pos : List.of(feet, feet.above())) {
            final BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || harmful(state)) {
                return false;
            }
        }
        return level.noCollision(EntityType.PLAYER.getDimensions().makeBoundingBox(at).deflate(1.0e-4));
    }

    private static boolean harmful(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.POINTED_DRIPSTONE) || state.is(BlockTags.PORTALS);
    }

    /** The nearest safe place, in a cube of {@code radius} blocks around. */
    public static Optional<Vec3> near(ServerLevel level, BlockPos center, int radius) {
        return near(level, center, radius, at -> true);
    }

    /**
     * Ground all around, at roughly the same height: no edge of the void, no isolated block, within {@code margin} blocks on
     * each side.
     */
    public static boolean steady(ServerLevel level, Vec3 at, int margin) {
        final BlockPos feet = BlockPos.containing(at);
        int missing = (2 * margin + 1) * (2 * margin + 1) / 8;
        for (BlockPos column : BlockPos.betweenClosed(feet.offset(-margin, 0, -margin), feet.offset(margin, 0, margin))) {
            boolean held = false;
            for (int y = 1; y >= -4 && !held; y--) {
                final BlockPos pos = column.above(y);
                held = !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
            }
            if (!held && --missing < 0) {
                return false;
            }
        }
        return true;
    }

    /** Like {@link #near(ServerLevel, BlockPos, int)}, among the places accepted by {@code wanted}. */
    public static Optional<Vec3> near(ServerLevel level, BlockPos center, int radius, Predicate<Vec3> wanted) {
        final List<BlockPos> spots = new ArrayList<>();
        BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))
                .forEach(pos -> spots.add(pos.immutable()));
        spots.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
        for (BlockPos pos : spots) {
            final BlockPos below = pos.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                final Vec3 at = Vec3.atBottomCenterOf(pos);
                if (safe(level, at) && wanted.test(at)) {
                    return Optional.of(at);
                }
            }
        }
        return Optional.empty();
    }

    /** Safe place on the surface, at random in a disc; otherwise the nearest to the centre. */
    public static Optional<Vec3> scattered(ServerLevel level, BlockPos center, int radius) {
        for (int i = 0; i < 24; i++) {
            final double angle = level.random.nextDouble() * Math.PI * 2;
            final double d = radius * Math.sqrt(level.random.nextDouble());
            final BlockPos column = center.offset((int) (Math.cos(angle) * d), 0, (int) (Math.sin(angle) * d));
            final Vec3 at = Vec3.atBottomCenterOf(surface(level, column));
            if (Math.abs(at.y - center.getY()) < 12 && safe(level, at)) {
                return Optional.of(at);
            }
        }
        return near(level, center, 8);
    }

    /** First free block above the ground (without leaves); loads the chunk. */
    public static BlockPos surface(ServerLevel level, BlockPos column) {
        level.getChunk(column.getX() >> 4, column.getZ() >> 4);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }
}
