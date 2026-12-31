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
    public static final int SURFACE = 102, R = 45, FLOOR = 42, HALL = 20;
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
    static final String DIVE = "drowned";
    public static final String BOTTOM = "bottom", ARENA = "arena", FOUNTAIN = "fountain", SOURCE = "source", SLAB = "slab", PEARLS = "pearls", TEMPLE = "temple";
    private static final double SQRT2 = Math.sqrt(2), RAD = Math.PI / 180;
    /** Les quatre chutes des aqueducs, en degres depuis le colosse (a 225) : les deux du bout, puis les deux pres de lui, dans l'ordre des vannes. */
    private static final int[] SPOUTS = {65, -65, 38, -38};
    /** Piles des aqueducs, en degres depuis le colosse ; la premiere arche part de sa jarre. */
    private static final double[] PIERS = {26, 54, 78};

    private static final ReefPlan[] CACHE = new ReefPlan[2];
    private static final ReefSite[] KEYS = new ReefSite[2];

    private final ReefPlan plan = new ReefPlan();
    private final ReefSite site;
    private final RandomSource random;
    private final ReefWall fence;
    /** Places prises en surface : maisons, tours, petits monuments (x0, z0, x1, z1). */
    private final List<int[]> taken = new ArrayList<>();

    private final BlockState bricks, cracked, rooted, mossy, chiseled, pillar, tiles, paving, smooth, lamp, bronze, grille, water, fall, stone, mossStone,
            moss, dirt, sand, gravel, sandstone, plank, log, glass, cloud, slab, base, capital, panel, medallion, ceiling, trim, sluice, wall;

    private ReefDungeon(ReefSite site) {
        this.site = site;
        this.random = RandomSource.create(site.seed());
        this.fence = ReefWall.of(site);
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

    /** Vanne fixee au flanc d'un pilier dont ({@code x, y, z}) est la tete ; posee dessus, elle s'y enfonçait (Luc, 29 decembre 2026). */
    private BlockPos valve(int x, int y, int z, Direction facing) {
        plan.set(x, y, z, chiseled);
        final BlockPos p = new BlockPos(x, y, z).relative(facing);
        plan.set(p.getX(), p.getY(), p.getZ(), ReefDungeonContent.VALVE.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
        plan.dynamic.add(p);
        return p;
    }

    /** Bouche d'eau au plafond, au-dessus de cette case du sol. */
    private void spout(int lesson, BlockPos ground) {
        BlockPos p = ground;
        while (plan.code(p.above()) == ReefPlan.AIR) {
            p = p.above();
        }
        plan.set(p.getX(), p.getY() + 1, p.getZ(), grille);
        plan.spouts.get(lesson).add(p);
    }

    /** Rang des secondes colonnes de la salle des bassins. */
    static final int LOCK_POST = -71;

    /** Une coquille sur quatre blocs environ, toujours aux memes places. */
    private BlockState sluice(int x, int y, int z) {
        return sluice.setValue(ReefDungeonContent.SluiceBlock.SHELL, Math.floorMod((x * 73 ^ y * 151 ^ z * 37) * 31 >> 3, 4) == 0);
    }

    private void gate(String name, int x, int y, int z, BlockState state) {
        plan.set(x, y, z, state);
        final BlockPos p = new BlockPos(x, y, z);
        plan.gate(name).add(p);
        plan.dynamic.add(p);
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
        aqueducts();
        gardens();
        city();
        rampart();
        quarters();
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
        ReefFinish.loose(plan);
        ReefRelief.rock(plan, site.seed());
        plan.addShell(SURFACE - 2);
        clouds(); // apres la roche, qui sinon les porterait comme une salle
        ReefFinish.light(plan, lamp, java.util.Set.of(bricks, cracked, mossy, ceiling, paving, tiles, smooth, panel, chiseled));
        ReefFoes.place(plan, fence, site.seed());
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
                if (d >= ReefSite.GROUND && ReefRelief.beyond(site, x, z) > 0) {
                    continue;
                }
                final BlockPos w = site.toWorld(x, 0, z);
                final ReefTerrain.Column c = ReefTerrain.at(w.getX(), w.getZ());
                final int top = c == null ? SURFACE : c.ground();
                if (d >= ReefSite.GROUND && c != null && c.wet()) {
                    continue; // la muraille y a les pieds dans l'eau
                }
                plan.ground(x, z, top);
                for (int y = top + 1; y < ReefPlan.MIN_Y + ReefPlan.SIZE_Y; y++) {
                    air(x, y, z);
                }
                final boolean sandy = top < SURFACE + 6 && (lake + 16 * (noise(x, z, 5, 104) - 0.5) < R + 20 + noise(x, z, 14, 51) * 16 || noise(x, z, 26, 52) + 0.3 * (noise(x, z, 5, 105) - 0.5) > 0.68), way = lake < R + 6.5 || lake + 6 * (noise(x, z, 6, 102) - 0.5) < R + 9; // bord use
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
        for (int i = 0; i < 340; i++) {
            final int x = -95 + random.nextInt(238), z = -95 + random.nextInt(238);
            final double lake = hypot(x, z);
            if (fence.at(x, z) > -12 || lake < R + 20 || built(x, z) || site.value(x, z) < 0.09) {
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
    private boolean built(int x, int z) {
        return ReefRelief.gardens(x, z) < 6 || hypot(x - GARDEN, z + 36) < 17 || ReefRelief.city(x, z) < 3 || Math.abs(fence.at(x, z)) < 9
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
        // rotonde a trois etages de plus en plus petits, chacun entoure d'une colonnade (Luc, 29 decembre 2026 : « trop carre »)
        final int[] wall = {HALL, 15, 10}, outer = {25, 20, 14}, height = {14, 15, 15}, ring = {16, 12, 8};
        int y = FLOOR + 1;
        for (int i = 0; i < 3; i++) {
            final int s = wall[i], roof = y + height[i] - 1;
            final double shaft = outer[i] - 1.7;
            for (int x = -outer[i]; x <= outer[i]; x++) {
                for (int z = -outer[i]; z <= outer[i]; z++) {
                    final double r = hypot(x, z), turn = Math.toDegrees(Math.atan2(z, x)) + 360, step = 360.0 / ring[i];
                    if (r > outer[i] + 0.4) {
                        continue;
                    }
                    // ecart, en blocs, a l'axe de la colonne la plus proche
                    final double off = Math.abs((turn % step) - step / 2) * RAD * r, column = hypot(off, r - shaft);
                    final boolean solid = r > s - 1.6 && r <= s + 0.4;
                    final int across = Math.min(Math.abs(x), Math.abs(z));
                    for (int h = y; h <= roof; h++) {
                        if (h == roof) {
                            plan.set(x, h, z, r > outer[i] - 0.6 ? mossy : i < 2 && r > wall[i + 1] ? tiles : smooth);
                        } else if (h == roof - 1 && (r > outer[i] - 1.2 && r <= outer[i] - 0.4 || solid)) {
                            plan.set(x, h, z, chiseled);
                        } else if (solid) {
                            final boolean door = across < 4 && h - y < (i == 0 ? 9 : 7) - across && (i > 0 || x > 0 && Math.abs(z) < 4);
                            if (!door) {
                                plan.set(x, h, z, r > s - 0.6 && off < 0.8 ? pillar : h == y ? smooth : brick());
                            }
                        } else if (column < (i == 0 ? 1.3 : 0.8) || (h == y || h == roof - 2) && column < (i == 0 ? 1.9 : 1.3)) {
                            plan.set(x, h, z, h == y || h == roof - 2 ? smooth : pillar);
                        } else if (r < s && h == roof - 1 && Math.floorMod(x, 5) == 0) {
                            plan.set(x, h, z, smooth);
                        } else if (r < s && r > s - 2.7 && x < 0 && Math.abs(z) <= 4 && h - y >= 2 && h - y <= 7) {
                            // fresque : le meme mur dans chaque etage, une scene par etage (motifs graves, sans texte)
                            plan.set(x, h, z, fresco(i, z, h - y));
                        }
                    }
                }
            }
            for (int k = 0; k < 8; k++) {
                final double turn = (k * 45 + 22.5) * RAD;
                // bornes au bord de la terrasse, colonnes et lampes de l'interieur
                for (int h = 1; h < 5; h++) {
                    set(Math.cos(turn) * (outer[i] - 0.5), roof + h, Math.sin(turn) * (outer[i] - 0.5), h == 4 ? lamp : pillar);
                }
                for (int h = y; i < 2 && h < roof; h++) {
                    set(Math.cos(turn) * (s - 6), h, Math.sin(turn) * (s - 6), h == y + 5 ? lamp : pillar);
                }
            }
            trial(2 - i, y, roof, s);
            // corniche au ras de l'eau quand le lac s'arrete a cet etage : on s'y hisse en nageant
            for (int x = -outer[i] - 2; x <= outer[i] + 2; x++) {
                for (int z = -outer[i] - 2; z <= outer[i] + 2; z++) {
                    if (hypot(x, z) > outer[i] + 0.4 && hypot(x, z) <= outer[i] + 1.7) {
                        plan.set(x, roof - 1, z, mossy);
                    }
                }
            }
            y = roof + 1;
        }
        // clocher : huit colonnes et une coupole, sans cloche
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                final double r = hypot(x, z), turn = Math.toDegrees(Math.atan2(z, x)) + 360, off = hypot(Math.abs(turn % 45 - 22.5) * RAD * r, r - 6);
                for (int k = 0; k < 7; k++) {
                    if (off < 0.95) {
                        plan.set(x, y + k, z, k == 0 || k == 6 ? smooth : pillar);
                    }
                }
                if (r < 7.5 && r > 4.6) {
                    plan.set(x, y + 7, z, r > 6.5 ? mossy : chiseled);
                }
                for (int k = 0; k <= 6; k++) {
                    final double d = hypot(r, k * 1.05);
                    if (d < 6.4 && d >= 5) {
                        plan.set(x, y + 8 + k, z, k >= 5 ? bronze : off < 1.6 ? smooth : tiles);
                    }
                }
            }
        }
        for (int k = 9; k < 13; k++) {
            plan.set(0, y + k, 0, bronze); // l'attache de la cloche disparue
        }
        // la cloche, en trois morceaux : le haut, la robe, la levre ; vide tant que personne ne les a remontes
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                final int far = Math.max(Math.abs(x), Math.abs(z));
                if (far == 0) {
                    bell(0, x, y + 8, z);
                }
                if (far < 2) {
                    bell(0, x, y + 7, z);
                    if (far == 1) {
                        bell(1, x, y + 6, z);
                    }
                } else if (Math.abs(x) + Math.abs(z) < 4) {
                    bell(2, x, y + 5, z);
                }
            }
        }
        chest(-4, y, 0, Direction.EAST, "temple");
        for (int k = -1; k <= 1; k += 2) {
            plan.set(-3, y - 1, 3 * k, lamp);
        }
        // colonne d'eau qui monte du rez-de-chaussee au clocher : on y remonte d'un etage a l'autre
        for (int x = LIFT[0] - 2; x <= LIFT[0] + 2; x++) {
            for (int z = LIFT[1] - 2; z <= LIFT[1] + 2; z++) {
                if (Math.abs(x - LIFT[0]) == 2 || Math.abs(z - LIFT[1]) == 2) {
                    final boolean corner = Math.abs(x - LIFT[0]) == 2 && Math.abs(z - LIFT[1]) == 2;
                    plan.set(x, FLOOR + 1, z, corner ? lamp : smooth);
                    for (int h : new int[]{FLOOR + 14, FLOOR + 29, BELFRY - 1}) {
                        plan.set(x, h, z, corner ? lamp : chiseled); // margelle, eclairee aux coins
                    }
                    continue;
                }
                for (int h = FLOOR + 1; h < BELFRY; h++) {
                    plan.set(x, h, z, h == BELFRY - 1 || h == FLOOR + 1 ? water : fall);
                }
                air(x, BELFRY, z);
            }
        }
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

    /** Milieu (x, z) de la colonne d'eau du temple, et premiere case libre du clocher. */
    static final int[] LIFT = {5, 0};
    static final int BELFRY = FLOOR + 45;

    static boolean isLift(BlockPos p) {
        return Math.abs(p.getX() - LIFT[0]) < 2 && Math.abs(p.getZ() - LIFT[1]) < 2 && p.getY() > FLOOR && p.getY() < BELFRY;
    }

    private void bell(int part, int x, int y, int z) {
        final BlockPos p = new BlockPos(x, y, z);
        plan.bell.get(part).add(p);
        plan.dynamic.add(p);
    }

    private void templeValve(int trial, int x, int y, int z, Direction facing) {
        plan.set(x, y, z, lamp);
        plan.templeValves.get(trial).add(valve(x, y + 1, z, facing));
    }

    /**
     * Epreuve d'un etage du temple (Luc, 30 decembre 2026 : il etait inutile), dans l'ordre ou le lac les decouvre : 0 en haut, chutes a fermer dans
     * l'ordre montre ; 1 au milieu, vannes qui en entrainent d'autres ; 2 en bas, une vanne par etage avant que le temps s'ecoule. Derriere la
     * grille, un morceau de la cloche et un coffre ; dans les deux premieres, une vanne de la derniere epreuve.
     */
    private void trial(int which, int y, int roof, int s) {
        final int[][] spouts = {{-5, -5, 5, -5, 5, 5, -5, 5}, {-6, -8, 0, 10, 9, -6}};
        if (which < 2) {
            for (int k = 0; k < spouts[which].length; k += 2) {
                final int x = spouts[which][k], z = spouts[which][k + 1];
                plan.set(x, roof, z, grille);
                plan.set(x, y - 1, z, grille);
                for (int h = y; h < roof; h++) {
                    plan.put(x, h, z, ReefPlan.LAKE);
                }
                plan.templeSpouts.get(which).add(new BlockPos(x, roof - 1, z));
            }
        }
        if (which == 0) {
            for (int k = 0; k < 4; k++) {
                final int x = spouts[0][2 * k] > 0 ? 3 : -2, side = spouts[0][2 * k + 1] > 0 ? 1 : -1;
                templeValve(0, x, y, 4 * side, side > 0 ? Direction.NORTH : Direction.SOUTH);
            }
            for (int k = -1; k <= 1; k += 2) {
                plan.set(3, roof, 7 * k, lamp);
                plan.set(-3, roof, 7 * k, lamp);
            }
        } else if (which == 1) {
            templeValve(1, -4, y, -6, Direction.SOUTH);
            templeValve(1, 0, y, 7, Direction.NORTH);
            templeValve(1, 7, y, -5, Direction.WEST);
        }
        // reduit ferme par une grille : contre la fresque, ou contre le mur du sud au rez-de-chaussee
        final int back = which == 2 ? 18 : -s + 1, front = which == 2 ? 14 : which == 1 ? -8 : -4, half = 2, step = which == 2 ? 1 : -1;
        for (int d = front; d != back + step; d += step) {
            for (int a = -half - 1; a <= half + 1; a++) {
                for (int h = 0; h <= 5; h++) {
                    final int x = which == 2 ? a : d, z = which == 2 ? d : a;
                    final boolean side = Math.abs(a) > half;
                    if (h == 5 || side) {
                        plan.set(x, y + h, z, h == 5 ? d == front && !side ? bronze : chiseled : d == front ? pillar : bricks);
                    } else if (d == front) {
                        gate("temple" + which, x, y + h, z, grille);
                    } else if (which < 2 && h < 2 && Math.abs(d) >= s - 2) {
                        plan.set(x, y + h, z, smooth);
                    }
                }
            }
        }
        plan.set(which == 2 ? -3 : front, y + 5, which == 2 ? front : -3, lamp);
        plan.set(which == 2 ? 3 : front, y + 5, which == 2 ? front : 3, lamp);
        final int in = front + 2 * step;
        final BlockPos relic = which == 2 ? new BlockPos(0, y + 1, in) : new BlockPos(in, y + 1, 0);
        plan.set(relic.getX(), y, relic.getZ(), lamp);
        plan.set(relic.getX(), y + 1, relic.getZ(), bronze);
        plan.relics[which] = relic;
        plan.dynamic.add(relic);
        chest(which == 2 ? 2 : in, y, which == 2 ? in : 2, which == 2 ? Direction.NORTH : Direction.EAST, "temple");
        if (which == 2) {
            templeValve(2, 0, y, -17, Direction.SOUTH);
            for (int a = -1; a <= 1; a++) {
                plan.templeLamps.add(new BlockPos(a, y + 5, front));
                plan.dynamic.add(new BlockPos(a, y + 5, front));
            }
        } else {
            templeValve(2, in, y, -1, Direction.EAST);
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
                // le flot, de la jarre au lac, entre deux joues
                if (Math.abs(u) >= 4.5 && Math.abs(u) < 5.7 && v > 13 && v <= 23.8 && hypot(u, v - 13) >= 4) {
                    plan.set(x, t + 61, z, smooth);
                    plan.set(x, t + 62, z, chiseled);
                    plan.set(x, t + 63, z, mossy);
                }
                if (Math.abs(u) < 4.5 && v > 16 && v <= 23.8 && hypot(u, v - 13) > 3) {
                    plan.set(x, t + 61, z, smooth);
                    plan.set(x, t + 62, z, smooth);
                    plan.set(x, t + 63, z, water);
                    air(x, t + 64, z);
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

    /** Niveau de l'eau dans l'aqueduc : elle sort de la jarre, puis descend d'une marche tous les neuf degres. */
    private static int channel(double off) {
        return SURFACE + 63 - Math.max(0, (int) Math.floor((off - 15) / 9));
    }

    /**
     * Deux aqueducs partent de la jarre du colosse et suivent la rive, un de chaque cote ; chacun verse deux fois dans le lac
     * (demande de Luc, 29 decembre 2026 : avant, quatre arches isolees versaient une eau venue de nulle part).
     */
    private void aqueducts() {
        final double mid = R + 6, jar = -52 / SQRT2, end = PIERS[2] + 3;
        for (int x = -60; x <= 60; x++) {
            for (int z = -60; z <= 60; z++) {
                final double n = hypot(x, z) - mid;
                double turn = Math.toDegrees(Math.atan2(z, x)) - 225;
                turn = turn < -180 ? turn + 360 : turn;
                final double off = Math.abs(turn);
                if (Math.abs(n) > 3.6 || off > end) {
                    continue;
                }
                final double from = hypot(x - jar, z - jar);
                final int top = channel(off);
                double pier = 99;
                for (double q : PIERS) {
                    pier = Math.min(pier, Math.abs(off - q) * mid * RAD);
                }
                if (pier < 3.4) {
                    // empattement : la pile s'elargit au pied
                    for (int y = -3; y <= 7; y++) {
                        plan.set(x, SURFACE + y, z, y == 7 ? mossy : y == 6 ? chiseled : y == 0 ? smooth : brick());
                    }
                }
                if (Math.abs(n) > 2.5) {
                    continue;
                }
                final boolean edge = Math.abs(n) > 1.4;
                if (from < 5.5) {
                    // la jarre deborde dans les deux canaux
                    if (!edge && from >= 3.5) {
                        plan.set(x, SURFACE + 62, z, smooth);
                        plan.set(x, SURFACE + 63, z, water);
                        air(x, SURFACE + 64, z);
                        plan.springs.get(4).add(new BlockPos(x, SURFACE + 63, z));
                    }
                    continue;
                }
                // voute de cette travee : un quart de cercle depuis la jarre, puis des pleins cintres
                double under = 0, lower = -99;
                if (pier >= 2.4 && off < PIERS[0]) {
                    final double span = (PIERS[0] - 6) * mid * RAD - 2.4, k = Math.min(1, (off - 6) * mid * RAD / span);
                    under = (1 - Math.sqrt(1 - k * k)) * span;
                } else if (pier >= 2.4 && off < PIERS[2]) {
                    final int bay = off < PIERS[1] ? 0 : 1;
                    final double half = (PIERS[bay + 1] - PIERS[bay]) / 2 * mid * RAD - 2.4, k = Math.min(1, Math.abs(off - (PIERS[bay] + PIERS[bay + 1]) / 2) * mid * RAD / half);
                    under = (1 - Math.sqrt(1 - k * k)) * half;
                    lower = 26 - under;
                }
                final boolean shaft = pier < 2.4, wet = off < 68.5;
                for (int y = shaft ? -3 : (int) Math.round(top - SURFACE - 4 - under); y < top - SURFACE; y++) {
                    plan.set(x, SURFACE + y, z, y == top - SURFACE - 1 ? edge ? chiseled : smooth
                            : shaft ? y % 16 == 13 ? chiseled : edge && pier > 1.2 ? pillar : y > 8 && y % 16 == 5 && edge && pier < 0.6 ? lamp : brick() : y > top - SURFACE - 4 && edge ? smooth : brick());
                }
                if (lower > -50 && Math.abs(n) < 1.7) {
                    // second rang d'arches, plus etroit, a mi-hauteur
                    for (int y = (int) Math.round(lower); y <= 30; y++) {
                        plan.set(x, SURFACE + y, z, y == 30 ? mossy : y == 29 ? chiseled : brick());
                    }
                }
                plan.set(x, top, z, edge || !wet ? edge ? mossy : smooth : water);
                if (!edge && !wet && off < 70) {
                    plan.set(x, top + 1, z, mossy); // le bout du canal est ferme
                }
                if (!edge && wet) {
                    // l'eau disparait en meme temps que la chute qu'elle alimente
                    plan.springs.get(off < 12 ? 4 : off < 41.6 ? turn > 0 ? 2 : 3 : turn > 0 ? 0 : 1).add(new BlockPos(x, top, z));
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            spout(i, mid);
        }
    }

    /** Rigole qui quitte l'aqueduc et s'avance au-dessus du lac, puis sa chute. */
    private void spout(int i, double mid) {
        final double ang = (225 + SPOUTS[i]) * RAD, ax = -Math.sin(ang), az = Math.cos(ang), nx = -Math.cos(ang), nz = -Math.sin(ang);
        final int top = channel(Math.abs(SPOUTS[i]));
        for (double t = -3; t <= 3; t += 0.25) {
            for (double n = 1; n < 15; n += 0.25) {
                final int x = (int) Math.round(mid * -nx + ax * t + nx * n), z = (int) Math.round(mid * -nz + az * t + nz * n);
                final double d = hypot(x, z), side = Math.abs(x * ax + z * az);
                if (d > mid - 1.4 || side > 3.4) {
                    continue;
                }
                final BlockPos p = new BlockPos(x, top, z);
                if (d >= R - 3.6) {
                    final boolean wall = side > 2.4;
                    plan.set(x, top - 1, z, wall ? chiseled : smooth);
                    if (d > R - 1) {
                        plan.set(x, top - 2, z, smooth);
                    }
                    if (d > R + 1) {
                        plan.set(x, top - 3, z, brick());
                    }
                    if (wall && d < mid - 2.5) {
                        plan.set(x, top, z, mossy);
                    } else if (!wall) {
                        plan.set(x, top, z, water);
                        air(x, top + 1, z);
                        plan.springs.get(i).add(p);
                    }
                } else if (d > R - 6.4 && side <= 2.4 && !plan.falls.get(i).contains(p)) {
                    plan.falls.get(i).add(p);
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
    static final int GARDEN = 72;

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

    /** Jardins suspendus : sept terrasses symetriques, une cascade au milieu qui cache l'entree de l'ecluse, et le temple de la source ou l'on apprend a fermer une vanne. */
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
                // deux volees de marches, jusqu'au temple
                for (int side = -1; side <= 1; side += 2) {
                    for (int e = 13; e <= 16; e++) {
                        final int x = GARDEN + side * e;
                        for (int k = 0; k < 5; k++) {
                            final int z = z1 + 5 - k, h = y - 4 + k;
                            for (int air = 0; air < 4; air++) {
                                air(x, h + air, z);
                            }
                            for (int low = y - 5; low < h; low++) {
                                plan.set(x, low, z, bricks);
                            }
                            plan.set(x, h, z, stair(steps, Direction.NORTH));
                        }
                        air(x, y + 1, z1);
                        air(x, y + 2, z1);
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
        landing();
        // alcove secrete derriere la cascade de la 3e terrasse
        secret(0, GARDEN, SURFACE + 11, -54, Direction.SOUTH);
        source();
    }

    /** Bassin ou finit la cascade, au pied des jardins : le canal butait dans la terre (Luc, 29 decembre 2026). */
    private void landing() {
        for (int dx = -13; dx <= 13; dx++) {
            for (int z = -35; z <= -22; z++) {
                final int x = GARDEN + dx;
                final double r = hypot(dx, z + 36), old = noise(x, z, 4, 103);
                if (r > 8.4) {
                    // dallage qui se perd dans l'herbe
                    if (plan.ground(x, z) == SURFACE && old < 1.7 - r / 9.5) {
                        plan.set(x, SURFACE, z, random.nextInt(7) == 0 ? mossy : old < 0.25 ? tiles : paving);
                        air(x, SURFACE + 1, z);
                    }
                    continue;
                }
                bed(x, SURFACE, z, r < 7.3 ? water : smooth);
                plan.ground(x, z, SURFACE);
                if (r < 7.3) {
                    plan.set(x, SURFACE - 1, z, r < 2.5 ? medallion : tiles);
                } else if (old < 0.72) {
                    plan.set(x, SURFACE + 1, z, slab);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int[] p : new int[][]{{8, -34}, {5, -30}}) {
                plan.set(GARDEN + side * p[0], SURFACE + 1, p[1], base);
                plan.set(GARDEN + side * p[0], SURFACE + 2, p[1], lamp);
            }
        }
        taken.add(new int[]{GARDEN - 13, -36, GARDEN + 13, -22});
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
        for (int x = 70; x <= 74; x++) {
            for (int k = 1; k <= 5; k++) {
                if (k < 5 || x > 70 && x < 74) {
                    gate(SOURCE, x, y + k, -77, grille);
                }
            }
        }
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
        final BlockPos first = valve(79, y + 3, -85, Direction.WEST);
        plan.lessons[0] = new ReefPlan.Lesson(new BlockPos(63, y + 1, -92), new BlockPos(81, y + 8, -78), List.of(first), new BlockPos(GARDEN + 4, y + 1, -75));
        // quatre bouches au plafond, contre les murs : l'eau en tombe tant que la vanne est ouverte
        for (int[] q : new int[][]{{64, -88}, {64, -82}, {80, -88}, {80, -82}}) {
            spout(0, new BlockPos(q[0], y + 1, q[1]));
        }
        greatValve(0, GARDEN, y, -99, Direction.SOUTH);
        chest(66, y + 1, -97, Direction.EAST, "wing");
        lock();
    }

    /** Salle de l'ecluse et son conduit, sous les dernieres terrasses. */
    static boolean isLock(BlockPos p) {
        return p.getX() > 62 && p.getX() < 82 && p.getZ() < -60 && p.getZ() > -89 && p.getY() > SURFACE + 15 && p.getY() < SURFACE + 30;
    }

    /**
     * Ecluse (idee de Luc, 29 decembre 2026, a la place d'un puits vitre en facade) : on entre derriere la cascade de la quatrieme terrasse ; trois
     * bassins a l'est, chacun avec sa vanne ; en face de chacun, la mosaique de l'ouest montre la hauteur d'eau voulue. Ensuite l'eau monte dans
     * le conduit du fond, jusque dans le temple de la source.
     */
    private void lock() {
        final int f = SURFACE + 15;
        for (int x = 62; x <= 82; x++) {
            for (int z = -77; z <= -61; z++) {
                final int e = Math.abs(x - GARDEN), high = z >= -66 ? 3 : z >= -72 ? 7 : 12;
                final boolean side = e == 10, back = z == -77;
                plan.set(x, f - 1, z, smooth);
                plan.set(x, f, z, side || back ? smooth : e <= 1 ? paving : e == 2 ? trim(x, z) : Math.floorMod(x + z, 4) == 0 ? smooth : tiles);
                for (int k = 1; k <= high; k++) {
                    if (side || back) {
                        final int at = Math.floorMod(back ? e : z, 5);
                        plan.set(x, f + k, z, k == high ? chiseled : side && back || at == 0 && !(back && e == 0) ? pillar : back && at > 1 && at < 4 && k > 4 && k < 10 ? panel : brick());
                    } else {
                        air(x, f + k, z);
                    }
                }
                plan.set(x, f + high + 1, z, ceiling);
            }
        }
        // entree derriere la cascade
        opening(GARDEN - 1, GARDEN + 1, f + 1, f + 3, -60, -60);
        for (int side = -1; side <= 1; side += 2) {
            for (int z : new int[]{-67, LOCK_POST}) { // face aux montants de bronze, pas devant une vanne
                for (int k = 1; k <= 7; k++) {
                    plan.set(GARDEN + side * 4, f + k, z, pillar);
                }
            }
        }
        // bassins a l'est, mosaique a l'ouest
        final java.util.SplittableRandom pick = new java.util.SplittableRandom(site.seed() ^ 0x10C4L);
        do {
            for (int i = 0; i < 3; i++) {
                plan.basinGoal[i] = 1 + pick.nextInt(3);
            }
        } while (plan.basinGoal[0] == plan.basinGoal[1] && plan.basinGoal[1] == plan.basinGoal[2] || ReefWorks.basinTurns(plan.basinGoal) < 4);
        for (int z = -75; z <= -63; z++) {
            final int i = (-63 - z) / 4;
            final boolean post = (z + 63) % 4 == 0, middle = (z + 65) % 4 == 0;
            for (int k = 1; k <= 4; k++) {
                final boolean room = z < -66;
                if (k == 4 && !room) {
                    continue;
                }
                // bassin : fond, face de verre, montants de bronze
                final BlockState frame = k == 4 ? smooth : bronze;
                plan.set(78, f + k, z, post ? frame : k == 4 ? Blocks.AIR.defaultBlockState() : k == 2 && middle ? chiseled : glass);
                for (int x = 79; x <= 81; x++) {
                    if (post) {
                        plan.set(x, f + k, z, k == 4 ? smooth : brick());
                    } else if (k < 4) {
                        air(x, f + k, z);
                        plan.basins.get(i).add(new BlockPos(x, f + k, z));
                        plan.dynamic.add(new BlockPos(x, f + k, z));
                    }
                }
                // mosaique, dans l'epaisseur du mur
                final boolean full = !post && k <= plan.basinGoal[Math.min(i, 2)];
                plan.set(63, f + k, z, k == 4 ? chiseled : post ? bronze : full ? ReefContent.TURQUOISE_CORAL_BLOCK.get().defaultBlockState() : smooth);
                plan.dynamic.add(new BlockPos(63, f + k, z));
            }
            if (middle) {
                plan.basinValves.addFirst(valve(78, f + 2, z, Direction.WEST)); // le volant depasse d'un demi-bloc : a un bloc du sol, il s'y enfonçait
            }
        }
        // couloir du fond, puis le conduit
        for (int x = GARDEN - 3; x <= GARDEN + 3; x++) {
            for (int z = -88; z <= -78; z++) {
                final int e = Math.abs(x - GARDEN);
                final boolean shaft = z <= -84;
                for (int k = 0; k <= 15; k++) {
                    if (!shaft && k > 4) {
                        continue;
                    }
                    final boolean in = shaft ? e < 3 && z > -88 && k > 0 : e < 2 && k > 0 && k < 4;
                    if (in) {
                        air(x, f + k, z);
                    } else {
                        plan.set(x, f + k, z, k == 0 ? paving : k == 15 ? trim : shaft && k % 5 == 0 ? chiseled : e == 3 && z == -88 ? pillar : brick());
                    }
                }
            }
        }
        opening(GARDEN - 1, GARDEN + 1, f + 1, f + 3, -77, -77);
        for (int k = 1; k <= ReefWorks.LIFT; k++) {
            for (int x = GARDEN - 2; x <= GARDEN + 2; x++) {
                for (int z = -84; z >= -87; z--) {
                    plan.well.add(new BlockPos(x, f + k, z));
                    plan.dynamic.add(new BlockPos(x, f + k, z));
                }
            }
        }
        for (int k : new int[]{3, 8, 13}) {
            plan.set(GARDEN, f + k, -88, lamp);
        }
    }

    private BlockState trim(int x, int z) {
        return Math.floorMod(z, 4) == 0 ? medallion : smooth;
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
        plan.set(x, floor + 1, z, base);
        plan.set(x, floor + 2, z, pillar);
        plan.valves[wing] = valve(x, floor + 3, z, facing);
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

    /** Rues du village : deux rues courbes autour du lac et cinq ruelles qui y menent (rayon, ou angle en degres). */
    private static final double[][] STREETS = {{60, 98, 206}, {85, 98, 171}, {111, 107, 144}};
    private static final double[] ALLEYS = {200, 171, 139, 119, 103};
    /** Place du village et sa seconde coupole. */
    private static final int PX = -62, PZ = 54, PR = 11;

    /** Distance a l'axe de la rue la plus proche. */
    private static double street(double x, double z) {
        final double r = hypot(x, z), turn = (Math.toDegrees(Math.atan2(z, x)) + 360) % 360;
        double near = 99;
        for (double[] s : STREETS) {
            near = Math.min(near, (s[0] < 70 ? 0 : 0.9) + hypot(r - s[0], Math.max(0, Math.max(s[1] - turn, turn - s[2])) * RAD * r));
        }
        for (double al : ALLEYS) {
            final double off = (turn - al) * RAD * r;
            near = Math.min(near, 1.8 + hypot(off, Math.max(0, Math.max(R + 9 - r, r - (al > 107 && al < 150 ? 118 : 100))))); // ruelle, plus etroite
        }
        return Math.min(near, Math.max(0, hypot(x - PX, z - PZ) - PR + 2.4));
    }

    /**
     * Village en ruine, au-dessus du lac : rues pavees, place et son puits, une quarantaine de maisons, deux coupoles, trois tours
     * (agrandi le 29 decembre 2026 a la demande de Luc : avant, six maisons cote a cote).
     */
    private void city() {
        final double[][] ways = new double[ReefPlan.SIZE][ReefPlan.SIZE];
        for (int x = 0; x < ReefPlan.SIZE; x++) {
            for (int z = 0; z < ReefPlan.SIZE; z++) {
                ways[x][z] = street(x + ReefPlan.MIN, z + ReefPlan.MIN);
            }
        }
        // rues : paves uses, bordures, herbe dans les trous
        for (int x = ReefPlan.MIN; x <= 12; x++) {
            for (int z = -48; z <= 130; z++) {
                final double way = street(x, z);
                final int top = plan.ground(x, z);
                if (way > 3.4 || top <= 0 || fence.at(x, z) > -3 || hypot(x, z) < R + 9 || site.value(x, z) < 0.03) {
                    continue;
                }
                final double old = noise(x, z, 5, 92);
                if (old < (way > 2.5 ? 0.5 : 0.68)) {
                    plan.set(x, top, z, way > 2.5 ? smooth : old < 0.2 ? tiles : random.nextInt(9) == 0 ? mossy : paving);
                    air(x, top + 1, z);
                }
            }
        }
        dome(-75, -8, 12, 13, true);
        taken.add(new int[]{-88, -21, -62, 5});
        dome(-27, 75, 9, 10, false);
        taken.add(new int[]{-37, 65, -17, 85});
        for (int[] t : new int[][]{{-80, -36, 30}, {-43, 52, 20}, {-4, 98, 27}}) {
            watchtower(t[0], t[1], t[2]);
            taken.add(new int[]{t[0] - 4, t[1] - 4, t[0] + 4, t[1] + 4});
        }
        square();
        // maisons : d'abord celles qui donnent sur une rue, puis de petites dans les cours
        int built = 0;
        final java.util.SplittableRandom pick = new java.util.SplittableRandom(site.seed()); // l'autre generateur laissait des places jamais essayees
        for (int i = 0; i < 2_600_000 && built < 80; i++) {
            // les grandes d'abord, puis ce qui tient dans les trous
            final boolean yard = i > 1_800_000;
            final int least = yard ? 5 : i < 500_000 ? 9 : 7, more = 4;
            final int sx = least + pick.nextInt(more), sz = least + pick.nextInt(more);
            final int x0 = -101 + pick.nextInt(108), z0 = -46 + pick.nextInt(170), x1 = x0 + sx - 1, z1 = z0 + sz - 1;
            final double mx = (x0 + x1) / 2.0, mz = (z0 + z1) / 2.0, turn = (Math.toDegrees(Math.atan2(mz, mx)) + 360) % 360;
            if (x0 < ReefPlan.MIN + 1 || turn < 97 || turn > 207 || (mx + mz) < 0 && Math.abs(mx - mz) / SQRT2 < 33 + sx / 2.0) {
                continue;
            }
            boolean ok = true;
            for (int[] o : taken) {
                ok &= x0 - 1 > o[2] || x1 + 1 < o[0] || z0 - 1 > o[3] || z1 + 1 < o[1];
            }
            double near = 99, low = 999, high = -999;
            for (int x = x0 - 1; x <= x1 + 1 && ok; x++) {
                for (int z = z0 - 1; z <= z1 + 1 && ok; z++) {
                    final double r = hypot(x, z), way = ways[x - ReefPlan.MIN][z - ReefPlan.MIN];
                    final int top = plan.ground(x, z);
                    near = Math.min(near, way);
                    low = Math.min(low, top);
                    high = Math.max(high, top);
                    ok = way >= 3.4 && top > 0 && fence.at(x, z) < -6.5 && r > R + 12 && r < 126 && site.value(x, z) > 0.05;
                }
            }
            if (!ok || near > (yard ? 18 : 5.4) || high - low > 4) {
                continue;
            }
            taken.add(new int[]{x0, z0, x1, z1});
            house(x0, z0, sx, sz, (int) Math.round((low + high) / 2), yard);
            built++;
        }
        TheRift.LOGGER.debug("Village des recifs : {} maisons", built);
        // colonnes et lanternes le long des rues
        for (double[] s : STREETS) {
            final double r = s[0];
            for (double turn = s[1] + 2; turn < s[2] - 1; turn += 540 / (r * RAD * 60)) {
                for (int side = -1; side <= 1; side += 2) {
                    final int x = (int) Math.round(Math.cos(turn * RAD) * (r + side * 3.2)), z = (int) Math.round(Math.sin(turn * RAD) * (r + side * 3.2)), top = plan.ground(x, z);
                    boolean ok = x > ReefPlan.MIN && top > 0 && site.value(x, z) > 0.05 && hypot(x - PX, z - PZ) > PR + 3 && hypot(x, z) > R + 11;
                    for (int[] o : taken) {
                        ok &= x < o[0] - 1 || x > o[2] + 1 || z < o[1] - 1 || z > o[3] + 1;
                    }
                    for (double al : ALLEYS) {
                        ok &= Math.abs(turn - al) * RAD * r > 4.5;
                    }
                    if (ok) {
                        plan.set(x, top, z, smooth);
                        column(x, top + 1, z, r < 70 ? 6 : 4, noise(x, z, 3, 40) > 0.6);
                    }
                }
            }
        }
        // arbres et buissons dans les cours
        for (int i = 0; i < 160; i++) {
            final int x = -98 + random.nextInt(100), z = -40 + random.nextInt(164), top = plan.ground(x, z);
            final double r = hypot(x, z);
            boolean ok = top > 0 && r > R + 16 && r < 124 && fence.at(x, z) < -7 && street(x, z) > 5 && site.value(x, z) > 0.07 && Math.abs(x - z) / SQRT2 > 30 && plan.state(plan.code(x, top, z)).is(moss.getBlock());
            for (int[] o : taken) {
                ok &= x < o[0] - 3 || x > o[2] + 3 || z < o[1] - 3 || z > o[3] + 3;
            }
            if (ok) {
                tree(x, top + 1, z, 5 + random.nextInt(4), 3);
                taken.add(new int[]{x - 2, z - 2, x + 2, z + 2});
            }
        }
    }

    /** Portes de l'enceinte (points sur la muraille), et le bout du chemin qui en part. */
    private static final int[][] GATES = {{-96, 20, -84, 18}, {8, -96, 6, -56}, {146, -12, 62, -9}, {-34, 145, -25, 100}};

    /**
     * Muraille de la vieille cite (demande de Luc, 29 decembre 2026) : elle entoure le lac, les jardins, le colosse et le village, avec une tour
     * ronde tous les trente-cinq blocs, quatre portes et des breches. Elle s'arrete au bord du vide, sur une tour, et contre la colline du temple de la source.
     */
    private void rampart() {
        final double[] run = fence.run, px = fence.px, pz = fence.pz;
        final int steps = run.length - 1;
        final int bays = (int) Math.round(run[steps] / 35);
        final double length = run[steps] / bays;
        final int[] tops = new int[bays];
        for (int b = 0; b < bays; b++) {
            int most = 0, sum = 0, count = 0;
            for (int i = 0; i < steps; i += 2) {
                final int g = !fence.open[i] && (int) (run[i] / length) == b ? foot((int) Math.round(px[i]), (int) Math.round(pz[i])) : 0;
                if (g > 0) {
                    most = Math.max(most, g);
                    sum += g;
                    count++;
                }
            }
            tops[b] = count == 0 ? 0 : Math.max(sum / count + 12, most + 7);
        }
        // un bout de travee trop court pour etre mesure prend la hauteur de sa voisine
        final int[] known = tops.clone();
        for (int b = 0; b < bays; b++) {
            tops[b] = known[b] > 0 ? known[b] : Math.max(known[(b + 1) % bays], known[(b + bays - 1) % bays]);
        }
        // milieu de chaque porte, en longueur de mur
        final double[] doors = new double[GATES.length];
        for (int g = 0; g < GATES.length; g++) {
            double best = 1e9;
            for (int i = 0; i < steps; i++) {
                final double d = hypot(px[i] - GATES[g][0], pz[i] - GATES[g][1]);
                if (d < best) {
                    best = d;
                    doors[g] = run[i];
                }
            }
            // au milieu de sa travee, pas sous une tour
            doors[g] = (Math.floor(doors[g] / length) + 0.5) * length;
            final int i = fence.index(doors[g]);
            if (fence.open[i] || fence.open[fence.index(Math.max(0, doors[g] - 9))] || fence.open[fence.index(doors[g] + 9)]) {
                doors[g] = -99; // elle donnerait sur le vide
                continue;
            }
            road(px[i], pz[i], GATES[g][2], GATES[g][3]);
        }
        for (int x = ReefPlan.MIN; x < ReefPlan.MIN + ReefPlan.SIZE; x++) {
            for (int z = ReefPlan.MIN; z < ReefPlan.MIN + ReefPlan.SIZE; z++) {
                final double s = fence.at(x, z);
                final int ground = Math.abs(s) > 4 ? 0 : foot(x, z);
                if (ground == 0) {
                    continue;
                }
                final int step = fence.nearest(x, z);
                final double along = run[step];
                if (fence.open[step]) {
                    continue;
                }
                final int bay = Math.min(bays - 1, (int) (along / length));
                final double u = along - bay * length;
                double door = 99;
                for (double d : doors) {
                    door = Math.min(door, Math.abs(along - d));
                }
                final boolean house = door < 8.5;
                final int top = tops[bay] + (house ? 4 : 0);
                // usure : creneaux tombes, puis de vraies breches, jamais a une porte ni contre une tour
                final double old = noise(x, z, 13, 61), break_ = house ? 0 : Mth.clamp((old - 0.66) / 0.1, 0, 1) * Mth.clamp((Math.min(u, length - u) - 6) / 3, 0, 1);
                final int high = (int) Math.round(Mth.lerp(break_, top, ground + 1 + 3 * noise(x, z, 3, 62)));
                final double wide = Math.abs(s);
                if (wide > 2.6) {
                    // empattement, et l'eboulis au pied des breches
                    if (s > 0 && wide < 3.6 && door > 4.5) {
                        for (int y = ground - 2; y <= ground + 2; y++) {
                            plan.set(x, y, z, y == ground + 2 ? mossy : brick());
                        }
                    } else if (break_ > 0.3 && random.nextInt(3) == 0) {
                        plan.set(x, ground + 1, z, random.nextInt(3) == 0 ? cracked : mossy);
                    }
                    continue;
                }
                final boolean outer = s > 1.5, inner = s < -1.5;
                for (int y = ground - 4; y <= high; y++) {
                    final double arch = door < 4 ? 5 + Math.sqrt(16 - door * door) * 0.9 : 0;
                    if (y > ground && y - ground <= arch) {
                        air(x, y, z);
                        continue;
                    }
                    final boolean face = outer || inner, rib = Math.floorMod((int) along, 7) == 0;
                    plan.set(x, y, z, y == high && break_ > 0 ? mossy : y == top ? face ? smooth : paving : y == top - 2 && face ? chiseled
                            : arch > 0 && y - ground < arch + 1.6 ? smooth : face && house && door < 1 && y == ground + 12 ? medallion : face && rib ? pillar
                            : face && y == ground + 6 ? smooth : brick());
                }
                if (door < 4) {
                    plan.set(x, ground, z, paving);
                }
                if (break_ == 0 && (outer || inner) && old < 0.62) {
                    plan.set(x, top + 1, z, outer ? mossy : wall);
                    if (outer && Math.floorMod((int) along, 4) < 2) {
                        plan.set(x, top + 2, z, smooth);
                    }
                }
                if (outer && break_ > 0 && break_ < 1 && random.nextInt(5) == 0) {
                    plan.set(x, high + 1, z, coral()); // le corail a pris dans les cassures
                }
            }
        }
        for (int b = 0; b < bays; b++) {
            final int i = fence.index(b * length);
            boolean near = fence.open[i];
            for (int end : fence.ends) {
                near |= hypot(px[i] - px[end], pz[i] - pz[end]) < 15;
            }
            if (near) {
                continue;
            }
            final int before = tops[(b + bays - 1) % bays], after = tops[b];
            if (before > 0 || after > 0) {
                bastion(i, Math.max(before, after), Math.min(before == 0 ? after : before, after == 0 ? before : after), noise(b * 50, 7, 9, 63) > 0.62);
            }
        }
        for (int end : fence.ends) {
            final int walk = tops[Math.min(bays - 1, (int) (run[end] / length))];
            if (walk > 0) {
                bastion(end, walk, walk, false);
            }
        }
    }

    /** Dernier bloc plein sous la muraille, ou la hauteur du sol voisin au-dessus du vide ; 0 : pas de mur la (temple de la source). */
    private int foot(int x, int z) {
        if (x > 61 && x < 83 && z < -60) { // le mur touche ses flancs
            return 0;
        }
        final int here = floor(x, z);
        for (int k = 1; here == 0 && k < 12; k++) {
            // en porte-a-faux : le pied reste a la hauteur de la terre qui le tient
            final double r = hypot(x, z);
            final int near = floor((int) Math.round(x * (1 - k / r)), (int) Math.round(z * (1 - k / r)));
            if (near > 0) {
                return near;
            }
        }
        // bout du mur, plus loin que le bord : la terre la plus proche
        for (int r = 1; here == 0 && r < 16; r++) {
            for (int k = 0; k < 16; k++) {
                final int near = floor((int) Math.round(x + r * Math.cos(k * Math.PI / 8)), (int) Math.round(z + r * Math.sin(k * Math.PI / 8)));
                if (near > 0) {
                    return near;
                }
            }
        }
        return here;
    }

    private int floor(int x, int z) {
        final int known = x >= ReefPlan.MIN && z >= ReefPlan.MIN && x < ReefPlan.MIN + ReefPlan.SIZE && z < ReefPlan.MIN + ReefPlan.SIZE ? plan.ground(x, z) : 0;
        if (known > 0 || site.value(x, z) <= -0.02) { // comme ReefTerrain : une frange de terre depasse la valeur 0
            return known;
        }
        final BlockPos w = site.toWorld(x, 0, z);
        final ReefTerrain.Column c = ReefTerrain.at(w.getX(), w.getZ());
        return c == null ? 0 : c.ground();
    }

    /** Tout est libre et a peu pres plat autour de (x, z) : rend la hauteur du sol, ou 0. */
    private int site(int x, int z, int r, int slope) {
        if (Math.abs(x - 52) < 12 + r && Math.abs(z) < 12 + r || x + z < 0 && x + z > -119 - r * SQRT2 && Math.abs(x - z) / SQRT2 < 25 + r || ReefRelief.gardens(x, z) < r + 5) {
            return 0; // tour de l'escalier, colosse, jardins
        }
        for (int[] o : taken) {
            if (x + r >= o[0] - 1 && x - r <= o[2] + 1 && z + r >= o[1] - 1 && z - r <= o[3] + 1) {
                return 0;
            }
        }
        int low = 999, high = 0;
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                final int top = x + a > ReefPlan.MIN && z + b > ReefPlan.MIN && x + a < ReefPlan.MIN + ReefPlan.SIZE && z + b < ReefPlan.MIN + ReefPlan.SIZE ? plan.ground(x + a, z + b) : 0;
                if (top == 0 || site.value(x + a, z + b) < 0.035 || fence.at(x + a, z + b) > -10.5 || hypot(x + a, z + b) < R + 11) {
                    return 0;
                }
                for (int k = 2; k < 9; k += 2) {
                    if (plan.code(x + a, top + k, z + b) > ReefPlan.LAKE) {
                        return 0;
                    }
                }
                low = Math.min(low, top);
                high = Math.max(high, top);
            }
        }
        return high - low > slope ? 0 : (low + high + 1) / 2;
    }

    /** Sol plat et porte, a la hauteur {@code y}. */
    private void bed(int x, int y, int z, BlockState top) {
        for (int k = 1; k < 7; k++) {
            air(x, y + k, z);
        }
        plan.set(x, y, z, top);
        for (int k = y - 1; k > y - 6; k--) {
            plan.set(x, k, z, bricks);
        }
    }

    /**
     * Ce que la muraille entoure hors du village et des jardins (Luc, 29 decembre 2026 : « a fait vide ») : une promenade le long du mur, un theatre
     * tourne vers l'arene, des maisons isolees, de petits temples ronds, des bassins, des vergers et des bancs de corail.
     */
    private void quarters() {
        // promenade, comme les rues du village
        for (int x = ReefPlan.MIN + 1; x < ReefPlan.MIN + ReefPlan.SIZE - 1; x++) {
            for (int z = ReefPlan.MIN + 1; z < ReefPlan.MIN + ReefPlan.SIZE - 1; z++) {
                final double s = fence.at(x, z);
                final int top = plan.ground(x, z);
                if (s > -5.4 || s < -8.6 || top == 0 || hypot(x, z) < R + 9 || ReefRelief.gardens(x, z) < 2 || plan.code(x, top + 1, z) > ReefPlan.LAKE && !isPlant(x, top + 1, z)
                        || steep(site.toWorld(x, 0, z)) > 1) {
                    continue;
                }
                final double old = noise(x, z, 5, 92);
                final boolean rim = s > -5.9 || s < -8.1;
                if (old < (rim ? 0.45 : 0.62)) {
                    plan.set(x, top, z, rim ? smooth : old < 0.2 ? tiles : random.nextInt(9) == 0 ? mossy : paving);
                    air(x, top + 1, z);
                }
            }
        }
        final java.util.SplittableRandom pick = new java.util.SplittableRandom(site.seed() ^ 0x9A27L);
        // un theatre d'abord : il lui faut la plus grande place
        for (int i = 0; i < 4000; i++) {
            final int x = ReefPlan.MIN + pick.nextInt(ReefPlan.SIZE), z = ReefPlan.MIN + pick.nextInt(ReefPlan.SIZE), y = ReefRelief.city(x, z) < 12 ? 0 : site(x, z, 10, 5);
            if (y > 0) {
                theatre(x, y, z);
                taken.add(new int[]{x - 10, z - 10, x + 10, z + 10});
                break;
            }
        }
        int made = 0;
        for (int i = 0; i < 60000 && made < 64; i++) {
            final int kind = made % 6, r = new int[]{6, 5, 4, 6, 4, 4}[kind];
            final int x = ReefPlan.MIN + pick.nextInt(ReefPlan.SIZE), z = ReefPlan.MIN + pick.nextInt(ReefPlan.SIZE), y = street(x, z) < r + 4 ? 0 : site(x, z, r, kind == 5 ? 5 : 3);
            if (i % 2500 == 2499) {
                made++; // plus de place pour celui-la
            }
            if (y == 0) {
                continue;
            }
            switch (kind) {
                case 0 -> settle(x - 4 - pick.nextInt(2), z - 4 - pick.nextInt(2), 9 + pick.nextInt(3), 8 + pick.nextInt(4), y, false);
                case 1 -> rotunda(x, y, z, pick.nextInt(3) == 0);
                case 2 -> pool(x, y, z);
                case 3 -> orchard(x, y, z);
                case 4 -> settle(x - 3, z - 3, 6 + pick.nextInt(2), 6 + pick.nextInt(2), y, true);
                default -> {
                    giantCoral(x, plan.ground(x, z), z);
                    for (int k = 0; k < 14; k++) {
                        final int a = x - 4 + pick.nextInt(9), b = z - 4 + pick.nextInt(9), top = plan.ground(a, b);
                        if (free(a, top + 1, b)) {
                            plan.set(a, top, b, sand);
                            plan.set(a, top + 1, b, (k % 3 == 0 ? ReefContent.ROSE_CORAL : k % 3 == 1 ? ReefContent.AMBER_CORAL : ReefContent.SEA_ANEMONE).get().defaultBlockState());
                        }
                    }
                }
            }
            taken.add(new int[]{x - r, z - r, x + r, z + r});
            made++;
        }
        // colonnes et lanternes du cote ville de la promenade
        for (double at = 6; at < fence.run[fence.run.length - 1]; at += 13) {
            final int i = fence.index(at), last = fence.px.length - 1, i0 = Math.floorMod(i - 6, last), i1 = (i + 6) % last;
            final double nx = fence.pz[i0] - fence.pz[i1], nz = fence.px[i1] - fence.px[i0], n = hypot(nx, nz);
            final int x = (int) Math.round(fence.px[i] + nx / n * 10), z = (int) Math.round(fence.pz[i] + nz / n * 10);
            if (x <= ReefPlan.MIN || z <= ReefPlan.MIN || x >= ReefPlan.MIN + ReefPlan.SIZE || z >= ReefPlan.MIN + ReefPlan.SIZE) {
                continue;
            }
            final int top = plan.ground(x, z);
            boolean ok = top > 0 && hypot(x, z) > R + 11 && ReefRelief.gardens(x, z) > 3 && steep(site.toWorld(x, 0, z)) < 2;
            for (int k = 1; k < 7; k++) {
                ok &= free(x, top + k, z) || k == 1 && isPlant(x, top + k, z);
            }
            if (ok) {
                plan.set(x, top, z, smooth);
                column(x, top + 1, z, 4, pick.nextInt(3) == 0);
            }
        }
    }

    /** Maison isolee : le sol se met a son niveau tout autour, elle ne reste pas a moitie dans la pente. */
    private void settle(int x0, int z0, int sx, int sz, int y, boolean small) {
        for (int x = x0 - 3; x < x0 + sx + 3; x++) {
            for (int z = z0 - 3; z < z0 + sz + 3; z++) {
                final int out = Math.max(Math.max(x0 - x, x - x0 - sx + 1), Math.max(z0 - z, z - z0 - sz + 1)), g = plan.ground(x, z);
                final int far = Math.max(0, out - 1), wanted = Mth.clamp(g, y - far, y + far);
                if (g == 0 || g == wanted || plan.code(x, g + 1, z) > ReefPlan.LAKE && !isPlant(x, g + 1, z)) {
                    continue;
                }
                final BlockState top = plan.state(plan.code(x, g, z));
                for (int k = g; k > wanted; k--) {
                    air(x, k + 1, z);
                    air(x, k, z);
                }
                for (int k = g; k < wanted; k++) {
                    plan.set(x, k, z, dirt);
                    air(x, k + 1, z);
                }
                plan.set(x, wanted, z, top);
                plan.ground(x, z, wanted);
            }
        }
        house(x0, z0, sx, sz, y, small);
    }

    /** Theatre en demi-cercle : cinq gradins tournes vers l'arene, et la scene devant. */
    private void theatre(int cx, int y, int cz) {
        for (int a = -10; a <= 10; a++) {
            for (int b = -10; b <= 10; b++) {
                final double r = hypot(a, b), out = (a + b) / SQRT2, side = Math.abs(a - b) / SQRT2; // out : vers l'arene
                if (r > 10.4) {
                    continue;
                }
                final int x = cx + a, z = cz + b;
                final int row = out > 1 ? 0 : (int) Math.ceil(Math.max(0, r - 4.4) / 1.5);
                bed(x, y, z, r < 4.4 ? r < 1.6 ? medallion : tiles : paving);
                for (int k = 1; k <= Math.min(row, 4); k++) {
                    plan.set(x, y + k, z, k == Math.min(row, 4) ? side < 1 ? paving : noise(x, z, 5, 92) > 0.72 ? mossy : smooth : brick());
                }
                // mur du fond, ebreche
                if (row > 0 && r > 9.4) {
                    for (int k = 5; k <= 6 + 3 * noise(x, z, 6, 71); k++) {
                        plan.set(x, y + k, z, k == 5 ? chiseled : brick());
                    }
                }
            }
        }
        for (int s = -8; s <= 8; s += 4) {
            final int x = cx + (int) Math.round((8.2 - Math.abs(s) * 0.45 - s) / SQRT2), z = cz + (int) Math.round((8.2 - Math.abs(s) * 0.45 + s) / SQRT2);
            column(x, y + 1, z, 5, Math.abs(s) == 4);
        }
    }

    /** Petit temple rond : huit colonnes, un anneau de pierre, parfois sa coupole. */
    private void rotunda(int cx, int y, int cz, boolean fallen) {
        final int salt = random.nextInt(900);
        for (int a = -5; a <= 5; a++) {
            for (int b = -5; b <= 5; b++) {
                final double r = hypot(a, b);
                if (r > 5.3) {
                    continue;
                }
                final int x = cx + a, z = cz + b;
                bed(x, y, z, r > 4.4 ? smooth : r < 1.5 ? medallion : tiles);
                if (r <= 4.4) {
                    plan.set(x, y + 1, z, r > 3.5 ? smooth : tiles);
                }
                final boolean whole = !fallen || noise(x + salt, z, 6, 72) > 0.55;
                if (r > 3.2 && r <= 4.4 && whole) {
                    plan.set(x, y + 7, z, chiseled);
                }
                final int up = (int) Math.round(Math.sqrt(Math.max(0, 19.4 - r * r)));
                if (r <= 4.4 && !fallen) {
                    final int next = (int) Math.round(Math.sqrt(Math.max(0, 19.4 - (r + 1) * (r + 1))));
                    for (int k = Math.min(up, next + 1); k <= up; k++) {
                        plan.set(x, y + 7 + Math.max(1, k), z, noise(x, z, 3, 73) > 0.7 ? mossy : tiles);
                    }
                }
            }
        }
        for (int k = 0; k < 8; k++) {
            final int x = cx + (int) Math.round(3.9 * Math.cos(k * Math.PI / 4)), z = cz + (int) Math.round(3.9 * Math.sin(k * Math.PI / 4));
            for (int h = 2; h <= 6 && (h < 4 || plan.code(x, y + 7, z) > ReefPlan.LAKE); h++) {
                plan.set(x, y + h, z, pillar);
            }
        }
        plan.set(cx, y + 2, cz, base);
        plan.set(cx, y + 3, cz, lamp);
    }

    /** Bassin rond au ras du sol, une vasque au milieu. */
    private void pool(int cx, int y, int cz) {
        for (int a = -4; a <= 4; a++) {
            for (int b = -4; b <= 4; b++) {
                final double r = hypot(a, b);
                if (r > 4.4) {
                    continue;
                }
                bed(cx + a, y, cz + b, r > 3.3 ? smooth : tiles);
                if (r > 2.4 && r <= 3.4) {
                    plan.set(cx + a, y + 1, cz + b, noise(cx + a, cz + b, 3, 74) > 0.7 ? mossy : smooth);
                } else if (r <= 2.4) {
                    plan.set(cx + a, y + 1, cz + b, water);
                }
            }
        }
        plan.set(cx, y + 1, cz, pillar);
        plan.set(cx, y + 2, cz, capital);
        plan.set(cx, y + 3, cz, lamp);
    }

    /** Verger clos d'un muret : quatre arbres et des fleurs. */
    private void orchard(int cx, int y, int cz) {
        for (int a = -6; a <= 6; a++) {
            for (int b = -6; b <= 6; b++) {
                final int x = cx + a, z = cz + b, e = Math.max(Math.abs(a), Math.abs(b));
                bed(x, y, z, e == 6 ? smooth : a == 0 || b == 0 ? paving : moss);
                if (e == 6 && a != 0 && b != 0 && (Math.abs(a) == 6 && Math.abs(b) == 6 || noise(x, z, 4, 75) < 0.7)) {
                    plan.set(x, y + 1, z, Math.abs(a) == 6 && Math.abs(b) == 6 ? base : wall);
                } else if (e < 6 && a != 0 && b != 0) {
                    plant(x, y + 1, z, 0.35);
                }
            }
        }
        for (int[] t : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            if (random.nextInt(5) > 0) {
                tree(cx + t[0], y + 1, cz + t[1], 4 + random.nextInt(2), 2);
            }
        }
    }

    /** Chemin use, d'une porte vers la cite. */
    private void road(double x0, double z0, double x1, double z1) {
        final double dx = x1 - x0, dz = z1 - z0, length = hypot(dx, dz);
        for (double t = -7; t <= length; t += 0.5) {
            final double bend = 4 * Math.sin(Math.max(0, t) / length * Math.PI * 2) * Math.min(1, length / 60);
            for (double n = -2.5; n <= 2.5; n += 0.5) {
                final int x = (int) Math.round(x0 + (dx * t - dz * (n + bend)) / length), z = (int) Math.round(z0 + (dz * t + dx * (n + bend)) / length);
                final int top = x > ReefPlan.MIN && z > ReefPlan.MIN && x < ReefPlan.MIN + ReefPlan.SIZE && z < ReefPlan.MIN + ReefPlan.SIZE ? plan.ground(x, z) : 0;
                if (top > 0 && noise(x, z, 5, 92) < 0.6 && !free(x, top, z) && free(x, top + 1, z)) {
                    plan.set(x, top, z, Math.abs(n) > 2 ? smooth : paving);
                    air(x, top + 1, z);
                }
            }
        }
    }

    /** Tour ronde de l'enceinte : escalier en vis, porte cote cite, passage sur le chemin de ronde, feu au sommet. */
    private void bastion(int step, int walk, int other, boolean fallen) {
        final int cx = (int) Math.round(fence.px[step]), cz = (int) Math.round(fence.pz[step]), ground = foot(cx, cz);
        if (ground == 0) {
            return;
        }
        final int top = fallen ? walk - 1 : walk + 7;
        // vers la cite : a angle droit du mur
        final int last = fence.px.length - 1, i0 = Math.floorMod(step - 6, last), i1 = (step + 6) % last;
        final double inX = fence.pz[i0] - fence.pz[i1], inZ = fence.px[i1] - fence.px[i0], far = hypot(inX, inZ);
        for (int a = -6; a <= 6; a++) {
            for (int b = -6; b <= 6; b++) {
                final double r = hypot(a, b);
                final int x = cx + a, z = cz + b, g = r > 6.3 ? 0 : foot(x, z);
                if (g == 0) {
                    continue;
                }
                final double turn = Math.atan2(b, a), front = (a * inX + b * inZ) / far, side = Math.abs(a * inZ - b * inX) / far;
                if (r > 5.3) {
                    for (int y = g - 2; y <= g + 2; y++) {
                        if (!(front > 0 && side < 1.6)) {
                            plan.set(x, y, z, y == g + 2 ? mossy : brick());
                        }
                    }
                    continue;
                }
                final boolean shell = r > 3.9;
                final int ragged = fallen ? top - (int) (6 * noise(x, z, 4, 64)) : top;
                // au-dessus du vide, un cul-de-lampe
                final int deep = floor(x, z) == 0 ? (int) Math.round((5.6 - r) * 2.2) : 0;
                for (int y = Math.min(g, ground) - 4 - deep; y <= Math.max(top, walk) + 3; y++) {
                    if (y <= ground) {
                        plan.set(x, y, z, y == ground && !shell ? paving : bricks);
                    } else if (!shell) {
                        air(x, y, z);
                    } else if (y > ragged) {
                        air(x, y, z);
                    } else {
                        final boolean door = front > 0 && side < 1.6 && y < ground + 4;
                        final boolean gap = side > 3 && Math.abs(front) < 1.6 && (y > walk && y < walk + 4 || y > other && y < other + 4);
                        // jamais a portee du sol dehors : on entrait par la meurtriere
                        final boolean slit = !gap && y > g + 5 && Math.floorMod(Math.round(turn / (Math.PI / 4)), 2) == 0 && Math.abs(turn - Math.round(turn / (Math.PI / 4)) * Math.PI / 4) * r < 0.5 && (y - ground) % 9 > 4 && (y - ground) % 9 < 8;
                        if (door || gap || slit) {
                            air(x, y, z);
                        } else {
                            plan.set(x, y, z, y == ragged && fallen ? mossy : y == walk || y == top - 1 ? chiseled : (y - ground) % 9 == 0 ? smooth : brick());
                        }
                    }
                }
                if (!fallen && shell) {
                    if (Math.floorMod(Math.round(turn * 5 / 1.5), 2) == 0) {
                        plan.set(x, top + 1, z, smooth);
                    }
                }
                if (!shell && !fallen) {
                    // planchers, avec la tremie de l'escalier
                    final boolean shaft = r > 1.7;
                    if (!shaft) {
                        plan.set(x, walk, z, plank);
                    }
                    if (!shaft || turn < 0 || turn > 2.2) {
                        plan.set(x, top, z, tiles);
                    }
                }
            }
        }
        // vis : une marche tous les vingt-quatre degres autour du noyau
        final int end = fallen ? Math.min(top - 6, ground + 9) : top;
        final double first = Math.PI / 2 - (end - ground) * RAD * 24;
        for (int k = 1; k <= end - ground; k++) {
            for (double t = 0; t < 24; t += 4) {
                for (double r = 1.8; r < 3.9; r += 0.4) {
                    final double an = first + (k * 24 + t - 12) * RAD;
                    set(cx + Math.cos(an) * r, ground + k, cz + Math.sin(an) * r, smooth);
                }
            }
        }
        for (int y = ground + 1; y <= (fallen ? end : top); y++) {
            plan.set(cx, y, cz, y % 7 == 0 ? lamp : pillar);
        }
        if (!fallen) {
            plan.set(cx, top + 1, cz, bronze);
            plan.set(cx, top + 2, cz, lamp);
        }
    }

    /** Place : dallage en etoile, puits couvert, etals et portique brise. */
    private void square() {
        final int y = SURFACE;
        for (int a = -PR; a <= PR; a++) {
            for (int b = -PR; b <= PR; b++) {
                final double r = hypot(a, b);
                if (r > PR + 0.4) {
                    continue;
                }
                final int x = PX + a, z = PZ + b;
                for (int k = 1; k < 12; k++) {
                    air(x, y + k, z);
                }
                plan.set(x, y, z, r > PR - 1 ? smooth : r < 4.5 || a == 0 || b == 0 || Math.abs(a) == Math.abs(b) ? tiles : noise(x, z, 5, 92) > 0.7 ? moss : paving);
                plan.set(x, y - 1, z, smooth);
                plan.set(x, y - 2, z, bricks);
                if (r < 2.5) {
                    plan.set(x, y, z, smooth);
                    plan.set(x, y + 1, z, r > 1.5 ? mossy : water);
                }
            }
        }
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                if (Math.abs(a) == 2 && Math.abs(b) == 2) {
                    for (int k = 1; k < 5; k++) {
                        plan.set(PX + a, y + k, PZ + b, pillar);
                    }
                }
                plan.set(PX + a, y + 5, PZ + b, Math.max(Math.abs(a), Math.abs(b)) == 2 ? chiseled : tiles);
                if (Math.abs(a) < 2 && Math.abs(b) < 2) {
                    plan.set(PX + a, y + 6, PZ + b, a == 0 && b == 0 ? lamp : tiles);
                }
            }
        }
        // etals : quatre poteaux, un auvent raye
        for (int[] q : new int[][]{{-7, -4}, {4, -8}, {-3, 6}, {6, 3}}) {
            final BlockState cloth = coral();
            for (int a = 0; a < 4; a++) {
                for (int b = 0; b < 3; b++) {
                    final int x = PX + q[0] + a, z = PZ + q[1] + b;
                    if ((a == 0 || a == 3) && b != 1) {
                        plan.set(x, y + 1, z, wall);
                        plan.set(x, y + 2, z, wall);
                    } else if (b == 0) {
                        plan.set(x, y + 1, z, plank);
                    }
                    plan.set(x, y + 3, z, a % 2 == 0 ? cloth : plank);
                }
            }
        }
    }

    private void watchtower(int cx, int cz, int h) {
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                final int e = Math.max(Math.abs(a), Math.abs(b));
                for (int k = -4; k <= h; k++) {
                    if (e == 3 && !(k > 0 && k < 4 && Math.abs(b) < 2 && a == 3)) {
                        final boolean window = k > 8 && k % 10 > 4 && k % 10 < 8 && Math.min(Math.abs(a), Math.abs(b)) == 0;
                        if (window || k == h && (a + b) % 2 != 0) {
                            air(cx + a, SURFACE + k, cz + b);
                        } else {
                            plan.set(cx + a, SURFACE + k, cz + b, k == h ? mossy : k == h - 1 || k % 10 == 0 ? chiseled : Math.abs(a) == 3 && Math.abs(b) == 3 ? pillar : brick());
                        }
                    } else if (k > 0) {
                        air(cx + a, SURFACE + k, cz + b);
                    } else {
                        plan.set(cx + a, SURFACE + k, cz + b, paving);
                    }
                }
                if (e < 3) {
                    plan.set(cx + a, SURFACE + h - 1, cz + b, tiles);
                }
            }
        }
        plan.set(cx, SURFACE + h, cz, lamp);
    }

    /**
     * Une maison : un a trois niveaux, porte et enseigne sur la rue, toit en terrasse, a deux pentes ou en coupole, plus ou moins ecroule.
     * {@code ground} est la hauteur du terrain sous elle.
     */
    private void house(int x0, int z0, int sx, int sz, int ground, boolean small) {
        final int y = ground + 1, storeys = small ? 1 : random.nextInt(5) == 0 ? 1 : 2 + random.nextInt(2), h = storeys * 5, form = random.nextInt(small ? 2 : 4), salt = random.nextInt(900);
        final double worn = Math.pow(random.nextDouble(), 1.7);
        final BlockState steps = DungeonContent.FAMILIES.get(DungeonContent.Theme.REEF).smoothStairs().get().defaultBlockState();
        // cote de la porte : celui qui touche la rue
        final double[] near = {street(x0 + sx / 2.0, z0 - 1), street(x0 + sx, z0 + sz / 2.0), street(x0 + sx / 2.0, z0 + sz), street(x0 - 1, z0 + sz / 2.0)};
        int front = 0;
        for (int i = 1; i < 4; i++) {
            front = near[i] < near[front] ? i : front;
        }
        final boolean along = sx >= sz; // faitage dans la longueur
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                final int wx = x0 + x, wz = z0 + z, ex = Math.min(x, sx - 1 - x), ez = Math.min(z, sz - 1 - z);
                final boolean edge = ex == 0 || ez == 0, corner = ex == 0 && ez == 0;
                final double old = noise(wx, wz, 5, 92), ruin = noise(wx + salt, wz, 5, 20);
                plan.set(wx, y - 1, wz, edge || old < 0.55 ? paving : old < 0.72 ? mossy : moss);
                plan.set(wx, y - 2, wz, smooth);
                plan.set(wx, y - 3, wz, bricks);
                if (edge) {
                    for (int k = y - 4; k >= Math.max(SURFACE - 3, y - 6); k--) {
                        plan.set(wx, k, wz, bricks);
                    }
                }
                for (int k = 0; k < h + 9; k++) {
                    air(wx, y + k, wz);
                }
                final int tall = corner ? Math.max(4, (int) (h * (1.1 - 0.5 * worn))) : (int) Math.round(h * Math.min(1, 1.75 - 0.7 * worn - 0.95 * ruin));
                final boolean whole = tall >= h;
                if (edge) {
                    final int at = ex == 0 ? z : x, length = ex == 0 ? sz : sx, side = z == 0 ? 0 : x == sx - 1 ? 1 : z == sz - 1 ? 2 : 3;
                    final boolean door = side == front && Math.abs(2 * at - length + 1) <= 1;
                    for (int k = 0; k < Math.clamp(tall, 2, h); k++) {
                        final int up = k % 5;
                        final boolean window = !corner && (up == 1 || up == 2) && at % 3 == 1 && !(k < 5 && side == front && Math.abs(2 * at - length + 1) <= 3);
                        if (door && k < 3) {
                            continue;
                        }
                        plan.set(wx, y + k, wz, corner ? pillar : window ? k % 2 == 1 && random.nextInt(3) == 0 ? wall : Blocks.AIR.defaultBlockState()
                                : up == 4 ? chiseled : door && k == 3 ? medallion : up == 0 && k > 0 ? smooth : brick());
                    }
                    if (whole && form < 2 && (at % 2 == 0 || corner)) {
                        plan.set(wx, y + h, wz, corner ? base : wall); // garde-corps du toit-terrasse
                    }
                } else {
                    // planchers, avec la tremie de l'escalier contre le mur
                    for (int f = 1; f < storeys; f++) {
                        if (ruin < 0.62 - 0.12 * worn && !(z == 1 && x >= 1 && x <= 5)) {
                            plan.set(wx, y + f * 5 - 1, wz, plank);
                        }
                    }
                    if (form < 2 && ruin < 0.66 - 0.2 * worn) {
                        plan.set(wx, y + h - 1, wz, tiles);
                    } else if (ruin > 0.7 && ex > 1 && ez > 1) {
                        // ce qui est tombe fait un tas, et l'herbe a pris dessus
                        if (random.nextInt(3) > 0) {
                            plan.set(wx, y, wz, random.nextInt(4) == 0 ? cracked : mossy);
                        }
                        plant(wx, plan.code(wx, y, wz) > ReefPlan.LAKE ? y + 1 : y, wz, 0.4);
                    }
                }
                if (form == 2 && whole) {
                    // deux pentes
                    final int rise = along ? ez : ex, half = ((along ? sz : sx) - 1) / 2;
                    final boolean first = along ? z <= half : x <= half;
                    for (int k = edge ? 0 : rise; k <= rise; k++) {
                        plan.set(wx, y + h + k, wz, k < rise ? brick() : rise == half && ((along ? sz : sx) % 2 == 1) ? tiles
                                : stair(steps, along ? first ? Direction.SOUTH : Direction.NORTH : first ? Direction.EAST : Direction.WEST));
                    }
                } else if (form == 3 && whole) {
                    // petite coupole posee sur un toit plat
                    final double r = hypot(x - (sx - 1) / 2.0, z - (sz - 1) / 2.0), big = Math.min(sx, sz) / 2.0 - 0.6;
                    if (!edge || corner) {
                        plan.set(wx, y + h - 1, wz, corner ? pillar : tiles);
                    }
                    if (r <= big) {
                        final int roof = (int) Math.round(Math.sqrt(big * big - r * r)), next = (int) Math.round(Math.sqrt(Math.max(0, big * big - (r + 1) * (r + 1))));
                        for (int k = Math.min(roof, next); k <= roof; k++) {
                            plan.set(wx, y + h + k, wz, random.nextInt(4) == 0 ? mossy : tiles);
                        }
                    }
                }
            }
        }
        // escaliers interieurs
        for (int f = 0; f + 1 < storeys && sx > 7; f++) {
            for (int k = 0; k < 5; k++) {
                final int x = x0 + (f % 2 == 0 ? 1 + k : 5 - k), up = y + f * 5 + k;
                plan.set(x, up, z0 + 1, stair(steps, f % 2 == 0 ? Direction.EAST : Direction.WEST));
                for (int low = y + f * 5; low < up; low++) {
                    plan.set(x, low, z0 + 1, bricks);
                }
            }
        }
        // meubles : table, coffre a grains, lampe au mur
        final int mx = x0 + sx / 2, mz = z0 + sz - 3;
        plan.set(mx, y, mz, wall);
        plan.set(mx, y + 1, mz, slab);
        plan.set(x0 + sx - 2, y, z0 + sz - 2, log);
        plan.set(x0 + sx - 2, y + 1, z0 + sz - 2, lamp);
        if (!small && random.nextInt(8) == 0) {
            chest(x0 + 1, y, z0 + sz - 2, Direction.NORTH, "room");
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
                final int next = (int) Math.round(Math.sqrt(Math.max(0, r * r - (d + 1) * (d + 1))));
                for (int k = Math.min(next, Math.max(0, roof - 1)); k <= roof; k++) {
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
                            gate("wing" + number, x(a), floor + h, z(b), sluice(x(a), floor + h, z(b)));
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
            put(a, 1, b, pillar);
            final BlockPos p = pos(a, 2, b);
            into.add(valve(p.getX(), p.getY(), p.getZ(), facing));
        }

        void crabs(int a, int h, int b) {
            for (int i = 0; i < 2; i++) {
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

    /** Premier etage : deux aqueducs superposes, trois courants a couper, une salle ou l'on ferme cinq chutes dans l'ordre pendant que l'eau monte. */
    private void canals(Wing w) {
        w.shape(0);
        aqueduct(w, 5, 20, true);
        aqueduct(w, 26, 12, false);
        // trois chutes coupent la salle devant la porte du fond ; chacune sort d'une bouche ou l'on pousse une statue (voir ReefStones)
        for (int i = 0; i < 3; i++) {
            w.curtain(plan.curtains.get(i), 0, 25, 7, 29 + i * 2);
            for (int a = 0; a <= 25; a++) {
                w.put(a, 8, 29 + i * 2, chiseled);
            }
        }
        w.fill(26, 26, 1, 8, 27, 35, bricks);
        w.fill(27, 35, 1, 8, 27, 27, bricks);
        stones(w);
        w.bars("canals", 7, 9, 1, 4, 36, 36);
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
        // epreuve : cinq colonnes, une vanne et une chute par colonne ; les chutes montrent dans quel ordre les fermer
        final List<BlockPos> marks = new ArrayList<>();
        for (int[] p : new int[][]{{40, 13}, {41, 8}, {46, 10}, {51, 8}, {52, 13}}) {
            w.fill(p[0], p[0], 1, 2, p[1], p[1], pillar);
            final BlockPos v = w.pos(p[0], 3, p[1]);
            marks.add(valve(v.getX(), v.getY(), v.getZ(), w.towardB));
            spout(1, w.pos(p[0], 1, p[1] - 1));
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

    /** Damier des statues : cases de deux blocs, de la bouche (au fond) vers l'entree. */
    private void stones(Wing w) {
        final List<BlockPos> cells = plan.stones.cells;
        for (int y = 0; y < ReefStones.DEEP; y++) {
            for (int x = 0; x < ReefStones.WIDE; x++) {
                final int a = 2 + 2 * x, b = 25 - 2 * y;
                final char c = ReefStones.at(x + y * ReefStones.WIDE);
                final BlockPos p = w.pos(a, 1, b), q = w.pos(a + 1, 1, b + 1);
                cells.add(new BlockPos(Math.min(p.getX(), q.getX()), p.getY(), Math.min(p.getZ(), q.getZ())));
                if (c == '~') {
                    w.pond(a, a + 1, b, b + 1);
                    continue;
                }
                w.fill(a, a + 1, 0, 0, b, b + 1, c == 'x' ? grille : c == '#' ? smooth : (x + y) % 2 == 0 ? tiles : paving);
                if (c == '#') {
                    // au fond, un mur bas entre les bouches ; ailleurs, des colonnes
                    w.fill(a, a + 1, 1, y == 0 ? 2 : 3, b, b + 1, y == 0 ? bricks : pillar);
                    w.fill(a, a + 1, y == 0 ? 3 : 4, y == 0 ? 3 : 4, b, b + 1, y == 0 ? smooth : chiseled);
                } else {
                    for (int k = 0; k < 8; k++) {
                        plan.dynamic.add(w.pos(a + (k & 1), 1 + (k >> 2), b + (k >> 1 & 1)));
                    }
                    if (c == 'O') {
                        w.fill(a, a + 1, 1, 2, b, b + 1, ReefStones.stone(false)); // ReefStones.place choisit celui qui porte le dessin
                    }
                }
                if (c == 'x') {
                    // conduit de la bouche a sa chute : la premiere bouche nourrit la chute la plus proche
                    final int fall = 29 + 2 * ((x - 2) / 3);
                    w.fill(a, a + 1, 0, 0, b + 2, b + 2, grille);
                    w.fill(a, a + 1, 1, 9, b + 2, b + 2, trim);
                    w.fill(a, a + 1, 9, 9, b + 3, fall, trim.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
                }
            }
        }
        w.put(25, 1, 11, chiseled);
        w.put(25, 2, 11, ReefDungeonContent.BELL.get().defaultBlockState());
        plan.stones.bell = w.pos(25, 2, 11);
        plan.dynamic.add(plan.stones.bell);
    }

    private BlockPos gear(Wing w, int a, int h, int b, Direction facing, int size) {
        final BlockPos p = w.pos(a, h, b);
        plan.set(p.getX(), p.getY(), p.getZ(), ReefDungeonContent.GEAR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing)
                .setValue(ReefDungeonContent.GearBlock.SIZE, size));
        plan.dynamic.add(p);
        return p;
    }

    private BlockPos tap(Wing w, int a, int h, int b) {
        w.fill(a, a, 1, h - 1, b, b, pillar);
        final BlockPos p = w.pos(a, h, b);
        return valve(p.getX(), p.getY(), p.getZ(), w.towardB.getOpposite());
    }

    /**
     * Deuxieme etage, refait le 31 decembre 2026 (Luc : « toute la zone est a refaire » ; principe « machine et trois epreuves ») : la grande roue
     * tourne, il manque trois roues dentees entre elle et la porte. Contrepoids, ponts tournants et bassins en donnent une chacun ({@link ReefMill}).
     */
    private void wheels(Wing w) {
        w.shape(0);
        final BlockState air = Blocks.AIR.defaultBlockState(), shaft = trim.setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        // deux petites salles rehaussees ; leurs portes sont recreusees
        w.room(0, 16, 38, 54, 0, 18, true);
        w.room(38, 54, 38, 54, 0, 12, true);
        w.fill(7, 9, 1, 4, 36, 37, air);
        w.fill(17, 18, 1, 4, 45, 47, bricks);
        w.fill(36, 37, 1, 4, 45, 47, air);
        w.fill(45, 47, 1, 4, 36, 37, bricks);
        for (int a = 45; a <= 47; a++) {
            for (int h = 1; h <= 4; h++) {
                plan.mill.oldGate.add(w.pos(a, h, 36));
                plan.mill.oldGate.add(w.pos(a, h, 37));
            }
        }
        w.fill(26, 28, 1, 4, 36, 37, air);
        w.fill(36, 37, 1, 4, 26, 28, air);
        w.bars("wheels", 36, 36, 1, 4, 26, 28);
        machine(w, shaft);
        weights(w);
        bridges(w);
        tubs(w);
        w.crabs(24, 1, 30);
        w.crabs(46, 1, 27);
        w.jar(52, 1, 33);
        final BlockPos c = w.pos(52, 1, 21);
        chest(c.getX(), c.getY(), c.getZ(), w.towardB, "room");
        // epreuve : la boule tombe d'une galerie au-dessus de la porte, la ou se tient le joueur ; le mur fissure est de cote, il faut l'y amener
        for (int a = 49; a <= 53; a++) {
            for (int h = 1; h <= 5; h++) {
                gate("lesson2", w.x(a), w.floor + h, w.z(4), cracked);
            }
        }
        for (int a = 39; a <= 53; a++) {
            for (int h = 5; h <= 7; h++) {
                w.clear(a, h, 17);
                w.put(a, h, 18, bronze);
            }
        }
        plan.lessons[2] = lesson(w, 0, List.of(w.pos(46, 6, 16)));
        w.alcove(2, 0, true);
    }

    /** Grande salle : la roue de 24 blocs, son arbre, le mur d'engrenages, la galerie qui le longe et le ratelier des roues gagnees. */
    private void machine(Wing w, BlockState shaft) {
        w.pond(0, 35, 12, 20);
        final BlockPos hub = w.pos(17, 13, 14);
        plan.set(hub.getX(), hub.getY(), hub.getZ(), ReefDungeonContent.WHEEL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, w.towardB)
                .setValue(ReefDungeonContent.WheelBlock.TURNING, true).setValue(ReefDungeonContent.WheelBlock.SIZE, 11));
        for (int side = -1; side <= 1; side += 2) {
            for (int h = 1; h <= 13; h++) {
                w.put(17, h, 14 + side * 4, h == 13 ? bronze : h % 6 == 4 ? lamp : pillar);
            }
        }
        // rigole sous le plafond : l'eau tombe sur les pales, tout le temps
        for (int a = 27; a <= 36; a++) {
            for (int b = 12; b <= 16; b++) {
                w.put(a, 23, b, chiseled);
                w.put(a, 24, b, b == 12 || b == 16 || a == 27 ? mossy : water);
            }
        }
        for (int b = 13; b <= 15; b++) {
            w.put(37, 24, b, smooth);
            for (int h = 1; h <= 23; h++) {
                w.put(28, h, b, fall);
            }
        }
        // arbre : du moyeu vers le mur des engrenages
        for (int b = 9; b <= 13; b++) {
            if (b != 10) {
                w.put(17, 13, b, shaft);
            }
        }
        w.put(17, 13, 8, bronze);
        for (int a = 18; a <= 34; a++) {
            w.put(a, 13, 8, a % 6 == 5 ? bronze : trim.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        }
        final Direction out = w.towardA.getOpposite();
        plan.mill.drive = gear(w, 35, ReefMill.DRIVE[1], ReefMill.DRIVE[0], out, 3);
        plan.mill.door = gear(w, 35, ReefMill.DOOR[1], ReefMill.DOOR[0], out, 3);
        for (int[] p : ReefMill.AXLES) {
            plan.mill.axles.add(gear(w, 35, p[1], p[0], out, 0));
        }
        // galerie de bronze devant le mur, et son escalier
        for (int b = 4; b <= 25; b++) {
            for (int a = 31; a <= 33; a++) {
                w.put(a, 8, b, a == 32 ? grille : bronze);
            }
            w.put(30, 8, b, trim.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            w.put(30, 9, b, b % 5 == 4 ? chiseled : grille);
        }
        w.fill(30, 33, 9, 9, 3, 3, grille);
        w.fill(30, 33, 8, 8, 3, 3, bronze);
        for (int b : new int[]{4, 10, 22}) {
            w.fill(30, 30, 1, 7, b, b, pillar);
        }
        for (int k = 0; k < 8; k++) {
            for (int a = 31; a <= 33; a++) {
                w.put(a, 8 - k, 25 + k, k == 0 ? bronze : smooth);
                if (k > 0) {
                    w.put(a, 7 - k, 25 + k, bricks);
                }
            }
        }
        w.fill(31, 33, 1, 1, 32, 32, smooth);
        // ratelier au-dessus de la porte des ponts : on y voit les roues gagnees
        final int[] along = {16, 22, 30};
        for (int g = 0; g < 3; g++) {
            plan.mill.racks.add(gear(w, along[g], 9, 35, w.towardB.getOpposite(), 0));
        }
    }

    /** Contrepoids : trois plateaux, trois paniers, trois jarres. */
    private void weights(Wing w) {
        final ReefMill.Plan mill = plan.mill;
        mill.ceiling = w.floor + 18;
        mill.roomMin = min(w.pos(0, 0, 38), w.pos(16, 0, 54));
        mill.roomMax = max(w.pos(0, 17, 38), w.pos(16, 17, 54));
        // paliers : quatre blocs entre chacun
        w.fill(0, 5, 1, 3, 44, 54, bricks);
        w.fill(0, 5, 4, 4, 44, 54, tiles);
        w.fill(9, 16, 1, 7, 46, 54, bricks);
        w.fill(9, 16, 8, 8, 46, 54, tiles);
        w.fill(9, 16, 11, 11, 38, 42, chiseled);
        w.fill(9, 16, 12, 12, 38, 42, tiles);
        for (int[] p : new int[][]{{9, 41}, {16, 41}}) {
            w.fill(p[0], p[0], 1, 10, p[1], p[1], pillar);
        }
        final int[][] plates = {{2, 0, 42}, {7, 4, 51}, {13, 8, 44}}, baskets = {{5, 0, 42}, {7, 4, 48}, {10, 8, 44}};
        for (int i = 0; i < 3; i++) {
            final int[] p = plates[i], q = baskets[i];
            mill.plates[i] = w.pos(p[0], p[1], p[2]);
            mill.baskets[i] = w.pos(q[0], q[1], q[2]);
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    for (int h = 0; h <= ReefMill.LIFT + 1; h++) {
                        plan.dynamic.add(w.pos(p[0] + a, p[1] + h, p[2] + b));
                    }
                    w.put(p[0] + a, p[1], p[2] + b, bronze);
                }
            }
            for (int h = -1; q[1] + h < 18; h++) {
                plan.dynamic.add(w.pos(q[0], q[1] + h, q[2]));
                if (h != 0 || i > 0) {
                    w.clear(q[0], q[1] + h, q[2]);
                }
                if (h > ReefMill.LIFT - 1) {
                    w.put(q[0], q[1] + h, q[2], ReefDungeonContent.ROD.get().defaultBlockState());
                }
            }
            w.put(q[0], q[1] + ReefMill.LIFT - 1, q[2], bronze);
        }
        w.put(5, 0, 42, grille);
        w.put(5, -2, 42, smooth);
        final int[][] stands = {{12, 1, 39}, {14, 1, 39}, {16, 1, 39}, {0, 5, 47}, {0, 5, 50}, {16, 9, 49}, {16, 9, 52}};
        for (int i = 0; i < stands.length; i++) {
            final int[] p = stands[i];
            w.put(p[0], p[1], p[2], medallion);
            final BlockPos top = w.pos(p[0], p[1] + 1, p[2]);
            mill.stands[i < 3 ? i : i + 6] = top;
            plan.dynamic.add(top);
            if (i < 3) {
                plan.set(top.getX(), top.getY(), top.getZ(), ReefDungeonContent.AMPHORA.get().defaultBlockState());
            }
        }
        for (int[] p : new int[][]{{3, 4, 54}, {12, 8, 54}, {12, 0, 43}}) {
            w.put(p[0], p[1], p[2], lamp);
        }
        mill.prizes.add(gear(w, 13, 15, 38, w.towardB, 2));
    }

    private static BlockPos min(BlockPos a, BlockPos b) {
        return new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
    }

    private static BlockPos max(BlockPos a, BlockPos b) {
        return new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
    }

    /** Ponts tournants : neuf ilots au-dessus d'un bassin, un bras pour cinq d'entre eux. */
    private void bridges(Wing w) {
        final ReefMill.Plan mill = plan.mill;
        w.fill(18, 36, -7, -1, 37, 55, smooth);
        w.fill(19, 35, -6, 0, 38, 54, Blocks.AIR.defaultBlockState());
        w.fill(19, 35, -6, -3, 38, 54, water);
        w.fill(19, 35, -7, -7, 38, 54, paving);
        for (int[] p : new int[][]{{24, 41}, {30, 41}, {24, 50}, {30, 50}, {27, 44}}) {
            w.put(p[0], -7, p[1], lamp);
        }
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 3; i++) {
                final int a = 21 + 6 * i, b = 40 + 6 * j;
                w.fill(a - 1, a + 1, -6, -1, b - 1, b + 1, bricks);
                w.fill(a - 1, a + 1, 0, 0, b - 1, b + 1, tiles);
                w.put(a, 0, b, lamp);
                mill.isles[i + 3 * j] = w.pos(a, 0, b);
            }
        }
        // devant la porte, a la sortie vers les bassins et devant l'alcove du sceau : le bord rejoint l'ilot
        w.fill(26, 28, -6, -1, 38, 38, bricks);
        w.fill(26, 28, 0, 0, 38, 38, tiles);
        w.fill(35, 35, -6, -1, 45, 47, bricks);
        w.fill(35, 35, 0, 0, 45, 47, tiles);
        w.fill(26, 28, -6, -1, 54, 54, bricks);
        w.fill(26, 28, 0, 0, 54, 54, tiles);
        // sortie du bassin : quatre marches le long du mur, jusqu'au seuil de l'entree
        final BlockState steps = DungeonContent.FAMILIES.get(DungeonContent.Theme.REEF).smoothStairs().get().defaultBlockState();
        for (int k = 0; k < 4; k++) {
            w.fill(32 - k, 32 - k, -6, -4 + k, 38, 38, bricks);
            w.put(32 - k, -3 + k, 38, stair(steps, w.towardA.getOpposite()));
        }
        for (int a = 19; a <= 35; a++) {
            for (int b = 38; b <= 54; b++) {
                final BlockPos p = w.pos(a, 0, b);
                if (plan.code(p) == ReefPlan.AIR) {
                    mill.gaps.add(p);
                }
            }
        }
        for (int[] l : ReefMill.LEVERS) {
            final int a = 21 + 6 * l[0], b = 40 + 6 * l[1];
            w.put(a + 1, 1, b - 1, pillar);
            final BlockPos p = w.pos(a + 1, 2, b - 1);
            mill.levers.add(valve(p.getX(), p.getY(), p.getZ(), w.towardB));
        }
        for (int i = 0; i < ReefMill.ARMS.length; i++) {
            for (int way = 0; way < 2; way++) {
                final int a = 21 + 6 * ReefMill.ARMS[i][0], b = 40 + 6 * ReefMill.ARMS[i][1], da = ReefMill.WAYS[i][way][0], db = ReefMill.WAYS[i][way][1];
                for (int far = 2; far <= 4; far++) {
                    for (int side = -1; side <= 1; side++) {
                        plan.dynamic.add(w.pos(a + da * far + db * side, 0, b + db * far + da * side));
                        if (way == 0) {
                            w.put(a + da * far + db * side, 0, b + db * far + da * side, side == 0 ? ceiling : bronze);
                        }
                    }
                }
            }
        }
        final BlockPos s = w.pos(27, 1, 55);
        secret(2, s.getX(), s.getY(), s.getZ(), w.towardB.getOpposite());
        w.fill(26, 28, 1, 3, 55, 55, Blocks.AIR.defaultBlockState());
        mill.prizes.add(gear(w, 19, 5, 52, w.towardA, 3));
    }

    /** Bassins de cinq et trois mesures, balance qui en veut quatre. */
    private void tubs(Wing w) {
        final ReefMill.Plan mill = plan.mill;
        final int[][] at = {{42, 46, 5}, {51, 46, 3}, {42, 52, 5}};
        for (int i = 0; i < 3; i++) {
            final int a = at[i][0], b = at[i][1], high = at[i][2];
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    final boolean edge = Math.max(Math.abs(x), Math.abs(z)) == 2, post = Math.abs(x) == 2 && Math.abs(z) == 2;
                    w.put(a + x, 0, b + z, smooth);
                    for (int h = 1; h <= high; h++) {
                        if (edge) {
                            w.put(a + x, h, b + z, post ? trim : i == 2 && h == ReefMill.WEIGHT ? bronze : glass);
                        } else {
                            plan.dynamic.add(w.pos(a + x, h, b + z));
                        }
                    }
                    if (edge) {
                        w.put(a + x, high + 1, b + z, post ? chiseled : slab);
                    }
                }
            }
            mill.tubs[i] = w.pos(a, 1, b);
        }
        for (int i = 0; i < 2; i++) {
            final int a = at[i][0], b = at[i][1];
            // la bouche au-dessus du bassin, et le conduit qui descend a sa vanne
            w.put(a, 9, b, grille);
            mill.spouts[i] = w.pos(a, 9, b);
            for (int z = 42; z < b; z++) {
                w.put(a, 9, z, trim.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            }
            w.fill(a, a, 3, 8, 42, 42, trim);
        }
        // remplir et vider le grand, remplir et vider le petit, verser de l'un a l'autre, puis tout poser sur la balance
        mill.taps.add(tap(w, 42, 2, 42));
        mill.taps.add(tap(w, 40, 2, 43));
        mill.taps.add(tap(w, 51, 2, 42));
        mill.taps.add(tap(w, 53, 2, 43));
        w.fill(40, 40, 0, 0, 42, 42, grille);
        w.fill(53, 53, 0, 0, 42, 42, grille);
        for (int[] p : new int[][]{{45, 5}, {48, 3}}) {
            mill.taps.add(tap(w, p[0], 2, 43)); // assez loin du verre pour la roue de la vanne
            w.fill(p[0], p[0], 3, 3, 43, 45, trim);
        }
        w.fill(45, 48, 3, 3, 46, 46, trim.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        mill.taps.add(tap(w, 46, 2, 50));
        w.fill(45, 46, 1, 1, 51, 51, trim);
        w.fill(42, 42, 1, 1, 49, 49, trim);
        mill.prizes.add(gear(w, 50, 6, 54, w.towardB.getOpposite(), 4));
        w.bars("scale", 49, 51, 5, 7, 53, 53);
        w.jar(39, 1, 40);
    }

    private static boolean under(int a, int b, int h, int a0, int b0, int wide, int deep, int top) {
        return h == top - 1 && a > a0 && a < a0 + wide - 1 && b > b0 && b < b0 + deep - 1;
    }

    /** Troisieme etage : un quartier entier sous l'eau, trois vannes a tourner d'un seul souffle, des poches d'air sous les plafonds, une salle a sec ou des crabes courent vers des coquilles. */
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
        // epreuve : une vanne dans trois maisons eloignees, a tourner avant que la premiere ne se relache ; la grille ferme la sortie
        for (int[] v : new int[][]{{24, 9, 11}, {2, 3, 20}, {24, 3, 30}}) {
            final BlockPos head = w.pos(v[0], v[1], v[2]), p = valve(head.getX(), head.getY(), head.getZ(), w.towardA);
            plan.set(p.getX(), p.getY(), p.getZ(), plan.state(plan.code(p)).setValue(ReefDungeonContent.WET, true));
            plan.diveValves.add(p);
        }
        w.bars(DIVE, 7, 9, 1, 4, 36, 36);
        for (int a = 7; a <= 9; a++) {
            w.put(a, 6, 36, bronze);
            plan.diveLamps.add(w.pos(a, 6, 36));
            plan.dynamic.add(w.pos(a, 6, 36));
        }
        // les memes temoins en anneaux sur le pilier du milieu, qui se voit de partout
        for (int k : new int[]{3, 5, 7}) {
            for (int a = 17; a <= 18; a++) {
                for (int b = 19; b <= 20; b++) {
                    w.put(a, k, b, bronze);
                    plan.diveLamps.add(w.pos(a, k, b));
                    plan.dynamic.add(w.pos(a, k, b));
                }
            }
        }
        // l'eau, partout sauf la salle a sec ; poches d'air pres des plafonds
        for (int a = 0; a <= 54; a++) {
            for (int b = 0; b <= 54; b++) {
                final boolean big = a <= 35 && b <= 35, last = a >= 38 && b <= 16;
                for (int h = 1; h <= (big ? level : 8); h++) {
                    final boolean pocket = !big && h > 6 && a % 19 > 5 && a % 19 < 11 && (b - 38 + 57) % 19 > 5 && (b - 38 + 57) % 19 < 11;
                    // une poche d'air sous le toit des maisons basses
                    final boolean roof = big && (under(a, b, h, 15, 7, 7, 7, 9) || under(a, b, h, 2, 16, 7, 8, 8) || under(a, b, h, 27, 17, 7, 7, 8) || under(a, b, h, 24, 27, 9, 7, 6));
                    if (!last && !pocket && !roof && plan.code(w.x(a), w.floor + h, w.z(b)) == ReefPlan.AIR) {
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
                final double floor = stairs(x + z);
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
                    plan.set(x, y, z, y == base && wall ? mossy : smooth);
                }
                if (!wall && floor > base) {
                    plan.set(x, base + 1, z, slab);
                }
                for (int y = base + 1; y <= base + height; y++) {
                    final boolean step = y == base + 1 && !wall && floor > base;
                    if (wall || y == base + height) {
                        plan.set(x, y, z, y == base + 3 && Math.floorMod(Math.round(u), 5) == 0 ? lamp : y == base + height ? wall ? smooth : ceiling : y == base + height - 1 ? chiseled : Math.floorMod(Math.round(u), 5) == 0 ? pillar : brick());
                    } else if (!step) {
                        air(x, y, z);
                    }
                }
            }
        }
        vestibule();
        firstSteps();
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
                    final boolean open = k > 0 && (hall ? room < 8.2 : door < 5.2) && (u <= 61.5 || f + k <= stairs(x + z) + 7);
                    if (!open && u > 61.5 && w < 6.7 && f + k <= Math.floor(stairs(x + z)) + 8) {
                        continue; // escalier
                    }
                    if (open) {
                        if (facade) {
                            gate(BOTTOM, x, f + k, z, sluice(x, f + k, z));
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

    /**
     * Hauteur de l'escalier de l'arene : une demi-marche par rang, du milieu de la salle voutee au seuil. Avant, il y avait des marches
     * doubles et il s'arretait deux blocs et demi trop haut (retour de Luc, 29 decembre 2026).
     */
    static double stairs(int rank) {
        return Math.max(AY, FLOOR - 0.5 * Math.max(0, rank - 79));
    }

    /** Haut de l'escalier, taille dans le dallage de la salle voutee. */
    private void firstSteps() {
        for (int x = 30; x <= 56; x++) {
            for (int z = 30; z <= 56; z++) {
                final double u = (x + z) / SQRT2, w = Math.abs(x - z) / SQRT2, floor = stairs(x + z);
                final boolean hall = u < 60.5;
                if (floor >= FLOOR || u >= 61.5 || w > (hall ? 9.6 : 6.7)) {
                    continue;
                }
                final int base = (int) Math.floor(floor);
                final boolean step = w < (hall ? 7.2 : 5.2);
                for (int y = base - 3; y <= FLOOR; y++) {
                    if (!step) {
                        plan.set(x, y, z, y == FLOOR ? smooth : bricks);
                    } else if (y <= base) {
                        plan.set(x, y, z, smooth);
                    } else if (y == base + 1 && floor > base) {
                        plan.set(x, y, z, slab);
                    } else {
                        air(x, y, z);
                    }
                }
                if (step && floor > base && base == FLOOR - 1) {
                    plan.set(x, FLOOR, z, slab);
                }
            }
        }
    }

    /** Fin de l'escalier, dans le vide : une voute de verre et de bronze jusqu'a la cloche. */
    private void gallery(int x, int z, double u, double w, double floor) {
        final int base = (int) Math.floor(floor), rib = Math.floorMod((int) Math.round(u), 5);
        final boolean wall = w > 5.2;
        for (int y = base - 5 + (int) Math.round(w * w / 14); y <= base; y++) {
            plan.set(x, y, z, y == base && wall ? mossy : y > base - 2 ? smooth : bricks);
        }
        if (!wall && floor > base) {
            plan.set(x, base + 1, z, slab);
        }
        final double height = 8.4;
        for (int y = base + 1; y <= base + 9; y++) {
            final double h = y - base;
            final boolean out = sq(w / 6.7) + sq(h / height) >= 1 && !(wall && h <= 3), in = !wall && sq(w / 5.4) + sq(h / (height - 1.6)) < 1;
            if (out && (u < 67 || x + z >= 108)) {
                // arche pleine contre le bout du couloir de pierre et contre le portail de l'arene : la voute, plus basse, laisserait un trou dans le coin
                plan.set(x, y, z, pillar);
                continue;
            }
            if (out || in && h == 1 && floor > base) {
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
            final Direction inward = alongZ ? mx > 0 ? Direction.WEST : Direction.EAST : mz > 0 ? Direction.NORTH : Direction.SOUTH;
            final BlockPos v = arenaValve(i).relative(inward.getOpposite());
            plan.set(v.getX(), v.getY() - 1, v.getZ(), pillar);
            valve(v.getX(), v.getY(), v.getZ(), inward);
            plan.set(v.getX(), v.getY(), v.getZ(), pillar);
            plan.set(v.getX(), v.getY() + 1, v.getZ(), chiseled);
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
                final double d = hypot(x, z), w = Math.abs(x - z) / SQRT2, floor = stairs(AX + x + AZ + z);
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
        final int in = 6, side = 9;
        return alongZ ? new BlockPos(AX + mx - Integer.signum(mx) * in, AY + 2, AZ + mz + side) : new BlockPos(AX + mx + side, AY + 2, AZ + mz - Integer.signum(mz) * in);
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
