package team.useless.therift.dimension.reef;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.DungeonContent;
import team.useless.therift.dimension.entity.RiftMoray;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hostile creatures of the dungeon. Since 1 January 2027 (the team: "remove the spawning of the hostile creatures and replace it with spawners"), they
 * come out of spawners one can break, and of the trap rooms ({@link ReefTraps}). Only the jars and the morays, ambushes built into the walls, are
 * placed once when a player approaches. Drawn from the site's seed.
 */
public final class ReefFoes {
    static final ResourceLocation CRAB = TheRift.id("moss_crab"), JAR = TheRift.id("spitting_jar"), MORAY = TheRift.id("rift_moray"),
            SPEAR = TheRift.id("spear_fish"), URCHIN = TheRift.id("rolling_urchin");
    private static final String HOME = "therift_reef_home";
    private static final int NEAR = 28, AWAY = 48;

    private ReefFoes() {
    }

    // --- Places, on the plan ---

    private enum Zone { VILLAGE, GARDENS, CANALS, WHEELS, DROWNED, LEDGES, LAKE }

    /** Spawners and jars of each zone, distance between two of them. In the wings, {@link ReefDungeon} places the spawners itself. */
    private static final int[][] SHARE = {{20, 8, 14}, {2, 3, 15}, {0, 2, 12}, {0, 2, 12}, {0, 0, 10}, {1, 4, 18}, {3, 4, 14}};
    /**
     * The ruined town has no spawner (the team, 1 January 2027): its creatures come back one by one, each to its own place, so many ticks after their death,
     * never this close to a player.
     */
    private static final int BACK = 900, FACE = 14, POST = 44;
    /** Morays hidden in the walls of each wing; spawners of spear fish at the bottom of the great lake. */
    private static final int MORAYS = 3, DROWNED_MORAYS = 5, LAKE_SPEARS = 2;

    /** Creature spawner: it stops for good when it is broken. */
    static void cage(ReefPlan plan, BlockPos p, ResourceLocation type) {
        plan.set(p.getX(), p.getY(), p.getZ(), DungeonContent.CREATURE_GENERATOR.get().defaultBlockState());
        plan.generators.put(p, type);
    }

    static void place(ReefPlan plan, ReefWall fence, long seed) {
        final Map<Zone, List<BlockPos>> floors = new HashMap<>();
        final Set<BlockPos> reached = walk(plan);
        final Set<BlockPos> keep = new HashSet<>(plan.dynamic);
        keep.addAll(plan.chests.keySet());
        for (BlockPos p : reached) {
            final Zone zone = zone(plan, fence, p);
            if (zone != null && flat(reached, plan, p) && clear(plan, p)) {
                floors.computeIfAbsent(zone, k -> new ArrayList<>()).add(p);
            }
        }
        final Random random = new Random(seed ^ 0xF0E5L);
        final List<BlockPos> used = new ArrayList<>(plan.mobs.keySet());
        for (Zone zone : Zone.values()) {
            final int[] share = SHARE[zone.ordinal()];
            final List<BlockPos> free = floors.getOrDefault(zone, new ArrayList<>());
            Collections.sort(free);
            Collections.shuffle(free, random);
            int cages = share[0], jars = share[1], spears = zone == Zone.LAKE ? LAKE_SPEARS : 0;
            for (BlockPos p : free) {
                if (cages + jars == 0) {
                    break;
                }
                if (!apart(used, p, share[2]) || !apart(keep, p, 4)) {
                    continue;
                }
                if (jars > 0 && random.nextInt(cages + jars) < jars) {
                    used.add(p);
                    jars--;
                    plan.mobs.put(p, JAR);
                } else if (cages > 0) {
                    used.add(p);
                    cages--;
                    if (zone == Zone.VILLAGE) {
                        plan.posts.put(p, cages % 2 == 0 ? CRAB : URCHIN);
                        continue;
                    }
                    cage(plan, p, spears-- > 0 ? SPEAR : cages % 2 == 0 ? CRAB : URCHIN);
                }
            }
            if (zone == Zone.CANALS || zone == Zone.WHEELS || zone == Zone.DROWNED) {
                morays(plan, zone, random, zone == Zone.DROWNED ? DROWNED_MORAYS : MORAYS, used);
            }
        }
    }

    @javax.annotation.Nullable
    private static Zone zone(ReefPlan plan, ReefWall fence, BlockPos p) {
        final double r = Math.hypot(p.getX(), p.getZ());
        if (Math.hypot(p.getX() - ReefDungeon.AX, p.getZ() - ReefDungeon.AZ) < ReefDungeon.AR + 8 && p.getY() < ReefDungeon.SURFACE) {
            return null;
        }
        final int wing = plan.wingOf(p);
        if (wing > 0) {
            return wing == 1 ? Zone.CANALS : wing == 2 ? Zone.WHEELS : Zone.DROWNED;
        }
        if (r < ReefDungeon.R) {
            // neither the temple in the middle nor the passages: the lake bottom and the ledges
            return p.getY() == ReefDungeon.FLOOR + 1 && r > ReefDungeon.HALL + 6 ? Zone.LAKE
                    : p.getY() > ReefDungeon.FLOOR + 9 && p.getY() < ReefDungeon.SURFACE - 8 && r > ReefDungeon.R - 8 ? Zone.LEDGES : null;
        }
        if (p.getY() < ReefDungeon.SURFACE - 4 || ReefDungeon.isLock(p)) {
            return null;
        }
        return ReefRelief.gardens(p.getX(), p.getZ()) <= 0 ? Zone.GARDENS : fence.at(p.getX(), p.getZ()) < -6 && r > ReefDungeon.R + 9 && p.getY() <= plan.ground(p.getX(), p.getZ()) + 1 ? Zone.VILLAGE : null;
    }

    /** Outside the lesson rooms, their door and the stairwell. */
    private static boolean clear(ReefPlan plan, BlockPos p) {
        for (ReefPlan.Lesson l : plan.lessons) {
            if (l != null && (new AABB(Vec3.atLowerCornerOf(l.min()), Vec3.atLowerCornerOf(l.max())).inflate(5, 3, 5).contains(Vec3.atCenterOf(p)) || l.back().distSqr(p) < 49)) {
                return false;
            }
        }
        return !ReefDungeon.isWheel(p) && (Math.abs(p.getX() - 54) > 8 || Math.abs(p.getZ()) > 8);
    }

    private static boolean apart(Collection<BlockPos> all, BlockPos p, int far) {
        for (BlockPos o : all) {
            if (o.distSqr(p) < far * far) {
                return false;
            }
        }
        return true;
    }

    /** Three blocks by three on one level, and room to stand. */
    private static boolean flat(Set<BlockPos> reached, ReefPlan plan, BlockPos p) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (!reached.contains(p.offset(x, 0, z)) || !open(plan, p.offset(x, 2, z)) || !firm(plan, p.offset(x, -1, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean wet(ReefPlan plan, BlockPos p) {
        final short c = plan.code(p);
        return c > ReefPlan.LAKE && !plan.state(c).getFluidState().isEmpty();
    }

    private static boolean open(ReefPlan plan, BlockPos p) {
        final short c = plan.code(p);
        return c == ReefPlan.AIR || c == ReefPlan.LAKE || c > ReefPlan.LAKE && (plan.dynamic.contains(p) || plan.state(c).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
    }

    private static boolean firm(ReefPlan plan, BlockPos p) {
        final short c = plan.code(p);
        return c > ReefPlan.LAKE && plan.state(c).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** All the cells one can stand in starting from the village, doors open; one swims in water. */
    private static Set<BlockPos> walk(ReefPlan plan) {
        final Set<BlockPos> seen = new HashSet<>();
        final ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        for (int i = 0; i < 360; i += 15) {
            final int x = (int) (Math.cos(Math.toRadians(i)) * (ReefDungeon.R + 5)), z = (int) (Math.sin(Math.toRadians(i)) * (ReefDungeon.R + 5));
            if (plan.ground(x, z) > 0) {
                todo.add(new BlockPos(x, plan.ground(x, z) + 1, z));
            }
        }
        while (!todo.isEmpty()) {
            final BlockPos p = todo.poll();
            if (!seen.add(p)) {
                continue;
            }
            for (Direction d : Direction.values()) {
                if (d.getAxis().isVertical()) {
                    if (wet(plan, p) && stands(plan, p.relative(d))) {
                        todo.add(p.relative(d));
                    }
                    continue;
                }
                for (int y = 1; y >= -3; y--) {
                    final BlockPos q = p.relative(d).above(y);
                    if (stands(plan, q) && (y < 1 || open(plan, p.above(2)))) {
                        if (!seen.contains(q)) {
                            todo.add(q);
                        }
                        break;
                    }
                }
            }
        }
        return seen;
    }

    /** Feet in a free cell or a low step, head free, support below. */
    private static boolean stands(ReefPlan plan, BlockPos p) {
        if (!open(plan, p.above())) {
            return false;
        }
        if (!open(plan, p)) {
            final short c = plan.code(p);
            return c > ReefPlan.LAKE && plan.state(c).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y) <= 0.5;
        }
        return wet(plan, p) || plan.code(p.below()) > ReefPlan.LAKE && !open(plan, p.below());
    }

    /** In the walls of the basins: three blocks of rock behind, two of water in front (see {@link RiftMoray#hole}). */
    private static void morays(ReefPlan plan, Zone zone, Random random, int count, List<BlockPos> used) {
        final var box = plan.wings[zone.ordinal() - 1];
        final List<BlockPos> holes = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(box.minX() + 1, box.minY(), box.minZ() + 1, box.maxX() - 1, Math.min(box.maxY(), box.minY() + 7), box.maxZ() - 1)) {
            if (!wet(plan, p) || plan.dynamic.contains(p) || !clear(plan, p)) {
                continue;
            }
            for (Direction out : Direction.Plane.HORIZONTAL) {
                if (wet(plan, p.relative(out)) && firm(plan, p.relative(out, -1)) && dense(plan, p.relative(out, -2)) && dense(plan, p.relative(out, -3))) {
                    holes.add(p.immutable());
                    break;
                }
            }
        }
        Collections.shuffle(holes, random);
        for (BlockPos p : holes) {
            if (count > 0 && apart(used, p, 6)) {
                used.add(p);
                plan.mobs.put(p, MORAY);
                count--;
            }
        }
    }

    private static boolean dense(ReefPlan plan, BlockPos p) {
        return plan.code(p) == ReefPlan.ROCK || firm(plan, p);
    }

    // --- In game ---

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        if (state.defeated || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        final List<Vec3> players = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.isAlive()) {
                players.add(site.local(player.position()));
            }
        }
        // places removed from the plan since: their occupants leave, even in a dungeon already built
        for (Vec3 p : players) {
            final Vec3 at = Vec3.atCenterOf(site.toWorld(BlockPos.containing(p)));
            level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(at, at).inflate(AWAY),
                    m -> m.getPersistentData().contains(HOME) && !plan.mobs.containsKey(home(m)) && !plan.posts.containsKey(home(m))).forEach(Entity::discard);
        }
        plan.mobs.forEach((at, type) -> {
            boolean close = false;
            for (Vec3 p : players) {
                final double d = Math.hypot(p.x - at.getX(), p.z - at.getZ());
                close |= d < NEAR && Math.abs(p.y - at.getY()) < 12;
            }
            final long key = at.asLong();
            // jars and morays are part of the walls: one each, and it never comes back
            if (!close || state.spawned.containsKey(key) || !ReefWorks.isWingOpen(state, plan.wingOf(at))) {
                return;
            }
            final BlockPos pos = site.toWorld(at);
            if (!level.isLoaded(pos) || !fits(level, pos, type)) {
                return;
            }
            state.spawned.put(key, level.getGameTime());
            ReefData.get(level).setDirty();
            final Entity made = ReefWorks.spawn(level, type, pos);
            if (made != null) {
                made.getPersistentData().putLong(HOME, key);
            }
        });
        plan.posts.forEach((at, type) -> post(level, site, state, players, at, type));
    }

    private static BlockPos home(Entity entity) {
        return BlockPos.of(entity.getPersistentData().getLong(HOME));
    }

    /** One creature per place; {@code spawned} keeps the last time it was seen alive. */
    private static void post(ServerLevel level, ReefSite site, ReefData.State state, List<Vec3> players, BlockPos at, ResourceLocation type) {
        double near = 999;
        for (Vec3 p : players) {
            near = Math.min(near, p.distanceTo(Vec3.atCenterOf(at)));
        }
        final BlockPos pos = site.toWorld(at);
        if (near > POST || !level.isLoaded(pos) || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(pos))) {
            return;
        }
        final long now = level.getGameTime(), key = at.asLong();
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(pos).inflate(POST), m -> m.isAlive() && m.getPersistentData().contains(HOME) && home(m).equals(at)).isEmpty()) {
            state.spawned.put(key, now);
            return;
        }
        if (near < FACE || now - state.spawned.getOrDefault(key, -99999L) < BACK || !fits(level, pos, type)) {
            return;
        }
        final Entity made = ReefWorks.spawn(level, type, pos);
        if (made != null) {
            made.getPersistentData().putLong(HOME, key);
            if (made instanceof net.minecraft.world.entity.Mob mob) {
                mob.restrictTo(pos, 20);
            }
            state.spawned.put(key, now);
            ReefData.get(level).setDirty();
            level.sendParticles(team.useless.therift.dimension.content.ParticleContent.RIFT_DROP.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 14, 0.4, 0.4, 0.4, 0.1);
        }
    }

    /** A spawner rests behind a closed wing; for a fish, as long as it is dry, for the others, as long as the lake covers it. */
    public static boolean rests(ServerLevel level, BlockPos pos) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        if (site == null) {
            return false;
        }
        final ReefPlan plan = ReefDungeon.ready(site);
        if (plan == null) {
            return true;
        }
        final BlockPos p = site.toLocal(pos);
        final ResourceLocation type = plan.generators.get(p);
        return type != null && (!ReefWorks.isWingOpen(ReefData.get(level).of(site), plan.wingOf(p)) || type.equals(SPEAR) == level.getFluidState(pos.above()).isEmpty());
    }

    /** Not in a wall built since, nor under the lake still full; the moray, only in water. */
    private static boolean fits(ServerLevel level, BlockPos pos, ResourceLocation type) {
        final BlockState at = level.getBlockState(pos);
        if (type.equals(MORAY)) {
            return RiftMoray.hole(level, pos) != null;
        }
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        final boolean lake = site != null && Math.hypot(site.localX(pos.getX(), pos.getZ()), site.localZ(pos.getX(), pos.getZ())) < ReefDungeon.R;
        return at.getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty() && !(lake && !at.getFluidState().isEmpty());
    }
}
