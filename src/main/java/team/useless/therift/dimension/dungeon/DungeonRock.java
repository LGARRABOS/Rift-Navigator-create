package team.useless.therift.dimension.dungeon;

import com.mojang.serialization.MapCodec;
import team.useless.therift.dimension.world.GiantTerrain;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function {@code therift:dungeon_rock}: rock added under the island around a dungeon (positive between the
 * wanted bottom and the surface), which the relief joins to the island. Giant islands are plenty wide enough, but not
 * thick enough everywhere (asked by the team on 24 December 2026: check the size of the island).
 */
public final class DungeonRock implements DensityFunction.SimpleFunction {
    public static final DungeonRock INSTANCE = new DungeonRock();
    public static final MapCodec<DungeonRock> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<DungeonRock> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);
    private static final double NONE = -60.0;

    private DungeonRock() {
    }

    @Override
    public double compute(FunctionContext context) {
        final int x = context.blockX(), z = context.blockZ(), y = context.blockY();
        if (y > 130) {
            return NONE;
        }
        final DungeonSite site = DungeonSite.around(x, z);
        if (site == null) {
            return NONE;
        }
        final double bottom = site.underside(x, z);
        final double top = GiantTerrain.surface(team.useless.therift.dimension.world.GiantIslands.Kind.FOREST, x, z);
        return Math.max(NONE, Math.min(y - bottom, top - y));
    }

    @Override
    public double minValue() {
        return NONE;
    }

    @Override
    public double maxValue() {
        return 130.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
