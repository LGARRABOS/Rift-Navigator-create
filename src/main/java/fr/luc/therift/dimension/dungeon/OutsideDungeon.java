package fr.luc.therift.dimension.dungeon;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Refuse tout element de terrain dans un donjon ou contre lui (Luc a trouve des nuages dans la grande caverne) : un tronçon voisin,
 * decore plus tard, y debordait. Sous terre, toute l'emprise ; au-dessus, l'arbre et ses branches.
 */
public final class OutsideDungeon extends PlacementFilter {
    public static final OutsideDungeon INSTANCE = new OutsideDungeon();
    public static final MapCodec<OutsideDungeon> CODEC = MapCodec.unit(INSTANCE);
    /** Debordement possible d'un element autour de son point de depart. */
    private static final int SPREAD = 10;

    private OutsideDungeon() {
    }

    /** Ce point gene-t-il un donjon, avec un element de ce rayon ? */
    public static boolean blocks(int x, int y, int z, int reach) {
        if (fr.luc.therift.dimension.reef.ReefSite.owns(x, z, reach)) {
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
