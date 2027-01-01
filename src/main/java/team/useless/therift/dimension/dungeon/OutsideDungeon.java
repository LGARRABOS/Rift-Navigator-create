package team.useless.therift.dimension.dungeon;

import com.mojang.serialization.MapCodec;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Refuses any terrain feature in a dungeon or against it (the team found clouds in the great cavern): a neighbouring chunk, decorated
 * later, spilled over into it. Underground, the whole bounds; above, the tree and its branches.
 */
public final class OutsideDungeon extends PlacementFilter {
    public static final OutsideDungeon INSTANCE = new OutsideDungeon();
    public static final MapCodec<OutsideDungeon> CODEC = MapCodec.unit(INSTANCE);
    /** Possible overflow of a feature around its starting point. */
    private static final int SPREAD = 10;

    private OutsideDungeon() {
    }

    /** Does this point get in the way of a dungeon, with a feature of this radius? */
    public static boolean blocks(int x, int y, int z, int reach) {
        if (team.useless.therift.dimension.reef.ReefSite.owns(x, z, reach)) {
            return true;
        }
        for (int dx = -reach; dx <= reach; dx += reach) {
            for (int dz = -reach; dz <= reach; dz += reach) {
                final DungeonSite site = DungeonSite.at(x + dx, z + dz);
                if (site == null) {
                    continue;
                }
                final double hill = site.hillDistance(x, z) - reach;
                if (y <= DungeonSite.BASE + ForestDungeon.SURFACE - 6 ? y > DungeonSite.BASE - 24
                        : hill < 22 || y > DungeonSite.BASE + ForestDungeon.SURFACE + 8 && hill < 46 && y < DungeonSite.BASE + DungeonPlan.MIN_Y + DungeonPlan.SIZE_Y) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return !blocks(pos.getX(), pos.getY(), pos.getZ(), SPREAD);
    }

    @Override
    public PlacementModifierType<?> type() {
        return RiftWorld.OUTSIDE_DUNGEON.get();
    }
}
