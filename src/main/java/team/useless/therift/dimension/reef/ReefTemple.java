package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.ReefDungeonContent.CogSize;
import team.useless.therift.dimension.content.ReefDungeonContent.GearBlock;
import team.useless.therift.dimension.content.ReefDungeonContent.GearEntity;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.HermitBoss;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Temple of the lake, compulsory passage between two wings (the team, 1 January 2027): each great valve uncovers a floor, whose gear wall links a wheel
 * that turns (A) to one that waits (B). Only the right cogwheels on the right axles link them; the next wing then opens, and the last floor drives the
 * great water wheel that empties the arena. The cogwheels are dropped by the creatures of the dungeon ({@link #drops}).
 */
final class ReefTemple {
    /** Radius, in blocks, of the driving wheel and of the one to drive. */
    private static final int END = 2;
    /** Two wheels mesh when their centres are this close to the sum of their radii; any nearer, they do not fit. */
    private static final double TOUCH = 0.3;

    /**
     * Gear wall of a floor. {@code axles}: place along the wall (to the right of whoever looks at it), height, and radius of the wheel it takes in the
     * solution (0: decoy). {@code wanted}: turn that B must take (1, the same as A; 2, the opposite; 0, any).
     */
    record Floor(int y, int plane, boolean ground, int width, int[] a, int[] b, int wanted, int[][] axles) {
        /** @param depth 0, the plane of the wheels; -1, the wall; 1 and more, in front */
        BlockPos at(int u, int h, int depth) {
            return ground ? new BlockPos(width / 2 - u, y + h, plane - depth) : new BlockPos(depth - plane, y + h, width / 2 - u);
        }

        Direction face() {
            return ground ? Direction.NORTH : Direction.EAST;
        }

        /** Place along the wall of this cell. */
        int along(BlockPos p) {
            return width / 2 - (ground ? p.getX() : p.getZ());
        }

        int depth(BlockPos p) {
            return ground ? plane - p.getZ() : p.getX() + plane;
        }

        int size() {
            return axles.length + 2;
        }

        int[] part(int i) {
            return i == 0 ? a : i == 1 ? b : axles[i - 2];
        }
    }

    /** From top to bottom, in the order in which the lake uncovers them. Each has a single answer: see the solver notes in the dungeon's documentation. */
    static final Floor[] FLOORS = {
            new Floor(ReefDungeon.FLOOR + 45, 5, false, 13, new int[]{2, 3}, new int[]{10, 3}, 0, new int[][]{{6, 6, 3}, {10, 6, 0}}),
            new Floor(ReefDungeon.FLOOR + 30, 6, false, 17, new int[]{2, 3}, new int[]{14, 3}, 0, new int[][]{{6, 6, 3}, {10, 3, 2}, {7, 2, 0}, {12, 6, 0}}),
            new Floor(ReefDungeon.FLOOR + 15, 8, false, 21, new int[]{3, 3}, new int[]{14, 7}, 1, new int[][]{{7, 6, 3}, {11, 3, 2}, {14, 4, 1}, {11, 6, 0}, {17, 4, 0}}),
            new Floor(ReefDungeon.FLOOR + 1, 11, true, 27, new int[]{3, 4}, new int[]{17, 9}, 2,
                    new int[][]{{7, 3, 2}, {10, 2, 1}, {12, 2, 1}, {13, 6, 3}, {16, 4, 0}, {22, 6, 0}, {9, 5, 0}})};
    /** Hub of the great water wheel, on the lake bed, in line with the last B. */
    static final BlockPos WHEEL = new BlockPos(FLOORS[3].at(FLOORS[3].b()[0], 0, 0).getX(), FLOORS[3].y() + FLOORS[3].b()[1], 33);
    static final int WHEEL_SIZE = 10;

    private ReefTemple() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(ReefTemple::drops);
    }

    static BlockState metal() {
        return ReefDungeonContent.BRONZE.get().defaultBlockState();
    }

    static BlockState axle(Floor f, int size) {
        return ReefDungeonContent.GEAR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, f.face()).setValue(GearBlock.SIZE, size).setValue(GearBlock.SPIN, 0);
    }

    /** False in a dungeon built before the gears, or whose temple is not loaded. */
    static boolean isBuilt(ServerLevel level, ReefSite site) {
        final Floor f = FLOORS[3];
        final BlockPos pos = site.toWorld(f.at(f.a()[0], f.a()[1], 0));
        return level.isLoaded(pos) && level.getBlockState(pos).is(ReefDungeonContent.GEAR.get());
    }

    static boolean isDone(ReefData.State s, int floor) {
        return (s.floors >> floor & 1) != 0;
    }

    /** The floor is uncovered, and the one above drives it. */
    private static boolean isOpen(ReefData.State s, int floor) {
        return !s.defeated && s.water <= ReefDungeon.WATER[floor + 1] && (floor == 0 || isDone(s, floor - 1));
    }

    private static boolean isPowered(ReefData.State s, int floor) {
        return isDone(s, floor) || isOpen(s, floor);
    }

    // --- Cogwheels placed, two bits per axle ---

    private static int placed(ReefData.State s, int floor, int axle) {
        return s.cogs[floor] >> 2 * axle & 3;
    }

    private static void place(ReefData.State s, int floor, int axle, int size) {
        s.cogs[floor] = s.cogs[floor] & ~(3 << 2 * axle) | size << 2 * axle;
    }

    /** This floor is solved: its wall shows the answer, whatever was on it. */
    static void complete(ReefData.State s, int floor) {
        s.floors |= 1 << floor;
        for (int i = 0; i < FLOORS[floor].axles().length; i++) {
            place(s, floor, i, FLOORS[floor].axles()[i][2]);
        }
    }

    // --- What turns ---

    /** Turn of each wheel (see {@link GearBlock#SPIN}) and its angle at world time 0, so that the teeth fall into the gaps. */
    private record Train(int[] spin, float[] phase, boolean jammed) {
        boolean solves(Floor f) {
            return !jammed && spin[1] != 0 && (f.wanted() == 0 || spin[1] == f.wanted());
        }
    }

    private static int radius(Floor f, ReefData.State s, int floor, int part) {
        return part < 2 ? END : placed(s, floor, part - 2);
    }

    private static Train train(ReefData.State s, int floor) {
        final Floor f = FLOORS[floor];
        final int n = f.size();
        final int[] turn = new int[n], spin = new int[n];
        final float[] phase = new float[n];
        boolean jammed = false;
        for (int root = 0; root < n; root++) {
            if (turn[root] != 0 || radius(f, s, floor, root) == 0) {
                continue;
            }
            turn[root] = 1;
            boolean stuck = false;
            final List<Integer> all = new ArrayList<>();
            final ArrayDeque<Integer> todo = new ArrayDeque<>(List.of(root));
            while (!todo.isEmpty()) {
                final int i = todo.poll(), ri = radius(f, s, floor, i);
                all.add(i);
                for (int j = 0; j < n; j++) {
                    final int rj = radius(f, s, floor, j), du = f.part(j)[0] - f.part(i)[0], dh = f.part(j)[1] - f.part(i)[1];
                    if (j == i || rj == 0 || Math.abs(Math.hypot(du, dh) - ri - rj) > TOUCH) {
                        continue;
                    }
                    if (turn[j] == 0) {
                        turn[j] = 3 - turn[i];
                        final double p = Math.toDegrees(Math.atan2(dh, du));
                        phase[j] = (float) ((p + 180 - (double) ri / rj * (phase[i] - p) + 180.0 / (8 * rj)) % 360);
                        todo.add(j);
                    } else {
                        stuck |= turn[j] == turn[i];
                    }
                }
            }
            if (root == 0 && isPowered(s, floor)) {
                jammed = stuck;
                for (int i : all) {
                    spin[i] = stuck ? 3 : turn[i];
                }
            }
        }
        return new Train(spin, phase, jammed);
    }

    /** Wheels, shafts and the great water wheel brought back in line with the state. */
    static void refresh(ServerLevel level, ReefSite site, ReefData.State s) {
        if (!isBuilt(level, site)) {
            return;
        }
        for (int t = 0; t < 4; t++) {
            final Floor f = FLOORS[t];
            final Train train = train(s, t);
            for (int i = 0; i < f.size(); i++) {
                show(level, site.toWorld(f.at(f.part(i)[0], f.part(i)[1], 0)), radius(f, s, t, i), train.spin[i], train.phase[i]);
            }
            for (int h = 0; h < 13; h++) {
                for (int i = 0; i < 2; i++) {
                    final BlockPos p = f.at(f.part(i)[0], h, -1);
                    show(level, site.toWorld(p), 4, train.spin[i], 0);
                }
            }
        }
        final BlockPos hub = site.toWorld(WHEEL);
        if (level.isLoaded(hub) && level.getBlockState(hub).is(ReefDungeonContent.WHEEL.get())) {
            final BlockState old = level.getBlockState(hub), wanted = old.setValue(ReefDungeonContent.WheelBlock.TURNING, isDone(s, 3) && !ReefScene.holds(site, ReefScene.WHEEL))
                    .setValue(ReefDungeonContent.WheelBlock.POWER, 2);
            if (old != wanted) {
                level.setBlock(hub, wanted, ReefWorks.QUIET);
            }
        }
    }

    private static void show(ServerLevel level, BlockPos pos, int size, int spin, float phase) {
        final BlockState old = level.isLoaded(pos) ? level.getBlockState(pos) : null;
        if (old == null || !old.is(ReefDungeonContent.GEAR.get()) || (size == 4) != (old.getValue(GearBlock.SIZE) == 4)) {
            return;
        }
        final BlockState wanted = old.setValue(GearBlock.SIZE, size).setValue(GearBlock.SPIN, spin);
        final boolean moved = level.getBlockEntity(pos) instanceof GearEntity gear && gear.setPhase(phase);
        if (old != wanted) {
            level.setBlock(pos, wanted, ReefWorks.QUIET);
        }
        if (moved) {
            level.sendBlockUpdated(pos, wanted, wanted, ReefWorks.QUIET);
        }
    }

    static void tick(ServerLevel level, ReefSite site, ReefData.State s) {
        if (level.getGameTime() % 40 != 0 || s.defeated) {
            return;
        }
        final Floor f = FLOORS[3];
        if ((s.floors != 15 || s.arena != 0) && level.isLoaded(site.toWorld(f.at(f.a()[0], f.a()[1], 0))) && !isBuilt(level, site) && !ReefRegrow.busy(site)) {
            s.floors = 15; // dungeon built before the gears: the lake alone opens everything, as it used to
            s.arena = 0;
            ReefData.get(level).setDirty();
            return;
        }
        for (int t = 0; t < 4; t++) {
            if (isOpen(s, t) && !isDone(s, t)) {
                final Vec3 at = Vec3.atCenterOf(site.toWorld(FLOORS[t].at(FLOORS[t].a()[0], FLOORS[t].a()[1], 0)));
                level.playSound(null, at.x, at.y, at.z, SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 0.5f, 0.5f);
            }
        }
    }

    // --- Clicks ---

    /** True if the click was for a gear wall; {@code p}: cell clicked, an axle or the wall behind the wheels. */
    static boolean use(ServerLevel level, ReefSite site, ReefData.State s, BlockPos p, ServerPlayer player) {
        for (int t = 0; t < 4; t++) {
            final Floor f = FLOORS[t];
            final int u = f.along(p), h = p.getY() - f.y(), depth = f.depth(p);
            if (h < 0 || h > 13 || u < 0 || u >= f.width() || depth != 0 && depth != -1) {
                continue;
            }
            final BlockPos pos = site.toWorld(p);
            final ItemStack held = player.getMainHandItem();
            final int size = CogSize.of(held);
            // the wheel under the cursor, otherwise the nearest bare axle
            int wheel = -1, axle = -1;
            double near = 1.5;
            for (int i = 0; i < f.size(); i++) {
                final int[] part = f.part(i);
                final double far = Math.hypot(part[0] - u, part[1] - h);
                final int r = radius(f, s, t, i);
                if (r > 0 && far <= r) {
                    wheel = i;
                } else if (r == 0 && far < near) {
                    near = far;
                    axle = i;
                }
            }
            if (size == 0 && wheel < 2) {
                if (wheel < 0 && depth != 0) {
                    return false;
                }
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.5f, 1.3f);
                return true;
            }
            if (!isOpen(s, t) || isDone(s, t)) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 0.8f);
                return true;
            }
            if (wheel >= 2) {
                take(level, site, s, t, wheel - 2, player);
            } else if (axle >= 2 && fits(f, s, t, axle, size)) {
                place(s, t, axle - 2, size);
                if (!player.isCreative()) {
                    held.shrink(1);
                }
                turned(level, site, s, t, axle);
            } else {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 1f);
            }
            return true;
        }
        return false;
    }

    private static boolean fits(Floor f, ReefData.State s, int t, int axle, int size) {
        for (int i = 0; i < f.size(); i++) {
            final int r = radius(f, s, t, i);
            if (i != axle && r > 0 && Math.hypot(f.part(i)[0] - f.part(axle)[0], f.part(i)[1] - f.part(axle)[1]) < r + size - TOUCH) {
                return false;
            }
        }
        return true;
    }

    private static void take(ServerLevel level, ReefSite site, ReefData.State s, int t, int axle, ServerPlayer player) {
        final ItemStack cog = CogSize.stack(placed(s, t, axle));
        place(s, t, axle, 0);
        if (!player.isCreative() && !player.getInventory().add(cog)) {
            player.drop(cog, false);
        }
        ReefData.get(level).setDirty();
        ReefWorks.play(level, site.toWorld(FLOORS[t].at(FLOORS[t].axles()[axle][0], FLOORS[t].axles()[axle][1], 0)), SoundContent.PUZZLE_TURN.get(), 1f, 1.3f);
        if (train(s, t).solves(FLOORS[t])) { // the one taken back was jamming the rest
            solve(level, site, s, t);
            return;
        }
        refresh(level, site, s);
    }

    /** A wheel has just been placed: everything moves, jams, or opens. */
    private static void turned(ServerLevel level, ReefSite site, ReefData.State s, int t, int part) {
        final Floor f = FLOORS[t];
        final Train train = train(s, t);
        final BlockPos pos = site.toWorld(f.at(f.part(part)[0], f.part(part)[1], 0)), goal = site.toWorld(f.at(f.b()[0], f.b()[1], 0));
        ReefData.get(level).setDirty();
        ReefWorks.play(level, pos, SoundContent.PUZZLE_TURN.get(), 1.5f, 0.9f);
        if (train.solves(f)) {
            solve(level, site, s, t);
            return;
        }
        refresh(level, site, s);
        if (train.jammed && train.spin[part] == 3) {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 1.5f, 0.6f);
            final Vec3 at = Vec3.atCenterOf(pos);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 20, 0.6, 0.6, 0.6, 0.2);
        } else if (train.spin[1] != 0) {
            ReefWorks.play(level, goal, SoundContent.PUZZLE_WRONG.get(), 2f, 1f); // it turns, but the wrong way
        } else if (train.spin[part] != 0) {
            ReefWorks.play(level, pos, SoundContent.PUZZLE_NOTE_1.get(), 1.5f, 0.8f + 0.15f * (int) java.util.Arrays.stream(train.spin).filter(k -> k != 0).count());
        }
    }

    /** A is linked to B: the next wing opens, or the great wheel starts. */
    static void solve(ServerLevel level, ReefSite site, ReefData.State s, int t) {
        final Floor f = FLOORS[t];
        // what is on the wall stays as the player left it, unless a command solves it
        if (!train(s, t).solves(f)) {
            complete(s, t);
        }
        s.floors |= 1 << t;
        s.luck = 0;
        ReefData.get(level).setDirty();
        final BlockPos goal = site.toWorld(f.at(f.b()[0], f.b()[1], 0));
        ReefWorks.play(level, goal, SoundContent.PUZZLE_SOLVED.get(), 2.5f, 1f);
        final Vec3 at = Vec3.atCenterOf(goal);
        level.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y, at.z, 40, 1.2, 1.2, 1.2, 0.2);
        if (t < 3) {
            ReefScene.floor(level, site, t);
        } else {
            toll(level, site);
            ReefScene.wheel(level, site);
        }
        ReefWorks.refresh(level, site);
        team.useless.therift.TheRift.LOGGER.info("Donjon des recifs {} {} : engrenages de l'etage {} relies", site.cx(), site.cz(), t + 1);
    }

    // --- Cogwheels dropped by the creatures ---

    /** Chance of a missing cogwheel, what each failure adds, share given to the current floor, chance of one too many. */
    private static final float CHANCE = 0.2f, MORE = 0.1f, CURRENT = 0.7f, EXTRA = 0.04f;

    private static void drops(LivingDropsEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || !RiftWorld.isRift(level) || !event.isRecentlyHit() || !(event.getEntity() instanceof Enemy)
                || event.getEntity() instanceof HermitBoss) {
            return;
        }
        final ReefSite site = ReefSite.at(event.getEntity().getBlockX(), event.getEntity().getBlockZ());
        if (site == null) {
            return;
        }
        final ReefData data = ReefData.get(level);
        final ReefData.State s = data.of(site);
        if (s.defeated || s.floors == 15) {
            return;
        }
        final int size = draw(level, site, s);
        data.setDirty();
        if (size > 0) {
            final Vec3 at = event.getEntity().position();
            event.getDrops().add(new ItemEntity(level, at.x, at.y + 0.3, at.z, CogSize.stack(size)));
        }
    }

    /** Cogwheels still missing by size: those of the solution, minus those on the wall and those the players carry. */
    private static int draw(ServerLevel level, ReefSite site, ReefData.State s) {
        final int[] owned = new int[4];
        for (ServerPlayer player : level.players()) {
            if (site.equals(ReefSite.at(player.getBlockX(), player.getBlockZ()))) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    final ItemStack stack = player.getInventory().getItem(i);
                    owned[CogSize.of(stack)] += stack.getCount();
                }
            }
        }
        int current = Integer.numberOfTrailingZeros(~s.floors);
        final List<Integer> now = new ArrayList<>(), later = new ArrayList<>();
        for (int t = current; t < 4; t++) {
            final int[] need = new int[4];
            for (int i = 0; i < FLOORS[t].axles().length; i++) {
                need[FLOORS[t].axles()[i][2]]++;
                need[placed(s, t, i)]--;
            }
            for (int size = 1; size < 4; size++) {
                final int used = Math.clamp(need[size], 0, owned[size]);
                owned[size] -= used;
                for (int k = used; k < need[size]; k++) {
                    (t == current ? now : later).add(size);
                }
            }
        }
        final var random = level.random;
        if (now.isEmpty() && later.isEmpty() || random.nextFloat() >= (now.isEmpty() ? CHANCE / 2 : CHANCE + MORE * s.luck)) {
            s.luck = now.isEmpty() ? 0 : s.luck + 1;
            return random.nextFloat() < EXTRA ? 1 + random.nextInt(3) : 0;
        }
        final List<Integer> from = now.isEmpty() || !later.isEmpty() && random.nextFloat() >= CURRENT ? later : now;
        if (from == now) {
            s.luck = 0;
        }
        return from.get(random.nextInt(from.size()));
    }

    // --- The bell ---

    static void toll(ServerLevel level, ReefSite site) {
        final Vec3 at = site.point(0, ReefDungeon.BELFRY + 5.5, 0);
        level.playSound(null, at.x, at.y, at.z, SoundContent.TIDE_BELL.get(), SoundSource.BLOCKS, 8f, 0.6f);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 40, 1.8, 0.8, 1.8, 0.06);
    }
}
