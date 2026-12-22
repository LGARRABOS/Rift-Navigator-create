package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import fr.luc.therift.dimension.content.BiomeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Fleche de cristal penchee des champs de cristaux (identite des biomes validee par Luc le 21 decembre 2026) :
 * colonne de cristal cyan ou magenta de 22 a 40 blocs, qui s'affine et se penche. Enracinee de 3 blocs dans le sol.
 * Refusee si un autre cristal est a moins de 7 blocs (demande de Luc du 22 decembre 2026 : des fleches poussaient sur
 * d'autres fleches) ; deport limite a 7 blocs pour qu'elle ne ressemble pas a une arche.
 */
public final class CrystalSpireFeature extends Feature<NoneFeatureConfiguration> {
    public CrystalSpireFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final BlockPos origin = context.origin();
        if (level.isEmptyBlock(origin.below()) || nearCrystal(level, origin)) {
            return false;
        }
        final BlockState crystal = (random.nextBoolean() ? BiomeContent.CYAN_CRYSTAL_BLOCK : BiomeContent.MAGENTA_CRYSTAL_BLOCK)
                .get().defaultBlockState();
        final int height = 22 + random.nextInt(19);
        final double radius = 1.4 + random.nextDouble() * 1.1;
        final double angle = random.nextDouble() * Math.PI * 2;
        final double lean = Math.min(7.0, height * (0.08 + random.nextDouble() * 0.17));
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // pied ancre : chaque colonne du pied doit trouver le sol a 4 blocs au plus sous la surface (bord de palier ou de
        // canyon : sinon une partie du pied pendait ; retour de Luc du 22 decembre 2026), et le pied descend jusqu'a lui
        final double base = radius + 0.45;
        final int rb = Mth.ceil(base);
        final int[] depth = new int[(2 * rb + 1) * (2 * rb + 1)];
        for (int dx = -rb; dx <= rb; dx++) {
            for (int dz = -rb; dz <= rb; dz++) {
                if (dx * dx + dz * dz > base * base) {
                    continue;
                }
                int d = 0;
                pos.set(origin.getX() + dx, origin.getY() - 1, origin.getZ() + dz);
                while (level.getBlockState(pos).canBeReplaced()) {
                    if (++d > 4) {
                        return false;
                    }
                    pos.move(0, -1, 0);
                }
                depth[(dx + rb) * (2 * rb + 1) + dz + rb] = d;
            }
        }
        for (int dx = -rb; dx <= rb; dx++) {
            for (int dz = -rb; dz <= rb; dz++) {
                final int d = depth[(dx + rb) * (2 * rb + 1) + dz + rb];
                for (int y = 1; y <= d; y++) {
                    level.setBlock(pos.set(origin.getX() + dx, origin.getY() - y, origin.getZ() + dz), crystal, 2);
                }
            }
        }
        int prevX = origin.getX(), prevZ = origin.getZ();
        for (int y = -3; y <= height; y++) {
            final double t = Math.max(0, (double) y / height);
            final double r = radius * (1 - t) + 0.45;
            final double cx = origin.getX() + 0.5 + Math.cos(angle) * lean * t * t;
            final double cz = origin.getZ() + 0.5 + Math.sin(angle) * lean * t * t;
            // bloc sous le centre de la tranche precedente : la pointe penchee reste collee par une face (elle ne tenait
            // parfois que par une arete et semblait flotter)
            pos.set(prevX, origin.getY() + y, prevZ);
            if (level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, crystal, 2);
            }
            // et bloc du centre de cette tranche : chaque tranche touche la suivante, meme a la pointe, ou le disque peut
            // ne contenir aucun centre de bloc
            // (avec le coin si le centre a saute en diagonale)
            final int curX = Mth.floor(cx), curZ = Mth.floor(cz);
            for (final BlockPos p : new BlockPos[]{new BlockPos(prevX, origin.getY() + y, curZ),
                    new BlockPos(curX, origin.getY() + y, curZ)}) {
                if (level.getBlockState(p).canBeReplaced()) {
                    level.setBlock(p, crystal, 2);
                }
            }
            prevX = curX;
            prevZ = curZ;
            final int ri = Mth.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    final int bx = Mth.floor(cx) + dx, bz = Mth.floor(cz) + dz;
                    final double ex = bx + 0.5 - cx, ez = bz + 0.5 - cz;
                    if (ex * ex + ez * ez > r * r) {
                        continue;
                    }
                    pos.set(bx, origin.getY() + y, bz);
                    // racines (y < 0) seulement dans la roche : pas de cristal qui pend au plafond d'une grotte
                    if (y < 0 ? !level.isEmptyBlock(pos) : level.getBlockState(pos).canBeReplaced()) {
                        level.setBlock(pos, crystal, 2);
                    }
                }
            }
        }
        return true;
    }

    /** Vrai si un bloc de cristal (fleche, grappe de cristal) est a moins de 7 blocs, de 2 sous le sol a 12 au-dessus. */
    private static boolean nearCrystal(WorldGenLevel level, BlockPos origin) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy <= 12; dy += 2) {
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    if (dx * dx + dz * dz > 49) {
                        continue;
                    }
                    final BlockState state = level.getBlockState(pos.setWithOffset(origin, dx, dy, dz));
                    if (state.is(BiomeContent.CYAN_CRYSTAL_BLOCK.get()) || state.is(BiomeContent.MAGENTA_CRYSTAL_BLOCK.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
