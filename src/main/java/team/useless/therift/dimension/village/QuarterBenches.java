package team.useless.therift.dimension.village;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.bench.BenchBlock;
import team.useless.therift.dimension.content.RiggingContent;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Benches that a repaired quarter offers, at their highest level (plan approved by the team, 1 January 2027): a comfort, never the only way to make something. Placed by the game against a
 * wall near the service of the quarter, removed when it is captured or in ruins.
 */
final class QuarterBenches {
    private static final int REACH = 7;
    private static final Map<String, List<Block>> OFFERED = Map.of(
            QuarterServices.TIMBER, List.of(RiggingContent.WORKBENCH.get()),
            QuarterServices.REPAIR, List.of(RiggingContent.FORGE.get(), RiggingContent.MECHANIC.get()),
            QuarterServices.SALVAGE, List.of(RiggingContent.NAVIGATION.get()));

    private QuarterBenches() {
    }

    static void tick(ServerLevel level, ServiceData data, Quarter quarter, boolean open) {
        final List<Block> benches = OFFERED.getOrDefault(quarter.service(), List.of());
        for (int i = 0; i < benches.size(); i++) {
            final Block bench = benches.get(i);
            final String key = quarter.id() + "/" + i;
            final Long known = data.benches.get(key);
            final BlockPos at = known == null ? null : BlockPos.of(known);
            if (at != null && !RiftWorld.settled(level, at.getX() >> 4, at.getZ() >> 4)) {
                continue;
            }
            final boolean there = at != null && level.getBlockState(at).is(bench);
            if (open == there) {
                continue;
            }
            if (!open) {
                level.removeBlock(at, false);
            } else if (at == null || !place(level, at, bench)) {
                final BlockPos found = level.getGameTime() % 200 < 20 || at == null ? search(level, quarter) : null;
                if (found == null || !place(level, found, bench)) {
                    continue;
                }
                data.benches.put(key, found.asLong());
                data.setDirty();
                TheRift.LOGGER.info("Bench of the quarter {} placed at {}", quarter.id(), found.toShortString());
            }
        }
    }

    private static boolean place(ServerLevel level, BlockPos pos, Block bench) {
        final Direction front = front(level, pos);
        return front != null && level.setBlock(pos, bench.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front).setValue(BenchBlock.LEVEL, BenchBlock.MAX_LEVEL), Block.UPDATE_ALL);
    }

    @Nullable
    private static BlockPos search(ServerLevel level, Quarter quarter) {
        final BlockPos from = quarter.useful().isEmpty() ? quarter.heart() : quarter.useful().getFirst();
        if (!RiftWorld.settled(level, from.getX() >> 4, from.getZ() >> 4)) {
            return null;
        }
        return BlockPos.betweenClosedStream(from.offset(-REACH, -2, -REACH), from.offset(REACH, 2, REACH)).map(BlockPos::immutable)
                .filter(pos -> quarter.useful().stream().noneMatch(u -> u.distManhattan(pos) < 2) && front(level, pos) != null)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(from))).orElse(null);
    }

    /** Side that whoever works there stands on: a wall behind, room in front so that nobody's way is blocked. {@code null} if the bench does not fit here. */
    @Nullable
    private static Direction front(ServerLevel level, BlockPos pos) {
        if (!stands(level, pos)) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(side)).getBlock() instanceof DoorBlock || level.getBlockState(pos.relative(side).above()).getBlock() instanceof BenchBlock) {
                return null;
            }
        }
        for (Direction front : Direction.Plane.HORIZONTAL) {
            final BlockPos back = pos.relative(front.getOpposite());
            if (level.getBlockState(back).isFaceSturdy(level, back, front) && stands(level, pos.relative(front)) && stands(level, pos.relative(front, 2))) {
                return front;
            }
        }
        return null;
    }

    /** Solid ground, two blocks of air. */
    private static boolean stands(ServerLevel level, BlockPos pos) {
        final BlockState below = level.getBlockState(pos.below());
        return below.isFaceSturdy(level, pos.below(), Direction.UP) && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above());
    }
}
