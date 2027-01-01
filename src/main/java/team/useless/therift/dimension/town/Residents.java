package team.useless.therift.dimension.town;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.RiftPulse;
import team.useless.therift.dimension.invasion.Invasion;
import team.useless.therift.dimension.village.Quarter;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.world.RiftWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Who does what, and where. A resident's day is computed: so it goes on when nobody is watching. Their body ({@link Resident}) exists only near a
 * player, and appears where they should be.
 */
final class Residents {
    private static final double SEEN = 96, FORGOTTEN = 128;
    private static final int BUDGET = 700, ROTATE = 900;

    /** @param bed one lies down there; {@code spot} is then the cell from which one gets in */
    record Order(Activity activity, TownPlan.Spot spot, @Nullable BlockPos bed) {
    }

    private static final Map<String, Resident> LIVE = new HashMap<>();
    private static final Set<String> ARRIVING = new HashSet<>();
    /** Quiet places of the refuge, in the airship. */
    private static List<TownPlan.Spot> refuge = List.of();
    private static final ArrayDeque<Resident> SEEKERS = new ArrayDeque<>();

    private Residents() {
    }

    static void clear() {
        LIVE.clear();
        ARRIVING.clear();
        SEEKERS.clear();
        refuge = List.of();
    }

    static void dismiss() {
        LIVE.values().forEach(Resident::discard);
        LIVE.clear();
        ARRIVING.clear();
        SEEKERS.clear();
    }

    static void arriving(String id) {
        ARRIVING.add(id);
    }

    /** One path search at a time, for the whole town. */
    static void seek(Resident resident) {
        if (!SEEKERS.contains(resident)) {
            SEEKERS.add(resident);
        }
    }

    static List<Resident> live() {
        return List.copyOf(LIVE.values());
    }

    // ------------------------------------------------------------------ the day

    static Activity activity(ServerLevel level, TownData data, TownData.Folk folk) {
        if (folk.healed > data.seconds) {
            return Activity.REST;
        }
        final Quarter target = Invasion.target();
        if (target != null) {
            return !Invasion.hunting() && target.id().equals(post(data, folk)) ? Activity.DEFEND : Activity.SHELTER;
        }
        // each has their own pace: not everyone gets up at the same second
        final int late = Math.floorMod(folk.id.hashCode(), 400);
        final Activity now = Activity.at(Math.floorMod(RiftPulse.time(level) - late, RiftPulse.PERIOD));
        if (now == Activity.WORK && folk.job == Job.NONE && !folk.id.equals(Roster.CAPTAIN) || now == Activity.WORK && folk.job == Job.BUILD && data.yard == null) {
            return Activity.FREE;
        }
        return now;
    }

    /** Quarter this resident defends. */
    @Nullable
    static String post(TownData data, TownData.Folk folk) {
        return folk.job.quarter != null ? folk.job.quarter : folk.job == Job.BUILD && data.yard != null ? data.yard.quarter : null;
    }

    static Order order(ServerLevel level, TownData data, TownData.Folk folk) {
        final Activity activity = activity(level, data, folk);
        final int index = data.folks.indexOf(folk);
        final long turn = RiftPulse.time(level) / ROTATE;
        TownPlan.Spot spot = null;
        BlockPos bed = null;
        final TownPlan.Hall hall = TownPlan.hall(data.site(TownPlan.AIRSHIP).shown);
        switch (activity) {
            case WORK -> {
                final String quarter = post(data, folk);
                if (folk.id.equals(Roster.CAPTAIN)) {
                    spot = hall == null ? captain(level) : hall.captain();
                } else if (folk.job == Job.COURIER) {
                    spot = Courier.spot(level, data, folk);
                } else if (quarter != null && Invasion.isFree(level, quarter)) {
                    final boolean builds = folk.job == Job.BUILD;
                    final TownPlan.Level site = TownPlan.level(quarter, builds ? data.yard.level : data.level(quarter));
                    final int rank = (int) data.folks.subList(0, index).stream().filter(f -> f.job == folk.job).count();
                    spot = site == null ? null : pick(builds ? site.build() : site.posts(), builds || folk.job != Job.INN ? rank + turn : rank);
                }
            }
            case EAT -> {
                final TownPlan.Level inn = TownPlan.level("inn", data.level("inn"));
                if (inn != null && Invasion.isFree(level, "inn")) {
                    spot = folk.job == Job.INN ? pick(inn.posts(), index) : pick(inn.eat(), index);
                } else {
                    // no inn yet: everyone eats near their work
                    spot = near(level, data, folk, index);
                    spot = spot == null ? pick(refuge, index) : spot;
                    spot = spot == null ? null : new TownPlan.Spot(spot.pos(), spot.facing(), "eat");
                }
            }
            case SLEEP, REST -> {
                final TownPlan.Bed own = Town.bed(data, folk);
                if (own != null) {
                    spot = new TownPlan.Spot(own.side(), Direction.SOUTH, "idle");
                    bed = own.pos();
                }
            }
            case FREE -> {
                final List<String> lived = TownPlan.ids().stream().filter(id -> data.level(id) > 0 && Invasion.isFree(level, id)).toList();
                final Roster.Person person = Roster.get(folk.id);
                final boolean waits = Roster.chief(folk.id) && (index == 0 || person != null && person.gift().quarter != null && data.level(person.gift().quarter) == 0);
                if (hall != null && index <= hall.council().size() && waits) {
                    // Varga, and the chiefs whose quarter is not open yet, around the table
                    spot = index == 0 ? hall.captain() : hall.council().get(index - 1);
                } else if (!lived.isEmpty()) {
                    final int mix = Math.floorMod(folk.id.hashCode() * 31 + (int) (turn / 2) * 17, 1 << 20);
                    // the inn attracts
                    final String where = lived.contains("inn") && mix % 2 == 0 ? "inn" : lived.get(mix / 2 % lived.size());
                    spot = pick(TownPlan.level(where, data.level(where)).stroll(), mix / 7);
                }
            }
            case DEFEND -> {
                final Quarter quarter = Invasion.target();
                spot = quarter == null ? null : new TownPlan.Spot(around(level, quarter.heart(), index), Direction.SOUTH, "guard");
            }
            default -> {
            }
        }
        if (spot == null) {
            spot = pick(refuge, index);
            if (spot != null && activity == Activity.SHELTER) {
                spot = new TownPlan.Spot(spot.pos(), spot.facing(), "cower");
            } else if (spot != null && (activity == Activity.SLEEP || activity == Activity.REST)) {
                spot = new TownPlan.Spot(spot.pos(), spot.facing(), "sleep");
            }
        }
        return spot == null ? null : new Order(activity, spot, bed);
    }

    /** A corner of their quarter, or of its construction. */
    @Nullable
    private static TownPlan.Spot near(ServerLevel level, TownData data, TownData.Folk folk, int index) {
        final String quarter = post(data, folk);
        if (quarter == null || !Invasion.isFree(level, quarter)) {
            return null;
        }
        final TownPlan.Level lived = TownPlan.level(quarter, data.level(quarter)), built = data.yard == null ? null : TownPlan.level(quarter, data.yard.level);
        return lived != null ? pick(lived.stroll(), index) : built == null ? null : pick(built.build(), index);
    }

    @Nullable
    static Resident body(String id) {
        final Resident body = LIVE.get(id);
        return body == null || body.isRemoved() ? null : body;
    }

    /** Where they are, or where they would be if someone were near enough to see them. */
    static BlockPos where(ServerLevel level, TownData data, TownData.Folk folk) {
        final Resident body = LIVE.get(folk.id);
        if (body != null && !body.isRemoved()) {
            return body.blockPosition();
        }
        final Order order = order(level, data, folk);
        return order == null ? RiftWorld.VILLAGE : order.spot.pos();
    }

    @Nullable
    static TownPlan.Spot captain(ServerLevel level) {
        final BlockPos desk = TownDesk.place(level);
        if (desk == null) {
            return pick(refuge, 0);
        }
        final Direction front = level.getBlockState(desk).hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
                ? level.getBlockState(desk).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) : Direction.SOUTH;
        for (Direction side : new Direction[]{front.getClockWise(), front.getCounterClockWise(), front}) {
            if (Route.standable(level, desk.relative(side))) {
                return new TownPlan.Spot(desk.relative(side), side.getOpposite(), "talk");
            }
        }
        return pick(refuge, 0);
    }

    @Nullable
    static TownPlan.Spot pick(List<TownPlan.Spot> spots, long index) {
        return spots.isEmpty() ? null : spots.get((int) Math.floorMod(index, (long) spots.size()));
    }

    /** A circle around the attacked core. */
    private static BlockPos around(ServerLevel level, BlockPos heart, int index) {
        final double angle = index * 2.4;
        final BlockPos wanted = heart.offset((int) Math.round(Math.cos(angle) * 4), 0, (int) Math.round(Math.sin(angle) * 4));
        return BlockPos.findClosestMatch(wanted, 3, 2, p -> Route.standable(level, p)).map(BlockPos::immutable).orElse(heart);
    }

    // ------------------------------------------------------------------ the bodies

    static void tick(ServerLevel level, TownData data) {
        for (int left = BUDGET; left > 0 && !SEEKERS.isEmpty(); ) {
            final Resident first = SEEKERS.peek();
            if (first.isRemoved() || first.route == null || first.route.done()) {
                SEEKERS.poll();
                continue;
            }
            left -= Math.max(1, first.route.advance(level, left));
        }
        if (level.getGameTime() % 10 != 0) {
            return;
        }
        shelter(level);
        LIVE.values().removeIf(resident -> {
            if (resident.isRemoved() || resident.level() != level) {
                return true;
            }
            if (data.folk(resident.folk()) == null || !seen(level, resident.position(), FORGOTTEN)) {
                resident.discard();
                return true;
            }
            return false;
        });
        for (TownData.Folk folk : data.folks) {
            final Order order = order(level, data, folk);
            if (order == null) {
                continue;
            }
            Resident body = LIVE.get(folk.id);
            if (body == null) {
                BlockPos at = order.spot.pos();
                final boolean arrives = ARRIVING.contains(folk.id);
                if (arrives) {
                    final BlockPos road = road(level, at);
                    at = road == null ? at : road;
                }
                if (!seen(level, Vec3.atCenterOf(at), SEEN) || !RiftWorld.settled(level, at.getX() >> 4, at.getZ() >> 4)) {
                    continue;
                }
                ARRIVING.remove(folk.id);
                body = TownContent.RESIDENT.get().create(level);
                if (body == null) {
                    return;
                }
                body.become(folk.id);
                final BlockPos free = Route.standable(level, at) ? at : BlockPos.findClosestMatch(at, 4, 3, p -> Route.standable(level, p)).map(BlockPos::immutable).orElse(at);
                body.moveTo(free.getX() + 0.5, Route.feet(level, free), free.getZ() + 0.5, order.spot.facing().toYRot(), 0);
                LIVE.put(folk.id, body);
                level.addFreshEntity(body);
            }
            body.obey(order, folk.job, order.activity == Activity.WORK && (folk.job == Job.BUILD || folk.job == Job.WAREHOUSE) || Courier.loaded(folk) && order.activity != Activity.SHELTER && order.activity != Activity.SLEEP);
        }
    }

    private static boolean seen(ServerLevel level, Vec3 at, double range) {
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(at) < range * range) {
                return true;
            }
        }
        return false;
    }

    /**
     * They come back by the road from the landing area: a path cell about forty blocks away, from which one comes on
     * foot.
     */
    @Nullable
    private static BlockPos road(ServerLevel level, BlockPos goal) {
        final BlockPos home = refuge.isEmpty() ? goal : refuge.getFirst().pos();
        for (int out = 64; out >= 24; out -= 8) {
            final BlockPos wanted = home.offset(-out, 0, 0);
            if (RiftWorld.settled(level, wanted.getX() >> 4, wanted.getZ() >> 4)) {
                final BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wanted);
                if (Math.abs(top.getY() - home.getY()) < 16 && Route.standable(level, top)) {
                    return top;
                }
            }
        }
        return null;
    }

    /** Places of the refuge, searched for on foot from the waking point. */
    private static void shelter(ServerLevel level) {
        if (!refuge.isEmpty() && level.getGameTime() % 1200 != 0) {
            return;
        }
        final BlockPos center = RiftWorldData.get(level).marker(TheRift.MOD_ID + ":village_spawn").orElse(null);
        if (center == null || !RiftWorld.settled(level, center.getX() >> 4, center.getZ() >> 4)) {
            return;
        }
        final BlockPos start = BlockPos.findClosestMatch(center, 3, 2, p -> Route.standable(level, p)).map(BlockPos::immutable).orElse(null);
        if (start == null) {
            return;
        }
        final Map<BlockPos, Integer> steps = new java.util.LinkedHashMap<>();
        steps.put(start, 0);
        final ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(start));
        while (!queue.isEmpty() && steps.size() < 260) {
            final BlockPos pos = queue.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                final BlockPos next = pos.relative(side);
                if (!steps.containsKey(next) && Route.standable(level, next)) {
                    steps.put(next, steps.get(pos) + 1);
                    queue.add(next);
                }
            }
        }
        final List<TownPlan.Spot> out = new ArrayList<>();
        for (BlockPos pos : steps.keySet()) {
            Direction wall = null;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(side)).isCollisionShapeFullBlock(level, pos.relative(side))) {
                    wall = side;
                }
            }
            // back to the wall, without blocking a passage
            if (wall != null && steps.get(pos) > 4 && !door(level, pos) && !door(level, pos.relative(wall.getOpposite())) && steps.containsKey(pos.relative(wall.getOpposite())) && out.stream().noneMatch(s -> s.pos().distManhattan(pos) < 2)) {
                out.add(new TownPlan.Spot(pos, wall.getOpposite(), "idle"));
            }
        }
        if (out.isEmpty()) {
            out.add(new TownPlan.Spot(start, Direction.SOUTH, "idle"));
        }
        refuge = List.copyOf(out);
    }

    /** A door nearby: one does not settle in front of it. */
    private static boolean door(ServerLevel level, BlockPos pos) {
        return Direction.Plane.HORIZONTAL.stream().anyMatch(side -> level.getBlockState(pos.relative(side)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock);
    }

    /**
     * Head of the bed and direction in which one lies there; {@code null}: no bed left at this place, or a player is
     * sleeping in it.
     */
    @Nullable
    static TownPlan.Spot pillow(ServerLevel level, BlockPos bed) {
        final BlockState state = level.getBlockState(bed);
        if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.OCCUPIED)) {
            return null;
        }
        final Direction facing = state.getValue(BedBlock.FACING);
        return new TownPlan.Spot(state.getValue(BedBlock.PART) == BedPart.HEAD ? bed : bed.relative(facing), facing, "sleep");
    }
}
