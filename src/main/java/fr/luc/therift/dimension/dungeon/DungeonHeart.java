package fr.luc.therift.dimension.dungeon;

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
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.joml.Vector3f;

/**
 * Enigme du temple (refaite a la demande de Luc le 24 decembre 2026) : un levier au fond de chaque quartier rallume une des quatre
 * sources du temple ; chaque source est reliee au coeur par un conduit dont cinq morceaux se tournent au clic. La lumiere au
 * sol montre jusqu'ou le courant passe. Quatre lignes completes ouvrent la grande porte. Ni objet, ni batterie, ni attente.
 * L'avancement est dans {@link DungeonData} ; les blocs ne font que le montrer ({@link #refresh}).
 */
public final class DungeonHeart {
    /** Ligne de chaque quartier : cryptes, galeries, archives, prisons. */
    static final List<String> QUARTERS = List.of("crypts", "galleries", "archives", "prisons");
    /** Trace d'une ligne, de la source au coeur : distance au coeur, decalage. */
    private static final int[][] PATH = {{13, 0}, {12, 0}, {11, 0}, {10, 0}, {9, 0}, {9, 1}, {9, 2}, {8, 2}, {7, 2}, {6, 2}, {5, 2}, {4, 2}, {4, 1},
            {4, 0}, {3, 0}, {2, 0}, {1, 0}};
    /** Morceaux qui se tournent ; le troisieme est droit. */
    private static final int[] TURNING = {4, 6, 9, 11, 13};
    private static final int SOURCE = 14, FLOOR = ForestDungeon.H2, HEIGHT = 5;
    private static final DustParticleOptions HINT = new DustParticleOptions(new Vector3f(1f, 0.25f, 0.85f), 1.3f);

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

    private static BlockPos path(int line, int i) {
        return i < 0 ? cell(line, SOURCE, 0, FLOOR) : i == PATH.length ? cell(line, 0, 0, FLOOR) : cell(line, PATH[i][0], PATH[i][1], FLOOR);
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
            for (int i = 0; i < PATH.length; i++) {
                put(plan, path(line, i), conduit);
                put(plan, path(line, i).below(), lamp(false));
            }
            for (int[] c : new int[][]{{SOURCE - 1, -1}, {SOURCE - 1, 1}, {SOURCE + 1, -1}, {SOURCE + 1, 1}}) {
                for (int h = 0; h < 3; h++) {
                    final BlockPos p = cell(line, c[0], c[1], FLOOR + h);
                    plan.set(p.getX(), p.getY(), p.getZ(), pillar);
                }
            }
            source(line).forEach((p, big) -> put(plan, p, big ? crystal(false) : lamp(false)));
            final BlockPos heart = path(line, PATH.length);
            put(plan, heart, b("dungeon_mechanism"));
            for (int h = 1; h <= HEIGHT; h++) {
                put(plan, heart.above(h), crystal(false));
            }
            put(plan, heart.above(HEIGHT + 1), b("smooth_forest_dungeon_stone_slab"));
        }
    }

    // --- Avancement ---

    private static void prepare(DungeonSite site, DungeonData.State state) {
        if (state.turns != null) {
            return;
        }
        final RandomSource random = RandomSource.create(site.seed() ^ 0x5EED);
        state.turns = new int[4 * TURNING.length];
        for (int i = 0; i < state.turns.length; i++) {
            state.turns[i] = i % TURNING.length == 2 ? 1 : 1 + random.nextInt(3);
        }
    }

    private static boolean right(DungeonData.State state, int line, int piece) {
        final int off = state.turns[line * TURNING.length + piece];
        return off == 0 || piece == 2 && off == 2;
    }

    /** Nombre de cases parcourues par le courant depuis la source ; {@code PATH.length} : le coeur est atteint. */
    private static int reach(DungeonData.State state, int line) {
        if ((state.sources >> line & 1) == 0) {
            return 0;
        }
        for (int piece = 0; piece < TURNING.length; piece++) {
            if (!right(state, line, piece)) {
                return TURNING[piece];
            }
        }
        return PATH.length;
    }

    private static int linked(DungeonData.State state) {
        int n = 0;
        for (int line = 0; line < 4; line++) {
            n += reach(state, line) == PATH.length ? 1 : 0;
        }
        return n;
    }

    private static int side(DungeonSite site, BlockPos from, BlockPos to) {
        final BlockPos a = site.toWorld(from), c = site.toWorld(to);
        return Direction.getNearest(c.getX() - a.getX(), 0, c.getZ() - a.getZ()).get2DDataValue();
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
            final boolean lit = (state.sources >> line & 1) != 0;
            final int reach = reach(state, line);
            for (int i = 0, piece = 0; i < PATH.length; i++) {
                int arms = 1 << side(site, path(line, i), path(line, i - 1)) | 1 << side(site, path(line, i), path(line, i + 1));
                if (piece < TURNING.length && TURNING[piece] == i) {
                    arms = ArenaTrial.turn(arms, state.turns[line * TURNING.length + piece++]);
                }
                BlockState conduit = b("rift_conduit_t1");
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    conduit = conduit.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), (arms >> d.get2DDataValue() & 1) != 0);
                }
                show(level, site, path(line, i), conduit);
                show(level, site, path(line, i).below(), lamp(i < reach));
            }
            source(line).forEach((p, big) -> show(level, site, p, big ? crystal(lit) : lamp(lit)));
            for (int h = 1; h <= HEIGHT; h++) {
                show(level, site, path(line, PATH.length).above(h), crystal(reach == PATH.length));
            }
            show(level, site, path(line, PATH.length), DungeonContent.DUNGEON_MECHANISM.get().defaultBlockState().setValue(DungeonMechanismBlock.STATE,
                    state.open ? DungeonMechanismBlock.State.POWERED : reach == PATH.length ? DungeonMechanismBlock.State.REPAIRED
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

    /** Etincelles la ou le courant passe, nuage rose sur le morceau a tourner. */
    static void sparks(ServerLevel level, DungeonSite site, DungeonData.State state) {
        for (int line = 0; line < 4; line++) {
            final int reach = reach(state, line);
            for (int i = 0; i < reach; i++) {
                final BlockPos p = site.toWorld(path(line, i));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0.02);
            }
            if (reach > 0 && reach < PATH.length) {
                final BlockPos p = site.toWorld(path(line, reach));
                level.sendParticles(HINT, p.getX() + 0.5, p.getY() + 0.9, p.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0);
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
            player.displayClientMessage(Component.translatable("message.therift.forge_asleep"), true);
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
                for (int piece = 0; piece < TURNING.length; piece++) {
                    if (path(line, TURNING[piece]).equals(local)) {
                        final int k = line * TURNING.length + piece, before = reach(state, line);
                        state.turns[k] = (state.turns[k] + 1) % 4;
                        level.playSound(null, event.getPos(), SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 1f, 1f);
                        final int reach = reach(state, line);
                        if (reach == PATH.length && before < reach) {
                            level.playSound(null, event.getPos(), SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 2f, 1f);
                        }
                        text = before == 0 ? Component.translatable("message.therift.source_dead", quarter(line))
                                : Component.translatable("message.therift.heart_linked", linked(state), 4);
                        break;
                    }
                }
                if (text == null && (state.sources >> line & 1) == 0 && (source(line).containsKey(local) || local.getY() <= FLOOR && near(line, local))) {
                    text = Component.translatable("message.therift.source_dead", quarter(line));
                }
            }
        }
        if (text == null) {
            text = state.open ? Component.translatable("message.therift.mechanism_open")
                    : Integer.bitCount(state.sources) < 4 ? Component.translatable("message.therift.heart_sources", Integer.bitCount(state.sources), 4)
                    : Component.translatable("message.therift.heart_linked", linked(state), 4);
        }
        data.setDirty();
        if (!state.open && linked(state) == 4) {
            state.open = true;
            text = Component.translatable("message.therift.mechanism_open");
            final BlockPos heart = site.toWorld(ForestDungeon.MECHANISM);
            level.playSound(null, heart, SoundContent.DUNGEON_MECHANISM_REPAIRED.get(), SoundSource.BLOCKS, 2f, 1f);
            level.playSound(null, site.toWorld(127, FLOOR + 5, 127), SoundContent.DUNGEON_DOOR_OPEN.get(), SoundSource.BLOCKS, 3f, 0.8f);
        }
        refresh(level, site, state);
        player.displayClientMessage(text, true);
    }

    private static boolean near(int line, BlockPos local) {
        for (int i = 0; i < PATH.length; i++) {
            if (path(line, i).equals(local) || path(line, i).below().equals(local)) {
                return true;
            }
        }
        return false;
    }

    private static Component quarter(int line) {
        return Component.translatable("dungeon.therift.quarter." + QUARTERS.get(line));
    }

    private static void stop(PlayerInteractEvent.RightClickBlock event) {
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
            final int reach = reach(state, line);
            if (reach < PATH.length) {
                return site.toWorld(path(line, reach));
            }
        }
        return null;
    }
}
