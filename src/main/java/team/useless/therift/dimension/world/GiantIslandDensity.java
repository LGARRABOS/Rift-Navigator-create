package team.useless.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function {@code therift:giant_islands}: {@link GiantIslands#value} (1 at the centre of a giant island, 0 on
 * its coast, -1 far away). The relief of the islands uses it to place the giant islands and keep the ordinary islands
 * away from them.
 */
public final class GiantIslandDensity implements DensityFunction.SimpleFunction {
    public static final GiantIslandDensity INSTANCE = new GiantIslandDensity();
    public static final MapCodec<GiantIslandDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<GiantIslandDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private GiantIslandDensity() {
    }

    @Override
    public double compute(FunctionContext context) {
        final int x = context.blockX(), z = context.blockZ();
        final GiantIslands.Island island = GiantIslands.nearest(x, z);
        if (island == null) {
            return -1.0;
        }
        final double value = island.value(x, z);
        // bay in front of the arena of the reef dungeon
        return value < -0.3 ? value : Math.max(-1.0, Math.min(value, team.useless.therift.dimension.reef.ReefSite.shore(island, x, z)));
    }

    @Override
    public double minValue() {
        return -1.0;
    }

    @Override
    public double maxValue() {
        return 1.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
