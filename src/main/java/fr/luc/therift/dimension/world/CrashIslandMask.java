package fr.luc.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Fonction de densite {@code therift:crash_island_mask} : 0 loin de l'ile de crash, {@link #DEPTH} dans son emprise,
 * et une pente douce sur {@link #MARGIN} blocs autour, pour que les iles flottantes ne touchent pas l'ile posee.
 * Emprise ronde au bord irregulier ({@link RiftWorld#crashClearance}) : un rectangle dessinait un carre vide autour de
 * l'ile, pas naturel du tout (vu par Luc le 22 decembre 2026).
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
            // ni ile ordinaire au-dessus de l'arene des recifs
            return DEPTH * fr.luc.therift.dimension.reef.ReefSite.cove(x, z);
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
