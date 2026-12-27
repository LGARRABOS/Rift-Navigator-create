package fr.luc.therift.dimension.dungeon;

import static fr.luc.therift.dimension.dungeon.ForestDungeon.axis;
import static fr.luc.therift.dimension.dungeon.ForestDungeon.b;
import static fr.luc.therift.dimension.dungeon.ForestDungeon.top;

import fr.luc.therift.TheRift;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Les vingt salles du donjon de la foret petrifiee, refaites a la demande de Luc (« trop simpliste ») : chacune a sa forme
 * (nef, rotonde, octogone, croix, grotte), son plafond, une grande scene au milieu et ses propres lumieres. Une scene est
 * dessinee dans un repere tourne vers un mur sans porte : {@code a} vers ce mur, {@code b} de cote, {@code h} en hauteur.
 */
final class ForestRooms {
    enum Room {
        HALL(Form.NAVE), TOMBS(Form.NAVE), STATUES(Form.ROUND), GARDEN(Form.OCTAGON), OSSUARY(Form.ROUND), CHAPEL(Form.NAVE),
        COLLAPSE(Form.CAVE), PIT(Form.OCTAGON), MINE(Form.CAVE), CAMP(Form.CAVE), MUSHROOMS(Form.CAVE), ROOTS(Form.CAVE),
        BOOKS(Form.BOX), POOL(Form.OCTAGON), SCRIPTORIUM(Form.NAVE), LABYRINTH(Form.BOX),
        CELLS(Form.BOX), WORKSHOP(Form.NAVE), GUARD(Form.OCTAGON), FORGE(Form.ROUND);

        private final Form form;

        Room(Form form) {
            this.form = form;
        }
    }

    private enum Form {
        BOX, NAVE, ROUND, OCTAGON, CROSS, CAVE
    }

    /** Porte : milieu de la case de mur (x, z) et direction vers l'interieur. */
    record Door(int x, int z, int dx, int dz) {
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final ForestDungeon d;
    private final DungeonPlan plan;
    private Room kind;
    private int x0, z0, x1, z1, y, high, mx, mz, fx, fz, A, B;

    ForestRooms(ForestDungeon dungeon) {
        this.d = dungeon;
        this.plan = dungeon.plan;
    }

    private List<Door> doors;

    void build(Room room, int x0, int z0, int x1, int z1, int y, int high, List<Door> doors) {
        this.kind = room;
        this.doors = doors;
        this.x0 = x0;
        this.z0 = z0;
        this.x1 = x1;
        this.z1 = z1;
        this.y = y;
        this.high = high;
        mx = (x0 + x1) / 2;
        mz = (z0 + z1) / 2;
        // le mur du fond de la scene : sans porte, et si possible en face d'une porte
        int best = -1;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            final int sx = dir.getStepX(), sz = dir.getStepZ();
            int score = 1 + d.random.nextInt(2);
            for (Door door : doors) {
                score = door.dx == -sx && door.dz == -sz ? -9 : door.dx == sx && door.dz == sz ? score + 4 : score;
            }
            if (score > best) {
                best = score;
                fx = sx;
                fz = sz;
            }
        }
        A = (fx != 0 ? x1 - x0 : z1 - z0) / 2;
        B = (fx != 0 ? z1 - z0 : x1 - x0) / 2;
        shell();
        scene();
        lights();
        for (Door door : doors) {
            lane(door);
        }
    }

    // --- Enveloppe ---

    private boolean inside(int x, int z) {
        if (x <= x0 || z <= z0 || x >= x1 || z >= z1) {
            return false;
        }
        final double u = (x - (x0 + x1) / 2.0) / ((x1 - x0) / 2.0), v = (z - (z0 + z1) / 2.0) / ((z1 - z0) / 2.0);
        return switch (kind.form) {
            case BOX, NAVE -> true;
            case ROUND -> u * u + v * v < 1;
            case OCTAGON -> Math.min(x - x0, x1 - x) + Math.min(z - z0, z1 - z) > 7;
            case CROSS -> Math.abs(u) < 0.52 || Math.abs(v) < 0.52;
            case CAVE -> Math.pow(u * u * u * u + v * v * v * v, 0.25) + 0.07 * d.wave(x * 3, z * 3) < 0.95;
        };
    }

    /** Hauteur libre sous le plafond. */
    private int ceiling(int x, int z) {
        final double u = (x - (x0 + x1) / 2.0) / ((x1 - x0) / 2.0), v = (z - (z0 + z1) / 2.0) / ((z1 - z0) / 2.0);
        final double side = Math.abs(fx != 0 ? v : u);
        final double h = switch (kind.form) {
            case BOX -> high;
            // berceau dans l'axe de la scene
            case NAVE -> high * (0.5 + 0.5 * Math.sqrt(Math.max(0, 1 - side * side)));
            case ROUND, OCTAGON -> high * (0.52 + 0.48 * Math.sqrt(Math.max(0, 1 - Math.min(1, u * u + v * v))));
            case CROSS -> high * (0.55 + 0.45 * Math.sqrt(Math.max(0, 1 - Math.min(Math.abs(u), Math.abs(v)) * Math.min(Math.abs(u), Math.abs(v)) * 3.5)));
            case CAVE -> high * (0.95 - 0.45 * Math.max(u * u, v * v)) + 1.6 * d.wave(x * 4, z * 4);
        };
        return Mth.clamp((int) Math.round(h), 6, high);
    }

    private void shell() {
        final boolean cave = kind.form == Form.CAVE;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (!inside(x, z)) {
                    final boolean face = inside(x + 1, z) || inside(x - 1, z) || inside(x, z + 1) || inside(x, z - 1);
                    for (int k = -1; k <= high; k++) {
                        plan.set(x, y + k, z, !face ? d.slate : cave ? rubble() : k <= 0 ? d.tiles : k == 5 ? d.bricks : d.wall());
                    }
                    continue;
                }
                plan.set(x, y - 2, z, d.slate);
                plan.set(x, y - 1, z, floor(x, z));
                final int c = ceiling(x, z);
                for (int k = 0; k <= high; k++) {
                    plan.set(x, y + k, z, k < c ? AIR : k > c ? d.slate : cave ? rubble() : d.tiles);
                }
                // nervures et caissons
                final int along = fx != 0 ? x - mx : z - mz;
                final boolean rib = switch (kind.form) {
                    case NAVE -> Math.floorMod(along, 6) == 3;
                    case BOX -> Math.floorMod(x - mx, 5) == 0 || Math.floorMod(z - mz, 5) == 0;
                    case ROUND, OCTAGON -> x == mx || z == mz || Math.abs(x - mx) == Math.abs(z - mz);
                    case CROSS -> Math.abs(x - mx) == Math.abs(z - mz);
                    case CAVE -> false;
                };
                if (rib) {
                    plan.set(x, y + c - 1, z, kind.form == Form.BOX ? d.bone : d.smooth);
                }
            }
        }
        // colonnes engagees au pied des nervures d'une nef
        if (kind.form == Form.NAVE) {
            for (int a = -A + 1; a < A; a++) {
                if (Math.floorMod((fx + fz) * a, 6) == 3) {
                    for (int s : new int[]{1 - B, B - 1}) {
                        for (int h = 0; h < (kind == Room.TOMBS ? 10 : 6); h++) {
                            put(a, s, h, d.pillar);
                        }
                    }
                }
            }
        }
    }

    private BlockState rubble() {
        final int r = d.random.nextInt(10);
        return r < 2 ? d.cobble : r == 2 ? d.log : d.slate;
    }

    private BlockState floor(int x, int z) {
        final double r = Math.hypot(x - mx, z - mz);
        return switch (kind) {
            case HALL, CHAPEL -> Math.abs(fx != 0 ? z - mz : x - mx) < 2 ? d.smooth : (x + z) % 2 == 0 ? d.tiles : d.ground();
            case STATUES, GUARD, FORGE, OSSUARY -> Math.abs(r - 5) < 0.6 || Math.abs(r - 9) < 0.6 ? d.tiles : r < 5 ? d.smooth : d.ground();
            case GARDEN -> d.random.nextInt(4) == 0 ? d.sproutSoil() : d.moss;
            case COLLAPSE, MINE -> d.random.nextInt(3) == 0 ? d.gravel : d.random.nextInt(3) == 0 ? d.cobble : d.slate;
            case CAMP -> d.random.nextInt(4) == 0 ? d.gravel : d.ash;
            case MUSHROOMS, ROOTS -> d.wave(x * 4, z * 4) > 0 ? d.moss : d.ash;
            case BOOKS, SCRIPTORIUM, LABYRINTH -> Math.floorMod(x - mx, 6) == 0 || Math.floorMod(z - mz, 6) == 0 ? d.tiles : d.bonePlanks;
            default -> Math.floorMod(x - mx, 4) == 0 && Math.floorMod(z - mz, 4) == 0 ? d.smooth : d.ground();
        };
    }

    // --- Repere de la scene ---

    private int wx(int a, int s) {
        return mx + fx * a - fz * s;
    }

    private int wz(int a, int s) {
        return mz + fz * a + fx * s;
    }

    private boolean in(int a, int s) {
        return inside(wx(a, s), wz(a, s));
    }

    private void put(int a, int s, int h, BlockState state) {
        if (in(a, s)) {
            plan.set(wx(a, s), y + h, wz(a, s), state);
        }
    }

    /** Pose meme dans le mur du fond. */
    private void carve(int a, int s, int h, BlockState state) {
        final int x = wx(a, s), z = wz(a, s);
        if (x >= x0 && x <= x1 && z >= z0 && z <= z1) {
            plan.set(x, y + h, z, state);
        }
    }

    private void box(int a0, int s0, int h0, int a1, int s1, int h1, BlockState state) {
        for (int a = a0; a <= a1; a++) {
            for (int s = s0; s <= s1; s++) {
                for (int h = h0; h <= h1; h++) {
                    put(a, s, h, state);
                }
            }
        }
    }

    private Direction ahead() {
        return Direction.getNearest(fx, 0, fz);
    }

    /** Axe du repere : dans le sens de la scene, ou de cote. */
    private Direction.Axis axisOf(boolean along) {
        return along == (fx != 0) ? Direction.Axis.X : Direction.Axis.Z;
    }

    private BlockState stair(Direction up) {
        return b("forest_dungeon_tile_stairs").setValue(StairBlock.FACING, up);
    }

    /** Lampe pendue au plafond par une chaine. */
    private void hang(int x, int z, int at, BlockState light) {
        if (!inside(x, z) || !plan.air(x, y + at, z)) {
            return;
        }
        plan.set(x, y + at, z, light);
        for (int h = at + 1; h <= high && plan.air(x, y + h, z); h++) {
            plan.set(x, y + h, z, Blocks.CHAIN.defaultBlockState());
        }
    }

    private void ring(double r, int h, BlockState state, int every) {
        final int n = (int) Math.round(2 * Math.PI * r / every);
        for (int i = 0; i < n; i++) {
            final int x = (int) Math.round(mx + r * Math.cos(i * 2 * Math.PI / n)), z = (int) Math.round(mz + r * Math.sin(i * 2 * Math.PI / n));
            if (inside(x, z)) {
                plan.set(x, y + h, z, state);
            }
        }
    }

    private void disc(double r, int h, BlockState state) {
        for (int x = Mth.floor(mx - r); x <= mx + r; x++) {
            for (int z = Mth.floor(mz - r); z <= mz + r; z++) {
                if (Math.hypot(x - mx, z - mz) <= r && inside(x, z)) {
                    plan.set(x, y + h, z, state);
                }
            }
        }
    }

    // --- Lumiere : murs, lustres ; au moins 7 partout ou l'on marche ---

    private void lights() {
        final boolean cave = kind.form == Form.CAVE;
        int n = 0;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (!inside(x, z) && (inside(x + 1, z) || inside(x - 1, z) || inside(x, z + 1) || inside(x, z - 1)) && (x * 3 + z * 5) % 7 == 0) {
                    plan.set(x, y + (cave ? 1 + n++ % 3 : 3), z, cave ? d.crystalLight() : d.lamp);
                }
            }
        }
        if (kind == Room.TOMBS) {
            return;
        }
        for (int x = mx - 7; x <= mx + 7; x += 7) {
            for (int z = mz - 7; z <= mz + 7; z += 7) {
                hang(x, z, Math.min(6, ceiling(x, z) - 2), d.lamp);
            }
        }
    }

    /** Passage degage de la porte vers le milieu, sur trois blocs. */
    private void lane(Door door) {
        for (int k = 0; k <= 4; k++) {
            for (int s = -1; s <= 1; s++) {
                final int x = door.x + door.dx * k - door.dz * s, z = door.z + door.dz * k + door.dx * s;
                for (int h = 0; h < 4; h++) {
                    if (!plan.air(x, y + h, z)) {
                        plan.set(x, y + h, z, AIR);
                    }
                }
                final BlockState ground = plan.state(plan.code(x, y - 1, z));
                if (ground.isAir() || !ground.getFluidState().isEmpty() || k == 0) {
                    plan.set(x, y - 1, z, d.tiles);
                }
            }
        }
    }

    // --- Scenes ---

    private void scene() {
        switch (kind) {
            case HALL -> hall();
            case TOMBS -> tombs();
            case STATUES -> statues();
            case GARDEN -> garden();
            case OSSUARY -> ossuary();
            case CHAPEL -> chapel();
            case COLLAPSE -> collapse();
            case PIT -> pit();
            case MINE -> mine();
            case CAMP -> camp();
            case MUSHROOMS -> mushrooms();
            case ROOTS -> roots();
            case BOOKS -> books();
            case POOL -> pool();
            case SCRIPTORIUM -> scriptorium();
            case LABYRINTH -> labyrinth();
            case CELLS -> cells();
            case WORKSHOP -> workshop();
            case GUARD -> guard();
            case FORGE -> forge();
        }
    }

    /** Salle du trone : estrade, trone geant et roi petrifie, entre deux files de colonnes. */
    private void hall() {
        for (int a = 4 - A; a <= A - 5; a += 4) {
            for (int s : new int[]{-B + 5, B - 5}) {
                box(a, s, 0, a, s, high, d.pillar);
                put(a, s, 0, d.chiseled);
                put(a, s, 4, d.lamp);
            }
        }
        box(A - 6, -4, 0, A - 1, 4, 0, d.smooth);
        for (int s = -4; s <= 4; s++) {
            put(A - 7, s, 0, stair(ahead()));
        }
        box(A - 4, -3, 1, A - 1, 3, 1, d.smooth);
        // trone et haut dossier
        box(A - 2, -2, 2, A - 1, 2, 3, d.chiseled);
        box(A - 1, -2, 4, A - 1, 2, 8, d.log);
        put(A - 1, -2, 9, d.crystal);
        put(A - 1, 2, 9, d.crystal);
        put(A - 1, 0, 9, b("magenta_crystal_block"));
        // roi : jambes, buste, tete, epee
        for (int s : new int[]{-1, 1}) {
            put(A - 3, s, 2, d.smooth);
            put(A - 3, s, 3, d.smooth);
            put(A - 2, s * 2, 5, d.brickWall);
        }
        box(A - 2, -1, 4, A - 2, 1, 6, d.smooth);
        put(A - 2, 0, 7, d.chiseled);
        box(A - 4, 2, 2, A - 4, 2, 5, d.brickWall);
        put(A - 4, 2, 6, d.cluster);
        for (int s : new int[]{-4, 4}) {
            put(A - 6, s, 1, d.chiseled);
            put(A - 6, s, 2, d.lamp);
        }
    }

    /**
     * Mausolee du gisant ({@link DungeonTomb}) : la plus grande salle des cryptes (demande de Luc, 26 decembre 2026). La tombe est au milieu,
     * sur une grille eclairee par-dessous, sous un dais a quatre piliers et un cristal suspendu ; un colosse la regarde de chaque bout.
     * Le gisant et la grille ne changent pas de place : l'escalier de l'atelier oublie est dessous ({@link CryptArena}).
     */
    private void tombs() {
        disc(4.3, -2, d.lamp);
        disc(4.3, -1, d.grate);
        box(-2, -1, 0, 2, 1, 0, d.smooth);
        box(-2, 0, 1, 2, 0, 1, d.chiseled);
        put(2, 0, 2, d.smooth);
        put(-1, 0, 2, d.cluster);
        plan.tomb = new BlockPos(wx(0, 0), y + 1, wz(0, 0));
        // dais : quatre piliers, un cadre de poutres, des lampes aux angles
        for (int e : new int[]{-1, 1}) {
            for (int f : new int[]{-1, 1}) {
                box(Math.min(5 * e, 6 * e), Math.min(5 * f, 6 * f), 0, Math.max(5 * e, 6 * e), Math.max(5 * f, 6 * f), 0, d.chiseled);
                box(Math.min(5 * e, 6 * e), Math.min(5 * f, 6 * f), 1, Math.max(5 * e, 6 * e), Math.max(5 * f, 6 * f), 8, d.pillar);
                put(5 * e, 5 * f, 8, d.lamp);
                put(6 * e, 6 * f, 11, d.lamp);
            }
            box(Math.min(5 * e, 6 * e), -6, 9, Math.max(5 * e, 6 * e), 6, 9, d.smooth);
            box(-6, Math.min(5 * e, 6 * e), 9, 6, Math.max(5 * e, 6 * e), 9, d.smooth);
            box(6 * e, -6, 10, 6 * e, 6, 10, d.tiles);
            box(-6, 6 * e, 10, 6, 6 * e, 10, d.tiles);
        }
        // cristal suspendu au-dessus du gisant : on le voit des deux portes
        for (int h = 6; h <= 14; h++) {
            final int r = h < 9 ? (h - 5) / 2 + (h == 8 ? 1 : 0) : (14 - h + 1) / 2;
            for (int a = -r; a <= r; a++) {
                for (int s = -r; s <= r; s++) {
                    if (Math.abs(a) + Math.abs(s) <= r) {
                        put(a, s, h, a == 0 && s == 0 && h % 3 == 1 ? d.lamp : d.crystal);
                    }
                }
            }
        }
        for (int h = 15; h <= high && plan.air(wx(0, 0), y + h, wz(0, 0)); h++) {
            put(0, 0, h, Blocks.CHAIN.defaultBlockState());
        }
        for (int e : new int[]{-1, 1}) {
            // de chaque porte a la tombe : allee dans l'axe, linteau entre les deux colonnes de l'entree
            for (int s = 5; s < B; s++) {
                box(-2, e * s, -1, 2, e * s, -1, d.smooth);
                put(-3, e * s, -1, s % 3 == 0 ? d.lamp : d.tiles);
                put(3, e * s, -1, s % 3 == 0 ? d.lamp : d.tiles);
            }
            box(-3, e * (B - 1), 6, 3, e * (B - 1), 7, d.smooth);
            box(-1, e * (B - 1), 6, 1, e * (B - 1), 6, d.chiseled);
            put(0, e * (B - 1), 6, d.lamp);
            // allee eclairee, de la tombe au colosse
            for (int a = 8; a <= 16; a++) {
                box(e * a, -2, -1, e * a, 2, -1, d.smooth);
                put(e * a, -3, -1, a % 4 == 0 ? d.lamp : d.tiles);
                put(e * a, 3, -1, a % 4 == 0 ? d.lamp : d.tiles);
            }
            colossus(e);
            // sarcophages le long des murs
            for (int a = 6; a <= 18; a++) {
                for (int s : new int[]{-9, -8, 8, 9}) {
                    if (a % 4 != 1) {
                        put(e * a, s, 0, a % 4 == 2 ? d.tiles : d.smooth);
                        put(e * a, s, 1, d.random.nextInt(8) == 0 ? AIR : a % 4 == 2 ? d.tileSlab : d.brickSlab);
                    }
                }
            }
            // niches a ossements entre les colonnes, lampes de part et d'autre du colosse
            for (int a = 5; a < A; a++) {
                for (int s : new int[]{-B, B}) {
                    if (a % 6 != 3 && a % 2 == 0) {
                        carve(e * a, s, 1, d.bone);
                        carve(e * a, s, 3, d.lamp);
                        carve(e * a, s, 7, d.bone);
                    }
                }
            }
            for (int s : new int[]{-8, 8}) {
                for (int h = 2; h <= 10; h += 4) {
                    carve(e * A, s, h, d.lamp);
                }
            }
        }
    }

    /** Gardien de pierre de seize blocs, les mains sur son epee, tourne vers la tombe ; {@code e} : le bout de la salle. */
    private void colossus(int e) {
        final BlockState stone = d.smooth;
        final int back = 22;
        side(e, 17, back, -5, 5, 0, 0, d.tiles);
        side(e, 18, back, -4, 4, 1, 1, d.smooth);
        // epee plantee devant lui
        side(e, 18, 18, 0, 0, 2, 7, d.pillar);
        side(e, 18, 18, -1, 1, 8, 8, d.chiseled);
        put(e * 18, 0, 9, d.crystal);
        for (int f : new int[]{-1, 1}) {
            side(e, 20, 21, Math.min(2 * f, 3 * f), Math.max(2 * f, 3 * f), 2, 6, d.pillar);
            side(e, 20, 21, 4 * f, 4 * f, 8, 12, stone);
            side(e, 19, 19, Math.min(2 * f, 4 * f), Math.max(2 * f, 4 * f), 8, 8, stone);
            side(e, 18, 18, 2 * f, 2 * f, 8, 8, stone);
            put(e * 20, 4 * f, 13, d.cluster);
            // ramure du gardien
            put(e * 20, 2 * f, 15, d.bone);
            put(e * 20, 3 * f, 16, d.bone);
            put(e * 20, 3 * f, 15, d.bone);
        }
        side(e, 20, 21, -3, 3, 7, 12, stone);
        side(e, 20, 20, -2, 2, 7, 7, d.chiseled);
        put(e * 20, 0, 10, d.lamp);
        side(e, 19, 21, -1, 1, 13, 15, stone);
        put(e * 19, -1, 14, d.lamp);
        put(e * 19, 1, 14, d.lamp);
        put(e * 19, 0, 15, d.chiseled);
    }

    private void side(int e, int a0, int a1, int s0, int s1, int h0, int h1, BlockState state) {
        box(e > 0 ? a0 : -a1, s0, h0, e > 0 ? a1 : -a0, s1, h1, state);
    }

    /** Rotonde : colosse de huit blocs au milieu, douze bustes autour. */
    private void statues() {
        disc(3.4, 0, d.smooth);
        disc(2.4, 1, d.chiseled);
        for (int s : new int[]{-1, 1}) {
            box(0, s, 2, 0, s, 4, d.pillar);
            put(0, 2 * s, 7, d.smooth);
            box(-1, 2 * s, 4, -1, 2 * s, 6, d.brickWall);
        }
        box(0, -1, 5, 0, 1, 7, d.smooth);
        put(-1, 0, 6, d.crystal);
        put(0, 0, 8, d.chiseled);
        put(0, -1, 9, d.bone);
        put(0, 1, 9, d.bone);
        put(0, 0, 9, d.lamp);
        final double r = Math.min(A, B) - 2.5;
        for (int i = 0; i < 12; i++) {
            final int x = (int) Math.round(mx + r * Math.cos(i * Math.PI / 6 + 0.26)), z = (int) Math.round(mz + r * Math.sin(i * Math.PI / 6 + 0.26));
            if (inside(x, z)) {
                plan.set(x, y, z, d.smooth);
                plan.set(x, y + 1, z, d.pillar);
                plan.set(x, y + 2, z, i % 4 == 3 ? d.boneSlab : d.chiseled);
                if (i % 4 == 1) {
                    plan.set(x, y + 3, z, d.cluster);
                }
            }
        }
    }

    /** Jardin mort : ile ronde, douve, quatre ponts, arbre blanc a fruits de cristal. */
    private void garden() {
        for (int x = mx - 7; x <= mx + 7; x++) {
            for (int z = mz - 7; z <= mz + 7; z++) {
                final double r = Math.hypot(x - mx, z - mz);
                if (!inside(x, z)) {
                    continue;
                }
                if (r > 4.4 && r < 6.8 && Math.abs(x - mx) > 1 && Math.abs(z - mz) > 1) {
                    plan.set(x, y - 2, z, d.slate);
                    plan.set(x, y - 1, z, d.water);
                } else if (r <= 4.4 && r > 1.5 && d.random.nextInt(3) == 0) {
                    plan.set(x, y, z, d.random.nextBoolean() ? d.sprouts : d.glow);
                }
            }
        }
        box(0, 0, 0, 1, 1, high - 6, d.bone);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int k = 1; k <= 5; k++) {
                final int h = high - 7 + (k > 2 ? 1 : 0), x = mx + dir.getStepX() * k, z = mz + dir.getStepZ() * k;
                plan.set(x, y + h, z, axis(d.bone, dir.getAxis()));
                if (k >= 3) {
                    plan.set(x, y + h - 1, z, k == 4 ? d.crystal : d.brickWall);
                    plan.set(x + dir.getStepZ(), y + h + 1, z + dir.getStepX(), d.crystal);
                }
            }
        }
        for (int i = 0; i < 40; i++) {
            final int x = d.between(x0 + 2, x1 - 2), z = d.between(z0 + 2, z1 - 2);
            if (inside(x, z) && Math.hypot(x - mx, z - mz) > 7.5) {
                plan.set(x, y, z, i % 4 == 0 ? d.cluster : i % 4 == 1 ? d.bush : i % 4 == 2 ? d.sprouts : d.mushroom);
            }
        }
    }

    /** Crane geant aux yeux de cristal, murs tapisses d'os. */
    private void ossuary() {
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                if (inside(x, z) && !(inside(x + 1, z) && inside(x - 1, z) && inside(x, z + 1) && inside(x, z - 1))) {
                    for (int k = 0; k < 5; k++) {
                        plan.set(x, y + k, z, k == 3 && (x * 3 + z * 5) % 7 == 0 ? d.lamp : axis(k % 2 == 0 ? Blocks.BONE_BLOCK.defaultBlockState() : d.bone, (x + z + k) % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z));
                    }
                }
            }
        }
        final BlockState skull = Blocks.BONE_BLOCK.defaultBlockState();
        for (int a = -1; a <= 5; a++) {
            for (int s = -3; s <= 3; s++) {
                for (int h = 0; h <= 7; h++) {
                    final double r = Math.pow((a - 2) / 3.6, 2) + Math.pow(s / 3.6, 2) + Math.pow((h - 4.2) / 3.7, 2);
                    if (r <= 1 || h < 2 && Math.abs(s) < 3 && a < 4) {
                        put(a, s, h, skull);
                    }
                }
            }
        }
        for (int s : new int[]{-2, 2}) {
            box(-1, s, 4, 0, s, 5, AIR);
            box(0, s, 4, 0, s, 5, d.crystal);
        }
        put(-1, 0, 3, AIR);
        for (int s = -2; s <= 2; s += 2) {
            put(-1, s, 1, AIR);
        }
        for (int i = 0; i < 16; i++) {
            final int a = d.between(-A + 3, A - 3), s = d.between(-B + 3, B - 3);
            if (in(a, s) && plan.air(wx(a, s), y, wz(a, s))) {
                put(a, s, 0, i % 3 == 0 ? d.brickSlab : i % 3 == 1 ? axis(skull, axisOf(true)) : d.boneSlab);
            }
        }
    }

    /** Chapelle : rosace de cristal au fond, autel, bancs de part et d'autre de l'allee. */
    private void chapel() {
        for (int s = -4; s <= 4; s++) {
            for (int h = 3; h <= 11; h++) {
                final double r = Math.hypot(s, h - 7);
                if (h < high - 1 && r <= 4.3) {
                    carve(A, s, h, r > 3.6 ? d.chiseled : r < 1.2 ? d.lamp : (Math.abs(s) == Math.abs(h - 7) || s == 0 || h == 7) ? b("magenta_crystal_block") : d.crystal);
                }
            }
        }
        box(A - 5, -5, 0, A - 1, 5, 0, d.smooth);
        for (int s = -5; s <= 5; s++) {
            put(A - 6, s, 0, stair(ahead()));
        }
        box(A - 3, -2, 1, A - 3, 2, 1, d.chiseled);
        for (int s = -2; s <= 2; s += 2) {
            put(A - 3, s, 2, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        }
        for (int s : new int[]{-5, 5}) {
            box(A - 5, s, 1, A - 5, s, 4, d.pillar);
            put(A - 5, s, 5, d.lamp);
        }
        for (int a = -A + 5; a <= A - 9; a += 2) {
            for (int s = 2; s <= B - 3; s++) {
                for (int side : new int[]{-1, 1}) {
                    if (d.random.nextInt(7) > 0) {
                        put(a, side * s, 0, b("bone_plank_stairs").setValue(StairBlock.FACING, ahead().getOpposite()));
                    }
                }
            }
        }
    }

    /** Voute effondree : colline de gravats jusqu'a un puits de cristaux, colonnes brisees. */
    private void collapse() {
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                if (!inside(x, z)) {
                    continue;
                }
                final double r = Math.hypot(x - mx, z - mz);
                final int pile = Math.min(ceiling(x, z) - 4, (int) Math.round(6.2 - r * 0.8 + 1.2 * d.wave(x * 4, z * 4)));
                for (int k = 0; k < pile; k++) {
                    plan.set(x, y + k, z, d.random.nextInt(4) == 0 ? d.cracked : k == pile - 1 && d.random.nextInt(3) == 0 ? d.moss : d.cobble);
                }
                if (r < 3.6) {
                    for (int k = ceiling(x, z); k <= high + 3; k++) {
                        plan.set(x, y + k, z, AIR);
                    }
                    plan.set(x, y + high + 4, z, r < 2 ? d.lamp : d.crystal);
                } else if (r < 5) {
                    for (int k = high; k <= high + 4; k++) {
                        plan.set(x, y + k, z, d.slate);
                    }
                }
            }
        }
        // deux colonnes couchees dans la pente
        for (int s : new int[]{-5, 5}) {
            for (int a = -5; a <= 4; a++) {
                final int h = Math.max(0, 1 + (a + 5) / 4);
                put(a, s, h, axis(d.pillar, axisOf(true)));
                if (a % 5 == 0) {
                    put(a, s, h, d.chiseled);
                }
            }
        }
    }

    /** Gouffre inonde : ilot suspendu a quatre chaines, passerelles rompues. */
    private void pit() {
        for (int x = x0 + 4; x <= x1 - 4; x++) {
            for (int z = z0 + 4; z <= z1 - 4; z++) {
                if (Math.min(x - x0, x1 - x) + Math.min(z - z0, z1 - z) < 12) {
                    continue;
                }
                plan.set(x, y - 6, z, d.slate);
                plan.set(x, y - 5, z, d.random.nextInt(9) == 0 ? d.crystalLight() : d.water);
                plan.set(x, y - 4, z, d.water);
                d.fill(x, y - 3, z, x, y - 1, z, AIR);
            }
        }
        // sortie : gradins depuis l'eau, dans un coin
        for (int k = 0; k < 5; k++) {
            d.fill(x0 + 5 + k, y - 5, z0 + 7, x0 + 5 + k, y - 1 - k, z0 + 9, d.cobble);
        }
        disc(3.4, -1, d.tiles);
        disc(1.5, 0, d.smooth);
        put(0, 0, 1, d.crystal);
        put(0, 0, 2, d.cluster);
        for (int a : new int[]{-3, 3}) {
            for (int s : new int[]{-3, 3}) {
                final int x = wx(a, s), z = wz(a, s);
                plan.set(x, y - 1, z, d.chiseled);
                for (int h = 0; h < high && plan.air(x, y + h, z); h++) {
                    plan.set(x, y + h, z, Blocks.CHAIN.defaultBlockState());
                }
            }
        }
        for (int k = 4; k <= Math.max(A, B); k++) {
            for (int s = 0; s <= 1; s++) {
                if (k % 4 != 2 || d.random.nextBoolean()) {
                    for (int side : new int[]{-1, 1}) {
                        slab(side * k, s);
                        slab(s, side * k);
                    }
                }
            }
        }
    }

    private void slab(int a, int s) {
        if (in(a, s) && plan.air(wx(a, s), y - 1, wz(a, s))) {
            put(a, s, -1, top(b("bone_plank_slab")));
        }
    }

    /** Mine : portiques de bois, veines a l'air, chevalement et cage au-dessus du puits de travail ; des filons pour apres la victoire. */
    private void mine() {
        for (int a = -A + 4; a <= A - 4; a += 5) {
            for (int s : new int[]{-5, 5}) {
                box(a, s, 0, a, s, 4, axis(b("mist_log"), Direction.Axis.Y));
                put(a, s, 3, d.lamp);
            }
            box(a, -6, 5, a, 6, 5, axis(b("mist_log"), axisOf(false)));
        }
        for (int s : new int[]{-1, 1}) {
            for (int a = -A + 2; a < A - 1; a++) {
                if (d.random.nextInt(8) > 0) {
                    put(a, s * 3, 0, Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, axisOf(true) == Direction.Axis.X
                            ? net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST : net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH));
                }
            }
        }
        // chevalement
        for (int a : new int[]{-2, 2}) {
            for (int s : new int[]{-2, 2}) {
                box(a, s, 0, a, s, 6, d.fence);
            }
        }
        box(-2, -2, 7, 2, 2, 7, d.planks);
        for (int h = 3; h < 7; h++) {
            put(0, 0, h, Blocks.CHAIN.defaultBlockState());
        }
        put(0, 0, 2, b("rich_rift_ore"));
        put(0, 0, 0, d.grate);
        veins(doors);
        for (int i = 0; i < 5; i++) {
            final int a = d.between(-A + 4, A - 4), s = i % 2 == 0 ? B - 4 : -B + 4;
            box(a, s, 0, a + 1, s, 0, d.gravel);
            put(a, s, 1, d.gravel);
        }
    }

    /** Filons de la mine, les plus precieux d'abord : si les portes prennent de la place, ce sont les derniers qui manquent. */
    private static final String[] VEINS = {"rift_lapis_ore", "rift_gold_ore", "rich_rift_ore", "rift_iron_ore", "rift_redstone_ore", "rift_zinc_ore",
            "rift_copper_ore", "ember_crystal_ore"};

    /** De vrais filons, qui affleurent aux parois et s'enfoncent de six blocs ; ils ne se minent qu'apres le match retour contre le gardien. */
    private void veins(List<Door> doors) {
        int n = 0;
        for (int i = 0; i < 12 && n < VEINS.length; i++) {
            // d'un cote puis de l'autre, pour que les filons precieux ne soient pas tous ensemble
            final double t = Math.toRadians(15 + 30 * (i * 5 % 12)), dx = Math.cos(t), dz = Math.sin(t);
            double r = 3;
            while (inside((int) Math.round(mx + dx * r), (int) Math.round(mz + dz * r))) {
                r += 0.5;
            }
            final double wall = r;
            if (doors.stream().anyMatch(door -> Math.hypot(mx + dx * wall - door.x, mz + dz * wall - door.z) < 5.5)) {
                continue;
            }
            final BlockState ore = b(VEINS[n]);
            final double long2 = n == 2 ? 2 : 4, h = 2 + n % 3 * 0.5;
            n++;
            final double cx = mx + dx * (r + 2), cz = mz + dz * (r + 2);
            for (int x = (int) cx - 6; x <= cx + 6; x++) {
                for (int z = (int) cz - 6; z <= cz + 6; z++) {
                    if (inside(x, z)) {
                        continue;
                    }
                    for (int k = -2; k <= 6; k++) {
                        final double along = (x - cx) * dx + (z - cz) * dz, side = (z - cz) * dx - (x - cx) * dz, up = k - h + along * 0.35;
                        if (along * along / (long2 * long2) + side * side / 5 + up * up / 5 < 1 && d.random.nextInt(4) > 0 && !plan.air(x, y + k, z)) {
                            plan.set(x, y + k, z, ore);
                            plan.veins.add(new BlockPos(x, y + k, z));
                        }
                    }
                }
            }
        }
    }

    /** Dernier camp des gardiens : feu, trois tentes, guet perche. */
    private void camp() {
        disc(2.2, -1, d.cobble);
        ring(2.2, 0, d.brickSlab, 1);
        put(0, 0, 0, Blocks.CAMPFIRE.defaultBlockState());
        for (int[] seat : new int[][]{{-4, 0}, {4, 0}, {0, -4}}) {
            put(seat[0], seat[1], 0, axis(d.bone, axisOf(seat[0] == 0)));
        }
        for (int[] t : new int[][]{{A - 7, -B + 5}, {A - 7, B - 9}, {-A + 4, B - 9}}) {
            for (int a = 0; a < 5; a++) {
                for (int k = 0; k < 3; k++) {
                    put(t[0] + a, t[1] + k, k, d.planks);
                    put(t[0] + a, t[1] + 4 - k, k, d.planks);
                }
                put(t[0] + a, t[1] + 2, 3, b("mist_slab"));
            }
            put(t[0] + 4, t[1] + 2, 0, d.lamp);
            put(t[0] + 2, t[1] + 1, 0, AIR);
        }
        barrel(3, 3);
        barrel(-A + 5, -B + 5);
        // guet
        final int a = -A + 6, s = -B + 7;
        for (int i : new int[]{0, 3}) {
            for (int j : new int[]{0, 3}) {
                box(a + i, s + j, 0, a + i, s + j, 3, d.fence);
            }
        }
        box(a, s, 4, a + 3, s + 3, 4, d.planks);
        put(a + 1, s + 1, 5, d.lamp);
    }

    private void barrel(int a, int s) {
        final BlockPos p = new BlockPos(wx(a, s), y, wz(a, s));
        if (in(a, s) && plan.air(p.getX(), p.getY(), p.getZ())) {
            plan.set(p.getX(), p.getY(), p.getZ(), Blocks.BARREL.defaultBlockState());
            plan.chests.put(p, TheRift.id("chests/forest_dungeon/room"));
        }
    }

    /** Bois de champignons geants au bord d'une mare. */
    private void mushrooms() {
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                if (!inside(x, z)) {
                    continue;
                }
                final double r = Math.hypot(x - mx, z - mz) + 1.5 * d.wave(x * 5, z * 5);
                if (r < 3.8) {
                    plan.set(x, y - 1, z, d.water);
                } else if (d.random.nextInt(7) == 0) {
                    plan.set(x, y, z, d.random.nextInt(3) > 0 ? d.glow : d.mushroom);
                }
            }
        }
        final BlockState stem = b("pulse_mushroom_stem"), cap = b("pulse_mushroom_block");
        for (int[] m : new int[][]{{5, 5, 7}, {-6, 4, 5}, {4, -6, 5}, {-5, -6, 8}, {8, -1, 4}, {-1, 8, 6}}) {
            final int x = wx(m[0], m[1]), z = wz(m[0], m[1]), t = Math.min(m[2], ceiling(x, z) - 2), w = t > 6 ? 3 : 2;
            if (!inside(x, z)) {
                continue;
            }
            for (int dx = -w; dx <= w; dx++) {
                for (int dz = -w; dz <= w; dz++) {
                    if (Math.hypot(dx, dz) <= w + 0.3 && inside(x + dx, z + dz)) {
                        final boolean rim = Math.hypot(dx, dz) > w - 0.8;
                        plan.set(x + dx, y + t - (rim ? 1 : 0), z + dz, cap);
                    }
                }
            }
            d.fill(x, y, z, x, y + t - 1, z, stem);
        }
    }

    /** Noeud de racines : huit racines descendent du plafond et se nouent autour d'un coeur de cristal. */
    private void roots() {
        for (int i = 0; i < 8; i++) {
            final double t0 = i * Math.PI / 4 + d.phase, far = Math.min(A, B) - 2;
            for (double t = 0; t <= 1; t += 0.03) {
                final double r = far * (1 - t) + 1.8, a = t0 + t * 1.4;
                final int x = (int) Math.round(mx + r * Math.cos(a)), z = (int) Math.round(mz + r * Math.sin(a));
                if (!inside(x, z)) {
                    continue;
                }
                // arche : part du sol pres du mur, monte, retombe sur le noeud
                final int h = (int) Math.round(1 + 6.5 * Math.sin(Math.PI * Math.min(1, t * 1.15)));
                for (int k = 0; k <= 1; k++) {
                    plan.set(x, y + Math.min(h + k, ceiling(x, z)), z, d.log);
                }
                if (t < 0.12) {
                    d.fill(x, y, z, x, y + h, z, d.log);
                }
            }
        }
        disc(2.6, 0, d.log);
        disc(1.6, 1, d.log);
        disc(1.2, 2, d.crystal);
        disc(1.2, 3, d.crystal);
        disc(1.6, 4, d.log);
        disc(0.5, 5, d.lamp);
        for (int i = 0; i < 30; i++) {
            final int a = d.between(-A + 2, A - 2), s = d.between(-B + 2, B - 2);
            if (in(a, s) && plan.air(wx(a, s), y, wz(a, s))) {
                put(a, s, 0, i % 3 == 0 ? d.sprouts : i % 3 == 1 ? d.mushroom : d.glow);
            }
        }
    }

    /** Bibliotheque a deux niveaux : galerie sur trois cotes, escalier, sphere celeste au milieu. */
    private void books() {
        for (int a = -A + 1; a < A; a++) {
            for (int s = -B + 1; s < B; s++) {
                final boolean back = a > A - 5, flank = Math.abs(s) > B - 5;
                if (!back && !flank) {
                    continue;
                }
                final boolean wall = a == A - 1 || Math.abs(s) == B - 1;
                put(a, s, 5, d.bonePlanks);
                if (wall) {
                    for (int h : new int[]{0, 1, 2, 3, 6, 7, 8}) {
                        put(a, s, h, (fx != 0 ? s : a) % 5 == 0 || a % 5 == 0 && Math.abs(s) == B - 1 ? d.bone : d.random.nextInt(9) == 0 ? d.bonePlanks : Blocks.BOOKSHELF.defaultBlockState());
                    }
                } else if (!back && Math.abs(s) == B - 4 || back && a == A - 4 && Math.abs(s) < B - 3) {
                    put(a, s, 6, d.fence);
                    if (Math.floorMod(a + s, 5) == 0) {
                        box(a, s, 0, a, s, 4, d.bone);
                        put(a, s, 7, d.lamp);
                    }
                }
            }
        }
        // escalier vers la galerie, contre un flanc
        for (int k = 0; k < 6; k++) {
            for (int w = 0; w < 2; w++) {
                final int s = B - 6 - w;
                box(A - 11 + k, s, 0, A - 11 + k, s, k - 1, d.bonePlanks);
                put(A - 11 + k, s, k, b("bone_plank_stairs").setValue(StairBlock.FACING, ahead()));
                box(A - 11 + k, s, k + 1, A - 11 + k, s, 8, AIR);
            }
        }
        for (int w = 0; w < 2; w++) {
            put(A - 5, B - 6 - w, 5, d.bonePlanks);
            put(A - 4, B - 6 - w, 6, AIR);
            box(A - 5, B - 6 - w, 0, A - 5, B - 6 - w, 4, d.bone);
        }
        // au milieu, la table d'enchantement dans son alcove de livres ; elle dort tant que le gardien vit
        disc(3.2, 0, d.smooth);
        put(-3, 0, 0, stair(ahead()));
        for (int s = -2; s <= 2; s++) {
            box(2, s, 1, 2, s, 2, Math.abs(s) == 2 ? d.bone : Blocks.BOOKSHELF.defaultBlockState());
        }
        for (int s : new int[]{-2, 2}) {
            box(-1, s, 1, 1, s, 2, Blocks.BOOKSHELF.defaultBlockState());
            put(2, s, 3, d.lamp);
        }
        put(0, 0, 1, Blocks.ENCHANTING_TABLE.defaultBlockState());
        plan.library = new BlockPos(wx(0, 0), y + 1, wz(0, 0));
        // sphere armillaire suspendue au-dessus
        for (int i = 0; i < 24; i++) {
            final double t = i * Math.PI / 12;
            final int p = (int) Math.round(2.6 * Math.cos(t)), q = (int) Math.round(2.6 * Math.sin(t));
            put(p, q, 8, d.grate);
            put(p, 0, 8 + q, d.grate);
        }
        put(0, 0, 8, d.crystalLight());
    }

    /** Bains : bassin a gradins, fontaine et gardienne de pierre, piliers dans l'eau. */
    private void pool() {
        for (int x = x0 + 2; x < x1 - 1; x++) {
            for (int z = z0 + 2; z < z1 - 1; z++) {
                final double r = Math.hypot((x - mx) * 1.0, (z - mz) * 1.0), far = Math.min(A, B) - 3;
                if (!inside(x, z) || r > far) {
                    continue;
                }
                plan.set(x, y - 4, z, d.slate);
                if (r > far - 1) {
                    plan.set(x, y - 1, z, d.tileSlab);
                    plan.set(x, y - 2, z, d.tiles);
                } else {
                    plan.set(x, y - 3, z, (x + z) % 5 == 0 ? d.crystalLight() : d.smooth);
                    plan.set(x, y - 2, z, d.water);
                    plan.set(x, y - 1, z, AIR);
                }
            }
        }
        disc(2.5, -2, d.smooth);
        disc(2.5, -1, d.tileSlab);
        d.fill(mx, y - 1, mz, mx, y + 1, mz, d.pillar);
        put(0, 0, 2, d.smooth);
        put(0, 0, 3, d.smooth);
        put(0, 0, 4, d.chiseled);
        put(0, -1, 3, d.brickWall);
        put(0, 1, 3, d.brickWall);
        put(-1, 0, 3, d.crystal);
        put(0, 0, 5, d.cluster);
        for (int i = 0; i < 4; i++) {
            final int x = mx + (i < 2 ? 5 : -5), z = mz + (i % 2 == 0 ? 5 : -5);
            if (inside(x, z)) {
                d.fill(x, y - 3, z, x, y + high, z, d.pillar);
                plan.set(x, y + 3, z, d.lamp);
            }
        }
    }

    /** Scriptorium : grande carte murale en mosaique, pupitres et bougies. */
    private void scriptorium() {
        for (int s = -B + 3; s <= B - 3; s++) {
            for (int h = 1; h <= 7; h++) {
                final double w = d.wave((s + 40) * 6, h * 9);
                carve(A, s, h, h == 1 || h == 7 || Math.abs(s) == B - 3 ? d.bone : w > 0.3 ? d.crystal : w > 0.05 ? d.moss
                        : w < -0.45 ? b("magenta_crystal_block") : s % 4 == 0 && h == 4 ? d.lamp : d.bonePlanks);
            }
        }
        for (int a = -A + 4; a <= A - 5; a += 4) {
            for (int s : new int[]{-B + 4, -B + 8, B - 5, B - 9}) {
                if (Math.abs(s) < 2) {
                    continue;
                }
                put(a, s, 0, top(d.boneSlab));
                put(a, s + 1, 0, top(d.boneSlab));
                put(a - 1, s, 0, b("bone_plank_stairs").setValue(StairBlock.FACING, ahead().getOpposite()));
                put(a, s, 1, d.random.nextInt(3) == 0 ? AIR : Blocks.CANDLE.defaultBlockState()
                        .setValue(BlockStateProperties.CANDLES, d.between(1, 3)).setValue(BlockStateProperties.LIT, true));
            }
        }
        for (int s : new int[]{-3, 3}) {
            put(A - 3, s, 0, d.smooth);
            put(A - 3, s, 1, d.lamp);
        }
    }

    /** Labyrinthe de rayonnages bas, tour de livres effondree au milieu. */
    private void labyrinth() {
        for (int x = x0 + 4; x <= x1 - 4; x++) {
            for (int z = z0 + 4; z <= z1 - 4; z++) {
                final int gx = Math.floorMod(x - mx, 4), gz = Math.floorMod(z - mz, 4);
                final long cell = Math.floorDiv(x - mx, 4) * 31L + Math.floorDiv(z - mz, 4) * 17L + (long) (d.phase * 1000);
                if (Math.hypot(x - mx, z - mz) < 4.6) {
                    continue;
                }
                if (gx == 2 && gz == 2 || (Math.floorMod(cell, 2) == 0 ? gx == 2 : gz == 2)) {
                    d.fill(x, y, z, x, y + 2, z, gx == 2 && gz == 2 ? d.bone : d.random.nextInt(5) == 0 ? d.bonePlanks : Blocks.BOOKSHELF.defaultBlockState());
                    plan.set(x, y + 3, z, gx == 2 && gz == 2 ? d.lamp : d.boneSlab);
                }
            }
        }
        for (int h = 0; h < 7; h++) {
            final double r = 2.7 - h * 0.25;
            for (int a = -3; a <= 3; a++) {
                for (int s = -3; s <= 3; s++) {
                    final double e = Math.hypot(a - h * 0.35, s);
                    if (e <= r && (h > 3 || e > r - 1.1)) {
                        put(a, s, h, d.random.nextInt(3) == 0 ? d.bonePlanks : Blocks.BOOKSHELF.defaultBlockState());
                    }
                }
            }
        }
        put(3, 0, 7, d.crystalLight());
    }

    /** Cachots sur deux etages, coursives, cage suspendue au-dessus de la cour. */
    private void cells() {
        final BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        for (int side : new int[]{-1, 1}) {
            for (int a = -A + 1; a < A; a++) {
                final boolean partition = Math.floorMod(a, 5) == 0;
                for (int level = 0; level < 2; level++) {
                    final int h0 = level * 5;
                    for (int w = B - 4; w < B; w++) {
                        put(a, side * w, h0 + 4, d.tiles);
                        if (partition) {
                            box(a, side * w, h0, a, side * w, h0 + 3, d.bricks);
                        }
                    }
                    if (!partition) {
                        // une grille sur cinq est arrachee
                        final boolean gap = Math.floorMod(a, 5) == 2 && Math.floorMod(a / 5 + side, 2) == 0;
                        for (int h = 0; h < 4; h++) {
                            put(a, side * (B - 4), h0 + h, gap && h < 3 ? AIR : bars);
                        }
                        if (Math.floorMod(a, 5) == 3) {
                            put(a, side * (B - 1), h0, d.boneSlab);
                        }
                    }
                }
                // coursive et garde-corps
                put(a, side * (B - 5), 4, top(d.tileSlab));
                put(a, side * (B - 6), 4, top(d.tileSlab));
                put(a, side * (B - 6), 5, bars);
                if (partition) {
                    put(a, side * (B - 4), 3, d.lamp);
                    put(a, side * (B - 4), 8, d.lamp);
                }
            }
        }
        // escalier vers une coursive
        for (int k = 0; k < 5; k++) {
            final int a = A - 7 + k, s = B - 7;
            box(a, s, 0, a, s, k - 1, d.bricks);
            put(a, s, k, stair(ahead()));
        }
        put(A - 2, B - 7, 4, d.tiles);
        put(A - 2, B - 6, 5, AIR);
        // cage
        for (int a = -1; a <= 1; a++) {
            for (int s = -1; s <= 1; s++) {
                put(a, s, 4, d.grate);
                put(a, s, 8, d.grate);
                if (a != 0 || s != 0) {
                    box(a, s, 5, a, s, 7, bars);
                }
            }
        }
        put(0, 0, 5, Blocks.BONE_BLOCK.defaultBlockState());
        for (int h = 9; h < high; h++) {
            put(0, 0, h, Blocks.CHAIN.defaultBlockState());
        }
        disc(1.6, -1, d.grate);
        disc(1.6, -2, d.lamp);
    }

    /** Atelier : grande roue dentee brisee contre le mur, bras de grue, etablis. */
    private void workshop() {
        for (int s = -6; s <= 6; s++) {
            for (int h = 0; h <= 11; h++) {
                final double r = Math.hypot(s, h - 5), t = Math.atan2(h - 5, s);
                final boolean lost = t > 0.4 && t < 1.2;
                if (h >= high - 1 || lost && r > 2) {
                    continue;
                }
                if (r <= 1.5) {
                    put(A - 1, s, h, b("engraved_brass"));
                    put(A - 2, s, h, r < 0.5 ? d.crystal : AIR);
                } else if (r >= 3.6 && r <= 4.8 || r < 3.7 && (Math.abs(s) == 0 || h == 5)) {
                    put(A - 1, s, h, r > 3.6 ? d.log : axis(d.bone, h == 5 ? axisOf(false) : Direction.Axis.Y));
                } else if (r > 4.8 && r < 6 && Math.floorMod((int) Math.round(t * 8 / Math.PI), 2) == 0) {
                    put(A - 1, s, h, d.log);
                }
            }
        }
        // grue
        box(-3, -B + 4, 0, -3, -B + 4, 6, axis(b("mist_log"), Direction.Axis.Y));
        for (int s = -B + 4; s <= 2; s++) {
            put(-3, s, 6, axis(b("mist_log"), axisOf(false)));
        }
        for (int h = 3; h < 6; h++) {
            put(-3, 2, h, Blocks.CHAIN.defaultBlockState());
        }
        put(-3, 2, 2, b("brass_hull_plating"));
        box(-4, 1, 0, -2, 3, 0, d.grate);
        for (int a = -A + 4; a <= A - 5; a += 5) {
            for (int s : new int[]{B - 3, -B + 3}) {
                box(a, s, 0, a + 2, s, 0, d.planks);
                put(a, s, 1, a % 2 == 0 ? Blocks.LANTERN.defaultBlockState() : b("brass_hull_plating_slab"));
                put(a + 2, s, 1, a % 2 == 0 ? d.conduit : d.boneSlab);
            }
        }
        for (int a = -A + 3; a < A - 2; a++) {
            if (d.random.nextInt(5) > 0) {
                put(a, B - 1, 2, d.conduit);
            }
        }
    }

    /** Salle d'armes : cercle de combat en contrebas, mannequins, rateliers. */
    private void guard() {
        final double r = Math.min(A, B) - 4;
        disc(r, -1, d.tileSlab);
        disc(r, -2, d.tiles);
        disc(r - 1, -1, AIR);
        disc(r - 1, -2, d.gravel);
        disc(r - 1, -3, d.slate);
        disc(1.6, -2, d.chiseled);
        put(0, 0, -1, d.lamp);
        for (int i = 0; i < 8; i++) {
            final int x = (int) Math.round(mx + (r + 1.2) * Math.cos(i * Math.PI / 4 + 0.39)), z = (int) Math.round(mz + (r + 1.2) * Math.sin(i * Math.PI / 4 + 0.39));
            if (inside(x, z)) {
                d.fill(x, y, z, x, y + 3, z, d.pillar);
                plan.set(x, y + 4, z, d.lamp);
            }
        }
        for (int[] p : new int[][]{{3, 0}, {-2, 3}, {-2, -3}}) {
            put(p[0], p[1], -1, d.fence);
            put(p[0], p[1], 0, Blocks.HAY_BLOCK.defaultBlockState());
            put(p[0], p[1] + 1, 0, d.fence);
            put(p[0], p[1] - 1, 0, d.fence);
            put(p[0], p[1], 1, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, ahead().getOpposite()));
        }
        for (int s = -4; s <= 4; s += 2) {
            put(A - 1, s, 0, d.planks);
            put(A - 1, s, 1, d.fence);
            put(A - 1, s, 2, s % 4 == 0 ? d.cluster : d.brickWall);
            put(A - 1, s + 1, 0, d.planks);
        }
    }

    /** Forge : fourneau-tour dont la cheminee perce la voute, rigoles de braise, enclumes. */
    private void forge() {
        for (int h = 0; h <= high; h++) {
            final double r = h < 5 ? 3.6 : 3.6 - (h - 4) * 0.45;
            for (int a = -4; a <= 4; a++) {
                for (int s = -4; s <= 4; s++) {
                    final double e = Math.hypot(a, s);
                    if (e <= Math.max(1.6, r)) {
                        final boolean core = e < Math.max(1.6, r) - 1.1;
                        put(a, s, h, core ? h == 0 || h == 3 ? Blocks.MAGMA_BLOCK.defaultBlockState() : h < 4 ? d.crystalLight() : d.cobble
                                : h == 4 ? d.smooth : h % 3 == 0 ? d.cracked : d.cobble);
                    }
                }
            }
        }
        // quatre gueules rougeoyantes et leurs rigoles
        for (int i = 0; i < 4; i++) {
            final int da = i == 0 ? 1 : i == 1 ? -1 : 0, ds = i == 2 ? 1 : i == 3 ? -1 : 0;
            for (int k = 2; k <= 3; k++) {
                for (int h = 1; h <= 2; h++) {
                    put(da * k, ds * k, h, k == 2 ? d.lamp : Blocks.IRON_BARS.defaultBlockState());
                }
            }
            for (int k = 4; k <= 7; k++) {
                put(da * k, ds * k, -1, k % 2 == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : d.grate);
                put(da * k, ds * k, -2, d.lamp);
            }
        }
        for (int[] p : new int[][]{{5, 5}, {-5, 5}, {5, -5}, {-5, -5}}) {
            put(p[0], p[1], 0, p[0] > 0 ? Blocks.DAMAGED_ANVIL.defaultBlockState() : Blocks.SMITHING_TABLE.defaultBlockState());
            put(p[0], p[1] + (p[1] > 0 ? 1 : -1), 0, p[0] > 0 ? Blocks.CAULDRON.defaultBlockState() : d.planks);
        }
    }
}
