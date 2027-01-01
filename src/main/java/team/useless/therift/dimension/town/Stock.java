package team.useless.therift.dimension.town;

import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The piles of the warehouse rise and fall with the town's real reserve, one at a time; those of the quarters, with the harvests to bring back. A player's block is worked around. */
final class Stock {
    private Stock() {
    }

    static void tick(ServerLevel level, TownData data) {
        final List<BoundingBox> bays = TownPlan.stock();
        final TownData.Site site = data.site(Town.WAREHOUSE);
        for (int i = 0; i < Math.min(bays.size(), Resource.values().length); i++) {
            final BoundingBox bay = bays.get(i);
            if (!RiftWorld.settled(level, bay.minX() >> 4, bay.minZ() >> 4) || !RiftWorld.settled(level, bay.maxX() >> 4, bay.maxZ() >> 4)) {
                continue;
            }
            final List<BlockPos> cells = cells(bay);
            // the floor of the cells must already be placed
            final double part = site.shown < 1 ? 0 : Math.min(1, data.reserve[i] / Town.capacity(data));
            final int kind = i;
            fill(level, cells, part <= 0 ? 0 : Math.max(data.reserve[i] >= 1 ? 1 : 0, (int) Math.floor(part * cells.size())), n -> kind);
        }
        TownPlan.piles().forEach((id, pile) -> {
            final BoundingBox box = pile.box();
            if (!RiftWorld.settled(level, box.minX() >> 4, box.minZ() >> 4) || !RiftWorld.settled(level, box.maxX() >> 4, box.maxZ() >> 4)) {
                return;
            }
            final double[] left = data.pile(id);
            final double sum = java.util.Arrays.stream(left).sum();
            final List<BlockPos> cells = cells(box);
            final int most = Town.heap(data, id), main = id.equals("lumber") ? 0 : Resource.FOOD.ordinal();
            final int wanted = most == 0 || sum < 1 ? 0 : (int) Math.ceil(Math.min(1, sum / most) * cells.size());
            // a roll of canvas on the last place
            fill(level, cells, wanted, n -> n > 0 && n == wanted - 1 && left[Resource.CANVAS.ordinal()] >= 1 ? Resource.CANVAS.ordinal() : main);
        });
    }

    /** One block more or less towards this count. */
    private static void fill(ServerLevel level, List<BlockPos> cells, int wanted, java.util.function.IntUnaryOperator kind) {
        for (int n = 0; n < cells.size(); n++) {
            final BlockPos pos = cells.get(n);
            final BlockState now = level.getBlockState(pos);
            final boolean stocked = now.is(TownContent.STOCK.get());
            if (n < wanted && !stocked && now.canBeReplaced() && !taken(level, pos)) {
                set(level, pos, TownContent.STOCK.get().defaultBlockState().setValue(StockBlock.KIND, kind.applyAsInt(n) * StockBlock.LOOKS + look(pos)));
                return;
            }
            if (n >= wanted && stocked) {
                // the last one placed leaves first
                for (int last = cells.size() - 1; last >= n; last--) {
                    if (level.getBlockState(cells.get(last)).is(TownContent.STOCK.get())) {
                        set(level, cells.get(last), Blocks.AIR.defaultBlockState());
                        return;
                    }
                }
            }
        }
    }

    /** Adventure started afresh: everything goes at once where it is loaded, the rest when a player approaches. */
    static void clear(ServerLevel level) {
        java.util.stream.Stream.concat(TownPlan.stock().stream(), TownPlan.piles().values().stream().map(TownPlan.Pile::box)).forEach(bay -> cells(bay).stream().filter(p -> RiftWorld.here(level, p) && level.getBlockState(p).is(TownContent.STOCK.get()))
                .forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)));
    }

    /** From the back to the aisle and from bottom to top, sloping. */
    private static List<BlockPos> cells(BoundingBox bay) {
        final List<BlockPos> out = new ArrayList<>();
        BlockPos.betweenClosedStream(bay).map(BlockPos::immutable).forEach(out::add);
        out.sort(Comparator.<BlockPos>comparingDouble(p -> (p.getY() - bay.minY()) * 1.25 + (bay.maxZ() - p.getZ()) + (p.getY() == bay.minY() ? 0 : look(p.atY(0)) * 0.3)).thenComparing(p -> p));
        return out;
    }

    private static int look(BlockPos pos) {
        return Math.floorMod((pos.getX() * 7 + pos.getY() * 5 + pos.getZ() * 3) * 31 >> 2, StockBlock.LOOKS);
    }

    private static boolean taken(ServerLevel level, BlockPos pos) {
        return !level.isUnobstructed(null, net.minecraft.world.phys.shapes.Shapes.create(new net.minecraft.world.phys.AABB(pos)));
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.5f, 0.8f);
    }
}
