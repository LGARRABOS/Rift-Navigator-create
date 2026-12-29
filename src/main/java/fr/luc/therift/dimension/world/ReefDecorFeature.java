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
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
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
    private static final int CORAL_CELL = 22, POOL_CELL = 30, TREE_CELL = 7, FALLEN_CELL = 19;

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
        for (int i = Math.floorDiv(x0, FALLEN_CELL); i <= Math.floorDiv(x0 + 15, FALLEN_CELL); i++) {
            for (int j = Math.floorDiv(z0, FALLEN_CELL); j <= Math.floorDiv(z0 + 15, FALLEN_CELL); j++) {
                final int x = i * FALLEN_CELL + 2 + (int) (GiantTerrain.hash(i, j, 271) * 15), z = j * FALLEN_CELL + 2 + (int) (GiantTerrain.hash(i, j, 272) * 15);
                final ReefTerrain.Column c = inside(x, z, x0, z0) ? ReefTerrain.at(x, z) : null;
                if (c != null && ReefTerrain.fallenTree(c, i, j, x, z)) {
                    final RandomSource r = RandomSource.create((long) (GiantTerrain.hash(i, j, 273) * 1e15));
                    // sol trop inegal dans un sens : l'autre sens, puis un arbre plus petit
                    final boolean old = r.nextInt(4) == 0, east = r.nextBoolean();
                    if (!(old && (fallen(level, r, x, z, true, east) || fallen(level, r, x, z, true, !east)))
                            && !fallen(level, r, x, z, false, east)) {
                        fallen(level, r, x, z, false, !east);
                    }
                }
            }
        }
        return true;
    }

    // ---- Arbres tombes

    /**
     * Arbre tombe (demande de Luc, 27 decembre 2026), meme bois que les arbres debout. Ancien : tronc de 2 x 2 a demi enfonce, moussu,
     * avec sa souche. Sinon : tronc d'un bloc, casse au-dessus de sa souche ou deracine, avec parfois ce qu'il reste de son feuillage.
     */
    private static boolean fallen(WorldGenLevel level, RandomSource r, int px, int pz, boolean old, boolean east) {
        final int size = old ? 2 : 1, length = old ? 11 + r.nextInt(6) : 7 + r.nextInt(6), start = -length / 2, foot = start - 1 - size;
        final Direction along = east ? Direction.EAST : Direction.SOUTH, across = along.getClockWise();
        final boolean uprooted = !old && r.nextInt(2) == 0;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, resting = 0;
        final int[] heights = new int[length];
        for (int a = foot; a < start + length; a++) {
            for (int b = 0; b < size; b++) {
                final int x = px + along.getStepX() * a + across.getStepX() * b, z = pz + along.getStepZ() * a + across.getStepZ() * b;
                final int h = floor(level, x, z);
                // vide, eau, ruine, arche, tronc ou autre arbre tombe : pas ici
                if (h < 30 || !level.getBlockState(new BlockPos(x, h, z)).is(GROUND) || !level.getFluidState(new BlockPos(x, h + 1, z)).isEmpty()) {
                    return false;
                }
                if (a >= start) {
                    min = Math.min(min, h);
                    max = Math.max(max, h);
                    heights[a - start] = Math.max(heights[a - start], h);
                } else if (Math.abs(h - floor(level, px, pz)) > 2) {
                    return false;
                }
            }
        }
        for (int h : heights) {
            resting += h == max ? 1 : 0;
        }
        // le tronc repose sur la moitie de sa longueur au moins, et des deux cotes de son milieu
        boolean head = false, tail = false;
        for (int q = 0; q < length; q++) {
            head |= heights[q] == max && q <= length / 2;
            tail |= heights[q] == max && q >= length / 2;
        }
        if (max - min > (old ? 1 : 2) || !old && (resting * 2 < length || !head || !tail)) {
            return false;
        }
        final String wood = r.nextBoolean() ? "rift" : "mist";
        final BlockState log = FallenTrunkFeature.state(wood + "_log").setValue(RotatedPillarBlock.AXIS, along.getAxis());
        final BlockState upright = log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), side = log.setValue(RotatedPillarBlock.AXIS, across.getAxis());
        final BlockState leaves = FallenTrunkFeature.state(wood + "_leaves").setValue(LeavesBlock.PERSISTENT, true);
        final BlockState carpet = BiomeContent.GOLDEN_MOSS_CARPET.get().defaultBlockState();
        final int bottom = old ? max : max + 1; // ancien : a demi enfonce
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int a = start; a < start + length; a++) {
            for (int b = 0; b < size; b++) {
                for (int y = 0; y < size; y++) {
                    if (old && y == 1 && a >= start + length - 2 && b == 0) {
                        continue; // bout casse, plus mince
                    }
                    level.setBlock(pos.set(px + along.getStepX() * a + across.getStepX() * b, bottom + y, pz + along.getStepZ() * a + across.getStepZ() * b), log, 2);
                }
                cover(level, pos.set(px + along.getStepX() * a + across.getStepX() * b, bottom + (old && a >= start + length - 2 && b == 0 ? 1 : size), pz + along.getStepZ() * a + across.getStepZ() * b),
                        r.nextFloat() < (old ? 0.6f : 0.25f) ? carpet : null);
            }
        }
        if (uprooted) {
            // motte de racines dressee contre le pied
            for (int b = -1; b <= 1; b++) {
                for (int y = -1; y <= 1; y++) {
                    pos.set(px + along.getStepX() * (start - 1) + across.getStepX() * b, bottom + y, pz + along.getStepZ() * (start - 1) + across.getStepZ() * b);
                    if ((b == 0 || y < 1 || r.nextInt(3) == 0) && soft(level.getBlockState(pos))) {
                        level.setBlock(pos, b == 0 && y >= 0 ? log : r.nextInt(3) == 0 ? side : TerrainContent.RIFT_DIRT.get().defaultBlockState(), 2);
                        cover(level, pos.move(Direction.UP), null);
                    }
                }
            }
        } else {
            for (int s = 0; s < size; s++) {
                for (int b = 0; b < size; b++) {
                    final int x = px + along.getStepX() * (foot + s) + across.getStepX() * b, z = pz + along.getStepZ() * (foot + s) + across.getStepZ() * b;
                    final int h = floor(level, x, z), top = h + 1 + r.nextInt(old ? 3 : 2);
                    for (int y = h; y <= top; y++) {
                        level.setBlock(pos.set(x, y, z), upright, 2);
                    }
                    cover(level, pos.set(x, top + 1, z), r.nextInt(3) == 0 ? carpet : null);
                }
            }
        }
        if (!old && r.nextInt(5) < 3) {
            // feuillage ecrase au bout du tronc
            final int tip = start + length - 1;
            for (int a = tip - 4; a <= tip + 2; a++) {
                for (int b = -3; b <= 3; b++) {
                    for (int y = -2; y <= 2; y++) {
                        final double q = Math.sqrt((a - tip + 1) * (a - tip + 1) * 0.8 + b * b + y * y * 2);
                        pos.set(px + along.getStepX() * a + across.getStepX() * b, bottom + y, pz + along.getStepZ() * a + across.getStepZ() * b);
                        if (q < 3.1 && r.nextFloat() < 1.3 - q * 0.27 && soft(level.getBlockState(pos))) {
                            level.setBlock(pos, leaves, 2);
                        }
                    }
                }
            }
        } else if (!old) {
            // branches cassees
            for (int n = 0, b = r.nextBoolean() ? 1 : -1; n < 3; n++, b = -b) {
                final int a = start + length - 2 - n * 2;
                pos.set(px + along.getStepX() * a + across.getStepX() * b, bottom, pz + along.getStepZ() * a + across.getStepZ() * b);
                if (soft(level.getBlockState(pos))) {
                    level.setBlock(pos, side, 2);
                    cover(level, pos.move(Direction.UP), null);
                }
            }
        }
        if (Boolean.getBoolean("therift.logRuins")) {
            TheRift.LOGGER.info("Arbre tombe en {} {} {} ({}, {}, {} blocs)", px, bottom, pz, wood, old ? "ancien" : uprooted ? "deracine" : "casse", length);
        }
        return true;
    }

    /** Une plante posee la ou le bois vient d'arriver ne tient plus : mousse a la place, ou rien. */
    private static void cover(WorldGenLevel level, BlockPos pos, BlockState carpet) {
        final BlockState there = level.getBlockState(pos);
        if (there.isAir() ? carpet != null : soft(there) && there.getFluidState().isEmpty()) {
            level.setBlock(pos, carpet == null ? Blocks.AIR.defaultBlockState() : carpet, 2);
        }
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

    /** Ecart avec le donjon : la muraille y couperait un arbre en deux. */
    private static final int DUNGEON = 14;

    private static boolean inside(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && !fr.luc.therift.dimension.reef.ReefSite.owns(x, z, DUNGEON);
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
