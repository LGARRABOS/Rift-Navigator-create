package team.useless.therift.dimension.reef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import team.useless.therift.dimension.content.ReefDungeonContent;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reef dungeon drawn in memory, in local coordinates ({@link ReefSite}). Each chunk copies its share of it ({@link
 * ReefStructure}), and the wall protection uses it to recognise the original blocks.
 */
public final class ReefPlan {
    public static final int MIN = ReefSite.MIDDLE - ReefSite.REACH, SIZE = 2 * ReefSite.REACH + 1, MIN_Y = 3, SIZE_Y = 210;
    /** Not touched; rock placed only where there is void or water; empty; lake water at generation. */
    public static final short NOTHING = 0, ROCK = 1, AIR = 2, LAKE = 3;

    private final short[] cells = new short[SIZE * SIZE * SIZE_Y];
    private final List<BlockState> palette = new ArrayList<>();
    private final Map<BlockState, Short> index = new HashMap<>();

    /** Chests and their table; creatures placed when a player approaches; spawners. */
    public final Map<BlockPos, ResourceLocation> chests = new HashMap<>();
    public final Map<BlockPos, ResourceLocation> mobs = new HashMap<>();
    /** Places of the ruined town where a creature always comes back. */
    public final Map<BlockPos, ResourceLocation> posts = new HashMap<>();
    public final Map<BlockPos, ResourceLocation> generators = new HashMap<>();
    /** Columns of water falling into the lake: one per arch (0 to 3, in the order they dry up), then the colossus. */
    public final List<List<BlockPos>> falls = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    /** Top of the trickle of each falling column, by (x, z); filled on the first call to {@link #fallAt}. */
    private Map<Long, Fall> columns;

    record Fall(int which, BlockPos top) {
    }

    /** Trickle falling in this column, or null. */
    @javax.annotation.Nullable
    Fall fallAt(int x, int z) {
        if (columns == null) {
            final Map<Long, Fall> all = new HashMap<>();
            for (int i = 0; i < falls.size(); i++) {
                for (BlockPos p : falls.get(i)) {
                    all.put(net.minecraft.world.level.ChunkPos.asLong(p.getX(), p.getZ()), new Fall(i, p));
                }
            }
            columns = all;
        }
        return columns.get(net.minecraft.world.level.ChunkPos.asLong(x, z));
    }

    /** Water feeding each waterfall: it disappears with it. */
    public final List<List<BlockPos>> springs = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    /** Great valves, in order: gardens, canals, wheels, drowned city. */
    public final BlockPos[] valves = new BlockPos[4];
    /** Doors, by name ({@link ReefDungeon}): cells closed by a grate or a seal. */
    public final Map<String, List<BlockPos>> gates = new HashMap<>();
    public final Lesson[] lessons = new Lesson[4];
    /** Mouths of the first two rooms, under the ceiling: water falls from them and rises in the room. Column room: one per valve, same order. */
    public final List<List<BlockPos>> spouts = List.of(new ArrayList<>(), new ArrayList<>());
    /** Statues of the canal room; machine and trials of the wheel zone. */
    final ReefStones.Plan stones = new ReefStones.Plan();
    final ReefMill.Plan mill = new ReefMill.Plan();
    /** Seals of the secret alcoves, one per wing; chest of the keepers. */
    public final BlockPos[] seals = new BlockPos[4];
    public BlockPos guardians;
    /** Curtains of the canal room; conduit of the lock, from bottom to top. */
    public final List<List<BlockPos>> curtains = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    public final List<BlockPos> well = new ArrayList<>();
    /** Water falling from the ceiling of the temple of the spring into the conduit, while it fills. */
    public final List<BlockPos> pour = new ArrayList<>();
    /** Rooms that close on whoever walks in. */
    final List<ReefTraps.Trap> traps = new ArrayList<>();
    /** The three basins of the lock, their valves, and the water height the mosaic shows. */
    public final List<List<BlockPos>> basins = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    public final List<BlockPos> basinValves = new ArrayList<>();
    /** Valves of the drowned room, and indicators above its grate. */
    public final List<BlockPos> diveValves = new ArrayList<>(), diveLamps = new ArrayList<>();
    public final int[] basinGoal = new int[3];
    /** Shells of the pearl garden. */
    public final List<BlockPos> shells = new ArrayList<>();
    /** Cells that change with progress: protected even if the block is no longer that of the plan. */
    public final Set<BlockPos> dynamic = new HashSet<>();

    /**
     * Lesson trial at the end of a wing: the room, its valves or other markers, the entrance one returns to on failure. {@code
     * marks}: rooms 1 and 2, the valves; room 3, the mouth of the ball; room 4, the shells then the crabs.
     */
    public record Lesson(BlockPos min, BlockPos max, List<BlockPos> marks, BlockPos back) {
        public boolean contains(BlockPos p) {
            return p.getX() >= min.getX() && p.getX() <= max.getX() && p.getY() >= min.getY() && p.getY() <= max.getY()
                    && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
        }
    }

    /** Bounds of each buried wing; nothing for the gardens. */
    final net.minecraft.world.level.levelgen.structure.BoundingBox[] wings = new net.minecraft.world.level.levelgen.structure.BoundingBox[4];

    /** Wing containing this cell, 0 otherwise. */
    int wingOf(BlockPos p) {
        for (int i = 1; i < 4; i++) {
            if (wings[i] != null && wings[i].isInside(p)) {
                return i;
            }
        }
        return 0;
    }

    /** Columns of the bay: their air is the void outside, not a room. */
    private final boolean[] outside = new boolean[SIZE * SIZE];

    void outside(int x, int z) {
        outside[(x - MIN) * SIZE + z - MIN] = true;
    }

    /** Last ground block placed by the plan, or 0. */
    private final short[] ground = new short[SIZE * SIZE];

    void ground(int x, int z, int top) {
        ground[(x - MIN) * SIZE + z - MIN] = (short) top;
    }

    int ground(int x, int z) {
        return ground[(x - MIN) * SIZE + z - MIN];
    }

    boolean isOutside(int x, int z) {
        return x >= MIN && x < MIN + SIZE && z >= MIN && z < MIN + SIZE && outside[(x - MIN) * SIZE + z - MIN];
    }

    /** Blocks placed only in the void: the island's rock, if already there, keeps them hidden. */
    private final Map<BlockState, Short> soft = new HashMap<>();
    private final Set<Short> softCodes = new HashSet<>();

    void soft(int x, int y, int z, BlockState state) {
        if (code(x, y, z) == NOTHING) {
            put(x, y, z, soft.computeIfAbsent(state, s -> {
                palette.add(s);
                softCodes.add((short) (palette.size() - 1));
                return (short) (palette.size() - 1);
            }));
        }
    }

    boolean isSoft(short code) {
        return code == ROCK || softCodes.contains(code);
    }

    /** Openwork block of the lake, that carries the water of its own cell. */
    boolean isSunk(short code) {
        final BlockState state = state(code);
        return state.hasProperty(ReefDungeonContent.WET) && state.getValue(ReefDungeonContent.WET);
    }

    ReefPlan() {
        final BlockState none = Blocks.VOID_AIR.defaultBlockState();
        palette.addAll(List.of(none, none, Blocks.AIR.defaultBlockState(), none));
        index.put(Blocks.AIR.defaultBlockState(), AIR);
    }

    static boolean inside(int x, int y, int z) {
        return x >= MIN && x < MIN + SIZE && z >= MIN && z < MIN + SIZE && y >= MIN_Y && y < MIN_Y + SIZE_Y;
    }

    private static int at(int x, int y, int z) {
        return ((x - MIN) * SIZE + z - MIN) * SIZE_Y + y - MIN_Y;
    }

    public short code(int x, int y, int z) {
        return inside(x, y, z) ? cells[at(x, y, z)] : NOTHING;
    }

    public short code(BlockPos p) {
        return code(p.getX(), p.getY(), p.getZ());
    }

    BlockState state(short code) {
        return palette.get(code);
    }

    int paletteSize() {
        return palette.size();
    }

    void set(int x, int y, int z, BlockState state) {
        put(x, y, z, index.computeIfAbsent(state, s -> {
            palette.add(s);
            return (short) (palette.size() - 1);
        }));
    }

    void put(int x, int y, int z, short code) {
        if (inside(x, y, z)) {
            cells[at(x, y, z)] = code;
        }
    }

    void rock(int x, int y, int z) {
        if (code(x, y, z) == NOTHING) {
            put(x, y, z, ROCK);
        }
    }

    List<BlockPos> gate(String name) {
        return gates.computeIfAbsent(name, k -> new ArrayList<>());
    }

    /** Three-block rock shell around the buried rooms: no cave or void against them. */
    void addShell(int below) {
        for (int pass = 0; pass < 3; pass++) {
            final short mark = (short) (Short.MAX_VALUE - pass);
            for (int x = 1; x < SIZE - 1; x++) {
                for (int z = 1; z < SIZE - 1; z++) {
                    if (outside[x * SIZE + z]) {
                        continue;
                    }
                    final int column = (x * SIZE + z) * SIZE_Y;
                    for (int y = 1; y < below - MIN_Y; y++) {
                        final int i = column + y;
                        if (cells[i] == NOTHING && (solid(i + 1, mark) || solid(i - 1, mark) || solid(i + SIZE_Y, mark)
                                || solid(i - SIZE_Y, mark) || solid(i + SIZE * SIZE_Y, mark) || solid(i - SIZE * SIZE_Y, mark))) {
                            cells[i] = mark;
                        }
                    }
                }
            }
        }
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] > Short.MAX_VALUE - 3) {
                cells[i] = ROCK;
            }
        }
    }

    private boolean solid(int i, short mark) {
        return cells[i] != NOTHING && cells[i] != mark && cells[i] != ROCK && !(cells[i] == AIR && outside[i / SIZE_Y])
                // the ground is not a room: otherwise a low rock wall ran around it
                && (ground[i / SIZE_Y] == 0 || i % SIZE_Y + MIN_Y < ground[i / SIZE_Y] - 5);
    }
}
