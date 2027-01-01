package team.useless.therift.dimension.dungeon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Whole dungeon drawn in memory, in local coordinates (see {@link DungeonSite}): each chunk copies only its share ({@link
 * DungeonStructure}), and the wall protection uses it to recognise the original blocks. Cell 0: not touched; {@link
 * #SHELL}: shell rock, placed only where there is void or water.
 */
public final class DungeonPlan {
    public static final int MIN = -20, SIZE = 240, MIN_Y = -8, SIZE_Y = 150;
    static final short NOTHING = 0, SHELL = 1, AIR = 2;

    private final short[] cells = new short[SIZE * SIZE * SIZE_Y];
    private final List<BlockState> palette = new ArrayList<>(List.of(Blocks.VOID_AIR.defaultBlockState(),
            Blocks.VOID_AIR.defaultBlockState(), Blocks.AIR.defaultBlockState()));
    private final Map<BlockState, Short> index = new HashMap<>(Map.of(Blocks.AIR.defaultBlockState(), AIR));

    /** Chests and their loot table, spawners and their creature (local coordinates). */
    public final Map<BlockPos, ResourceLocation> chests = new HashMap<>();
    public final Map<BlockPos, ResourceLocation> generators = new HashMap<>();

    /** Lamps at the entrance of the quarters. */
    public final List<BlockPos> entrances = new ArrayList<>();
    /** Levers and their quarter; cells that change with the progress ({@link DungeonHeart}); forge workshop. */
    public final Map<BlockPos, Integer> levers = new HashMap<>();
    public final java.util.Set<BlockPos> dynamic = new java.util.HashSet<>();
    public BlockPos forge;
    /** Enchanting table of the archives, middle of the crypts' effigy, veins of the mine: for after the victory. */
    public BlockPos library, tomb;
    public final java.util.Set<BlockPos> veins = new java.util.HashSet<>();

    static boolean inside(int x, int y, int z) {
        return x >= MIN && x < MIN + SIZE && z >= MIN && z < MIN + SIZE && y >= MIN_Y && y < MIN_Y + SIZE_Y;
    }

    private static int at(int x, int y, int z) {
        return ((x - MIN) * SIZE + z - MIN) * SIZE_Y + y - MIN_Y;
    }

    short code(int x, int y, int z) {
        return inside(x, y, z) ? cells[at(x, y, z)] : NOTHING;
    }

    BlockState state(short code) {
        return palette.get(code);
    }

    int paletteSize() {
        return palette.size();
    }

    boolean touched(int x, int y, int z) {
        return code(x, y, z) != NOTHING;
    }

    boolean air(int x, int y, int z) {
        return code(x, y, z) == AIR;
    }

    void set(int x, int y, int z, BlockState state) {
        if (inside(x, y, z)) {
            cells[at(x, y, z)] = index.computeIfAbsent(state, s -> {
                palette.add(s);
                return (short) (palette.size() - 1);
            });
        }
    }

    /** Rock to place only if there is void or water, on a free cell. */
    void rock(int x, int y, int z) {
        if (inside(x, y, z) && !touched(x, y, z)) {
            cells[at(x, y, z)] = SHELL;
        }
    }

    /** Three-block rock shell around everything buried: no cave or void against the rooms. */
    void addShell(int below) {
        for (int pass = 0; pass < 3; pass++) {
            final short mark = (short) (Short.MAX_VALUE - pass);
            for (int x = 1; x < SIZE - 1; x++) {
                for (int z = 1; z < SIZE - 1; z++) {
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
                cells[i] = SHELL;
            }
        }
    }

    private boolean solid(int i, short mark) {
        return cells[i] != NOTHING && cells[i] != mark;
    }
}
