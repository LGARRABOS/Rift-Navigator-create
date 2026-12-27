package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.BiomeContent;
import fr.luc.therift.dimension.content.GiantKelpBlock;
import fr.luc.therift.dimension.content.ReefContent;
import fr.luc.therift.dimension.content.ReefPlantBlock;
import fr.luc.therift.dimension.content.TerrainContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Coraux geants (vivants pres de l'eau, blanchis au loin), mares, varech et petits coraux, arbres en bosquets : la foret
 * reprend ses droits sur l'ancien fond marin (Luc, 27 decembre 2026). Chaque tronçon pose ce dont le centre est chez lui.
 */
public final class ReefDecorFeature extends Feature<NoneFeatureConfiguration> {
    /** Sol naturel des recifs. */
    public static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, TheRift.id("reef_ground"));
    private static final int CORAL_CELL = 22, POOL_CELL = 30, TREE_CELL = 7;

    public ReefDecorFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final int x0 = context.origin().getX() & ~15, z0 = context.origin().getZ() & ~15;
        drown(level, x0, z0);
        for (int i = Math.floorDiv(x0, POOL_CELL); i <= Math.floorDiv(x0 + 15, POOL_CELL); i++) {
            for (int j = Math.floorDiv(z0, POOL_CELL); j <= Math.floorDiv(z0 + 15, POOL_CELL); j++) {
                final int x = i * POOL_CELL + (int) (GiantTerrain.hash(i, j, 231) * POOL_CELL), z = j * POOL_CELL + (int) (GiantTerrain.hash(i, j, 232) * POOL_CELL);
                if (inside(x, z, x0, z0) && GiantTerrain.hash(i, j, 230) < 0.38) {
                    pool(level, x, z, 2.5 + GiantTerrain.hash(i, j, 233) * 3.5);
                }
            }
        }
        for (int i = Math.floorDiv(x0, CORAL_CELL); i <= Math.floorDiv(x0 + 15, CORAL_CELL); i++) {
            for (int j = Math.floorDiv(z0, CORAL_CELL); j <= Math.floorDiv(z0 + 15, CORAL_CELL); j++) {
                final int x = i * CORAL_CELL + 4 + (int) (GiantTerrain.hash(i, j, 192) * 14), z = j * CORAL_CELL + 4 + (int) (GiantTerrain.hash(i, j, 193) * 14);
                if (inside(x, z, x0, z0)) {
                    coral(level, i, j, x, z);
                }
            }
        }
        plants(level, x0, z0);
        for (int i = Math.floorDiv(x0, TREE_CELL); i <= Math.floorDiv(x0 + 15, TREE_CELL); i++) {
            for (int j = Math.floorDiv(z0, TREE_CELL); j <= Math.floorDiv(z0 + 15, TREE_CELL); j++) {
                final int x = i * TREE_CELL + (int) (GiantTerrain.hash(i, j, 221) * 6), z = j * TREE_CELL + (int) (GiantTerrain.hash(i, j, 222) * 6);
                final ReefTerrain.Column c = inside(x, z, x0, z0) ? ReefTerrain.at(x, z) : null;
                if (c == null || !ReefTerrain.tree(c, i, j, x, z)) {
                    continue;
                }
                final BlockPos at = new BlockPos(x, floor(level, x, z) + 1, z);
                if (level.getBlockState(at.below()).is(BiomeContent.GOLDEN_MOSS_BLOCK.get())) {
                    final String name = GiantTerrain.hash(i, j, 226) < 0.5 ? "rift_tree" : "mist_tree";
                    level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                            .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, TheRift.id(name)))
                            .place(level, context.chunkGenerator(), context.random(), at);
                }
            }
        }
        return true;
    }

    /** Arches et rochers poses dans une mer : pas de mousse ni de terre sous l'eau, du sable et du gres. */
    private static void drown(WorldGenLevel level, int x0, int z0) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                final ReefTerrain.Column c = ReefTerrain.at(x, z);
                if (c == null || !c.wet()) {
                    continue;
                }
                for (int y = c.ground() + 1; y <= c.water(); y++) {
                    final BlockState there = level.getBlockState(pos.set(x, y, z));
                    if (there.is(BiomeContent.GOLDEN_MOSS_BLOCK.get())) {
                        level.setBlock(pos, ReefContent.REEF_SAND.get().defaultBlockState(), 2);
                    } else if (there.is(TerrainContent.RIFT_DIRT.get())) {
                        level.setBlock(pos, ReefContent.REEF_SANDSTONE.get().defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static boolean inside(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }

    /** Dernier bloc plein (l'eau et les feuilles ne comptent pas). */
    private static int floor(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
    }

    private static boolean soft(BlockState state) {
        return state.isAir() || state.getBlock() instanceof ReefPlantBlock || state.is(TerrainContent.RIFT_WATER_BLOCK.get())
                || state.canBeReplaced() || state.is(BiomeContent.GOLDEN_MOSS_CARPET.get());
    }

    // ---- Mares

    private static void pool(WorldGenLevel level, int px, int pz, double r) {
        final List<int[]> cells = new ArrayList<>(), rim = new ArrayList<>();
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int a = -8; a <= 8; a++) {
            for (int b = -8; b <= 8; b++) {
                final int x = px + a, z = pz + b;
                final double q = Math.hypot(a, b) + 1.4 * GiantTerrain.noise(x, z, 5, 234);
                if (q >= r + 1.8) {
                    continue;
                }
                final ReefTerrain.Column c = ReefTerrain.at(x, z);
                if (c == null || c.v() < 0.05 || c.t() > -0.12 || c.stream() < 10) {
                    return;
                }
                final int h = floor(level, x, z);
                if (!level.getBlockState(new BlockPos(x, h, z)).is(GROUND)) {
                    return;
                }
                low = Math.min(low, h);
                high = Math.max(high, h);
                (q < r ? cells : rim).add(new int[]{x, z, h, q < r - 1.6 ? 2 : 1});
            }
        }
        if (cells.isEmpty() || high - low > 4 || low < 30) {
            return;
        }
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final BlockState sand = ReefContent.REEF_SAND.get().defaultBlockState(), stone = ReefContent.REEF_SANDSTONE.get().defaultBlockState();
        for (int[] c : rim) {
            for (int y = low; y > low - 3; y--) {
                if (!level.getBlockState(pos.set(c[0], y, c[1])).is(GROUND)) {
                    level.setBlock(pos, stone, 2);
                }
            }
        }
        for (int[] c : cells) {
            for (int y = low + 1; y <= c[2] + 1; y++) {
                level.setBlock(pos.set(c[0], y, c[1]), Blocks.AIR.defaultBlockState(), 2);
            }
            for (int y = low; y > low - c[3]; y--) {
                level.setBlock(pos.set(c[0], y, c[1]), TerrainContent.RIFT_WATER_BLOCK.get().defaultBlockState(), 2);
            }
            level.setBlock(pos.set(c[0], low - c[3], c[1]), c[3] == 2 ? ReefContent.SHELL_GRAVEL.get().defaultBlockState() : sand, 2);
            level.setBlock(pos.set(c[0], low - c[3] - 1, c[1]), stone, 2);
            level.setBlock(pos.set(c[0], low - c[3] - 2, c[1]), stone, 2);
        }
    }

    // ---- Coraux geants

    private static final class Coral {
        final WorldGenLevel level;
        final BlockState block;
        final int maxY;
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final List<BlockPos> placed = new ArrayList<>();

        Coral(WorldGenLevel level, BlockState block, int maxY) {
            this.level = level;
            this.block = block;
            this.maxY = maxY;
        }

        void put(double x, double y, double z) {
            pos.set(Math.round(x), Math.round(y), Math.round(z));
            if (pos.getY() <= maxY && soft(level.getBlockState(pos))) {
                level.setBlock(pos, block, 2);
                placed.add(pos.immutable());
            }
        }

        void disc(double cx, double y, double cz, double q) {
            final int n = (int) Math.ceil(q);
            for (int a = -n; a <= n + 1; a++) {
                for (int b = -n; b <= n + 1; b++) {
                    if (Math.hypot(a, b) <= q * (1 + 0.13 * GiantTerrain.noise(cx + a, cz + b, 3, 240))) {
                        put(cx + a, y, cz + b);
                    }
                }
            }
        }
    }

    private static void coral(WorldGenLevel level, int i, int j, int px, int pz) {
        final ReefTerrain.Column c = ReefTerrain.at(px, pz);
        if (c == null || c.v() < 0.07 || c.depth() > 17 && GiantTerrain.hash(i, j, 198) < 0.5 || c.stream() < 12) {
            return;
        }
        final boolean near = c.t() > -0.75;
        if (GiantTerrain.hash(i, j, 191) > (near ? 0.6 : 0.26) || !near && GiantTerrain.noise(px, pz, 95, 190) < -0.35) {
            return;
        }
        final int base = floor(level, px, pz);
        if (base < 30 || !level.getBlockState(new BlockPos(px, base, pz)).is(GROUND)) {
            return;
        }
        final RandomSource r = RandomSource.create((long) (GiantTerrain.hash(i, j, 199) * 1e15));
        final boolean live = c.t() > -0.6;
        final int color = live ? r.nextInt(3) : 3;
        final BlockState block = List.of(ReefContent.ROSE_CORAL_BLOCK, ReefContent.AMBER_CORAL_BLOCK, ReefContent.TURQUOISE_CORAL_BLOCK,
                ReefContent.BLEACHED_CORAL_BLOCK).get(color).get().defaultBlockState();
        final BlockState twig = List.of(ReefContent.ROSE_CORAL, ReefContent.AMBER_CORAL, ReefContent.TURQUOISE_CORAL,
                ReefContent.BLEACHED_CORAL).get(color).get().defaultBlockState();
        final int maxY = c.wet() ? c.water() + (r.nextFloat() < 0.25 ? 4 : -1) : 220;
        final Coral k = new Coral(level, block, maxY);
        final double kind = r.nextDouble();
        if (kind < 0.3) {
            // tables
            final int n = 1 + r.nextInt(3);
            final double height = 4 + r.nextDouble() * 9 * (c.depth() > 8 ? 1.8 : 1);
            for (int y = -2; y <= height; y++) {
                k.disc(px, base + y, pz, 1.1 + Math.max(0, 1.4 - y * 0.4));
            }
            for (int q = 0; q < n; q++) {
                final double y = height - q * 3.5, size = 3.2 + r.nextDouble() * 3.6 - q * 0.3;
                if (y < 2) {
                    break;
                }
                k.disc(px, base + y - 1, pz, size * 0.45);
                k.disc(px + (r.nextDouble() - 0.5) * 3, base + y, pz + (r.nextDouble() - 0.5) * 3, size);
            }
        } else if (kind < 0.55) {
            // boule
            final double q = 2.5 + r.nextDouble() * 3.4;
            for (int y = -3; y <= 7; y++) {
                for (int a = -7; a <= 7; a++) {
                    for (int b = -7; b <= 7; b++) {
                        if (Math.sqrt(a * a + y * y * 1.32 + b * b) < q * (1 + 0.12 * GiantTerrain.noise(px + a, pz + b + y, 3, 241))) {
                            k.put(px + a, base + y + 0.4, pz + b);
                        }
                    }
                }
            }
        } else if (kind < 0.8) {
            // branches
            final int n = 4 + r.nextInt(4);
            for (int q = 0; q < n; q++) {
                final double angle = q / (double) n * Math.PI * 2 + r.nextDouble(), length = 4 + r.nextDouble() * 7;
                final double ca = Math.cos(angle), sa = Math.sin(angle);
                double x = px, y = base - 1, z = pz;
                for (int s = 0; s < length * 2; s++) {
                    k.put(x, y, z);
                    if (s < 5) {
                        k.put(x + 1, y, z);
                    }
                    if (s > length && s % 3 == 0) {
                        k.put(x + Math.cos(angle + 1.5), y, z + Math.sin(angle + 1.5));
                    }
                    y += 0.5 + s / length * 0.12;
                    x += ca * 0.34;
                    z += sa * 0.34;
                }
            }
        } else {
            // colonne
            final double height = 8 + r.nextDouble() * (live ? 11 : 16);
            for (int y = -2; y <= height; y++) {
                k.disc(px + 1.6 * Math.sin(y / 3.4), base + y, pz + 1.6 * Math.cos(y / 4.0),
                        (1.4 + 1.9 * (1 - y / height)) * (1 + 0.35 * Math.sin(y * 1.3)));
            }
        }
        // brins et mousse sur le massif
        for (BlockPos p : k.placed) {
            final BlockPos up = p.above();
            if (GiantTerrain.hash(p.getX() * 3L + p.getY(), p.getZ(), 242) >= 0.3) {
                continue;
            }
            final double pick = GiantTerrain.hash(p.getX(), p.getZ(), 243);
            if (!live && pick < 0.75) {
                if (level.getBlockState(up).isAir()) {
                    level.setBlock(up, BiomeContent.GOLDEN_MOSS_CARPET.get().defaultBlockState(), 2);
                }
            } else {
                plant(level, up, live && pick > 0.7 && c.wet() ? ReefContent.SEA_ANEMONE.get().defaultBlockState() : twig);
            }
        }
    }

    private static void plant(WorldGenLevel level, BlockPos pos, BlockState state) {
        final BlockState there = level.getBlockState(pos);
        final boolean wet = there.is(TerrainContent.RIFT_WATER_BLOCK.get()) && there.getFluidState().isSource();
        if (wet || there.isAir()) {
            level.setBlock(pos, state.setValue(ReefPlantBlock.SUBMERGED, wet), 2);
        }
    }

    // ---- Petites plantes

    private static BlockState pick(double h, List<? extends java.util.function.Supplier<? extends Block>> blocks) {
        return blocks.get((int) (h * blocks.size())).get().defaultBlockState();
    }

    private static void plants(WorldGenLevel level, int x0, int z0) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                final double q = GiantTerrain.hash(x, z, 250);
                if (q >= 0.1) {
                    continue;
                }
                final ReefTerrain.Column c = ReefTerrain.at(x, z);
                if (c == null || c.v() <= 0.02 || c.stream() < 3) {
                    continue;
                }
                final int ground = floor(level, x, z);
                if (ground < 30 || !level.getBlockState(pos.set(x, ground, z)).is(GROUND)) {
                    continue;
                }
                final double kind = GiantTerrain.hash(x, z, 253);
                if (c.wet()) {
                    final int depth = c.water() - ground;
                    if (depth > 4 && GiantTerrain.noise(x, z, 26, 251) > 0.06) {
                        kelp(level, x, z, ground, Math.min(c.water() - 1, ground + 3 + (int) (GiantTerrain.hash(x, z, 252) * depth)));
                    } else if (q < 0.05) {
                        plant(level, pos.above(), pick(kind, List.of(ReefContent.ROSE_CORAL, ReefContent.AMBER_CORAL,
                                ReefContent.TURQUOISE_CORAL, ReefContent.TUBE_SPONGE, ReefContent.SEA_ANEMONE)));
                    }
                } else if (c.sandy() ? q < 0.02 : level.getFluidState(pos.above()).isSource()) {
                    plant(level, pos.above(), pick(kind, c.sandy() ? List.of(ReefContent.BLEACHED_CORAL, ReefContent.ROSE_CORAL, ReefContent.TUBE_SPONGE)
                            : List.of(ReefContent.ROSE_CORAL, ReefContent.SEA_ANEMONE, ReefContent.TURQUOISE_CORAL)));
                }
            }
        }
    }

    private static void kelp(WorldGenLevel level, int x, int z, int ground, int top) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int last = ground;
        while (last < top && level.getBlockState(pos.set(x, last + 1, z)).is(TerrainContent.RIFT_WATER_BLOCK.get())) {
            last++;
        }
        for (int y = ground + 1; y <= last; y++) {
            level.setBlock(pos.set(x, y, z), ReefContent.GIANT_KELP.get().defaultBlockState().setValue(GiantKelpBlock.PART,
                    y == last ? GiantKelpBlock.Part.TIP : Math.floorMod(y, 5) == 0 ? GiantKelpBlock.Part.BULB : GiantKelpBlock.Part.STEM), 2);
        }
    }
}
