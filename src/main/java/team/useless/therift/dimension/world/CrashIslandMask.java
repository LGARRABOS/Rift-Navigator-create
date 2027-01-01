package team.useless.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function {@code therift:crash_island_mask}: 0 far from the crash island, {@link #DEPTH} in its footprint, and
 * a gentle slope over {@link #MARGIN} blocks around it, so that the floating islands do not touch the placed island.
 * Round footprint with an irregular edge ({@link RiftWorld#crashClearance}): a rectangle drew an empty square around
 * the island, not natural at all (seen by the team on 22 December 2026).
 */
public final class CrashIslandMask implements DensityFunction.SimpleFunction {
    public static final CrashIslandMask INSTANCE = new CrashIslandMask();
    public static final MapCodec<CrashIslandMask> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<CrashIslandMask> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static final double DEPTH = -10.0;
    private static final double MARGIN = 80.0;

    private CrashIslandMask() {
    }

    @Override
    public double compute(FunctionContext context) {
        final int x = context.blockX();
        final int z = context.blockZ();
        final double d = RiftWorld.crashClearance(x, z);
        if (d >= MARGIN) {
            // no ordinary island above the reef arena either
            return DEPTH * team.useless.therift.dimension.reef.ReefSite.cove(x, z);
        }
        if (d <= 0) {
            return DEPTH;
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
