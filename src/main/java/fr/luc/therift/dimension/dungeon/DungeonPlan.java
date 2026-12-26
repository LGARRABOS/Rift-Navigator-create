package fr.luc.therift.dimension.dungeon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Donjon entier dessine en memoire, en coordonnees locales (voir {@link DungeonSite}) : chaque tronçon n'en recopie que sa
 * part ({@link DungeonStructure}), et la protection des murs s'en sert pour reconnaitre les blocs d'origine. Case 0 : pas
 * touchee ; {@link #SHELL} : roche de la coque, posee seulement la ou il y a du vide ou de l'eau.
 */
public final class DungeonPlan {
    public static final int MIN = -20, SIZE = 240, MIN_Y = -8, SIZE_Y = 150;
    static final short NOTHING = 0, SHELL = 1, AIR = 2;

    private final short[] cells = new short[SIZE * SIZE * SIZE_Y];
    private final List<BlockState> palette = new ArrayList<>(List.of(Blocks.VOID_AIR.defaultBlockState(),
            Blocks.VOID_AIR.defaultBlockState(), Blocks.AIR.defaultBlockState()));
    private final Map<BlockState, Short> index = new HashMap<>(Map.of(Blocks.AIR.defaultBlockState(), AIR));

    /** Coffres et leur table de butin, generateurs et leur creature (coordonnees locales). */
    public final Map<BlockPos, ResourceLocation> chests = new HashMap<>();
    public final Map<BlockPos, ResourceLocation> generators = new HashMap<>();

    /** Lampes a l'entree des quartiers. */
    public final List<BlockPos> entrances = new ArrayList<>();
    /** Leviers et leur quartier ; cases qui changent avec l'avancement ({@link DungeonHeart}) ; atelier de la forge. */
    public final Map<BlockPos, Integer> levers = new HashMap<>();
    public final java.util.Set<BlockPos> dynamic = new java.util.HashSet<>();
    public BlockPos forge;
    /** Table d'enchantement des archives, milieu du gisant des cryptes, filons de la mine : pour apres la victoire. */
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

    /** Roche a poser seulement s'il y a du vide ou de l'eau, sur une case libre. */
    void rock(int x, int y, int z) {
        if (inside(x, y, z) && !touched(x, y, z)) {
            cells[at(x, y, z)] = SHELL;
        }
    }

    /** Coque de roche de trois blocs autour de tout ce qui est enterre : ni grotte ni vide contre les salles. */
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
