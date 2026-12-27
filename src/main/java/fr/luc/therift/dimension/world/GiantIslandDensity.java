package fr.luc.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Fonction de densite {@code therift:giant_islands} : {@link GiantIslands#value} (1 au centre d'une tres grande ile,
 * 0 sur sa cote, -1 loin). Le relief des iles l'utilise pour poser les tres grandes iles et ecarter les iles
 * ordinaires autour d'elles.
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
        // baie devant l'arene du donjon des recifs
        return value < -0.3 ? value : Math.max(-1.0, Math.min(value, fr.luc.therift.dimension.reef.ReefSite.shore(island, x, z)));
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
