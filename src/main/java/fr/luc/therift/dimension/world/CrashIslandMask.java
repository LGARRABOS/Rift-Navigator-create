package fr.luc.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Fonction de densite {@code therift:crash_island_mask} : 0 loin de l'ile de crash, {@link #DEPTH} dans son emprise,
 * et une pente douce sur {@link #MARGIN} blocs autour, pour que les iles flottantes ne touchent pas l'ile posee.
 */
public final class CrashIslandMask implements DensityFunction.SimpleFunction {
    public static final CrashIslandMask INSTANCE = new CrashIslandMask();
    public static final MapCodec<CrashIslandMask> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<CrashIslandMask> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static final double DEPTH = -10.0;
    private static final double MARGIN = 56.0;

    private CrashIslandMask() {
    }

    @Override
    public double compute(FunctionContext context) {
        final int x = context.blockX();
        final int z = context.blockZ();
        final int x0 = RiftWorld.ISLAND_ORIGIN.getX(), z0 = RiftWorld.ISLAND_ORIGIN.getZ();
        final double dx = Math.max(Math.max(x0 - x, x - (x0 + RiftWorld.ISLAND_SX - 1)), 0);
        final double dz = Math.max(Math.max(z0 - z, z - (z0 + RiftWorld.ISLAND_SZ - 1)), 0);
        if (dx >= MARGIN || dz >= MARGIN) {
            return 0.0;
        }
        final double d = Math.sqrt(dx * dx + dz * dz);
        if (d >= MARGIN) {
            return 0.0;
        }
        final double t = d / MARGIN;
        return DEPTH * (1.0 - Mth.smoothstep(t));
    }

    @Override
    public double minValue() {
        return DEPTH;
    }

    @Override
    public double maxValue() {
        return 0.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
