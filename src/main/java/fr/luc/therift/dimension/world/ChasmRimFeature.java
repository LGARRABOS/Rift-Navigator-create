package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Bord des gouffres de l'abime (plan : « ile percee de gouffres bordes de rouge ») : la mousse d'abime devient mousse
 * veinee sur une bande de 2 a 4 blocs autour de chaque chute (gouffre ou cote), et quelques vrilles pendent sous le
 * rebord la ou il surplombe. Une fois par troncon, sur ses 16 x 16 colonnes ; les voisines lues restent a 4 blocs.
 */
public final class ChasmRimFeature extends Feature<NoneFeatureConfiguration> {
    /** Une colonne plus basse d'autant est une chute. */
    private static final int DROP = 12;

    public ChasmRimFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final int x0 = context.origin().getX() & ~15, z0 = context.origin().getZ() & ~15;
        final Block moss = FallenTrunkFeature.state("abyss_moss").getBlock();
        final BlockState veined = FallenTrunkFeature.state("veined_abyss_moss");
        final BlockState tendril = FallenTrunkFeature.state("abyss_tendrils");
        final BlockState tendrilBody = FallenTrunkFeature.state("abyss_tendrils_plant");
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                final int x = x0 + dx, z = z0 + dz;
                final int h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (!level.getBlockState(pos.set(x, h - 1, z)).is(moss)) {
                    continue;
                }
                // largeur de la bande : 2 a 4, variable d'une colonne a l'autre (bruit simple sur la position)
                final int band = 2 + Math.floorMod((x * 73_856_093) ^ (z * 19_349_663) ^ (x / 3 * 83_492_791), 3);
                int nearest = Integer.MAX_VALUE;
                Direction toward = null;
                for (int ox = -band; ox <= band; ox++) {
                    for (int oz = -band; oz <= band; oz++) {
                        final int d2 = ox * ox + oz * oz;
                        if (d2 == 0 || d2 > band * band || d2 >= nearest) {
                            continue;
                        }
                        if (level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x + ox, z + oz) < h - DROP) {
                            nearest = d2;
                            toward = Math.abs(ox) >= Math.abs(oz) ? (ox > 0 ? Direction.EAST : Direction.WEST)
                                    : (oz > 0 ? Direction.SOUTH : Direction.NORTH);
                        }
                    }
                }
                if (toward == null) {
                    continue;
                }
                level.setBlock(pos.set(x, h - 1, z), veined, Block.UPDATE_CLIENTS);
                any = true;
                // vrille sous un surplomb du rebord, cote chute
                if (nearest == 1 && random.nextInt(5) == 0) {
                    final int vx = x + toward.getStepX(), vz = z + toward.getStepZ();
                    for (int y = h - 2; y > h - 12; y--) {
                        pos.set(vx, y, vz);
                        if (!level.isEmptyBlock(pos)) {
                            break;
                        }
                        if (level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN)) {
                            final int length = 2 + random.nextInt(5);
                            for (int k = 0; k < length && level.isEmptyBlock(pos); k++) {
                                level.setBlock(pos, k == length - 1 || !level.isEmptyBlock(pos.below()) ? tendril : tendrilBody,
                                        Block.UPDATE_CLIENTS);
                                pos.move(Direction.DOWN);
                            }
                            break;
                        }
                    }
                }
            }
        }
        return any;
    }
}
