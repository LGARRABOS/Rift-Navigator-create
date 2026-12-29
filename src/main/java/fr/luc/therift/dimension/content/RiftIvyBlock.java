package fr.luc.therift.dimension.content;

import fr.luc.therift.dimension.dungeon.DungeonSite;
import fr.luc.therift.dimension.village.Quarter;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Lierre de faille : une liane qui ne pousse ni dans un donjon ni dans un quartier du village, sinon elle finirait par couvrir
 * les arenes, les enigmes et les rues. */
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
