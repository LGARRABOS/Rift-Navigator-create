package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

/**
 * Ore vein placed against the air (asked by the team on 22 December 2026: ores visible in caves and on the outlines of the
 * islands). From the origin, searches at random (48 tries, +-7 blocks in x and z, +-10 in y) for a block that the ore
 * can replace and that touches air by a face: wall, ceiling or floor of a cave, cliff, underside of the island. The vein
 * is placed there by Minecraft's ore feature, with the same configuration. Nothing found: nothing is placed.
 */
public final class ExposedOreFeature extends Feature<OreConfiguration> {
    private static final int TRIES = 48;

    public ExposedOreFeature(Codec<OreConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<OreConfiguration> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final BlockPos origin = context.origin();
        final OreConfiguration config = context.config();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final BlockPos.MutableBlockPos side = new BlockPos.MutableBlockPos();
        for (int i = 0; i < TRIES; i++) {
            pos.setWithOffset(origin, random.nextInt(15) - 7, random.nextInt(21) - 10, random.nextInt(15) - 7);
            if (level.isOutsideBuildHeight(pos) || !replaceable(config, level.getBlockState(pos), random)) {
                continue;
            }
            for (Direction d : Direction.values()) {
                side.setWithOffset(pos, d);
                if (level.getBlockState(side).isAir()) {
                    return Feature.ORE.place(new FeaturePlaceContext<>(context.topFeature(), level, context.chunkGenerator(),
                            random, pos.immutable(), config));
                }
            }
        }
        return false;
    }

    private static boolean replaceable(OreConfiguration config, BlockState state, RandomSource random) {
        for (OreConfiguration.TargetBlockState target : config.targetStates) {
            if (target.target.test(state, random)) {
                return true;
            }
        }
        return false;
    }
}
