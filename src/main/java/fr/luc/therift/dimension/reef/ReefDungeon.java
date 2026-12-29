package fr.luc.therift.dimension.reef;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.BiomeContent;
import fr.luc.therift.dimension.content.DungeonContent;
import fr.luc.therift.dimension.content.MechanicsContent;
import fr.luc.therift.dimension.content.ReefContent;
import fr.luc.therift.dimension.content.ReefDungeonContent;
import fr.luc.therift.dimension.content.TerrainContent;
import fr.luc.therift.dimension.content.WoodContent;
import fr.luc.therift.dimension.world.GiantTerrain;
import fr.luc.therift.dimension.world.ReefTerrain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluids;

/**
 * Donjon des recifs (premier des quatre, proposition version 3 validee par Luc le 27 decembre 2026), dessine en memoire dans un
 * {@link ReefPlan} : un lac de 90 blocs ou dort un temple noye, un colosse qui y verse l'eau, une ville haute, des jardins en terrasses,
 * trois ailes enterrees, l'arene de l'Ermite des lagons suspendue au-dessus du vide et la citerne de l'Ermite des profondeurs sous le lac.
 * Coordonnees : voir {@link ReefSite}. Maquette d'origine : {@code vue3.js}, {@code ailes2.js}, {@code arene2.js}, {@code ex2.js}.
 */
public final class ReefDungeon {
    /** Dernier bloc de sol autour du lac ; rayon du lac ; fond. */
    public static final int SURFACE = 102, R = 45, FLOOR = 42;
    /** Dernier bloc d'eau selon le nombre de vannes fermees ; corniche decouverte a chaque etage. */
    public static final int[] WATER = {100, 85, 70, 55, FLOOR}, LEDGE = {86, 71, 56};
    /** Arene : milieu, rayon, sol ; hauteur d'un socle ; niveau d'eau le plus haut pendant la crue (blocs au-dessus du sol). */
    public static final int AX = 83, AZ = 83, AR = 36, AY = 26, PLINTH = 6, FLOOD = 5;
    /** Citerne, sous le lac : sol, plafond, rayon. Escalier exterieur au nord. */
    public static final int CY = 8, CTOP = 34, CR = 40, SHAFT_Z = -54, TUNNEL = 36;
    public static final int[][] MOUTHS = {{-37, 0}, {0, -37}, {37, 4}, {4, 37}};
    public static final int[][] EMPTY_SHELLS = {{-25, -13}, {18, -24}, {-13, 27}};
    public static final int[][] BELLS = {{-20, 2}, {2, -20}, {20, -1}, {-1, 20}};
    /** Noms des portes. */
    public static final String BOTTOM = "bottom", ARENA = "arena", FOUNTAIN = "fountain", SLAB = "slab", PEARLS = "pearls", TEMPLE = "temple";
    private static final double SQRT2 = Math.sqrt(2), RAD = Math.PI / 180;
    /** Angle, hauteur et demi-largeur des arches, dans l'ordre ou elles tarissent. */
    private static final int[][] ARCHES = {{300, 56, 15}, {150, 56, 15}, {263, 64, 17}, {187, 64, 17}};

    private static final ReefPlan[] CACHE = new ReefPlan[2];
    private static final ReefSite[] KEYS = new ReefSite[2];

    private final ReefPlan plan = new ReefPlan();
    private final ReefSite site;
    private final RandomSource random;

    private final BlockState bricks, cracked, rooted, mossy, chiseled, pillar, tiles, paving, smooth, lamp, bronze, grille, water, fall, stone, mossStone,
            moss, dirt, sand, gravel, sandstone, plank, log, glass, cloud, slab, base, capital, panel, medallion, ceiling, trim, sluice, wall;

    private ReefDungeon(ReefSite site) {
        this.site = site;
        this.random = RandomSource.create(site.seed());
        final DungeonContent.Family f = DungeonContent.FAMILIES.get(DungeonContent.Theme.REEF);
        bricks = f.bricks().get().defaultBlockState();
        cracked = f.crackedBricks().get().defaultBlockState();
        rooted = f.specialBricks().get().defaultBlockState();
        mossy = ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState();
        chiseled = f.chiseledBricks().get().defaultBlockState();
        pillar = f.pillar().get().defaultBlockState();
        tiles = f.tiles().get().defaultBlockState();
        paving = f.paving().get().defaultBlockState();
        smooth = f.smoothStone().get().defaultBlockState();
        lamp = f.lamp().get().defaultBlockState();
        slab = f.smoothSlab().get().defaultBlockState();
        bronze = ReefDungeonContent.BRONZE.get().defaultBlockState();
        grille = ReefDungeonContent.GRILLE.get().defaultBlockState();
        water = water();
        fall = falling();
        stone = block("riftstone");
        mossStone = BiomeContent.MOSSY_RIFTSTONE.get().defaultBlockState();
        moss = BiomeContent.GOLDEN_MOSS_BLOCK.get().defaultBlockState();
        dirt = TerrainContent.RIFT_DIRT.get().defaultBlockState();
        sand = ReefContent.REEF_SAND.get().defaultBlockState();
        gravel = ReefContent.SHELL_GRAVEL.get().defaultBlockState();
        sandstone = ReefContent.REEF_SANDSTONE.get().defaultBlockState();
        plank = ReefContent.BARNACLED_PLANKS.get().defaultBlockState();
        log = block("mist_log");
        glass = ReefDungeonContent.GLASS.get().defaultBlockState();
        base = ReefDungeonContent.PILLAR_BASE.get().defaultBlockState();
        capital = ReefDungeonContent.PILLAR_CAPITAL.get().defaultBlockState();
        panel = ReefDungeonContent.PANEL.get().defaultBlockState();
        medallion = ReefDungeonContent.MEDALLION.get().defaultBlockState();
        ceiling = ReefDungeonContent.CEILING.get().defaultBlockState();
        trim = ReefDungeonContent.TRIM.get().defaultBlockState();
        sluice = ReefDungeonContent.SLUICE.get().defaultBlockState();
        wall = f.brickWall().get().defaultBlockState();
        cloud = block("rift_cloud");
    }

    private static BlockState block(String name) {
        return BuiltInRegistries.BLOCK.get(TheRift.id(name)).defaultBlockState();
    }

    public static BlockState water() {
        return TerrainContent.RIFT_WATER_BLOCK.get().defaultBlockState();
    }

    public static BlockState falling() {
        return water().setValue(LiquidBlock.LEVEL, 8);
    }

    public static ReefPlan plan(ReefSite site) {
        synchronized (CACHE) {
            for (int i = 0; i < CACHE.length; i++) {
                if (site.equals(KEYS[i])) {
                    return CACHE[i];
                }
            }
            final ReefDungeon made = new ReefDungeon(site);
            final long started = System.nanoTime();
            made.draw();
            TheRift.LOGGER.debug("Plan du donjon des recifs en {} ms", (System.nanoTime() - started) / 1_000_000);
            CACHE[1] = CACHE[0];
            KEYS[1] = KEYS[0];
            CACHE[0] = made.plan;
            KEYS[0] = site;
            return made.plan;
        }
    }

    // --- Outils ---

    private void set(double x, double y, double z, BlockState state) {
        plan.set((int) Math.round(x), (int) Math.round(y), (int) Math.round(z), state);
    }

    private void air(int x, int y, int z) {
        plan.put(x, y, z, ReefPlan.AIR);
    }

    private boolean free(int x, int y, int z) {
        final short c = plan.code(x, y, z);
        return c == ReefPlan.NOTHING || c == ReefPlan.AIR || c == ReefPlan.LAKE;
    }

    private BlockState brick() {
        final float k = random.nextFloat();
        return k < 0.07f ? cracked : k < 0.12f ? mossy : bricks;
    }

    private static double noise(double x, double z, double scale, int salt) {
        return 0.5 + 0.5 * GiantTerrain.noise(x, z, scale, 5000 + salt);
    }

    private static double hypot(double a, double b) {
        return Math.sqrt(a * a + b * b);
    }

    private ResourceLocation table(String name) {
        return TheRift.id("chests/reef_dungeon/" + name);
    }

    private void chest(int x, int y, int z, Direction facing, String table) {
        final BlockState at = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
        final short old = plan.code(x, y, z);
        plan.set(x, y, z, old == ReefPlan.LAKE || old > ReefPlan.LAKE && plan.state(old).is(water.getBlock()) ? at.setValue(BlockStateProperties.WATERLOGGED, false) : at);
        plan.chests.put(new BlockPos(x, y, z), table(table));
    }

    private void valve(int x, int y, int z, Direction facing) {
        plan.set(x, y, z, ReefDungeonContent.VALVE.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
        plan.dynamic.add(new BlockPos(x, y, z));
    }

    private void gate(String name, int x, int y, int z, BlockState state) {
        plan.set(x, y, z, state);
        final BlockPos p = new BlockPos(x, y, z);
        plan.gate(name).add(p);
        plan.dynamic.add(p);
    }

    private void mob(int x, int y, int z, String type) {
        plan.mobs.put(new BlockPos(x, y, z), TheRift.id(type));
    }

    private void tree(int x, int y, int z, int height, int r) {
        final BlockState leaves = block("rift_leaves").setValue(BlockStateProperties.PERSISTENT, true);
        for (int i = 0; i < height; i++) {
            set(x, y + i, z, block("rift_log"));
        }
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                for (int c = -1; c <= 2; c++) {
                    if (Math.sqrt(a * a + b * b + 2.25 * c * c) < r + 0.2 - random.nextDouble() * 0.8 && free(x + a, y + height + c, z + b)) {
                        set(x + a, y + height + c, z + b, leaves);
                    }
                }
            }
        }
    }

    private void plant(int x, int y, int z, double chance) {
        if (random.nextDouble() < chance && free(x, y, z)) {
            final int k = random.nextInt(8);
            set(x, y, z, (k < 5 ? BiomeContent.GOLDEN_GRASS : k == 5 ? BiomeContent.GOLDEN_REEF_FLOWER : k == 6 ? BiomeContent.BLUE_REEF_FLOWER
                    : BiomeContent.GOLDEN_LANTERN_FLOWER).get().defaultBlockState());
        }
    }

    private BlockState coral() {
        return switch (random.nextInt(4)) {
            case 0 -> ReefContent.ROSE_CORAL_BLOCK.get().defaultBlockState();
            case 1 -> ReefContent.AMBER_CORAL_BLOCK.get().defaultBlockState();
            case 2 -> ReefContent.TURQUOISE_CORAL_BLOCK.get().defaultBlockState();
            default -> ReefContent.BLEACHED_CORAL_BLOCK.get().defaultBlockState();
        };
    }

    // --- Dessin ---

    private void draw() {
        ground();
        lake();
        cistern();
        temple();
        colossus();
        for (int i = 0; i < 4; i++) {
            arch(i);
        }
        gardens();
        city();
        final Wing canals = new Wing(false, 72, LEDGE[0], 98), wheels = new Wing(true, 58, LEDGE[1], 84), drowned = new Wing(false, 44, LEDGE[2], 70);
        canals(canals);
        wheels(wheels);
        drowned(drowned);
        tower();
        descent();
        arena();
        fountainRoom();
        bury();
        ReefFinish.columns(plan, pillar, lamp, base, capital);
        ReefRelief.rock(plan, site.seed());
        plan.addShell(SURFACE - 2);
        clouds(); // apres la roche, qui sinon les porterait comme une salle
        ReefFinish.light(plan, lamp, java.util.Set.of(bricks, cracked, mossy, ceiling, paving, tiles, smooth, panel, chiseled));
    }

    /** Terrain du plateau : la hauteur vient de {@link ReefRelief#land}, la meme que celle de l'ile ; ouvert sur le vide dans la baie. */
    private void ground() {
        for (int x = ReefPlan.MIN; x < ReefPlan.MIN + ReefPlan.SIZE; x++) {
            for (int z = ReefPlan.MIN; z < ReefPlan.MIN + ReefPlan.SIZE; z++) {
                final double d = hypot(x - ReefSite.MIDDLE, z - ReefSite.MIDDLE), lake = hypot(x, z);
                if (lake < R) {
                    continue;
                }
                final double edge = site.value(x, z);
                if (edge <= 0) {
                    plan.outside(x, z);
                    // rien d'ancien ne reste autour de l'arene (nuages, coque de roche)
                    for (int y = ReefPlan.MIN_Y; hypot(x - AX, z - AZ) < AR + 24 && y < SURFACE; y++) {
                        air(x, y, z);
                    }
                    continue;
                }
                if (d >= ReefSite.GROUND && ReefRelief.gardens(x, z) > 6) {
                    continue;
                }
                final BlockPos w = site.toWorld(x, 0, z);
                final ReefTerrain.Column c = ReefTerrain.at(w.getX(), w.getZ());
                final int top = c == null ? SURFACE : c.ground();
                plan.ground(x, z, top);
                for (int y = top + 1; y < ReefPlan.MIN_Y + ReefPlan.SIZE_Y; y++) {
                    air(x, y, z);
                }
                final boolean sandy = top < SURFACE + 6 && (lake < R + 20 + noise(x, z, 14, 51) * 16 || noise(x, z, 26, 52) > 0.68), way = lake < R + 9;
                plan.set(x, top, z, way ? paving : sandy ? noise(x, z, 7, 53) > 0.75 ? gravel : sand : steep(w) > 1.6 + noise(x, z, 6, 97) ? noise(x, z, 4, 98) > 0.5 ? mossStone : stone : noise(x, z, 8, 5) > 0.76 ? mossStone : moss);
                for (int y = top - 1; y > top - 4; y--) {
                    plan.set(x, y, z, sandy ? sandstone : dirt);
                }
                // au bord du vide, l'epaisseur qu'a l'ile a cet endroit ; ailleurs, seulement les trous
                final double fade = Mth.clamp((0.2 - edge) / 0.12, 0, 1) * Mth.clamp((ReefSite.GROUND - 4 - d) / 34, 0, 1);
                final int depth = (int) Mth.lerp(fade, Math.min(12, 5 + 90 * edge), 5 + 290 * edge + 8 * noise(x, z, 9, 3));
                for (int y = top - 4; y > top - depth; y--) {
                    plan.rock(x, y, z);
                }
                if (!way && !sandy) {
                    plant(x, top + 1, z, 0.12);
                } else if (!way && random.nextInt(60) == 0 && !built(x, z)) {
                    set(x, top + 1, z, (random.nextBoolean() ? ReefContent.ROSE_CORAL : random.nextBoolean() ? ReefContent.AMBER_CORAL : ReefContent.SEA_ANEMONE).get().defaultBlockState());
                }
            }
        }
        // arbres et coraux geants, hors des monuments
        for (int i = 0; i < 260; i++) {
            final int x = -95 + random.nextInt(210), z = -95 + random.nextInt(210);
            final double lake = hypot(x, z), d = hypot(x - ReefSite.MIDDLE, z - ReefSite.MIDDLE);
            if (d > ReefSite.GROUND - 12 || lake < R + 20 || built(x, z) || site.value(x, z) < 0.09) {
                continue;
            }
            int y = SURFACE + 40;
            while (y > SURFACE - 14 && free(x, y, z)) {
                y--;
            }
            final short c = plan.code(x, y, z);
            if (c <= ReefPlan.LAKE) {
                continue;
            }
            final BlockState under = plan.state(c);
            if (under.is(moss.getBlock())) {
                tree(x, y + 1, z, 6 + random.nextInt(4), 3);
            } else if (under.is(sand.getBlock()) || under.is(gravel.getBlock())) {
                giantCoral(x, y, z);
            }
        }
    }

    /** Pente du terrain : plus grand ecart de hauteur a deux blocs. */
    private static int steep(BlockPos w) {
        int low = 999, high = 0;
        for (int[] s : new int[][]{{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            final ReefTerrain.Column c = ReefTerrain.at(w.getX() + s[0], w.getZ() + s[1]);
            if (c != null) {
                low = Math.min(low, c.ground());
                high = Math.max(high, c.ground());
            }
        }
        return (high - low) / 2;
    }

    private void giantCoral(int x, int y, int z) {
        final BlockState c = coral();
        final double kind = random.nextDouble();
        if (kind < 0.4) {
            final int h = 5 + random.nextInt(5);
            for (int j = 1; j <= h; j++) {
                set(x, y + j, z, c);
                set(x + 1, y + j, z, c);
            }
            for (int a = -5; a <= 5; a++) {
                for (int b = -5; b <= 5; b++) {
                    if (hypot(a, b) < 4.4) {
                        set(x + a, y + h, z + b, c);
                    }
                    if (hypot(a, b) < 2.6) {
                        set(x + a, y + h - 3, z + b, c);
                    }
                }
            }
        } else {
            final double r = 2.5 + random.nextDouble() * 2.5;
            for (int a = -5; a <= 5; a++) {
                for (int b = -5; b <= 5; b++) {
                    for (int j = 0; j < 5; j++) {
                        if (Math.sqrt(a * a + b * b + 1.7 * j * j) < r) {
                            set(x + a, y + 1 + j, z + b, c);
                        }
                    }
                }
            }
        }
    }

    /** Emprise des monuments de surface : sol plat, ni arbre ni butte. */
    private static boolean built(int x, int z) {
        return ReefRelief.gardens(x, z) < 6 || x > -98 && x < -44 && z > -44 && z < 74
                || Math.abs(x - z) / SQRT2 < 30 && x + z < 0 || Math.abs(x - z) / SQRT2 < 20 && x + z > 0 || x > 40 && x < 64 && Math.abs(z) < 12;
    }

    /** Bassin a gradins : murs, corniches et fond ; l'eau est mise a la generation. */
    private void lake() {
        for (int x = -R - 5; x <= R + 5; x++) {
            for (int z = -R - 5; z <= R + 5; z++) {
                final double d = hypot(x, z);
                final int an = (int) Math.round(Math.atan2(z, x) * 45);
                if (d < R) {
                    plan.set(x, FLOOR, z, d > R - 4 || d > 27 && d < 30 ? tiles : paving);
                    plan.set(x, FLOOR - 1, z, smooth);
                    for (int y = FLOOR + 1; y <= SURFACE + 108; y++) {
                        plan.put(x, y, z, y <= WATER[0] ? ReefPlan.LAKE : ReefPlan.AIR);
                    }
                    if (d > R - 3.2) {
                        for (int ledge : LEDGE) {
                            plan.set(x, ledge, z, d > R - 1.4 || an % 3 != 0 ? smooth : mossy);
                            plan.set(x, ledge - 1, z, chiseled);
                        }
                    }
                } else if (d < R + 3.4) {
                    for (int y = FLOOR - 2; y <= SURFACE; y++) {
                        final boolean band = y == LEDGE[0] || y == LEDGE[1] || y == LEDGE[2] || y == WATER[0];
                        plan.set(x, y, z, y == SURFACE ? mossy : band ? chiseled : Math.floorMod(an, 11) == 0 ? pillar : brick());
                    }
                }
            }
        }
        for (final int y : new int[]{48, 62, 77, 92}) {
            for (int a = 0; a < 360; a += 12) {
                final int x = (int) Math.round((R + 0.4) * Math.cos(a * RAD)), z = (int) Math.round((R + 0.4) * Math.sin(a * RAD));
                if (hypot(x, z) >= R) {
                    plan.set(x, y, z, lamp);
                }
            }
        }
        // au fond : ruines basses et algues
        for (int i = 0; i < 26; i++) {
            final double a = random.nextDouble() * Math.PI * 2, r = 23 + random.nextDouble() * 16;
            final int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a)), h = 2 + random.nextInt(7);
            if (x > 0 && Math.abs(z) < 5 || x > 10 && Math.abs(x - z) < 14) {
                continue; // passages vers l'escalier et la porte du fond
            }
            for (int k = 1; k <= h; k++) {
                plan.set(x, FLOOR + k, z, i % 3 == 0 ? coral() : k == h ? mossy : pillar);
            }
        }
    }

    /** Temple noye : trois etages creux et un clocher vide. La meme silhouette que la coquille de l'Ermite. */
    private void temple() {
        final int[] half = {19, 14, 9}, height = {14, 15, 15};
        int y = FLOOR + 1;
        for (int i = 0; i < 3; i++) {
            final int s = half[i], roof = y + height[i] - 1;
            for (int x = -s; x <= s; x++) {
                for (int z = -s; z <= s; z++) {
                    final int e = Math.max(Math.abs(x), Math.abs(z));
                    for (int h = y; h <= roof; h++) {
                        if (h == roof) {
                            plan.set(x, h, z, e == s ? mossy : i < 2 && e > half[i + 1] ? tiles : smooth);
                        } else if (e >= s - 1) {
                            final boolean corner = Math.abs(x) > s - 2 && Math.abs(z) > s - 2, rib = e == s && Math.floorMod(Math.abs(x) == s ? z : x, 6) == 0;
                            final int across = Math.abs(x) >= s - 1 ? Math.abs(z) : Math.abs(x);
                            final boolean door = across < 4 && h - y < (i == 0 ? 9 : 7) - across && (i > 0 || x > 0 && Math.abs(x) >= s - 1);
                            if (door) {
                                continue; // reste de l'eau du lac
                            }
                            plan.set(x, h, z, h == roof - 1 ? chiseled : corner || rib ? pillar : brick());
                        } else if (h == roof - 1 && Math.floorMod(x, 5) == 0) {
                            plan.set(x, h, z, smooth);
                        }
                    }
                }
            }
            for (int a = -1; a <= 1; a += 2) {
                for (int b = -1; b <= 1; b += 2) {
                    for (int k = 1; k < 5; k++) {
                        plan.set(a * s, roof + k, b * s, k == 4 ? lamp : pillar);
                    }
                    // colonnes et lampes de l'interieur
                    for (int k = y; k < roof; k++) {
                        plan.set(a * (s - 5), k, b * (s - 5), k == y + 5 ? lamp : pillar);
                    }
                }
            }
            // fresque : le meme mur dans chaque etage, une scene par etage (motifs graves, sans texte)
            for (int a = -4; a <= 4; a++) {
                for (int k = 2; k <= 7; k++) {
                    plan.set(-s + 1, y + k, a, fresco(i, a, k));
                }
            }
            if (i > 0) {
                chest(-s + 3, y, 0, Direction.EAST, "temple");
            }
            y = roof + 1;
        }
        // clocher : quatre piles et un toit, sans cloche
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                for (int k = 0; k < 9; k++) {
                    for (int e = 0; e < 4; e++) {
                        plan.set(a * (4 + (e & 1)), y + k, b * (4 + (e >> 1)), pillar);
                    }
                }
            }
        }
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                final int e = Math.max(Math.abs(x), Math.abs(z));
                plan.set(x, y + 9, z, e == 6 ? mossy : chiseled);
                if (e < 5) {
                    plan.set(x, y + 10, z, e == 4 ? smooth : tiles);
                }
                if (e < 3) {
                    plan.set(x, y + 11, z, bronze);
                }
            }
        }
        for (int k = 5; k < 9; k++) {
            plan.set(0, y + k, 0, bronze); // l'attache de la cloche disparue
        }
        chest(0, y, 0, Direction.EAST, "temple");
        // gong du rez-de-chaussee, et la dalle devant lui
        for (int a = -2; a <= 2; a += 4) {
            for (int k = 1; k <= 6; k++) {
                plan.set(-8, FLOOR + k, a, pillar);
            }
        }
        for (int a = -3; a <= 3; a++) {
            plan.set(-8, FLOOR + 7, a, chiseled);
        }
        plan.set(-8, FLOOR + 4, 0, ReefDungeonContent.GONG.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        plan.dynamic.add(gong());
        for (int x = -2; x <= 2; x++) {
            for (int z = -13; z <= -7; z++) {
                gate(SLAB, x, FLOOR, z, chiseled);
            }
        }
    }

    public static BlockPos gong() {
        return new BlockPos(-8, FLOOR + 4, 0);
    }

    /** Dessins des fresques : 0, la mer et le temple ; 1, quatre vannes et l'eau ; 2, une roue. */
    private BlockState fresco(int scene, int a, int k) {
        final String[][] art = {
                {".........", "....o....", "...ooo...", "..ooooo..", "~~~~~~~~~", "~~~~~~~~~"},
                {"o...o...o", ".........", "~.~.~.~.~", "~~~~~~~~~", "~~~~~~~~~", "....o...."},
                {"..ooooo..", ".o..o..o.", ".ooooooo.", ".o..o..o.", "..ooooo..", "~~~~~~~~~"}};
        final char c = art[scene][7 - k].charAt(a + 4);
        return c == 'o' ? bronze : c == '~' ? ReefContent.TURQUOISE_CORAL_BLOCK.get().defaultBlockState() : smooth;
    }

    /** Colosse verseur, face au lac, cent blocs de haut. */
    private void colossus() {
        final double v0 = -(R + 20);
        final int t = SURFACE;
        for (int x = -90; x <= 0; x++) {
            for (int z = -90; z <= 0; z++) {
                final double u = (x - z) / SQRT2, v = (x + z) / SQRT2 - v0;
                if (Math.abs(u) > 24 || v < -16 || v > 27) {
                    continue;
                }
                for (int y = 1; y <= 104; y++) {
                    BlockState b = null;
                    if (y <= 5 - 2 * Math.max(Math.abs(u) > 22.4 ? 1 : 0, Math.abs(v) > 14.4 ? 1 : 0) && Math.abs(u) < 24 && Math.abs(v) < 16 && (Math.abs(u) >= 21 || Math.abs(v) >= 13)) {
                        b = y == 5 - 2 * Math.max(Math.abs(u) > 22.4 ? 1 : 0, Math.abs(v) > 14.4 ? 1 : 0) ? noise(x, z, 6, 41) > 0.5 ? mossy : smooth : bricks;
                    } else if (y <= 8 && Math.abs(u) < 21 && Math.abs(v) < 13) {
                        b = y == 8 ? mossy : y == 7 ? chiseled : Math.floorMod(Math.round(u), 6) == 0 ? pillar : brick();
                    } else if (y > 8 && y <= 52) {
                        final double k = (y - 8) / 44.0, rx = 15 - 5 * k + (y < 16 ? 1.5 : 0), rv = 10 - 3 * k;
                        if (sq(u / rx) + sq(v / rv) < 1) {
                            b = y > 48 ? bronze : Math.floorMod(Math.round(u), 4) == 0 ? pillar : smooth;
                        }
                    } else if (y > 52 && y <= 76) {
                        final double k = (y - 52) / 24.0, rx = 10 + 5.5 * Math.sin(k * 1.7), rv = 7 + 1.5 * k;
                        if (sq(u / rx) + sq(v / rv) < 1) {
                            b = k > 0.86 ? chiseled : smooth;
                        }
                    } else if (y > 76 && y <= 81) {
                        final double k = (y - 76) / 5.0, rx = 15.5 - 10.5 * k * k - 1.5 * k, rv = 8.5 - 3.5 * k;
                        if (sq(u / rx) + sq(v / rv) < 1) {
                            b = y < 78 ? mossy : smooth;
                        }
                    }
                    if (y >= 79 && y <= 98) {
                        if (y <= 95 && sq(u / 7.4) + sq((v - 1) / 7.4) + sq((y - 87) / 8.4) < 1) {
                            b = smooth;
                            if (v > 5 && Math.abs(Math.abs(u) - 2.9) < 1.1 && Math.abs(y - 88) < 1.2) {
                                b = lamp;
                            } else if (v > 5.6 && Math.abs(u) < 0.8 && y < 88 && y > 84) {
                                b = chiseled;
                            }
                        }
                        if (sq(u / 9) + sq((v + 1.5) / 8.6) + sq((y - 87) / 11.0) < 1 && (v < 1.5 || y > 93) && !(b != null && v > 4)) {
                            b = y % 5 == 0 ? chiseled : tiles;
                        }
                    }
                    final double head = hypot(u, v);
                    if (y > 94 && y <= 100 && head < 9 && head > 7) {
                        b = y > 97 && Math.floorMod(Math.round(Math.atan2(v, u) * 5), 2) == 1 ? null : bronze;
                    }
                    if (Math.min(arm(1, u, y, v), arm(-1, u, y, v)) < 3.8) {
                        b = smooth;
                    }
                    final double jy = (y - 54) / 8.5, rr = hypot(u, v - 13);
                    if (Math.abs(jy) < 1 && rr < 7.6 * Math.sqrt(1 - jy * jy * 0.65)) {
                        b = Math.abs(y - 54) < 1.2 ? bronze : y % 5 == 0 ? chiseled : tiles;
                    }
                    if (y >= 61 && y <= 64 && rr < 5.5) {
                        b = y > 62 && rr < 4 ? y == 64 ? null : water : pillar;
                    }
                    if (b != null) {
                        plan.set(x, t + y, z, b.is(smooth.getBlock()) && random.nextInt(20) == 0 ? mossy : b);
                    }
                }
                // le flot, de la jarre au lac
                if (Math.abs(u) < 4.5 && v > 16 && v <= 23.8 && hypot(u, v - 13) > 3) {
                    plan.set(x, t + 62, z, smooth);
                    plan.set(x, t + 63, z, water);
                    plan.springs.get(4).add(new BlockPos(x, t + 63, z));
                } else if (Math.abs(u) < 4.6 && v > 23.8 && v < 26.4 && hypot(x, z) < R - 3.4) {
                    plan.falls.get(4).add(new BlockPos(x, t + 63, z));
                }
            }
        }
        pour(4);
    }

    private static double sq(double a) {
        return a * a;
    }

    private static double arm(int side, double u, double y, double v) {
        final double px = side * 15, dx = side * 8 - px, dy = 54 - 70, dz = 13 - 1;
        final double t = Mth.clamp(((u - px) * dx + (y - 70) * dy + (v - 1) * dz) / (dx * dx + dy * dy + dz * dz), 0, 1);
        return Math.sqrt(sq(u - px - t * dx) + sq(y - 70 - t * dy) + sq(v - 1 - t * dz));
    }

    /** Fait tomber l'eau des colonnes de cette chute jusqu'a la surface du lac plein. */
    private void pour(int which) {
        for (BlockPos p : plan.falls.get(which)) {
            for (int y = WATER[0] + 1; y <= p.getY(); y++) {
                plan.set(p.getX(), y, p.getZ(), fall);
            }
        }
    }

    /** Arche-aqueduc qui verse dans le lac. */
    private void arch(int i) {
        final double ang = ARCHES[i][0] * RAD, cx = (R + 6) * Math.cos(ang), cz = (R + 6) * Math.sin(ang);
        final int top = ARCHES[i][1], half = ARCHES[i][2], inner = half - 4;
        final double ax = -Math.sin(ang), az = Math.cos(ang), nx = -Math.cos(ang), nz = -Math.sin(ang);
        final java.util.Set<Long> seen = new java.util.HashSet<>();
        for (double t = -half; t <= half; t += 0.5) {
            for (double n = -2; n <= 2; n += 0.5) {
                final int x = (int) Math.round(cx + ax * t + nx * n), z = (int) Math.round(cz + az * t + nz * n);
                if (!seen.add(BlockPos.asLong(x, 0, z))) {
                    continue;
                }
                final double a = Math.abs(t);
                final boolean edge = Math.abs(n) > 1.4;
                if (!edge) {
                    plan.springs.get(i).add(new BlockPos(x, SURFACE + top, z));
                }
                final int open = a < inner ? (int) (top - 6 - Math.round((1 - Math.sqrt(Math.max(0, 1 - sq(a / inner)))) * inner * 0.9)) : -9;
                for (int y = Math.max(-3, open); y <= top; y++) {
                    plan.set(x, SURFACE + y, z, y == top ? edge ? mossy : water : y == top - 1 ? chiseled
                            : a > half - 1.2 || a > inner - 0.1 && a < inner + 1 ? pillar : brick());
                }
                if (edge && random.nextInt(5) > 0) {
                    plan.set(x, SURFACE + top + 1, z, slab);
                }
                if (a > half - 4 && a < half - 1 && random.nextInt(9) == 0) {
                    plan.set(x, SURFACE + 5 + random.nextInt(top / 2), z, lamp);
                }
            }
        }
        for (double t = -2.5; t <= 2.5; t += 0.25) {
            for (double n = 3; n < 15; n += 0.5) {
                final int x = (int) Math.round(cx + ax * t + nx * n), z = (int) Math.round(cz + az * t + nz * n);
                final double d = hypot(x, z);
                if (d >= R - 3.6) {
                    // rigole qui avance jusqu'au-dessus du lac
                    plan.set(x, SURFACE + top - 1, z, chiseled);
                    plan.set(x, SURFACE + top, z, Math.abs(t) > 2 ? mossy : water);
                    if (Math.abs(t) <= 2) {
                        plan.springs.get(i).add(new BlockPos(x, SURFACE + top, z));
                    }
                } else if (d > R - 6.4 && Math.abs(t) <= 2) {
                    final BlockPos p = new BlockPos(x, SURFACE + top, z);
                    if (!plan.falls.get(i).contains(p)) {
                        plan.falls.get(i).add(p);
                    }
                }
            }
        }
        pour(i);
        plan.falls.get(i).forEach(p -> {
            for (int y = WATER[0] + 1; y <= p.getY(); y++) {
                plan.dynamic.add(new BlockPos(p.getX(), y, p.getZ()));
            }
        });
    }

    /** Milieu des jardins : tout y est symetrique. */
    private static final int GARDEN = 72;

    /** Colonne libre, avec son socle et son chapiteau ; {@code broken} : il n'en reste qu'un morceau. */
    private void column(int x, int y, int z, int height, boolean broken) {
        final int h = broken ? 1 + random.nextInt(3) : height;
        plan.set(x, y, z, base);
        for (int k = 1; k < h; k++) {
            plan.set(x, y + k, z, pillar);
        }
        if (!broken) {
            plan.set(x, y + h, z, capital);
            plan.set(x, y + h + 1, z, lamp);
        }
    }

    private static BlockState stair(BlockState stairs, Direction up) {
        return stairs.setValue(net.minecraft.world.level.block.StairBlock.FACING, up);
    }

    /** Jardins suspendus : sept terrasses symetriques, une cascade au milieu, le puits de l'ecluse, et le temple de la source ou l'on apprend a fermer une vanne. */
    private void gardens() {
        final BlockState steps = DungeonContent.FAMILIES.get(DungeonContent.Theme.REEF).smoothStairs().get().defaultBlockState();
        for (int i = 0; i < 7; i++) {
            final int z1 = -36 - i * 6, z0 = z1 - 5, y = SURFACE + i * 5;
            for (int dx = -27; dx <= 27; dx++) {
                final int x = GARDEN + dx, e = Math.abs(dx);
                for (int z = z0; z <= z1; z++) {
                    final boolean channel = e <= 2 && (i < 6 || z >= z1 - 2), rim = e == 3, front = z == z1, side = e == 27, path = !front && z >= z1 - 2 || e == 4 || e == 5;
                    for (int k = SURFACE - 2; k <= y; k++) {
                        final BlockState b;
                        if (k == y) {
                            b = channel ? water : front || side || rim ? smooth : path ? paving : moss;
                        } else if (k == y - 1) {
                            b = channel ? smooth : front || side ? chiseled : path ? smooth : dirt;
                        } else if (front || side) {
                            // mur de soutenement : pilastres, et une niche entre chaque
                            final int at = Math.floorMod(front ? e : z, 6), up = k - (y - 5);
                            b = at == 0 ? pillar : front && at == 3 && e > 5 && up == 2 ? medallion : front && at > 1 && at < 5 && e > 5 && up > 0 && up < 4 ? panel : brick();
                        } else {
                            b = stone;
                        }
                        plan.set(x, k, z, b);
                    }
                    if (!channel && !front && !side && !rim && !path) {
                        plant(x, y + 1, z, 0.45);
                    }
                }
                // garde-corps, ebreche par endroits
                if (e > 3 && noise(x, y, 5, 90) < 0.72) {
                    plan.set(x, y + 1, z1, e % 6 == 0 ? base : wall);
                    if (e % 12 == 0) {
                        plan.set(x, y + 2, z1, lamp);
                    }
                }
            }
            if (i > 0) {
                for (int x = GARDEN - 2; x <= GARDEN + 2; x++) {
                    for (int k = y - 4; k <= y; k++) {
                        plan.set(x, k, z1 + 1, fall);
                    }
                }
                // deux volees de marches ; entre la 3e et la 4e terrasse elles sont tombees : il faut remplir le puits
                for (int side = -1; side <= 1; side += 2) {
                    for (int e = 13; e <= 16; e++) {
                        final int x = GARDEN + side * e;
                        for (int k = 0; k < 5; k++) {
                            final int z = z1 + 5 - k, h = y - 4 + k;
                            for (int air = 0; air < 4; air++) {
                                air(x, h + air, z);
                            }
                            if (i == 4 && (k > 1 || k == 1 && e == 14)) {
                                continue;
                            }
                            for (int low = y - 5; low < h; low++) {
                                plan.set(x, low, z, bricks);
                            }
                            plan.set(x, h, z, stair(steps, Direction.NORTH));
                        }
                        if (i != 4) {
                            air(x, y + 1, z1);
                            air(x, y + 2, z1);
                        }
                    }
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                for (int e : new int[]{7, 20, 25}) {
                    column(GARDEN + side * e, y + 1, z1 - 3, 4, random.nextInt(4) == 0);
                }
                if (i % 2 == 1 && i < 6) {
                    tree(GARDEN + side * 22, y + 1, z1 - 4, 5, 3);
                }
            }
        }
        // puits : trois murs contre la quatrieme terrasse, une vanne devant ; en face, son jumeau en ruine
        final int wellZ = -36 - 4 * 6 + 2, base15 = SURFACE + 15;
        for (int x = 60; x <= 64; x++) {
            for (int z = wellZ - 1; z <= wellZ + 1; z++) {
                for (int k = 1; k <= 6; k++) {
                    final boolean edge = x == 60 || x == 64 || z == wellZ + 1;
                    final int twin = 2 * GARDEN - x;
                    if (edge) {
                        plan.set(x, base15 + k, z, k == 6 ? smooth : x == 62 && k <= 2 ? Blocks.AIR.defaultBlockState() : (x == 60 || x == 64) && z == wellZ + 1 ? pillar : brick());
                        if (k <= 6 * noise(twin, z, 3, 91) - 0.5) {
                            plan.set(twin, base15 + k, z, random.nextInt(3) == 0 ? mossy : brick());
                        }
                    } else {
                        air(x, base15 + k, z);
                        air(twin, base15 + k, z);
                        if (k <= 5) {
                            plan.well.add(new BlockPos(x, base15 + k, z));
                            plan.dynamic.add(new BlockPos(x, base15 + k, z));
                        }
                    }
                }
            }
        }
        plan.set(66, base15 + 1, wellZ, chiseled);
        valve(66, base15 + 2, wellZ, Direction.SOUTH);
        plan.wellValve = new BlockPos(66, base15 + 2, wellZ);
        // alcove secrete derriere la cascade de la 3e terrasse
        secret(0, GARDEN, SURFACE + 11, -54, Direction.SOUTH);
        source();
    }

    /** Temple de la source, pris dans la colline : portique, petite salle ou l'on apprend, et derriere sa grille la grande vanne. */
    private void source() {
        final int y = SURFACE + 30;
        for (int x = 62; x <= 82; x++) {
            for (int z = -101; z <= -77; z++) {
                final int e = Math.abs(x - GARDEN);
                final boolean edge = e == 10 || z == -101 || z == -77, corner = e == 10 && (z == -101 || z == -77), partition = z == -93;
                for (int k = SURFACE - 2; k <= y; k++) {
                    plan.set(x, k, z, k == y ? e < 3 ? tiles : paving : corner ? pillar : edge ? k == y - 1 ? chiseled : brick() : stone);
                }
                for (int k = 1; k <= 9; k++) {
                    if (edge || partition) {
                        final int at = z == -77 || z == -101 || partition ? Math.floorMod(e, 5) : Math.floorMod(z, 5);
                        plan.set(x, y + k, z, k >= 8 ? k == 8 ? chiseled : smooth : corner || at == 0 && e != 0 ? pillar
                                : at > 1 && at < 4 && k > 2 && k < 7 && !(z == -77 && e < 5) ? panel : brick());
                    } else {
                        air(x, y + k, z);
                    }
                }
                plan.set(x, y + 10, z, edge ? smooth : ceiling);
                // toit a gradins
                final int in = Math.min(10 - e, Math.min(z + 101, -77 - z));
                for (int k = 1; k <= Math.min(5, in / 2 + 1); k++) {
                    plan.set(x, y + 10 + k, z, k == Math.min(5, in / 2 + 1) ? tiles : smooth);
                }
            }
        }
        plan.set(GARDEN, y + 16, -89, bronze);
        plan.set(GARDEN, y + 17, -89, lamp);
        // portique devant la porte
        for (int e : new int[]{5, 9}) {
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 1; k <= 7; k++) {
                    plan.set(GARDEN + side * e, y + k, -74, pillar);
                }
            }
        }
        for (int dx = -11; dx <= 11; dx++) {
            for (int z = -76; z <= -73; z++) {
                plan.set(GARDEN + dx, y + 8, z, z == -73 || Math.abs(dx) == 11 ? chiseled : ceiling);
                for (int k = 9; k <= 13 && Math.abs(dx) <= 11 - (k - 9) * 2.4; k++) {
                    final boolean last = Math.abs(dx) > 11 - (k - 8) * 2.4 || k == 13;
                    plan.set(GARDEN + dx, y + k, z, last ? smooth : z == -73 && dx == 0 && k == 10 ? medallion : z == -73 ? panel : bricks);
                }
            }
        }
        opening(70, 74, y + 1, y + 5, -77, -77);
        plan.set(70, y + 5, -77, brick());
        plan.set(74, y + 5, -77, brick());
        for (int x = 70; x <= 74; x++) {
            for (int k = 1; k <= 4; k++) {
                gate("lesson0", x, y + k, -93, grille);
            }
        }
        for (int[] l : new int[][]{{65, -80}, {79, -80}, {65, -90}, {79, -90}, {66, -99}, {78, -99}}) {
            for (int k = 6; k <= 9; k++) {
                plan.set(l[0], y + k, l[1], trim);
            }
            plan.set(l[0], y + 5, l[1], lamp);
        }
        plan.set(79, y + 1, -85, base);
        plan.set(79, y + 2, -85, capital);
        valve(79, y + 3, -85, Direction.WEST);
        plan.lessons[0] = new ReefPlan.Lesson(new BlockPos(63, y + 1, -92), new BlockPos(81, y + 8, -78), List.of(new BlockPos(79, y + 3, -85)), new BlockPos(GARDEN + 4, y + 1, -75));
        greatValve(0, GARDEN, y, -99, Direction.SOUTH);
        chest(66, y + 1, -97, Direction.EAST, "wing");
    }

    private void opening(int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    air(x, y, z);
                }
            }
        }
    }

    private void greatValve(int wing, int x, int floor, int z, Direction facing) {
        plan.set(x, floor + 1, z, chiseled);
        plan.set(x, floor + 2, z, pillar);
        valve(x, floor + 3, z, facing);
        plan.valves[wing] = new BlockPos(x, floor + 3, z);
    }

    /** Petite alcove creusee derriere un rideau d'eau, trois blocs de profondeur, avec un sceau de bronze au fond. */
    private void secret(int wing, int x, int y, int z, Direction out) {
        final Direction in = out.getOpposite(), side = out.getClockWise();
        for (int d = 0; d < 4; d++) {
            for (int s = -2; s <= 2; s++) {
                for (int k = -1; k <= 3; k++) {
                    final int px = x + in.getStepX() * d + side.getStepX() * s, pz = z + in.getStepZ() * d + side.getStepZ() * s;
                    if (Math.abs(s) == 2 || k == -1 || k == 3 || d == 3) {
                        plan.set(px, y + k, pz, k == -1 ? paving : bricks);
                    } else {
                        air(px, y + k, pz);
                    }
                }
            }
        }
        final BlockPos seal = new BlockPos(x + in.getStepX() * 2, y, z + in.getStepZ() * 2);
        plan.set(seal.getX(), seal.getY(), seal.getZ(), ReefDungeonContent.BELL.get().defaultBlockState());
        plan.seals[wing] = seal;
        plan.dynamic.add(seal);
    }

    /** Ville haute en ruine, et la grande coupole ou attend le coffre des gardiens. */
    private void city() {
        dome(-72, -8, 12, 13, true);
        dome(-66, 58, 9, 10, false);
        for (int[] h : new int[][]{{-62, -34, 11, 11, 14}, {-92, -34, 12, 10, 12}, {-92, 14, 11, 12, 16}, {-70, 14, 12, 10, 12}, {-88, 34, 12, 11, 15}, {-68, 34, 10, 10, 12}}) {
            house(h[0], h[1], h[2], h[3], h[4]);
        }
        for (int[] t : new int[][]{{-90, -16, 32}, {-50, 64, 28}, {-52, 4, 24}}) {
            for (int a = -3; a <= 3; a++) {
                for (int b = -3; b <= 3; b++) {
                    final int e = Math.max(Math.abs(a), Math.abs(b));
                    for (int k = -4; k <= t[2]; k++) {
                        if (e == 3 && !(k > 0 && k < 4 && a == 3 && Math.abs(b) < 2)) {
                            plan.set(t[0] + a, SURFACE + k, t[1] + b, k == t[2] ? mossy : k == t[2] - 1 || k % 10 == 0 ? chiseled : Math.abs(a) == 3 && Math.abs(b) == 3 ? pillar : brick());
                        } else if (k > 0) {
                            air(t[0] + a, SURFACE + k, t[1] + b);
                        } else {
                            plan.set(t[0] + a, SURFACE + k, t[1] + b, paving);
                        }
                    }
                    if (e < 3) {
                        plan.set(t[0] + a, SURFACE + t[2] - 1, t[1] + b, tiles);
                    }
                }
            }
            plan.set(t[0], SURFACE + t[2], t[1], lamp);
        }
        // voie des colonnes, du bord de l'ile au lac
        for (int x = -52; x > -96; x -= 9) {
            for (int z : new int[]{-22, 10}) {
                final int h = 5 + (int) (noise(x, z, 3, 40) * 7);
                for (int k = -2; k <= h; k++) {
                    plan.set(x, SURFACE + k, z, pillar);
                }
                if (h > 8) {
                    plan.set(x, SURFACE + h, z, capital);
                } else if (h < 8) {
                    // le haut de la colonne est par terre, a cote
                    final int length = 11 - h, from = z < 0 ? 2 : -length - 1;
                    for (int k = 0; k < length; k++) {
                        final int px = x + 2, pz = z + from + k, top = plan.ground(px, pz);
                        if (top > 0 && k != length / 2) {
                            plan.set(px, top + 1, pz, pillar.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
                        }
                    }
                }
            }
        }
        for (int[] m : new int[][]{{-56, -20}, {-78, 24}, {-60, 46}}) {
            for (int i = 0; i < 3; i++) {
                mob(m[0] + i * 2, SURFACE + 1, m[1] + i % 2 * 2, "moss_crab");
            }
        }
    }

    private void house(int x0, int z0, int sx, int sz, int h) {
        final int y = SURFACE + 1;
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                final boolean edge = x == 0 || z == 0 || x == sx - 1 || z == sz - 1, corner = (x == 0 || x == sx - 1) && (z == 0 || z == sz - 1);
                final double old = noise(x0 + x, z0 + z, 5, 92);
                plan.set(x0 + x, y - 1, z0 + z, edge || old < 0.55 ? paving : old < 0.72 ? mossy : moss);
                plan.set(x0 + x, y - 2, z0 + z, smooth);
                plan.set(x0 + x, y - 3, z0 + z, bricks);
                plan.set(x0 + x, y - 4, z0 + z, bricks);
                for (int k = 0; k < h + 6; k++) {
                    air(x0 + x, y + k, z0 + z);
                }
                if (!edge) {
                    if (noise(x0 + x, z0 + z, 4, 21) < 0.6) {
                        plan.set(x0 + x, y + h - 2, z0 + z, tiles);
                    } else if (old > 0.55) {
                        // le toit tombe a fait un tas, et l'herbe a pris dessus
                        if (old > 0.66 && random.nextInt(3) > 0) {
                            plan.set(x0 + x, y, z0 + z, random.nextInt(4) == 0 ? cracked : mossy);
                        }
                        plant(x0 + x, plan.code(x0 + x, y, z0 + z) > ReefPlan.LAKE ? y + 1 : y, z0 + z, 0.4);
                    }
                    continue;
                }
                final boolean door = x == sx / 2 && z == sz - 1 || z == sz / 2 && x == sx - 1;
                final int tall = Math.max(2, (int) Math.round(h * (0.55 + 0.6 * noise(x0 + x, z0 + z, 4, 20))));
                for (int k = 0; k < Math.min(tall, h); k++) {
                    final boolean window = (x + z) % 4 == 2 && k % 5 > 1 && k % 5 < 4;
                    if (!window && !(door && k < 3)) {
                        plan.set(x0 + x, y + k, z0 + z, corner ? pillar : k == Math.min(tall, h) - 1 ? mossy : brick());
                    }
                }
            }
        }
        if (random.nextInt(3) == 0) {
            chest(x0 + 1, y, z0 + 1, Direction.SOUTH, "room");
        }
    }

    private void dome(int cx, int cz, int r, int h, boolean great) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                final double d = hypot(x, z), an = Math.atan2(z, x);
                if (d > r + 0.3) {
                    continue;
                }
                final int roof = (int) Math.round(Math.sqrt(Math.max(0, r * r - d * d)));
                for (int k = 0; k < h + roof + 1; k++) {
                    air(cx + x, SURFACE + 1 + k, cz + z);
                }
                plan.set(cx + x, SURFACE, cz + z, d > r - 3 ? tiles : paving);
                plan.set(cx + x, SURFACE - 1, cz + z, smooth);
                plan.set(cx + x, SURFACE - 2, cz + z, bricks);
                plan.set(cx + x, SURFACE - 3, cz + z, bricks);
                if (d > r - 1.3) {
                    for (int k = 0; k < h; k++) {
                        if (k < h - 4 && Math.abs(Math.sin(an * 2)) < 0.22) {
                            continue; // quatre portes
                        }
                        plan.set(cx + x, SURFACE + 1 + k, cz + z, Math.floorMod(Math.round(an * r), 4) == 0 ? pillar : k == h - 1 ? chiseled : brick());
                    }
                }
                for (int k = Math.max(0, roof - 1); k <= roof; k++) {
                    plan.set(cx + x, SURFACE + 1 + h + k, cz + z, random.nextInt(3) == 0 ? mossy : tiles);
                }
            }
        }
        for (int k = 0; k < 6; k++) {
            plan.set(cx, SURFACE + 1 + h + r + k, cz, k == 5 ? lamp : bronze);
        }
        if (great) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    plan.set(cx + x, SURFACE + 1, cz + z, Math.max(Math.abs(x), Math.abs(z)) == 2 ? smooth : chiseled);
                }
            }
            chest(cx, SURFACE + 2, cz, Direction.EAST, "guardians");
            plan.guardians = new BlockPos(cx, SURFACE + 2, cz);
            plan.dynamic.add(plan.guardians);
            for (int[] c : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
                plan.set(cx + c[0], SURFACE + 1, cz + c[1], pillar);
                plan.set(cx + c[0], SURFACE + 2, cz + c[1], pillar);
                plan.set(cx + c[0], SURFACE + 3, cz + c[1], lamp);
            }
        }
    }

    // --- Ailes ---

    /** Une aile enterree de 57 x 57 : une grande salle de 36 x 36 et cinq petites en equerre. {@code a} et {@code b} s'eloignent du lac. */
    private final class Wing {
        final boolean right;
        final int floor, top, balcony, number;
        final Direction towardA, towardB;

        Wing(boolean right, int floor, int ledge, int top) {
            this.right = right;
            this.floor = floor;
            this.top = top - floor;
            this.balcony = ledge - floor;
            this.towardA = right ? Direction.EAST : Direction.WEST;
            this.towardB = right ? Direction.NORTH : Direction.SOUTH;
            this.number = right ? 2 : floor == 72 ? 1 : 3;
            final BlockPos p = pos(-2, 0, -2), q = pos(56, this.top, 58);
            plan.wings[number] = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(p, q);
        }

        int x(int a) {
            return right ? 40 + a : -29 - a;
        }

        int z(int b) {
            return right ? -29 - b : 40 + b;
        }

        void put(int a, int h, int b, BlockState state) {
            plan.set(x(a), floor + h, z(b), state);
        }

        void clear(int a, int h, int b) {
            air(x(a), floor + h, z(b));
        }

        BlockPos pos(int a, int h, int b) {
            return new BlockPos(x(a), floor + h, z(b));
        }

        void fill(int a0, int a1, int h0, int h1, int b0, int b1, BlockState state) {
            for (int a = a0; a <= a1; a++) {
                for (int b = b0; b <= b1; b++) {
                    for (int h = h0; h <= h1; h++) {
                        if (state.isAir()) {
                            clear(a, h, b);
                        } else {
                            put(a, h, b, state);
                        }
                    }
                }
            }
        }

        /** Salle : interieur a0..a1, b0..b1, sol a la hauteur h0, plafond a h1. */
        void room(int a0, int a1, int b0, int b1, int h0, int h1, boolean big) {
            for (int a = a0 - 1; a <= a1 + 1; a++) {
                for (int b = b0 - 1; b <= b1 + 1; b++) {
                    final boolean wall = a < a0 || a > a1 || b < b0 || b > b1;
                    final int along = a < a0 || a > a1 ? b - b0 : a - a0;
                    put(a, h0 - 1, b, smooth);
                    // dans les grandes salles, les lampes des murs n'eclairent pas le milieu : il y en a aussi dans le dallage
                    put(a, h0, b, wall ? smooth : big && (a - a0) % 9 == 4 && (b - b0) % 9 == 4 ? lamp : paving);
                    // plafond a caissons, porte par des poutres de bronze ; une lampe au milieu d'un caisson sur trois
                    final int i = a - a0, j = b - b0;
                    put(a, h1, b, wall ? smooth : i % 6 == 5 ? trim.setValue(BlockStateProperties.AXIS, Direction.Axis.Z) : j % 6 == 5 ? trim.setValue(BlockStateProperties.AXIS, Direction.Axis.X)
                            : i % 6 == 2 && j % 6 == 2 && (big || (i + j) % 12 == 4) ? lamp : ceiling);
                    for (int h = h0 + 1; h < h1; h++) {
                        if (!wall) {
                            clear(a, h, b);
                        } else {
                            // une travee de douze blocs : lampe, pilastre, panneau d'ecailles avec sa coquille, pilastre
                            final int at = Math.floorMod(along, 12), up = big ? (h - h0) % 9 : h - h0;
                            final boolean light = at == 2 && up == 4 || big && at == 8 && up == 7;
                            put(a, h, b, h == h1 - 1 ? smooth : h == h1 - 2 || big && up == 0 ? chiseled : light ? lamp : at == 5 || at == 11 ? pillar
                                    : at == 8 && up == 4 ? medallion : at > 6 && at < 10 && up > 2 && up < 6 ? panel : brick());
                        }
                    }
                }
            }
        }

        /** Couronne de bronze a quatre lampes, au bout d'une tige, a dix blocs sous le plafond. */
        private void chandelier(int a, int b) {
            final int low = top - 10;
            for (int h = low; h < top; h++) {
                put(a, h, b, h == low ? lamp : h == low + 1 ? bronze : trim);
            }
            for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                put(a + s[0], low + 1, b + s[1], trim.setValue(BlockStateProperties.AXIS, s[0] == 0 ? Direction.Axis.Z : Direction.Axis.X));
                put(a + 2 * s[0], low + 1, b + 2 * s[1], lamp);
            }
        }

        /** Les six salles, les portes, l'entree depuis la corniche, le balcon et l'escalier. */
        void shape(int last) {
            room(0, 35, 0, 35, 0, top, true);
            // lustres : sans eux le milieu de la salle, et la grande roue, restaient dans le noir
            for (int a : new int[]{6, 16, 26}) {
                chandelier(a, 6);
                chandelier(a, 25);
            }
            room(0, 16, 38, 54, 0, 9, false);
            room(19, 35, 38, 54, 0, 9, false);
            room(38, 54, 38, 54, 0, 9, false);
            room(38, 54, 19, 35, 0, 9, false);
            room(38, 54, 0, 16, last, last + 9, false);
            final BlockState air = Blocks.AIR.defaultBlockState();
            fill(7, 9, 1, 4, 36, 37, air);
            fill(17, 18, 1, 4, 45, 47, air);
            fill(36, 37, 1, 4, 45, 47, air);
            fill(45, 47, 1, 4, 36, 37, air);
            if (last == 0) {
                fill(45, 47, 1, 4, 17, 18, air);
            }
            // cloison de l'alcove, au fond de la derniere salle
            for (int a = 38; a <= 54; a++) {
                for (int h = last + 1; h < last + 9; h++) {
                    put(a, h, 4, h == last + 8 ? smooth : h == last + 7 ? chiseled : a % 6 == 4 ? pillar : brick());
                }
            }
            put(40, last + 5, 1, lamp);
            put(52, last + 5, 1, lamp);
            // entree : tunnel depuis la corniche
            tunnel();
            for (int a = 0; a <= 6; a++) {
                for (int b = 0; b <= 4; b++) {
                    put(a, balcony, b, b == 4 || a == 6 && b > 3 ? mossy : tiles);
                    put(a, balcony - 1, b, chiseled);
                }
            }
            for (int k = 0; k < balcony; k++) {
                for (int b = 0; b < 4; b++) {
                    final int h = balcony - 1 - k;
                    for (int g = 0; g <= h; g++) {
                        put(7 + k, g, b, g == h ? smooth : g == 0 ? smooth : bricks);
                    }
                }
            }
        }

        private void tunnel() {
            for (int along = -9; along < 0; along++) {
                for (int side = -1; side <= 5; side++) {
                    final int a = right ? along : side, b = right ? side : along;
                    if (hypot(x(a), z(b)) < R - 0.5) {
                        continue;
                    }
                    for (int h = balcony - 1; h <= balcony + 8; h++) {
                        final boolean wall = side < 0 || side > 4 || h <= balcony || h > balcony + 6;
                        if (wall) {
                            put(a, h, b, h <= balcony ? tiles : side < 0 || side > 4 ? pillar : chiseled);
                        } else if (hypot(x(a), z(b)) < R + 0.8) {
                            // vantail de bronze, etanche, tant que le lac n'est pas descendu sous la corniche
                            gate("wing" + number, x(a), floor + h, z(b), sluice);
                        } else {
                            clear(a, h, b);
                        }
                    }
                }
            }
            // percee du mur de la salle et du mur du lac
            for (int side = 0; side <= 4; side++) {
                for (int h = balcony + 1; h <= balcony + 6; h++) {
                    clear(right ? -1 : side, h, right ? side : -1);
                    clear(right ? -2 : side, h, right ? side : -2);
                }
                put(right ? -1 : side, balcony, right ? side : -1, tiles);
            }
        }

        /** Grille de cette ouverture, dans l'un des murs. */
        void bars(String name, int a0, int a1, int h0, int h1, int b0, int b1) {
            for (int a = a0; a <= a1; a++) {
                for (int b = b0; b <= b1; b++) {
                    for (int h = h0; h <= h1; h++) {
                        gate(name, x(a), floor + h, z(b), grille);
                    }
                }
            }
        }

        void pond(int a0, int a1, int b0, int b1) {
            for (int a = a0; a <= a1; a++) {
                for (int b = b0; b <= b1; b++) {
                    put(a, 0, b, water);
                    put(a, -1, b, smooth);
                    put(a, -2, b, smooth);
                }
            }
        }

        void curtain(List<BlockPos> into, int a0, int a1, int h1, int b) {
            for (int a = a0; a <= a1; a++) {
                for (int h = 1; h <= h1; h++) {
                    put(a, h, b, fall);
                    into.add(pos(a, h, b));
                    plan.dynamic.add(pos(a, h, b));
                }
            }
        }

        void smallValve(List<BlockPos> into, int a, int b, Direction facing) {
            put(a, 1, b, chiseled);
            final BlockPos p = pos(a, 2, b);
            valve(p.getX(), p.getY(), p.getZ(), facing);
            into.add(p);
        }

        void crabs(int a, int h, int b) {
            for (int i = 0; i < 3; i++) {
                plan.mobs.put(pos(a + i * 2 - 2, h, b + i % 2 * 2), TheRift.id("moss_crab"));
            }
        }

        void jar(int a, int h, int b) {
            plan.mobs.put(pos(a, h, b), TheRift.id("spitting_jar"));
        }

        /** Vanne de l'aile, coffre et raccourci vers la grande salle, derriere la cloison. */
        void alcove(int wing, int last, boolean shortcut) {
            final BlockPos v = pos(46, last, 1);
            greatValve(wing, v.getX(), v.getY(), v.getZ(), towardB);
            final BlockPos c = pos(50, last + 1, 1);
            chest(c.getX(), c.getY(), c.getZ(), towardB, "wing");
            if (shortcut) {
                bars("lesson" + wing, 36, 37, last + 1, last + 4, 1, 3);
            }
        }
    }

    /** Premier etage : deux aqueducs superposes, trois courants a couper, une salle ou l'on ferme deux vannes en sautant de socle en socle. */
    private void canals(Wing w) {
        w.shape(0);
        aqueduct(w, 11, 20, true);
        aqueduct(w, 26, 12, false);
        w.pond(0, 35, 22, 24);
        // trois courants coupent la salle devant la porte du fond ; chaque vanne en change deux
        for (int i = 0; i < 3; i++) {
            w.curtain(plan.curtains.get(i), 0, 25, 7, 27 + i * 3);
        }
        for (int a = 0; a <= 25; a++) {
            for (int i = 0; i < 3; i++) {
                w.put(a, 8, 27 + i * 3, chiseled);
            }
        }
        w.fill(26, 26, 1, 8, 25, 35, bricks);
        w.fill(27, 35, 1, 8, 25, 25, bricks);
        w.smallValve(plan.curtainValves, 6, 19, w.towardB.getOpposite());
        w.smallValve(plan.curtainValves, 14, 19, w.towardB.getOpposite());
        w.smallValve(plan.curtainValves, 22, 19, w.towardB.getOpposite());
        w.bars("canals", 7, 9, 1, 4, 36, 36);
        w.crabs(20, 1, 6);
        w.crabs(30, 1, 16);
        // salles : barque, rideau et son secret, puits aux quatre piles, cascade et jarre
        w.pond(1, 15, 44, 49);
        w.put(6, 0, 46, plank);
        w.put(7, 0, 46, plank);
        w.put(7, 0, 47, plank);
        w.put(10, 0, 45, plank);
        w.jar(14, 1, 52);
        w.curtain(new ArrayList<>(), 24, 30, 5, 53);
        final BlockPos s = w.pos(27, 1, 55);
        secret(1, s.getX(), s.getY(), s.getZ(), w.towardB.getOpposite());
        final BlockPos c = w.pos(21, 1, 41);
        chest(c.getX(), c.getY(), c.getZ(), w.towardB, "room");
        w.crabs(29, 1, 44);
        w.pond(42, 50, 42, 50);
        for (int[] p : new int[][]{{44, 44}, {48, 48}, {44, 48}, {48, 44}}) {
            w.fill(p[0], p[0], 0, 3, p[1], p[1], pillar);
        }
        w.jar(46, 0, 46);
        w.put(46, -1, 46, smooth);
        w.put(46, 0, 46, smooth);
        w.pond(40, 43, 19, 35);
        w.jar(51, 1, 27);
        w.crabs(49, 1, 31);
        // epreuve : deux vannes, cinq socles, l'eau monte
        for (int[] p : new int[][]{{40, 14}, {43, 10}, {47, 12}, {50, 8}, {53, 12}}) {
            w.fill(p[0], p[0], 1, 3, p[1], p[1], pillar);
            w.put(p[0], 4, p[1], mossy);
        }
        final List<BlockPos> marks = new ArrayList<>();
        for (int[] p : new int[][]{{40, 6}, {52, 6}}) {
            w.fill(p[0], p[0], 1, 3, p[1], p[1], pillar);
            final BlockPos v = w.pos(p[0], 4, p[1]);
            valve(v.getX(), v.getY(), v.getZ(), w.towardB);
            marks.add(v);
        }
        w.bars("lesson1", 45, 47, 1, 4, 4, 4);
        plan.lessons[1] = lesson(w, 0, marks);
        w.alcove(1, 0, true);
    }

    private ReefPlan.Lesson lesson(Wing w, int last, List<BlockPos> marks) {
        final BlockPos p = w.pos(38, last + 1, 5), q = w.pos(54, last + 8, 16);
        return new ReefPlan.Lesson(new BlockPos(Math.min(p.getX(), q.getX()), p.getY(), Math.min(p.getZ(), q.getZ())),
                new BlockPos(Math.max(p.getX(), q.getX()), q.getY(), Math.max(p.getZ(), q.getZ())), marks, w.pos(46, last + 1, last == 0 ? 20 : 16));
    }

    private void aqueduct(Wing w, int at, int height, boolean alongA) {
        for (int t = 0; t < 36; t++) {
            for (int n = 0; n < 5; n++) {
                final double q = (t % 12 - 6) / 5.0;
                final int open = Math.abs(q) < 1 ? (int) (height - 4 - Math.round((1 - Math.sqrt(1 - q * q)) * 5)) : 0;
                for (int k = 1; k <= height; k++) {
                    if (k <= open && t % 12 != 0) {
                        continue;
                    }
                    final BlockState b = k == height ? n == 0 || n == 4 ? mossy : water : k == height - 1 ? chiseled : t % 12 == 0 ? pillar : brick();
                    if (alongA) {
                        w.put(t, k, at + n, b);
                    } else {
                        w.put(at + n, k, t, b);
                    }
                }
            }
        }
    }

    /** Deuxieme etage : la grande roue de 24 blocs, trois roues a lancer de la plus petite a la plus grande, puis la boule et le mur fissure. */
    private void wheels(Wing w) {
        w.shape(0);
        w.pond(0, 35, 12, 20);
        final Direction across = w.towardB;
        for (int[] q : new int[][]{{29, 4, 27, 3}, {27, 6, 31, 5}, {17, 13, 14, 11}}) {
            final BlockPos p = w.pos(q[0], q[1], q[2]);
            plan.set(p.getX(), p.getY(), p.getZ(), ReefDungeonContent.WHEEL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, across)
                    .setValue(ReefDungeonContent.WheelBlock.TURNING, false).setValue(ReefDungeonContent.WheelBlock.SIZE, q[3]));
            plan.wheels.add(p);
            plan.dynamic.add(p);
            for (int side = -1; side <= 1; side += 2) {
                for (int h = 1; h <= q[1]; h++) {
                    w.put(q[0], h, q[2] + side * (q[3] > 8 ? 4 : 2), h == q[1] ? bronze : h % 6 == 4 ? lamp : pillar);
                }
            }
        }
        // conduite haute qui arrive sur la grande roue
        for (int a = 0; a <= 8; a++) {
            for (int b = 12; b <= 16; b++) {
                w.put(a, 24, b, b == 12 || b == 16 ? mossy : water);
                w.put(a, 23, b, chiseled);
            }
        }
        w.put(8, 24, 13, chiseled);
        w.put(8, 24, 14, chiseled);
        w.put(8, 24, 15, chiseled);
        w.smallValve(plan.wheelValves, 24, 23, w.towardB.getOpposite());
        w.smallValve(plan.wheelValves, 32, 23, w.towardB.getOpposite());
        w.smallValve(plan.wheelValves, 8, 23, w.towardB.getOpposite());
        // plates-formes suspendues
        for (int[] q : new int[][]{{31, 6, 10}, {4, 30, 7}}) {
            w.fill(q[0] - 2, q[0] + 2, q[2], q[2], q[1] - 2, q[1] + 2, plank);
            w.fill(q[0], q[0], q[2] + 1, 25, q[1], q[1], bronze);
        }
        w.bars("wheels", 7, 9, 1, 4, 36, 36);
        w.crabs(28, 1, 8);
        w.crabs(14, 1, 30);
        w.pond(5, 11, 38, 54);
        w.put(7, 0, 46, plank);
        w.put(8, 0, 46, plank);
        w.put(9, 0, 46, plank);
        w.jar(2, 1, 52);
        // engrenages de bois, rideau et secret
        for (int[] q : new int[][]{{22, 41, 2}, {26, 44, 4}, {31, 48, 2}}) {
            w.fill(q[0] - 1, q[0] + 1, q[2], q[2], q[1] - 1, q[1] + 1, plank);
        }
        w.curtain(new ArrayList<>(), 24, 30, 5, 53);
        final BlockPos s = w.pos(27, 1, 55);
        secret(2, s.getX(), s.getY(), s.getZ(), w.towardB.getOpposite());
        w.crabs(24, 1, 48);
        for (int n = 0; n < 4; n++) {
            w.fill(41 + n * 3, 41 + n * 3, 1, 2 + n, 42, 42, pillar);
            w.put(41 + n * 3, 3 + n, 42, bronze);
        }
        final BlockPos c = w.pos(52, 1, 52);
        chest(c.getX(), c.getY(), c.getZ(), w.towardB.getOpposite(), "room");
        w.jar(42, 1, 51);
        w.crabs(46, 1, 27);
        w.jar(52, 1, 22);
        // epreuve : la boule sort au-dessus de la porte, le mur fissure est en face
        for (int a = 43; a <= 49; a++) {
            for (int h = 1; h <= 5; h++) {
                gate("lesson2", w.x(a), w.floor + h, w.z(4), cracked);
            }
        }
        for (int a = 45; a <= 47; a++) {
            for (int h = 6; h <= 8; h++) {
                w.clear(a, h, 17);
                w.put(a, h, 18, bronze);
            }
        }
        w.fill(44, 48, 0, 0, 9, 12, chiseled);
        plan.lessons[2] = lesson(w, 0, List.of(w.pos(46, 6, 16)));
        w.alcove(2, 0, true);
    }

    /** Troisieme etage : un quartier entier sous l'eau, des poches d'air sous les plafonds, une salle a sec ou des crabes courent vers des coquilles. */
    private void drowned(Wing w) {
        w.shape(5);
        final int level = WATER[3] - w.floor;
        for (int[] h : new int[][]{{24, 6, 8, 8, 14}, {15, 7, 7, 7, 9}, {2, 16, 7, 8, 8}, {4, 27, 7, 7, 12}, {27, 17, 7, 7, 8}, {24, 27, 9, 7, 6}}) {
            for (int i = 0; i < h[2]; i++) {
                for (int j = 0; j < h[3]; j++) {
                    final boolean edge = i == 0 || j == 0 || i == h[2] - 1 || j == h[3] - 1, corner = (i == 0 || i == h[2] - 1) && (j == 0 || j == h[3] - 1);
                    for (int k = 1; k <= h[4]; k++) {
                        if (!edge && k < h[4] || edge && !corner && (i + j) % 3 == 1 && k % 4 == 2) {
                            continue;
                        }
                        w.put(h[0] + i, k, h[1] + j, k == h[4] ? mossy : corner ? pillar : brick());
                    }
                }
            }
            for (int k = 1; k < 4; k++) {
                w.clear(h[0] + h[2] / 2, k, h[1] + h[3] - 1);
                w.clear(h[0] + h[2] / 2, k, h[1]);
            }
        }
        for (int k = 1; k < 11; k++) {
            w.fill(17, 18, k, k, 19, 20, k == 10 ? lamp : pillar);
        }
        // l'eau, partout sauf la salle a sec ; poches d'air pres des plafonds
        for (int a = 0; a <= 54; a++) {
            for (int b = 0; b <= 54; b++) {
                final boolean big = a <= 35 && b <= 35, last = a >= 38 && b <= 16;
                for (int h = 1; h <= (big ? level : 8); h++) {
                    final boolean pocket = !big && h > 6 && a % 19 > 5 && a % 19 < 11 && (b - 38 + 57) % 19 > 5 && (b - 38 + 57) % 19 < 11;
                    if (!last && !pocket && plan.code(w.x(a), w.floor + h, w.z(b)) == ReefPlan.AIR) {
                        w.put(a, h, b, water);
                    }
                }
            }
        }
        for (int[] c : new int[][]{{8, 46}, {27, 46}, {46, 46}, {46, 27}}) {
            w.put(c[0], 8, c[1], lamp);
            for (int[] p : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
                w.fill(c[0] + p[0], c[0] + p[0], 1, 3 + (p[0] + 2 * p[1] + c[0]) % 3 + 2, c[1] + p[1], c[1] + p[1], pillar);
            }
        }
        final BlockPos c = w.pos(8, 1, 52);
        chest(c.getX(), c.getY(), c.getZ(), w.towardB.getOpposite(), "room");
        final BlockPos s = w.pos(27, 1, 55);
        secret(3, s.getX(), s.getY(), s.getZ(), w.towardB.getOpposite());
        w.fill(26, 28, 1, 3, 54, 54, water);
        w.fill(26, 28, 1, 3, 55, 55, water);
        // passage noye sous la salle a sec, et le trou par ou l'on sort de l'eau
        for (int b = 11; b <= 18; b++) {
            for (int a = 44; a <= 48; a++) {
                for (int h = 0; h <= 4; h++) {
                    final boolean wall = a == 44 || a == 48 || h == 0 || b == 11;
                    if (!(b > 16 && wall)) {
                        w.put(a, h, b, wall ? h == 0 ? paving : bricks : water);
                    }
                }
            }
        }
        w.fill(45, 47, 1, 4, 17, 18, water);
        w.fill(45, 47, 5, 5, 12, 14, water);
        for (int a = 44; a <= 48; a++) {
            w.put(a, 5, 11, mossy);
            w.put(a, 5, 15, mossy);
        }
        w.bars("lesson3", 45, 47, 6, 9, 4, 4);
        plan.lessons[3] = lesson(w, 5, List.of(w.pos(40, 6, 7), w.pos(52, 6, 7), w.pos(52, 6, 15), w.pos(41, 6, 15), w.pos(50, 6, 11), w.pos(42, 6, 11)));
        w.alcove(3, 5, false);
    }

    // --- Passages ---

    /** Tour d'escalier dans le mur du lac : de la surface au fond, une porte par corniche, grillee tant que l'eau n'est pas descendue. */
    private void tower() {
        final int cx = 54, h = 4;
        for (int x = cx - h - 1; x <= cx + h + 1; x++) {
            for (int z = -h - 1; z <= h + 1; z++) {
                final boolean wall = Math.abs(x - cx) > h || Math.abs(z) > h, corner = Math.abs(x - cx) > h && Math.abs(z) > h;
                for (int y = FLOOR - 1; y <= SURFACE + 9; y++) {
                    if (wall && y <= SURFACE) {
                        plan.set(x, y, z, corner ? pillar : y % 15 == 7 ? chiseled : brick());
                    } else if (wall && (corner || y > SURFACE + 7)) {
                        plan.set(x, y, z, y > SURFACE + 7 ? mossy : pillar);
                    } else if (y <= FLOOR) {
                        plan.set(x, y, z, paving);
                    } else if (y == SURFACE + 9) {
                        plan.set(x, y, z, tiles);
                    } else {
                        air(x, y, z);
                    }
                }
            }
        }
        spiral(cx, 0, h, FLOOR + 1, SURFACE + 1, 7.5, Math.PI, LEDGE[0] + 1);
        for (int i = 0; i < 4; i++) {
            final int level = i < 3 ? LEDGE[i] : FLOOR;
            for (int z = -1; z <= 1; z++) {
                for (int y = level + 1; y <= level + 4; y++) {
                    for (int x = R - 1; x <= cx - h - 1; x++) {
                        if (hypot(x, z) >= R) {
                            air(x, y, z);
                        }
                    }
                    gate("tower" + i, cx - h - 1, y, z, grille);
                }
                for (int x = R - 1; x < cx - h; x++) {
                    plan.set(x, level, z, tiles);
                }
            }
            plan.set(cx - h - 2, level + 5, 0, lamp);
        }
    }

    /**
     * Escalier en colimacon a demi-marches, sans saut : tour carree de demi-cote {@code h} autour d'une pile, un tour tous les {@code rise}
     * blocs, au niveau {@code anchor} dans la direction {@code from}.
     */
    private void spiral(int cx, int cz, int h, int y0, int y1, double rise, double from, int anchor) {
        for (int x = -h; x <= h; x++) {
            for (int z = -h; z <= h; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) < 2) {
                    for (int y = y0; y < y1; y++) {
                        plan.set(cx + x, y, cz + z, y % 8 == 0 && Math.abs(x) + Math.abs(z) == 1 ? lamp : pillar);
                    }
                    continue;
                }
                final double turn = Mth.positiveModulo((Math.atan2(z, x) - from) / (Math.PI * 2), 1.0);
                for (double t = anchor + turn * rise - 40 * rise; t < y1 + rise; t += rise) {
                    final double top = Math.floor(t * 2 + 0.25) / 2;
                    if (top <= y0 || top > y1) {
                        continue;
                    }
                    final int full = (int) Math.floor(top);
                    plan.set(cx + x, full - 1, cz + z, smooth);
                    if (top > full) {
                        plan.set(cx + x, full, cz + z, slab);
                    }
                }
            }
        }
    }

    /** Porte du fond, antichambre et escalier vers l'arene. */
    private void descent() {
        for (int x = 28; x <= 70; x++) {
            for (int z = 28; z <= 70; z++) {
                final double u = (x + z) / SQRT2, v = (x - z) / SQRT2, w = Math.abs(v);
                if (u < R - 1 || u > 84 || w > 9.4) {
                    continue;
                }
                if (u < 61.5) {
                    continue; // vestibule
                }
                final double floor = Math.max(AY, FLOOR - (u - 61) * 0.75);
                final double inner = 5.2;
                if (w > inner + 1.4) {
                    continue;
                }
                final int base = (int) Math.floor(floor);
                final boolean wall = w > inner;
                if (u >= 66) {
                    gallery(x, z, u, w, floor);
                    continue;
                }
                final int height = 8;
                for (int y = base - 3; y <= base; y++) {
                    plan.set(x, y, z, y == base ? wall ? mossy : tiles : smooth);
                }
                if (!wall && floor > base + 0.5) {
                    plan.set(x, base + 1, z, slab);
                }
                for (int y = base + 1; y <= base + height; y++) {
                    final boolean step = y == base + 1 && !wall && floor > base + 0.5;
                    if (wall || y == base + height) {
                        plan.set(x, y, z, y == base + height ? wall ? smooth : ceiling : y == base + height - 1 ? chiseled : Math.floorMod(Math.round(u), 5) == 0 ? pillar : brick());
                    } else if (!step) {
                        air(x, y, z);
                    }
                }
            }
        }
        vestibule();
    }

    /**
     * Entree de la premiere arene : un portail taille dans le mur du lac, puis une salle voutee. Tout est plein d'abord, puis creuse :
     * aucune roche nue ne reste entre les murs (retour de Luc, 29 decembre 2026).
     */
    private void vestibule() {
        final int f = FLOOR;
        for (int x = 20; x <= 56; x++) {
            for (int z = 20; z <= 56; z++) {
                final double u = (x + z) / SQRT2, w = Math.abs(x - z) / SQRT2, d = hypot(x, z);
                if (d < R || u > 62.6 || w > 11.4) {
                    continue;
                }
                final boolean facade = d < R + 1.6, hall = u >= 49.5 && u < 60.5;
                final int bay = Math.floorMod(Math.round((float) u), 4);
                for (int k = -3; k <= 17; k++) {
                    // voutes : le portail et les deux passages en plein cintre, la salle en berceau large
                    final double door = k <= 5 ? w : hypot(w, k - 5), room = k <= 7 ? w : 8.2 * hypot(w / 8.2, (k - 7) / 5.0);
                    final boolean open = k > 0 && (hall ? room < 8.2 : door < 5.2) && (u <= 61.5 || k <= 6);
                    if (!open && u > 61.5 && w < 6.7 && k <= 7) {
                        continue; // escalier
                    }
                    if (open) {
                        if (facade) {
                            gate(BOTTOM, x, f + k, z, sluice);
                        } else if (hall && k == 1 && w > 7.2 && bay == 0) {
                            plan.set(x, f + k, z, base);
                        } else if (hall && w > 7.2 && bay == 0) {
                            plan.set(x, f + k, z, k == 5 ? lamp : pillar);
                        } else {
                            air(x, f + k, z);
                        }
                        continue;
                    }
                    final BlockState b;
                    if (k <= 0) {
                        b = k < 0 ? smooth : w < 1.2 ? tiles : w > 2.4 && w < 3.4 || w > 7.2 ? smooth : paving;
                    } else if (facade) {
                        b = k == 17 ? smooth : k == 16 ? chiseled : k == 15 ? smooth
                                : door < 6.4 ? k > 5 && w < 0.8 ? medallion : bronze : door < 7.6 ? k <= 5 ? pillar : smooth
                                : w > 10.2 ? pillar : k < 3 ? bricks : k == 12 && w > 7.6 && w < 8.6 ? medallion : panel;
                    } else if (hall) {
                        b = room >= 9.6 ? bricks : k > 7 ? bay == 0 ? bronze : (w < 1 || w > 4.6 && w < 5.6) && bay == 2 ? lamp : ceiling : k == 7 ? chiseled : k > 1 && k < 6 ? k == 4 && bay == 2 ? medallion : panel : bricks;
                    } else {
                        b = door < 6.4 ? k > 5 ? bronze : pillar : door < 7.6 && k > 5 ? smooth : bricks;
                    }
                    plan.set(x, f + k, z, b);
                }
            }
        }
    }

    /** Fin de l'escalier, dans le vide : une voute de verre et de bronze jusqu'a la cloche. */
    private void gallery(int x, int z, double u, double w, double floor) {
        final int base = (int) Math.floor(floor), rib = Math.floorMod((int) Math.round(u), 5);
        final boolean wall = w > 5.2;
        for (int y = base - 5 + (int) Math.round(w * w / 14); y <= base; y++) {
            plan.set(x, y, z, y == base ? wall ? mossy : tiles : y > base - 2 ? smooth : bricks);
        }
        if (!wall && floor > base + 0.5) {
            plan.set(x, base + 1, z, slab);
        }
        final double height = 8.4;
        for (int y = base + 1; y <= base + 9; y++) {
            final double h = y - base;
            final boolean out = sq(w / 6.7) + sq(h / height) >= 1 && !(wall && h <= 3), in = !wall && sq(w / 5.4) + sq(h / (height - 1.6)) < 1;
            if (out && u < 67) {
                // arche pleine contre le bout du couloir de pierre : la voute, plus basse, laisserait un trou dans le coin
                plan.set(x, y, z, pillar);
                continue;
            }
            if (out || in && h == 1 && floor > base + 0.5) {
                continue;
            }
            if (in) {
                air(x, y, z);
            } else {
                plan.set(x, y, z, h <= 1 ? bricks : h == 2 && wall ? chiseled : rib == 0 ? pillar : w < 0.8 ? bronze : glass);
            }
        }
        if (wall && rib == 0) {
            plan.set(x, base + 3, z, lamp);
        }
    }

    // --- Arenes ---

    private void arena() {
        final int reach = AR + 3;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                final double d = hypot(x, z);
                final int px = AX + x, pz = AZ + z;
                if (d < AR + 0.5) {
                    final boolean ring = Math.abs(d - 12) < 0.6 || Math.abs(d - 30) < 0.6;
                    plan.set(px, AY, pz, d < 3 ? smooth : ring ? chiseled : d > AR - 3 ? tiles : paving);
                    final int bottom = AY - (int) (4 + 6 * Math.sqrt(Math.max(0, 1 - sq(d / (AR + 1)))) + 3 * noise(x, z, 5, 9));
                    for (int y = AY - 1; y > Math.max(bottom, ReefPlan.MIN_Y); y--) {
                        plan.set(px, y, pz, y > AY - 3 ? bricks : noise(x + y, z, 5, 7) > 0.65 ? mossStone : stone);
                    }
                    for (int y = AY + 1; y < AY + 40; y++) {
                        air(px, y, pz);
                    }
                } else if (d < AR + 2.6) {
                    final int rib = Math.floorMod(Math.round(Math.atan2(z, x) * 36), 9);
                    for (int y = AY - 3; y <= AY + 7; y++) {
                        plan.set(px, y, pz, y == AY + 7 ? mossy : y == AY + 6 ? chiseled : rib == 0 ? pillar : brick());
                    }
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            final double a = (i * 45 + 22.5) * RAD;
            final int cx = AX + (int) Math.round(23 * Math.cos(a)), cz = AZ + (int) Math.round(23 * Math.sin(a));
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    for (int k = 1; k <= PLINTH; k++) {
                        plan.set(cx + x, AY + k, cz + z, k == PLINTH ? mossy : k == PLINTH - 1 ? chiseled : k == 3 && Math.abs(x) == 2 && Math.abs(z) == 2 ? lamp : pillar);
                    }
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            final int mx = MOUTHS[i][0], mz = MOUTHS[i][1];
            final boolean alongZ = Math.abs(mx) > Math.abs(mz);
            final int sx = alongZ ? Integer.signum(mx) : 0, sz = alongZ ? 0 : Integer.signum(mz);
            for (int s = -5; s <= 5; s++) {
                for (int e = -1; e < 3; e++) {
                    final int x = AX + mx + (alongZ ? sx * e : s), z = AZ + mz + (alongZ ? s : sz * e);
                    for (int k = -2; k <= 14; k++) {
                        if (e == -1 && (Math.abs(s) < 4 || k < 1)) {
                            continue;
                        }
                        final boolean mouth = Math.abs(s) <= 2 && k >= 4 && k <= 11 && e < 2;
                        plan.set(x, AY + k, z, mouth ? e == 0 ? grille : bronze : k == 14 ? mossy : k == 13 ? chiseled : Math.abs(s) >= 4 ? pillar : brick());
                    }
                }
            }
            final BlockPos v = arenaValve(i);
            plan.set(v.getX(), v.getY() - 3, v.getZ(), pillar);
            plan.set(v.getX(), v.getY() - 2, v.getZ(), pillar);
            plan.set(v.getX(), v.getY() - 1, v.getZ(), chiseled);
            valve(v.getX(), v.getY(), v.getZ(), alongZ ? mx > 0 ? Direction.WEST : Direction.EAST : mz > 0 ? Direction.NORTH : Direction.SOUTH);
        }
        bell();
        // porte de l'arene et grille de la salle de la fontaine
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                final double d = hypot(x, z), u = (x + z) / SQRT2, w = Math.abs(x - z) / SQRT2;
                if (d < AR + 0.5 || d >= AR + 2.6 || w > 7.4) {
                    continue;
                }
                for (int k = 1; k <= 11; k++) {
                    if (w < 5 && k <= 8) {
                        if (u < 0) {
                            air(AX + x, AY + k, AZ + z);
                            plan.gate(ARENA).add(new BlockPos(AX + x, AY + k, AZ + z));
                            plan.dynamic.add(new BlockPos(AX + x, AY + k, AZ + z));
                        } else if (k <= 6 && w < 3) {
                            gate(FOUNTAIN, AX + x, AY + k, AZ + z, grille);
                        }
                    } else if (u < 0) {
                        plan.set(AX + x, AY + k, AZ + z, k == 11 ? mossy : k == 10 ? chiseled : pillar);
                    }
                }
                plan.set(AX + x, AY, AZ + z, tiles);
            }
        }
        // portail : le bout de la galerie, plein autour de la porte
        for (int x = -reach - 3; x < 0; x++) {
            for (int z = -reach - 3; z < 0; z++) {
                final double d = hypot(x, z), w = Math.abs(x - z) / SQRT2, floor = Math.max(AY, FLOOR - ((AX + x + AZ + z) / SQRT2 - 61) * 0.75);
                if (d < AR + 2.6 || d >= AR + 5 || w > 7.4) {
                    continue;
                }
                for (int k = -3; k <= 11; k++) {
                    if (w >= 5 || k > 8) {
                        plan.set(AX + x, AY + k, AZ + z, k == 11 ? mossy : k == 10 ? chiseled : pillar);
                    } else if (AY + k > floor + 1) {
                        air(AX + x, AY + k, AZ + z);
                    }
                }
            }
        }
        // crue : toutes les cases que l'eau remplira
        for (int k = 1; k <= FLOOD; k++) {
            for (int x = -AR; x <= AR; x++) {
                for (int z = -AR; z <= AR; z++) {
                    if (hypot(x, z) < AR + 0.5) {
                        plan.dynamic.add(new BlockPos(AX + x, AY + k, AZ + z));
                    }
                }
            }
        }
    }

    /** Vanne de l'arene a cote de la bouche {@code i}. */
    public static BlockPos arenaValve(int i) {
        final int mx = MOUTHS[i][0], mz = MOUTHS[i][1];
        final boolean alongZ = Math.abs(mx) > Math.abs(mz);
        final int in = 5, side = 9;
        return alongZ ? new BlockPos(AX + mx - Integer.signum(mx) * in, AY + 4, AZ + mz + side) : new BlockPos(AX + mx + side, AY + 4, AZ + mz - Integer.signum(mz) * in);
    }

    /** Rayon et hauteur de la cloche de verre, comptes du haut du mur de l'arene. */
    private static final double BELL_R = AR + 2.6, BELL_H = 33;

    /** Dans la cloche, verre compris ; {@code k} : hauteur au-dessus du mur. */
    private static boolean inBell(double x, double k, double z) {
        return k <= 0 || sq(hypot(x, z) / BELL_R) + Math.pow(k / BELL_H, 2.2) < 1;
    }

    /** La cloche, son dessous, la galerie qui y mene et la salle de la fontaine : fermees pour toujours a qui vient du dehors. */
    static boolean isSealed(BlockPos p) {
        final double u = (p.getX() + p.getZ()) / SQRT2, w = Math.abs(p.getX() - p.getZ()) / SQRT2;
        return hypot(p.getX() - AX, p.getZ() - AZ) < AR + 4 && p.getY() < AY + 50 || u > 61 && w < 7.5 && p.getY() < AY + 27
                || hypot(p.getX() - fountain().getX(), p.getZ() - fountain().getZ()) < 11 && p.getY() < AY + 16;
    }

    /**
     * L'arene est sous cloche : une bulle de verre armee de bronze, comme la chambre du coeur du temple de Crash Island. On y voit
     * le vide de partout, on n'y entre que par l'escalier, et elle reste incassable apres la victoire ({@link ReefRules}).
     */
    private void bell() {
        final int reach = AR + 3;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                final double d = hypot(x, z), turn = Mth.positiveModulo(Math.atan2(z, x) / (Math.PI / 8) + 0.5, 1.0) - 0.5;
                final double off = Math.abs(turn) * Math.PI / 8 * d;
                for (int k = 1; k <= BELL_H; k++) {
                    if (!inBell(x, k, z)) {
                        break;
                    }
                    if (inBell(x + 1, k, z) && inBell(x - 1, k, z) && inBell(x, k, z + 1) && inBell(x, k, z - 1) && inBell(x, k + 1, z)) {
                        continue;
                    }
                    final boolean rib = off < 0.8, ring = k == 9 || k == 19 || k == 27;
                    if (free(AX + x, AY + 7 + k, AZ + z)) {
                        plan.set(AX + x, AY + 7 + k, AZ + z, d < 4 ? d < 2 ? lamp : bronze : rib && ring ? lamp : rib || ring ? bronze : glass);
                    }
                }
            }
        }
        // bouton de la cloche
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                final double d = hypot(x, z);
                for (int k = 0; k < 7; k++) {
                    if (d < (k < 1 ? 3.6 : k < 3 ? 1.6 : k < 6 ? 2.7 : 1.2)) {
                        plan.set(AX + x, AY + 7 + (int) BELL_H + k, AZ + z, k == 4 ? lamp : k < 1 ? chiseled : bronze);
                    }
                }
            }
        }
    }

    /** Salle de la fontaine des marees, derriere l'arene : une petite bulle collee a la grande. */
    private void fountainRoom() {
        final BlockPos p = fountain();
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                final int px = p.getX() + x, pz = p.getZ() + z;
                final double e = hypot(x, z), d = hypot(px - AX, pz - AZ), w = Math.abs(px - pz) / SQRT2;
                if (d < AR + 2.6 || e >= 9.6) {
                    continue;
                }
                final boolean passage = w < 3 && d < AR + 6 && e > 7.4;
                final int keel = (int) (3 + 9 * Math.sqrt(Math.max(0, 1 - sq(e / 9.7))) + 3 * noise(px, pz, 4, 14));
                for (int k = -keel; k <= 0; k++) {
                    plan.set(px, AY + k, pz, k == 0 ? e < 2.2 ? chiseled : tiles : k > -3 ? bricks : noise(px + k, pz, 5, 7) > 0.65 ? mossStone : stone);
                }
                for (int k = 1; k <= 14; k++) {
                    final boolean inside = bubble(x, k, z), shell = inside && !(bubble(x + 1, k, z) && bubble(x - 1, k, z) && bubble(x, k, z + 1) && bubble(x, k, z - 1) && bubble(x, k + 1, z));
                    final int px2 = px - AX, pz2 = pz - AZ;
                    if (!inside || k > 7 && inBell(px2, k - 7, pz2)) {
                        continue;
                    }
                    final boolean rib = Math.abs(Mth.positiveModulo(Math.atan2(z, x) / (Math.PI / 4), 1.0) - 0.5) * Math.PI / 4 * e < 0.7;
                    final boolean wall = k <= 3 && e >= 7.4;
                    if (passage && k <= 6) {
                        air(px, AY + k, pz);
                    } else if (wall) {
                        plan.set(px, AY + k, pz, k == 3 ? mossy : k == 2 ? chiseled : brick());
                    } else if (shell || passage && k == 7) {
                        plan.set(px, AY + k, pz, e < 1.6 ? lamp : rib || passage ? bronze : glass);
                    } else {
                        air(px, AY + k, pz);
                    }
                }
            }
        }
        plan.set(p.getX(), p.getY(), p.getZ(), ReefDungeonContent.FOUNTAIN.get().defaultBlockState());
        plan.dynamic.add(p);
        chest(p.getX() + 3, p.getY(), p.getZ() - 3, Direction.NORTH, "fountain");
        plan.set(p.getX() - 3, p.getY(), p.getZ() + 3, lamp);
    }

    private static boolean bubble(int x, int k, int z) {
        return sq(hypot(x, z) / 9.6) + Math.pow(Math.max(0, k - 4) / 9.0, 2.2) < 1;
    }

    public static BlockPos fountain() {
        return new BlockPos(AX + 33, AY + 1, AZ + 33);
    }

    /**
     * Banc de nuages ou reposent l'arene, le bout de sa galerie et la salle de la fontaine (demande de Luc, 29 decembre 2026) : de gros
     * bourrelets serres, plats dessous et ronds dessus, qui debordent tout autour et remontent contre le mur.
     */
    private void clouds() {
        final List<double[]> puffs = new ArrayList<>();
        for (int[] ring : new int[][]{{0, 1, 13}, {13, 7, 12}, {25, 13, 12}, {AR + 1, 21, 11}, {AR + 11, 22, 9}, {AR + 19, 15, 7}}) {
            for (int i = 0; i < ring[1]; i++) {
                final double a = (i + random.nextDouble() * 0.6) * Math.PI * 2 / ring[1], far = ring[0] + (random.nextDouble() - 0.5) * 4, r = ring[2] * (0.8 + 0.45 * random.nextDouble());
                final double high = ring[0] > AR ? AY - 7 - (ring[0] - AR) * 0.32 + 5 * random.nextDouble() : AY - 13 + 3 * random.nextDouble();
                puffs.add(new double[]{AX + far * Math.cos(a), high, AZ + far * Math.sin(a), r});
            }
        }
        for (int i = 0; i < 9; i++) {
            final double a = i * Math.PI * 2 / 9, r = 7 + 2 * random.nextDouble();
            puffs.add(new double[]{fountain().getX() + 10 * Math.cos(a), AY - 6 + 3 * random.nextDouble(), fountain().getZ() + 10 * Math.sin(a), r});
        }
        for (double[] p : puffs) {
            final int reach = (int) p[3] + 2;
            for (int x = (int) p[0] - reach; x <= p[0] + reach; x++) {
                for (int z = (int) p[2] - reach; z <= p[2] + reach; z++) {
                    if (!plan.isOutside(x, z)) {
                        continue;
                    }
                    final double d = hypot(x - p[0], z - p[2]), u = (x + z) / SQRT2, w = Math.abs(x - z) / SQRT2, arena = hypot(x - AX, z - AZ);
                    final double r = p[3] * (0.82 + 0.36 * noise(x, z, 5, 12));
                    if (d >= r) {
                        continue;
                    }
                    final double bulge = Math.sqrt(1 - sq(d / r));
                    final int from = (int) Math.max(ReefPlan.MIN_Y + 1, p[1] - 0.34 * r * bulge), to = (int) Math.round(p[1] + 0.62 * r * bulge);
                    final boolean room = arena < AR + 2.6 || w < 8.4 && u < 117 || hypot(x - fountain().getX(), z - fountain().getZ()) < 10;
                    for (int y = from; y <= (room ? Math.min(to, AY - 1) : Math.min(to, AY + 4)); y++) {
                        if (free(x, y, z)) {
                            plan.set(x, y, z, cloud);
                        }
                    }
                }
            }
        }
    }

    // --- Le temps a passe ---

    /** Sable et mousse amasses au pied des murs, eboulis, lierre : les ruines de surface ne sont plus posees sur un sol neuf. */
    private void bury() {
        final BlockState ivy = BiomeContent.RIFT_IVY.get().defaultBlockState();
        final int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        final List<int[]> raise = new ArrayList<>();
        for (int x = ReefPlan.MIN + 4; x < ReefPlan.MIN + ReefPlan.SIZE - 4; x++) {
            for (int z = ReefPlan.MIN + 4; z < ReefPlan.MIN + ReefPlan.SIZE - 4; z++) {
                final int top = plan.ground(x, z);
                if (top == 0 || hypot(x, z) < R + 10 || !isGround(x, top, z) || plan.code(x, top + 1, z) > ReefPlan.LAKE && !isPlant(x, top + 1, z)) {
                    continue;
                }
                double near = 9;
                boolean doorway = false;
                for (int a = -4; a <= 4; a++) {
                    for (int b = -4; b <= 4; b++) {
                        final double d = hypot(a, b);
                        if (d > 4.3 || !isWall(x + a, top + 4, z + b)) {
                            continue;
                        }
                        if (!isWall(x + a, top + 1, z + b) && !isWall(x + a, top + 2, z + b)) {
                            doorway |= d < 4; // passage : on n'y met rien
                        } else {
                            near = Math.min(near, d);
                        }
                    }
                }
                final double heap = doorway || near > 4.3 ? 0 : (4.6 - near) * (0.25 + 0.75 * noise(x, z, 7, 93)) - 0.3;
                if (heap >= 1) {
                    raise.add(new int[]{x, top, z, (int) heap});
                } else if (near > 2 && !doorway && near < 6 && random.nextInt(14) == 0) {
                    plan.set(x, top + 1, z, random.nextInt(3) == 0 ? cracked : mossy);
                }
                // lierre qui pend le long du mur
                for (int[] s : steps) {
                    if (noise(x + s[1] * 3, z + s[0] * 3, 5, 94) < 0.62 || !isWall(x + s[0], top + 4, z + s[1])) {
                        continue;
                    }
                    int y = top + 5 + random.nextInt(9);
                    while (y > top + 3 && !isWall(x + s[0], y, z + s[1])) {
                        y--;
                    }
                    final BlockState hung = ivy.setValue(net.minecraft.world.level.block.VineBlock.getPropertyForFace(Direction.fromDelta(s[0], 0, s[1])), true);
                    for (int k = 2 + random.nextInt(6); k > 0 && isWall(x + s[0], y, z + s[1]) && plan.code(x, y, z) == ReefPlan.AIR && y > top; k--) {
                        plan.set(x, y--, z, hung);
                    }
                }
            }
        }
        for (int[] c : raise) {
            final boolean sandy = noise(c[0], c[2], 9, 95) > 0.45;
            for (int k = 1; k <= c[3]; k++) {
                plan.set(c[0], c[1] + k, c[2], k < c[3] ? dirt : sandy ? sand : moss);
            }
            if (isPlant(c[0], c[1] + c[3] + 1, c[2])) {
                air(c[0], c[1] + c[3] + 1, c[2]);
            }
            if (!sandy) {
                plant(c[0], c[1] + c[3] + 1, c[2], 0.35);
            }
        }
    }

    private boolean is(int x, int y, int z, BlockState... any) {
        final short c = plan.code(x, y, z);
        for (BlockState b : any) {
            if (c > ReefPlan.LAKE && plan.state(c).is(b.getBlock())) {
                return true;
            }
        }
        return false;
    }

    private boolean isGround(int x, int y, int z) {
        return is(x, y, z, moss, sand, gravel, mossStone);
    }

    private boolean isPlant(int x, int y, int z) {
        final short c = plan.code(x, y, z);
        return c > ReefPlan.LAKE && plan.state(c).canBeReplaced() || c > ReefPlan.LAKE && plan.state(c).getBlock() instanceof net.minecraft.world.level.block.BushBlock;
    }

    private boolean isWall(int x, int y, int z) {
        return is(x, y, z, bricks, cracked, mossy, pillar, chiseled, panel);
    }

    /** Citerne de l'Ermite des profondeurs, escalier qui y mene et jardin de nacre. */
    private void cistern() {
        for (int x = -CR - 3; x <= CR + 3; x++) {
            for (int z = -CR - 3; z <= CR + 3; z++) {
                final double d = hypot(x, z), an = Math.atan2(z, x);
                if (d < CR + 0.5) {
                    plan.set(x, CY, z, d < 5 ? d < 4 ? grille : bronze : Math.abs(d - 14) < 0.6 || Math.abs(d - 26) < 0.6 ? smooth : d > CR - 4 ? tiles : paving);
                    plan.set(x, CY - 1, z, smooth);
                    for (int y = CY + 1; y < CTOP; y++) {
                        air(x, y, z);
                    }
                    plan.set(x, CTOP, z, d % 10 < 1.5 ? smooth : ceiling);
                    plan.set(x, CTOP + 1, z, smooth);
                } else if (d < CR + 2.6) {
                    final double rib = Mth.positiveModulo(an / (Math.PI / 14), 1.0);
                    for (int y = CY - 1; y <= CTOP + 1; y++) {
                        plan.set(x, y, z, rib > 0.86 ? pillar : y == CY + 18 || y == CTOP - 1 ? chiseled : y == CY + 11 && Math.abs(rib - 0.43) < 0.1 ? lamp
                                : Math.abs(rib - 0.43) < 0.26 && y > CY + 2 && y < CY + 10 ? panel : brick());
                    }
                }
            }
        }
        for (int i = 0; i < 10; i++) {
            final BlockPos c = column(i);
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (Math.abs(x) == 2 && Math.abs(z) == 2) {
                        continue;
                    }
                    for (int y = CY + 1; y <= CY + columnHeight(i); y++) {
                        final int k = y - CY;
                        plan.set(c.getX() + x, y, c.getZ() + z, k == 1 || k == columnHeight(i) ? mossy : k == 12 ? lamp : pillar);
                    }
                }
            }
        }
        for (int[] b : BELLS) {
            for (int s = -1; s <= 1; s += 2) {
                for (int k = 1; k <= 13; k++) {
                    plan.set(b[0] + s * 4, CY + k, b[1] - s * 4, k > 12 ? mossy : pillar);
                }
            }
            for (int t = -4; t <= 4; t++) {
                plan.set(b[0] + t, CY + 13, b[1] - t, chiseled);
                plan.set(b[0] + t, CY + 14, b[1] - t, mossy);
                plan.set(b[0] + t + 1, CY + 14, b[1] - t, mossy);
            }
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    final double d = hypot(x, z);
                    for (int k = 0; k < 8; k++) {
                        final double r = k == 0 ? 3.4 : k < 3 ? 2.9 : k < 6 ? 2.3 : 1.5;
                        if (d <= r && (d > r - 1.3 || k == 7)) {
                            plan.set(b[0] + x, CY + 5 + k, b[1] + z, bronze);
                        }
                    }
                }
            }
            plan.set(b[0], CY + 4, b[1], ReefDungeonContent.BELL.get().defaultBlockState());
            plan.dynamic.add(new BlockPos(b[0], CY + 4, b[1]));
        }
        // escalier : sous la dalle du temple, tunnel vers le nord, colimacon, porte de la citerne
        for (int z = -7; z >= SHAFT_Z + 5; z--) {
            final double floor = Math.max(TUNNEL, FLOOR + 0.5 - (-7 - z) * 1.0);
            final int base = (int) Math.floor(floor);
            for (int x = -3; x <= 3; x++) {
                final boolean wall = Math.abs(x) == 3;
                for (int y = base - 1; y <= (z < -14 ? TUNNEL + 5 : FLOOR); y++) {
                    if (y == FLOOR && !wall && z >= -13) {
                        continue; // la dalle
                    }
                    if (wall || y <= base || y == TUNNEL + 5 && z < -14) {
                        plan.set(x, y, z, y == base && !wall ? smooth : Math.floorMod(z, 6) == 0 ? pillar : bricks);
                    } else {
                        air(x, y, z);
                    }
                }
                if (Math.abs(x) == 3 && Math.floorMod(z, 6) == 3 && z < -14) {
                    plan.set(x, TUNNEL + 3, z, lamp);
                }
            }
        }
        final int h = 4;
        for (int x = -h - 1; x <= h + 1; x++) {
            for (int z = SHAFT_Z - h - 1; z <= SHAFT_Z + h + 1; z++) {
                final boolean wall = Math.abs(x) > h || Math.abs(z - SHAFT_Z) > h;
                for (int y = CY - 1; y <= TUNNEL + 6; y++) {
                    if (wall || y <= CY || y == TUNNEL + 6) {
                        plan.set(x, y, z, y <= CY ? paving : brick());
                    } else {
                        air(x, y, z);
                    }
                }
            }
        }
        spiral(0, SHAFT_Z, h, CY + 1, TUNNEL + 1, 7, Math.PI / 2, CY + 1);
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 4; y++) {
                air(x, TUNNEL + y, SHAFT_Z + h + 1);
            }
            plan.set(x, TUNNEL, SHAFT_Z + h + 1, smooth);
            for (int z = SHAFT_Z + h + 1; z <= -CR + 1; z++) {
                for (int y = -1; y <= 6; y++) {
                    if (hypot(x, z) < CR + 0.5) {
                        continue;
                    }
                    final boolean wall = false;
                    if (y <= 0 || wall) {
                        plan.set(x, CY + y, z, tiles);
                    } else if (y == 6) {
                        plan.set(x, CY + y, z, chiseled);
                    } else {
                        air(x, CY + y, z);
                    }
                }
            }
        }
        pearlGarden();
    }

    public static BlockPos column(int i) {
        final double a = (i * 36 + 9) * RAD;
        return new BlockPos((int) Math.round(31 * Math.cos(a)), CY, (int) Math.round(31 * Math.sin(a)));
    }

    /** Colonnes hautes au fond, brisees devant. */
    public static int columnHeight(int i) {
        final BlockPos c = column(i);
        return c.getX() + c.getZ() > 4 ? i % 2 == 0 ? 5 : 8 : CTOP - CY - 1;
    }

    private void pearlGarden() {
        final int gx = -57, gz = 16;
        for (int x = -15; x <= 15; x++) {
            for (int z = -13; z <= 13; z++) {
                final double d = hypot(x / 15.0, z / 13.0) + 0.16 * (noise(gx + x, gz + z, 6, 70) - 0.5);
                if (d > 1 || hypot(gx + x, gz + z) < CR + 3) {
                    continue;
                }
                final int roof = CY + 4 + (int) (9 * Math.sqrt(Math.max(0, 1 - d * d)));
                plan.set(gx + x, CY, gz + z, noise(x, z, 5, 71) > 0.6 ? gravel : sand);
                plan.set(gx + x, CY - 1, gz + z, sandstone);
                for (int y = CY + 1; y < roof; y++) {
                    air(gx + x, y, gz + z);
                }
                plan.set(gx + x, roof, gz + z, noise(x, z, 4, 72) > 0.72 ? lamp : coral());
            }
        }
        for (int x = -45; x <= -37; x++) {
            for (int z = 12; z <= 20; z++) {
                final double d = hypot(x, z);
                if (d < CR + 0.5) {
                    continue;
                }
                for (int k = 1; k <= 8; k++) {
                    final int e = Math.abs(z - 16);
                    if (e > 3 || k == 8) {
                        plan.set(x, CY + k, z, k == 8 ? mossy : pillar);
                    } else if (d < CR + 1.7) {
                        gate(PEARLS, x, CY + k, z, grille);
                    } else {
                        air(x, CY + k, z);
                    }
                }
                plan.set(x, CY, z, tiles);
            }
        }
        for (int i = 0; i < 9; i++) {
            final double a = i * 40 * RAD;
            final int x = gx + (int) Math.round(9 * Math.cos(a)) - 1, z = gz + (int) Math.round(8 * Math.sin(a));
            if (x > -47 || i == 0) {
                continue;
            }
            final Direction out = Direction.fromYRot(Math.toDegrees(Math.atan2(-(gx - x), gz - z)));
            plan.set(x, CY + 1, z, ReefDungeonContent.SHELL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out));
            plan.shells.add(new BlockPos(x, CY + 1, z));
            plan.dynamic.add(new BlockPos(x, CY + 1, z));
        }
        for (int i = 0; i < 12; i++) {
            final int x = gx + random.nextInt(22) - 12, z = gz + random.nextInt(18) - 9;
            if (plan.code(x, CY, z) > ReefPlan.LAKE && free(x, CY + 1, z) && plan.code(x, CY + 1, z) == ReefPlan.AIR && x < -46) {
                set(x, CY + 1, z, (random.nextBoolean() ? ReefContent.ROSE_CORAL : ReefContent.SEA_ANEMONE).get().defaultBlockState());
            }
        }
    }
}
