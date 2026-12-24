package fr.luc.therift.dimension.dungeon;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.dimension.world.GiantTerrain;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Fonction de densite {@code therift:dungeon_rock} : roche ajoutee sous l'ile autour d'un donjon (positive entre le fond
 * voulu et la surface), que le relief reunit a l'ile. Les iles geantes sont bien assez larges, mais pas assez epaisses
 * partout (demande de Luc du 24 decembre 2026 : verifier la taille de l'ile).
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
        final double bottom = site.rockBottom(x, z) - 3 - 4 * GiantTerrain.noise(x, z, 22, 71) - 2 * GiantTerrain.noise(x, z, 9, 72);
        final double top = GiantTerrain.surface(fr.luc.therift.dimension.world.GiantIslands.Kind.FOREST, x, z);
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
