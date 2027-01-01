package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import team.useless.therift.dimension.content.BiomeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Leaning crystal spire of the crystal fields (biome identity approved by the team on 21 December 2026): column of cyan or
 * magenta crystal 22 to 40 blocks tall, which tapers and leans. Rooted 3 blocks into the ground. Refused if another
 * crystal is less than 7 blocks away (asked by the team on 22 December 2026: spires were growing on other spires); offset
 * limited to 7 blocks so that it does not look like an arch.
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
        // anchored foot: each column of the foot must find the ground at most 4 blocks below the surface (edge of a step
        // or canyon: otherwise part of the foot hung; the team's feedback of 22 December 2026), and the foot goes down to it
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
            // block under the centre of the previous slice: the leaning tip stays attached by a face (it sometimes held
            // only by an edge and seemed to float)
            pos.set(prevX, origin.getY() + y, prevZ);
            if (level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, crystal, 2);
            }
            // and the centre block of this slice: each slice touches the next, even at the tip, where the disc may
            // contain no block centre (with the corner if the centre jumped diagonally)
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
                    // roots (y < 0) only in rock: no crystal hanging from the ceiling of a cave
                    if (y < 0 ? !level.isEmptyBlock(pos) : level.getBlockState(pos).canBeReplaced()) {
                        level.setBlock(pos, crystal, 2);
                    }
                }
            }
        }
        return true;
    }

    /**
     * True if a crystal block (spire, crystal cluster) is less than 7 blocks away, from 2 below the ground to 12 above.
     */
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
