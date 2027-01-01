package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import team.useless.therift.TheRift;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Terraced lagoons of the reefs: 2 to 4 basins of rift water stepped along the slope, edged with mossy stone and golden
 * moss, each overflowing into the next through a notch; at the edge of the island, the last pours in a cascade into the
 * void. Everything stays within 22 blocks of the centre of the chunk.
 */
public final class TerracedPoolsFeature extends Feature<NoneFeatureConfiguration> {
    private static final int VOID_DROP = 15;
    /**
     * Distance to the centre of the chunk: a feature modifies the chunk and its neighbours (24 blocks from the centre).
     */
    private static final int REACH = 22;

    public TerracedPoolsFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private record Pool(int x, int z, int radius, int water) {
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final RandomSource random = context.random();
        final int cx = (context.origin().getX() & ~15) + 8, cz = (context.origin().getZ() & ~15) + 8;
        if (ReefTerrain.sea(cx, cz) > -0.7) {
            return false; // the shore of a sea stays whole
        }
        final int h0 = top(level, cx, cz);
        if (h0 < 0 || !level.getBlockState(new BlockPos(cx, h0, cz)).is(FallenTrunkFeature.state("golden_moss_block").getBlock())) {
            return false;
        }
        // direction of the slope: the one where the ground drops most at 8 blocks, between 2 and 7 blocks lower; towards the edge of the
        // island first if the void is at most 22 blocks away (reading further leaves the allowed zone) (for the cascade)
        Direction down = null;
        int best = 1;
        boolean towardEdge = false;
        int edgeAt = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            final int h = top(level, cx + d.getStepX() * 8, cz + d.getStepZ() * 8);
            if (h < 0 || h0 - h < 1 || h0 - h > 9) {
                continue;
            }
            boolean edge = false;
            int k = 10;
            for (; k <= REACH && !edge; k += 2) {
                final int far = top(level, cx + d.getStepX() * k, cz + d.getStepZ() * k);
                edge = far < 0;
            }
            if (edge && !towardEdge || edge == towardEdge && h0 - h > best) {
                best = h0 - h;
                down = d;
                towardEdge = edge;
                edgeAt = k - 2;
            }
        }
        if (down != null && !towardEdge && best < 2) {
            down = null;
        }
        if (down == null) {
            return false;
        }
        final int count = 2 + random.nextInt(3);
        final int[] radii = new int[count];
        int span = 0;
        for (int i = 0; i < count; i++) {
            radii[i] = 2 + random.nextInt(2);
            span += i == 0 ? 0 : radii[i - 1] + radii[i];
        }
        // towards the edge: the chain ends just before the void (the last rim 2 blocks from the edge)
        int offset = -6;
        if (towardEdge) {
            offset = Math.max(-REACH + radii[0] + 1, edgeAt - 3 - radii[count - 1] - span);
        }
        final List<Pool> pools = new ArrayList<>();
        int x = cx + down.getStepX() * offset, z = cz + down.getStepZ() * offset;
        int water = Integer.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            final int radius = radii[i];
            if (i > 0) {
                final int step = pools.get(i - 1).radius() + radius;
                x += down.getStepX() * step;
                z += down.getStepZ() * step;
            }
            if (Math.abs(x - cx) + radius > REACH || Math.abs(z - cz) + radius > REACH) {
                break;
            }
            // water level: below the lowest ground of the edge, one to three blocks below the previous basin
            int low = Integer.MAX_VALUE;
            for (int ox = -radius - 1; ox <= radius + 1; ox++) {
                for (int oz = -radius - 1; oz <= radius + 1; oz++) {
                    if (ox * ox + oz * oz <= (radius + 1) * (radius + 1)) {
                        final int h = top(level, x + ox, z + oz);
                        if (h < 0) {
                            low = Integer.MIN_VALUE;
                        }
                        low = Math.min(low, h);
                    }
                }
            }
            int level0 = low - 1;
            if (i > 0) {
                level0 = Math.max(water - 3, Math.min(level0, water - 1));
            }
            if (low == Integer.MIN_VALUE || low - level0 > 4) {
                break;
            }
            water = level0;
            pools.add(new Pool(x, z, radius, water));
        }
        if (pools.size() < 2) {
            return false;
        }
        final BlockState liquid = FallenTrunkFeature.state("rift_water");
        final BlockState mossy = FallenTrunkFeature.state("mossy_riftstone");
        final BlockState moss = FallenTrunkFeature.state("golden_moss_block");
        final BlockState stone = FallenTrunkFeature.state("riftstone");
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final List<BlockPos> wet = new ArrayList<>();
        for (int i = 0; i < pools.size(); i++) {
            final Pool p = pools.get(i);
            final int r = p.radius();
            for (int ox = -r - 1; ox <= r + 1; ox++) {
                for (int oz = -r - 1; oz <= r + 1; oz++) {
                    final double d = Math.sqrt(ox * ox + oz * oz);
                    if (d > r + 1.2) {
                        continue;
                    }
                    final int px = p.x() + ox, pz = p.z() + oz;
                    final int ground = top(level, px, pz);
                    final boolean inside = d < r + 0.3;
                    final int depth = d < r - 0.8 ? 2 : 1;
                    // digs above the water, fills below down to the ground (foundation)
                    for (int y = p.water() + 1; y <= ground + 1; y++) {
                        if (inside || y > p.water() + 1) {
                            level.setBlock(pos.set(px, y, pz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                    if (inside) {
                        for (int y = p.water() - depth + 1; y <= p.water(); y++) {
                            level.setBlock(pos.set(px, y, pz), liquid, Block.UPDATE_CLIENTS);
                            wet.add(pos.immutable());
                        }
                        fill(level, pos.set(px, p.water() - depth, pz), mossy, stone);
                    } else {
                        // rim, except where it touches the previous basin (already dug)
                        if (i > 0 && isWater(level, pos.set(px, pools.get(i - 1).water(), pz))) {
                            continue;
                        }
                        level.setBlock(pos.set(px, p.water() + 1, pz), random.nextInt(3) == 0 ? moss : mossy, Block.UPDATE_CLIENTS);
                        fill(level, pos.set(px, p.water(), pz), mossy, stone);
                    }
                }
            }
            // notch towards the next basin
            if (i + 1 < pools.size()) {
                final int nx = p.x() + down.getStepX() * (r + 1), nz = p.z() + down.getStepZ() * (r + 1);
                level.setBlock(pos.set(nx, p.water() + 1, nz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(pos.set(nx, p.water(), nz), liquid, Block.UPDATE_CLIENTS);
                wet.add(pos.immutable());
            }
        }
        // cascade: if the void is at most 18 blocks after the last basin, a stepped stream joins it (the water follows
        // the descent of the ground, at its level or lower, never higher)
        final Pool last = pools.get(pools.size() - 1);
        final List<BlockPos> channel = new ArrayList<>();
        boolean edge = false;
        int y = last.water();
        for (int k = last.radius() + 1; k <= last.radius() + 18; k++) {
            final int px = last.x() + down.getStepX() * k, pz = last.z() + down.getStepZ() * k;
            if (Math.abs(px - cx) > REACH || Math.abs(pz - cz) > REACH) {
                break;
            }
            final int ground = top(level, px, pz);
            if (ground < 0 || ground < y - VOID_DROP) {
                edge = true;
                break;
            }
            y = Math.min(y, ground);
            channel.add(new BlockPos(px, y, pz));
        }
        if (edge) {
            for (BlockPos c : channel) {
                for (int up = c.getY() + 1; up <= c.getY() + 4; up++) {
                    level.setBlock(pos.set(c.getX(), up, c.getZ()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                level.setBlock(c, liquid, Block.UPDATE_CLIENTS);
                fill(level, pos.set(c.getX(), c.getY() - 1, c.getZ()), mossy, stone);
                wet.add(c);
            }
        }
        for (BlockPos w : wet) {
            level.scheduleTick(w, liquid.getFluidState().getType(), 0);
        }
        if (Boolean.getBoolean("therift.logRuins")) {
            TheRift.LOGGER.info("Lagons en terrasses en {} {} {} ({} bassins{})", pools.get(0).x(), pools.get(0).water(),
                    pools.get(0).z(), pools.size(), edge ? ", cascade" : towardEdge ? ", vers le bord" : "");
        }
        return true;
    }

    /** The given block, then stone down to the ground (6 blocks at most). */
    private static void fill(WorldGenLevel level, BlockPos.MutableBlockPos pos, BlockState first, BlockState below) {
        level.setBlock(pos, first, Block.UPDATE_CLIENTS);
        for (int k = 0; k < 6; k++) {
            pos.move(Direction.DOWN);
            if (!level.getBlockState(pos).isAir() && level.getBlockState(pos).getFluidState().isEmpty()) {
                return;
            }
            level.setBlock(pos, below, Block.UPDATE_CLIENTS);
        }
    }

    private static boolean isWater(WorldGenLevel level, BlockPos pos) {
        return !level.getFluidState(pos).isEmpty();
    }

    /** Last solid block of the column (excluding plants and leaves), -1 above the void. */
    private static int top(WorldGenLevel level, int x, int z) {
        final int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        return h <= level.getMinBuildHeight() + 1 ? -1 : h;
    }
}
