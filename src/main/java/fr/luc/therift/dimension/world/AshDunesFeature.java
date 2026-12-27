package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import fr.luc.therift.dimension.dungeon.DungeonSite;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Cendre de la foret petrifiee (demande de Luc du 27 decembre 2026 : un effet de dunes avec les couches de cendre). Le relief des
 * dunes vient de {@link GiantTerrain} ; ici, une fois tout pose, les couches adoucissent chaque marche du sol, huit epaisseurs par
 * bloc, et la cendre s'entasse contre les troncs, les ruines et les arches, avec une trainee sous le vent.
 * <p>
 * Le sol est lu dans la carte de hauteur d'avant les elements ({@code OCEAN_FLOOR_WG}), la meme quel que soit l'ordre des
 * tronçons : aucune couture. Les tas debordent chez les voisins et ne font qu'ajouter de la cendre.
 */
public final class AshDunesFeature extends Feature<NoneFeatureConfiguration> {
    /** Portee du lissage et des tas ; toutes les lectures restent dans les tronçons voisins. */
    private static final int SMOOTH = 4, DRIFT = 6;
    /** Trois troncs cote a cote n'enterrent pas la foret : 2 blocs de cendre ajoutee au plus. */
    private static final int MOST = 16;
    private static final int EDGE = DRIFT * 2 + SMOOTH, SIDE = 16 + EDGE * 2;
    private static final int NO_GROUND = Integer.MIN_VALUE;

    public AshDunesFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final int x0 = (context.origin().getX() & ~15) - EDGE, z0 = (context.origin().getZ() & ~15) - EDGE;
        final Block ash = FallenTrunkFeature.state("rift_ash").getBlock(), gravel = FallenTrunkFeature.state("ash_gravel").getBlock(),
                slate = FallenTrunkFeature.state("rift_slate").getBlock();
        final BlockState layer = FallenTrunkFeature.state("rift_ash_layer");
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int[] ground = new int[SIDE * SIDE];
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                final int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x0 + i, z0 + j);
                ground[i * SIDE + j] = h <= level.getMinBuildHeight() + 2 ? NO_GROUND : h;
            }
        }
        final byte[] obstacles = obstacles(level, ground, x0, z0, ash, layer.getBlock(), pos);
        boolean any = false;
        for (int i = EDGE - DRIFT; i < EDGE + 16 + DRIFT; i++) {
            for (int j = EDGE - DRIFT; j < EDGE + 16 + DRIFT; j++) {
                final int g = ground[i * SIDE + j];
                if (g == NO_GROUND || obstacles[i * SIDE + j] > 0) {
                    continue;
                }
                final boolean own = i >= EDGE && i < EDGE + 16 && j >= EDGE && j < EDGE + 16;
                final double drift = drift(obstacles, i, j);
                if (!own && drift <= 0) {
                    continue;
                }
                final int x = x0 + i, z = z0 + j;
                final DungeonSite site = DungeonSite.around(x, z);
                // l'entree du donjon, au pied de l'arbre, reste degagee
                final double calm = site == null ? 1.0 : Mth.clamp((site.hillDistance(x, z) - 16) / 24.0, 0.0, 1.0);
                final double amount = calm * (slope(ground, i, j) + 0.5 * GiantTerrain.ashCover(x, z) + drift);
                final int layers = Math.min(MOST, (int) Math.round(amount * 8));
                final BlockState base = level.getBlockState(pos.set(x, g - 1, z));
                if (layers > 0 && (base.is(ash) || base.is(gravel) || base.is(slate))
                        && !DungeonSite.covers(x, g - 1, z) && !DungeonSite.covers(x, g, z)) {
                    any |= pour(level, pos, x, g, z, layers, ash.defaultBlockState(), layer);
                }
            }
        }
        return any;
    }

    /**
     * Hauteur (0 a 3) de ce qui se dresse sur le sol de chaque colonne. Au passage, retire la cendre versee par un tronçon voisin la ou
     * une mare a ete creusee depuis : elle flotterait.
     */
    private static byte[] obstacles(WorldGenLevel level, int[] ground, int x0, int z0, Block ash, Block layer,
                                    BlockPos.MutableBlockPos pos) {
        final byte[] out = new byte[SIDE * SIDE];
        for (int i = SMOOTH; i < SIDE - SMOOTH; i++) {
            for (int j = SMOOTH; j < SIDE - SMOOTH; j++) {
                final int g = ground[i * SIDE + j];
                if (g == NO_GROUND) {
                    continue;
                }
                byte n = 0;
                for (int y = g; y < g + 3; y++) {
                    final BlockState state = level.getBlockState(pos.set(x0 + i, y, z0 + j));
                    if ((state.is(ash) || state.is(layer)) && !level.getBlockState(pos.below()).blocksMotion()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        continue;
                    }
                    if (state.isAir() || state.is(ash) || !state.blocksMotion() || state.is(BlockTags.LEAVES)) {
                        break;
                    }
                    n++;
                }
                out[i * SIDE + j] = n;
            }
        }
        return out;
    }

    /** Ecart entre le sol en marches et la pente moyenne autour (blocs) ; les falaises proches comptent peu. */
    private static double slope(int[] ground, int i, int j) {
        final int g = ground[i * SIDE + j];
        double sum = 0, weights = 0;
        for (int a = -SMOOTH; a <= SMOOTH; a++) {
            for (int b = -SMOOTH; b <= SMOOTH; b++) {
                final int h = ground[(i + a) * SIDE + j + b];
                final double w = (SMOOTH + 1 - Math.abs(a)) * (SMOOTH + 1 - Math.abs(b));
                sum += w * (h == NO_GROUND ? -3 : Mth.clamp(h - g, -3, 3));
                weights += w;
            }
        }
        return sum / weights;
    }

    /** Tas contre l'obstacle le plus fort : plus haut face au vent, plus long derriere. */
    private static double drift(byte[] obstacles, int i, int j) {
        double best = 0;
        for (int a = -DRIFT; a <= DRIFT; a++) {
            for (int b = -DRIFT; b <= DRIFT; b++) {
                final int high = obstacles[(i + a) * SIDE + j + b];
                if (high == 0) {
                    continue;
                }
                final double d = Math.sqrt(a * a + b * b);
                // part de la colonne placee derriere l'obstacle, dans le sens du vent
                final double lee = Math.max(0, -(a * GiantTerrain.WIND_X + b * GiantTerrain.WIND_Z) / d);
                final double reach = 4.0 + 2.6 * lee;
                if (d < reach) {
                    best = Math.max(best, (0.3 + 0.35 * high) * (1 - 0.25 * lee) * Math.pow(1 - (d - 1) / reach, 1.4));
                }
            }
        }
        return best;
    }

    private static boolean pour(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, int layers, BlockState ash, BlockState layer) {
        for (int left = layers; left > 0; left -= 8, y++) {
            final BlockState old = level.getBlockState(pos.set(x, y, z));
            if (old.is(ash.getBlock())) {
                continue;
            }
            final boolean plant = old.getBlock() instanceof BushBlock;
            if (!old.isAir() && !plant && !old.is(layer.getBlock()) && !old.canBeReplaced() || !old.getFluidState().isEmpty()) {
                return left < layers;
            }
            if (plant) {
                // la plante reste dans son creux, ou monte d'un bloc avec la cendre
                if (left < 4 || !level.isEmptyBlock(pos.above())) {
                    return left < layers;
                }
                level.setBlock(pos.above(), old, Block.UPDATE_CLIENTS);
                level.setBlock(pos, ash, Block.UPDATE_CLIENTS);
                if (left <= 8) {
                    return true;
                }
            } else if (left >= 8) {
                level.setBlock(pos, ash, Block.UPDATE_CLIENTS);
            } else if (!old.is(layer.getBlock()) || old.getValue(SnowLayerBlock.LAYERS) < left) {
                level.setBlock(pos, layer.setValue(SnowLayerBlock.LAYERS, left), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }
}
