package team.useless.therift.dimension.world;

import team.useless.therift.dimension.content.ReefContent;
import team.useless.therift.dimension.content.TerrainContent;
import team.useless.therift.dimension.reef.ReefSite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Seas, shores and dry beds of the reefs. Called right after the caves ({@code mixin/CarversMixin}), so before the chunk or a
 * neighbour places anything there: an arch or plants of the neighbour are never cut. The terrain noise already gives the
 * general shape; here the ground is set exactly to the height of {@link ReefTerrain}, a skin of rock closes the caves under
 * the water and against it, then the water is placed as sources: it flows only if it is touched.
 */
public final class ReefSea {
    /** Solid rock under the bottom and under the shores. */
    private static final int SKIN = 8;

    private ReefSea() {
    }

    public static void fill(ChunkAccess chunk) {
        final int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final BlockState water = TerrainContent.RIFT_WATER_BLOCK.get().defaultBlockState();
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                final ReefTerrain.Column c = ReefTerrain.at(x, z);
                if (c == null || c.t() <= ReefTerrain.BLEND && c.stream() > 9 && c.channel() <= 0.35 && ReefSite.exact(x, z) <= 0) {
                    continue;
                }
                final int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
                final boolean hole = top <= chunk.getMinBuildHeight() + 1;
                if (hole && !c.wet()) {
                    continue;
                }
                int ground = c.ground();
                if (c.t() < ReefTerrain.EXACT && c.stream() > 9) {
                    ground = (int) Math.round(Mth.clampedLerp(top, ground,
                            Math.max((c.t() - ReefTerrain.BLEND) / (ReefTerrain.EXACT - ReefTerrain.BLEND), ReefSite.exact(x, z))));
                }
                // rock above the wanted ground: removed
                for (int y = Math.max(top, c.wet() ? c.water() : ground) + 4; y > ground; y--) {
                    final BlockState there = chunk.getBlockState(pos.set(x, y, z));
                    if (there.isAir() || isGround(there)) {
                        final BlockState want = c.wet() && y <= c.water() ? water : Blocks.AIR.defaultBlockState();
                        if (there != want) {
                            chunk.setBlockState(pos, want, false);
                        }
                    }
                }
                final boolean sand = c.sandy() && c.stream() > 5 || c.t() >= 0;
                final int solid = c.t() > ReefTerrain.EXACT || c.stream() < 9 ? hole ? 3 : SKIN : 1;
                for (int y = ground; y > ground - 12; y--) {
                    final int depth = ground - y;
                    pos.set(x, y, z);
                    final BlockState there = chunk.getBlockState(pos);
                    final boolean empty = !isGround(there);
                    if (empty && depth >= solid && y <= top) {
                        continue;
                    }
                    if (empty && hole && depth >= solid) {
                        break;
                    }
                    chunk.setBlockState(pos, layer(c, x, y, z, depth, sand), false);
                }
                if (c.stream() < 2.7) {
                    chunk.markPosForPostprocessing(pos.set(x, c.water(), z)); // the stream flows as soon as it loads
                }
            }
        }
    }

    private static boolean isGround(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && state.is(ReefDecorFeature.GROUND);
    }

    private static BlockState layer(ReefTerrain.Column c, int x, int y, int z, int depth, boolean sand) {
        final BlockState stone = FallenTrunkFeature.state(
                GiantTerrain.noise(x + y * 0.7, z - y * 0.4, 11, 268) > 0.25 ? "mossy_riftstone" : "riftstone");
        if (c.stream() < 5 && c.t() < 0) {
            return depth < 1 && c.stream() >= 2.7 && GiantTerrain.hash(x, z, 205) > 0.4 ? FallenTrunkFeature.state("golden_moss_block")
                    : depth < 3 ? FallenTrunkFeature.state("mossy_riftstone") : stone;
        }
        if (sand) {
            if (depth >= (c.t() >= 0 ? 6 : 7)) {
                return stone;
            }
            if (depth >= 3) {
                return ReefContent.REEF_SANDSTONE.get().defaultBlockState();
            }
            if (c.depth() > 19 && GiantTerrain.noise(x, z, 9, 267) > -0.2) {
                return stone; // rocky bottom of the great depths
            }
            return (GiantTerrain.noise(x, z, 30, 266) > 0.45 ? ReefContent.SHELL_GRAVEL : ReefContent.REEF_SAND).get().defaultBlockState();
        }
        return depth < 1 ? FallenTrunkFeature.state("golden_moss_block") : depth < 3 ? FallenTrunkFeature.state("rift_dirt")
                : depth < 8 ? ReefContent.REEF_SANDSTONE.get().defaultBlockState() : stone;
    }
}
