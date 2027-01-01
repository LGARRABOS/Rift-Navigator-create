package team.useless.therift.navigation.wreck;

import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.rift.Cinematic;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shipwreck seen from outside, every time: the ship falls from the rift and crashes on the landing area. The whole
 * crew.
 */
final class WreckScene {
    /** Shot held on the wreck in the dust. */
    private static final int AFTERMATH = 36;

    private WreckScene() {
    }

    /**
     * @param others place taken by the other wrecks, which must not hide the fall
     * @param open  ticks before the vortex opens
     * @param falls height above the ground at each tick of the fall, contact included
     * @param hold  wait in the rift once the vortex is open
     */
    static void play(ServerLevel rift, List<ServerPlayer> crew, AABB box, List<AABB> others, double drop, int open, int hold, List<Double> falls) {
        final Vec3 rest = box.getCenter();
        final int impact = hold + falls.size(), length = impact + AFTERMATH;
        final Vec3 from = viewpoint(rift, box, others);
        final Vec3 toward = rest.subtract(from).multiply(1, 0, 1).normalize();
        // the camera stays near the ground, moves forward a little, and steps back at the impact
        final Vec3 near = from.add(toward.scale(4)), back = from.add(toward.scale(2)).add(0, 1.2, 0);
        final List<ScenePayload.Key> keys = new ArrayList<>();
        keys.add(new ScenePayload.Key(0, from, rest.add(0, drop, 0), 0));
        keys.add(new ScenePayload.Key(hold, from.lerp(near, hold / (double) impact), rest.add(0, drop, 0), 0));
        for (int t = 15; t < falls.size() - 8; t += 15) {
            keys.add(new ScenePayload.Key(hold + t, from.lerp(near, (hold + t) / (double) impact), rest.add(0, falls.get(t), 0), 0));
        }
        keys.add(new ScenePayload.Key(impact, near, rest, 0));
        // the impact, a few ticks only
        keys.add(new ScenePayload.Key(impact + 1, near, rest, 0.22f));
        keys.add(new ScenePayload.Key(impact + 7, near.lerp(back, 0.2), rest, 0));
        keys.add(new ScenePayload.Key(length, back, rest, 0));
        Cinematic.play(crew, Cinematic.Id.WRECK, new ScenePayload(keys, length, ScenePayload.Entry.VORTEX, rift.getGameTime() + open, true), open + 20);
    }

    /**
     * The wreck hides the middle, the top or a corner of the place where the ship crashes, or the camera would touch
     * it.
     */
    private static boolean hides(AABB other, Vec3 eye, AABB box) {
        final AABB near = other.inflate(1);
        if (other.inflate(5).contains(eye)) {
            return true;
        }
        final Vec3 c = box.getCenter();
        return List.of(c, new Vec3(c.x, box.maxY, c.z), new Vec3(box.minX, c.y, box.minZ), new Vec3(box.minX, c.y, box.maxZ),
                new Vec3(box.maxX, c.y, box.minZ), new Vec3(box.maxX, c.y, box.maxZ)).stream()
                // two wrecks may touch: we do not look at the last blocks before the ship
                .anyMatch(to -> near.clip(eye, to.lerp(eye, 0.1)).isPresent());
    }

    /** Near the ground, at a distance that lets the whole ship be seen, without terrain or another wreck in front. */
    private static Vec3 viewpoint(ServerLevel rift, AABB box, List<AABB> others) {
        final Vec3 c = box.getCenter();
        final double half = Math.hypot(box.getXsize(), box.getZsize()) / 2;
        final double far = half + Math.max(12, Math.max(half, box.getYsize()) * 0.9);
        for (double scale : new double[]{1, 0.8, 1.25}) {
            for (int i = 0; i < 16; i++) {
                // three-quarter view first
                final double a = Math.PI / 4 + i * Math.PI / 8;
                final double x = c.x + Math.cos(a) * far * scale, z = c.z + Math.sin(a) * far * scale;
                final BlockPos column = BlockPos.containing(x, 0, z);
                if (!rift.isLoaded(column)) {
                    continue;
                }
                final Vec3 at = new Vec3(x, rift.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()) + 2.5, z);
                if (Math.abs(at.y - box.minY) < 14 && others.stream().noneMatch(o -> hides(o, at, box)) && Cinematic.open(rift, at, new Vec3(c.x, box.maxY + 1, c.z))
                        && Cinematic.open(rift, at, at.lerp(new Vec3(c.x, at.y, c.z), 5 / (far * scale)))) {
                    return at;
                }
            }
        }
        // nothing clear: from above
        return new Vec3(c.x - far * 0.7, box.maxY + 12, c.z - far * 0.7);
    }
}
