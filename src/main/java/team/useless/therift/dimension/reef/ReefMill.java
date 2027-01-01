package team.useless.therift.dimension.reef;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.DungeonContent;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.SoundContent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Zone of the great wheel, redone on 1 January 2027 (the team: "too many different mechanics; one large zone with turning bridges, jars to carry, no
 * jumping while carrying, put down in places that unlock paths, and a use for the great wheel"). The great wheel is stopped. Each jar brought back to its
 * pedestal opens a waterfall on it; it turns faster, and drives two more bridges, which lead to the next jar. At full speed it lifts the door.
 * Nothing is an inventory item: a dropped jar returns to its place.
 */
final class ReefMill {
    // --- Islets i + 3j; arm of two of them: pivot, islet reached in one direction and in the other, jars needed for the wheel to drive it ---
    static final int[][] ARMS = {{4, 3, 1, 0}, {5, 4, 8, 0}, {2, 5, 1, 1}, {7, 8, 4, 1}, {6, 7, 3, 2}, {0, 1, 3, 2}};
    /**
     * Islet where the valve of each arm stands. Thirteen turns at least for the three jars, and from any state it can still be finished, the basin always
     * bringing back to the shore (checked by a search of all the states).
     */
    static final int[] LEVERS = {1, 0, 5, 3, 6, 8};
    /** Direction of the arms at the start, one bit each. */
    static final int FIRST = 22;
    /** Islets of the first two jars; the third waits in the room at the back. */
    static final int[] HOMES = {7, 5};
    /** From one islet to the next, half of an islet. */
    static final int PITCH = 12, HALF = 2;
    private static final int TURN_TICKS = 34, ALL = 7, STEP = 5;
    private static final ResourceLocation HEAVY = TheRift.id("carried_jar");

    static final class Plan {
        /** Hub of the great wheel; trickles of its three waterfalls, one list per jar. */
        BlockPos hub;
        final List<List<BlockPos>> falls = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        /** Where each jar waits, its pedestal, the lamp of the pedestal. */
        final BlockPos[] homes = new BlockPos[3], stands = new BlockPos[3], lamps = new BlockPos[3];
        /** Zone a jar does not leave. */
        BlockPos min, max;
        /** Middle of each islet; valves and the lamps under them; cells above the basin, without the gaps one may jump. */
        final BlockPos[] isles = new BlockPos[9];
        final List<BlockPos> levers = new ArrayList<>(), lights = new ArrayList<>();
        final Set<BlockPos> gaps = new HashSet<>();
    }

    private record Carried(ReefSite site, int jug, Entity shown) {
    }

    private static final Map<UUID, Carried> CARRIED = new HashMap<>();

    private ReefMill() {
    }

    static void clear() {
        CARRIED.clear();
    }

    static void stop(ServerLevel level, ReefSite site) {
        CARRIED.entrySet().removeIf(e -> {
            if (!e.getValue().site().equals(site)) {
                return false;
            }
            e.getValue().shown().discard();
            if (level.getPlayerByUUID(e.getKey()) instanceof ServerPlayer player) {
                heavy(player, false);
            }
            return true;
        });
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    static boolean isDone(ReefData.State s) {
        return s.wheels == 7;
    }

    /** Jars on their pedestal: the strength of the wheel. */
    static int power(ReefData.State s) {
        return isDone(s) ? 3 : Integer.bitCount(s.jars);
    }

    private static boolean isBuilt(ServerLevel level, ReefSite site, ReefPlan plan) {
        return level.getBlockState(site.toWorld(plan.mill.levers.getFirst())).is(ReefDungeonContent.VALVE.get())
                && level.getBlockState(site.toWorld(plan.mill.hub)).is(ReefDungeonContent.WHEEL.get());
    }

    private static boolean ready(ServerLevel level, ReefSite site, ReefPlan plan) {
        return plan.mill.hub != null && !ReefRegrow.busy(site) && level.isLoaded(site.toWorld(plan.mill.hub)) && level.isLoaded(site.toWorld(plan.mill.min))
                && level.isLoaded(site.toWorld(plan.mill.max)) && level.isLoaded(site.toWorld(plan.mill.min.getX(), plan.mill.min.getY(), plan.mill.max.getZ()))
                && level.isLoaded(site.toWorld(plan.mill.max.getX(), plan.mill.min.getY(), plan.mill.min.getZ())) && isBuilt(level, site, plan);
    }

    private static Vec3 low(ReefSite site, BlockPos p) {
        return Vec3.atBottomCenterOf(site.toWorld(p));
    }

    private static void set(ServerLevel level, ReefSite site, BlockPos p, BlockState state) {
        final BlockPos pos = site.toWorld(p);
        if (level.getBlockState(pos) != state) {
            level.setBlock(pos, state, ReefWorks.QUIET);
        }
    }

    // --- Jars ---

    private static BlockState jug() {
        return ReefDungeonContent.AMPHORA.get().defaultBlockState();
    }

    private static boolean isCarried(ReefSite site, int jug) {
        return CARRIED.values().stream().anyMatch(c -> c.site().equals(site) && c.jug() == jug);
    }

    /** Arms full: no jumping. */
    private static void heavy(ServerPlayer player, boolean on) {
        final var jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(HEAVY);
            if (on) {
                jump.addTransientModifier(new AttributeModifier(HEAVY, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    private static boolean jugs(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos p, ServerPlayer player) {
        final Carried carried = CARRIED.get(player.getUUID());
        for (int i = 0; i < 3; i++) {
            final BlockPos home = plan.mill.homes[i], stand = plan.mill.stands[i];
            final boolean atHome = p.equals(home) || p.equals(home.below()), atStand = p.equals(stand) || p.equals(stand.below());
            if (!atHome && !atStand) {
                continue;
            }
            final BlockPos pos = site.toWorld(atHome ? home : stand);
            if (carried != null && (atStand && (s.jars >> i & 1) == 0 && !isDone(s) || carried.jug() == i && atHome)) {
                drop(level, player, carried);
                // any pedestal takes any jar: the one that is full is the one it was put on
                if (atStand) {
                    place(level, site, plan, s, carried.jug(), i);
                }
                ReefWorks.play(level, pos, SoundEvents.DECORATED_POT_PLACE, 1.4f, 0.8f);
                refresh(level, site, plan, s);
            } else if (carried == null && atHome && isWaiting(site, s, i)) {
                final Entity shown = ReefMoves.show(level, jug(), held(player), 0.7f, 0);
                if (shown != null) {
                    CARRIED.put(player.getUUID(), new Carried(site, i, shown));
                    heavy(player, true);
                    ReefWorks.play(level, pos, SoundEvents.DECORATED_POT_HIT, 1.4f, 0.8f);
                    refresh(level, site, plan, s);
                }
            } else {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 1.2f);
            }
            return true;
        }
        return false;
    }

    /** The jar is neither carried nor already brought back. */
    private static boolean isWaiting(ReefSite site, ReefData.State s, int jug) {
        return !isDone(s) && (s.taken >> jug & 1) == 0 && !isCarried(site, jug);
    }

    private static void place(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int jug, int stand) {
        s.jars |= 1 << stand;
        s.taken |= 1 << jug;
        final BlockPos hub = site.toWorld(plan.mill.hub);
        if (s.jars == ALL) {
            s.wheels = 7;
            ReefWorks.play(level, hub, SoundContent.PUZZLE_SOLVED.get(), 4f, 0.8f);
        } else {
            ReefWorks.play(level, hub, SoundContent.PUZZLE_TURN.get(), 4f, 0.4f + 0.15f * power(s));
        }
        ReefWorks.play(level, hub, SoundContent.LAKE_DRAIN.get(), 3f, 1.2f);
        ReefData.get(level).setDirty();
        ReefWorks.refresh(level, site);
    }

    private static void drop(ServerLevel level, @Nullable ServerPlayer player, Carried carried) {
        carried.shown().discard();
        CARRIED.values().remove(carried);
        if (player != null) {
            heavy(player, false);
        }
    }

    private static Vec3 held(ServerPlayer player) {
        final Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        return player.position().add(look.scale(0.75)).add(0, 0.75, 0);
    }

    /** The jar follows its carrier; in the water, out of the zone, or if they die or leave, it returns to its place. */
    static void tickCarried(ServerLevel level) {
        for (UUID id : List.copyOf(CARRIED.keySet())) {
            final Carried c = CARRIED.get(id);
            final ReefPlan plan = ReefDungeon.plan(c.site());
            final ServerPlayer player = level.getPlayerByUUID(id) instanceof ServerPlayer p ? p : null;
            if (player != null && player.isAlive() && !player.isSpectator()) {
                final Vec3 at = c.site().local(player.position());
                final BlockPos a = plan.mill.min, b = plan.mill.max;
                if (at.x > a.getX() - 1 && at.x < b.getX() + 2 && at.z > a.getZ() - 1 && at.z < b.getZ() + 2 && at.y > plan.mill.isles[0].getY() - 1.5 && at.y < b.getY() + 2) {
                    c.shown().setPos(held(player));
                    c.shown().setYRot(player.getYRot());
                    continue;
                }
            }
            drop(level, player, c);
            final BlockPos home = c.site().toWorld(plan.mill.homes[c.jug()]);
            if (player != null) {
                level.playSound(null, player.blockPosition(), SoundEvents.DECORATED_POT_SHATTER, net.minecraft.sounds.SoundSource.BLOCKS, 1.2f, 0.8f);
            }
            ReefWorks.play(level, home, SoundEvents.DECORATED_POT_PLACE, 2f, 0.7f);
            refresh(level, c.site(), plan, ReefData.get(level).of(c.site()));
        }
    }

    // --- Swing bridges ---

    private static List<BlockPos> arm(ReefPlan plan, int arm, int way) {
        final BlockPos c = plan.mill.isles[ARMS[arm][0]], to = plan.mill.isles[ARMS[arm][1 + way]];
        final int x = Integer.signum(to.getX() - c.getX()), z = Integer.signum(to.getZ() - c.getZ());
        final List<BlockPos> all = new ArrayList<>();
        for (int far = HALF + 1; far < PITCH - HALF; far++) {
            for (int side = -1; side <= 1; side++) {
                all.add(c.offset(x * far - z * side, 0, z * far + x * side));
            }
        }
        return all;
    }

    /** All the cells a bridge can take, for the plan. */
    static List<BlockPos> sweep(ReefPlan plan) {
        final List<BlockPos> all = new ArrayList<>();
        for (int i = 0; i < ARMS.length; i++) {
            all.addAll(arm(plan, i, 0));
            all.addAll(arm(plan, i, 1));
        }
        return all;
    }

    static List<BlockPos> first(ReefPlan plan, int arm) {
        return arm(plan, arm, FIRST >> arm & 1);
    }

    static BlockState beam(int k) {
        return (k % 3 == 1 ? ReefDungeonContent.CEILING : ReefDungeonContent.BRONZE).get().defaultBlockState();
    }

    private static void bridges(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        for (int i = 0; i < ARMS.length; i++) {
            if (!ReefMoves.moving(site, "arm" + i)) {
                arm(plan, i, 1 - (s.arms >> i & 1)).forEach(p -> set(level, site, p, air()));
                final List<BlockPos> cells = arm(plan, i, s.arms >> i & 1);
                for (int k = 0; k < cells.size(); k++) {
                    set(level, site, cells.get(k), beam(k));
                }
            }
        }
    }

    private static void pull(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int arm) {
        final BlockPos at = site.toWorld(plan.mill.levers.get(arm));
        if (ReefMoves.moving(site, "arm" + arm)) {
            return;
        }
        if (power(s) < ARMS[arm][3]) {
            ReefWorks.play(level, at, SoundContent.PUZZLE_WRONG.get(), 0.8f, 0.6f); // the wheel does not turn hard enough yet
            return;
        }
        ReefWorks.turn(level, at);
        final List<ReefMoves.Piece> pieces = new ArrayList<>();
        final int now = s.arms >> arm & 1;
        final Vec3 pivot = low(site, plan.mill.isles[ARMS[arm][0]]);
        final List<BlockPos> cells = arm(plan, arm, now), next = arm(plan, arm, 1 - now);
        final Vec3 a = low(site, cells.get(1)).subtract(pivot), b = low(site, next.get(1)).subtract(pivot);
        final double turn = Math.signum(a.x * b.z - a.z * b.x) * Math.PI / 2;
        for (int k = 0; k < cells.size(); k++) {
            final Vec3 off = low(site, cells.get(k)).subtract(pivot);
            pieces.add(new ReefMoves.Piece(beam(k), u -> {
                final double t = turn * u, cos = Math.cos(t), sin = Math.sin(t);
                return pivot.add(off.x * cos - off.z * sin, 0.01, off.x * sin + off.z * cos);
            }, u -> (float) Math.toDegrees(turn * u)));
        }
        cells.forEach(p -> set(level, site, p, air()));
        ReefWorks.play(level, BlockPos.containing(pivot), SoundEvents.GRINDSTONE_USE, 2f, 0.5f);
        s.arms ^= 1 << arm;
        ReefData.get(level).setDirty();
        ReefMoves.start(level, site, "arm" + arm, pieces, TURN_TICKS, null, () -> {
            bridges(level, site, plan, s);
            ReefWorks.play(level, BlockPos.containing(pivot), SoundContent.ARENA_LOCK.get(), 1f, 1.4f);
        });
    }

    // --- Whole ---

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (!ready(level, site, plan)) {
            return;
        }
        final int power = power(s);
        for (int i = 0; i < 3 && level.getGameTime() % STEP == 0; i++) {
            if (i < power) {
                final BlockPos foot = plan.mill.falls.get(i).getLast();
                final Vec3 at = Vec3.atBottomCenterOf(site.toWorld(foot));
                level.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y + 0.3, at.z, 5, 0.5, 0.1, 0.5, 0.1);
            }
        }
        if (!isDone(s)) {
            drawDown(level, site, plan);
        }
    }

    /**
     * Without a bridge, the basin sucks in whatever passes above it: one cannot leap from islet to islet. The purple trails show it in advance. Only the
     * two narrow gaps along the shore can be jumped, by whoever carries nothing.
     */
    private static void drawDown(ServerLevel level, ReefSite site, ReefPlan plan) {
        final int floor = plan.mill.isles[0].getY();
        boolean near = false;
        for (ServerPlayer player : level.players()) {
            final Vec3 at = site.local(player.position());
            if (Math.abs(at.x - plan.mill.isles[4].getX()) > 34 || Math.abs(at.z - plan.mill.isles[4].getZ()) > 34 || Math.abs(at.y - floor) > 14) {
                continue;
            }
            near = true;
            final BlockPos under = BlockPos.containing(at.x, floor, at.z);
            if (!player.isSpectator() && !player.getAbilities().flying && !player.onGround() && at.y >= floor + 0.95 && at.y < floor + 9 && plan.mill.gaps.contains(under)
                    && level.getBlockState(site.toWorld(under)).isAir()) {
                final Vec3 v = player.getDeltaMovement();
                if (v.y > -0.5) {
                    ReefWorks.play(level, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1f, 0.8f);
                }
                player.setDeltaMovement(v.x * 0.3, Math.min(v.y, -0.7), v.z * 0.3);
                player.hurtMarked = true;
            }
        }
        if (near) {
            final List<BlockPos> gaps = List.copyOf(plan.mill.gaps);
            for (int k = 0; k < 24; k++) {
                final BlockPos g = gaps.get(level.random.nextInt(gaps.size()));
                if (level.getBlockState(site.toWorld(g)).isAir()) {
                    final Vec3 at = site.point(g.getX() + level.random.nextDouble(), floor - 2.2, g.getZ() + level.random.nextDouble());
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, at.x, at.y, at.z, 0, 0, 5, 0, 1);
                }
            }
        }
    }

    static void refresh(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (!ready(level, site, plan)) {
            return;
        }
        final Plan mill = plan.mill;
        final int power = power(s);
        final BlockState lit = DungeonContent.FAMILIES.get(DungeonContent.Theme.REEF).lamp().get().defaultBlockState(), dark = ReefDungeonContent.BRONZE.get().defaultBlockState();
        for (int i = 0; i < 3; i++) {
            set(level, site, mill.homes[i], isWaiting(site, s, i) ? jug() : air());
            final boolean full = isDone(s) || (s.jars >> i & 1) != 0;
            set(level, site, mill.stands[i], full ? jug() : air());
            set(level, site, mill.lamps[i], full ? lit : dark);
            final boolean runs = i < power;
            mill.falls.get(i).forEach(p -> set(level, site, p, runs ? ReefDungeon.falling() : air()));
        }
        for (int i = 0; i < ARMS.length; i++) {
            set(level, site, mill.lights.get(i), power >= ARMS[i][3] ? lit : dark);
        }
        final BlockPos hub = site.toWorld(mill.hub);
        final BlockState wheel = level.getBlockState(hub), turning = wheel.setValue(ReefDungeonContent.WheelBlock.TURNING, power > 0).setValue(ReefDungeonContent.WheelBlock.POWER, Math.max(1, power));
        if (wheel != turning) {
            level.setBlock(hub, turning, ReefWorks.QUIET);
        }
        bridges(level, site, plan, s);
    }

    /** True if the click was for this zone. */
    static boolean use(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos p, ServerPlayer player) {
        if (!ready(level, site, plan)) {
            return false;
        }
        final int lever = plan.mill.levers.indexOf(p);
        if (lever >= 0) {
            pull(level, site, plan, s, lever);
            return true;
        }
        return jugs(level, site, plan, s, p, player);
    }
}
