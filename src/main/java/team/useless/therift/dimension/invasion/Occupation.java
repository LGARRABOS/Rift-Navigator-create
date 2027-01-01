package team.useless.therift.dimension.invasion;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.FloraContent;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.village.Quarter;
import team.useless.therift.dimension.world.CrashIsland;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.mixin.StructureTemplateAccessor;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The decor of a captured quarter: the attacker's biome spreads over the ground and the walls from the graft, and recedes the same way. It only
 * replaces blocks still as the island placed them: nothing a player has built or put in a chest is touched.
 */
final class Occupation {
    private static final int TAKEN_PER_TICK = 30, FREED_PER_TICK = 40;
    /** No neighbour updates: a flower or a torch next to it would fall. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /**
     * @param was what the town has at this spot: anything else comes from a player, and stays
     * @param when order, from the graft outwards
     */
    private record Change(BlockPos pos, BlockState was, BlockState state, double when) {
    }

    /**
     * Quarters whose decor is changing at the moment; not saved: a capture cut short by a stop stays incomplete, with no harm
     * done.
     */
    private static final Map<String, Deque<Change>> GROWING = new HashMap<>();
    private static final Map<String, CompletableFuture<Map<BlockPos, BlockState>>> READING = new HashMap<>();

    private Occupation() {
    }

    static void clear() {
        GROWING.clear();
        READING.clear();
    }

    /** Reads the tiles of the quarter ahead, off the server thread (half a second per tile). */
    static void prepare(ServerLevel level, Quarter quarter) {
        final StructureTemplateManager manager = level.getStructureManager();
        READING.computeIfAbsent(quarter.id(), id -> CompletableFuture.supplyAsync(() -> read(manager, quarter), Util.backgroundExecutor()));
    }

    private static Map<BlockPos, BlockState> read(StructureTemplateManager manager, Quarter quarter) {
        final Map<BlockPos, BlockState> out = new HashMap<>();
        final BoundingBox box = quarter.box();
        final BlockPos origin = RiftWorld.ISLAND_ORIGIN;
        for (int i = (box.minX() - origin.getX()) / CrashIsland.TILE; i <= (box.maxX() - origin.getX()) / CrashIsland.TILE; i++) {
            for (int j = (box.minZ() - origin.getZ()) / CrashIsland.TILE; j <= (box.maxZ() - origin.getZ()) / CrashIsland.TILE; j++) {
                final StructureTemplate tile = CrashIsland.tileForGeneration(manager, i, j);
                if (tile == null) {
                    continue;
                }
                for (StructureTemplate.StructureBlockInfo block : ((StructureTemplateAccessor) tile).therift$palettes().getFirst().blocks()) {
                    final BlockPos pos = origin.offset(i * CrashIsland.TILE + block.pos().getX(), block.pos().getY(), j * CrashIsland.TILE + block.pos().getZ());
                    if (quarter.contains(pos)) {
                        out.put(pos, block.state());
                    }
                }
            }
        }
        return out;
    }

    /** The decor starts to grow as soon as the tiles are read. */
    static void take(ServerLevel level, Quarter quarter, InvasionData.Hold hold) {
        prepare(level, quarter);
        GROWING.put(quarter.id(), new ArrayDeque<>());
    }

    static void tick(ServerLevel level, InvasionData data) {
        GROWING.entrySet().removeIf(e -> {
            final InvasionData.Hold hold = data.held.get(e.getKey());
            final Quarter quarter = Quarter.byId(e.getKey());
            return hold == null || hold.freed || quarter == null || grown(level, data, quarter, hold, e.getValue());
        });
        data.held.entrySet().removeIf(e -> e.getValue().freed && restored(level, data, e.getKey(), e.getValue()));
    }

    private static boolean grown(ServerLevel level, InvasionData data, Quarter quarter, InvasionData.Hold hold, Deque<Change> left) {
        final CompletableFuture<Map<BlockPos, BlockState>> reading = READING.get(quarter.id());
        if (reading != null) {
            if (!reading.isDone()) {
                return false;
            }
            READING.remove(quarter.id());
            if (reading.isCompletedExceptionally()) {
                TheRift.LOGGER.error("Tuiles du quartier {} illisibles : decor inchange", quarter.id(), reading.exceptionNow());
                return true;
            }
            final Map<BlockPos, BlockState> tiles = new HashMap<>(reading.join());
            // the rebuilt town is taken and given back as it is now
            team.useless.therift.dimension.town.Town.overlay(level, quarter, tiles);
            left.addAll(plan(level, quarter, hold, tiles));
        }
        for (int i = 0; i < TAKEN_PER_TICK && !left.isEmpty(); i++) {
            final Change change = left.poll();
            if (!RiftWorld.here(level, change.pos)) {
                continue;
            }
            final BlockState now = level.getBlockState(change.pos);
            final boolean full = change.state.isCollisionShapeFullBlock(level, change.pos);
            if (!same(now, change.was) || (full ? someone(level, change.pos) : !change.state.canSurvive(level, change.pos))) {
                continue;
            }
            hold.originals.put(change.pos, now);
            level.setBlock(change.pos, change.state, QUIET);
            if (i == 0) {
                level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), change.pos.getX() + 0.5, change.pos.getY() + 0.9, change.pos.getZ() + 0.5, 4, 0.4, 0.3, 0.4, 0.02);
            }
        }
        data.setDirty();
        return left.isEmpty();
    }

    private static boolean same(BlockState now, BlockState was) {
        return now == was || was.isAir() && now.isAir();
    }

    /** Nothing grows through a player. */
    private static boolean someone(ServerLevel level, BlockPos pos) {
        final AABB box = new AABB(pos).inflate(0.3);
        return level.players().stream().anyMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(box));
    }

    /** What grows, from nearest the graft to farthest. */
    private static List<Change> plan(ServerLevel level, Quarter quarter, InvasionData.Hold hold, Map<BlockPos, BlockState> tiles) {
        final RandomSource random = RandomSource.create(hold.graft.asLong());
        final Attacker kind = hold.attacker;
        final BoundingBox seat = quarter.stronghold() == null ? null : quarter.stronghold().box();
        final List<Change> out = new ArrayList<>();
        final SimplexNoise noise = new SimplexNoise(random), patches = new SimplexNoise(random);
        final Map<Long, Integer> tops = new HashMap<>();
        tiles.forEach((pos, state) -> {
            if (!state.isAir() && !state.getCollisionShape(level, pos).isEmpty()) {
                tops.merge(column(pos.getX(), pos.getZ()), pos.getY(), Math::max);
            }
        });
        tiles.forEach((pos, state) -> {
            if (state.isAir() || !RiftWorld.here(level, pos) || level.getBlockState(pos) != state || state.hasBlockEntity()) {
                return;
            }
            final boolean core = seat != null && seat.isInside(pos), full = state.canOcclude() && state.isCollisionShapeFullBlock(level, pos);
            final BlockPos above = pos.above();
            // a roof of stairs and slabs: only the top, which nobody walks on
            final boolean roof = !full && pos.getY() > quarter.heart().getY() + 4 && (core || tops.get(column(pos.getX(), pos.getZ())) == pos.getY())
                    && (state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock);
            if (!full && !roof) {
                // the grass of the streets changes with the ground that carries it
                if (state.is(FloraContent.RIFT_SHORT_GRASS) || state.is(FloraContent.TALL_RIFT_GRASS)) {
                    final boolean top = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
                    out.add(new Change(pos, state, top ? Blocks.AIR.defaultBlockState() : kind.plant(random), Math.sqrt(pos.distSqr(hold.graft)) / 2 + 0.5));
                }
                return;
            }
            final double holes = noise.getValue(pos.getX() / 6.0, pos.getY() / 6.0, pos.getZ() / 6.0);
            final double patch = patches.getValue(pos.getX() / 11.0, pos.getY() / 11.0, pos.getZ() / 11.0), when = Math.sqrt(pos.distSqr(hold.graft)) / 2;
            final boolean floor = full && !level.getBlockState(above).canOcclude() && level.getBlockState(above).getCollisionShape(level, above).isEmpty();
            if (floor) {
                if (core || holes < 0.55) {
                    out.add(new Change(pos, state, (pos.getY() > quarter.heart().getY() + 2 ? kind.wall(random, patch) : kind.ground(random, patch)), when));
                    if (random.nextInt(3) == 0 && level.getBlockState(above).isAir() && quarter.contains(above) && above.distManhattan(hold.graft) > 2) {
                        out.add(new Change(above, level.getBlockState(above), kind.plant(random), when + 0.5));
                    }
                }
                return;
            }
            // facades are taken from the bottom; roofs, in patches
            final double height = Math.clamp((pos.getY() - quarter.heart().getY()) / 14.0, 0, 1);
            if (!core && holes > (roof ? -0.15 : 0.5 - 0.6 * height)) {
                return;
            }
            boolean seen = roof || !level.getBlockState(above).canOcclude();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                final BlockPos next = pos.relative(side);
                seen |= RiftWorld.here(level, next) && !level.getBlockState(next).canOcclude();
            }
            if (seen) {
                out.add(new Change(pos, state, kind.wall(random, patch), when));
            }
        });
        growths(level, quarter, hold, tiles, tops, random, out);
        out.sort(Comparator.comparingDouble(Change::when));
        return out;
    }

    private static long column(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    /** The large growths: a ring around the held building, then others on the roofs and against the walls, never in a passage. */
    private static void growths(ServerLevel level, Quarter quarter, InvasionData.Hold hold, Map<BlockPos, BlockState> tiles, Map<Long, Integer> tops, RandomSource random, List<Change> out) {
        final Attacker kind = hold.attacker;
        final List<BlockPos> kept = new ArrayList<>(quarter.useful());
        kept.addAll(quarter.gates());
        kept.addAll(quarter.arrivals());
        kept.add(quarter.heart());
        kept.add(hold.graft);
        final List<BlockPos> feet = new ArrayList<>();
        final Quarter.Stronghold seat = quarter.stronghold();
        if (seat != null) {
            kept.add(seat.door());
            final BoundingBox box = seat.box();
            final BlockPos middle = box.getCenter();
            final Integer top = tops.get(column(middle.getX(), middle.getZ()));
            final BlockPos crown = middle.atY((top == null ? box.maxY() : top) + 1);
            sprout(level, tiles, out, hold, kind, random, crown, Vec3.ZERO, 15, 2.3);
            feet.add(crown);
            final int turns = 20;
            for (int i = 0; i < turns; i++) {
                final double angle = Math.PI * 2 * i / turns;
                final int x = (int) Math.round(middle.getX() + Math.cos(angle) * (box.getXSpan() / 2.0 + 1.5)), z = (int) Math.round(middle.getZ() + Math.sin(angle) * (box.getZSpan() / 2.0 + 1.5));
                final Integer y = tops.get(column(x, z));
                final BlockPos foot = y == null ? null : new BlockPos(x, y + 1, z);
                if (foot == null || near(kept, foot, 5) || near(feet, foot, 6)) {
                    continue;
                }
                final Vec3 in = new Vec3(-Math.cos(angle), 0, -Math.sin(angle));
                sprout(level, tiles, out, hold, kind, random, foot, in, Math.max(10, box.maxY() + 7 - foot.getY() + random.nextInt(5)), 1.7);
                feet.add(foot);
            }
        }
        final List<BlockPos> places = new ArrayList<>();
        tops.forEach((column, y) -> places.add(new BlockPos(BlockPos.getX(column), y + 1, BlockPos.getZ(column))));
        places.sort(Comparator.comparingLong(BlockPos::asLong));
        Util.shuffle(places, random);
        for (BlockPos foot : places) {
            if (near(feet, foot, 9) || seat != null && seat.box().inflatedBy(4).isInside(foot)) {
                continue;
            }
            final boolean roof = foot.getY() > quarter.heart().getY() + 5;
            if (!roof && (near(kept, foot, 5) || !corner(tops, foot))) {
                continue;
            }
            final double angle = random.nextDouble() * Math.PI * 2;
            sprout(level, tiles, out, hold, kind, random, foot, new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(roof ? 0.5 : 0.3), roof ? 6 + random.nextInt(6) : 7 + random.nextInt(5), roof ? 1.1 : 0.7);
            feet.add(foot);
        }
    }

    private static boolean near(List<BlockPos> places, BlockPos pos, int reach) {
        return places.stream().anyMatch(p -> Mth.square(p.getX() - pos.getX()) + Mth.square(p.getZ() - pos.getZ()) < reach * reach);
    }

    /** Against a wall, with three free cells on the other side: there is always a way through. */
    private static boolean corner(Map<Long, Integer> tops, BlockPos foot) {
        for (Direction wall : Direction.Plane.HORIZONTAL) {
            final Integer behind = tops.get(column(foot.getX() + wall.getStepX(), foot.getZ() + wall.getStepZ()));
            if (behind == null || behind < foot.getY() + 2) {
                continue;
            }
            boolean open = true;
            for (int i = 1; i <= 3; i++) {
                final Integer y = tops.get(column(foot.getX() - wall.getStepX() * i, foot.getZ() - wall.getStepZ() * i));
                open &= y != null && Math.abs(y + 1 - foot.getY()) <= 1;
            }
            if (open) {
                return true;
            }
        }
        return false;
    }

    private static void sprout(ServerLevel level, Map<BlockPos, BlockState> tiles, List<Change> out, InvasionData.Hold hold, Attacker kind, RandomSource random, BlockPos foot, Vec3 towards, int height, double thick) {
        final double start = Math.sqrt(foot.distSqr(hold.graft)) / 2;
        int i = 0;
        for (Map.Entry<BlockPos, BlockState> e : Growths.grow(kind, random, foot, towards, height, thick).entrySet()) {
            final BlockPos pos = e.getKey();
            i++;
            if (!tiles.containsKey(pos) && RiftWorld.here(level, pos) && level.getBlockState(pos).isAir()) {
                out.add(new Change(pos, level.getBlockState(pos), e.getValue(), start + 1 + i * 0.02));
            }
        }
    }

    /** Gives back a few blocks, from farthest to nearest; true when everything is given back. */
    private static boolean restored(ServerLevel level, InvasionData data, String id, InvasionData.Hold hold) {
        int done = 0;
        while (!hold.originals.isEmpty() && done < FREED_PER_TICK) {
            final Map.Entry<BlockPos, BlockState> last = hold.originals.lastEntry();
            final BlockPos pos = last.getKey();
            if (!RiftWorld.here(level, pos)) {
                // nobody here: the rest can wait
                return false;
            }
            hold.originals.pollLastEntry();
            final BlockState now = level.getBlockState(pos);
            if (Attacker.isGrowth(now) || now.isAir() && !last.getValue().isAir()) {
                level.setBlock(pos, last.getValue().isAir() ? Blocks.AIR.defaultBlockState() : last.getValue(), QUIET);
                if (done == 0) {
                    level.sendParticles(ParticleContent.TEMPLE_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 3, 0.4, 0.3, 0.4, 0.02);
                }
            }
            done++;
            data.setDirty();
        }
        if (hold.originals.isEmpty()) {
            TheRift.LOGGER.info("Quartier {} rendu au village", id);
            data.setDirty();
            return true;
        }
        return false;
    }
}
