package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.WorkshopContent;
import team.useless.therift.dimension.content.WorkshopContent.CoilState;
import team.useless.therift.dimension.entity.BarkGolem;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.entity.SylvanGuardian;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Forgotten workshop under the crypts (asked by the team on 25 December 2026): arena of the optional rematch against a second Sylvan
 * Guardian, an abandoned machine that is reactivated. The tomb's recumbent effigy opens after the first victory ({@link DungeonTomb}),
 * a staircase goes down, a lever restarts the machine. Eight coils surround the room: they recharge the guardian (they must be cut),
 * then serve to break it (a golem's energy relights one, and it must be made to charge into it).
 */
public final class CryptArena {
    public static final int X = 146, Z = 20, FLOOR = 7;
    public static final int RADIUS = 24, COILS = 8;
    /** Stairwell (9 x 9 inside) and corridor. */
    private static final int WELL_X = 106, WELL_Z = 13, LANDING = 37;
    private static final BlockPos LEVER = new BlockPos(X - 19, FLOOR + 2, Z);
    /** Height of a coil. */
    static final int TOP = 11;
    /** Lower corner of the mine's gate, 3 x 4 blocks, in the staircase wall: it opens at the end of the rematch. */
    private static final BlockPos MINE_DOOR = new BlockPos(WELL_X - 1, FLOOR + 4, WELL_Z + 6);
    private static final int CONFIRM_TICKS = 200;

    /** Fights under way, and rooms already closed. */
    private static final Set<DungeonSite> RUNNING = new HashSet<>(), LOCKED = new HashSet<>();
    @Nullable
    private static UUID warned;
    private static long warnedAt;

    private CryptArena() {
    }

    // --- Plan ---

    /** Corner (smallest x, smallest z) of coil {@code i}, two blocks per side, at floor level. */
    static BlockPos coil(int i) {
        final double a = (i + 0.5) * Math.PI / 4;
        return new BlockPos((int) Math.round(X - 0.5 + 16 * Math.cos(a)), FLOOR + 1, (int) Math.round(Z - 0.5 + 16 * Math.sin(a)));
    }

    /** Electrifiable slab (0 to 7) under this cell, or -1: between two copper lines, away from the middle. */
    private static int sector(int x, int z) {
        final double d = Math.hypot(x - X, z - Z);
        return d < 5.5 || d > RADIUS ? -1 : Math.floorMod((int) Math.floor(Math.atan2(z - Z, x - X) / (Math.PI / 4) - 0.5), COILS);
    }

    private static boolean line(int x, int z) {
        final double d = Math.hypot(x - X, z - Z), a = Math.atan2(z - Z, x - X) / (Math.PI / 4) - 0.5;
        return d > 5 && d < 16 && Math.abs(a - Math.round(a)) * Math.PI / 4 * d < 0.75;
    }

    static BlockState stair() {
        return ForestDungeon.b("forest_dungeon_tile_stairs");
    }

    static void draw(ForestDungeon d) {
        final BlockState air = Blocks.AIR.defaultBlockState(), plate = WorkshopContent.PLATE.get().defaultBlockState(), conduit = WorkshopContent.CONDUIT.get().defaultBlockState();
        // stairwell: a solid block in which straight flights and their landings are dug
        for (int x = WELL_X - 1; x <= WELL_X + 9; x++) {
            for (int z = WELL_Z - 1; z <= WELL_Z + 9; z++) {
                for (int y = FLOOR; y < LANDING + 3; y++) {
                    d.plan.set(x, y, z, d.wall());
                }
            }
        }
        // first flight: under the effigy, towards decreasing x; its first two steps are placed when it opens
        for (int k = 0; k < 4; k++) {
            for (int w = 0; w < 3; w++) {
                final int x = WELL_X + 6 - k, y = LANDING + 4 - k, z = WELL_Z + w;
                if (y < LANDING + 3) {
                    d.fill(x, y + 1, z, x, LANDING + 2, z, air);
                    d.plan.set(x, y, z, stair().setValue(StairBlock.FACING, Direction.EAST));
                }
            }
        }
        final int[][] corners = {{0, 0}, {0, 6}, {6, 6}, {6, 0}};
        int y = LANDING;
        for (int side = 0; ; side++) {
            final int[] from = corners[side % 4], to = corners[(side + 1) % 4];
            final int x0 = WELL_X + from[0], z0 = WELL_Z + from[1];
            // at least three free blocks under the room's paving
            d.fill(x0, y + 1, z0, x0 + 2, Math.min(y + 4, LANDING + 3), z0 + 2, air);
            d.fill(x0, y, z0, x0 + 2, y, z0 + 2, d.tiles);
            d.plan.set(from[0] == 0 ? WELL_X - 1 : WELL_X + 9, y + 2, z0 + 1, d.lamp);
            d.plan.set(x0 + 1, y + 2, from[1] == 0 ? WELL_Z - 1 : WELL_Z + 9, d.lamp);
            if (y == FLOOR) {
                break;
            }
            final int dx = Integer.signum(to[0] - from[0]), dz = Integer.signum(to[1] - from[1]);
            for (int k = 0; k < 3; k++) {
                for (int w = 0; w < 3; w++) {
                    final int x = dx != 0 ? x0 + (dx > 0 ? 3 + k : -1 - k) : x0 + w, z = dz != 0 ? z0 + (dz > 0 ? 3 + k : -1 - k) : z0 + w;
                    d.fill(x, y - k + 1, z, x, Math.min(y - k + 4, LANDING + 3), z, air);
                    d.plan.set(x, y - k, z, stair().setValue(StairBlock.FACING, Direction.getNearest(-dx, 0, -dz)));
                }
            }
            y -= 3;
        }
        hall(d, plate, conduit, air);
        // corridor and gate
        for (int x = WELL_X + 9; x <= X - RADIUS + 1; x++) {
            final int half = x < WELL_X + 11 ? 1 : 2;
            for (int z = Z - half - 1; z <= Z + half + 1; z++) {
                for (int h = FLOOR; h <= FLOOR + 6; h++) {
                    final boolean edge = Math.abs(z - Z) > half || h == FLOOR + 6;
                    if (h == FLOOR) {
                        d.plan.set(x, h, z, z == Z ? conduit : d.tiles);
                    } else if (!edge) {
                        d.plan.set(x, h, z, air);
                    } else if (Math.hypot(x - X, z - Z) > RADIUS) {
                        d.plan.set(x, h, z, h == FLOOR + 3 && x % 3 == 0 ? d.lamp : x % 3 == 1 ? plate : d.wall());
                    }
                }
            }
        }
        // lectern
        d.plan.set(LEVER.getX(), LEVER.getY() - 1, LEVER.getZ(), WorkshopContent.LEVER_DESK.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        d.plan.set(LEVER.getX(), LEVER.getY(), LEVER.getZ(), WorkshopContent.REACTIVATION_LEVER.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        for (int i = 0; i < COILS; i++) {
            final BlockPos c = coil(i);
            for (int h = 0; h < TOP; h++) {
                final BlockState state = (h == 0 ? WorkshopContent.COIL_BASE : h == 1 ? WorkshopContent.COIL_SWITCH : h % 4 == 2 && h < TOP - 1 ? WorkshopContent.COIL_COLLAR
                        : h == TOP - 1 ? WorkshopContent.COIL_CROWN : WorkshopContent.COIL_WINDING).get().defaultBlockState();
                for (int k = 0; k < 4; k++) {
                    d.plan.set(c.getX() + (k & 1), c.getY() + h, c.getZ() + (k >> 1), state.setValue(WorkshopContent.CORNER, WorkshopContent.Corner.of((k & 1) == 1, k > 1)));
                }
            }
        }
        // wrecks and scrap against the wall
        for (int i = 0; i < 26; i++) {
            final double a = d.random.nextDouble() * Math.PI * 2, r = RADIUS - 1.2 - d.random.nextDouble() * 1.5;
            final int x = (int) Math.round(X + r * Math.cos(a)), z = (int) Math.round(Z + r * Math.sin(a));
            if (x < X - 18 && Math.abs(z - Z) < 5 || !d.plan.air(x, FLOOR + 1, z)) {
                continue;
            }
            d.plan.set(x, FLOOR + 1, z, i % 3 == 1 ? d.cobble : plate);
            if (i % 4 == 0) {
                d.plan.set(x, FLOOR + 2, z, i % 8 == 0 ? gateBlock() : WorkshopContent.ANTENNA.get().defaultBlockState());
            }
        }
        for (int h : new int[]{FLOOR + 7, FLOOR + 13}) {
            d.gear(X + RADIUS - 1, h, Z, Direction.EAST);
            d.gear(X, h, Z + RADIUS - 1, Direction.SOUTH);
            d.gear(X, h, Z - RADIUS + 1, Direction.NORTH);
        }
    }

    /**
     * Mine, on the second-to-last landing of the hidden staircase. The library is behind the first guardian's arena ({@link ForestDungeon#LIBRARY_DOOR}).
     */
    static void rooms(ForestDungeon d) {
        new ForestRooms(d).build(ForestRooms.Room.MINE, 78, 3, 102, 27, FLOOR + 4, 12, List.of(new ForestRooms.Door(102, WELL_Z + 7, -1, 0)));
        d.patina(78, 3, 102, 27, FLOOR + 4, 12);
        d.chest(78, 3, 102, 27, FLOOR + 4);
    }

    /**
     * Passages (the mine's gate lets you see the veins, without blocking the staircase) three blocks wide between the last two landings and their rooms, cut
     * after the staircase.
     */
    static void passages(ForestDungeon d) {
        passage(d, 103, WELL_Z + 6, WELL_X - 1, WELL_Z + 8, FLOOR + 3, true);
        for (int i = 0; i < 12; i++) {
            d.plan.set(MINE_DOOR.getX(), MINE_DOOR.getY() + i / 3, MINE_DOOR.getZ() + i % 3, gateBlock());
        }
    }

    private static void passage(ForestDungeon d, int x0, int z0, int x1, int z1, int floor, boolean alongX) {
        for (int x = alongX ? x0 : x0 - 1; x <= (alongX ? x1 : x1 + 1); x++) {
            for (int z = alongX ? z0 - 1 : z0; z <= (alongX ? z1 + 1 : z1); z++) {
                final boolean in = x >= x0 && x <= x1 && z >= z0 && z <= z1, middle = alongX ? z == z0 + 1 : x == x0 + 1;
                final int step = alongX ? x - x0 : z - z0;
                for (int h = 0; h <= 5; h++) {
                    d.plan.set(x, floor + h, z, h == 0 ? d.tiles : in && h < 5 ? Blocks.AIR.defaultBlockState()
                            : in && middle && step == 1 || !in && h == 3 && step == 3 ? d.lamp : h == 5 ? d.tiles : d.wall());
                }
            }
        }
    }

    private static void hall(ForestDungeon d, BlockState plate, BlockState conduit, BlockState air) {
        final BlockState grate = gateBlock();
        for (int x = X - RADIUS - 2; x <= X + RADIUS + 2; x++) {
            for (int z = Z - RADIUS - 2; z <= Z + RADIUS + 2; z++) {
                final double r = Math.hypot(x - X, z - Z);
                if (r > RADIUS + 1.6) {
                    continue;
                }
                d.fill(x, FLOOR - 2, z, x, FLOOR - 1, z, d.slate);
                final int spot = (int) Math.floor((Math.atan2(z - Z, x - X) + Math.PI) * r / 3);
                final boolean ring = Math.abs(r - 9) < 0.6 || Math.abs(r - 19.5) < 0.6;
                d.plan.set(x, FLOOR, z, r > RADIUS - 1 ? d.tiles : line(x, z) || Math.abs(r - 5) < 0.6 ? conduit : r < 4.5 ? grate
                        : ring && spot % 3 == 0 ? d.lamp : ring ? d.smooth : d.random.nextInt(14) == 0 ? plate : d.ground());
                if (r < 4.5) {
                    d.plan.set(x, FLOOR - 1, z, d.lamp);
                }
                final int ceiling = FLOOR + 15 + (int) Math.round(6 * Math.sqrt(Math.max(0, 1 - r * r / (RADIUS * RADIUS))));
                // copper ribs in line with the coils, from floor to vault
                final double a = Math.atan2(z - Z, x - X) / (Math.PI / 4) - 0.5;
                final boolean rib = Math.abs(a - Math.round(a)) * Math.PI / 4 * r < 1.1;
                for (int h = FLOOR + 1; h <= ceiling + 1; h++) {
                    if (r <= RADIUS && h < ceiling) {
                        d.plan.set(x, h, z, air);
                        continue;
                    }
                    final int up = h - FLOOR;
                    d.plan.set(x, h, z, rib ? plate : up == 9 ? d.bricks
                            : (up == 5 || up == 12) && (x * 3 + z) % 5 == 0 ? d.lamp : h >= ceiling && r < RADIUS && (x + z * 2) % 9 == 0 ? d.lamp : d.wall());
                }
            }
        }
    }

    // --- Places ---

    /** In the round room. */
    static boolean inside(BlockPos p) {
        return p.getY() >= FLOOR && p.getY() < FLOOR + 24 && Math.hypot(p.getX() - X, p.getZ() - Z) <= RADIUS + 1;
    }

    /** Room, cogwheel engines, corridor, staircase or mine. */
    private static boolean owns(BlockPos p) {
        return p.getY() >= FLOOR - 2 && p.getY() < FLOOR + 24 && Math.hypot(p.getX() - X, p.getZ() - Z) <= RADIUS + 3
                || p.getY() >= FLOOR && p.getY() < LANDING + 3 && p.getX() >= WELL_X - 1 && p.getX() < X && Math.abs(p.getZ() - Z + 3) <= 5
                && (p.getX() <= WELL_X + 9 || p.getY() <= FLOOR + 6)
                || p.getX() >= 77 && p.getX() < WELL_X && p.getZ() >= 2 && p.getZ() <= 28 && p.getY() >= FLOOR + 2 && p.getY() <= FLOOR + 18;
    }

    private static boolean isMineDoor(BlockPos p) {
        return p.getX() == MINE_DOOR.getX() && p.getY() >= MINE_DOOR.getY() && p.getY() < MINE_DOOR.getY() + 4 && p.getZ() >= MINE_DOOR.getZ() && p.getZ() < MINE_DOOR.getZ() + 3;
    }

    /**
     * Debug: first guardian beaten, staircase open, rematch ready (even if already won). Returns the spot in front of the workshop's
     * gate.
     */
    public static Vec3 skipFirst(ServerLevel level, DungeonSite site) {
        final Vec3 arena = ForestArena.center(site);
        level.getEntitiesOfClass(SylvanGuardian.class, new AABB(arena, arena).inflate(40, 24, 40)).forEach(SylvanGuardian::discard);
        final DungeonData data = DungeonData.get(level);
        final DungeonData.State state = data.of(site);
        state.defeated = true;
        ForestArena.openLibrary(level, site);
        if (state.rematch) {
            state.rematch = false;
            for (int i = 0; i < 12; i++) {
                level.setBlock(site.toWorld(MINE_DOOR.offset(0, i / 3, i % 3)), gateBlock(), Block.UPDATE_ALL);
            }
        }
        data.setDirty();
        if (!state.tomb) {
            DungeonTomb.open(level, site);
        }
        return outside(site);
    }

    private static void openMine(ServerLevel level, DungeonSite site) {
        for (int i = 0; i < 12; i++) {
            final BlockPos pos = site.toWorld(MINE_DOOR.offset(0, i / 3, i % 3));
            if (level.getBlockState(pos).is(gateBlock().getBlock())) {
                level.levelEvent(2001, pos, Block.getId(gateBlock()));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        level.playSound(null, site.toWorld(MINE_DOOR.offset(0, 1, 1)), SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 3f, 0.8f);
    }

    static boolean isGate(BlockPos p) {
        return (p.getX() == X - RADIUS - 3 || p.getX() == X - RADIUS - 2) && Math.abs(p.getZ() - Z) <= 2 && p.getY() > FLOOR && p.getY() <= FLOOR + 5;
    }

    /** Unbreakable until the end of the rematch. */
    static boolean isProtected(Level level, DungeonPlan plan, BlockPos pos, BlockPos local) {
        return owns(local) && !level.getBlockState(pos).isAir()
                && (plan.code(local.getX(), local.getY(), local.getZ()) > DungeonPlan.AIR || isGate(local) && level.getBlockState(pos).is(gateBlock().getBlock()));
    }

    /** The cogwheels turn when the machine is awake, then forever. */
    static boolean hasDrive(BlockPos local) {
        return Math.hypot(local.getX() - X, local.getZ() - Z) <= RADIUS + 3 && local.getY() < FLOOR + 24;
    }

    static boolean isRunning(DungeonSite site) {
        return RUNNING.contains(site);
    }

    @Nullable
    public static DungeonSite site(Level level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && inside(site.toLocal(pos)) ? site : null;
    }

    static boolean isLocked(Level level, BlockPos pos) {
        final DungeonSite site = site(level, pos);
        return site != null && LOCKED.contains(site);
    }

    /** In front of the gate, corridor side. */
    static Vec3 outside(DungeonSite site) {
        return Vec3.atBottomCenterOf(site.toWorld(WELL_X + 10, FLOOR + 1, Z));
    }

    public static Vec3 center(DungeonSite site) {
        return Vec3.atBottomCenterOf(site.toWorld(X, FLOOR + 1, Z));
    }

    // --- Coils ---

    private static BlockPos coilAt(DungeonSite site, int i, int k, int h) {
        return site.toWorld(coil(i).offset(k & 1, h, k >> 1));
    }

    private static CoilState state(Level level, DungeonSite site, int i) {
        final BlockState state = level.getBlockState(coilAt(site, i, 0, 1));
        return state.is(WorkshopContent.COIL_SWITCH) ? state.getValue(WorkshopContent.SWITCH) : CoilState.OFF;
    }

    public static boolean isLit(Level level, DungeonSite site, int i) {
        return state(level, site, i).powered();
    }

    public static boolean isStanding(Level level, DungeonSite site, int i) {
        return ArenaPillars.isStanding(level, site, true, i);
    }

    /** Changes the whole coil: red when it recharges the machine, blue when a player has relit it. */
    public static void light(ServerLevel level, DungeonSite site, int i, CoilState state) {
        if (state(level, site, i) == state || !isStanding(level, site, i)) {
            return;
        }
        paint(level, site, i, state);
        final Vec3 at = middle(site, i).add(0, 1.5, 0);
        level.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), at.x, at.y, at.z, 30, 0.9, 0.6, 0.9, 0.2);
        level.playSound(null, at.x, at.y, at.z, (state.powered() ? SoundContent.PUZZLE_TURN : SoundContent.GUARDIAN_SHIELD_HIT).get(), SoundSource.BLOCKS, 2f, state.powered() ? 1.5f : 0.7f);
    }

    /** Blue coil for the duration of the cinematic; switched off afterwards, unless the fight is already using it. */
    static void show(ServerLevel level, DungeonSite site, int i, boolean on) {
        if (level.isLoaded(coilAt(site, i, 0, 1)) && state(level, site, i) == (on ? CoilState.OFF : CoilState.LIT)) {
            light(level, site, i, on ? CoilState.LIT : CoilState.OFF);
        }
    }

    private static void paint(ServerLevel level, DungeonSite site, int i, CoilState state) {
        for (int h = 1; h < TOP; h++) {
            for (int k = 0; k < 4; k++) {
                final BlockPos pos = coilAt(site, i, k, h);
                final BlockState old = level.getBlockState(pos);
                if (old.hasProperty(WorkshopContent.SWITCH)) {
                    level.setBlock(pos, old.setValue(WorkshopContent.SWITCH, state), Block.UPDATE_CLIENTS);
                } else if (old.hasProperty(WorkshopContent.COIL) && state != CoilState.BROKEN) {
                    level.setBlock(pos, old.setValue(WorkshopContent.COIL, state), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Floor lines, between the slabs: lit while they discharge. */
    public static void power(ServerLevel level, DungeonSite site, boolean on) {
        for (int x = X - RADIUS; x <= X + RADIUS; x++) {
            for (int z = Z - RADIUS; z <= Z + RADIUS; z++) {
                if (!line(x, z) && Math.abs(Math.hypot(x - X, z - Z) - 5) >= 0.6) {
                    continue;
                }
                final BlockPos pos = site.toWorld(x, FLOOR, z);
                final BlockState state = level.getBlockState(pos);
                if (state.is(WorkshopContent.CONDUIT) && state.getValue(WorkshopContent.POWERED) != on) {
                    level.setBlock(pos, state.setValue(WorkshopContent.POWERED, on), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    public static List<Integer> lit(Level level, DungeonSite site) {
        final List<Integer> all = new ArrayList<>();
        for (int i = 0; i < COILS; i++) {
            if (isLit(level, site, i)) {
                all.add(i);
            }
        }
        return all;
    }

    /** Lights {@code count} whole coils at random. */
    public static void surge(ServerLevel level, DungeonSite site, int count) {
        final List<Integer> all = new ArrayList<>();
        for (int i = 0; i < COILS; i++) {
            if (isStanding(level, site, i)) {
                all.add(i);
            }
        }
        for (int i = all.size() - 1; i > 0; i--) {
            Collections.swap(all, i, level.random.nextInt(i + 1));
        }
        all.stream().limit(count).forEach(i -> light(level, site, i, CoilState.CHARGING));
    }

    public static void dark(ServerLevel level, DungeonSite site) {
        for (int i : lit(level, site)) {
            light(level, site, i, CoilState.OFF);
        }
        power(level, site, false);
    }

    /** Middle of a coil, on the floor. */
    public static Vec3 middle(DungeonSite site, int i) {
        return ArenaPillars.middle(site, true, i);
    }

    /** Coils standing: something to shelter from the blast. */
    public static List<Vec3> standing(Level level, DungeonSite site) {
        final List<Vec3> all = new ArrayList<>();
        for (int i = 0; i < COILS; i++) {
            if (isStanding(level, site, i)) {
                all.add(middle(site, i));
            }
        }
        return all;
    }

    /** The guardian hits a coil in front of it: it is destroyed; if lit, it hurts the guardian ({@code PILLAR}). */
    public static ForestArena.Impact strike(ServerLevel level, SylvanGuardian guardian, Vec3 heading) {
        final DungeonSite site = site(level, guardian.blockPosition());
        final int i = site == null ? -1 : ForestArena.struck(guardian, site, true, heading);
        if (i < 0) {
            return ForestArena.Impact.NONE;
        }
        final boolean lit = isLit(level, site, i);
        light(level, site, i, CoilState.OFF);
        ForestArena.shatter(level, guardian, site, true, i);
        final Vec3 at = middle(site, i).add(0, 3, 0);
        level.sendParticles(ParticleContent.flare(true), at.x, at.y, at.z, lit ? 6 : 2, 1, 2, 1, 0);
        level.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), at.x, at.y, at.z, lit ? 120 : 20, 1.5, 2.5, 1.5, 0.6);
        return lit ? ForestArena.Impact.PILLAR : ForestArena.Impact.HARMLESS;
    }

    /** Slab under this player, or -1. */
    public static int sector(DungeonSite site, BlockPos pos) {
        final BlockPos p = site.toLocal(pos);
        return sector(p.getX(), p.getZ());
    }

    /** Directions, seen from the middle, of the four slabs of this half. */
    public static double[] sectors(DungeonSite site, int parity) {
        final double[] all = new double[COILS / 2];
        final Vec3 center = center(site);
        for (int i = 0; i < all.length; i++) {
            final double a = (2 * i + parity + 1) * Math.PI / 4;
            final Vec3 at = Vec3.atBottomCenterOf(site.toWorld(X + (int) Math.round(12 * Math.cos(a)), FLOOR + 1, Z + (int) Math.round(12 * Math.sin(a))));
            all[i] = Math.atan2(at.z - center.z, at.x - center.x);
        }
        return all;
    }

    /** Sparks on every other slab: the warning, then the discharge. */
    public static void spark(ServerLevel level, DungeonSite site, int parity, boolean strike) {
        for (int x = X - RADIUS; x <= X + RADIUS; x += 2) {
            for (int z = Z - RADIUS; z <= Z + RADIUS; z += 2) {
                final int s = sector(x, z);
                if (s >= 0 && s % 2 == parity) {
                    final Vec3 at = Vec3.atBottomCenterOf(site.toWorld(x, FLOOR + 1, z));
                    level.sendParticles(ParticleContent.ELECTRIC_SPARK.get(), at.x, at.y + (strike ? 0.8 : 0.15), at.z, strike ? 5 : 1, 0.6, strike ? 0.8 : 0.05, 0.6, strike ? 0.5 : 0.02);
                }
            }
        }
    }

    // --- Fight ---

    @Nullable
    static SylvanGuardian guardian(ServerLevel level, DungeonSite site) {
        final Vec3 center = center(site);
        return level.getEntitiesOfClass(SylvanGuardian.class, new AABB(center, center).inflate(RADIUS + 4, 24, RADIUS + 4), g -> !g.isRemoved())
                .stream().findFirst().orElse(null);
    }

    /**
     * Every second, for a nearby player: the machine is in its place, switched off, as long as it has not been
     * defeated.
     */
    static void tick(ServerLevel level, DungeonSite site, ServerPlayer player) {
        final Vec3 center = center(site);
        if (!player.position().closerThan(center, 56) || !level.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(center)))) {
            return;
        }
        final DungeonData.State state = DungeonData.get(level).of(site);
        final SylvanGuardian there = guardian(level, site);
        if (there != null && !there.dormant()) {
            return;
        }
        unlock(level, site);
        if (there != null || !state.defeated || !state.tomb || state.rematch) {
            return;
        }
        restore(level, site);
        final SylvanGuardian guardian = RiftCreatures.SYLVAN_GUARDIAN.get().create(level);
        if (guardian == null) {
            return;
        }
        guardian.awaken();
        final Vec3 door = outside(site);
        final float yaw = (float) Math.toDegrees(Math.atan2(door.z - center.z, door.x - center.x)) - 90;
        guardian.moveTo(center.x, center.y, center.z, yaw, 0);
        guardian.yBodyRot = yaw;
        guardian.yHeadRot = yaw;
        level.addFreshEntity(guardian);
    }

    /** Coils, scrap and lever as on the plan. */
    private static void restore(ServerLevel level, DungeonSite site) {
        final DungeonPlan plan = ForestDungeon.plan(site);
        dark(level, site);
        for (int i = 0; i < COILS; i++) {
            paint(level, site, i, CoilState.OFF);
        }
        for (int x = X - RADIUS; x <= X + RADIUS; x++) {
            for (int z = Z - RADIUS; z <= Z + RADIUS; z++) {
                for (int y = FLOOR; y < FLOOR + 23; y++) {
                    final short code = plan.code(x, y, z);
                    if (code > DungeonPlan.AIR) {
                        final BlockPos pos = site.toWorld(x, y, z);
                        if (level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, site.orient(plan.state(code)), Block.UPDATE_ALL);
                        }
                    }
                }
            }
        }
        lever(level, site, 0);
    }

    private static void lever(ServerLevel level, DungeonSite site, int position) {
        final BlockPos pos = site.toWorld(LEVER);
        final BlockState state = level.getBlockState(pos);
        if (state.is(WorkshopContent.REACTIVATION_LEVER) && state.getValue(WorkshopContent.POSITION) != position) {
            level.setBlock(pos, state.setValue(WorkshopContent.POSITION, position), Block.UPDATE_ALL);
        }
    }

    static BlockState gateBlock() {
        return WorkshopContent.GRATE.get().defaultBlockState();
    }

    private static void gate(ServerLevel level, DungeonSite site, boolean closed) {
        for (int x = X - RADIUS - 3; x <= X - RADIUS - 2; x++) {
            for (int z = Z - 2; z <= Z + 2; z++) {
                for (int y = FLOOR + 1; y <= FLOOR + 5; y++) {
                    final BlockPos pos = site.toWorld(x, y, z);
                    if (closed != level.getBlockState(pos).is(gateBlock().getBlock())) {
                        level.setBlock(pos, closed ? gateBlock() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        level.levelEvent(2001, pos, Block.getId(gateBlock()));
                    }
                }
            }
        }
    }

    public static boolean lock(ServerLevel level, BlockPos pos) {
        final DungeonSite site = site(level, pos);
        if (site == null || !LOCKED.add(site)) {
            return false;
        }
        gate(level, site, true);
        level.playSound(null, BlockPos.containing(outside(site)), SoundContent.ARENA_LOCK.get(), SoundSource.BLOCKS, 4f, 1f);
        return true;
    }

    private static void unlock(ServerLevel level, DungeonSite site) {
        RUNNING.remove(site);
        gate(level, site, false);
        if (LOCKED.remove(site)) {
            level.playSound(null, BlockPos.containing(outside(site)), SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 4f, 1f);
        }
    }

    /** End of the fight, won or not. */
    public static void reopen(ServerLevel level, BlockPos pos) {
        final DungeonSite site = site(level, pos);
        if (site == null) {
            return;
        }
        level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
            final Vec3 center = center(site);
            if (level.isLoaded(BlockPos.containing(center))) {
                unlock(level, site);
                dark(level, site);
                level.getEntitiesOfClass(BarkGolem.class, new AABB(center, center).inflate(RADIUS + 4)).forEach(BarkGolem::crumble);
            } else {
                RUNNING.remove(site);
                LOCKED.remove(site);
            }
        }));
    }

    /** Dungeon rebuilt: the machine goes away, its room reopens. */
    static void dismiss(ServerLevel level, DungeonSite site) {
        final SylvanGuardian guardian = guardian(level, site);
        if (guardian != null) {
            guardian.discard();
        }
        reopen(level, BlockPos.containing(center(site)));
    }

    static void clear() {
        RUNNING.clear();
        LOCKED.clear();
    }

    private static void say(Player player, String key) {
        NoticePayload.show(player, Component.translatable("message.therift." + key));
    }

    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        final DungeonSite around = RiftWorld.isRift(level) ? DungeonSite.at(event.getPos().getX(), event.getPos().getZ()) : null;
        if (around != null && isMineDoor(around.toLocal(event.getPos())) && level.getBlockState(event.getPos()).is(gateBlock().getBlock())
                && !DungeonData.get(level).of(around).rematch) {
            DungeonHeart.stop(event);
            say(event.getEntity(), "mine_sealed");
            return;
        }
        final DungeonSite site = site(level, event.getPos());
        if (site == null) {
            return;
        }
        final BlockPos local = site.toLocal(event.getPos());
        final boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        if (local.equals(LEVER) && level.getBlockState(event.getPos()).is(WorkshopContent.REACTIVATION_LEVER)) {
            DungeonHeart.stop(event);
            if (main) {
                pull(level, site, event.getEntity());
            }
            return;
        }
        for (int i = 0; i < COILS; i++) {
            final BlockPos off = local.subtract(coil(i));
            if (off.getX() >= 0 && off.getX() <= 1 && off.getZ() >= 0 && off.getZ() <= 1 && off.getY() >= 0 && off.getY() <= 3) {
                final SylvanGuardian guardian = guardian(level, site);
                if (guardian != null && guardian.isAlive() && RUNNING.contains(site)) {
                    DungeonHeart.stop(event);
                    if (main) {
                        guardian.coil(level, site, i, event.getEntity());
                    }
                }
                return;
            }
        }
    }

    /** Two pulls of the lever: the first one warns. */
    private static void pull(ServerLevel level, DungeonSite site, Player player) {
        final SylvanGuardian guardian = guardian(level, site);
        if (guardian == null || !guardian.dormant()) {
            return;
        }
        final long now = level.getGameTime();
        final BlockPos pos = site.toWorld(LEVER);
        if (!player.getUUID().equals(warned) || now - warnedAt > CONFIRM_TICKS || now < warnedAt) {
            warned = player.getUUID();
            warnedAt = now;
            say(player, "rematch_warning");
            lever(level, site, 1);
            level.scheduleTick(pos, WorkshopContent.REACTIVATION_LEVER.get(), CONFIRM_TICKS);
            level.playSound(null, pos, SoundContent.ARENA_WARNING.get(), SoundSource.BLOCKS, 1.5f, 0.7f);
            return;
        }
        warned = null;
        RUNNING.add(site);
        lever(level, site, 2);
        guardian.start();
    }

    /** Rematch won: one chest per fighter, and the mine's veins can be mined. */
    public static void conquered(ServerLevel level, BlockPos pos, int fighters) {
        final DungeonSite site = site(level, pos);
        if (site == null) {
            return;
        }
        final DungeonData data = DungeonData.get(level);
        data.of(site).rematch = true;
        data.setDirty();
        openMine(level, site);
        final BlockPos middle = site.toWorld(X, FLOOR + 1, Z);
        final Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (int i = 0; i < Math.max(1, Math.min(8, fighters)); i++) {
            final BlockPos at = middle.relative(sides[i % 4], 2 + 2 * (i / 4));
            level.destroyBlock(at, true);
            level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, sides[i % 4]), Block.UPDATE_ALL);
            RandomizableContainer.setBlockEntityLootTable(level, level.random, at, ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("chests/forest_dungeon/rematch")));
            level.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 30, 0.4, 0.5, 0.4, 0.05);
        }
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(pos, 80)) {
                NoticePayload.show(player, Component.translatable("message.therift.rematch_won"));
            }
        }
        TheRift.LOGGER.info("Match retour gagne dans le donjon en {} {}, {} combattants", site.cx(), site.cz(), fighters);
    }

    // --- Tomb ---

    /** Floor that vanishes when the effigy opens (5 x 3, two blocks thick). */
    static boolean isHatch(BlockPos p) {
        return p.getX() >= WELL_X && p.getX() <= WELL_X + 6 && p.getZ() >= WELL_Z && p.getZ() <= WELL_Z + 2 && p.getY() >= LANDING + 3 && p.getY() <= LANDING + 4;
    }

    /**
     * Opens the staircase under the effigy: the first two steps replace the floor, open as far as the first landing (you used to hit your head
     * there).
     */
    static void openStairs(ServerLevel level, DungeonSite site) {
        for (int k = 0; k < 7; k++) {
            for (int w = 0; w < 3; w++) {
                for (int y = LANDING + 3; y <= LANDING + 4; y++) {
                    final int step = LANDING + 4 - k;
                    if (y < step) {
                        continue;
                    }
                    final BlockPos pos = site.toWorld(WELL_X + 6 - k, y, WELL_Z + w);
                    level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
                    level.setBlock(pos, y == step ? site.orient(stair().setValue(StairBlock.FACING, Direction.EAST)) : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }
}
