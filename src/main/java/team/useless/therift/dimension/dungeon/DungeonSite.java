package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.GiantTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Place of a dungeon (step 6f): one per giant petrified forest island, at the centre of the island, in one of eight
 * orientations (four quarter turns, mirrored or not) drawn from the world seed. The plan ({@link ForestDungeon}) is
 * drawn in local coordinates; {@code (CENTER, 0, CENTER)} falls at the centre of the island, at height {@link #BASE}.
 */
public record DungeonSite(int cx, int cz, int orientation, long seed) {
    /** Middle of the plan, in local coordinates. */
    public static final int CENTER = 100;
    /** World height of local y 0. */
    public static final int BASE = 27;
    /** No dungeon block or added rock beyond this distance from the centre (per axis). */
    public static final int REACH = 119;
    /** Middle of the mound carrying the tree (local coordinates) and ground height there (world). */
    private static final int HILL = 36;
    private static final double HILL_TOP = BASE + ForestDungeon.SURFACE + 0.5;

    /** Hollow volumes, seen from above, and their lowest floor (local coordinates): the rock goes down below it. */
    private static final int[][] PARTS = {
            {-3, -3, 95, 95, ForestDungeon.H1 - 5}, {98, -10, 122, 38, ForestDungeon.H1 - 6}, {98, 2, 186, 56, ForestDungeon.H1 - 6}, {2, 98, 56, 186, ForestDungeon.H1 - 6},
            {84, 84, 132, 132, ForestDungeon.H2 - 3}, {138, 68, 189, 120, ForestDungeon.H2 - 4}, {68, 138, 120, 189, ForestDungeon.H2 - 4},
            {160, 56, 182, 84, ForestDungeon.H1 - 6}, {56, 160, 84, 182, ForestDungeon.H1 - 6}, {168, 92, 190, 120, ForestDungeon.H2 - 4}, {92, 168, 120, 190, ForestDungeon.H2 - 4},
            {124, 124, 152, 152, -3}, {121, 121, 200, 216, -3}, {197, 155, 217, 181, -3},
            {104, -7, 173, 47, CryptArena.FLOOR - 3}, {72, -3, 104, 32, CryptArena.FLOOR}, {90, 26, 120, 50, CryptArena.FLOOR - 3}};

    @Nullable
    public static DungeonSite of(@Nullable GiantIslands.Island island) {
        if (island == null || island.kind() != GiantIslands.Kind.FOREST) {
            return null;
        }
        final long h = island.seed() * 0x9E3779B97F4A7C15L ^ 0x6F0_12E5L;
        return new DungeonSite((island.x() >> 4) * 16 + 8, (island.z() >> 4) * 16 + 8, (int) ((h >>> 33) & 7), h);
    }

    /** Dungeon whose mound or rock can reach (x, z), even outside the blocks' bounds, or null. */
    @Nullable
    public static DungeonSite around(int x, int z) {
        final DungeonSite site = of(GiantIslands.nearest(x, z));
        return site != null && Math.abs(x - site.cx) <= 2 * REACH && Math.abs(z - site.cz) <= 2 * REACH ? site : null;
    }

    /** Dungeon whose bounds contain (x, z), or null. */
    @Nullable
    public static DungeonSite at(int x, int z) {
        final DungeonSite site = of(GiantIslands.nearest(x, z));
        return site != null && Math.abs(x - site.cx) <= REACH && Math.abs(z - site.cz) <= REACH ? site : null;
    }

    /** Does the dungeon's plan occupy this cell (room, shell or passage)? */
    public static boolean covers(int x, int y, int z) {
        final DungeonSite site = at(x, z);
        return site != null && ForestDungeon.plan(site).code(site.localX(x, z), y - BASE, site.localZ(x, z)) != DungeonPlan.NOTHING;
    }

    public ChunkPos chunk() {
        return new ChunkPos(cx >> 4, cz >> 4);
    }

    private Rotation rotation() {
        return Rotation.values()[orientation & 3];
    }

    public BlockState orient(BlockState state) {
        return ((orientation & 4) != 0 ? state.mirror(Mirror.FRONT_BACK) : state).rotate(rotation());
    }

    public BlockPos toWorld(int x, int y, int z) {
        int dx = x - CENTER;
        final int dz = z - CENTER;
        if ((orientation & 4) != 0) {
            dx = -dx;
        }
        return switch (orientation & 3) {
            case 0 -> new BlockPos(cx + dx, BASE + y, cz + dz);
            case 1 -> new BlockPos(cx - dz, BASE + y, cz + dx);
            case 2 -> new BlockPos(cx - dx, BASE + y, cz - dz);
            default -> new BlockPos(cx + dz, BASE + y, cz - dx);
        };
    }

    public BlockPos toWorld(BlockPos local) {
        return toWorld(local.getX(), local.getY(), local.getZ());
    }

    public int localX(int x, int z) {
        final int dx = x - cx, dz = z - cz;
        final int l = switch (orientation & 3) {
            case 0 -> dx;
            case 1 -> dz;
            case 2 -> -dx;
            default -> -dz;
        };
        return CENTER + ((orientation & 4) != 0 ? -l : l);
    }

    public int localZ(int x, int z) {
        final int dx = x - cx, dz = z - cz;
        return CENTER + switch (orientation & 3) {
            case 0 -> dz;
            case 1 -> -dx;
            case 2 -> -dz;
            default -> dx;
        };
    }

    public BlockPos toLocal(BlockPos pos) {
        return new BlockPos(localX(pos.getX(), pos.getZ()), pos.getY() - BASE, localZ(pos.getX(), pos.getZ()));
    }

    /** Distance to the middle of the tree's mound. */
    public double hillDistance(int x, int z) {
        return Math.hypot(localX(x, z) - HILL, localZ(x, z) - HILL);
    }

    /** Surface of the island, raised as a flat mound under the tree ({@code natural}: height without a dungeon). */
    public double surface(int x, int z, double natural) {
        double t = Mth.clamp((125 - hillDistance(x, z)) / 80.0, 0.0, 1.0);
        t = t * t * (3 - 2 * t);
        return Mth.lerp(t, natural, HILL_TOP);
    }

    /** Bottom of the rock to keep under the dungeon (world), infinite outside its neighbourhood. */
    public double rockBottom(int x, int z) {
        final int lx = localX(x, z), lz = localZ(x, z);
        double best = Double.POSITIVE_INFINITY;
        for (int[] p : PARTS) {
            final double dx = Math.max(0, Math.max(p[0] - lx, lx - p[2])), dz = Math.max(0, Math.max(p[1] - lz, lz - p[3]));
            best = Math.min(best, p[4] + 1.3 * Math.max(0, Math.sqrt(dx * dx + dz * dz) - 5));
        }
        return BASE + best - 5;
    }

    /**
     * Underside of the island (world): an irregular mass, always at least as low as {@link #rockBottom}. The rooms are rectangles, and
     * the rock followed their edges: straight walls and a flat bottom seen from below (the team's screenshot of 26 December 2026).
     */
    public double underside(int x, int z) {
        // the edges of the rooms undulate: no straight ridge
        final double lx = localX(x, z) + 11 * GiantTerrain.noise(x, z, 34, 82), lz = localZ(x, z) + 11 * GiantTerrain.noise(x, z, 34, 83);
        // the mass overhangs the rooms more or less far
        final double spread = 17 + 13 * GiantTerrain.noise(x, z, 46, 73) + 6 * GiantTerrain.noise(x, z, 17, 74);
        double best = 200;
        for (int[] p : PARTS) {
            final double dx = Math.max(0, Math.max(p[0] - lx, lx - p[2])), dz = Math.max(0, Math.max(p[1] - lz, lz - p[3]));
            final double d = Math.max(0, Math.sqrt(dx * dx + dz * dz) - 5 - Math.max(0, spread));
            // sloping more and more steeply, then blended with the neighbouring rooms
            final double one = p[4] + 1.15 * d * d / (d + 9), h = Math.max(0, 14 - Math.abs(best - one)) / 14;
            best = Math.min(best, one) - h * h * 3.5;
        }
        final double lobes = 7 + 7 * GiantTerrain.noise(x, z, 37, 75) + 3 * GiantTerrain.noise(x, z, 12, 76);
        return Math.max(3, Math.min(BASE + best - 5 - Math.max(0, lobes) - spikes(x, z), rockBottom(x, z)));
    }

    /** Hanging spikes of rock: 26-block cells, two in five empty. */
    private static double spikes(int x, int z) {
        final int ci = Math.floorDiv(x, 26), cj = Math.floorDiv(z, 26);
        double most = 0;
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                if (GiantTerrain.hash(i, j, 77) < 0.4) {
                    continue;
                }
                final double r = 4 + 4 * GiantTerrain.hash(i, j, 78);
                final double d = Math.hypot(x - i * 26 - 26 * GiantTerrain.hash(i, j, 79), z - j * 26 - 26 * GiantTerrain.hash(i, j, 80));
                most = Math.max(most, d < r ? (6 + 9 * GiantTerrain.hash(i, j, 81)) * (1 - d / r) : 0);
            }
        }
        return most;
    }
}
