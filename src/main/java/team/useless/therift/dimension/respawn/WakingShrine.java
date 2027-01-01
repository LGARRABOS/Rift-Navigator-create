package team.useless.therift.dimension.respawn;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.dungeon.DungeonSite;
import team.useless.therift.dimension.reef.ReefSite;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import org.jetbrains.annotations.Nullable;

/**
 * Small place built around a respawn stone (asked by the team, 28 December 2026: they seemed dropped in the middle of nowhere): alcove in a wall,
 * belvedere of the shaft, kiosk of the reefs, corner of the refuge. Placed by the game with the stone, so also in an already explored world
 * or after a {@code rebuild}; nothing is in the dungeon plans or the island tiles.
 * <p> {@code blocks}: wanted state of each cell; {@code gentle}: replaces only empty space (refuge, where players settle).
 */
public record WakingShrine(BlockPos stone, Map<BlockPos, BlockState> blocks, boolean gentle) {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Materials of an alcove. */
    private record Style(String pillar, String base, String step, String wall, String lintel, String key, String lamp) {
    }

    private static final Style FOREST = new Style("forest_dungeon_pillar", "chiseled_forest_dungeon_bricks", "smooth_forest_dungeon_stone",
            "forest_dungeon_bricks", "forest_dungeon_tile", "chiseled_forest_dungeon_bricks", "forest_dungeon_lamp");
    private static final Style REEF = new Style("reef_dungeon_pillar", "chiseled_reef_dungeon_bricks", "smooth_reef_dungeon_stone",
            "reef_dungeon_bricks", "reef_dungeon_tile", "reef_bronze", "reef_dungeon_lamp");

    // ------------------------------------------------------------------ places

    /**
     * Alcove in a wall of the petrified forest; {@code face}: middle of the bottom of the opening, in the plane of the
     * wall.
     */
    public static WakingShrine forestNiche(DungeonSite site, int x, int y, int z, int backX, int backZ) {
        return niche(FOREST, site.toWorld(x, y, z), towards(site.toWorld(x, y, z), site.toWorld(x + backX, y, z + backZ)));
    }

    public static WakingShrine reefNiche(ReefSite site, int x, int y, int z, int backX, int backZ) {
        return niche(REEF, site.toWorld(x, y, z), towards(site.toWorld(x, y, z), site.toWorld(x + backX, y, z + backZ)));
    }

    private static Direction towards(BlockPos from, BlockPos to) {
        return Direction.getNearest(to.getX() - from.getX(), 0, to.getZ() - from.getZ());
    }

    /** Two pillars, an arch and its keystone; the stone is at the back, on two steps, under a lamp. */
    private static WakingShrine niche(Style style, BlockPos face, Direction back) {
        final Builder b = new Builder(face, back);
        final BlockState stairs = block(style.step + "_stairs"), arch = block(style.lintel + "_stairs").setValue(StairBlock.HALF, Half.TOP);
        b.key('P', block(style.pillar)).key('C', block(style.base)).key('S', block(style.step)).key('#', block(style.wall)).key('T', block(style.lintel + "s"))
                .key('K', block(style.key)).key('L', block(style.lamp)).key('s', stairs)
                .key('<', arch.setValue(StairBlock.FACING, Direction.WEST)).key('>', arch.setValue(StairBlock.FACING, Direction.EAST));
        b.slice(0, "TTKTT", "P<.>P", "P...P", "P...P", "CsssC");
        b.slice(1, "##L##", "#...#", "#...#", "#.O.#", "#SSS#");
        b.slice(2, "#####", "#TTT#", "#TKT#", "#TTT#", "#####");
        return b.build(false);
    }

    /**
     * Belvedere at the edge of the shaft's balcony, in line with the great door: one walks straight to it before taking either staircase (the team
     * feared that at the bottom of the shaft, behind the players' backs, the stone would be missed). The giant root carries it. {@code (cx, y,
     * cz)}: middle of the shaft, at the height where one walks on the balcony.
     */
    public static WakingShrine belvedere(DungeonSite site, int cx, int y, int cz) {
        final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        final BlockState log = block("petrified_log"), stone = block("smooth_forest_dungeon_stone"), slab = block("smooth_forest_dungeon_stone_slab"),
                pillar = block("forest_dungeon_pillar"), carved = block("chiseled_forest_dungeon_bricks"), lamp = block("forest_dungeon_lamp"),
                tiles = block("forest_dungeon_tiles"), bricks = block("forest_dungeon_bricks"), crystal = block("cyan_crystal_block");
        // each column from bottom to top; the two sides mirror each other across the door's axis
        final class Columns {
            void put(int i, int j, int from, BlockState... states) {
                for (int h = 0; h < states.length; h++) {
                    blocks.put(site.toWorld(cx + i, y + from + h, cz + j), states[h]);
                    blocks.put(site.toWorld(cx + j, y + from + h, cz + i), states[h]);
                }
            }
        }
        final Columns c = new Columns();
        // opening in the railing, a step, then the stone under its lamp
        c.put(-6, -6, -1, tiles, slab, AIR, AIR, AIR, carved);
        c.put(-6, -5, -2, bricks, tiles, slab, AIR, AIR, AIR, tiles);
        c.put(-5, -5, -3, bricks, bricks, tiles, stone, AIR, AIR, AIR, lamp, tiles);
        // two lit pillars in place of the ends of the railing
        c.put(-6, -4, -1, stone, carved, pillar, pillar, lamp, tiles);
        // the root rises behind and closes above
        c.put(-5, -4, -3, log, log, log, log, log, log, log, log, log);
        c.put(-4, -4, -6, log, log, log, log, log, log, log, crystal, log, log, log, log);
        c.put(-4, -3, -7, log, log, log, log, log, log, log, log, log, log, log, log, log);
        c.put(-3, -3, -9, log, log, log, log, log, log, log, log, log, log, log, log, log, log, log, log);
        final BlockPos at = site.toWorld(cx - 5, y + 1, cz - 5);
        blocks.remove(at);
        return new WakingShrine(at, blocks, false);
    }

    /** Reef kiosk on four posts, open on all sides; {@code (x, y, z)}: middle, at ground level. */
    public static WakingShrine kiosk(ReefSite site, int x, int y, int z) {
        final Builder b = new Builder(site.toWorld(x, y, z), Direction.NORTH);
        final BlockState arch = block("reef_dungeon_tile_stairs").setValue(StairBlock.HALF, Half.TOP), step = block("smooth_reef_dungeon_stone_slab");
        // thin posts: seen at an angle, a full pillar hid the stone
        b.key('P', block("reef_dungeon_brick_wall")).key('C', block("chiseled_reef_dungeon_bricks")).key('S', block("smooth_reef_dungeon_stone"))
                .key('_', step).key('M', block("mossy_reef_dungeon_bricks")).key('T', block("reef_dungeon_tiles")).key('t', block("reef_dungeon_tile_slab"))
                .key('B', block("reef_bronze")).key('L', block("reef_dungeon_lamp"))
                .key('<', arch.setValue(StairBlock.FACING, Direction.WEST)).key('>', arch.setValue(StairBlock.FACING, Direction.EAST))
                .key('^', arch.setValue(StairBlock.FACING, Direction.NORTH)).key('v', arch.setValue(StairBlock.FACING, Direction.SOUTH));
        for (int side = -2; side <= 2; side += 4) {
            b.slice(side, " ttt ", "MMBMM", "P<.>P", "P...P", "P...P", "C...C");
        }
        b.slice(-1, "tTTTt", "MTTTM", "v...v", ".....", ".....", ".___.");
        b.slice(0, "tTBTt", "BTLTB", ".....", ".....", "..O..", "._S_.");
        b.slice(1, "tTTTt", "MTTTM", "^...^", ".....", ".....", ".___.");
        return b.build(false);
    }

    /** Corner of the refuge: the recess of the south wall, two steps, an airship canvas stretched above. */
    public static WakingShrine refuge(BlockPos face) {
        final Builder b = new Builder(face, Direction.SOUTH);
        b.key('s', block("dusk_stairs")).key('p', block("dusk_planks")).key('l', block("rift_lantern")).key('c', block("airship_canvas"))
                .key('w', block("worn_airship_canvas")).key('F', block("dusk_fence")).key('h', block("rift_lantern").setValue(LanternBlock.HANGING, true));
        b.slice(0, "cwccw", "F   F", "F   F", "F   F", "FsssF");
        b.slice(1, "wccwc", "     ", "     ", "l O l", "     ");
        return b.build(true);
    }

    /**
     * Under a panelled niche of the temple: the low wall opens and the stone takes its place under the carved brass.
     */
    public static WakingShrine temple(BlockPos face, Direction back) {
        final Builder b = new Builder(face, back);
        b.key('s', block("temple_stone_stairs")).key('S', block("temple_stone")).key('b', block("temple_brass_trim")).key('t', block("temple_panel"))
                .key('P', block("temple_pillar")).key('L', block("temple_lamp"));
        b.slice(0, "b...b", "bsssb");
        b.slice(1, "P...P", "P.O.P", "SSSSS");
        b.slice(2, " LtL ", " ttt ", " SSS ");
        return b.build(false);
    }

    // ------------------------------------------------------------------ drawing

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(TheRift.id(id)).map(Block::defaultBlockState)
                .orElseThrow(() -> new IllegalStateException("Bloc inconnu : " + id));
    }

    /**
     * Drawn seen from the front: slices from front to back, rows from top to bottom. States described with the back to
     * the north.
     */
    private static final class Builder {
        private final BlockPos origin;
        private final Direction back, right;
        private final Rotation turn;
        private final Map<Character, BlockState> keys = new LinkedHashMap<>();
        private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        @Nullable
        private BlockPos stone;

        Builder(BlockPos origin, Direction back) {
            this.origin = origin;
            this.back = back;
            this.right = back.getClockWise();
            this.turn = switch (back) {
                case EAST -> Rotation.CLOCKWISE_90;
                case SOUTH -> Rotation.CLOCKWISE_180;
                case WEST -> Rotation.COUNTERCLOCKWISE_90;
                default -> Rotation.NONE;
            };
            key('.', AIR);
        }

        Builder key(char c, BlockState state) {
            keys.put(c, state.rotate(turn));
            return this;
        }

        /** Space: cell left as it is; O: the stone. */
        void slice(int depth, String... rows) {
            for (int row = 0; row < rows.length; row++) {
                final int half = rows[row].length() / 2;
                for (int c = 0; c < rows[row].length(); c++) {
                    final char ch = rows[row].charAt(c);
                    final BlockPos pos = origin.relative(right, c - half).relative(back, depth).above(rows.length - 1 - row);
                    if (ch == 'O') {
                        stone = pos;
                    } else if (ch != ' ') {
                        blocks.put(pos, keys.get(ch));
                    }
                }
            }
        }

        WakingShrine build(boolean gentle) {
            return new WakingShrine(stone, blocks, gentle);
        }
    }
}
