package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.GiantTerrain;
import team.useless.therift.dimension.world.ReefTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Place of the reef dungeon: one per giant reef island, at the edge, facing the void. The plan ({@link ReefDungeon}) is
 * drawn in local coordinates: the middle of the lake is at (0, 0), y is the world height, and the diagonal (+x, +z) goes
 * towards the void. The middle of the bounds is at ({@link #MIDDLE}, {@link #MIDDLE}).
 */
public record ReefSite(int cx, int cz, int turn, long seed) {
    public static final int MIDDLE = 25;
    /** No block of the dungeon beyond this distance from the middle, per axis: reach of structures. */
    public static final int REACH = 127;
    /** Radius within which all the terrain belongs to the dungeon; beyond it, the island's terrain. */
    public static final int GROUND = 119;
    private static final double SQRT2 = Math.sqrt(2);

    @Nullable
    public static ReefSite of(@Nullable GiantIslands.Island island) {
        if (island == null || island.kind() != GiantIslands.Kind.REEFS) {
            return null;
        }
        final double[] at = ReefTerrain.temple(island);
        final double outward = Math.toDegrees(Math.atan2(at[1] - island.z(), at[0] - island.x()));
        return new ReefSite((Mth.floor(at[0]) >> 4) * 16 + 8, (Mth.floor(at[1]) >> 4) * 16 + 8,
                Math.floorMod(Math.round((float) ((outward - 45) / 90)), 4), island.seed() * 0x9E3779B97F4A7C15L ^ 0x4EEF_1A6EL);
    }

    /** Dungeon whose bounds contain (x, z), or null. */
    @Nullable
    public static ReefSite at(int x, int z) {
        final ReefSite site = of(GiantIslands.nearest(x, z));
        return site != null && Math.abs(x - site.cx) <= REACH && Math.abs(z - site.cz) <= REACH ? site : null;
    }

    /** Terrain redone by the dungeon at this spot, with a margin. */
    public static boolean owns(int x, int z, int margin) {
        final ReefSite site = of(GiantIslands.nearest(x, z));
        return site != null && Math.abs(x - site.cx) < 260 && Math.abs(z - site.cz) < 260 && (Math.hypot(x - site.cx, z - site.cz) < GROUND + margin || ReefRelief.beyond(site, site.localX(x, z), site.localZ(x, z)) < margin - 2);
    }

    /**
     * Bay opened in the island in front of the arena, so that it hangs above the void: maximum value of the island at this
     * spot (see {@code GiantIslandDensity}), 1 where nothing changes.
     */
    public static double shore(GiantIslands.Island island, int x, int z) {
        final ReefSite site = of(island);
        if (site == null || Math.abs(x - site.cx) > 420 || Math.abs(z - site.cz) > 420) {
            return 1;
        }
        return edge(bay(site.localX(x, z), site.localZ(x, z), site.seed));
    }

    /**
     * Value of the island under the plan: the bay, and the natural coast when it passes near the site. Under the monuments,
     * there is always ground left.
     */
    double value(int x, int z) {
        final BlockPos w = toWorld(x, 0, z);
        // the coast does not follow the square outline of the village: it never comes under it, only beyond
        final double floor = 0.14 - 0.009 * (ReefRelief.monuments(x, z) - 11 * (0.5 + 0.5 * GiantTerrain.noise(x, z, 19, 904))), coast = GiantIslands.value(w.getX(), w.getZ());
        return Math.min(edge(bay(x, z, seed)), Math.max(coast, floor));
    }

    /** 1 in the arena's cove, 0 elsewhere: no other island grows there. */
    public static double cove(int x, int z) {
        final ReefSite site = of(GiantIslands.nearest(x, z));
        return site == null || Math.abs(x - site.cx) > 260 || Math.abs(z - site.cz) > 260 ? 0
                : Math.clamp(bay(site.localX(x, z), site.localZ(x, z), site.seed) / 12, 0, 1);
    }

    /**
     * Value of the island (see {@link GiantIslands}) according to the distance into the bay: a sloping coast like the others, not a straight
     * cut.
     */
    static double edge(double bay) {
        // offshore, the value drops: otherwise the small coastal islets grow above the arena
        return 0.03 - 0.0065 * bay - 0.05 * Math.max(0, bay - 6);
    }

    /** Height of the island's ground around the dungeon: see {@link ReefRelief#land}. */
    public static double land(GiantIslands.Island island, int x, int z, double natural) {
        final ReefSite site = of(island);
        return site == null || Math.abs(x - site.cx) > 240 || Math.abs(z - site.cz) > 240 ? natural : ReefRelief.land(site.localX(x, z), site.localZ(x, z), natural);
    }

    /**
     * Share, 0 to 1, in which the island's ground is set to the exact wanted height, so that the dungeon plan joins it without a
     * step.
     */
    public static double exact(int x, int z) {
        final ReefSite site = of(GiantIslands.nearest(x, z));
        if (site == null || Math.abs(x - site.cx) > 240 || Math.abs(z - site.cz) > 240) {
            return 0;
        }
        final double far = Math.min(Math.hypot(x - site.cx, z - site.cz) - GROUND, ReefRelief.beyond(site, site.localX(x, z), site.localZ(x, z)));
        return Math.clamp((40 - far) / 30, 0, 1);
    }

    /** Distance into the bay (positive: the void), in local coordinates. */
    static double bay(int x, int z, long seed) {
        final double u = (x + z) / SQRT2, v = Math.abs(x - z) / SQRT2;
        final double wave = 5 * GiantTerrain.noise(x, z, 34, 901 + (seed & 7)) + 2.5 * GiantTerrain.noise(x, z, 14, 903) + 1.2 * GiantTerrain.noise(x, z, 6, 902);
        // a round cove around the arena, opening out to sea
        final double from = 117;
        if (u > from) {
            return 76 + 0.35 * (u - from) - v + wave;
        }
        final double w = v / 76, q = Math.hypot((u - from) / 57, w);
        return (1 - q) * (57 + 19 * Math.min(1, w * w)) + wave;
    }

    public ChunkPos chunk() {
        return new ChunkPos(cx >> 4, cz >> 4);
    }

    public Rotation rotation() {
        return Rotation.values()[turn];
    }

    public BlockState orient(BlockState state) {
        return state.rotate(rotation());
    }

    public Direction orient(Direction direction) {
        return rotation().rotate(direction);
    }

    public BlockPos toWorld(int x, int y, int z) {
        final int dx = x - MIDDLE, dz = z - MIDDLE;
        return switch (turn) {
            case 0 -> new BlockPos(cx + dx, y, cz + dz);
            case 1 -> new BlockPos(cx - dz, y, cz + dx);
            case 2 -> new BlockPos(cx - dx, y, cz - dz);
            default -> new BlockPos(cx + dz, y, cz - dx);
        };
    }

    public BlockPos toWorld(BlockPos local) {
        return toWorld(local.getX(), local.getY(), local.getZ());
    }

    /** Exact point: local (x, z) counted from the middle of block (0, 0). */
    public Vec3 point(double x, double y, double z) {
        final double dx = x - MIDDLE, dz = z - MIDDLE;
        return switch (turn) {
            case 0 -> new Vec3(cx + dx + 0.5, y, cz + dz + 0.5);
            case 1 -> new Vec3(cx - dz + 0.5, y, cz + dx + 0.5);
            case 2 -> new Vec3(cx - dx + 0.5, y, cz - dz + 0.5);
            default -> new Vec3(cx + dz + 0.5, y, cz - dx + 0.5);
        };
    }

    /** Opposite of {@link #point}. */
    public Vec3 local(Vec3 at) {
        final double dx = at.x - cx - 0.5, dz = at.z - cz - 0.5;
        return switch (turn) {
            case 0 -> new Vec3(MIDDLE + dx, at.y, MIDDLE + dz);
            case 1 -> new Vec3(MIDDLE + dz, at.y, MIDDLE - dx);
            case 2 -> new Vec3(MIDDLE - dx, at.y, MIDDLE - dz);
            default -> new Vec3(MIDDLE - dz, at.y, MIDDLE + dx);
        };
    }

    public int localX(int x, int z) {
        final int dx = x - cx, dz = z - cz;
        return MIDDLE + switch (turn) {
            case 0 -> dx;
            case 1 -> dz;
            case 2 -> -dx;
            default -> -dz;
        };
    }

    public int localZ(int x, int z) {
        final int dx = x - cx, dz = z - cz;
        return MIDDLE + switch (turn) {
            case 0 -> dz;
            case 1 -> -dx;
            case 2 -> -dz;
            default -> dx;
        };
    }

    public BlockPos toLocal(BlockPos pos) {
        return new BlockPos(localX(pos.getX(), pos.getZ()), pos.getY(), localZ(pos.getX(), pos.getZ()));
    }
}
