package team.useless.therift.dimension.content;

import team.useless.therift.dimension.dungeon.DungeonSite;
import team.useless.therift.dimension.village.Quarter;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rift ivy: a vine that grows neither in a dungeon nor in a village quarter, otherwise it would end up covering the arenas, the
 * puzzles and the streets.
 */
public class RiftIvyBlock extends VineBlock {
    public RiftIvyBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!RiftWorld.isRift(level) || DungeonSite.at(pos.getX(), pos.getZ()) == null && Quarter.all().stream().noneMatch(q -> q.contains(pos))) {
            super.randomTick(state, level, pos, random);
        }
    }
}
