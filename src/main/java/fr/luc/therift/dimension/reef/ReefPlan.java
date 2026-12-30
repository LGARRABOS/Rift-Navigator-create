package fr.luc.therift.dimension.reef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Donjon des recifs dessine en memoire, en coordonnees locales ({@link ReefSite}). Chaque tronçon en recopie sa part
 * ({@link ReefStructure}), et la protection des murs s'en sert pour reconnaitre les blocs d'origine.
 */
public final class ReefPlan {
    public static final int MIN = ReefSite.MIDDLE - ReefSite.REACH, SIZE = 2 * ReefSite.REACH + 1, MIN_Y = 3, SIZE_Y = 210;
    /** Pas touchee ; roche posee seulement la ou il y a du vide ou de l'eau ; vide ; eau du lac a la generation. */
    public static final short NOTHING = 0, ROCK = 1, AIR = 2, LAKE = 3;

    private final short[] cells = new short[SIZE * SIZE * SIZE_Y];
    private final List<BlockState> palette = new ArrayList<>();
    private final Map<BlockState, Short> index = new HashMap<>();

    /** Coffres et leur table ; creatures posees quand un joueur approche ; generateurs. */
    public final Map<BlockPos, ResourceLocation> chests = new HashMap<>();
    public final Map<BlockPos, ResourceLocation> mobs = new HashMap<>();
    public final Map<BlockPos, ResourceLocation> generators = new HashMap<>();
    /** Colonnes d'eau qui tombent dans le lac : une par arche (0 a 3, dans l'ordre ou elles tarissent), puis le colosse. */
    public final List<List<BlockPos>> falls = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    /** Haut du filet de chaque colonne qui tombe, par (x, z) ; rempli au premier appel de {@link #fallAt}. */
    private Map<Long, Fall> columns;

    record Fall(int which, BlockPos top) {
    }

    /** Filet qui tombe dans cette colonne, ou null. */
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

    /** Eau qui alimente chaque chute : elle disparait avec elle. */
    public final List<List<BlockPos>> springs = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    /** Grandes vannes, dans l'ordre : jardins, canaux, roues, cite noyee. */
    public final BlockPos[] valves = new BlockPos[4];
    /** Portes, par nom ({@link ReefDungeon}) : cases fermees par une grille ou un sceau. */
    public final Map<String, List<BlockPos>> gates = new HashMap<>();
    public final Lesson[] lessons = new Lesson[4];
    /** Bouches des deux premieres salles, sous le plafond : l'eau en tombe et monte dans la salle. Salle des colonnes : une par vanne, meme ordre. */
    public final List<List<BlockPos>> spouts = List.of(new ArrayList<>(), new ArrayList<>());
    /** Trappes des rigoles au-dessus de chaque roue, dans l'ordre ou elles s'ouvrent. */
    public final List<List<BlockPos>> jets = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    /** Sceaux des alcoves secretes, un par aile ; coffre des gardiens. */
    public final BlockPos[] seals = new BlockPos[4];
    public BlockPos guardians;
    /** Rideaux et vannes de la salle des canaux, roues et vannes de la salle des roues ; conduit de l'ecluse, du bas vers le haut. */
    public final List<List<BlockPos>> curtains = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    public final List<BlockPos> curtainValves = new ArrayList<>(), wheels = new ArrayList<>(), wheelValves = new ArrayList<>(), well = new ArrayList<>();
    /** Les trois bassins de l'ecluse, leurs vannes, et la hauteur d'eau que montre la mosaique. */
    public final List<List<BlockPos>> basins = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    public final List<BlockPos> basinValves = new ArrayList<>();
    /** Vannes de la salle noyee, et temoins au-dessus de sa grille. */
    public final List<BlockPos> diveValves = new ArrayList<>(), diveLamps = new ArrayList<>();
    /** Temple du lac ({@link ReefTemple}), etages dans l'ordre ou le lac les decouvre : vannes, bouches du plafond, morceau de cloche a prendre, puis sa place au clocher. */
    public final List<List<BlockPos>> templeValves = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>()), templeSpouts = List.of(new ArrayList<>(), new ArrayList<>()),
            bell = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    public final BlockPos[] relics = new BlockPos[3];
    public final List<BlockPos> templeLamps = new ArrayList<>();
    public final int[] basinGoal = new int[3];
    /** Coquillages du jardin de nacre. */
    public final List<BlockPos> shells = new ArrayList<>();
    /** Cases qui changent avec l'avancement : protegees meme si le bloc n'est plus celui du plan. */
    public final Set<BlockPos> dynamic = new HashSet<>();

    /**
     * Epreuve d'apprentissage au bout d'une aile : la salle, ses vannes ou autres reperes, l'entree ou l'on revient en cas d'echec.
     * {@code marks} : salle 1 et 2, les vannes ; salle 3, la bouche de la boule ; salle 4, les coquilles puis les crabes.
     */
    public record Lesson(BlockPos min, BlockPos max, List<BlockPos> marks, BlockPos back) {
        public boolean contains(BlockPos p) {
            return p.getX() >= min.getX() && p.getX() <= max.getX() && p.getY() >= min.getY() && p.getY() <= max.getY()
                    && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
        }
    }

    /** Emprise de chaque aile enterree ; rien pour les jardins. */
    final net.minecraft.world.level.levelgen.structure.BoundingBox[] wings = new net.minecraft.world.level.levelgen.structure.BoundingBox[4];

    /** Aile qui contient cette case, 0 sinon. */
    int wingOf(BlockPos p) {
        for (int i = 1; i < 4; i++) {
            if (wings[i] != null && wings[i].isInside(p)) {
                return i;
            }
        }
        return 0;
    }

    /** Colonnes de la baie : leur air est le vide de dehors, pas une salle. */
    private final boolean[] outside = new boolean[SIZE * SIZE];

    void outside(int x, int z) {
        outside[(x - MIN) * SIZE + z - MIN] = true;
    }

    /** Dernier bloc du sol pose par le plan, ou 0. */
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

    /** Blocs poses seulement dans le vide : la roche de l'ile, si elle est deja la, les garde caches. */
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

    /** Coque de roche de trois blocs autour des salles enterrees : ni grotte ni vide contre elles. */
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
                // le sol n'est pas une salle : sinon un muret de roche en faisait le tour
                && (ground[i / SIZE_Y] == 0 || i % SIZE_Y + MIN_Y < ground[i / SIZE_Y] - 5);
    }
}
