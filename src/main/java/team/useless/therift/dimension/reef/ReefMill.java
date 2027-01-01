package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.ReefDungeonContent.GearBlock;
import team.useless.therift.dimension.content.SoundContent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zone of the great wheels (principle chosen by the team, 31 December 2026: "machine and three trials", the old one was solved by turning the valves at
 * random). Three gears are missing between the great wheel and the door; each room gives one: the counterweights, the turning bridges, the basins.
 * Nothing is an inventory item: an earned wheel hangs itself back on the wall of the large room, a dropped jar returns to its place.
 */
final class ReefMill {
    // --- The gear wall: (place along the wall, height). Only one of the 60 arrangements links the great wheel to the
    // door. ---
    static final int[][] AXLES = {{6, 6}, {20, 7}, {14, 9}, {14, 14}, {11, 9}};
    static final int[] DRIVE = {8, 13}, DOOR = {27, 7};
    private static final int END = 3;
    private static final double LOOSE = 0.35;

    // --- The bridges: island (i, j); arm from an island to a neighbour, in one direction or the other; arms each valve turns. ---
    static final int[][] ARMS = {{2, 0}, {1, 1}, {0, 0}, {1, 2}, {2, 2}};
    static final int[][][] WAYS = {{{0, 1}, {-1, 0}}, {{-1, 0}, {0, -1}}, {{1, 0}, {0, 1}}, {{-1, 0}, {0, -1}}, {{-1, 0}, {0, -1}}};
    /**
     * At least twelve turns to the wheel; from any state, and after falling into the water, it can still be finished
     * (checked).
     */
    static final int[][] LEVERS = {{1, 1, 28}, {2, 0, 9}, {2, 2, 18}, {1, 0, 19}, {0, 0, 14}};

    /** Places of the jars: 0 to 2, lower bases; 3 to 5, baskets; 6 to 8, platforms; 9 and 10, first landing; 11 and 12, second. */
    private static final int BASKET = 3, PLATE = 6, SLOTS = 13;
    static final int LIFT = 4;
    private static final int LIFT_TICKS = 44, TURN_TICKS = 24;
    private static final int[] TUBS = {5, 3};
    static final int WEIGHT = 4;

    static final class Plan {
        final List<BlockPos> axles = new ArrayList<>(), racks = new ArrayList<>(), prizes = new ArrayList<>();
        BlockPos drive, door;
        /**
         * Counterweights: middle of each lowered platform, basket (height of the lowered platform), bases, ceiling of
         * the rods.
         */
        final BlockPos[] plates = new BlockPos[3], baskets = new BlockPos[3], stands = new BlockPos[SLOTS];
        int ceiling;
        BlockPos roomMin, roomMax;
        /**
         * Bridges: middle of each island, valves; open cells of the basin (those of the bridges included), at the height of
         * the islands.
         */
        final BlockPos[] isles = new BlockPos[9];
        final List<BlockPos> levers = new ArrayList<>(), taps = new ArrayList<>();
        final Set<BlockPos> gaps = new HashSet<>();
        /** Basins: the large one, the small one, then the scale; bottom cells of each. Mouths above them. */
        final BlockPos[] tubs = new BlockPos[3];
        final BlockPos[] spouts = new BlockPos[2];
        /** Old door of the zone, between two small rooms. */
        final List<BlockPos> oldGate = new ArrayList<>();
    }

    private record Carried(ReefSite site, int jug, Entity shown) {
    }

    private static final Map<UUID, Carried> CARRIED = new HashMap<>();
    /** Water shown in the basins, and countdown of the wrong scale. */
    private static final Map<ReefSite, int[]> SHOWN = new HashMap<>();

    private ReefMill() {
    }

    static void clear() {
        CARRIED.clear();
        SHOWN.clear();
        WRONG.clear();
    }

    static void stop(ReefSite site) {
        SHOWN.remove(site);
        WRONG.remove(site);
        CARRIED.values().removeIf(c -> {
            if (c.site().equals(site)) {
                c.shown().discard();
                return true;
            }
            return false;
        });
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    static boolean isDone(ReefData.State s) {
        return s.wheels == 7;
    }

    private static boolean isBuilt(ServerLevel level, ReefSite site, ReefPlan plan) {
        return level.getBlockState(site.toWorld(plan.mill.drive)).is(ReefDungeonContent.GEAR.get());
    }

    // --- Gears ---

    /** Direction of each wheel (0, stopped; 1 or 2): the first, the five axles, that of the door; null if two wheels jam. */
    @org.jetbrains.annotations.Nullable
    static int[] chain(int[] axles) {
        final int[][] at = new int[7][];
        final int[] size = new int[7], turn = new int[7];
        at[0] = DRIVE;
        at[6] = DOOR;
        size[0] = size[6] = END;
        for (int i = 0; i < 5; i++) {
            at[i + 1] = AXLES[i];
            size[i + 1] = axles[i];
        }
        turn[0] = 1;
        boolean more = true, stuck = false;
        while (more) {
            more = false;
            for (int i = 0; i < 7; i++) {
                for (int j = 0; j < 7; j++) {
                    if (i == j || turn[i] == 0 || size[j] == 0) {
                        continue;
                    }
                    final double gap = Math.hypot(at[i][0] - at[j][0], at[i][1] - at[j][1]) - size[i] - size[j];
                    if (gap < -LOOSE) {
                        stuck = true;
                    } else if (gap < LOOSE && turn[j] == 0) {
                        turn[j] = 3 - turn[i];
                        more = true;
                    }
                }
            }
        }
        return stuck ? null : turn;
    }

    private static void gears(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        final int[] axles = isDone(s) ? new int[]{0, 4, 2, 3, 0} : s.axles, turn = chain(axles);
        gear(level, site, plan.mill.drive, END, turn == null ? 3 : 1);
        gear(level, site, plan.mill.door, END, turn == null ? 0 : turn[6]);
        for (int i = 0; i < 5; i++) {
            gear(level, site, plan.mill.axles.get(i), axles[i], axles[i] == 0 ? 0 : turn == null ? 3 : turn[i + 1]);
        }
        for (int g = 0; g < 3; g++) {
            final int size = g + 2;
            final boolean owned = isDone(s) || (s.gears >> g & 1) != 0;
            gear(level, site, plan.mill.racks.get(g), owned && Arrays.stream(axles).noneMatch(a -> a == size) ? size : 0, 0);
            gear(level, site, plan.mill.prizes.get(g), owned ? 0 : size, 0);
        }
    }

    private static void gear(ServerLevel level, ReefSite site, BlockPos p, int size, int spin) {
        final BlockPos pos = site.toWorld(p);
        final BlockState old = level.getBlockState(pos);
        if (old.is(ReefDungeonContent.GEAR.get())) {
            final BlockState wanted = old.setValue(GearBlock.SIZE, size).setValue(GearBlock.SPIN, spin);
            if (old != wanted) {
                level.setBlock(pos, wanted, ReefWorks.QUIET);
            }
        }
    }

    private static void mount(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int axle) {
        final BlockPos pos = site.toWorld(plan.mill.axles.get(axle));
        if (isDone(s)) {
            return;
        }
        // each click tries the next wheel among those left on the rack, then the bare axle
        int next = s.axles[axle];
        do {
            next = next == 0 ? 2 : next == 4 ? 0 : next + 1;
            final int size = next;
            if (next == 0 || (s.gears >> next - 2 & 1) != 0 && Arrays.stream(s.axles).noneMatch(a -> a == size)) {
                break;
            }
        } while (true);
        if (next == 0 && s.axles[axle] == 0) {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 0.7f);
            return;
        }
        s.axles[axle] = next;
        ReefWorks.play(level, pos, next == 0 ? SoundEvents.CHAIN_BREAK : SoundEvents.CHAIN_PLACE, 1.5f, 0.6f);
        final int[] turn = chain(s.axles);
        if (turn == null) {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 1.5f, 0.5f);
        } else if (turn[6] != 0) {
            s.wheels = 7;
            ReefWorks.play(level, pos, SoundContent.PUZZLE_SOLVED.get(), 3f, 0.9f);
        } else if (next != 0 && turn[axle + 1] != 0) {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_TURN.get(), 2f, 0.6f);
        }
        ReefWorks.refresh(level, site);
    }

    private static void win(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int gear) {
        if ((s.gears >> gear & 1) != 0 || isDone(s)) {
            return;
        }
        final Vec3 from = Vec3.atCenterOf(site.toWorld(plan.mill.prizes.get(gear)));
        s.gears |= 1 << gear;
        ReefWorks.play(level, BlockPos.containing(from), SoundContent.PUZZLE_SOLVED.get(), 2f, 1.1f);
        // a streak of dust goes to the large room, where the wheel has just hung itself back
        final Vec3 to = Vec3.atCenterOf(site.toWorld(plan.mill.racks.get(gear)));
        for (int k = 0; k < 60; k++) {
            final Vec3 at = from.lerp(to, k / 60.0);
            level.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y, at.z, 2, 0.15, 0.15, 0.15, 0);
        }
        ReefWorks.play(level, BlockPos.containing(to), SoundEvents.CHAIN_PLACE, 3f, 0.5f);
        gears(level, site, plan, s);
    }

    // --- Counterweights: a jar in a basket lowers it and raises the platform next to it ---

    private static boolean loaded(ReefData.State s, int lift) {
        return holder(s, BASKET + lift) >= 0;
    }

    private static int holder(ReefData.State s, int slot) {
        for (int j = 0; j < 3; j++) {
            if (s.jugs[j] == slot) {
                return j;
            }
        }
        return -1;
    }

    private static BlockPos basket(ReefPlan plan, int lift, boolean low) {
        return plan.mill.baskets[lift].above(low ? -1 : LIFT - 1);
    }

    private static BlockPos corner(ReefPlan plan, int lift, boolean high) {
        return plan.mill.plates[lift].offset(1, high ? LIFT : 0, 1);
    }

    /** Cell where the jar of this place stands. */
    private static BlockPos slot(ReefPlan plan, ReefData.State s, int slot) {
        if (slot >= PLATE && slot < PLATE + 3) {
            return corner(plan, slot - PLATE, loaded(s, slot - PLATE)).above();
        }
        if (slot >= BASKET && slot < BASKET + 3) {
            return basket(plan, slot - BASKET, loaded(s, slot - BASKET)).above();
        }
        return plan.mill.stands[slot];
    }

    private static BlockState plate(ReefPlan plan, int lift, int k) {
        return (k == 8 ? ReefDungeonContent.MEDALLION : k == 4 ? ReefDungeonContent.CEILING : ReefDungeonContent.BRONZE).get().defaultBlockState();
    }

    private static List<BlockPos> cells(ReefPlan plan, int lift, boolean high) {
        final List<BlockPos> all = new ArrayList<>();
        for (int k = 0; k < 9; k++) {
            all.add(plan.mill.plates[lift].offset(k / 3 - 1, high ? LIFT : 0, k % 3 - 1));
        }
        return all;
    }

    private static BlockState jug() {
        return ReefDungeonContent.AMPHORA.get().defaultBlockState();
    }

    private static boolean jugs(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos p, ServerPlayer player) {
        int slot = -1;
        for (int i = 0; i < SLOTS && slot < 0; i++) {
            final BlockPos at = slot(plan, s, i);
            slot = p.equals(at) || p.equals(at.below()) ? i : -1;
        }
        if (slot < 0) {
            return false;
        }
        final BlockPos pos = site.toWorld(p);
        final int jug = holder(s, slot);
        final Carried carried = CARRIED.get(player.getUUID());
        // a platform on its way, or a jar at the bottom of a shaft seen from above
        if (ReefMoves.moving(site, "lift") || slot >= BASKET && slot < BASKET + 3 && jug >= 0 && player.getY() > plan.mill.baskets[slot - BASKET].getY() + 3) {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 1f);
            return true;
        }
        if (carried == null && jug >= 0 || carried != null && jug < 0) {
            if (carried == null) {
                final Entity shown = ReefMoves.show(level, jug(), held(player), 0.7f, 0);
                if (shown == null) {
                    return true;
                }
                CARRIED.put(player.getUUID(), new Carried(site, jug, shown));
                s.jugs[jug] = -1;
                ReefWorks.play(level, pos, SoundEvents.DECORATED_POT_HIT, 1.2f, 0.8f);
            } else {
                carried.shown().discard();
                CARRIED.remove(player.getUUID());
                s.jugs[carried.jug()] = slot;
                ReefWorks.play(level, pos, SoundEvents.DECORATED_POT_PLACE, 1.2f, 0.8f);
            }
            ReefData.get(level).setDirty();
            if (slot >= BASKET && slot < BASKET + 3) {
                lift(level, site, plan, s, slot - BASKET, carried != null);
            } else {
                weights(level, site, plan, s);
            }
        } else {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 1.2f);
        }
        return true;
    }

    private static Vec3 held(ServerPlayer player) {
        final Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        return player.position().add(look.scale(0.75)).add(0, 0.75, 0);
    }

    private static void lift(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int lift, boolean up) {
        final List<BlockPos> from = cells(plan, lift, !up), to = cells(plan, lift, up);
        final List<ReefMoves.Piece> pieces = new ArrayList<>();
        for (int k = 0; k < 9; k++) {
            pieces.add(ReefMoves.Piece.straight(plate(plan, lift, k), low(site, from.get(k)), low(site, to.get(k))));
        }
        if (holder(s, PLATE + lift) >= 0) {
            pieces.add(ReefMoves.Piece.straight(jug(), low(site, from.get(8).above()), low(site, to.get(8).above())));
        }
        final BlockPos before = basket(plan, lift, !up), after = basket(plan, lift, up);
        pieces.add(ReefMoves.Piece.straight(ReefDungeonContent.BRONZE.get().defaultBlockState(), low(site, before), low(site, after)));
        if (up) {
            pieces.add(ReefMoves.Piece.straight(jug(), low(site, before.above()), low(site, after.above())));
        }
        final Vec3 middle = low(site, plan.mill.plates[lift]);
        final double y0 = from.getFirst().getY() + 1, y1 = to.getFirst().getY() + 1;
        final Set<ServerPlayer> riders = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (up && !player.isSpectator() && Math.abs(player.getX() - middle.x) < 1.9 && Math.abs(player.getZ() - middle.z) < 1.9 && Math.abs(player.getY() - y0) < 1.6) {
                riders.add(player);
            }
        }
        ReefMoves.start(level, site, "lift", pieces, LIFT_TICKS, u -> {
            final double top = y0 + (y1 - y0) * u;
            for (ServerPlayer rider : riders) {
                if (rider.isRemoved() || Math.abs(rider.getX() - middle.x) > 2 || Math.abs(rider.getZ() - middle.z) > 2 || rider.getAbilities().flying) {
                    continue;
                }
                final Vec3 speed = rider.getDeltaMovement();
                rider.setDeltaMovement(speed.x, Math.clamp(top + 0.35 - rider.getY(), -0.2, 0.45), speed.z);
                rider.hurtMarked = true;
                rider.resetFallDistance();
            }
            return null;
        }, () -> {
            weights(level, site, plan, s);
            final AABB box = AABB.encapsulatingFullBlocks(site.toWorld(to.getFirst()), site.toWorld(to.getLast())).deflate(0.05);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                e.teleportTo(e.getX(), y1 + 0.02, e.getZ());
            }
            ReefWorks.play(level, site.toWorld(to.get(4)), SoundContent.ARENA_LOCK.get(), 1.2f, 1.3f);
        });
        weights(level, site, plan, s);
        ReefWorks.play(level, site.toWorld(before), SoundEvents.CHAIN_PLACE, 2f, 0.5f);
        ReefWorks.play(level, site.toWorld(from.get(4)), SoundEvents.GRINDSTONE_USE, 1.2f, 0.5f);
    }

    private static Vec3 low(ReefSite site, BlockPos p) {
        return Vec3.atBottomCenterOf(site.toWorld(p));
    }

    /** Platforms, baskets, rods and jars according to the state; during a move, what is moving is not placed. */
    private static void weights(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        final Map<BlockPos, BlockState> wanted = new HashMap<>();
        final boolean moving = ReefMoves.moving(site, "lift");
        for (int slot = 0; slot < SLOTS; slot++) {
            if (slot < BASKET || slot >= PLATE + 3) {
                wanted.put(plan.mill.stands[slot], holder(s, slot) >= 0 ? jug() : air());
            }
        }
        for (int i = 0; i < 3 && !moving; i++) {
            final boolean up = loaded(s, i);
            for (int k = 0; k < 9; k++) {
                wanted.put(cells(plan, i, !up).get(k), air());
                wanted.put(cells(plan, i, up).get(k), plate(plan, i, k));
            }
            wanted.put(corner(plan, i, !up).above(), air());
            wanted.put(corner(plan, i, up).above(), holder(s, PLATE + i) >= 0 ? jug() : air());
            for (BlockPos p = basket(plan, i, true); p.getY() < plan.mill.ceiling; p = p.above()) {
                wanted.put(p, p.getY() > basket(plan, i, up).getY() ? ReefDungeonContent.ROD.get().defaultBlockState() : air());
            }
            wanted.put(basket(plan, i, up), ReefDungeonContent.BRONZE.get().defaultBlockState());
            wanted.put(basket(plan, i, up).above(), up ? jug() : air());
            if (i == 0 && !up) {
                wanted.put(plan.mill.baskets[0], ReefDungeonContent.GRILLE.get().defaultBlockState()); // the shaft of the basket, closed
            }
        }
        if (moving) {
            for (int i = 0; i < 3; i++) {
                if (!level.getBlockState(site.toWorld(cells(plan, i, loaded(s, i)).get(4))).is(ReefDungeonContent.CEILING.get())) {
                    for (boolean high : new boolean[]{false, true}) {
                        cells(plan, i, high).forEach(p -> wanted.put(p, air()));
                        wanted.put(corner(plan, i, high).above(), air());
                        wanted.put(basket(plan, i, high), air());
                        wanted.put(basket(plan, i, high).above(), air());
                    }
                }
            }
        }
        wanted.forEach((p, state) -> set(level, site, p, state));
    }

    private static void set(ServerLevel level, ReefSite site, BlockPos p, BlockState state) {
        final BlockPos pos = site.toWorld(p);
        if (level.getBlockState(pos) != state) {
            level.setBlock(pos, state, ReefWorks.QUIET);
        }
    }

    private static void carry(ServerLevel level) {
        for (UUID id : List.copyOf(CARRIED.keySet())) {
            final Carried c = CARRIED.get(id);
            final ReefPlan plan = ReefDungeon.plan(c.site());
            final ReefData.State s = ReefData.get(level).of(c.site());
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                final Vec3 at = c.site().local(player.position());
                final BlockPos a = plan.mill.roomMin, b = plan.mill.roomMax;
                if (at.x > a.getX() - 1 && at.x < b.getX() + 1 && at.z > a.getZ() - 1 && at.z < b.getZ() + 1 && at.y > a.getY() - 2 && at.y < b.getY() + 2) {
                    c.shown().setPos(held(player));
                    c.shown().setYRot(player.getYRot());
                    continue;
                }
            }
            // leaving the room: the jar returns to a base
            c.shown().discard();
            CARRIED.remove(id);
            home(s, c.jug());
            ReefData.get(level).setDirty();
            weights(level, c.site(), plan, s);
        }
    }

    private static void home(ReefData.State s, int jug) {
        for (int i = 0; i < 3; i++) {
            if (holder(s, i) < 0) {
                s.jugs[jug] = i;
                return;
            }
        }
    }

    // --- Swing bridges ---

    private static List<BlockPos> arm(ReefPlan plan, int arm, int way) {
        final BlockPos c = plan.mill.isles[ARMS[arm][0] + 3 * ARMS[arm][1]];
        final Vec3 to = way(plan, arm, way);
        final int x = (int) to.x, z = (int) to.z;
        final List<BlockPos> all = new ArrayList<>();
        for (int k = 0; k < 9; k++) {
            final int far = 2 + k / 3, side = k % 3 - 1;
            all.add(c.offset(x * far - z * side, 0, z * far + x * side));
        }
        return all;
    }

    /** Local direction of the arm: the right wing goes away from the lake towards -z. */
    private static Vec3 way(ReefPlan plan, int arm, int way) {
        final BlockPos a = plan.mill.isles[0], i = plan.mill.isles[1], j = plan.mill.isles[3];
        final int[] w = WAYS[arm][way];
        return new Vec3(Integer.signum(i.getX() - a.getX()) * w[0], 0, Integer.signum(j.getZ() - a.getZ()) * w[1]);
    }

    private static BlockState beam(int k) {
        return (k % 3 == 1 ? ReefDungeonContent.CEILING : ReefDungeonContent.BRONZE).get().defaultBlockState();
    }

    private static void bridges(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (ReefMoves.moving(site, "arms")) {
            return;
        }
        for (int i = 0; i < ARMS.length; i++) {
            arm(plan, i, 1 - (s.arms >> i & 1)).forEach(p -> set(level, site, p, air()));
        }
        for (int i = 0; i < ARMS.length; i++) {
            final List<BlockPos> cells = arm(plan, i, s.arms >> i & 1);
            for (int k = 0; k < 9; k++) {
                set(level, site, cells.get(k), beam(k));
            }
        }
    }

    private static void pull(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int lever) {
        final BlockPos at = site.toWorld(plan.mill.levers.get(lever));
        if (ReefMoves.moving(site, "arms")) {
            return;
        }
        ReefWorks.turn(level, at);
        final List<ReefMoves.Piece> pieces = new ArrayList<>();
        for (int i = 0; i < ARMS.length; i++) {
            if ((LEVERS[lever][2] >> i & 1) == 0) {
                continue;
            }
            final int now = s.arms >> i & 1;
            final Vec3 pivot = low(site, plan.mill.isles[ARMS[i][0] + 3 * ARMS[i][1]]);
            final List<BlockPos> cells = arm(plan, i, now), next = arm(plan, i, 1 - now);
            final Vec3 a = low(site, cells.get(7)).subtract(pivot), b = low(site, next.get(7)).subtract(pivot);
            final double turn = Math.signum(a.x * b.z - a.z * b.x) * Math.PI / 2;
            for (int k = 0; k < 9; k++) {
                final Vec3 off = low(site, cells.get(k)).subtract(pivot);
                pieces.add(new ReefMoves.Piece(beam(k), u -> {
                    final double t = turn * u, cos = Math.cos(t), sin = Math.sin(t);
                    return pivot.add(off.x * cos - off.z * sin, 0.01, off.x * sin + off.z * cos);
                }, u -> (float) Math.toDegrees(turn * u)));
            }
            cells.forEach(p -> set(level, site, p, air()));
            ReefWorks.play(level, BlockPos.containing(pivot), SoundEvents.GRINDSTONE_USE, 1.5f, 0.5f);
        }
        s.arms ^= LEVERS[lever][2];
        ReefMoves.start(level, site, "arms", pieces, TURN_TICKS, null, () -> {
            bridges(level, site, plan, s);
            ReefWorks.play(level, at, SoundContent.ARENA_LOCK.get(), 1f, 1.4f);
        });
    }

    // --- Basins: five measures, three measures, and a scale that wants four ---

    private static int[] shown(ReefSite site, ReefData.State s) {
        return SHOWN.computeIfAbsent(site, k -> new int[]{s.tubs[0], s.tubs[1], s.scale ? WEIGHT : 0, 0});
    }

    private static void tap(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int tap) {
        final BlockPos at = site.toWorld(plan.mill.taps.get(tap));
        final int[] shown = shown(site, s);
        if (s.scale || shown[3] > 0 || shown[2] != 0) {
            ReefWorks.play(level, at, SoundContent.PUZZLE_WRONG.get(), 0.7f, 0.8f);
            return;
        }
        ReefWorks.turn(level, at);
        final int a = s.tubs[0], b = s.tubs[1];
        switch (tap) {
            case 0 -> s.tubs[0] = TUBS[0];
            case 1 -> s.tubs[0] = 0;
            case 2 -> s.tubs[1] = TUBS[1];
            case 3 -> s.tubs[1] = 0;
            case 4 -> {
                final int n = Math.min(a, TUBS[1] - b);
                s.tubs[0] -= n;
                s.tubs[1] += n;
            }
            case 5 -> {
                final int n = Math.min(b, TUBS[0] - a);
                s.tubs[0] += n;
                s.tubs[1] -= n;
            }
            default -> {
                // the whole large basin goes onto the scale; if the amount is wrong, it tips over and everything is
                // lost
                s.tubs[0] = 0;
                shown[3] = 60;
                if (a == WEIGHT) {
                    s.scale = true;
                } else {
                    s.tubs[1] = 0;
                    WRONG.put(site, a);
                }
            }
        }
        if (a != s.tubs[0] || b != s.tubs[1]) {
            ReefWorks.play(level, at, SoundContent.LAKE_DRAIN.get(), 1.5f, 1.4f);
        }
    }

    /** Measures poured onto the scale when the amount is wrong. */
    private static final Map<ReefSite, Integer> WRONG = new HashMap<>();

    private static void tubs(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, boolean step) {
        final int[] shown = shown(site, s);
        final int[] goal = {s.tubs[0], s.tubs[1], s.scale ? WEIGHT : shown[3] > 0 ? WRONG.getOrDefault(site, 0) : 0};
        if (step) {
            for (int i = 0; i < 3; i++) {
                if (i < 2 && goal[i] == TUBS[i] && shown[i] < goal[i] && plan.mill.spouts[i] != null) {
                    final Vec3 from = Vec3.atCenterOf(site.toWorld(plan.mill.spouts[i]));
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.FALLING_WATER, from.x, from.y - 0.6, from.z, 30, 0.3, 0.1, 0.3, 0);
                }
                shown[i] += Integer.signum(goal[i] - shown[i]);
            }
            if (shown[3] > 0) {
                shown[3] = Math.max(0, shown[3] - STEP);
                if (shown[3] == 0) {
                    final BlockPos at = site.toWorld(plan.mill.tubs[2]);
                    ReefWorks.play(level, at, s.scale ? SoundContent.PUZZLE_SOLVED.get() : SoundContent.PUZZLE_WRONG.get(), 2f, 0.8f);
                    WRONG.remove(site);
                    if (s.scale) {
                        ReefWorks.refresh(level, site);
                    }
                    ReefData.get(level).setDirty();
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 9; k++) {
                for (int h = 0; h < (i == 1 ? 3 : 5); h++) {
                    ReefWorks.soak(level, site.toWorld(plan.mill.tubs[i].offset(k / 3 - 1, h, k % 3 - 1)), h < shown[i]);
                }
            }
        }
    }

    private static final int STEP = 5;

    /** The grate in front of the large gear: open when the scale has finished filling. */
    static boolean isWeighed(ReefSite site, ReefData.State s) {
        final int[] shown = SHOWN.get(site);
        return isDone(s) || (s.gears & 4) != 0 || s.scale && (shown == null || shown[3] == 0);
    }

    // --- Whole ---

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (plan.mill.drive == null) {
            return;
        }
        if (level.getGameTime() % STEP == 0 && ready(level, site, plan) && isBuilt(level, site, plan)) {
            tubs(level, site, plan, s, true);
        }
        if (!isDone(s) && ready(level, site, plan) && isBuilt(level, site, plan)) {
            drawDown(level, site, plan);
        }
    }

    /**
     * Without a bridge, the basin sucks in whatever passes above it: one cannot jump from island to island. The purple trails show it in
     * advance.
     */
    private static void drawDown(ServerLevel level, ReefSite site, ReefPlan plan) {
        final int floor = plan.mill.isles[0].getY();
        boolean near = false;
        for (ServerPlayer player : level.players()) {
            final Vec3 at = site.local(player.position());
            if (player.isSpectator() || Math.abs(at.x - plan.mill.isles[4].getX()) > 24 || Math.abs(at.z - plan.mill.isles[4].getZ()) > 24 || Math.abs(at.y - floor) > 14) {
                near |= player.isSpectator();
                continue;
            }
            near = true;
            final BlockPos under = BlockPos.containing(at.x, floor, at.z);
            if (!player.getAbilities().flying && !player.onGround() && at.y >= floor + 0.95 && at.y < floor + 9 && plan.mill.gaps.contains(under)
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
            for (int k = 0; k < 16; k++) {
                final BlockPos g = gaps.get(level.random.nextInt(gaps.size()));
                if (level.getBlockState(site.toWorld(g)).isAir()) {
                    final Vec3 at = site.point(g.getX() + level.random.nextDouble(), floor - 2.2, g.getZ() + level.random.nextDouble());
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, at.x, at.y, at.z, 0, 0, 5, 0, 1);
                    if (k % 2 == 0) {
                        level.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y + 2 + 4 * level.random.nextDouble(), at.z, 1, 0.1, 0.1, 0.1, 0);
                    }
                }
            }
        }
    }

    static void tickCarried(ServerLevel level) {
        carry(level);
    }

    private static boolean ready(ServerLevel level, ReefSite site, ReefPlan plan) {
        return !ReefRegrow.busy(site) && level.isLoaded(site.toWorld(plan.mill.drive)) && level.isLoaded(site.toWorld(plan.mill.roomMin)) && level.isLoaded(site.toWorld(plan.mill.roomMax))
                && level.isLoaded(site.toWorld(plan.mill.tubs[1])) && level.isLoaded(site.toWorld(plan.mill.prizes.get(2))) && level.isLoaded(site.toWorld(plan.mill.isles[8]));
    }

    static void refresh(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (plan.mill.drive == null || !ready(level, site, plan)) {
            return;
        }
        if (!isBuilt(level, site, plan)) {
            // zone built before 31 December 2026: its valves no longer do anything, the old door stays open
            if (!isDone(s)) {
                s.wheels = 7;
                ReefData.get(level).setDirty();
            }
            for (BlockPos p : plan.mill.oldGate) {
                final BlockPos pos = site.toWorld(p);
                if (level.getBlockState(pos).is(ReefDungeonContent.SLUICE.get()) || level.getBlockState(pos).is(ReefDungeonContent.GRILLE.get())) {
                    level.setBlock(pos, air(), ReefWorks.QUIET);
                }
            }
            return;
        }
        // a jar nobody carries any more (server stopped, player gone)
        for (int j = 0; j < 3; j++) {
            final int jug = j;
            if (s.jugs[j] < 0 && CARRIED.values().stream().noneMatch(c -> c.site().equals(site) && c.jug() == jug)) {
                home(s, j);
            }
        }
        gears(level, site, plan, s);
        weights(level, site, plan, s);
        bridges(level, site, plan, s);
        tubs(level, site, plan, s, false);
    }

    /** True if the click was for this zone. */
    static boolean use(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos p, ServerPlayer player) {
        final Plan mill = plan.mill;
        if (mill.drive == null || !isBuilt(level, site, plan)) {
            return false;
        }
        final int axle = mill.axles.indexOf(p), prize = mill.prizes.indexOf(p), lever = mill.levers.indexOf(p), tap = mill.taps.indexOf(p);
        if (axle >= 0) {
            mount(level, site, plan, s, axle);
        } else if (prize >= 0) {
            win(level, site, plan, s, prize);
        } else if (lever >= 0) {
            pull(level, site, plan, s, lever);
        } else if (tap >= 0) {
            tap(level, site, plan, s, tap);
        } else {
            return jugs(level, site, plan, s, p, player);
        }
        return true;
    }
}
