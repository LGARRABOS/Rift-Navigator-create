package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.dimension.content.MechanicsContent;
import team.useless.therift.dimension.dungeon.OutsideDungeon;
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
 * Rift cloud hanging in the real sky (the team, 29 December 2026: clouds at ground level). Before, it was a {@code
 * minecraft:ore} vein placed in the air; but Minecraft places a vein only if its bottom is below the surface, so all the
 * clouds almost touched some relief: ground, cliff, cave or underside of an island. Here, the cloud is raised well above
 * the land it flies over; above the void, it keeps its height. Nothing touches it.
 */
public final class RiftCloudFeature extends Feature<RiftCloudFeature.Config> {
    /**
     * Half-width of the largest cloud, and width of air required around it. A feature reads only neighbouring chunks: 16 blocks at
     * most.
     */
    private static final int REACH = 10, MARGIN = 5;
    /** Blocks from the centre to the bottom and the top of the cloud. */
    private static final int DEPTH = 4;
    private static final int TOP = 215;

    /**
     * Air between the ground (trees already placed included) and the bottom of the cloud; chances of keeping a cloud above land and
     * above the void.
     */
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
        // Same silhouette as a vein: balls along a roughly horizontal segment, bigger in the middle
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
