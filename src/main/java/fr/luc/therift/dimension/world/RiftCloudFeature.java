package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.luc.therift.dimension.content.MechanicsContent;
import fr.luc.therift.dimension.dungeon.OutsideDungeon;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Nuage de faille suspendu dans le vrai ciel (Luc, 29 decembre 2026 : des nuages au ras du sol). Avant, c'etait un filon
 * {@code minecraft:ore} pose dans l'air ; or Minecraft ne pose un filon que si son bas est sous la surface, donc tous les
 * nuages touchaient presque un relief : sol, falaise, grotte ou dessous d'une ile. Ici, le nuage est remonte bien
 * au-dessus de la terre qu'il survole ; au-dessus du vide, il garde sa hauteur. Rien ne le touche.
 */
public final class RiftCloudFeature extends Feature<RiftCloudFeature.Config> {
    /** Demi-largeur du plus grand nuage, et largeur d'air exigee autour. Un element ne lit que les tronçons voisins : 16 blocs au plus. */
    private static final int REACH = 10, MARGIN = 5;
    /** Blocs du centre au bas et au haut du nuage. */
    private static final int DEPTH = 4;
    private static final int TOP = 215;

    /** Air entre le sol (arbres deja poses compris) et le bas du nuage ; chances de garder un nuage au-dessus de la terre et du vide. */
    public record Config(int clearance, float landChance, float voidChance) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 64).fieldOf("clearance").forGetter(Config::clearance),
                Codec.floatRange(0, 1).fieldOf("land_chance").forGetter(Config::landChance),
                Codec.floatRange(0, 1).fieldOf("void_chance").forGetter(Config::voidChance)).apply(i, Config::new));
    }

    public RiftCloudFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final int cx = context.origin().getX(), cz = context.origin().getZ();
        int cy = context.origin().getY();
        final int scan = REACH + MARGIN;
        int ground = level.getMinBuildHeight();
        for (int dx = -scan; dx <= scan; dx += 3) {
            for (int dz = -scan; dz <= scan; dz += 3) {
                ground = Math.max(ground, level.getHeight(Heightmap.Types.WORLD_SURFACE, cx + dx, cz + dz));
            }
        }
        final boolean land = ground > level.getMinBuildHeight();
        if (random.nextFloat() >= (land ? context.config().landChance() : context.config().voidChance())) {
            return false;
        }
        if (land) {
            cy = Math.max(cy, ground + context.config().clearance() + DEPTH + random.nextInt(20));
        }
        if (cy > TOP || OutsideDungeon.blocks(cx, cy, cz, REACH)) {
            return false;
        }
        // Meme silhouette qu'un filon : des boules le long d'un segment a peu pres horizontal, plus grosses au milieu
        final int balls = 24;
        final double angle = random.nextDouble() * Math.PI;
        final double ux = Math.cos(angle) * 6, uz = Math.sin(angle) * 6;
        final int y0 = random.nextInt(3) - 1, y1 = random.nextInt(3) - 1;
        final BlockState cloud = MechanicsContent.RIFT_CLOUD.get().defaultBlockState();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < balls; i++) {
            final double t = i / (double) (balls - 1);
            final double r = ((Mth.sin((float) (Math.PI * t)) + 1) * random.nextDouble() * 3 + 1) / 2;
            final double bx = cx + 0.5 + ux * (2 * t - 1), by = cy + 0.5 + Mth.lerp(t, y0, y1), bz = cz + 0.5 + uz * (2 * t - 1);
            for (int x = Mth.floor(bx - r); x <= Mth.floor(bx + r); x++) {
                for (int y = Mth.floor(by - r); y <= Mth.floor(by + r); y++) {
                    for (int z = Mth.floor(bz - r); z <= Mth.floor(bz + r); z++) {
                        if (Mth.lengthSquared(x + 0.5 - bx, y + 0.5 - by, z + 0.5 - bz) < r * r && level.isEmptyBlock(pos.set(x, y, z))) {
                            level.setBlock(pos, cloud, Block.UPDATE_CLIENTS);
                            placed = true;
                        }
                    }
                }
            }
        }
        return placed;
    }
}
