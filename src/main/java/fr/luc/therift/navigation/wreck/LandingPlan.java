package fr.luc.therift.navigation.wreck;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import fr.luc.therift.dimension.rift.RiftTravel;
import fr.luc.therift.navigation.warp.ShipStabilizer;
import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Atterrissage d'un vaisseau devie : place libre sur l'aire de l'ile de crash et pose finale de chaque sous-niveau du
 * groupe. Le vaisseau est pose a plat, au quart de tour le plus proche de son cap et aligne sur la grille ; sa hauteur est
 * calculee colonne par colonne (bloc le plus bas du vaisseau contre le sol).
 *
 * @param turn  rotation a appliquer au groupe pendant le saut
 * @param goals pose finale de chaque sous-niveau, le vaisseau en premier
 * @param box   volume occupe une fois pose
 */
public record LandingPlan(Quaterniond turn, Map<UUID, ShipwreckData.Goal> goals, AABB box) {
    /** Demi-cote de l'aire d'atterrissage (128 x 128, tools/make_island.js). */
    private static final int HALF_AREA = 64;
    private static final int MAX_HEIGHT = 110;
    private static final int STEP = 4;
    /** Vide garde entre deux epaves. */
    private static final double GAP = 3;
    /** Denivele accepte sous le vaisseau avant de chercher plus loin. */
    private static final int MAX_SLOPE = 5;

    /** Forme du groupe une fois a plat, autour de la position logique du vaisseau. */
    record Shape(Quaterniond turn, Map<UUID, ShipwreckData.Goal> poses, Long2DoubleOpenHashMap bottoms, double fracX, double fracZ,
                 AABB box) {
        boolean fits() {
            return box.getXsize() <= 2 * HALF_AREA && box.getZsize() <= 2 * HALF_AREA && box.getYsize() <= MAX_HEIGHT;
        }
    }

    static Shape shape(ServerSubLevel ship, List<ServerSubLevel> group) {
        final Vector3d origin = new Vector3d(ship.logicalPose().position());
        final Quaterniond now = new Quaterniond(ship.logicalPose().orientation());
        final Quaterniond turn = quarter(now).mul(new Quaterniond(now).invert());
        // Grille : un coin de bloc du vaisseau doit tomber sur des coordonnees entieres.
        final BlockPos center = ship.getPlot().getCenterBlock();
        final Vector3d corner = new Vector3d(center.getX(), center.getY(), center.getZ()).sub(ship.logicalPose().rotationPoint());
        quarter(now).transform(corner);
        final double fracX = frac(-corner.x);
        final double fracZ = frac(-corner.z);

        final Map<UUID, ShipwreckData.Goal> poses = new LinkedHashMap<>();
        final Long2DoubleOpenHashMap bottoms = new Long2DoubleOpenHashMap();
        bottoms.defaultReturnValue(Double.MAX_VALUE);
        final double[] b = {1e9, 1e9, 1e9, -1e9, -1e9, -1e9};
        for (ServerSubLevel member : group) {
            final Vector3d pos = turn.transform(new Vector3d(member.logicalPose().position()).sub(origin));
            Quaterniond rot = new Quaterniond(turn).mul(member.logicalPose().orientation()).normalize();
            final Quaterniond snapped = quarter(rot);
            // Vaisseau amarre : redresse lui aussi. Un morceau qui pend au bout d'une corde garde son angle.
            if (Math.abs(snapped.dot(rot)) > Math.cos(Math.toRadians(5) / 2)) {
                rot = snapped;
            }
            poses.put(member.getUniqueId(), new ShipwreckData.Goal(pos, rot));
            scan(member, pos, rot, fracX, fracZ, bottoms, b);
        }
        return new Shape(turn, poses, bottoms, fracX, fracZ,
                b[0] > b[3] ? new AABB(0, 0, 0, 0, 0, 0) : new AABB(b[0], b[1], b[2], b[3], b[4], b[5]));
    }

    private static void scan(ServerSubLevel member, Vector3d pos, Quaterniond rot, double fracX, double fracZ,
                             Long2DoubleOpenHashMap bottoms, double[] b) {
        final ServerLevel level = member.getLevel();
        final Vector3d pivot = new Vector3d(member.logicalPose().rotationPoint());
        final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        final Vector3d p = new Vector3d();
        for (PlotChunkHolder holder : member.getPlot().getLoadedChunks()) {
            final LevelChunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }
            final LevelChunkSection[] sections = chunk.getSections();
            for (int s = 0; s < sections.length; s++) {
                if (sections[s].hasOnlyAir()) {
                    continue;
                }
                final int y0 = chunk.getSectionYFromSectionIndex(s) << 4;
                for (int i = 0; i < 4096; i++) {
                    final BlockState state = sections[s].getBlockState(i & 15, i >> 8, (i >> 4) & 15);
                    if (state.isAir()) {
                        continue;
                    }
                    at.set(chunk.getPos().getMinBlockX() + (i & 15), y0 + (i >> 8), chunk.getPos().getMinBlockZ() + ((i >> 4) & 15));
                    final VoxelShape collision = state.getCollisionShape(level, at);
                    if (collision.isEmpty()) {
                        continue;
                    }
                    final AABB c = collision.bounds();
                    double x0 = 1e9, z0 = 1e9, x1 = -1e9, z1 = -1e9, low = 1e9, high = -1e9;
                    for (int k = 0; k < 8; k++) {
                        p.set(at.getX() + ((k & 1) == 0 ? c.minX : c.maxX), at.getY() + ((k & 2) == 0 ? c.minY : c.maxY),
                                at.getZ() + ((k & 4) == 0 ? c.minZ : c.maxZ)).sub(pivot);
                        rot.transform(p).add(pos);
                        x0 = Math.min(x0, p.x);
                        x1 = Math.max(x1, p.x);
                        z0 = Math.min(z0, p.z);
                        z1 = Math.max(z1, p.z);
                        low = Math.min(low, p.y);
                        high = Math.max(high, p.y);
                    }
                    b[0] = Math.min(b[0], x0);
                    b[1] = Math.min(b[1], low);
                    b[2] = Math.min(b[2], z0);
                    b[3] = Math.max(b[3], x1);
                    b[4] = Math.max(b[4], high);
                    b[5] = Math.max(b[5], z1);
                    for (int x = floor(x0 + fracX + 1e-3); x <= floor(x1 + fracX - 1e-3); x++) {
                        for (int z = floor(z0 + fracZ + 1e-3); z <= floor(z1 + fracZ - 1e-3); z++) {
                            final long key = key(x, z);
                            if (low < bottoms.get(key)) {
                                bottoms.put(key, low);
                            }
                        }
                    }
                }
            }
        }
    }

    /** Y a-t-il une place, d'apres les seules epaves et vaisseaux deja la (sans charger le terrain) ? */
    static boolean hasRoom(ServerLevel rift, Shape shape, ShipwreckData data) {
        return !spots(rift, shape, data).isEmpty();
    }

    /** Pose sur la premiere place libre assez plate, sinon la plus plate ; charge les tronçons. Null sans place. */
    @Nullable
    static LandingPlan find(ServerLevel rift, Shape shape, ShipwreckData data) {
        LandingPlan best = null;
        int bestSlope = Integer.MAX_VALUE;
        for (int[] spot : spots(rift, shape, data)) {
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            double y = -1e9;
            for (Long2DoubleMap.Entry column : shape.bottoms.long2DoubleEntrySet()) {
                final int x = spot[0] + (int) (column.getLongKey() >> 32);
                final int z = spot[1] + (int) column.getLongKey();
                final int ground = rift.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
                low = Math.min(low, ground);
                high = Math.max(high, ground);
                y = Math.max(y, ground - column.getDoubleValue());
            }
            if (high - low < bestSlope) {
                bestSlope = high - low;
                best = at(shape, spot[0] + shape.fracX, y, spot[1] + shape.fracZ);
            }
            if (bestSlope <= MAX_SLOPE) {
                break;
            }
        }
        return best;
    }

    private static LandingPlan at(Shape shape, double x, double y, double z) {
        final Map<UUID, ShipwreckData.Goal> goals = new LinkedHashMap<>();
        shape.poses.forEach((id, pose) ->
                goals.put(id, new ShipwreckData.Goal(new Vector3d(pose.pos()).add(x, y, z), new Quaterniond(pose.rot()))));
        return new LandingPlan(new Quaterniond(shape.turn), goals, shape.box.move(x, y, z));
    }

    /** Places libres, de la plus proche du centre de l'aire a la plus lointaine. */
    private static List<int[]> spots(ServerLevel rift, Shape shape, ShipwreckData data) {
        final List<int[]> spots = new ArrayList<>();
        if (!shape.fits() || shape.bottoms.isEmpty()) {
            return spots;
        }
        final List<AABB> taken = new ArrayList<>(data.wrecks.values());
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(rift);
        if (container != null) {
            for (ServerSubLevel other : container.getAllSubLevels()) {
                if (!other.isRemoved() && !shape.poses.containsKey(other.getUniqueId())) {
                    final BoundingBox3dc o = other.boundingBox();
                    taken.add(new AABB(o.minX(), o.minY(), o.minZ(), o.maxX(), o.maxY(), o.maxZ()));
                }
            }
        }
        final BlockPos area = RiftTravel.landingCenter(rift);
        // Milieu du vaisseau au milieu de l'aire : la position logique est decalee d'autant.
        final int midX = area.getX() - (int) Math.round((shape.box.minX + shape.box.maxX) / 2);
        final int midZ = area.getZ() - (int) Math.round((shape.box.minZ + shape.box.maxZ) / 2);
        final int reachX = (int) ((2 * HALF_AREA - shape.box.getXsize()) / 2);
        final int reachZ = (int) ((2 * HALF_AREA - shape.box.getZsize()) / 2);
        for (int dx = -(reachX / STEP) * STEP; dx <= reachX; dx += STEP) {
            for (int dz = -(reachZ / STEP) * STEP; dz <= reachZ; dz += STEP) {
                final AABB box = shape.box.move(midX + dx, 0, midZ + dz).inflate(GAP);
                if (taken.stream().noneMatch(t -> t.maxX > box.minX && t.minX < box.maxX && t.maxZ > box.minZ && t.minZ < box.maxZ)) {
                    spots.add(new int[]{midX + dx, midZ + dz, dx * dx + dz * dz});
                }
            }
        }
        spots.sort(Comparator.comparingInt(s -> s[2]));
        return spots;
    }

    /** Orientation a plat, au quart de tour le plus proche du cap. */
    private static Quaterniond quarter(Quaterniond orientation) {
        final Vector3d forward = ShipStabilizer.levelTarget(orientation).transform(new Vector3d(1, 0, 0));
        return new Quaterniond().rotationY(Math.round(Math.atan2(-forward.z, forward.x) / (Math.PI / 2)) * Math.PI / 2);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static int floor(double v) {
        return (int) Math.floor(v);
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }
}
