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
        return GiantIslands.value(context.blockX(), context.blockZ());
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
