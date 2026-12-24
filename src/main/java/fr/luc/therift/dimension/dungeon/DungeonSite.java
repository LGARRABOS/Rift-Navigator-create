package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.dimension.world.GiantIslands;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Place d'un donjon (etape 6f) : un par ile geante de foret petrifiee, au centre de l'ile, dans une des huit
 * orientations (quatre quarts de tour, en miroir ou non) tiree de la graine du monde. Le plan ({@link ForestDungeon})
 * est dessine en coordonnees locales ; {@code (CENTER, 0, CENTER)} tombe au centre de l'ile, a la hauteur {@link #BASE}.
 */
public record DungeonSite(int cx, int cz, int orientation, long seed) {
    /** Milieu du plan, en coordonnees locales. */
    public static final int CENTER = 100;
    /** Hauteur du monde du y local 0. */
    public static final int BASE = 27;
    /** Aucun bloc du donjon ni roche ajoutee au-dela de cette distance du centre (par axe). */
    public static final int REACH = 119;
    /** Milieu de la butte qui porte l'arbre (coordonnees locales) et hauteur du sol a cet endroit (monde). */
    private static final int HILL = 36;
    private static final double HILL_TOP = BASE + ForestDungeon.SURFACE + 0.5;

    /** Volumes creuses, vus de dessus, et leur sol le plus bas (coordonnees locales) : la roche descend en dessous. */
    private static final int[][] PARTS = {
            {-3, -3, 95, 95, ForestDungeon.H1 - 5}, {98, 2, 186, 56, ForestDungeon.H1 - 6}, {2, 98, 56, 186, ForestDungeon.H1 - 6},
            {84, 84, 132, 132, ForestDungeon.H2 - 3}, {138, 68, 189, 120, ForestDungeon.H2 - 4}, {68, 138, 120, 189, ForestDungeon.H2 - 4},
            {124, 124, 152, 152, -3}, {121, 121, 200, 216, -3}};

    @Nullable
    public static DungeonSite of(@Nullable GiantIslands.Island island) {
        if (island == null || island.kind() != GiantIslands.Kind.FOREST) {
            return null;
        }
        final long h = island.seed() * 0x9E3779B97F4A7C15L ^ 0x6F0_12E5L;
        return new DungeonSite((island.x() >> 4) * 16 + 8, (island.z() >> 4) * 16 + 8, (int) ((h >>> 33) & 7), h);
    }

    /** Donjon dont la butte ou la roche peut atteindre (x, z), meme hors de l'emprise des blocs, ou null. */
    @Nullable
    public static DungeonSite around(int x, int z) {
        final DungeonSite site = of(GiantIslands.nearest(x, z));
        return site != null && Math.abs(x - site.cx) <= 2 * REACH && Math.abs(z - site.cz) <= 2 * REACH ? site : null;
    }

    /** Donjon dont l'emprise contient (x, z), ou null. */
    @Nullable
    public static DungeonSite at(int x, int z) {
        final DungeonSite site = of(GiantIslands.nearest(x, z));
        return site != null && Math.abs(x - site.cx) <= REACH && Math.abs(z - site.cz) <= REACH ? site : null;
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

    /** Distance au milieu de la butte de l'arbre. */
    public double hillDistance(int x, int z) {
        return Math.hypot(localX(x, z) - HILL, localZ(x, z) - HILL);
    }

    /** Surface de l'ile, relevee en butte plate sous l'arbre ({@code natural} : hauteur sans donjon). */
    public double surface(int x, int z, double natural) {
        double t = Mth.clamp((125 - hillDistance(x, z)) / 80.0, 0.0, 1.0);
        t = t * t * (3 - 2 * t);
        return Mth.lerp(t, natural, HILL_TOP);
    }

    /** Fond de la roche a garder sous le donjon (monde), infini hors de son voisinage. */
    public double rockBottom(int x, int z) {
        final int lx = localX(x, z), lz = localZ(x, z);
        double best = Double.POSITIVE_INFINITY;
        for (int[] p : PARTS) {
            final double dx = Math.max(0, Math.max(p[0] - lx, lx - p[2])), dz = Math.max(0, Math.max(p[1] - lz, lz - p[3]));
            best = Math.min(best, p[4] + 1.3 * Math.max(0, Math.sqrt(dx * dx + dz * dz) - 5));
        }
        return BASE + best - 5;
    }
}
