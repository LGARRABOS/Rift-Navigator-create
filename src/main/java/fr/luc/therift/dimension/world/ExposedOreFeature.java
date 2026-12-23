package fr.luc.therift.dimension.world;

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
 * Filon de minerai pose contre l'air (demande de Luc du 22 decembre 2026 : des minerais visibles dans les grottes et sur
 * les contours des iles). Depuis l'origine, cherche au hasard (48 essais, +-7 blocs en x et z, +-10 en y) un bloc que
 * le minerai peut remplacer et qui touche de l'air par une face : paroi, plafond ou sol de grotte, falaise, dessous de
 * l'ile. Le filon est pose la par l'element de minerai de Minecraft, avec la meme configuration. Rien trouve : rien
 * n'est pose.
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
