package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.dungeon.DungeonSite;
import fr.luc.therift.dimension.reef.ReefSite;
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
 * Petit lieu bati autour d'une pierre de reapparition (demande de Luc, 28 decembre 2026 : elles semblaient posees au milieu de nulle part) :
 * alcove dans un mur, belvedere du puits, kiosque des recifs, coin du refuge. Pose par le jeu avec la pierre, donc aussi dans un
 * monde deja explore ou apres un {@code rebuild} ; rien n'est dans les plans des donjons ni dans les tuiles de l'ile.
 * <p>
 * {@code blocks} : etat voulu de chaque case ; {@code gentle} : ne remplace que du vide (refuge, ou les joueurs s'installent).
 */
public record WakingShrine(BlockPos stone, Map<BlockPos, BlockState> blocks, boolean gentle) {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Matieres d'une alcove. */
    private record Style(String pillar, String base, String step, String wall, String lintel, String key, String lamp) {
    }

    private static final Style FOREST = new Style("forest_dungeon_pillar", "chiseled_forest_dungeon_bricks", "smooth_forest_dungeon_stone",
            "forest_dungeon_bricks", "forest_dungeon_tile", "chiseled_forest_dungeon_bricks", "forest_dungeon_lamp");
    private static final Style REEF = new Style("reef_dungeon_pillar", "chiseled_reef_dungeon_bricks", "smooth_reef_dungeon_stone",
            "reef_dungeon_bricks", "reef_dungeon_tile", "reef_bronze", "reef_dungeon_lamp");

    // ------------------------------------------------------------------ lieux

    /** Alcove dans un mur de la foret petrifiee ; {@code face} : milieu du bas de l'ouverture, dans le plan du mur. */
    public static WakingShrine forestNiche(DungeonSite site, int x, int y, int z, int backX, int backZ) {
        return niche(FOREST, site.toWorld(x, y, z), towards(site.toWorld(x, y, z), site.toWorld(x + backX, y, z + backZ)));
    }

    public static WakingShrine reefNiche(ReefSite site, int x, int y, int z, int backX, int backZ) {
        return niche(REEF, site.toWorld(x, y, z), towards(site.toWorld(x, y, z), site.toWorld(x + backX, y, z + backZ)));
    }

    private static Direction towards(BlockPos from, BlockPos to) {
        return Direction.getNearest(to.getX() - from.getX(), 0, to.getZ() - from.getZ());
    }

    /** Deux piliers, un arc et sa clef ; la pierre est au fond, sur deux marches, sous une lampe. */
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
     * Belvedere au bord du balcon du puits, dans l'axe de la grande porte : on marche droit dessus avant de prendre un des deux escaliers (Luc
     * craignait qu'au fond du puits, dans le dos des joueurs, la pierre soit manquee). La racine geante le porte. {@code (cx, y, cz)} : milieu
     * du puits, a la hauteur ou l'on marche sur le balcon.
     */
    public static WakingShrine belvedere(DungeonSite site, int cx, int y, int cz) {
        final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        final BlockState log = block("petrified_log"), stone = block("smooth_forest_dungeon_stone"), slab = block("smooth_forest_dungeon_stone_slab"),
                pillar = block("forest_dungeon_pillar"), carved = block("chiseled_forest_dungeon_bricks"), lamp = block("forest_dungeon_lamp"),
                tiles = block("forest_dungeon_tiles"), bricks = block("forest_dungeon_bricks"), crystal = block("cyan_crystal_block");
        // chaque colonne de bas en haut ; les deux cotes sont le reflet l'un de l'autre par l'axe de la porte
        final class Columns {
            void put(int i, int j, int from, BlockState... states) {
                for (int h = 0; h < states.length; h++) {
                    blocks.put(site.toWorld(cx + i, y + from + h, cz + j), states[h]);
                    blocks.put(site.toWorld(cx + j, y + from + h, cz + i), states[h]);
                }
            }
        }
        final Columns c = new Columns();
        // ouverture du garde-corps, une marche, puis la pierre sous sa lampe
        c.put(-6, -6, -1, tiles, slab, AIR, AIR, AIR, carved);
        c.put(-6, -5, -2, bricks, tiles, slab, AIR, AIR, AIR, tiles);
        c.put(-5, -5, -3, bricks, bricks, tiles, stone, AIR, AIR, AIR, lamp, tiles);
        // deux piliers eclaires a la place des bouts du garde-corps
        c.put(-6, -4, -1, stone, carved, pillar, pillar, lamp, tiles);
        // la racine monte derriere et se referme au-dessus
        c.put(-5, -4, -3, log, log, log, log, log, log, log, log, log);
        c.put(-4, -4, -6, log, log, log, log, log, log, log, crystal, log, log, log, log);
        c.put(-4, -3, -7, log, log, log, log, log, log, log, log, log, log, log, log, log);
        c.put(-3, -3, -9, log, log, log, log, log, log, log, log, log, log, log, log, log, log, log, log);
        final BlockPos at = site.toWorld(cx - 5, y + 1, cz - 5);
        blocks.remove(at);
        return new WakingShrine(at, blocks, false);
    }

    /** Kiosque des recifs sur quatre poteaux, ouvert de tous les cotes ; {@code (x, y, z)} : milieu, au ras du sol. */
    public static WakingShrine kiosk(ReefSite site, int x, int y, int z) {
        final Builder b = new Builder(site.toWorld(x, y, z), Direction.NORTH);
        final BlockState arch = block("reef_dungeon_tile_stairs").setValue(StairBlock.HALF, Half.TOP), step = block("smooth_reef_dungeon_stone_slab");
        // des poteaux minces : de biais, un pilier plein cachait la pierre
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

    /** Coin du refuge : le renfoncement du mur sud, deux marches, une toile du dirigeable tendue au-dessus. */
    public static WakingShrine refuge(BlockPos face) {
        final Builder b = new Builder(face, Direction.SOUTH);
        b.key('s', block("dusk_stairs")).key('p', block("dusk_planks")).key('l', block("rift_lantern")).key('c', block("airship_canvas"))
                .key('w', block("worn_airship_canvas")).key('F', block("dusk_fence")).key('h', block("rift_lantern").setValue(LanternBlock.HANGING, true));
        b.slice(0, "cwccw", "F   F", "F   F", "F   F", "FsssF");
        b.slice(1, "wccwc", "     ", "     ", "l O l", "     ");
        return b.build(true);
    }

    /** Sous une niche de panneaux du temple : le muret s'ouvre et la pierre prend place sous le laiton sculpte. */
    public static WakingShrine temple(BlockPos face, Direction back) {
        final Builder b = new Builder(face, back);
        b.key('s', block("temple_stone_stairs")).key('S', block("temple_stone")).key('b', block("temple_brass_trim")).key('t', block("temple_panel"))
                .key('P', block("temple_pillar")).key('L', block("temple_lamp"));
        b.slice(0, "b...b", "bsssb");
        b.slice(1, "P...P", "P.O.P", "SSSSS");
        b.slice(2, " LtL ", " ttt ", " SSS ");
        return b.build(false);
    }

    // ------------------------------------------------------------------ dessin

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(TheRift.id(id)).map(Block::defaultBlockState)
                .orElseThrow(() -> new IllegalStateException("Bloc inconnu : " + id));
    }

    /** Dessine vu de face : tranches de l'avant vers le fond, lignes de haut en bas. Etats decrits le fond au nord. */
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

        /** Espace : case laissee telle quelle ; O : la pierre. */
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
