package fr.luc.therift.dimension.crystal;

import net.minecraft.core.BlockPos;

/**
 * Une aile du donjon, dessinee comme si elle partait vers le nord de la geode, puis tournee d'un quart de tour : z negatif s'eloigne de la geode,
 * x est le cote. Vestibule, salle d'apprentissage, grande salle, deux salles annexes et salle de la source.
 */
final class CrystalWing {
    /** Salles : x, z, rayon, cotes. */
    private static final double[] VESTIBULE = {0, -63, 6.5, 0}, LESSON = {27, -69, 11, 6}, ANNEX = {-27, -68, 10, 8}, GALLERY = {39, -101, 10.5, 6}, SOURCE = {-39, -100, 11, 0};
    static final int HALL_Z = -94, HALL_R = 23;

    private final CrystalBrush b;
    private final CrystalPlan plan;
    private final int turn, floor;
    private final String name;
    private final short color, other;

    /** {@code turn} quarts de tour horaires depuis le nord. */
    CrystalWing(CrystalBrush brush, String name, int turn, int floor, short color, short other) {
        this.b = brush;
        this.plan = brush.plan;
        this.name = name;
        this.turn = turn;
        this.floor = floor;
        this.color = color;
        this.other = other;
    }

    // ------------------------------------------------------------------ repere
    private double wx(double x, double z) {
        return turn == 0 ? x : turn == 1 ? -z : turn == 2 ? -x : z;
    }

    private double wz(double x, double z) {
        return turn == 0 ? z : turn == 1 ? x : turn == 2 ? -z : -x;
    }

    private void put(double x, double y, double z, short c) {
        b.put(wx(x, z), y, wz(x, z), c);
    }

    private void putOpen(double x, double y, double z, short c) {
        b.putOpen(wx(x, z), y, wz(x, z), c);
    }

    private boolean open(double x, int y, double z) {
        return b.open((int) Math.round(wx(x, z)), y, (int) Math.round(wz(x, z)));
    }

    private boolean way(double x, int y, double z) {
        return b.isWay((int) Math.round(wx(x, z)), y, (int) Math.round(wz(x, z)));
    }

    private void prism(double ax, double ay, double az, double bx, double by, double bz, double r, short c, double tip) {
        b.prism(wx(ax, az), ay, wz(ax, az), wx(bx, bz), by, wz(bx, bz), r, c, tip, true);
    }

    private double[] at(double x, double y, double z) {
        return new double[]{wx(x, z), y, wz(x, z)};
    }

    private boolean column(double x, double z, int h, short head) {
        return b.column(wx(x, z), floor, wz(x, z), h, head);
    }

    private String face(String local) {
        for (int i = 0; i < 4; i++) {
            if (CrystalBrush.FACES[i].equals(local)) {
                return CrystalBrush.FACES[(i + turn) % 4];
            }
        }
        throw new IllegalArgumentException(local);
    }

    private short stair(String local) {
        return CrystalBrush.b("smooth_crystal_dungeon_stone_stairs[facing=" + face(local) + ",half=bottom,shape=straight]");
    }

    private short trim(boolean alongX) {
        return alongX == (turn % 2 == 0) ? CrystalBrush.TRIM_X : CrystalBrush.TRIM_Z;
    }

    private short veil(short c, boolean alongX) {
        return CrystalBrush.b((c == CrystalBrush.CYAN ? "cyan" : "magenta") + "_light_veil[axis=" + (alongX == (turn % 2 == 0) ? "x" : "z") + "]");
    }

    static short glass(short c) {
        return CrystalBrush.b((c == CrystalBrush.CYAN ? "cyan" : c == CrystalBrush.MAGENTA ? "magenta" : "amber") + "_crystal_glass");
    }

    static short bridge(short c) {
        return CrystalBrush.b((c == CrystalBrush.CYAN ? "cyan" : c == CrystalBrush.MAGENTA ? "magenta" : "amber") + "_light_bridge");
    }

    private void place(String id, double x, double z) {
        plan.places.put(name + "_" + id, pos(x, floor, z));
    }

    private BlockPos pos(double x, int y, double z) {
        return new BlockPos((int) Math.round(wx(x, z)), y + 1, (int) Math.round(wz(x, z)));
    }

    private void stop(String id, String fr, String en, double x, double z, double lookX, double lookZ) {
        final double dx = wx(lookX, lookZ) - wx(x, z), dz = wz(lookX, lookZ) - wz(x, z);
        plan.stops.add(new CrystalPlan.Stop(name + "_" + id, fr, en, pos(x, floor, z), (float) Math.toDegrees(Math.atan2(-dx, dz))));
    }

    private void chest(double x, double z, String local) {
        put(x, floor + 1, z, CrystalBrush.b("minecraft:chest[facing=" + face(local) + "]"));
    }

    // ------------------------------------------------------------------ gros oeuvre
    void rooms() {
        room(VESTIBULE, 5, 10);
        room(LESSON, 6, 13);
        room(ANNEX, 6, 12);
        room(GALLERY, 6, 13);
        room(SOURCE, 5, 14);
        // grande salle : coupole basse et large, seize travees
        b.room(wx(0, HALL_Z), floor, wz(0, HALL_Z), HALL_R, 7, 18, 0, 0, CrystalBrush.MEDALLION);
        final double s = floor + 1;
        b.corridor(2.6, 6, at(0, s, -48), at(0, s, -58));
        b.corridor(3, 7, at(0, s, -68), at(0, s, -72.5));
        b.corridor(2, 5, at(5.5, s, -64), at(17.5, s, -68));
        b.corridor(2, 5, at(-5.5, s, -64), at(-18.5, s, -67));
        b.corridor(2, 5, at(21, s, -77), at(17.5, s, -81.5));
        b.corridor(2, 5, at(-21.5, s, -75), at(-17, s, -80.5));
        b.corridor(2, 5, at(21.5, s, -97), at(30.5, s, -99.5));
        b.corridor(2.4, 6, at(-21.5, s, -97), at(-29.5, s, -98.5));
        plan.gates.put(name + "_entrance", pos(0, floor, -56));
        plan.gates.put(name + "_hall", pos(0, floor, -70));
        plan.gates.put(name + "_source", pos(-26, floor, -98));
        for (double[] r : new double[][]{VESTIBULE, LESSON, ANNEX, GALLERY, SOURCE}) {
            aisle(r);
        }
    }

    private void room(double[] r, int wall, int h) {
        b.room(wx(r[0], r[1]), floor, wz(r[0], r[1]), r[2], wall, h, (int) r[3], Math.PI / 6, r == SOURCE ? CrystalBrush.INLAID : CrystalBrush.CHISELED);
    }

    /** Garde libre un passage devant chaque porte. */
    private void aisle(double[] r) {
        for (double a = 0; a < 2 * Math.PI; a += .02) {
            final double x = r[0] + (r[2] + 1) * Math.cos(a), z = r[1] + (r[2] + 1) * Math.sin(a);
            if (way(x, floor, z)) {
                b.keepDisc(wx(r[0] + (r[2] - 2) * Math.cos(a), r[1] + (r[2] - 2) * Math.sin(a)), floor, wz(r[0] + (r[2] - 2) * Math.cos(a), r[1] + (r[2] - 2) * Math.sin(a)), 1.6);
            }
        }
    }

    private String suffix() {
        return name.equals("cyan") ? "Voiles" : name.equals("magenta") ? "Miroirs" : "Reflets";
    }

    // ------------------------------------------------------------------ decor
    void furnish() {
        final double hx = wx(0, HALL_Z), hz = wz(0, HALL_Z);
        b.chandelier(wx(0, -63), wz(0, -63), floor + 5, 3, color);
        // colonnes engagees au mur de la grande salle, et cristaux au pied
        for (int i = 0; i < 16; i++) {
            final double a = (i + .5) / 16 * 2 * Math.PI;
            if (!b.isWay((int) Math.round(hx + 22 * Math.cos(a)), floor, (int) Math.round(hz + 22 * Math.sin(a)))) {
                b.column(hx + 21.4 * Math.cos(a), floor, hz + 21.4 * Math.sin(a), 6, CrystalBrush.LAMP);
            }
        }
        growth(0, HALL_Z, HALL_R, 46);
        lessonCommon();
        source();
        switch (name) {
            case "cyan" -> {
                veils();
                ringLesson();
                glassworks();
                stainedGlass();
            }
            case "magenta" -> {
                mirrors();
                mirrorLesson();
                brood();
                lenses();
            }
            default -> {
                ballroom();
                queenLesson();
                banquet();
                music();
            }
        }
        final String fr = suffix(), en = name.equals("cyan") ? "Veils" : name.equals("magenta") ? "Mirrors" : "Reflections";
        stop("vestibule", "Aile des " + fr + ", vestibule", "Wing of " + en + ", vestibule", 0, -60, 0, -94);
        stop("lesson", "Aile des " + fr + ", salle d'apprentissage", "Wing of " + en + ", lesson room", 19, -69, 27, -69);
        stop("hall", "Grande salle des " + fr, "Hall of " + en, 0, -75, 0, -94);
        stop("annex", name.equals("cyan") ? "Atelier des verriers" : name.equals("magenta") ? "Couveuse des essaims" : "Salle du banquet",
                name.equals("cyan") ? "Glassworks" : name.equals("magenta") ? "Swarm Brood" : "Banquet Room", -19.5, -68, -27, -68);
        stop("gallery", name.equals("cyan") ? "Galerie des vitraux" : name.equals("magenta") ? "Cabinet des lentilles" : "Salon de musique",
                name.equals("cyan") ? "Stained Glass Gallery" : name.equals("magenta") ? "Lens Cabinet" : "Music Room", 33, -97.5, 39, -103);
        stop("source", "Source " + (name.equals("amber") ? "ambre" : name), "The " + name + " source", -30.5, -98.5, -39, -100);
    }

    /** Cristaux qui percent le haut des murs et la coupole, jamais au-dessus d'une porte ni a hauteur d'homme. */
    private void growth(double cx, double cz, double r, int count) {
        for (int i = 0; i < count; i++) {
            final double a = b.random.nextDouble() * 2 * Math.PI, k = 8 + b.random.nextDouble() * 6, q = r * Math.sqrt(Math.max(.1, 1 - Math.pow((k - 7) / 11, 2)));
            final double x = cx + q * Math.cos(a), z = cz + q * Math.sin(a), l = 3 + b.random.nextDouble() * 5;
            prism(x + 2.2 * Math.cos(a), floor + k + 1, z + 2.2 * Math.sin(a), x - l * Math.cos(a), floor + k - l * .5, z - l * Math.sin(a), 1.1 + b.random.nextDouble() * .8, i % 6 == 0 ? CrystalBrush.VIOLET : color, .7);
        }
    }

    private void lessonCommon() {
        b.chandelier(wx(27, -69), wz(27, -69), floor + 6, 4, color);
        for (int i = 0; i < 6; i++) {
            final double a = Math.PI / 6 + i * Math.PI / 3;
            column(27 + 8.3 * Math.cos(a), -69 + 8.3 * Math.sin(a), 5, CrystalBrush.LAMP);
        }
    }

    /** Salle de la source : le grand cristal de l'aile sur son estrade, entoure de prismes et de deux coffres. */
    private void source() {
        final double x = SOURCE[0], z = SOURCE[1];
        dais(x, z, 4.6, 2);
        for (int i = 0; i < 6; i++) {
            final double a = i * Math.PI / 3 + .3;
            prism(x + 2.6 * Math.cos(a), floor + 2, z + 2.6 * Math.sin(a), x + 3.6 * Math.cos(a), floor + 5 + i % 3, z + 3.6 * Math.sin(a), .8, i % 2 == 0 ? CrystalBrush.VIOLET : color, .6);
        }
        prism(x, floor + 2, z, x, floor + 12, z, 1.9, color, .55);
        for (int i = 0; i < 10; i++) {
            final double a = i * Math.PI / 5;
            column(x + 8.6 * Math.cos(a), z + 8.6 * Math.sin(a), 5, i % 2 == 0 ? CrystalBrush.LAMP : color);
        }
        chest(x - 3, z - 7, "south");
        chest(x + 3, z - 7, "south");
        place("source", x, z);
        for (int i = 0; i < 26; i++) {
            final double a = b.random.nextDouble() * 2 * Math.PI, r = 5.5 + b.random.nextDouble() * 4.5;
            if (open(x + r * Math.cos(a), floor + 1, z + r * Math.sin(a)) && !open(x + r * Math.cos(a), floor, z + r * Math.sin(a))) {
                putOpen(x + r * Math.cos(a), floor + 1, z + r * Math.sin(a), CrystalBrush.cluster(color));
            }
        }
    }

    /** Estrade ronde a {@code steps} marches de demi-dalles. */
    private void dais(double x, double z, double r, int steps) {
        for (int i = 0; i < steps; i++) {
            disc(x, z, r - i, floor + 1 + i, CrystalBrush.SMOOTH);
            circle(x, z, r - i, .55, floor + 1 + i, CrystalBrush.SLAB);
        }
    }

    private void disc(double cx, double cz, double r, int y, short c) {
        for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
            for (int z = (int) (cz - r - 1); z <= cz + r + 1; z++) {
                if (Math.hypot(x - cx, z - cz) <= r && open(x, y, z)) {
                    put(x, y, z, c);
                }
            }
        }
    }

    private void circle(double cx, double cz, double r, double w, int y, short c) {
        for (int x = (int) (cx - r - 2); x <= cx + r + 2; x++) {
            for (int z = (int) (cz - r - 2); z <= cz + r + 2; z++) {
                if (Math.abs(Math.hypot(x - cx, z - cz) - r) <= w) {
                    put(x, y, z, c);
                }
            }
        }
    }

    // ------------------------------------------------------------------ aile cyan : les Voiles
    /** Deux enceintes de verre colore, coupees par des voiles de lumiere ; un cristal eteint au centre. */
    private void veils() {
        final double[][] outer = {{.05, 1.35, 0}, {1.85, 3.15, 1}, {3.55, 4.55, 0}, {4.95, 6.15, 1}}, inner = {{.4, 2.2, 1}, {2.6, 4.4, 0}, {4.8, 6.3, 1}};
        for (int w = 0; w < 2; w++) {
            final double r = w == 0 ? 16.5 : 9.5;
            final double[][] walls = w == 0 ? outer : inner;
            for (int i = 0; i < walls.length; i++) {
                final double[] a = walls[i];
                final short c = a[2] == 0 ? other : color;
                wallArc(r, a[0], a[1], glass(c));
                for (int e = 0; e < 2; e++) {
                    final double x = r * Math.cos(a[e]), z = HALL_Z + r * Math.sin(a[e]);
                    for (int y = 1; y <= 8; y++) {
                        put(x, floor + y, z, y == 1 ? CrystalBrush.BASE : y == 7 ? CrystalBrush.CAPITAL : y == 8 ? CrystalBrush.LAMP : CrystalBrush.PILLAR);
                    }
                }
                final double next = walls[(i + 1) % walls.length][0] + (i + 1 == walls.length ? 2 * Math.PI : 0);
                veilArc(r, a[1], next, i % 2 == 0 ? color : other);
            }
        }
        dais(0, HALL_Z, 4, 2);
        prism(0, floor + 2, HALL_Z, 0, floor + 10, HALL_Z, 1.9, CrystalBrush.DULL, .6);
        place("heart", 0, HALL_Z);
    }

    private void wallArc(double r, double a0, double a1, short c) {
        for (double a = a0; a <= a1; a += .3 / r) {
            final double x = r * Math.cos(a), z = HALL_Z + r * Math.sin(a);
            put(x, floor, z, CrystalBrush.TILES);
            for (int y = 1; y <= 5; y++) {
                put(x, floor + y, z, c);
            }
            put(x, floor + 6, z, CrystalBrush.SILVER);
        }
    }

    /** Rideau de lumiere sous un linteau d'argent, entre deux piliers. */
    private void veilArc(double r, double a0, double a1, short c) {
        final double m = (a0 + a1) / 2;
        final boolean alongX = Math.abs(Math.sin(m)) > Math.abs(Math.cos(m));
        for (double a = a0; a <= a1; a += .3 / r) {
            final double x = r * Math.cos(a), z = HALL_Z + r * Math.sin(a);
            if (open(x, floor + 6, z)) {
                put(x, floor + 6, z, CrystalBrush.SILVER);
            }
            for (int y = 1; y <= 5; y++) {
                if (open(x, floor + y, z)) {
                    put(x, floor + y, z, veil(c, alongX));
                }
            }
            put(x, floor, z, CrystalBrush.SILVER);
        }
    }

    /** Une statue au fond, trois arcs au sol ou passeront les anneaux, et des ecrans pour s'abriter. */
    private void ringLesson() {
        statue(27, -77, "south", 1);
        for (int i = 0; i < 3; i++) {
            for (double a = .35; a < Math.PI - .35; a += .05) {
                final double r = 4 + i * 3.2;
                if (!open(27 + r * Math.cos(a), floor, -77 + r * Math.sin(a)) && open(27 + r * Math.cos(a), floor + 1, -77 + r * Math.sin(a))) {
                    put(27 + r * Math.cos(a), floor, -77 + r * Math.sin(a), i % 2 == 0 ? CrystalBrush.CYAN : CrystalBrush.MAGENTA);
                }
            }
        }
        place("statue", 27, -76);
    }

    /** Atelier des verriers : deux fours, un etabli, des plaques de verre rangees contre le mur. */
    private void glassworks() {
        for (int s = -1; s <= 1; s += 2) {
            final double x = -27 + s * 4.5, z = -75.2;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int y = 1; y <= 5 - Math.abs(dx); y++) {
                        put(x + dx, floor + y, z + dz, Math.abs(dx) == 2 || y == 5 - Math.abs(dx) ? CrystalBrush.SMOOTH : CrystalBrush.BRICK);
                    }
                }
            }
            for (int dx = -1; dx <= 1; dx++) {
                put(x + dx, floor + 2, z + 1, dx == 0 ? CrystalBrush.AIR : CrystalBrush.SILVER);
                put(x + dx, floor + 3, z + 1, CrystalBrush.SILVER);
            }
            put(x, floor + 2, z, CrystalBrush.AMBER);
            put(x, floor + 6, z, CrystalBrush.WALL);
            put(x, floor + 7, z, CrystalBrush.WALL);
        }
        for (int i = -2; i <= 2; i++) {
            putOpen(-27 + i, floor + 1, -68, Math.abs(i) == 2 ? CrystalBrush.SMOOTH : CrystalBrush.TOP_SLAB);
        }
        putOpen(-27, floor + 2, -68, CrystalBrush.b("cyan_crystal_cluster[facing=up]"));
        putOpen(-25, floor + 2, -68, CrystalBrush.b("rift_crystal_block"));
        for (int i = 0; i < 6; i++) {
            final double z = -72.5 + i * 1.8;
            for (int y = 1; y <= 2 + i % 2; y++) {
                putOpen(-34.5, floor + y, z, i % 2 == 0 ? glass(i % 4 == 0 ? CrystalBrush.CYAN : CrystalBrush.MAGENTA) : glass(CrystalBrush.AMBER));
            }
        }
        chest(-27, -61, "north");
        b.chandelier(wx(-27, -68), wz(-27, -68), floor + 6, 4, color);
    }

    /** Galerie : six grandes verrieres eclairees par derriere, un banc devant chacune. */
    private void stainedGlass() {
        final short[] c = {CrystalBrush.CYAN, CrystalBrush.MAGENTA, CrystalBrush.AMBER};
        for (int i = 0; i < 6; i++) {
            final double a = Math.PI / 6 + (i + .5) * Math.PI / 3, nx = Math.cos(a), nz = Math.sin(a), q = 9.1;
            if (way(39 + 9 * nx, floor, -101 + 9 * nz) || way(39 + 11 * nx, floor, -101 + 11 * nz)) {
                continue;
            }
            for (double t = -2.6; t <= 2.6; t += .4) {
                for (int y = 2; y <= 8; y++) {
                    final double x = 39 + (q + .9) * nx - t * nz, z = -101 + (q + .9) * nz + t * nx;
                    if (y - 5.4 > Math.sqrt(Math.max(0, 7 - t * t))) {
                        continue;
                    }
                    put(x + nx * 1.3, floor + y, z + nz * 1.3, y % 3 == 2 && Math.abs(t) < 1.2 ? CrystalBrush.LAMP : CrystalBrush.WHITE);
                    put(x, floor + y, z, Math.abs(t) > 2.1 || y == 2 ? CrystalBrush.SILVER : glass(c[(int) (Math.abs(t) * .9 + Math.abs(y - 5) * .8 + i) % 3]));
                }
            }
            for (double t = -1; t <= 1; t += .5) {
                putOpen(39 + 6 * nx - t * nz, floor + 1, -101 + 6 * nz + t * nx, CrystalBrush.SLAB);
            }
        }
        dais(39, -101, 2, 1);
        prism(39, floor + 1, -101, 39.6, floor + 7, -100.6, 1.1, CrystalBrush.WHITE, .6);
    }

    // ------------------------------------------------------------------ aile magenta : les Miroirs
    /** Un gouffre au fond de cristal coupe la salle ; un rayon passera de miroir en miroir pour tendre le pont. */
    private void mirrors() {
        final double hx = wx(0, HALL_Z), hz = wz(0, HALL_Z);
        for (int x = -11; x <= 11; x++) {
            for (int z = -20; z <= 20; z++) {
                final double q = Math.abs(x + 2 * Math.sin(z / 6.0)) - 5.2 - 1.1 * b.noise(z, x, 5, 3);
                if (Math.hypot(x, z) > 20.5 || Math.abs(z) > 15 || q > 0) {
                    if (q < 1.8 && Math.abs(z) < 17) {
                        put(x, floor, HALL_Z + z, CrystalBrush.TILES);
                        for (int y = -1; y >= -10; y--) { // parois du gouffre
                            put(x, floor + y, HALL_Z + z, y == -1 ? CrystalBrush.SILVER : y == -5 ? CrystalBrush.PANEL : y < -7 ? CrystalBrush.SHELL : b.brick(x, y, z));
                        }
                    }
                    continue;
                }
                for (int y = 0; y >= -9; y--) {
                    put(x, floor + y, HALL_Z + z, CrystalBrush.AIR);
                }
                put(x, floor - 10, HALL_Z + z, b.random.nextInt(3) > 0 ? CrystalBrush.MAGENTA : CrystalBrush.SHELL);
                put(x, floor - 11, HALL_Z + z, CrystalBrush.SHELL);
            }
        }
        for (int i = 0; i < 26; i++) {
            final double z = b.random.nextDouble() * 28 - 14, x = b.random.nextDouble() * 8 - 4 - 2 * Math.sin(z / 6);
            prism(x, floor - 11, HALL_Z + z, x + b.random.nextDouble() * 2 - 1, floor - 8 + b.random.nextDouble() * 4, HALL_Z + z, 1, i % 5 == 0 ? CrystalBrush.VIOLET : CrystalBrush.MAGENTA, .6);
        }
        // pont de lumiere au milieu ; deux passerelles de pierre etroites aux bouts du gouffre
        for (int x = -9; x <= 9; x++) {
            for (int z = -1; z <= 1; z++) {
                if (open(x, floor, HALL_Z + z)) {
                    put(x, floor, HALL_Z + z, bridge(CrystalBrush.MAGENTA));
                }
            }
        }
        // les miroirs regardent le milieu entre leurs deux voisins
        final double[][] path = {{-19, 11}, {-12, -11}, {12, -9}, {12, 10}, {-11, 4}, {19, -11}};
        for (int i = 1; i < 5; i++) {
            final double ax = path[i - 1][0] - path[i][0], az = path[i - 1][1] - path[i][1], cx = path[i + 1][0] - path[i][0], cz = path[i + 1][1] - path[i][1];
            final double al = Math.hypot(ax, az), cl = Math.hypot(cx, cz);
            mirror(path[i][0], HALL_Z + path[i][1], ax / al + cx / cl, az / al + cz / cl);
            place("mirror_" + i, path[i][0], HALL_Z + path[i][1]);
        }
        emitter(-19, HALL_Z + 11);
        emitter(19, HALL_Z - 11);
        place("beam", -19, HALL_Z + 11);
        place("target", 19, HALL_Z - 11);
        b.chandelier(hx, hz, floor + 12, 3, color);
    }

    /** Miroir rond de six blocs dans un cadre d'argent, sur un pied. */
    private void mirror(double x, double z, double nx, double nz) {
        final double l = Math.hypot(nx, nz), ux = -nz / l, uz = nx / l;
        for (double q = -3.2; q <= 3.2; q += .3) {
            for (double v = -3.2; v <= 3.2; v += .3) {
                final double r = Math.hypot(q, v);
                if (r < 3.2) {
                    put(x + ux * q, floor + 5 + v, z + uz * q, r > 2.3 ? CrystalBrush.SILVER : CrystalBrush.MIRROR);
                }
            }
        }
        put(x, floor + 1, z, CrystalBrush.BASE);
        put(x, floor + 2, z, CrystalBrush.CAPITAL);
        put(x + ux * 3.6, floor + 5, z + uz * 3.6, CrystalBrush.LAMP);
        put(x - ux * 3.6, floor + 5, z - uz * 3.6, CrystalBrush.LAMP);
        put(x, floor + 9, z, CrystalBrush.LAMP);
    }

    /** Lanterne d'ou part le rayon, ou cristal qui le recoit. */
    private void emitter(double x, double z) {
        for (int y = 1; y <= 3; y++) {
            put(x, floor + y, z, y == 1 ? CrystalBrush.BASE : y == 2 ? CrystalBrush.PILLAR : CrystalBrush.CAPITAL);
        }
        put(x, floor + 4, z, CrystalBrush.MAGENTA);
        put(x, floor + 5, z, CrystalBrush.MAGENTA);
        put(x, floor + 6, z, CrystalBrush.SILVER);
        put(x, floor + 7, z, CrystalBrush.cluster(CrystalBrush.MAGENTA));
    }

    private void mirrorLesson() {
        mirror(20.5, -74, 1, .55);
        mirror(33.5, -74, -1, .55);
        mirror(27, -62.5, 0, -1);
        dais(27, -70.5, 2.6, 1);
        prism(27, floor + 1, -70.5, 27, floor + 7, -70.5, 1.8, CrystalBrush.DULL, .5);
        place("cocoon", 27, -70.5);
    }

    /** Couveuse : une salle reprise par la geode, avec des nids en demi-cristaux. */
    private void brood() {
        for (int i = 0; i < 7; i++) {
            final double a = i * 2 * Math.PI / 7 + .5, r = 6.2, x = -27 + r * Math.cos(a), z = -68 + r * Math.sin(a);
            if (way(x, floor, z) || way(x + 2, floor, z) || way(x - 2, floor, z) || way(x, floor, z + 2) || way(x, floor, z - 2)) {
                continue;
            }
            for (int k = 0; k < 6; k++) {
                final double t = k * Math.PI / 3;
                prism(x + Math.cos(t), floor, z + Math.sin(t), x + 2.1 * Math.cos(t), floor + 2.5 + (k + i) % 3, z + 2.1 * Math.sin(t), .7, k % 3 == 0 ? CrystalBrush.VIOLET : CrystalBrush.MAGENTA, .7);
            }
            put(x, floor, z, CrystalBrush.b("budding_magenta_crystal"));
            putOpen(x, floor + 1, z, CrystalBrush.cluster(CrystalBrush.MAGENTA));
        }
        growthSmall(-27, -68, 10, 26);
        chest(-27, -61, "north");
    }

    private void growthSmall(double cx, double cz, double r, int n) {
        for (int i = 0; i < n; i++) {
            final double a = b.random.nextDouble() * 2 * Math.PI, k = 6 + b.random.nextDouble() * 4, q = r * Math.sqrt(1 - Math.pow((k - 6) / 6, 2));
            prism(cx + (q + 2) * Math.cos(a), floor + k + 1, cz + (q + 2) * Math.sin(a), cx + (q - 2.5) * Math.cos(a), floor + k - 1.5, cz + (q - 2.5) * Math.sin(a), 1, i % 4 == 0 ? CrystalBrush.VIOLET : color, .7);
        }
    }

    /** Cabinet : une grande lunette de trois anneaux et ses verres, tournee vers la voute. */
    private void lenses() {
        dais(39, -101, 4, 1);
        for (int i = 0; i < 3; i++) {
            final double r = 3.4 - i * .7, y = floor + 4 + i * 2.2, z = -101 - 1.5 + i * 1.6;
            for (double a = 0; a < 2 * Math.PI; a += .1) {
                for (double q = r; q >= 0; q -= .4) {
                    put(39 + q * Math.cos(a), y + q * Math.sin(a) * .7, z - q * Math.sin(a) * .7, q > r - .7 ? CrystalBrush.SILVER : glass(CrystalBrush.MAGENTA));
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 2; y <= 9; y++) {
                put(39 + s * 4, floor + y, -101, y == 2 ? CrystalBrush.BASE : y == 9 ? CrystalBrush.LAMP : CrystalBrush.PILLAR);
            }
            put(39 + s * 4, floor + 1, -101, CrystalBrush.SMOOTH);
            put(39 + s * 3, floor + 6, -101, trim(true));
            put(39 + s * 3, floor + 4, -102, trim(true));
        }
        for (int i = 0; i < 12; i++) {
            final double a = i * Math.PI / 6 + .26;
            putOpen(39 + 8 * Math.cos(a), floor + 1, -101 + 8 * Math.sin(a), i % 3 == 0 ? CrystalBrush.SILVER : CrystalBrush.TOP_SLAB);
            if (i % 3 == 0) {
                putOpen(39 + 8 * Math.cos(a), floor + 2, -101 + 8 * Math.sin(a), CrystalBrush.LAMP);
            }
        }
        chest(43, -109, "south");
    }

    // ------------------------------------------------------------------ aile ambre : les Reflets
    /** Salle de bal coupee en deux par une glace ; les deux moities se repondent, sauf quelques obstacles. */
    private void ballroom() {
        final int zc = HALL_Z;
        for (int i = 0; i < 7; i++) {
            final double a = Math.PI * (i + .5) / 7;
            for (int s = -1; s <= 1; s += 2) {
                final double x = 14.5 * Math.cos(a), z = zc + s * 14.5 * Math.sin(a);
                if (Math.abs(x) > 3) {
                    column(x, z, 8, CrystalBrush.LAMP);
                }
            }
        }
        for (int x = -22; x <= 22; x++) {
            // la glace s'arrete avant les murs : on passe d'une moitie a l'autre par les cotes
            final boolean pass = Math.abs(x) > 18;
            for (int y = 1; y <= 17; y++) {
                if (!open(x, floor + y, zc)) {
                    continue;
                }
                final boolean frame = Math.abs(x) % 6 == 0 && !pass || y == 13;
                put(x, floor + y, zc, pass && y < 5 ? CrystalBrush.AIR : pass && y == 5 || frame ? y == 13 || y == 5 ? trim(true) : CrystalBrush.TRIM
                        : y > 13 ? glass(CrystalBrush.AMBER) : Math.abs(x) == 18 ? CrystalBrush.TRIM : CrystalBrush.GLASS);
            }
            put(x, floor, zc, CrystalBrush.SILVER);
        }
        // dalles a allumer, en miroir, et obstacles differents de chaque cote
        final int[][] plates = {{-9, 7}, {0, 10}, {9, 6}};
        for (int[] p : plates) {
            for (int s = -1; s <= 1; s += 2) {
                for (int i = -1; i <= 1; i++) {
                    for (int j = -1; j <= 1; j++) {
                        put(p[0] + i, floor, zc + s * p[1] + j, i == 0 && j == 0 ? CrystalBrush.AMBER : CrystalBrush.SILVER);
                    }
                }
            }
        }
        for (int i = -4; i <= 2; i++) {
            putOpen(i + 7, floor + 1, zc - 9, CrystalBrush.DULL);
            putOpen(i + 7, floor + 2, zc - 9, i % 2 == 0 ? CrystalBrush.DULL : CrystalBrush.SLAB);
        }
        for (int j = 0; j < 4; j++) {
            putOpen(-5, floor + 1, zc - 4 - j, CrystalBrush.DULL);
            putOpen(-5, floor + 2, zc - 4 - j, j % 2 == 0 ? CrystalBrush.DULL : CrystalBrush.SLAB);
        }
        dancers(-12, zc + 4);
        dancers(5, zc + 12);
        dancers(-12, zc - 4);
        dancers(5, zc - 13);
        b.chandelier(wx(-7, zc + 8), wz(-7, zc + 8), floor + 8, 4, color);
        b.chandelier(wx(7, zc + 8), wz(7, zc + 8), floor + 8, 4, color);
        b.chandelier(wx(-7, zc - 8), wz(-7, zc - 8), floor + 8, 4, color);
        b.chandelier(wx(7, zc - 8), wz(7, zc - 8), floor + 8, 4, color);
        place("double", 0, zc - 5);
    }

    /** Couple de danseurs fige dans le cristal. */
    private void dancers(double x, double z) {
        if (way(x, floor, z) || way(x + 2, floor, z)) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            final double dx = x + i * 2;
            putOpen(dx, floor + 1, z, CrystalBrush.DULL);
            putOpen(dx, floor + 2, z, i == 0 ? CrystalBrush.DULL : CrystalBrush.AMBER);
            putOpen(dx, floor + 3, z, CrystalBrush.WALL);
            putOpen(dx, floor + 4, z, CrystalBrush.SMOOTH);
        }
        putOpen(x + 1, floor + 3, z, CrystalBrush.WALL);
    }

    private void queenLesson() {
        for (int i = 0; i < 4; i++) {
            final double a = -Math.PI + .45 + i * (Math.PI - .9) / 3, x = 27 + 7.6 * Math.cos(a), z = -68 + 7.6 * Math.sin(a);
            statue(x, z, "south", i == 2 ? -1 : 1);
            place("statue_" + (i + 1), x, z + 2);
        }
    }

    /** Longue table servie, chaises des deux cotes, buffet au fond. */
    private void banquet() {
        for (int x = -33; x <= -21; x++) {
            final boolean leg = (x + 33) % 4 == 0;
            for (int z = -71; z <= -70; z++) {
                putOpen(x, floor + 1, z, leg ? CrystalBrush.SMOOTH : CrystalBrush.TOP_SLAB);
                if (leg) {
                    putOpen(x, floor + 2, z, z == -71 ? CrystalBrush.b("magenta_crystal_cluster[facing=up]") : CrystalBrush.LAMP);
                }
            }
            if (!leg) {
                putOpen(x, floor + 1, -73, stair("north"));
                putOpen(x, floor + 1, -68, stair("south"));
            }
        }
        b.chandelier(wx(-30, -70.5), wz(-30, -70.5), floor + 6, 3, color);
        b.chandelier(wx(-24, -70.5), wz(-24, -70.5), floor + 6, 3, color);
        chest(-29, -76, "south");
        for (int i = 0; i < 8; i++) {
            final double a = i * Math.PI / 4 + .1;
            column(-27 + 8 * Math.cos(a), -68 + 8 * Math.sin(a), 5, CrystalBrush.LAMP);
        }
    }

    /** Grand orgue de cristal contre le mur du fond, gradins devant. */
    private void music() {
        for (int i = -6; i <= 6; i++) {
            final double z = -109 + Math.abs(i) * .35, l = 9 - Math.abs(i) * .8 + (i % 2 == 0 ? 1 : 0);
            for (int y = 1; y <= 2; y++) {
                put(39 + i, floor + y, z + 1, y == 1 ? CrystalBrush.SMOOTH : CrystalBrush.SILVER);
                put(39 + i, floor + y, z, CrystalBrush.SMOOTH);
            }
            for (int y = 3; y <= l; y++) {
                if (open(39 + i, floor + y, z)) {
                    put(39 + i, floor + y, z, y > l - 1 ? CrystalBrush.WHITE : i % 2 == 0 ? CrystalBrush.AMBER : CrystalBrush.VIOLET);
                }
            }
        }
        for (int i = -1; i <= 1; i++) {
            putOpen(39 + i, floor + 1, -106.5, CrystalBrush.TOP_SLAB);
        }
        putOpen(39, floor + 1, -104.5, stair("south"));
        for (int row = 0; row < 2; row++) {
            for (double a = .5; a < Math.PI - .5; a += .1) {
                final double r = 4.5 + row * 2.4;
                putOpen(39 + r * Math.cos(a), floor + 1, -103 + r * Math.sin(a), CrystalBrush.SLAB);
            }
        }
        b.chandelier(wx(39, -99), wz(39, -99), floor + 6, 4, color);
    }

    /** Statue de la Reine, sept blocs : robe en prisme, buste, couronne et sceptre ({@code hand} : cote du sceptre). */
    private void statue(double x, double z, String facing, int hand) {
        CrystalDungeon.queen(b, wx(x, z), floor, wz(x, z), face(facing), hand, color);
    }
}
