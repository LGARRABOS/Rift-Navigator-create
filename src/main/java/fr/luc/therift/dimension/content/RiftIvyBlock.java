package fr.luc.therift.dimension.content;

import fr.luc.therift.dimension.dungeon.DungeonSite;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Lierre de faille : une liane qui ne pousse pas dans un donjon, sinon elle finirait par couvrir les arenes et les enigmes. */
public class RiftIvyBlock extends VineBlock {
    public RiftIvyBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!RiftWorld.isRift(level) || DungeonSite.at(pos.getX(), pos.getZ()) == null) {
            super.randomTick(state, level, pos, random);
        }
    }
}
