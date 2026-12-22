package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import fr.luc.therift.dimension.content.BiomeContent;
import fr.luc.therift.dimension.content.DecoContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Arche de pierre des recifs et des iles ordinaires (illustration des recifs ; demande de Luc du 22 decembre 2026 :
 * « manque de relief, de vie, ca fait plat ») : demi-anneau de pierre de faille moussue, de 10 a 20 blocs de portee,
 * pieds prolonges jusqu'au sol, lierre de faille qui pend des flancs. Portee limitee pour rester dans la zone qu'un
 * element a le droit de modifier. Retour de Luc du 22 decembre 2026 (arches trouees) : courbe parcourue par l'angle,
 * puis arches trouees : distance mesuree au vrai centre.
 */
public final class StoneArchFeature extends Feature<NoneFeatureConfiguration> {
    /** Profondeur maximale du sol sous chaque colonne des pieds. */
    private static final int FOOT_DEPTH = 3;

    public StoneArchFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final BlockPos origin = context.origin();
        if (level.isEmptyBlock(origin.below())) {
            return false;
        }
        final int half = 5 + random.nextInt(6);
        final double rise = half * (0.9 + random.nextDouble() * 0.6) + 2;
        final double thick = 1.8 + random.nextDouble() * 0.8;
        final double angle = random.nextDouble() * Math.PI;
        final double ax = Math.cos(angle), az = Math.sin(angle);
        // chaque colonne des deux pieds doit trouver le sol a FOOT_DEPTH blocs au plus : sinon un pied pendait au-dessus
        // d'une pente ou du vide (retour de Luc du 22 decembre 2026 : « pilier mal ancre dans le sol »)
        final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int side = -1; side <= 1; side += 2) {
            final double cx = origin.getX() + 0.5 + ax * half * side, cz = origin.getZ() + 0.5 + az * half * side;
            final int ri = Mth.ceil(thick * 1.35);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz > thick * thick * 1.8) {
                        continue;
                    }
                    probe.set(Mth.floor(cx) + dx, origin.getY(), Mth.floor(cz) + dz);
                    if (groundBelow(level, probe, FOOT_DEPTH) < 0) {
                        return false;
                    }
                }
            }
        }
        final BlockState mossy = BiomeContent.MOSSY_RIFTSTONE.get().defaultBlockState();
        final BlockState stone = DecoContent.RIFTSTONE.get().defaultBlockState();
        final BlockState cobbled = BiomeContent.COBBLED_RIFTSTONE.get().defaultBlockState();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // parcours par l'angle (et non par l'abscisse) : pres des pieds la courbe est presque verticale et un pas
        // regulier en abscisse laissait des trous (retour de Luc du 22 decembre 2026 : « il manque des bouts »)
        final int steps = Mth.ceil(Math.PI * Math.max(half, rise) * 3);
        for (int i = 0; i <= steps; i++) {
            final double theta = Math.PI * i / steps;
            final double s = -half * Math.cos(theta);
            final double u = s / half;
            final double cy = origin.getY() + rise * Math.sin(theta);
            final double cx = origin.getX() + 0.5 + ax * s, cz = origin.getZ() + 0.5 + az * s;
            final double r = thick * (1.0 + 0.35 * u * u);
            final int ri = Mth.ceil(r) + 1;
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dy = -ri; dy <= ri; dy++) {
                    for (int dz = -ri; dz <= ri; dz++) {
                        // distance au vrai centre (pas au bloc arrondi) : sinon trous en diagonale
                        final int bx = Mth.floor(cx) + dx, by = Mth.floor(cy) + dy, bz = Mth.floor(cz) + dz;
                        final double ex = bx + 0.5 - cx, ey = by + 0.5 - cy, ez = bz + 0.5 - cz;
                        if (ex * ex + ey * ey + ez * ez > r * r) {
                            continue;
                        }
                        pos.set(bx, by, bz);
                        if (level.getBlockState(pos).canBeReplaced()) {
                            final float pick = random.nextFloat();
                            level.setBlock(pos, pick < 0.55f ? mossy : pick < 0.85f ? stone : cobbled, 2);
                        }
                    }
                }
            }
        }
        // pieds jusqu'au sol
        for (int side = -1; side <= 1; side += 2) {
            final double cx = origin.getX() + 0.5 + ax * half * side, cz = origin.getZ() + 0.5 + az * half * side;
            final int ri = Mth.ceil(thick * 1.35);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz > thick * thick * 1.8) {
                        continue;
                    }
                    for (int y = origin.getY(); y >= origin.getY() - 20; y--) {
                        pos.set(Mth.floor(cx) + dx, y, Mth.floor(cz) + dz);
                        if (!level.getBlockState(pos).canBeReplaced()) {
                            break;
                        }
                        level.setBlock(pos, random.nextBoolean() ? mossy : stone, 2);
                    }
                }
            }
        }
        hangIvy(level, random, origin, half, rise, thick, ax, az);
        return true;
    }

    /** Hauteur du sol sous {@code from} (au plus {@code max} blocs), ou -1 s'il n'y en a pas. */
    private static int groundBelow(WorldGenLevel level, BlockPos from, int max) {
        final BlockPos.MutableBlockPos pos = from.mutable();
        for (int i = 0; i <= max; i++) {
            if (!level.getBlockState(pos).canBeReplaced()) {
                return pos.getY();
            }
            pos.move(Direction.DOWN);
        }
        return -1;
    }

    /** Lierre de faille qui pend des flancs de l'arche, en rideaux de 2 a 7 blocs. */
    private static void hangIvy(WorldGenLevel level, RandomSource random, BlockPos origin, int half, double rise,
                                double thick, double ax, double az) {
        final BlockState ivy = BiomeContent.RIFT_IVY.get().defaultBlockState();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int curtains = 4 + random.nextInt(6);
        for (int c = 0; c < curtains; c++) {
            final double s = (random.nextDouble() * 2 - 1) * half * 0.8;
            final double u = s / half;
            final double cy = origin.getY() + rise * Math.sqrt(Math.max(0, 1 - u * u));
            final double side = random.nextBoolean() ? 1 : -1;
            // a cote de l'arche, perpendiculairement a son axe
            final double px = origin.getX() + 0.5 + ax * s - az * side * (thick + 1);
            final double pz = origin.getZ() + 0.5 + az * s + ax * side * (thick + 1);
            pos.set(Mth.floor(px), Mth.floor(cy), Mth.floor(pz));
            final int length = 2 + random.nextInt(6);
            for (int i = 0; i < length; i++) {
                if (!level.isEmptyBlock(pos)) {
                    break;
                }
                BlockState state = null;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    final BlockPos wall = pos.relative(d);
                    if (VineBlock.isAcceptableNeighbour(level, wall, d)) {
                        state = ivy.setValue(VineBlock.getPropertyForFace(d), true);
                        break;
                    }
                }
                if (state == null) {
                    if (i == 0) {
                        break;
                    }
                    // rideau qui continue sous le precedent : meme face que le bloc du dessus
                    final BlockState above = level.getBlockState(pos.above());
                    if (!above.is(ivy.getBlock())) {
                        break;
                    }
                    state = above;
                }
                level.setBlock(pos, state, 2);
                pos.move(Direction.DOWN);
            }
        }
    }
}
