package team.useless.therift.dimension.dungeon;

import team.useless.therift.TheRift;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Petrified forest dungeon (proposal approved by the team on 24 December 2026, drawings in {@code
 * blockbench/dungeons/proposition_foret}): colossal dead tree on the surface, large cavern into which its roots plunge,
 * four quarters on two floors, temple of the mechanism, great door and arena. Everything is drawn in a {@link DungeonPlan}
 * from the dungeon's seed: the 16 rooms of the quarters are drawn from 20 models.
 */
public final class ForestDungeon {
    /** Local heights: floor of the surface, of the cavern (level 1), of the temple (level 2) and of the arena. */
    public static final int SURFACE = 76, H1 = 42, H2 = 21, ARENA_Y = 1;
    /** Axis of the tree and of the main root. */
    public static final int TREE = 26;
    public static final int ARENA_X = 168, ARENA_Z = 168, ARENA_R = 29;
    /** Mechanism (2 x 2, y = H2), in the middle of the temple, between the grand staircase and the great door. */
    public static final BlockPos MECHANISM = new BlockPos(113, H2, 113);
    /**
     * Great door, at an angle in the corner of the temple, facing the grand staircase (asked by the team on 24 December 2026). Two
     * rows of blocks, x + z = 253 and 254; the value is the distance to the seal in the middle: the door comes apart from
     * there.
     */
    public static final Map<BlockPos, Double> DOOR = new LinkedHashMap<>();
    private static final int SEAL = H2 + 5;

    static {
        for (int x = 118; x <= 132; x++) {
            for (int z = 253 - x; z <= 254 - x; z++) {
                final double w = (z - x) * Math.sqrt(0.5);
                for (int y = H2; y <= doorTop(w); y++) {
                    DOOR.put(new BlockPos(x, y, z), Math.hypot(w, y - SEAL));
                }
            }
        }
    }

    /** Top of the great door at this distance from the axis (below H2: outside the door). */
    private static double doorTop(double w) {
        return Math.abs(w) > 5.7 ? 0 : H2 + Math.round(10.2 - 0.7 * Math.pow(Math.max(0, Math.abs(w) - 1), 1.2));
    }

    private static final Map<DungeonSite, DungeonPlan> CACHE = new LinkedHashMap<>(4, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<DungeonSite, DungeonPlan> eldest) {
            return size() > 2;
        }
    };

    /** Plan of a dungeon, kept in memory for the last two requested (15 MB each). */
    public static DungeonPlan plan(DungeonSite site) {
        synchronized (CACHE) {
            DungeonPlan plan = CACHE.get(site);
            if (plan == null) {
                final long start = System.nanoTime();
                plan = new ForestDungeon(site.seed()).build();
                CACHE.put(site, plan);
                TheRift.LOGGER.info("Plan du donjon de la foret petrifiee en {} {} dessine en {} ms", site.cx(), site.cz(),
                        (System.nanoTime() - start) / 1_000_000);
            }
            return plan;
        }
    }

    // --- Drawing ---

    final DungeonPlan plan = new DungeonPlan();
    final RandomSource random;
    final double phase;
    /** Separate random draw for what was added later: the rest of the dungeon keeps the same drawing. */
    private final RandomSource late;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    final BlockState bricks = b("forest_dungeon_bricks"), cracked = b("cracked_forest_dungeon_bricks"),
            rooted = b("rooted_forest_dungeon_bricks"), chiseled = b("chiseled_forest_dungeon_bricks"),
            pillar = b("forest_dungeon_pillar"), tiles = b("forest_dungeon_tiles"), paving = b("forest_dungeon_paving"),
            smooth = b("smooth_forest_dungeon_stone"), lamp = b("forest_dungeon_lamp"), tileSlab = b("forest_dungeon_tile_slab"),
            brickSlab = b("forest_dungeon_brick_slab"), brickWall = b("forest_dungeon_brick_wall"),
            slate = b("rift_slate"), cobble = b("cobbled_rift_slate"), ash = b("rift_ash"), gravel = b("ash_gravel"),
            log = b("petrified_log"), bone = b("bone_log"), bonePlanks = b("bone_planks"), boneSlab = b("bone_plank_slab"),
            cluster = b("cyan_crystal_cluster"), crystal = b("cyan_crystal_block"), sprouts = b("crystal_sprouts"),
            bush = b("dead_rift_bush"), mushroom = b("ash_mushroom"), moss = b("rift_moss_block"),
            glow = b("glow_mushroom"), fence = b("mist_fence"), planks = b("mist_planks"), grate = b("brass_grate"),
            water = b("rift_water").setValue(LiquidBlock.LEVEL, 0), conduit = b("rift_conduit_t1");

    private record Quarter(ForestRooms.Room[] rooms, String[] creatures) {
    }

    private static final Quarter CRYPTS = new Quarter(new ForestRooms.Room[]{ForestRooms.Room.HALL, ForestRooms.Room.TOMBS, ForestRooms.Room.STATUES, ForestRooms.Room.GARDEN, ForestRooms.Room.OSSUARY, ForestRooms.Room.CHAPEL},
            new String[]{"crystal_bramble", "petrified_sentinel"});
    private static final Quarter GALLERIES = new Quarter(new ForestRooms.Room[]{ForestRooms.Room.COLLAPSE, ForestRooms.Room.PIT, ForestRooms.Room.CAMP, ForestRooms.Room.MUSHROOMS, ForestRooms.Room.ROOTS},
            new String[]{"bark_larva", "bark_larva", "crystal_bramble"});
    private static final Quarter ARCHIVES = new Quarter(new ForestRooms.Room[]{ForestRooms.Room.POOL, ForestRooms.Room.SCRIPTORIUM, ForestRooms.Room.LABYRINTH},
            new String[]{"petrified_sentinel", "bark_larva"});
    private static final Quarter PRISONS = new Quarter(new ForestRooms.Room[]{ForestRooms.Room.CELLS, ForestRooms.Room.WORKSHOP, ForestRooms.Room.GUARD, ForestRooms.Room.FORGE},
            new String[]{"petrified_sentinel", "crystal_bramble"});

    private ForestDungeon(long seed) {
        this.random = RandomSource.create(seed);
        this.phase = random.nextDouble() * Math.PI * 2;
        this.late = RandomSource.create(seed ^ 0x6C69616E6573L);
    }

    static BlockState b(String id) {
        final Block block = BuiltInRegistries.BLOCK.get(TheRift.id(id));
        if (block == Blocks.AIR) {
            throw new IllegalStateException("Bloc de donjon inconnu : " + id);
        }
        return block.defaultBlockState();
    }

    private DungeonPlan build() {
        cavern();
        // level 1 (first room of the crypts: the mausoleum, twice as long): five rooms to the east, five to the south (the dungeon's orientation swaps them
        // from one island to another)
        quarter(CRYPTS, "crypts", H1, new int[][]{{98, -10, 122, 38, 20}, {127, 4, 151, 24, 12}, {156, 4, 180, 24, 12}, {127, 28, 151, 50, 12},
                {156, 28, 186, 56, 14}}, false);
        quarter(GALLERIES, "galleries", H1, new int[][]{{98, 2, 122, 26, 12}, {127, 4, 151, 24, 12}, {156, 4, 180, 24, 12}, {127, 28, 151, 50, 12},
                {156, 28, 186, 56, 14}}, true);
        temple();
        // level 2: three rooms on each side of the temple, from the entrance to the lever
        quarter(ARCHIVES, "archives", H2, new int[][]{{140, 98, 166, 118, 13}, {138, 68, 160, 92, 12}, {165, 68, 189, 92, 12}}, false);
        quarter(PRISONS, "prisons", H2, new int[][]{{140, 98, 166, 118, 13}, {138, 68, 160, 92, 12}, {165, 68, 189, 92, 12}}, true);
        for (int kind = 0; kind < 4; kind++) {
            DungeonLessons.draw(this, kind);
            treasure(DungeonLessons.at(kind, 0, 0, DungeonLessons.DAIS), DungeonHeart.QUARTERS.get(kind), kind % 2 == 1);
        }
        // corridors: cavern -> quarters -> rooms, in both directions of symmetry
        for (boolean flip : new boolean[]{false, true}) {
            for (int[] c : CORRIDORS) {
                corridor(c[0], c[1], c[2], c[3], c[4], flip);
            }
        }
        DungeonLessons.entrances(this);
        for (BlockPos p : plan.entrances) {
            if (p.getY() > H1) {
                fill(p.getX(), H1, p.getZ(), p.getX(), H1 + 2, p.getZ(), pillar);
            }
            plan.set(p.getX(), p.getY(), p.getZ(), lamp);
        }
        grandStair();
        arena();
        library();
        CryptArena.rooms(this);
        CryptArena.draw(this);
        CryptArena.passages(this);
        plan.veins.removeIf(p -> !BuiltInRegistries.BLOCK.getKey(plan.state(plan.code(p.getX(), p.getY(), p.getZ())).getBlock()).getPath().endsWith("_ore"));
        plan.addShell(SURFACE - 6);
        tree();
        overgrowth();
        return plan;
    }

    // --- Tools ---

    BlockState wall() {
        final int r = random.nextInt(100);
        return r < 12 ? cracked : r < 30 ? rooted : bricks;
    }

    BlockState ground() {
        return random.nextInt(18) == 0 ? cobble : paving;
    }

    BlockState sproutSoil() {
        return random.nextBoolean() ? ash : gravel;
    }

    /** Light of the caves. The pink lamp is reserved for quarters whose source has been relit ({@link DungeonHeart}). */
    BlockState crystalLight() {
        return lamp;
    }

    void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    plan.set(x, y, z, state);
                }
            }
        }
    }

    private void unless(int x, int y, int z, BlockState state) {
        if (!plan.touched(x, y, z)) {
            plan.set(x, y, z, state);
        }
    }

    private void column(int x, int y, int z, int height, int thick) {
        fill(x, y, z, x + thick - 1, y + height - 1, z + thick - 1, pillar);
    }

    static BlockState axis(BlockState state, Direction.Axis axis) {
        return state.setValue(RotatedPillarBlock.AXIS, axis);
    }

    static BlockState top(BlockState slab) {
        return slab.setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    int between(int lo, int hi) {
        return lo + random.nextInt(hi - lo + 1);
    }

    /** Smooth and without visible repetition, -1..1. */
    double wave(double x, double z) {
        return 0.5 * Math.sin(x * 0.13 + phase) * Math.cos(z * 0.11 - phase) + 0.3 * Math.sin(x * 0.31 - z * 0.27 + 2 * phase)
                + 0.2 * Math.sin(x * 0.7 + z * 0.61);
    }

    // --- 2. Great cavern ---

    /** 0 in the middle of the cavern, 1 on its edge (rounded square, irregular edge). */
    private double cavernEdge(int x, int z) {
        final double dx = Math.abs(x - 46) / 47.0, dz = Math.abs(z - 46) / 47.0;
        return Math.pow(dx * dx * dx * dx + dz * dz * dz * dz, 0.25) + 0.05 * wave(x * 1.3, z * 1.3) + 0.03;
    }

    private double riverDistance(int x, int z) {
        return Math.abs(z - (56 + 5 * Math.sin(x * 0.09 + phase)));
    }

    private void cavern() {
        for (int x = -4; x <= 96; x++) {
            for (int z = -4; z <= 96; z++) {
                final double e = cavernEdge(x, z);
                if (e >= 1) {
                    continue;
                }
                final double river = riverDistance(x, z);
                final boolean path = Math.abs(x - z) < 3 && x > 32 || Math.abs(z - 12) < 3 && x > 34 || Math.abs(x - 12) < 3 && z > 34
                        || Math.abs(x - 34) < 3 && z > 9 && z < 35 || Math.abs(z - 34) < 3 && x > 9 && x < 35
                        || Math.hypot(x - 72, z - 72) < 11 || Math.abs(x - 58) < 2 && z > 60 && z < 82 && x > z - 24 || Math.hypot(x - TREE, z - TREE) < 11;
                plan.set(x, H1 - 5, z, slate);
                if (river < 4) {
                    plan.set(x, H1 - 4, z, slate);
                    plan.set(x, H1 - 3, z, water);
                    plan.set(x, H1 - 2, z, water);
                    plan.set(x, H1 - 1, z, AIR);
                } else {
                    fill(x, H1 - 4, z, x, H1 - 2, z, slate);
                    plan.set(x, H1 - 1, z, path ? (random.nextInt(7) == 0 ? cobble : paving) : wave(x * 1.7, z * 1.7) > 0.35 ? moss : wave(z * 2, x * 2) > 0.45 ? slate : random.nextInt(4) == 0 ? gravel : ash);
                }
                // vault: 30 blocks in the middle, coming down at the edges
                final double dome = Math.sqrt(Math.max(0, 1 - e * e * e));
                final int height = Math.max(3, (int) Math.min(30, 7 + 24 * dome + 3 * wave(x * 2, z * 2)));
                fill(x, H1, z, x, H1 + height, z, AIR);
                if (river >= 4 && !path) {
                    final int r = random.nextInt(1000);
                    if (e > 0.9 && r < 250) {
                        fill(x, H1, z, x, H1 + between(0, 2), z, random.nextBoolean() ? cobble : slate);
                    } else if (r < 60) {
                        plan.set(x, H1, z, r < 25 ? bush : r < 40 ? mushroom : r < 52 ? cluster : glow);
                    }
                }
            }
        }
        // stalactites, some lit by a crystal
        for (int i = 0; i < 90; i++) {
            final int x = between(2, 90), z = between(2, 90);
            if (cavernEdge(x, z) > 0.88 || Math.hypot(x - TREE, z - TREE) < 13) {
                continue;
            }
            int y = H1 + 2;
            while (plan.air(x, y, z)) {
                y++;
            }
            final int length = between(2, 9);
            for (int k = 0; k < length; k++) {
                final double r = 2.2 * (1 - k / (double) length);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (dx * dx + dz * dz <= r * r && plan.air(x + dx, y - 1 - k, z + dz)) {
                            plan.set(x + dx, y - 1 - k, z + dz, slate);
                        }
                    }
                }
            }
            if (i % 3 == 0) {
                plan.set(x, y - length, z, crystal);
            }
        }
        for (int at : new int[]{12, 34, 60}) {
            bridge(at);
        }
        // secondary roots
        for (int[] r : new int[][]{{14, 46, 2}, {48, 16, 4}, {64, 44, 1}, {40, 72, 3}, {78, 20, 5}}) {
            root(r[0], r[1], r[2] + phase, 1.8 + random.nextDouble() * 0.6);
        }
        // underground petrified forest
        for (int i = 0, planted = 0; i < 300 && planted < 26; i++) {
            final int x = between(4, 88), z = between(4, 88);
            final BlockState soil = plan.state(plan.code(x, H1 - 1, z));
            if (cavernEdge(x, z) < 0.86 && riverDistance(x, z) > 7 && (soil == ash || soil == gravel) && plan.air(x, H1 + 1, z)
                    && plan.air(x + 3, H1 + 1, z) && plan.air(x - 3, H1 + 1, z) && plan.air(x, H1 + 1, z + 3) && plan.air(x, H1 + 1, z - 3)) {
                deadTree(x, z, planted % 3 == 0);
                planted++;
            }
        }
        // columned square, in front of the temple's grand staircase
        for (int a = 0; a < 8; a++) {
            final int x = (int) Math.round(72 + 9 * Math.cos(a * Math.PI / 4)), z = (int) Math.round(72 + 9 * Math.sin(a * Math.PI / 4));
            if (a == 1 || a == 5) {
                continue; // passage of the road
            }
            final int h = a % 2 == 0 ? 8 : between(3, 6);
            column(x, H1, z, h, 1);
            if (h == 8) {
                plan.set(x, H1 + 8, z, lamp);
            }
        }
        // lamp posts along the roads
        for (int[] p : new int[][]{{50, 46}, {58, 62}, {52, 9}, {70, 15}, {82, 9}, {9, 52}, {15, 70}, {9, 82}}) {
            if (plan.air(p[0], H1, p[1]) && riverDistance(p[0], p[1]) > 4) {
                fill(p[0], H1, p[1], p[0], H1 + 2, p[1], brickWall);
                plan.set(p[0], H1 + 3, p[1], lamp);
            }
        }
        cascade();
        colossus();
        village();
        grove();
        tower(80, 36);
        // crystal shards placed on the ground: a light about every ten blocks, off the roads
        for (int i = 0, placed = 0; i < 900 && placed < 46; i++) {
            final int x = between(2, 90), z = between(2, 90);
            if (cavernEdge(x, z) < 0.93 && riverDistance(x, z) > 5 && dry(x, z, 1) && !nearLight(x, z, 9)) {
                plan.set(x, H1, z, crystalLight());
                plan.set(x, H1 + 1, z, cluster);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    if (random.nextInt(3) > 0) {
                        plan.set(x + dir.getStepX(), H1, z + dir.getStepZ(), random.nextInt(3) == 0 ? crystal : cluster);
                    }
                }
                placed++;
            }
        }
        final String[] beasts = {"petrified_sentinel", "bark_larva", "crystal_bramble", "petrified_sentinel", "bark_larva", "crystal_bramble", "bark_larva",
                "petrified_sentinel"};
        final int[][] lairs = {{48, 26}, {24, 78}, {86, 46}, {66, 32}, {50, 82}, {18, 46}, {76, 56}, {44, 44}};
        for (int i = 0; i < beasts.length; i++) {
            lair(lairs[i][0], lairs[i][1], beasts[i]);
        }
        lair(38, 64, "rift_firefly");
        lair(60, 20, "rift_firefly");
    }

    /** Cavern floor free over this radius, without a road. */
    private boolean dry(int x, int z, int r) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                final BlockState soil = plan.state(plan.code(x + dx, H1 - 1, z + dz));
                if (!plan.air(x + dx, H1, z + dz) || !plan.air(x + dx, H1 + 1, z + dz) || !(soil == ash || soil == gravel || soil == moss || soil == slate)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean nearLight(int x, int z, int r) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int y = H1; y <= H1 + 4; y++) {
                    final BlockState s = plan.state(plan.code(x + dx, y, z + dz));
                    if (Math.abs(dx) + Math.abs(dz) <= r && (s == lamp || s == crystalLight())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Spawner as close as possible to this point, where there is room. */
    private void lair(int x, int z, String creature) {
        for (int r = 0; r < 14; r++) {
            for (int i = 0; i < 12; i++) {
                final int px = x + between(-r, r), pz = z + between(-r, r);
                if (free(px, H1, pz) && free(px + 1, H1, pz) && free(px - 1, H1, pz) && free(px, H1, pz + 1) && free(px, H1, pz - 1)
                        && riverDistance(px, pz) > 5) {
                    guard(px, H1, pz, creature);
                    return;
                }
            }
        }
    }

    /** Waterfall feeding the river: sources packed in the vault, columns of falling water below. */
    private void cascade() {
        final BlockState falling = b("rift_water").setValue(LiquidBlock.LEVEL, 8);
        for (int z = 40; z < 74; z++) {
            int x = -4;
            while (x < 20 && cavernEdge(x, z) > 0.9) {
                x++;
            }
            if (riverDistance(x, z) > 2.6 || x >= 20) {
                continue;
            }
            for (int k = 0; k < 2; k++, x++) {
                int y = H1;
                while (y < H1 + 32 && plan.air(x, y, z)) {
                    y++;
                }
                if (y < H1 + 5) {
                    continue;
                }
                fill(x, H1 - 1, z, x, y - 1, z, falling);
                fill(x, H1 - 3, z, x, H1 - 2, z, water);
                plan.set(x, y, z, water);
                plan.set(x, y + 1, z, slate);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    final int nx = x + dir.getStepX(), nz = z + dir.getStepZ();
                    if (plan.state(plan.code(nx, y, nz)) != water) {
                        plan.set(nx, y, nz, slate);
                    }
                }
            }
        }
    }

    /** A first Guardian, defeated long ago: lying on its back, one arm outstretched, moss over it. */
    private void colossus() {
        final int cx = 66, cz = 24;
        final double[][] parts = {{0, 0, 7, 4.2, 5}, {-10, -3, 5, 2.2, 1.9}, {-10, 3, 5, 2.2, 1.9}, {10, 0, 3.4, 3.2, 3.2}, {3, 8, 2, 1.8, 5}, {1, -7, 4.5, 1.8, 1.8}};
        for (double[] p : parts) {
            for (int x = (int) (cx + p[0] - p[2]) - 1; x <= cx + p[0] + p[2] + 1; x++) {
                for (int z = (int) (cz + p[1] - p[4]) - 1; z <= cz + p[1] + p[4] + 1; z++) {
                    for (int y = H1; y <= H1 + 6; y++) {
                        final double u = (x - cx - p[0]) / p[2], v = (z - cz - p[1]) / p[4], w = (y - H1 - 1) / p[3];
                        if (Math.pow(u, 4) + Math.pow(v, 4) + Math.pow(w, 4) <= 1 && plan.touched(x, H1 - 1, z)) {
                            plan.set(x, y, z, random.nextInt(9) == 0 ? moss : axis(random.nextInt(4) == 0 ? bone : log, Direction.Axis.X));
                        }
                    }
                }
            }
        }
        // heart out, crack open
        fill(cx - 1, H1 + 3, cz - 1, cx + 1, H1 + 6, cz + 1, AIR);
        fill(cx - 1, H1 + 2, cz - 1, cx + 1, H1 + 2, cz + 1, crystalLight());
        plan.set(cx, H1 + 3, cz, cluster);
        // crystal antlers on the skull
        for (int s : new int[]{-1, 1}) {
            for (int k = 0; k < 5; k++) {
                plan.set(cx + 12 + k, H1 + 2 + k / 2, cz + s * (3 + k / 2), k == 4 ? crystal : bone);
            }
            plan.set(cx + 13, H1 + 2, cz + s, crystal);
        }
    }

    /** Hamlet of the last guardians: five roofless houses, a well. */
    private void village() {
        final int[][] houses = {{38, 80, 7, 6}, {47, 85, 7, 5}, {40, 70, 6, 6}, {48, 72, 7, 6}, {60, 82, 6, 6}};
        for (int i = 0; i < houses.length; i++) {
            final int x0 = houses[i][0], z0 = houses[i][1], w = houses[i][2], d = houses[i][3];
            for (int x = x0; x <= x0 + w; x++) {
                for (int z = z0; z <= z0 + d; z++) {
                    if (cavernEdge(x, z) > 0.97 || riverDistance(x, z) < 6) {
                        continue;
                    }
                    final boolean wall = x == x0 || x == x0 + w || z == z0 || z == z0 + d, corner = (x == x0 || x == x0 + w) && (z == z0 || z == z0 + d);
                    final boolean door = z == z0 && Math.abs(x - x0 - w / 2) < 1;
                    plan.set(x, H1 - 1, z, wall ? tiles : planks);
                    final int high = corner ? 4 : wall ? Mth.clamp((int) Math.round(2.6 + 2.4 * wave(x * 5, z * 5)), 0, 4) : 0;
                    fill(x, H1, z, x, H1 + 5, z, AIR);
                    for (int k = 0; k < high; k++) {
                        plan.set(x, H1 + k, z, door && k < 3 ? AIR : corner ? pillar : k == 2 && (x + z) % 3 == 0 ? brickWall : wall());
                    }
                }
            }
            plan.set(x0 + w / 2, H1, z0 + d - 1, i % 2 == 0 ? lamp : Blocks.BOOKSHELF.defaultBlockState());
            if (i % 2 == 1) {
                plan.set(x0 + 1, H1 + 1, z0 + 1, AIR);
                plan.set(x0 + 1, H1, z0 + 1, Blocks.BARREL.defaultBlockState());
                plan.chests.put(new BlockPos(x0 + 1, H1, z0 + 1), TheRift.id("chests/forest_dungeon/room"));
                plan.set(x0 + w - 1, H1, z0 + d - 1, lamp);
            }
            for (int k = 0; k < w - 1; k++) {
                if (k % 3 != 1) {
                    plan.set(x0 + 1 + k, H1 + 4, z0 + d / 2, axis(bone, Direction.Axis.X));
                }
            }
        }
    }

    /** Grove of giant mushrooms, to the south-west. */
    private void grove() {
        final BlockState stem = b("pulse_mushroom_stem"), cap = b("pulse_mushroom_block");
        for (int i = 0, grown = 0; i < 200 && grown < 9; i++) {
            final int x = between(14, 34), z = between(63, 88);
            if (cavernEdge(x, z) > 0.88 || riverDistance(x, z) < 6 || Math.abs(x - 12) < 5 || !dry(x, z, 1)) {
                continue;
            }
            final int t = between(4, 11), r = t > 7 ? 3 : 2;
            boolean clear = true;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    clear &= plan.air(x + dx, H1 + t, z + dz) && plan.air(x + dx, H1 + t - 1, z + dz) && plan.air(x + dx, H1 + t + 1, z + dz);
                }
            }
            if (!clear) {
                continue;
            }
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    final double e = Math.hypot(dx, dz);
                    if (e <= r + 0.3) {
                        plan.set(x + dx, H1 + t - (e > r - 0.8 ? 1 : 0), z + dz, cap);
                        if (random.nextInt(4) == 0 && plan.air(x + dx, H1, z + dz)) {
                            plan.set(x + dx, H1, z + dz, random.nextInt(3) == 0 ? mushroom : glow);
                        }
                    }
                }
            }
            fill(x, H1, z, x, H1 + t - 1, z, stem);
            grown++;
        }
    }

    /** Round watchtower, ripped open, with a ladder and a chest under its beacon. */
    private void tower(int cx, int cz) {
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int z = cz - 5; z <= cz + 5; z++) {
                final double r = Math.hypot(x - cx, z - cz);
                if (r > 4.5) {
                    continue;
                }
                plan.set(x, H1 - 1, z, tiles);
                final int high = 13 + (int) Math.round(3 * Math.sin(Math.atan2(z - cz, x - cx) + phase));
                for (int k = 0; k <= 18; k++) {
                    final boolean solid = r > 3.4 ? k <= high : k == 12;
                    if (solid || plan.touched(x, H1 + k, z)) {
                        plan.set(x, H1 + k, z, !solid ? AIR : k % 6 == 5 ? bricks : k == 12 ? planks : wall());
                    }
                }
            }
        }
        fill(cx - 5, H1, cz - 1, cx - 3, H1 + 3, cz + 1, AIR);
        fill(cx + 3, H1, cz, cx + 3, H1 + 12, cz, AIR);
        fill(cx + 4, H1, cz, cx + 4, H1 + 12, cz, bricks);
        fill(cx + 3, H1, cz, cx + 3, H1 + 12, cz, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.WEST));
        plan.set(cx, H1 + 13, cz, brickWall);
        plan.set(cx, H1 + 14, cz, lamp);
        putChest(cx - 2, H1 + 13, cz, Direction.EAST, "forest_dungeon/room");
        plan.set(cx, H1 + 6, cz, lamp);
        fill(cx, H1 + 7, cz, cx, H1 + 11, cz, Blocks.CHAIN.defaultBlockState());
    }

    private void bridge(int x) {
        for (int bx = x - 2; bx <= x + 2; bx++) {
            for (int z = 40; z <= 72; z++) {
                if (riverDistance(bx, z) < 6 && cavernEdge(bx, z) < 1) {
                    plan.set(bx, H1 - 1, z, tiles);
                    if (Math.abs(bx - x) == 2) {
                        plan.set(bx, H1, z, z % 4 == 0 ? pillar : brickWall);
                        if (z % 8 == 0) {
                            plan.set(bx, H1 + 1, z, lamp);
                        }
                    }
                }
            }
        }
    }

    private void root(int bx, int bz, double ph, double radius) {
        for (int y = H1 - 2; y < H1 + 34; y++) {
            final double t = (y - H1) / 32.0;
            final double cx = bx + 5 * Math.sin(t * 4 + ph) * (1 - t), cz = bz + 5 * Math.cos(t * 4 + ph) * (1 - t);
            final double r = radius * (t < 0.12 ? 2.0 - 8 * Math.max(0, t) : 1);
            for (int x = Mth.floor(cx - r); x <= cx + r + 1; x++) {
                for (int z = Mth.floor(cz - r); z <= cz + r + 1; z++) {
                    if (Math.hypot(x - cx, z - cz) <= r && (plan.air(x, y, z) || y < H1)) {
                        plan.set(x, y, z, log);
                    }
                }
            }
        }
    }

    private void deadTree(int x, int z, boolean big) {
        final int h = big ? between(11, 15) : between(7, 11), w = big ? 2 : 0;
        for (int dx = 0; dx <= w; dx++) {
            for (int dz = 0; dz <= w; dz++) {
                for (int y = H1; y <= H1 + h; y++) {
                    if (plan.air(x + dx, y, z + dz)) {
                        plan.set(x + dx, y, z + dz, big ? log : bone);
                    }
                }
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            final int y = H1 + h - between(1, 4), reach = big ? between(4, 7) : between(2, 4);
            for (int k = 1; k <= reach; k++) {
                final int bx = x + w / 2 + d.getStepX() * (k + w / 2), bz = z + w / 2 + d.getStepZ() * (k + w / 2), by = y + k / 2;
                if (!plan.air(bx, by, bz)) {
                    break;
                }
                plan.set(bx, by, bz, axis(bone, d.getAxis()));
                if (k == reach && plan.air(bx, by + 1, bz)) {
                    plan.set(bx, by + 1, bz, cluster);
                }
            }
        }
    }

    // --- Quarters ---

    /** The first three are in the axis of the rooms: you enter the mausoleum facing the effigy. */
    private static final int[][] CORRIDORS = {{84, 12, 98, 16, H1}, {122, 12, 127, 16, H1}, {151, 12, 156, 16, H1}, {137, 24, 141, 28, H1},
            {168, 24, 172, 28, H1}, {151, 38, 156, 42, H1}, {132, 106, 140, 110, H2}, {149, 92, 153, 98, H2}, {160, 78, 165, 82, H2},
            {169, 56, 173, 61, H1}, {177, 92, 181, 97, H2}};

    /** Doors of a room: where a corridor enters its wall. */
    private static List<ForestRooms.Door> doors(int x0, int z0, int x1, int z1, int y, boolean flip) {
        final List<ForestRooms.Door> doors = new ArrayList<>();
        for (int[] c : CORRIDORS) {
            final int ax = flip ? c[1] : c[0], az = flip ? c[0] : c[1], bx = flip ? c[3] : c[2], bz = flip ? c[2] : c[3];
            if (c[4] != y) {
                continue;
            }
            final int cx = (ax + bx) / 2, cz = (az + bz) / 2;
            if (cz > z0 && cz < z1 && (bx == x0 || ax == x1)) {
                doors.add(new ForestRooms.Door(bx == x0 ? x0 : x1, cz, bx == x0 ? 1 : -1, 0));
            } else if (cx > x0 && cx < x1 && (bz == z0 || az == z1)) {
                doors.add(new ForestRooms.Door(cx, bz == z0 ? z0 : z1, 0, bz == z0 ? 1 : -1));
            }
        }
        return doors;
    }

    /** Coordinates of a quarter and of its twin, symmetrical about the diagonal. */
    private void quarter(Quarter quarter, String name, int y, int[][] slots, boolean flip) {
        final List<ForestRooms.Room> pool = new ArrayList<>(List.of(quarter.rooms));
        for (int i = pool.size() - 1; i > 0; i--) {
            Collections.swap(pool, i, random.nextInt(i + 1));
        }
        // the tomb is used after the victory: always in the first room, like the forge in its own. Mine: near the forgotten workshop ({@link
        // CryptArena#rooms}); library: behind the arena
        for (ForestRooms.Room room : new ForestRooms.Room[]{ForestRooms.Room.TOMBS, ForestRooms.Room.FORGE}) {
            if (pool.contains(room)) {
                Collections.swap(pool, 0, pool.indexOf(room));
            }
        }
        for (int i = 0; i < slots.length; i++) {
            final int[] s = slots[i];
            final boolean last = i == slots.length - 1;
            final int x0 = flip ? s[1] : s[0], z0 = flip ? s[0] : s[1], x1 = flip ? s[3] : s[2], z1 = flip ? s[2] : s[3];
            new ForestRooms(this).build(pool.get(i), x0, z0, x1, z1, y, s[4], doors(x0, z0, x1, z1, y, flip));
            patina(x0, z0, x1, z1, y, s[4]);
            final String[] creatures = quarter.creatures;
            if (i > 0 || random.nextBoolean()) {
                cage(x0, z0, x1, z1, y, creatures[random.nextInt(creatures.length)]);
            }
            if (last) {
                cage(x0, z0, x1, z1, y, creatures[random.nextInt(creatures.length)]);
            }
            if (last || random.nextInt(10) < 7) {
                chest(x0, z0, x1, z1, y);
            }
        }
    }

    /** Centuries of neglect: rubble in the corners, hanging roots, cobwebs, moss. */
    void patina(int x0, int z0, int x1, int z1, int y, int h) {
        for (int i = 0; i < 4; i++) {
            final int cx = random.nextBoolean() ? x0 + 1 : x1 - 1, cz = random.nextBoolean() ? z0 + 1 : z1 - 1;
            final double r = 2 + random.nextDouble() * 2.5;
            for (int x = cx - 5; x <= cx + 5; x++) {
                for (int z = cz - 5; z <= cz + 5; z++) {
                    final int top = (int) Math.round(r - Math.hypot(x - cx, z - cz) + random.nextDouble() * 0.8);
                    for (int k = 0; k < top && k < 3; k++) {
                        if (plan.air(x, y + k, z) && !plan.air(x, y + k - 1, z)) {
                            plan.set(x, y + k, z, k == top - 1 && random.nextInt(3) == 0 ? brickSlab : random.nextInt(3) == 0 ? cracked : cobble);
                        }
                    }
                }
            }
        }
        final BlockState body = b("hanging_roots_plant"), tip = ROOT_TIP;
        for (int i = 0; i < 40; i++) {
            final int x = between(x0 + 1, x1 - 1), z = between(z0 + 1, z1 - 1), length = between(1, 3);
            int roof = 4;
            while (roof <= h && plan.air(x, y + roof, z)) {
                roof++;
            }
            if (roof < 7 || !plan.state(plan.code(x, y + roof, z)).isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                continue;
            }
            for (int k = 1; k <= length; k++) {
                plan.set(x, y + roof - k, z, k == length ? tip : body);
            }
        }
        for (int[] c : new int[][]{{x0 + 1, z0 + 2}, {x1 - 1, z1 - 2}, {x0 + 2, z1 - 1}, {x1 - 2, z0 + 1}}) {
            if (random.nextInt(3) > 0 && plan.air(c[0], y + h - 1, c[1])) {
                plan.set(c[0], y + h - 1, c[1], Blocks.COBWEB.defaultBlockState());
            }
        }
        for (int i = 0; i < 3; i++) {
            final int cx = between(x0 + 3, x1 - 3), cz = between(z0 + 3, z1 - 3);
            for (int x = cx - 2; x <= cx + 2; x++) {
                for (int z = cz - 2; z <= cz + 2; z++) {
                    if (random.nextInt(3) > 0 && plan.state(plan.code(x, y - 1, z)) == paving) {
                        plan.set(x, y - 1, z, moss);
                        if (plan.air(x, y, z) && random.nextInt(5) == 0) {
                            plan.set(x, y, z, random.nextBoolean() ? sprouts : mushroom);
                        }
                    }
                }
            }
        }
    }

    /** Root tip that no longer grows. */
    private static final BlockState ROOT_TIP = b("hanging_roots").setValue(net.minecraft.world.level.block.GrowingPlantHeadBlock.AGE, 25);

    /** No vine within reach in the arenas: you could climb it out of the guardian's reach. */
    private static boolean canHang(int x, int y, int z) {
        return !(Math.hypot(x - ARENA_X, z - ARENA_Z) < ARENA_R + 20 && y < 7 && along(x, z) > 9)
                && !(Math.hypot(x - CryptArena.X, z - CryptArena.Z) < CryptArena.RADIUS + 5 && y < CryptArena.FLOOR + 7);
    }

    /**
     * The dungeon reclaimed by the forest (asked by the team on 25 December 2026): ivy in curtains along the walls, roots on the ceiling, pale
     * lichen, moss at the foot of the walls. Only on empty cells, against a dungeon wall; none of these plants stops the player.
     */
    private void overgrowth() {
        final BlockState ivy = b("rift_ivy"), lichen = b("pale_lichen"), carpet = b("rift_moss_carpet"), body = b("hanging_roots_plant");
        final java.util.Set<BlockState> walls = java.util.Set.of(bricks, cracked, rooted, smooth, chiseled, slate, cobble, tiles),
                floors = java.util.Set.of(paving, tiles, cobble, bricks, cracked, slate);
        final java.util.Set<BlockPos> keep = new java.util.HashSet<>(GATE_CELLS);
        for (Side side : SIDES) {
            keep.addAll(side.door());
        }
        keep.addAll(plan.dynamic);
        keep.addAll(LIBRARY_DOOR);
        for (int x = DungeonPlan.MIN + 1; x < DungeonPlan.MIN + DungeonPlan.SIZE - 1; x++) {
            for (int z = DungeonPlan.MIN + 1; z < DungeonPlan.MIN + DungeonPlan.SIZE - 1; z++) {
                // some stretches overgrown, others bare
                final double patch = wave(x * 1.7 + 40, z * 1.7 - 25);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    final int nx = x + side.getStepX(), nz = z + side.getStepZ();
                    int run = 0;
                    for (int y = SURFACE - 7; y >= -1; y--) {
                        final BlockState here = plan.state(plan.code(x, y, z));
                        final boolean free = (plan.air(x, y, z) || here.is(ivy.getBlock())) && walls.contains(plan.state(plan.code(nx, y, nz)))
                                && canHang(x, y, z) && !CryptArena.isGate(new BlockPos(x, y, z)) && !keep.contains(new BlockPos(x, y, z));
                        if (!free) {
                            run = 0;
                            continue;
                        }
                        if (run > 0) {
                            run--;
                        } else if (late.nextInt(1000) < (patch > 0.1 ? 90 + 260 * patch : 9)) {
                            run = 1 + late.nextInt(patch > 0.1 ? 9 : 4);
                        } else {
                            if (plan.air(x, y, z) && late.nextInt(260) == 0) {
                                plan.set(x, y, z, lichen.setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(side), true));
                            }
                            continue;
                        }
                        plan.set(x, y, z, (here.is(ivy.getBlock()) ? here : ivy).setValue(net.minecraft.world.level.block.VineBlock.getPropertyForFace(side), true));
                    }
                }
                for (int y = SURFACE - 7; y >= 1; y--) {
                    if (!plan.air(x, y, z) || keep.contains(new BlockPos(x, y, z)) || CryptArena.isGate(new BlockPos(x, y, z))) {
                        continue;
                    }
                    final BlockState above = plan.state(plan.code(x, y + 1, z)), below = plan.state(plan.code(x, y - 1, z));
                    // nothing hangs in front of the tomb: it is visible from the entrance
                    final boolean view = x > 92 && x < 128 && z > 6 && z < 22 && y >= H1 && y < H1 + 9;
                    if (!view && walls.contains(above) && late.nextInt(1000) < 25 + 200 * Math.max(0, patch)) {
                        int clear = 1;
                        while (clear < 8 && plan.air(x, y - clear, z)) {
                            clear++;
                        }
                        final int length = Math.min(clear - 3, 1 + late.nextInt(4));
                        for (int k = 0; k < length; k++) {
                            plan.set(x, y - k, z, k == length - 1 ? ROOT_TIP : body);
                        }
                    } else if (floors.contains(below) && late.nextInt(100) < 12 + 70 * patch && !DungeonRules.inArena(new BlockPos(x, y, z))
                            && !CryptArena.inside(new BlockPos(x, y, z)) && (walls.contains(plan.state(plan.code(x + 1, y, z))) || walls.contains(plan.state(plan.code(x - 1, y, z)))
                            || walls.contains(plan.state(plan.code(x, y, z + 1))) || walls.contains(plan.state(plan.code(x, y, z - 1))))) {
                        plan.set(x, y, z, carpet);
                    }
                }
            }
        }
    }

    /** Lever of the quarter, displayed under a crystal canopy in the alcove of its lesson room ({@link DungeonLessons}), with a note. */
    private void treasure(BlockPos at, String quarter, boolean flip) {
        final int x = at.getX(), y = at.getY(), z = at.getZ();
        fill(x - 3, y, z - 3, x + 3, y + 6, z + 3, AIR);
        fill(x - 4, y - 2, z - 4, x + 3, y - 2, z + 3, slate);
        fill(x - 4, y - 1, z - 4, x + 3, y - 1, z + 3, tiles);
        fill(x - 2, y, z - 2, x + 2, y, z + 2, smooth);
        for (int d = -2; d <= 2; d++) {
            plan.set(x - 3, y, z + d, tileSlab);
            plan.set(x + d, y, z - 3, tileSlab);
        }
        for (int[] c : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            fill(x + c[0], y + 1, z + c[1], x + c[0], y + 3, z + c[1], pillar);
            plan.set(x + c[0], y + 4, z + c[1], lamp);
        }
        for (int d = -1; d <= 1; d++) {
            for (int[] p : new int[][]{{d, -2}, {d, 2}, {-2, d}, {2, d}}) {
                plan.set(x + p[0], y + 4, z + p[1], smooth);
            }
        }
        plan.set(x, y + 5, z, crystal);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            plan.set(x + dir.getStepX(), y + 5, z + dir.getStepZ(), dir == Direction.NORTH || dir == Direction.SOUTH ? bone : crystal);
        }
        DungeonHeart.drawDais(plan, new BlockPos(x, y + 2, z), quarter);
        // the chest is only loot
        putChest(x, y + 1, z + 2, Direction.NORTH, "forest_dungeon/" + quarter);
        // two lamps at the entrance of the quarter
        for (int side : new int[]{0, 1}) {
            final BlockPos p = y == H1 ? new BlockPos(85, H1 + 3, side == 0 ? 10 : 18) : new BlockPos(132, H2 + 3, side == 0 ? 104 : 112);
            plan.entrances.add(flip ? new BlockPos(p.getZ(), p.getY(), p.getX()) : p);
        }
    }

    private void putChest(int x, int y, int z, Direction facing, String table) {
        plan.set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        plan.chests.put(new BlockPos(x, y, z), TheRift.id("chests/" + table));
    }

    void chest(int x0, int z0, int x1, int z1, int y) {
        for (int i = 0; i < 40; i++) {
            final int x = between(x0 + 2, x1 - 2), z = z0 + 1;
            if (free(x, y, z) && free(x, y, z + 1) && plan.touched(x, y - 1, z) && !plan.air(x, y - 1, z) && !nearDoor(x, z, x0, z0, x1, z1)) {
                putChest(x, y, z, Direction.SOUTH, "forest_dungeon/room");
                return;
            }
        }
    }

    /** Middle of the walls: left free for the corridors. */
    private static boolean nearDoor(int x, int z, int x0, int z0, int x1, int z1) {
        final int mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
        return Math.abs(x - mx) < 5;
    }

    private boolean free(int x, int y, int z) {
        return plan.air(x, y, z) && plan.air(x, y + 1, z);
    }

    private void cage(int x0, int z0, int x1, int z1, int y, String creature) {
        for (int i = 0; i < 60; i++) {
            final int x = between(x0 + 4, x1 - 5), z = between(z0 + 4, z1 - 5);
            if (free(x, y, z) && free(x + 1, y, z) && free(x - 1, y, z) && free(x, y, z + 1) && free(x, y, z - 1)
                    && !plan.air(x, y - 1, z) && plan.state(plan.code(x, y - 1, z)) != water) {
                guard(x, y, z, creature);
                return;
            }
        }
    }

    private void guard(int x, int y, int z, String creature) {
        plan.set(x, y, z, b("creature_generator"));
        plan.generators.put(new BlockPos(x, y, z), TheRift.id(creature));
    }

    private void room(int x0, int z0, int x1, int z1, int y, int h) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                final boolean edge = x == x0 || z == z0 || x == x1 || z == z1;
                plan.set(x, y - 1, z, edge ? tiles : (x - x0) % 6 == 3 && (z - z0) % 6 == 3 ? smooth : ground());
                // ceiling: coffers of tiles and bricks
                plan.set(x, y + h, z, edge || (x - x0) % 6 == 0 || (z - z0) % 6 == 0 ? tiles : wall());
                for (int k = 0; k < h; k++) {
                    plan.set(x, y + k, z, !edge ? AIR : k == h - 1 || k == 0 ? tiles : wall());
                }
            }
        }
        for (int[] c : new int[][]{{x0 + 1, z0 + 1}, {x1 - 1, z0 + 1}, {x0 + 1, z1 - 1}, {x1 - 1, z1 - 1}}) {
            column(c[0], y, c[1], h, 1);
        }
        for (int x = x0 + 4; x < x1 - 1; x += 7) {
            plan.set(x, y + 4, z0, lamp);
            plan.set(x, y + 4, z1, lamp);
        }
        for (int z = z0 + 4; z < z1 - 1; z += 7) {
            plan.set(x0, y + 4, z, lamp);
            plan.set(x1, y + 4, z, lamp);
        }
    }

    /** Vaulted passage five blocks wide; its walls replace nothing. */
    private void corridor(int ax, int az, int bx, int bz, int y, boolean flip) {
        final int x0 = flip ? az : ax, z0 = flip ? ax : az, x1 = flip ? bz : bx, z1 = flip ? bx : bz;
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                final boolean in = x >= x0 && x <= x1 && z >= z0 && z <= z1;
                if (in) {
                    if (!plan.touched(x, y - 1, z) || plan.air(x, y - 1, z)) {
                        plan.set(x, y - 1, z, tiles);
                    }
                    fill(x, y, z, x, y + 4, z, AIR);
                    unless(x, y + 5, z, tiles);
                } else {
                    for (int k = -1; k <= 5; k++) {
                        unless(x, y + k, z, k == 2 && (x + z) % 5 == 0 ? lamp : wall());
                    }
                }
            }
        }
        // lintel: upper corners filled
        final boolean along = x1 - x0 > z1 - z0 || (x1 - x0 == z1 - z0);
        for (int k = 0; k <= Math.max(x1 - x0, z1 - z0); k++) {
            final int x = along ? x0 + k : x0, z = along ? z0 : z0 + k;
            if (along ? x > x1 : z > z1) {
                break;
            }
            plan.set(x, y + 4, z, smooth);
            plan.set(along ? x : x1, y + 4, along ? z1 : z, smooth);
        }
        // arches every four blocks, alcoves between them
        final int length = along ? x1 - x0 : z1 - z0;
        for (int k = 1; k < length; k++) {
            for (int side : new int[]{-1, 1}) {
                final int x = along ? x0 + k : side < 0 ? x0 - 1 : x1 + 1, z = along ? side < 0 ? z0 - 1 : z1 + 1 : z0 + k;
                final int qx = along ? x : x + side, qz = along ? z + side : z;
                boolean solid = true;
                for (int h = 0; h < 5; h++) {
                    solid &= !plan.air(x, y + h, z) && !plan.air(qx, y + h, qz);
                }
                if (!solid) {
                    continue;
                }
                if (k % 4 == 0) {
                    fill(x, y, z, x, y + 3, z, pillar);
                    plan.set(x, y + 3, z, lamp);
                } else if (k % 4 == 2) {
                    for (int h = 0; h < 5; h++) {
                        unless(qx, y + h, qz, wall());
                    }
                    fill(x, y + 1, z, x, y + 2, z, AIR);
                    plan.set(x, y + 1, z, switch (random.nextInt(4)) {
                        case 0 -> glow;
                        case 1 -> cluster;
                        case 2 -> brickWall;
                        default -> Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3)
                                .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true);
                    });
                }
            }
            if (k % 4 == 0) {
                final int x = along ? x0 + k : (x0 + x1) / 2, z = along ? (z0 + z1) / 2 : z0 + k;
                fill(along ? x : x0, y + 4, along ? z0 : z, along ? x : x1, y + 4, along ? z1 : z,
                        k == 0 || k + 4 > length ? chiseled : smooth);
                plan.set(x, y + 4, z, lamp);
            }
        }
    }

    // --- 7 and 8. Temple of the mechanism and great door ---

    private void temple() {
        room(96, 96, 132, 132, H2, 14);
        for (int[] c : new int[][]{{122, 104}, {104, 122}}) {
            column(c[0], H2, c[1], 14, 2);
            for (int k = 5; k < 14; k += 6) {
                fill(c[0], H2 + k, c[1], c[0] + 1, H2 + k, c[1] + 1, lamp);
            }
        }
        // lamps in the paving and in two rows on the wall
        for (int k = 99; k <= 129; k += 5) {
            for (int m : new int[]{99, 129}) {
                plan.set(k, H2 - 1, m, lamp);
                plan.set(m, H2 - 1, k, lamp);
            }
            for (int m : new int[]{96, 132}) {
                plan.set(k, H2 + 3, m, lamp);
                plan.set(m, H2 + 3, k, lamp);
            }
        }
        DungeonHeart.drawTemple(plan);
        greatDoor();
    }

    /** Great door: two leaves of petrified wood, a pink seal in the middle, in an arch of giant roots. */
    private void greatDoor() {
        // corner of the temple cut at an angle
        for (int x = 119; x <= 133; x++) {
            for (int z = 253 - x; z <= 133; z++) {
                for (int y = H2 - 2; y <= H2 + 15; y++) {
                    plan.set(x, y, z, y < H2 ? slate : wall());
                }
            }
        }
        // paved aisle from the grand staircase to the door
        for (int x = 98; x <= 130; x++) {
            for (int z = 98; z <= 130; z++) {
                final int n = x + z;
                final double w = Math.abs(z - x) * Math.sqrt(0.5);
                if (n > 252 || n < 204 || w > 3 || Math.max(x, z) >= 108 && Math.min(x, z) <= 119 && n < 240) {
                    continue;
                }
                plan.set(x, H2 - 1, z, w < 1.5 ? smooth : n % 5 < 2 ? lamp : tiles);
            }
        }
        DOOR.forEach((p, d) -> {
            final double w = Math.abs(p.getZ() - p.getX()) * Math.sqrt(0.5);
            plan.set(p.getX(), p.getY(), p.getZ(), d < 1.1 ? b("magenta_crystal_block") : d < 2 ? chiseled : d < 3.2 ? b("final_dungeon_door")
                    : d < 4 ? chiseled : w < 0.8 ? crystal : p.getY() == doorTop(w) || w > 5 ? smooth : Math.abs(w - 3.5) < 0.4 ? pillar : log);
        });
        // arch: a carved lip, then two roots meeting at the top
        for (int x = 108; x <= 132; x++) {
            for (int z = 108; z <= 132; z++) {
                final int n = x + z;
                final double w = (z - x) * Math.sqrt(0.5), aw = Math.abs(w);
                if (n < 245 || n > 252 || aw > 9.5) {
                    continue;
                }
                for (int y = H2; y < H2 + 14; y++) {
                    final double out = aw > 5.7 ? Math.hypot(aw - 5.7, Math.max(0, y - H2 - 6)) : y - doorTop(aw);
                    if (out <= 0) {
                        continue;
                    }
                    final double middle = 2 + 0.4 * Math.sin(y * 0.8 + phase), thick = (y < H2 + 4 ? 5.2 - (y - H2) * 0.5 : 3.6)
                            * Math.sqrt(Math.max(0, 1 - Math.pow((out - middle) / 2.1, 2)));
                    if (n > 252 - thick) {
                        plan.set(x, y, z, Math.floorMod(y * 2 + (int) Math.round(aw * 3), 11) == 0 ? crystal : log);
                    } else if (n >= 251 && out <= 1.2) {
                        plan.set(x, y, z, chiseled);
                    }
                }
            }
        }
        // braziers on each side of the aisle
        for (int[] c : new int[][]{{116, 126}, {126, 116}, {121, 119}, {119, 121}}) {
            if (Math.abs(c[0] - c[1]) < 6) {
                continue;
            }
            fill(c[0], H2, c[1], c[0], H2 + 1, c[1], pillar);
            plan.set(c[0], H2 + 2, c[1], lamp);
            plan.set(c[0], H2 + 3, c[1], cluster);
        }
        // large cogwheels on both sides: they turn as soon as the mechanism is powered
        for (int k : new int[]{113, 117}) {
            gear(131, H2 + 9, k, Direction.EAST);
            gear(k, H2 + 9, 131, Direction.SOUTH);
        }
    }

    /**
     * Large Create cogwheel in front of a wall, its shaft and its engine hidden behind it ({@code
     * create/DungeonDrive}).
     */
    void gear(int x, int y, int z, Direction out) {
        final Block large = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:large_cogwheel")),
                shaft = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:shaft")),
                drive = BuiltInRegistries.BLOCK.get(TheRift.id("dungeon_drive"));
        if (large == Blocks.AIR || shaft == Blocks.AIR || drive == Blocks.AIR) {
            return;
        }
        final Direction.Axis axis = out.getAxis();
        plan.set(x, y, z, axis(large.defaultBlockState(), axis));
        plan.set(x + out.getStepX(), y, z + out.getStepZ(), axis(shaft.defaultBlockState(), axis));
        plan.set(x + 2 * out.getStepX(), y, z + 2 * out.getStepZ(), drive.defaultBlockState().setValue(BlockStateProperties.AXIS, axis));
    }

    /** Grand diagonal staircase, from the columned square to the temple: half block by half block. */
    private void grandStair() {
        for (int x = 76; x <= 114; x++) {
            for (int z = 76; z <= 114; z++) {
                final int s = x + z - 160, side = Math.abs(x - z);
                if (s < 0 || s > 2 * (H1 - H2) || side > 8) {
                    continue;
                }
                // height of the top of the step, in half blocks below H1
                final double top = H1 - s / 2.0;
                final int block = Mth.floor(top);
                final boolean half = top - block > 0.25;
                if (side <= 6) {
                    final boolean inTemple = x > 96 && z > 96;
                    for (int y = H2; y < block; y++) {
                        if (y >= block - 3 || inTemple) {
                            plan.set(x, y, z, y == block - 1 ? tiles : slate);
                        }
                    }
                    // high mouth in the wall, then the vault comes down faster than the steps (asked by the team, 26
                    // December 2026)
                    final int roof = (inTemple ? block + 7 : Math.max(block + 7, H1 + 9 - Math.max(0, s - 14))) - (inTemple || side < 4 ? 0 : side < 6 ? 1 : 2);
                    for (int y = block; y < roof; y++) {
                        if (!plan.air(x, y, z)) {
                            plan.set(x, y, z, AIR);
                        }
                    }
                    if (half) {
                        plan.set(x, block, z, tileSlab);
                    }
                    if (side == 6) {
                        // handrail, a lamp every four blocks
                        plan.set(x, block, z, s % 6 == 0 ? pillar : brickWall);
                        if (s % 6 == 0) {
                            plan.set(x, block + 1, z, lamp);
                        }
                    }
                    for (int y = roof; y <= roof + 2; y++) {
                        unless(x, y, z, y > roof ? tiles : side == 0 && s % 6 == 0 ? lamp : tiles);
                    }
                } else {
                    for (int y = block - 3; y < Math.max(block + 8, H1 + 11 - Math.max(0, s - 14)); y++) {
                        unless(x, y, z, y == block + 3 && s % 6 == 1 || y == block + 8 && s % 6 == 4 ? lamp : wall());
                    }
                    if (side == 7 && s > 0 && s < 22 && cavernEdge(x, z) < 1) {
                        // the hole was hard to see when passing by (asked by the team, 26 December 2026): parapet and lamps
                        // above the floor
                        plan.set(x, H1, z, smooth);
                        plan.set(x, H1 + 1, z, s % 5 == 2 ? pillar : brickWall);
                        plan.set(x, H1 + 2, z, s % 5 == 2 ? lamp : AIR);
                    }
                }
            }
        }
        stairGate();
    }

    /** Portico above the first step, visible from afar in the cavern, and a line of light on the floor from the square. */
    private void stairGate() {
        for (int x = 66; x <= 96; x++) {
            for (int z = 66; z <= 96; z++) {
                final int s = x + z - 160, side = Math.abs(x - z);
                if (s >= -3 && s <= 5 && side <= 15 && cavernEdge(x, z) < 0.97) {
                    for (int y = side > 8 || s < 0 ? H1 : H1 + 3; y <= H1 + 12; y++) {
                        if (plan.touched(x, y, z)) {
                            plan.set(x, y, z, AIR);
                        }
                    }
                }
            }
        }
        for (boolean flip : new boolean[]{false, true}) {
            final int x = flip ? 74 : 85, z = flip ? 85 : 74;
            fill(x - 1, H1, z - 1, x + 3, H1, z + 3, chiseled);
            fill(x, H1 + 1, z, x + 2, H1 + 10, z + 2, pillar);
            for (int k = 0; k < 4; k++) {
                plan.set(x - 1 + 4 * (k & 1), H1 + 1, z - 1 + 4 * (k >> 1), lamp);
            }
            for (int h : new int[]{4, 8}) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    plan.set(x + 1 + dir.getStepX(), H1 + h, z + 1 + dir.getStepZ(), lamp);
                }
            }
        }
        // slanted lintel from one pillar to the other, and three hanging lamps
        for (int k = 0; k <= 10; k++) {
            for (int w = 0; w < 3; w++) {
                final int x = 75 + k + (w > 0 ? 1 : 0), z = 85 - k + (w > 1 ? 1 : 0);
                fill(x, H1 + 9, z, x, H1 + 10, z, w == 1 && k == 5 ? chiseled : tiles);
                plan.set(x, H1 + 11, z, tileSlab);
            }
            if (k == 2 || k == 5 || k == 8) {
                fill(76 + k, H1 + 7, 85 - k, 76 + k, H1 + 8, 85 - k, brickWall);
                plan.set(76 + k, H1 + 6, 85 - k, lamp);
            }
        }
        for (int k = 71; k <= 79; k += 2) {
            plan.set(k, H1 - 1, k, lamp);
        }
        porch();
    }

    /**
     * Walls and roof from the portico to the rock face: the portico is the facade of the staircase, not a frame placed in front (asked by the team, 26
     * December 2026).
     */
    private void porch() {
        final java.util.Set<BlockState> built = java.util.Set.of(pillar, chiseled, tiles, lamp, tileSlab, brickWall);
        for (int x = 70; x <= 100; x++) {
            for (int z = 70; z <= 100; z++) {
                final int s = x + z - 160, side = Math.abs(x - z);
                if (s < 1 || s > 26 || side > 13 || cavernEdge(x, z) >= 1) {
                    continue;
                }
                for (int y = side > 8 ? H1 - 1 : H1 + 3; y <= H1 + 11; y++) {
                    if (built.contains(plan.state(plan.code(x, y, z)))) {
                        continue;
                    }
                    if (y == H1 + 11) {
                        if (plan.air(x, y, z)) {
                            plan.set(x, y, z, tileSlab);
                        }
                    } else if (y >= H1 + 9) {
                        plan.set(x, y, z, side == 0 && s % 6 == 0 && y == H1 + 9 ? lamp : y == H1 + 10 ? wall() : tiles);
                    } else if (side > 8) {
                        plan.set(x, y, z, y == H1 ? tiles : y == H1 + 8 ? smooth : s % 6 == 1 ? pillar : side == 9 && y == H1 + 4 && s % 6 == 4 ? lamp : wall());
                    } else {
                        plan.set(x, y, z, AIR);
                    }
                }
            }
        }
    }

    // --- 9. Guardian's well and arena ---

    /** Middle of the well going down from the great door to the arena. */
    public static final int WELL_X = 138, WELL_Z = 138;
    private static final double WELL_R = 10.2;
    /** Height of the balcony the great door opens onto. */
    static final int BALCONY = H2 - 4;

    /** Side room of the arena: (x, z) first cell on the axis, (dx, dz) towards the back. u: width (-7..7), v: depth. */
    public record Side(int x, int z, int dx, int dz) {
        public static final int HALF = 7, DEPTH = 13, HEIGHT = 8;

        BlockPos at(int u, int h, int v) {
            return new BlockPos(x + dx * v - dz * u, h, z + dz * v + dx * u);
        }

        boolean contains(BlockPos p) {
            final int v = (p.getX() - x) * dx + (p.getZ() - z) * dz, u = (p.getZ() - z) * dx - (p.getX() - x) * dz;
            return p.getY() >= 0 && p.getY() <= HEIGHT + 1 && v >= -4 && v <= DEPTH && Math.abs(u) <= (v < 0 ? 2 : HALF + 1);
        }

        /** Roots closing the passage. */
        List<BlockPos> door() {
            final List<BlockPos> cells = new ArrayList<>();
            for (int u = -2; u <= 2; u++) {
                for (int h = 1; h <= 5; h++) {
                    cells.add(at(u, h, -3));
                    cells.add(at(u, h, -2));
                }
            }
            return cells;
        }
    }

    /** Singing crystals, broken conduit, steles ({@link ArenaTrial}). */
    public static final Side[] SIDES = {new Side(ARENA_X - ARENA_R - 4, ARENA_Z, -1, 0), new Side(ARENA_X, ARENA_Z - ARENA_R - 4, 0, -1),
            new Side(ARENA_X, ARENA_Z + ARENA_R + 4, 0, 1)};

    /** Passage from the well to the arena, at an angle: distance along the axis and offset from the axis. */
    private static final double GATE_LENGTH = Math.hypot(ARENA_X - WELL_X, ARENA_Z - WELL_Z), GATE_X = (ARENA_X - WELL_X) / GATE_LENGTH,
            GATE_Z = (ARENA_Z - WELL_Z) / GATE_LENGTH;
    private static final java.util.Set<BlockPos> GATE = new java.util.LinkedHashSet<>();

    static {
        for (int x = WELL_X; x <= ARENA_X; x++) {
            for (int z = WELL_Z; z <= ARENA_Z; z++) {
                final double s = along(x, z), w = Math.abs(across(x, z));
                if (s >= 10.8 && s < 12.7 && w <= 4.8) {
                    for (int y = 1; y <= gateTop(w); y++) {
                        GATE.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
    }

    private static double along(int x, int z) {
        return (x - WELL_X) * GATE_X + (z - WELL_Z) * GATE_Z;
    }

    private static double across(int x, int z) {
        return (z - WELL_Z) * GATE_X - (x - WELL_X) * GATE_Z;
    }

    /** Opening of the well on the great door's side. */
    private static boolean inEntry(int x, int z) {
        return along(x, z) < -5 && Math.abs(across(x, z)) <= 5.6;
    }

    /** Top of the pointed arch at this distance from the axis. */
    private static int gateTop(double w) {
        return w <= 4.5 ? (int) Math.round(9 - Math.max(0, w - 1) * 1.1) : 0;
    }

    /** Cells the roots close during the fight. */
    static java.util.List<BlockPos> gate() {
        return GATE_CELLS;
    }

    private static final List<BlockPos> GATE_CELLS = List.copyOf(GATE);

    static BlockPos gateMiddle() {
        return BlockPos.containing(WELL_X + GATE_X * 11.8, 2, WELL_Z + GATE_Z * 11.8);
    }

    /**
     * At the bottom of the well, in front of the arena's passage: clear of the middle root (4.5 blocks) and of the
     * passage's roots.
     */
    static BlockPos gateFront() {
        return BlockPos.containing(WELL_X + GATE_X * 7.5, 1, WELL_Z + GATE_Z * 7.5);
    }

    /**
     * Round well twenty blocks across: a giant root in the middle, two staircases along the wall from the great door's balcony,
     * Create cogwheels that start with the mechanism, statues and the guardian's face above the passage.
     */
    private void well() {
        final int top = H2 + 13;
        for (int x = WELL_X - 12; x <= WELL_X + 12; x++) {
            for (int z = WELL_Z - 12; z <= WELL_Z + 12; z++) {
                final double d = Math.hypot(x - WELL_X, z - WELL_Z);
                if (d > WELL_R + 1.5) {
                    continue;
                }
                final boolean in = d <= WELL_R, entry = inEntry(x, z);
                fill(x, -2, z, x, -1, z, slate);
                plan.set(x, 0, z, d < 4.6 ? moss : Math.abs(d - 7.5) < 0.6 ? ((x * 3 + z * 5) % 4 == 0 ? lamp : smooth) : in ? ground() : tiles);
                for (int y = 1; y <= top; y++) {
                    if (in) {
                        plan.set(x, y, z, y == top ? tiles : AIR);
                    } else if (!(entry && y >= BALCONY && y < H2 + 11)) {
                        plan.set(x, y, z, y % 7 == 0 ? bricks : wall());
                    }
                }
            }
        }
        // behind the great door: four blocks to go down, by half steps, then a balcony over the void
        for (int x = WELL_X - 20; x <= WELL_X; x++) {
            for (int z = WELL_Z - 20; z <= WELL_Z; z++) {
                final int n = x + z - 254;
                final double w = Math.abs(across(x, z)), d = Math.hypot(x - WELL_X, z - WELL_Z);
                if (n < 1 || w > 7.6 || d <= WELL_R || along(x, z) > -5 || w > 5.6 && d <= WELL_R + 1.5) {
                    continue;
                }
                final double height = Math.max(BALCONY, H2 - n / 2.0);
                final int block = Mth.floor(height);
                for (int y = BALCONY - 3; y <= H2 + 11; y++) {
                    plan.set(x, y, z, w > 5.6 ? (y == block + 3 && n % 3 == 0 ? lamp : wall()) : y < block ? (y == block - 1 ? tiles : slate)
                            : y == block && height > block ? tileSlab : y < H2 + 11 ? AIR : w < 1 && n % 3 == 0 ? lamp : tiles);
                }
            }
        }
        stairs(false);
        stairs(true);
        // middle root
        for (int y = -1; y < top; y++) {
            final double r = 2.6 + (y < 5 ? (5 - y) * 0.35 : 0) + 0.4 * Math.sin(y * 0.7);
            for (int x = WELL_X - 6; x <= WELL_X + 6; x++) {
                for (int z = WELL_Z - 6; z <= WELL_Z + 6; z++) {
                    final double a = Math.atan2(z - WELL_Z, x - WELL_X), d = Math.hypot(x - WELL_X, z - WELL_Z);
                    if (d < r + 0.5 * Math.sin(a * 4 + y * 0.35 + phase)) {
                        plan.set(x, y, z, (int) (y + a * 3) % 9 == 0 && d > r - 1 && y > 1 ? crystal : log);
                    }
                }
            }
        }
        // ring of lamps on the ceiling
        for (int i = 0; i < 12; i++) {
            final int x = (int) Math.round(WELL_X + 7 * Math.cos(i * Math.PI / 6)), z = (int) Math.round(WELL_Z + 7 * Math.sin(i * Math.PI / 6));
            fill(x, top - 2, z, x, top - 1, z, brickWall);
            plan.set(x, top - 3, z, lamp);
        }
        // lamps in the wall, in a spiral, and at floor level
        for (int i = 0; i < 80; i++) {
            final double a = i * 0.79;
            final int x = (int) Math.round(WELL_X + 10.9 * Math.cos(a)), z = (int) Math.round(WELL_Z + 10.9 * Math.sin(a)), y = 2 + i * 29 / 80;
            if (Math.hypot(x - WELL_X, z - WELL_Z) > WELL_R && along(x, z) < 9.5 && !plan.air(x, y, z) && !(inEntry(x, z) && y >= BALCONY - 1)) {
                plan.set(x, y, z, lamp);
            }
        }
        // pointed passage to the arena, under the guardian's face
        for (int x = WELL_X; x <= ARENA_X; x++) {
            for (int z = WELL_Z; z <= ARENA_Z; z++) {
                final double s = along(x, z), w = across(x, z);
                if (s < 8.8 || s > 14.6 || Math.abs(w) > 6.5 || Math.hypot(x - ARENA_X, z - ARENA_Z) < ARENA_R) {
                    continue;
                }
                final int high = gateTop(Math.abs(w));
                for (int y = 1; y <= 12; y++) {
                    if (y <= high) {
                        plan.set(x, y, z, AIR);
                    } else if (s > 10) {
                        plan.set(x, y, z, y == high + 1 ? s < 11.2 ? chiseled : smooth : wall());
                    }
                }
                fill(x, -2, z, x, -1, z, slate);
                plan.set(x, 0, z, Math.abs(w) < 1 ? smooth : tiles);
            }
        }
        face();
        statues();
        gears();
    }

    /**
     * One of the twin staircases, the other being its reflection across the diagonal: a straight flight along one side from the
     * balcony, a landing in the corner, a second flight down to the floor. Straight flights, because a helix gave crooked steps and
     * two-block gaps. The first step is level with the balcony, the last one rests on the floor: you climb without jumping.
     */
    private void stairs(boolean mirror) {
        final BlockState step = b("forest_dungeon_tile_stairs");
        final int landing = BALCONY - 9;
        for (int p = -10; p <= 10; p++) {
            for (int q = -10; q <= 2; q++) {
                // the way runs around a square inscribed in the well: railing 6 from the middle, steps beyond
                final int ring = q <= -5 ? Math.max(Math.abs(p), -q) : p;
                if (Math.hypot(p, q) > WELL_R || ring < 6 || p < -4 && q > -5) {
                    continue;
                }
                final boolean first = q <= -5 && p >= -4 && p <= 4, second = q > -5;
                // block walked on
                final int y = p < -4 ? BALCONY - 1 : first ? BALCONY - 1 - (p + 4) : second ? landing - 1 - (q + 4) : landing - 1;
                final int x = WELL_X + (mirror ? q : p), z = WELL_Z + (mirror ? p : q);
                if (ring == 6) {
                    if (y < 3) {
                        continue;
                    }
                    plan.set(x, y, z, smooth);
                    plan.set(x, y - 1, z, bricks);
                    plan.set(x, y - 2, z, bone);
                    final boolean post = first ? p % 4 == 0 : second ? q % 4 == 0 : Math.abs(p) == -q;
                    plan.set(x, y + 1, z, post ? pillar : brickWall);
                    if (post) {
                        plan.set(x, y + 2, z, lamp);
                    }
                    continue;
                }
                // step turned towards the top of its flight
                plan.set(x, y, z, first ? step.setValue(StairBlock.FACING, mirror ? Direction.NORTH : Direction.WEST)
                        : second ? step.setValue(StairBlock.FACING, mirror ? Direction.WEST : Direction.NORTH) : tiles);
                if (y > 1) {
                    plan.set(x, y - 1, z, bricks);
                }
            }
        }
        // the corner of the landing, dug in the round wall: without it, only one block of width was left (the team's feedback of 25
        // December 2026)
        for (int p = 5; p <= 10; p++) {
            for (int q = -10; q <= -5; q++) {
                if (Math.hypot(p, q) <= WELL_R) {
                    continue;
                }
                final int x = WELL_X + (mirror ? q : p), z = WELL_Z + (mirror ? p : q);
                final boolean edge = p == 10 || q == -10;
                for (int y = landing - 2; y <= landing + 6; y++) {
                    plan.set(x, y, z, edge || y == landing + 6 || y == landing - 2 ? (y == landing + 2 && p - q == 18 ? lamp : bricks)
                            : y == landing - 1 ? tiles : AIR);
                }
            }
        }
        // the great door's opening overhangs the second step by one block
        for (int y = BALCONY - 1; y < H2 + 11; y++) {
            plan.set(WELL_X + (mirror ? -10 : -3), y, WELL_Z + (mirror ? -3 : -10), wall());
        }
    }

    /**
     * The guardian's face, carved in the wall above the passage: brow, dead eye sockets, a maw that is the pointed
     * arch.
     */
    private void face() {
        final String[] rows = {
                "..#.........#..",
                ".##.........##.",
                ".###.......###.",
                "..###.....###..",
                "...#########...",
                "..###########..",
                "..##ooo#ooo##..",
                "..##ooo#ooo##..",
                "..#####.#####..",
                "...###.#.###..."};
        for (int row = 0; row < rows.length; row++) {
            for (int c = 0; c < 15; c++) {
                final char ch = rows[row].charAt(c);
                if (ch == '.') {
                    continue;
                }
                final double w = c - 7;
                for (double s = 8.6; s <= 11; s += 0.5) {
                    // follows the curve of the wall
                    final double bow = Math.sqrt(Math.max(0, WELL_R * WELL_R - w * w));
                    if (s < bow - (ch == 'o' ? -0.6 : row > 3 ? 1.6 : 0.8)) {
                        continue;
                    }
                    final int x = (int) Math.round(WELL_X + GATE_X * s - GATE_Z * w), z = (int) Math.round(WELL_Z + GATE_Z * s + GATE_X * w);
                    plan.set(x, 20 - row, z, ch == 'o' ? crystal : row < 4 ? log : row == 4 ? chiseled : smooth);
                }
            }
        }
    }

    /** Six stone guardians at the foot of the well, turned towards the passage. */
    private void statues() {
        for (int i = 0; i < 6; i++) {
            final double side = i % 2 == 0 ? 1 : -1, r = 5.9, a = Math.atan2(GATE_Z, GATE_X) + side * (0.62 + (i / 2) * 0.55);
            final int x = (int) Math.round(WELL_X + r * Math.cos(a)), z = (int) Math.round(WELL_Z + r * Math.sin(a));
            if (!plan.air(x, 5, z) || !plan.air(x, 6, z)) {
                continue;
            }
            plan.set(x, 1, z, smooth);
            fill(x, 2, z, x, 3, z, pillar);
            plan.set(x, 4, z, chiseled);
            plan.set(x, 5, z, i < 2 ? cluster : boneSlab);
        }
    }

    /** Create cogwheels along the walls of the well, two per side, away from the staircases. */
    private void gears() {
        for (int y : new int[]{20, 26}) {
            gear(WELL_X + 3, y, WELL_Z - 9, Direction.NORTH);
            gear(WELL_X - 9, y, WELL_Z + 3, Direction.WEST);
        }
        for (int y : new int[]{13, 19}) {
            gear(WELL_X + 9, y, WELL_Z - 3, Direction.EAST);
            gear(WELL_X - 3, y, WELL_Z + 9, Direction.SOUTH);
        }
    }

    /** Pillars of the arena, in a circle. */
    static final int PILLARS = 12;

    /** Corner (smallest x, smallest z) of pillar {@code i}, two blocks per side, at floor level. */
    static BlockPos pillar(int i) {
        final double t = i * Math.PI / 6 + 0.26;
        return new BlockPos((int) Math.round(ARENA_X + 22 * Math.cos(t)), ARENA_Y, (int) Math.round(ARENA_Z + 22 * Math.sin(t)));
    }

    private void arena() {
        final int r = ARENA_R;
        for (int x = ARENA_X - r - 2; x <= ARENA_X + r + 2; x++) {
            for (int z = ARENA_Z - r - 2; z <= ARENA_Z + r + 2; z++) {
                final double d = Math.hypot(x - ARENA_X, z - ARENA_Z);
                if (d > r + 1.6) {
                    continue;
                }
                plan.set(x, -2, z, slate);
                plan.set(x, -1, z, slate);
                // glowing circles in the paving
                final double a = Math.atan2(z - ARENA_Z, x - ARENA_X);
                final int step = (int) Math.floor((a + Math.PI) * d / 3);
                final boolean ring = Math.abs(d - 9) < 0.6 || Math.abs(d - 18) < 0.6 || Math.abs(d - 26.5) < 0.6;
                plan.set(x, 0, z, d > r - 1 ? tiles : ring ? (step % 2 == 0 ? lamp : smooth) : d < 5 ? moss
                        : Math.abs(d - 13.5) < 0.6 ? smooth : ground());
                final int ceiling = 17 + (int) Math.round(8 * Math.sqrt(Math.max(0, 1 - (d / r) * (d / r))));
                for (int y = 1; y <= ceiling + 1; y++) {
                    final boolean solid = d > r || y >= ceiling;
                    if (solid) {
                        plan.set(x, y, z, y == 8 || y == 16 ? bricks : (y == 5 || y == 12) && (x * 3 + z) % 6 == 0 && d <= r + 0.8 ? lamp
                                : y > 17 ? (random.nextInt(5) == 0 ? log : slate) : wall());
                    } else {
                        plan.set(x, y, z, AIR);
                    }
                }
            }
        }
        // ring of crystals hanging from the ceiling, above the guardian
        for (int i = 0; i < 24; i++) {
            final int x = (int) Math.round(ARENA_X + 8 * Math.cos(i * Math.PI / 12)), z = (int) Math.round(ARENA_Z + 8 * Math.sin(i * Math.PI / 12));
            plan.set(x, 17, z, i % 2 == 0 ? lamp : crystal);
            if (i % 6 == 0) {
                int y = 18;
                while (plan.air(x, y, z)) {
                    plan.set(x, y++, z, brickWall);
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            final int x = (int) Math.round(ARENA_X + 3 * Math.cos(i * Math.PI / 4)), z = (int) Math.round(ARENA_Z + 3 * Math.sin(i * Math.PI / 4));
            plan.set(x, 19, z, lamp);
            int y = 20;
            while (plan.air(x, y, z)) {
                plan.set(x, y++, z, brickWall);
            }
        }
        // pillars, some already broken; a crystal brazier between each two
        final int[] heights = {14, 13, 4, 3, 13, 14, 5, 14, 14, 13, 3, 14};
        final int shift = random.nextInt(12);
        for (int a = 0; a < PILLARS; a++) {
            final int x = pillar(a).getX(), z = pillar(a).getZ();
            final int h = heights[(a + shift) % 12];
            column(x, 1, z, h, 2);
            if (h > 9) {
                fill(x, h + 1, z, x + 1, h + 1, z + 1, lamp);
            } else {
                plan.set(x, h + 1, z, cluster);
            }
        }
        for (Side side : SIDES) {
            side(side);
        }
        well();
    }

    /** Gate of the library, in the arena wall facing the first puzzle room: it opens when the guardian dies. */
    static final List<BlockPos> LIBRARY_DOOR = libraryDoor();

    private static List<BlockPos> libraryDoor() {
        final List<BlockPos> cells = new ArrayList<>();
        for (int y = 1; y <= 5; y++) {
            for (int z = ARENA_Z - 2; z <= ARENA_Z + 2; z++) {
                cells.add(new BlockPos(ARENA_X + ARENA_R + 1, y, z));
            }
        }
        return List.copyOf(cells);
    }

    /**
     * Workbench of the library, under the gallery, between two posts: the workshop is at floor level, its back to the books. It was in the first room
     * of the prisons before 26 December 2026 (asked by the team). It runs without energy after the victory ({@link DungeonHeart#isForge}).
     */
    private void workbench(int x, int z) {
        fill(x, 1, z, x + 3, 4, z + 2, AIR);
        for (int side : new int[]{x, x + 3}) {
            plan.set(side, 1, z, bonePlanks);
            plan.set(side, 2, z, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, side == x ? 3 : 2)
                    .setValue(BlockStateProperties.LIT, true));
        }
        plan.set(x + 1, 1, z, b("rift_workshop").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        plan.set(x + 2, 1, z, Blocks.SMITHING_TABLE.defaultBlockState());
        // light set in the gallery's floor
        plan.set(x + 1, 6, z + 1, lamp);
        plan.set(x + 2, 6, z + 1, lamp);
        plan.forge = new BlockPos(x + 1, 1, z);
    }

    /**
     * Library behind the arena (asked by the team, 26 December 2026): the first guardian's reward is no longer found at the second's.
     */
    private void library() {
        final int x0 = ARENA_X + ARENA_R + 2, x1 = x0 + 18, z0 = ARENA_Z - 13, z1 = ARENA_Z + 13;
        new ForestRooms(this).build(ForestRooms.Room.BOOKS, x0, z0, x1, z1, 1, 13, List.of(new ForestRooms.Door(x0, ARENA_Z, 1, 0)));
        patina(x0, z0, x1, z1, 1, 13);
        workbench(x0 + 9, z0 + 2);
        chest(x0, z0, x1, z1, 1);
        // recess of five blocks, framed
        for (int x = x0 - 2; x <= x0; x++) {
            for (int z = ARENA_Z - 3; z <= ARENA_Z + 3; z++) {
                final boolean in = Math.abs(z - ARENA_Z) <= 2;
                plan.set(x, 0, z, tiles);
                for (int y = 1; y <= 6; y++) {
                    if (in && y < 6) {
                        plan.set(x, y, z, AIR);
                    } else if (x > x0 - 2) {
                        plan.set(x, y, z, y == 6 ? Math.abs(z - ARENA_Z) == 3 ? lamp : chiseled : pillar);
                    }
                }
            }
        }
        for (BlockPos p : LIBRARY_DOOR) {
            plan.set(p.getX(), p.getY(), p.getZ(), CryptArena.gateBlock());
        }
    }

    private void put(Side side, int u, int h, int v, BlockState state) {
        final BlockPos p = side.at(u, h, v);
        plan.set(p.getX(), p.getY(), p.getZ(), state);
    }

    /** Puzzle room: rounded shell, passage closed by roots, then what the puzzle needs. */
    private void side(Side side) {
        final int half = Side.HALF, depth = Side.DEPTH, high = Side.HEIGHT;
        for (int v = -4; v <= depth; v++) {
            for (int u = -half - 1; u <= half + 1; u++) {
                if (v < 0) {
                    if (Math.abs(u) > 3) {
                        continue;
                    }
                    for (int h = -1; h <= 7; h++) {
                        final boolean open = Math.abs(u) <= 2 && h >= 1 && h <= 5;
                        put(side, u, h, v, h < 0 ? slate : open ? AIR : h == 0 ? smooth : h == 6 ? v == -4 || v == -1 ? chiseled : smooth : Math.abs(u) == 3 ? pillar : wall());
                    }
                    continue;
                }
                final boolean corner = Math.abs(u) + Math.max(0, Math.abs(v - 6) - 0) > 12;
                final boolean edge = v == depth || Math.abs(u) == half + 1 || corner || v == 0 && Math.abs(u) > 2;
                put(side, u, -1, v, slate);
                put(side, u, 0, v, edge ? tiles : (u + v) % 4 == 0 ? smooth : ground());
                for (int h = 1; h <= high + 1; h++) {
                    final boolean roof = h > high - (Math.abs(u) > 4 ? 1 : 0);
                    put(side, u, h, v, edge || roof ? (h == 4 && (u + v + 20) % 4 == 0 ? lamp : h == 1 ? tiles : wall()) : AIR);
                }
            }
        }
        for (int u : new int[]{-3, 3}) {
            for (int v : new int[]{3, 9}) {
                put(side, u, high, v, lamp);
            }
        }
        if (side == SIDES[0]) {
            for (int i = 0; i < 4; i++) {
                put(side, ArenaTrial.CRYSTALS[i], 1, ArenaTrial.CRYSTAL_V, chiseled);
                final BlockState note = i == 0 ? crystal : i == 1 ? b("magenta_crystal_block") : i == 2 ? b("rift_crystal_block") : lamp;
                put(side, ArenaTrial.CRYSTALS[i], 2, ArenaTrial.CRYSTAL_V, note);
                put(side, ArenaTrial.CRYSTALS[i], 3, ArenaTrial.CRYSTAL_V, note);
            }
        } else if (side == SIDES[1]) {
            final int v = ArenaTrial.PANEL_V, edge = ArenaTrial.PANEL_W / 2 + 1;
            for (int c = 0; c < ArenaTrial.PANEL_W * ArenaTrial.PANEL_H; c++) {
                live(side, ArenaTrial.panelU(c), ArenaTrial.panelH(c), v, b("rift_conduit_t2"));
                live(side, ArenaTrial.panelU(c), ArenaTrial.panelH(c), v + 1, chiseled);
            }
            for (int h = 1; h <= ArenaTrial.PANEL_H; h++) {
                live(side, -edge, h, v, h == ArenaTrial.PANEL_H ? b("magenta_crystal_block") : pillar);
                live(side, edge, h, v, h == 1 ? b("geode_shell") : pillar);
            }
        } else {
            for (int u : ArenaTrial.STELES) {
                for (int v : new int[]{ArenaTrial.STELE_V, ArenaTrial.FRESCO_V}) {
                    final boolean fresco = v == ArenaTrial.FRESCO_V;
                    fill(side, u, 1, v, fresco ? 2 : 1, chiseled);
                    put(side, u, fresco ? 3 : 2, v, smooth);
                    put(side, u, fresco ? 4 : 3, v, Blocks.MAGENTA_CANDLE.defaultBlockState());
                }
            }
        }
    }

    private void live(Side side, int u, int h, int v, BlockState state) {
        put(side, u, h, v, state);
        plan.dynamic.add(side.at(u, h, v));
    }

    private void fill(Side side, int u, int h0, int v, int h1, BlockState state) {
        for (int h = h0; h <= h1; h++) {
            put(side, u, h, v, state);
        }
    }

    // --- 1. World tree ---

    private void tree() {
        final int cx = TREE, cz = TREE;
        // cleared ground around the trunk, and no cave or pond under the entrance
        for (int x = cx - 36; x <= cx + 36; x++) {
            for (int z = cz - 36; z <= cz + 36; z++) {
                final double d = Math.hypot(x - cx, z - cz);
                if (d < 36) {
                    for (int y = SURFACE - 12; y <= SURFACE; y++) {
                        plan.rock(x, y, z);
                    }
                }
                if (d < 24) {
                    fill(x, SURFACE + 1, z, x, SURFACE + 60, z, AIR);
                }
            }
        }
        // hollow trunk, root buttresses, broken top
        for (int y = SURFACE - 8; y < SURFACE + 48; y++) {
            final double t = y - SURFACE;
            final double r = t < 9 ? 18 - Math.max(0, t) * 0.62 : 12.4 - (t - 9) * 0.06;
            for (int x = cx - 24; x <= cx + 24; x++) {
                for (int z = cz - 24; z <= cz + 24; z++) {
                    final double a = Math.atan2(z - cz, x - cx), d = Math.hypot(x - cx, z - cz);
                    final double edge = r + (t < 9 ? 2.2 : 1.1) * Math.sin(a * 6 + phase) + 0.6 * wave(x * 3, y * 2);
                    if (d >= edge) {
                        continue;
                    }
                    final boolean broken = t > 38 && random.nextDouble() < (t - 38) * 0.11 * (0.7 + 0.6 * Math.sin(a * 2 + phase));
                    if (d < 10.4 && t >= 0) {
                        plan.set(x, y, z, t == 0 ? (random.nextInt(6) == 0 ? cobble : paving) : AIR);
                    } else if (!broken) {
                        plan.set(x, y, z, log);
                    }
                }
            }
        }
        // two pointed entrances, between the roots
        for (int s : new int[]{1, -1}) {
            for (int k = 9; k < 26; k++) {
                for (int w = -4; w <= 4; w++) {
                    for (int y = SURFACE + 1; y <= SURFACE + 9 - Math.abs(w); y++) {
                        // diagonal axis
                        final int x = cx + (int) Math.round(s * k * 0.7071 - w * 0.7071), z = cz + (int) Math.round(s * k * 0.7071 + w * 0.7071);
                        if (plan.state(plan.code(x, y, z)) == log) {
                            plan.set(x, y, z, AIR);
                        }
                    }
                }
            }
            for (int w : new int[]{-6, 6}) {
                final int x = cx + (int) Math.round(s * 21 * 0.7071 - w * 0.7071), z = cz + (int) Math.round(s * 21 * 0.7071 + w * 0.7071);
                fill(x, SURFACE - 3, z, x, SURFACE + 3, z, pillar);
                plan.set(x, SURFACE + 4, z, lamp);
            }
        }
        // main branches: thick, forked, clumps of crystal at the end
        for (int i = 0; i < 9; i++) {
            branch(cx, SURFACE + between(20, 42), cz, phase + i * Math.PI * 2 / 9 + random.nextDouble() * 0.4, 9, between(21, 31), 2.1, true);
        }
        shaft();
    }

    private void branch(double x, double y, double z, double angle, int from, int to, double radius, boolean fork) {
        double rise = 0.25;
        for (int k = 0; k < to; k++) {
            angle += (random.nextDouble() - 0.5) * 0.16;
            rise = Math.min(0.85, rise + 0.018);
            x += Math.cos(angle);
            z += Math.sin(angle);
            y += k < from ? 0 : rise;
            if (k < from) {
                continue;
            }
            final double part = (k - from) / (double) (to - from), r = Math.max(0.45, radius * (1 - 0.8 * part));
            final BlockState wood = axis(part < 0.3 && fork ? log : bone, Math.abs(Math.cos(angle)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z);
            ball(x, y, z, r, wood);
            if (fork && (k == from + 6 || k == from + 11)) {
                branch(x, y, z, angle + (k == from + 6 ? 0.9 : -0.9), 0, between(8, 13), r * 0.8, false);
            }
            if (random.nextInt(5) == 0 && plan.touched((int) x, (int) y, (int) z)) {
                unless((int) x, (int) (y + r) + 1, (int) z, cluster);
            }
        }
        // tuft
        for (int i = 0; i < 4; i++) {
            ball(x + random.nextInt(5) - 2, y + random.nextInt(3), z + random.nextInt(5) - 2, 0.9 + random.nextDouble() * 0.7, crystal);
        }
    }

    private void ball(double cx, double cy, double cz, double r, BlockState state) {
        for (int x = Mth.floor(cx - r); x <= cx + r; x++) {
            for (int y = Mth.floor(cy - r); y <= cy + r; y++) {
                for (int z = Mth.floor(cz - r); z <= cz + r; z++) {
                    if (Math.pow(x + 0.5 - cx, 2) + Math.pow(y + 0.5 - cy, 2) + Math.pow(z + 0.5 - cz, 2) <= Math.max(0.75, r * r)
                            && plan.code(x, y, z) <= DungeonPlan.AIR && Math.hypot(x - TREE, z - TREE) > 10.4) {
                        plan.set(x, y, z, state);
                    }
                }
            }
        }
    }

    /** Well under the tree: main root in the middle and spiral staircase of half slabs, from the cavern to the tree. */
    private void shaft() {
        final int cx = TREE, cz = TREE;
        for (int x = cx - 11; x <= cx + 11; x++) {
            for (int z = cz - 11; z <= cz + 11; z++) {
                final double d = Math.hypot(x - cx, z - cz);
                if (d > 10.4) {
                    continue;
                }
                for (int y = H1; y <= SURFACE; y++) {
                    if (d > 8.4) {
                        if (y > H1 + 20 && !plan.air(x, y, z) && y < SURFACE) {
                            plan.set(x, y, z, log);
                        }
                    } else {
                        plan.set(x, y, z, AIR);
                    }
                }
                if (d <= 3.1) {
                    fill(x, H1 - 2, z, x, SURFACE + 5 + (int) (4 * (1 - d / 3)), z, log);
                } else if (d <= 8.4) {
                    // a half-block step every 0.17 rad: one turn climbs 18 blocks
                    double a = Math.atan2(z - cz, x - cx) - Math.PI / 4;
                    while (a < 0) {
                        a += Math.PI * 2;
                    }
                    for (int turn = 0; turn < 3; turn++) {
                        final int halves = (int) Math.floor((a + turn * Math.PI * 2) / 0.17);
                        final double top = H1 + halves * 0.5;
                        if (halves < 1 || top > SURFACE + 1) {
                            continue;
                        }
                        final int block = Mth.floor(top);
                        if (halves % 2 == 1) {
                            plan.set(x, block, z, tileSlab);
                        }
                        plan.set(x, block - 1, z, block - 1 == SURFACE ? paving : tiles);
                        if (block - 2 >= H1) {
                            plan.set(x, block - 2, z, bone);
                        }
                        if (d > 7.6 && block < SURFACE) {
                            plan.set(x, block, z, brickWall);
                            if (halves % 8 == 0) {
                                plan.set(x, block + 1, z, lamp);
                            }
                        }
                    }
                }
            }
        }
    }
}
