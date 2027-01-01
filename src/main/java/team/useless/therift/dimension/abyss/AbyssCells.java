package team.useless.therift.dimension.abyss;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cells of the abyss dungeon, without any Minecraft class: each block is a string ("therift:abyss_moss", "...[facing=north]"). The
 * drawing can thus be computed, checked and rendered as an image outside the game ({@code tools/abyss}).
 */
public class AbyssCells {
    public static final int MIN_X = -235;
    public static final int MIN_Y = 0;
    public static final int MIN_Z = -205;
    public static final int SIZE_X = 470;
    public static final int SIZE_Y = 180;
    public static final int SIZE_Z = 410;

    /** Cell the dungeon does not touch. */
    static final int NONE = 0;
    static final int AIR = 1;

    /**
     * Visiting point: the visitor's feet, and direction of the look in degrees (as in Minecraft: 0 = south, 90 = west).
     */
    record Spot(String id, String fr, String en, int x, int y, int z, float yaw) {
    }

    private final short[] cells = new short[SIZE_X * SIZE_Y * SIZE_Z];
    private final List<String> palette = new ArrayList<>(List.of("", "minecraft:air"));
    private final Map<String, Integer> ids = new HashMap<>(Map.of("", 0, "minecraft:air", 1));
    final Map<Long, String> chestCells = new LinkedHashMap<>();
    final List<Spot> spots = new ArrayList<>();
    /** Where each captive of the prison stands ({@code id} = resident of the town). */
    final List<Spot> held = new ArrayList<>();

    static boolean in(int x, int y, int z) {
        return x >= MIN_X && x < MIN_X + SIZE_X && z >= MIN_Z && z < MIN_Z + SIZE_Z && y >= MIN_Y && y < MIN_Y + SIZE_Y;
    }

    private static int at(int x, int y, int z) {
        return ((y - MIN_Y) * SIZE_Z + z - MIN_Z) * SIZE_X + x - MIN_X;
    }

    static long key(int x, int y, int z) {
        return (long) at(x, y, z);
    }

    static int[] unkey(long key) {
        final int k = (int) key;
        return new int[] {k % SIZE_X + MIN_X, k / SIZE_X / SIZE_Z + MIN_Y, k / SIZE_X % SIZE_Z + MIN_Z};
    }

    int cell(int x, int y, int z) {
        return in(x, y, z) ? cells[at(x, y, z)] : NONE;
    }

    void cell(int x, int y, int z, int id) {
        if (in(x, y, z)) {
            cells[at(x, y, z)] = (short) id;
        }
    }

    int id(String block) {
        return ids.computeIfAbsent(block, b -> {
            palette.add(b.contains(":") ? b : "therift:" + b);
            return palette.size() - 1;
        });
    }

    String name(int id) {
        return palette.get(id);
    }

    /** Name of the block without namespace or state. */
    String base(int id) {
        final String s = palette.get(id);
        final int colon = s.indexOf(':');
        final int open = s.indexOf('[');
        return s.substring(colon + 1, open < 0 ? s.length() : open);
    }

    int paletteSize() {
        return palette.size();
    }

    short[] raw() {
        return cells;
    }

    /** Blocks that do not fill their cell: neither a support for walls nor an obstacle to light. */
    private static final String[] THIN = {"_slab", "_stairs", "_wall", "_fence", "_pane", "_carpet", "_cluster", "tendrils", "roots", "fern", "bulb", "_flower",
            "_grass", "sprouts", "_veil", "rift_depth", "rift_edge", "walkway", "water", "vat_liquid", "lichen", "chest", "castaway_", "chart_rack", "ship_wheel", "sawmill_blade", "sawdust", "drying_herbs", "canvas_rug", "lantern", "ivy", "_layer", "lectern", "glass", "bush",
            "_mushroom", "bars", "chain", "barrier", "grille", "wheel", "valve", "kelp", "candle", "generator", "door", "giant_shell"};
    private byte[] solid = new byte[0];

    /** 0 = air or a passable block, 1 = full cube, 2 = thin block. */
    int kind(int id) {
        if (id >= solid.length) {
            final int from = solid.length;
            solid = Arrays.copyOf(solid, palette.size() + 64);
            for (int i = from; i < solid.length; i++) {
                solid[i] = -1;
            }
        }
        if (solid[id] < 0) {
            byte k = (byte) (id <= AIR ? 0 : 1);
            if (k == 1) {
                final String b = base(id);
                for (String t : THIN) {
                    if (b.endsWith(t) || b.contains(t) && !t.startsWith("_")) {
                        k = 2;
                    }
                }
                if (b.endsWith("_coral") || b.equals("healing_crystal")) {
                    k = 2;
                }
            }
            solid[id] = k;
        }
        return solid[id];
    }

    boolean full(int x, int y, int z) {
        return kind(cell(x, y, z)) == 1;
    }

    boolean air(int x, int y, int z) {
        return cell(x, y, z) == AIR;
    }

    boolean open(int x, int y, int z) {
        return cell(x, y, z) <= AIR;
    }

    /** Light emitted by a block. */
    int light(int id) {
        if (id <= AIR) {
            return 0;
        }
        final String b = base(id);
        if (b.endsWith("dungeon_lamp") || b.equals("rift_lantern") || b.equals("glowstone")) {
            return 15;
        }
        return switch (b) {
            case "rift_edge" -> 14;
            case "rift_binding" -> 13;
            case "abyss_eye_iris_light" -> 12;
            case "rift_depth" -> 11;
            case "abyss_eye_white", "abyss_eye_iris" -> 10;
            case "castaway_lamp" -> 14;
            case "gaze_walkway" -> 9;
            case "abyss_nerve", "pale_lichen" -> 7;
            case "abyss_eyelid_rim", "crimson_pulse_mushroom_block", "medium_rift_crystal_cluster" -> 4;
            case "large_rift_crystal_cluster", "cyan_crystal_cluster", "magenta_crystal_cluster" -> 5;
            default -> 0;
        };
    }
}
