package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.DungeonContent;
import fr.luc.therift.dimension.content.DungeonMechanismBlock;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Enigme du temple (refaite a la demande de Luc le 24 decembre 2026) : un levier au fond de chaque quartier rallume une des quatre
 * sources du temple ; chaque source est separee du coeur par une grille de conduits qui se tournent au clic ({@link PipeGrid}). La lumiere au
 * sol montre jusqu'ou le courant passe. Quatre lignes completes ouvrent la grande porte. Ni objet, ni batterie, ni attente.
 * L'avancement est dans {@link DungeonData} ; les blocs ne font que le montrer ({@link #refresh}).
 */
public final class DungeonHeart {
    /** Ligne de chaque quartier : cryptes, galeries, archives, prisons. */
    static final List<String> QUARTERS = List.of("crypts", "galleries", "archives", "prisons");
    /** Grille de chaque ligne : cinq cases sur cinq, entre deux bouts de conduit fixes ; distance au coeur de sa premiere case. */
    private static final int WIDE = 5, CELLS = WIDE * WIDE, NEAR = 4, LEAST = 13;
    private static final int SOURCE = 14, FLOOR = ForestDungeon.H2, HEIGHT = 5;
    private DungeonHeart() {
    }

    /** Case d'une ligne en coordonnees locales. Le coeur occupe 113..114 ; chaque ligne arrive par une face. */
    private static BlockPos cell(int line, int u, int v, int y) {
        return switch (line) {
            case 0 -> new BlockPos(113 + v, y, 113 - u);
            case 1 -> new BlockPos(113 - u, y, 114 + v);
            case 2 -> new BlockPos(114 + u, y, 113 - v);
            default -> new BlockPos(114 - v, y, 114 + u);
        };
    }

    private static BlockPos grid(int line, int c) {
        return cell(line, NEAR + WIDE - 1 - c % WIDE, c / WIDE - WIDE / 2, FLOOR);
    }

    /** Bouts fixes d'une ligne : distances au coeur, du cote de la source puis du cote du coeur. */
    private static final int[] FROM_SOURCE = {13, 12, 11, 10, 9}, TO_HEART = {3, 2, 1};

    /** Grilles du dernier donjon regarde : elles viennent de sa graine. */
    private static long drawn;
    private static PipeGrid[] grids;

    private static PipeGrid grid(DungeonSite site, int line) {
        if (grids == null || drawn != site.seed()) {
            final RandomSource random = RandomSource.create(site.seed() ^ 0x5EED);
            grids = new PipeGrid[4];
            for (int i = 0; i < 4; i++) {
                grids[i] = PipeGrid.make(WIDE, WIDE, WIDE / 2, WIDE / 2, LEAST, random);
            }
            drawn = site.seed();
        }
        return grids[line];
    }

    private static BlockState b(String id) {
        return BuiltInRegistries.BLOCK.get(TheRift.id(id)).defaultBlockState();
    }

    private static BlockState crystal(boolean lit) {
        return b(lit ? "magenta_crystal_block" : "geode_shell");
    }

    private static BlockState lamp(boolean lit) {
        return b(lit ? "crystal_dungeon_lamp" : "chiseled_forest_dungeon_bricks");
    }

    // --- Plan ---

    /** Cases d'une source : cristal (vrai) ou lampe (faux). */
    private static Map<BlockPos, Boolean> source(int line) {
        final Map<BlockPos, Boolean> cells = new TreeMap<>();
        for (int h = 0; h < HEIGHT; h++) {
            cells.put(cell(line, SOURCE, 0, FLOOR + h), true);
        }
        for (int[] c : new int[][]{{SOURCE - 1, -1}, {SOURCE - 1, 1}, {SOURCE + 1, -1}, {SOURCE + 1, 1}}) {
            cells.put(cell(line, c[0], c[1], FLOOR + 3), false);
        }
        return cells;
    }

    /** Dais du levier d'un quartier : memes cristaux et memes lampes que sa source. ({@code at} : le levier.) */
    private static Map<BlockPos, Boolean> dais(BlockPos at) {
        final Map<BlockPos, Boolean> cells = new TreeMap<>();
        cells.put(at.above(3), true);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            cells.put(at.above(3).relative(dir), true);
        }
        for (int[] c : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            cells.put(at.offset(c[0], 2, c[1]), false);
        }
        return cells;
    }

    private static void put(DungeonPlan plan, BlockPos p, BlockState state) {
        plan.set(p.getX(), p.getY(), p.getZ(), state);
        plan.dynamic.add(p);
    }

    static void drawDais(DungeonPlan plan, BlockPos lever, String quarter) {
        put(plan, lever.below(), b("chiseled_forest_dungeon_bricks"));
        put(plan, lever, net.minecraft.world.level.block.Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.EAST));
        dais(lever).forEach((p, big) -> put(plan, p, big ? crystal(false) : b("forest_dungeon_lamp")));
        plan.levers.put(lever, QUARTERS.indexOf(quarter));
    }

    static void drawTemple(DungeonPlan plan) {
        final BlockState pillar = b("forest_dungeon_pillar"), conduit = b("rift_conduit_t1"), smooth = b("smooth_forest_dungeon_stone");
        for (int x = 111; x <= 116; x++) {
            for (int z = 111; z <= 116; z++) {
                plan.set(x, FLOOR - 1, z, smooth);
            }
        }
        for (int line = 0; line < 4; line++) {
            for (int c = 0; c < CELLS; c++) {
                put(plan, grid(line, c), conduit);
                put(plan, grid(line, c).below(), lamp(false));
            }
            for (int[] part : new int[][]{FROM_SOURCE, TO_HEART}) {
                for (int u : part) {
                    put(plan, cell(line, u, 0, FLOOR), conduit);
                    put(plan, cell(line, u, 0, FLOOR - 1), lamp(false));
                }
            }
            for (int[] c : new int[][]{{SOURCE - 1, -1}, {SOURCE - 1, 1}, {SOURCE + 1, -1}, {SOURCE + 1, 1}}) {
                for (int h = 0; h < 3; h++) {
                    final BlockPos p = cell(line, c[0], c[1], FLOOR + h);
                    plan.set(p.getX(), p.getY(), p.getZ(), pillar);
                }
            }
            source(line).forEach((p, big) -> put(plan, p, big ? crystal(false) : lamp(false)));
            final BlockPos heart = cell(line, 0, 0, FLOOR);
            put(plan, heart, b("dungeon_mechanism"));
            for (int h = 1; h <= HEIGHT; h++) {
                put(plan, heart.above(h), crystal(false));
            }
            put(plan, heart.above(HEIGHT + 1), b("smooth_forest_dungeon_stone_slab"));
        }
    }

    // --- Avancement ---

    private static void prepare(DungeonSite site, DungeonData.State state) {
        if (state.turns != null && state.turns.length == 4 * CELLS) {
            return;
        }
        state.turns = new int[4 * CELLS];
        for (int line = 0; line < 4; line++) {
            System.arraycopy(grid(site, line).start, 0, state.turns, line * CELLS, CELLS);
        }
    }

    private static int[] arms(DungeonData.State state, int line) {
        return java.util.Arrays.copyOfRange(state.turns, line * CELLS, (line + 1) * CELLS);
    }

    private static boolean lit(DungeonData.State state, int line) {
        return (state.sources >> line & 1) != 0;
    }

    private static boolean linked(DungeonSite site, DungeonData.State state, int line) {
        return lit(state, line) && grid(site, line).solved(arms(state, line));
    }

    private static int linked(DungeonSite site, DungeonData.State state) {
        int n = 0;
        for (int line = 0; line < 4; line++) {
            n += linked(site, state, line) ? 1 : 0;
        }
        return n;
    }

    private static Direction side(DungeonSite site, BlockPos from, BlockPos to) {
        final BlockPos a = site.toWorld(from), c = site.toWorld(to);
        return Direction.getNearest(c.getX() - a.getX(), 0, c.getZ() - a.getZ());
    }

    private static void show(ServerLevel level, DungeonSite site, BlockPos local, BlockState state) {
        final BlockPos pos = site.toWorld(local);
        // sans prevenir les voisins : un conduit se relierait tout seul
        if (level.isLoaded(pos) && level.getBlockState(pos) != state) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** Met les blocs du temple et des leviers en accord avec l'avancement. */
    static void refresh(ServerLevel level, DungeonSite site, DungeonData.State state) {
        prepare(site, state);
        for (int line = 0; line < 4; line++) {
            final boolean lit = lit(state, line), whole = linked(site, state, line);
            final int[] arms = arms(state, line);
            final boolean[] flow = lit ? grid(site, line).flow(arms) : new boolean[CELLS];
            final Direction along = side(site, grid(line, 0), grid(line, 1)), across = side(site, grid(line, 0), grid(line, WIDE));
            final BlockState conduit = b("rift_conduit_t1");
            for (int c = 0; c < CELLS; c++) {
                show(level, site, grid(line, c), PipeGrid.pipe(conduit, arms[c], along, across));
                show(level, site, grid(line, c).below(), lamp(flow[c]));
            }
            for (int[] part : new int[][]{FROM_SOURCE, TO_HEART}) {
                for (int u : part) {
                    show(level, site, cell(line, u, 0, FLOOR), PipeGrid.pipe(conduit, 5, along, across));
                    show(level, site, cell(line, u, 0, FLOOR - 1), lamp(part == FROM_SOURCE ? lit : whole));
                }
            }
            source(line).forEach((p, big) -> show(level, site, p, big ? crystal(lit) : lamp(lit)));
            for (int h = 1; h <= HEIGHT; h++) {
                show(level, site, cell(line, 0, 0, FLOOR + h), crystal(whole));
            }
            show(level, site, cell(line, 0, 0, FLOOR), DungeonContent.DUNGEON_MECHANISM.get().defaultBlockState().setValue(DungeonMechanismBlock.STATE,
                    state.open ? DungeonMechanismBlock.State.POWERED : whole ? DungeonMechanismBlock.State.REPAIRED
                            : DungeonMechanismBlock.State.BROKEN));
        }
        for (var entry : ForestDungeon.plan(site).levers.entrySet()) {
            final boolean lit = (state.sources >> entry.getValue() & 1) != 0;
            // le levier reste bien eclaire avant d'etre tire
            dais(entry.getKey()).forEach((p, big) -> show(level, site, p, big ? crystal(lit) : lit ? lamp(true) : b("forest_dungeon_lamp")));
            final BlockState lever = level.isLoaded(site.toWorld(entry.getKey())) ? level.getBlockState(site.toWorld(entry.getKey())) : null;
            if (lever != null && lever.getBlock() instanceof LeverBlock) {
                show(level, site, entry.getKey(), lever.setValue(LeverBlock.POWERED, lit));
            }
        }
    }

    /** Etincelles la ou le courant passe. Rien ne montre le morceau a tourner : ce serait donner la reponse. */
    static void sparks(ServerLevel level, DungeonSite site, DungeonData.State state) {
        for (int line = 0; line < 4; line++) {
            if (!lit(state, line)) {
                continue;
            }
            final boolean[] flow = grid(site, line).flow(arms(state, line));
            for (int c = 0; c < CELLS; c++) {
                if (flow[c]) {
                    final BlockPos p = site.toWorld(grid(line, c));
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0.02);
                }
            }
        }
    }

    // --- Joueurs ---

    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !RiftWorld.isRift(level) || event.isCanceled()) {
            return;
        }
        final DungeonSite site = DungeonSite.at(event.getPos().getX(), event.getPos().getZ());
        if (site == null) {
            return;
        }
        final BlockPos local = site.toLocal(event.getPos());
        final DungeonPlan plan = ForestDungeon.plan(site);
        final DungeonData data = DungeonData.get(level);
        final DungeonData.State state = data.of(site);
        final Player player = event.getEntity();
        if (local.equals(plan.forge)) {
            if (state.defeated) {
                return;
            }
            stop(event);
            NoticePayload.show(player, Component.translatable("message.therift.forge_asleep"));
            return;
        }
        if ((local.equals(plan.library) || ForestDungeon.LIBRARY_DOOR.contains(local)) && !state.defeated && !level.getBlockState(event.getPos()).isAir()) {
            stop(event);
            NoticePayload.show(player, Component.translatable("message.therift.library_asleep"));
            return;
        }
        if (ForestDungeon.SIDES[1].contains(local)) {
            // panneau de l'arene : ArenaTrial en decide
            return;
        }
        if (!plan.dynamic.contains(local) || level.getBlockState(event.getPos()).isAir()) {
            return;
        }
        stop(event);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        prepare(site, state);
        final Integer lever = plan.levers.getOrDefault(local, plan.levers.get(local.above()));
        Component text = null;
        if (lever != null && (state.sources >> lever & 1) == 0) {
            state.sources |= 1 << lever;
            level.playSound(null, event.getPos(), SoundContent.DUNGEON_PART_PLACED.get(), SoundSource.BLOCKS, 1.5f, 1f);
            level.playSound(null, event.getPos(), SoundContent.BRAZIER_LIGHT.get(), SoundSource.BLOCKS, 2f, 0.8f);
            level.sendParticles(ParticleTypes.END_ROD, event.getPos().getX() + 0.5, event.getPos().getY() + 2, event.getPos().getZ() + 0.5, 60, 1, 1.5, 1, 0.08);
            text = Component.translatable("message.therift.source_lit", quarter(lever), Integer.bitCount(state.sources), 4);
        } else if (lever == null && !state.open) {
            for (int line = 0; line < 4 && text == null; line++) {
                for (int c = 0; c < CELLS; c++) {
                    if (grid(line, c).equals(local)) {
                        final int k = line * CELLS + c;
                        final boolean before = linked(site, state, line);
                        state.turns[k] = PipeGrid.turn(state.turns[k]);
                        level.playSound(null, event.getPos(), SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 1f, 1f);
                        if (!before && linked(site, state, line)) {
                            level.playSound(null, event.getPos(), SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 2f, 1f);
                        }
                        text = !lit(state, line) ? Component.translatable("message.therift.source_dead", quarter(line))
                                : Component.translatable("message.therift.heart_linked", linked(site, state), 4);
                        break;
                    }
                }
                if (text == null && (state.sources >> line & 1) == 0 && (source(line).containsKey(local) || local.getY() <= FLOOR && near(line, local))) {
                    text = Component.translatable("message.therift.source_dead", quarter(line));
                }
            }
        }
        if (text == null) {
            text = state.open ? Component.translatable("message.therift." + (DungeonMechanismBlockEntity.isShut(level, site) ? "door_wakes" : "mechanism_open"))
                    : Integer.bitCount(state.sources) < 4 ? Component.translatable("message.therift.heart_sources", Integer.bitCount(state.sources), 4)
                    : Component.translatable("message.therift.heart_linked", linked(site, state), 4);
        }
        data.setDirty();
        if (!state.open && linked(site, state) == 4) {
            state.open = true;
            // la porte ne se defait que sous les yeux d'un joueur (DungeonMechanismBlockEntity)
            text = Component.translatable("message.therift.door_wakes");
            final BlockPos heart = site.toWorld(ForestDungeon.MECHANISM);
            level.playSound(null, heart, SoundContent.DUNGEON_MECHANISM_REPAIRED.get(), SoundSource.BLOCKS, 2f, 1f);
        }
        refresh(level, site, state);
        NoticePayload.show(player, text);
    }

    private static boolean near(int line, BlockPos local) {
        for (int[] part : new int[][]{FROM_SOURCE, TO_HEART}) {
            for (int u : part) {
                if (cell(line, u, 0, local.getY()).equals(local)) {
                    return true;
                }
            }
        }
        for (int c = 0; c < CELLS; c++) {
            if (grid(line, c).below().equals(local)) {
                return true;
            }
        }
        return false;
    }

    private static Component quarter(int line) {
        return Component.translatable("dungeon.therift.quarter." + QUARTERS.get(line));
    }

    static void stop(PlayerInteractEvent.RightClickBlock event) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** Forge d'un donjon vaincu : son atelier tourne sans energie (demande de Luc du 24 decembre 2026). */
    public static boolean isForge(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel rift) || !RiftWorld.isRift(level)) {
            return false;
        }
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        return site != null && DungeonData.get(rift).of(site).defeated && site.toLocal(pos).equals(ForestDungeon.plan(site).forge);
    }

    /** Pour les essais : prochaine case a cliquer dans le temple, ou null. */
    public static BlockPos next(ServerLevel level, DungeonSite site) {
        final DungeonData.State state = DungeonData.get(level).of(site);
        prepare(site, state);
        for (var lever : ForestDungeon.plan(site).levers.entrySet()) {
            if ((state.sources >> lever.getValue() & 1) == 0) {
                return site.toWorld(lever.getKey());
            }
        }
        for (int line = 0; line < 4; line++) {
            if (!linked(site, state, line)) {
                return site.toWorld(grid(line, grid(site, line).next(arms(state, line))));
            }
        }
        return null;
    }
}
