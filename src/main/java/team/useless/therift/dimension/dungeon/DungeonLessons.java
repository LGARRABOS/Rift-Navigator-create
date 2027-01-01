package team.useless.therift.dimension.dungeon;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.BarkGolem;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Learn before the boss (the team's rule of 26 December 2026): the last room of each quarter introduces, in a simpler form and without a time
 * limit, one of the first Guardian's puzzles ({@link ArenaTrial}) or its charge into the pillars. Passing it opens the lever's alcove. No
 * text. The second Guardian's surprises are not announced (asked by the team). Coordinates of a room: u across, v from the entrance, h above the
 * floor.
 */
public final class DungeonLessons {
    /** Crypts: three notes. Galleries: a small conduit panel. Archives: two steles. Prisons: a golem to lure into charging pillars, door closed. */
    static final int SONG = 0, CONDUIT = 1, STELES = 2, CHARGE = 3;
    static final int HALF = 11, DEPTH = 22, HIGH = 10, WALL = 13, DAIS = 18;
    /** Middle and first row of the rooms, before symmetry: level 1, level 2. */
    private static final int[][] PLACES = {{171, 61, ForestDungeon.H1}, {179, 97, ForestDungeon.H2}};

    private static final int[] CRYSTALS = {-4, 0, 4}, STANDS = {-4, 4};
    private static final int CRYSTAL_V = 9, STELE_V = 7, FRESCO_V = 12;
    /** Conduit panel, in the middle of the room: like the arena's, but smaller. */
    private static final int PANEL_W = 5, PANEL_H = 3, PANEL_V = 8, PANEL_LEAST = 8;
    /** Pillars of the charge: (u, v) of the corner, two blocks per side; how many it takes to break the golem. */
    private static final int[][] PILLARS = {{-7, 3}, {6, 3}, {-7, 8}, {6, 8}};
    private static final int NEEDED = 3;
    /** Room empty for this long: it pauses, without forgetting anything (asked by the team, 28 December 2026). */
    private static final int PAUSE_TICKS = 100;
    /** Series of notes abandoned for this long: it must be redone, and the song starts again. */
    private static final int SONG_IDLE = 120;

    private record Key(DungeonSite site, int kind) {
    }

    private static final Map<Key, DungeonLessons> ACTIVE = new HashMap<>();

    static void forget(DungeonSite site) {
        ACTIVE.keySet().removeIf(key -> key.site.equals(site));
    }

    private final DungeonSite site;
    private final int kind;
    private final int[] order = new int[3];
    private PipeGrid grid;
    private int[] arms;
    private final int[] symbols = new int[2], shown = new int[2];
    private int age, step, empty;
    /** Notes: time of the song, and time since the last note played. */
    private int song, idle;
    private boolean paused;
    /** Charge: the entrance has closed, and how long it has been waited for. */
    private boolean closed;
    private int waiting;
    private BarkGolem golem;

    private DungeonLessons(DungeonSite site, int kind) {
        this.site = site;
        this.kind = kind;
    }

    // --- Plan ---

    static BlockPos at(int kind, int u, int h, int v) {
        final int[] p = PLACES[kind / 2];
        final int x = p[0] + u, z = p[1] + v;
        return kind % 2 == 1 ? new BlockPos(z, p[2] + h, x) : new BlockPos(x, p[2] + h, z);
    }

    private static boolean contains(int kind, BlockPos p, int fromV, int toV) {
        final int[] c = PLACES[kind / 2];
        final int u = (kind % 2 == 1 ? p.getZ() : p.getX()) - c[0], v = (kind % 2 == 1 ? p.getX() : p.getZ()) - c[1], h = p.getY() - c[2];
        return Math.abs(u) < HALF && v >= fromV && v <= toV && h >= -1 && h < HIGH;
    }

    private static List<BlockPos> door(int kind) {
        final List<BlockPos> cells = new ArrayList<>();
        for (int u = -1; u <= 1; u++) {
            for (int h = 0; h < 4; h++) {
                cells.add(at(kind, u, h, WALL));
            }
        }
        return cells;
    }

    private static BlockState shut(int kind) {
        // the roots of the arena
        return ForestDungeon.b("petrified_log");
    }

    /** The entrance of the charge room, in the wall where the corridor comes out. */
    private static List<BlockPos> entrance(DungeonPlan plan) {
        final List<BlockPos> cells = new ArrayList<>();
        for (int u = -2; u <= 2; u++) {
            for (int h = 0; h < 5; h++) {
                final BlockPos p = at(CHARGE, u, h, 0);
                if (plan.air(p.getX(), p.getY(), p.getZ())) {
                    cells.add(p);
                }
            }
        }
        return cells;
    }

    /** After the corridors: these cells do not break when the roots are there. */
    static void entrances(ForestDungeon d) {
        d.plan.dynamic.addAll(entrance(d.plan));
    }

    private static BlockState pillar(int h) {
        return ForestDungeon.b(h == 4 ? "forest_dungeon_lamp" : "forest_dungeon_pillar");
    }

    private static void put(ForestDungeon d, int kind, int u, int h, int v, BlockState state) {
        final BlockPos p = at(kind, u, h, v);
        d.plan.set(p.getX(), p.getY(), p.getZ(), state);
    }

    private static void live(ForestDungeon d, int kind, int u, int h, int v, BlockState state) {
        put(d, kind, u, h, v, state);
        d.plan.dynamic.add(at(kind, u, h, v));
    }

    /** Whole room, before its corridor. */
    static void draw(ForestDungeon d, int kind) {
        final BlockState air = Blocks.AIR.defaultBlockState();
        for (int u = -HALF; u <= HALF; u++) {
            for (int v = 0; v <= DEPTH; v++) {
                final boolean edge = Math.abs(u) == HALF || v == 0 || v == DEPTH, wall = edge || v == WALL;
                final boolean rib = Math.floorMod(u, 5) == 0;
                put(d, kind, u, -2, v, d.slate);
                put(d, kind, u, -1, v, wall ? d.tiles : Math.abs(u) < 2 || v == 1 || v == WALL - 1 ? d.smooth : (u + v) % 4 == 0 ? d.tiles : d.ground());
                for (int h = 0; h <= HIGH; h++) {
                    final boolean lamp = h == 4 && (edge ? Math.floorMod(u + v, 4) == 2 : Math.abs(u) == 3 || Math.abs(u) == 8);
                    put(d, kind, u, h, v, wall ? lamp ? d.lamp : h == 0 ? d.tiles : h == 6 ? d.bricks : rib && v == WALL ? d.pillar : d.wall()
                            : h == HIGH ? (Math.floorMod(u, 6) == 0 && v % 5 == 3 ? d.lamp : d.tiles) : h == HIGH - 1 && rib ? d.smooth : air);
                }
            }
        }
        for (int v : new int[]{4, 9, 17}) {
            for (int u : new int[]{1 - HALF, HALF - 1}) {
                for (int h = 0; h < HIGH; h++) {
                    put(d, kind, u, h, v, d.pillar);
                }
            }
        }
        for (int h = 0; h <= 4; h++) {
            put(d, kind, -2, h, WALL, h == 4 ? d.lamp : d.pillar);
            put(d, kind, 2, h, WALL, h == 4 ? d.lamp : d.pillar);
        }
        for (int u = -1; u <= 1; u++) {
            put(d, kind, u, 4, WALL, d.chiseled);
            for (int h = 0; h < 4; h++) {
                live(d, kind, u, h, WALL, shut(kind));
            }
        }
        switch (kind) {
            case SONG -> {
                final String[] notes = {"cyan_crystal_block", "magenta_crystal_block", "rift_crystal_block"};
                for (int i = 0; i < CRYSTALS.length; i++) {
                    live(d, kind, CRYSTALS[i], 0, CRYSTAL_V, d.chiseled);
                    live(d, kind, CRYSTALS[i], 1, CRYSTAL_V, ForestDungeon.b(notes[i]));
                    live(d, kind, CRYSTALS[i], 2, CRYSTAL_V, ForestDungeon.b(notes[i]));
                }
            }
            case CONDUIT -> {
                final int edge = PANEL_W / 2 + 1;
                for (int u = -edge; u <= edge; u++) {
                    for (int v = PANEL_V; v <= PANEL_V + 1; v++) {
                        put(d, kind, u, 0, v, d.tiles);
                        put(d, kind, u, PANEL_H + 1, v, d.smooth);
                        for (int h = 1; h <= PANEL_H; h++) {
                            live(d, kind, u, h, v, Math.abs(u) < edge ? v == PANEL_V ? ForestDungeon.b("rift_conduit_t2") : d.chiseled
                                    : v > PANEL_V ? d.pillar : u < 0 && h == PANEL_H ? ForestDungeon.b("magenta_crystal_block")
                                    : u > 0 && h == 1 ? ForestDungeon.b("geode_shell") : d.pillar);
                        }
                    }
                }
            }
            case STELES -> {
                for (int i = 0; i < STANDS.length; i++) {
                    live(d, kind, STANDS[i], 0, STELE_V, d.chiseled);
                    live(d, kind, STANDS[i], 1, STELE_V, d.smooth);
                    live(d, kind, STANDS[i], 2, STELE_V, candles(i + 1));
                    put(d, kind, STANDS[i], 0, FRESCO_V, d.chiseled);
                    put(d, kind, STANDS[i], 1, FRESCO_V, d.chiseled);
                    live(d, kind, STANDS[i], 2, FRESCO_V, d.smooth);
                    live(d, kind, STANDS[i], 3, FRESCO_V, candles(i + 1));
                }
            }
            default -> {
                for (int[] p : PILLARS) {
                    for (int i = 0; i < 4 * HIGH; i++) {
                        live(d, kind, p[0] + (i & 1), i / 4, p[1] + (i >> 1 & 1), pillar(i / 4));
                    }
                }
            }
        }
    }

    private static BlockState candles(int count) {
        return Blocks.MAGENTA_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, count).setValue(CandleBlock.LIT, true);
    }

    // --- Sequence ---

    static void register() {
        // before the temple's, which answers for every changing cell
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, DungeonLessons::onUse);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level)) {
                tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> ACTIVE.clear());
    }

    private static boolean solved(ServerLevel level, DungeonSite site, int kind) {
        return (DungeonData.get(level).of(site).lessons >> kind & 1) != 0;
    }

    private static void tick(ServerLevel level) {
        if (level.getGameTime() % 10 == 0) {
            for (ServerPlayer player : level.players()) {
                reopen(level, player);
                final DungeonSite site = player.isSpectator() || !player.isAlive() ? null : DungeonSite.at(player.getBlockX(), player.getBlockZ());
                if (site == null) {
                    continue;
                }
                final BlockPos local = site.toLocal(player.blockPosition());
                for (int kind = 0; kind < 4; kind++) {
                    if (contains(kind, local, 1, WALL - 1) && !solved(level, site, kind)) {
                        final DungeonLessons lesson = ACTIVE.computeIfAbsent(new Key(site, kind), k -> new DungeonLessons(site, k.kind));
                        if (lesson.age == 0) {
                            lesson.set(level);
                        } else if (lesson.paused) {
                            lesson.resume(level);
                        }
                        lesson.paused = false;
                        lesson.empty = 0;
                    }
                }
            }
        }
        if (!ACTIVE.isEmpty()) {
            ACTIVE.values().removeIf(lesson -> !lesson.run(level));
        }
    }

    private BlockPos world(int u, int h, int v) {
        return site.toWorld(at(kind, u, h, v));
    }

    private void show(ServerLevel level, int u, int h, int v, BlockState state) {
        // without notifying the neighbours: a conduit would connect by itself
        level.setBlock(world(u, h, v), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static int panelU(int c) {
        return c % PANEL_W - PANEL_W / 2;
    }

    private static int panelH(int c) {
        return PANEL_H - c / PANEL_W;
    }

    private void panel(ServerLevel level) {
        final BlockPos a = world(0, 1, PANEL_V), b = world(1, 1, PANEL_V);
        final Direction along = Direction.getNearest(b.getX() - a.getX(), 0, b.getZ() - a.getZ());
        final boolean[] flow = grid.flow(arms);
        for (int c = 0; c < arms.length; c++) {
            show(level, panelU(c), panelH(c), PANEL_V, PipeGrid.pipe(ForestDungeon.b("rift_conduit_t2"), arms[c], along, Direction.DOWN));
            show(level, panelU(c), panelH(c), PANEL_V + 1, ForestDungeon.b(flow[c] ? "crystal_dungeon_lamp" : "chiseled_forest_dungeon_bricks"));
        }
        show(level, PANEL_W / 2 + 1, 1, PANEL_V, ForestDungeon.b(grid.solved(arms) ? "magenta_crystal_block" : "geode_shell"));
    }

    private void set(ServerLevel level) {
        // the same puzzle for a given dungeon, even after a restart
        final RandomSource random = RandomSource.create(site.seed() ^ 0x1E550L * (kind + 1));
        switch (kind) {
            case SONG -> {
                final List<Integer> all = new ArrayList<>(List.of(0, 1, 2));
                for (int i = 2; i > 0; i--) {
                    Collections.swap(all, i, random.nextInt(i + 1));
                }
                for (int i = 0; i < 3; i++) {
                    order[i] = all.get(i);
                }
            }
            case CONDUIT -> {
                grid = PipeGrid.make(PANEL_W, PANEL_H, 0, PANEL_H - 1, PANEL_LEAST, random);
                arms = grid.start.clone();
                panel(level);
            }
            case STELES -> {
                symbols[0] = random.nextInt(4);
                symbols[1] = (symbols[0] + 1 + random.nextInt(3)) % 4;
                for (int i = 0; i < 2; i++) {
                    shown[i] = (symbols[i] + 1 + random.nextInt(3)) % 4;
                }
                steles(level);
            }
            default -> {
                // a golem left over from an earlier game
                level.getEntitiesOfClass(BarkGolem.class, box()).forEach(BarkGolem::discard);
                for (int[] p : PILLARS) {
                    for (int i = 0; i < 4 * HIGH; i++) {
                        final BlockPos pos = world(p[0] + (i & 1), i / 4, p[1] + (i >> 1 & 1));
                        if (!level.getBlockState(pos).is(pillar(i / 4).getBlock())) {
                            level.setBlock(pos, pillar(i / 4), Block.UPDATE_ALL);
                        }
                    }
                }
            }
        }
    }

    private void steles(ServerLevel level) {
        for (int i = 0; i < 2; i++) {
            show(level, STANDS[i], 1, STELE_V, ArenaTrial.symbol(shown[i]));
            show(level, STANDS[i], 2, FRESCO_V, ArenaTrial.symbol(symbols[i]));
        }
    }

    /** Someone comes back: the room is as it was left. */
    private void resume(ServerLevel level) {
        if (kind == CONDUIT) {
            panel(level);
        } else if (kind == STELES) {
            steles(level);
        }
        song = 0;
    }

    private AABB box() {
        return AABB.encapsulatingFullBlocks(world(1 - HALF, 0, 1), world(HALF - 1, HIGH - 1, WALL - 1));
    }

    /** False when the room is finished. Empty for a while, it waits: only the golem leaves, broken pillars stay broken. */
    private boolean run(ServerLevel level) {
        final boolean solved = solved(level, site, kind);
        if (solved || !paused && ++empty > PAUSE_TICKS) {
            if (golem != null && !golem.isCrumbling()) {
                golem.discard();
            }
            if (kind == CHARGE) {
                golem = null;
                closed = false;
                waiting = 0;
                close(level, site, false);
            }
            paused = true;
        }
        if (solved || paused) {
            return !solved;
        }
        age++;
        switch (kind) {
            case SONG -> {
                // an abandoned series or a return to the room: the song always starts again
                if (step > 0 && ++idle > SONG_IDLE) {
                    step = 0;
                    song = 0;
                }
                final int beat = step > 0 ? -1 : song++ % 120 - 20;
                if (beat >= 0 && beat < 15 * order.length && beat % 15 == 0) {
                    sing(level, order[beat / 15]);
                }
            }
            case CONDUIT -> {
                final boolean[] flow = grid.flow(arms);
                for (int c = 0; age % 10 == 0 && c < flow.length; c++) {
                    if (flow[c]) {
                        final BlockPos pos = world(panelU(c), panelH(c), PANEL_V);
                        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.02);
                    }
                }
            }
            case CHARGE -> {
                shutIn(level);
                if (closed && (golem == null || golem.isRemoved())) {
                    summon(level);
                }
            }
            default -> {
                // the steles wait
            }
        }
        return true;
    }

    private void sing(ServerLevel level, int crystal) {
        final BlockPos pos = world(CRYSTALS[crystal], 2, CRYSTAL_V);
        level.playSound(null, pos, ArenaTrial.note(crystal), SoundSource.BLOCKS, 2f, 1f);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 0, crystal / 4.0, 0, 0, 1);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 25, 0.5, 0.6, 0.5, 0.05);
    }

    // --- Charge ---

    private void summon(ServerLevel level) {
        golem = RiftCreatures.BARK_GOLEM.get().create(level);
        if (golem == null) {
            return;
        }
        final Vec3 home = Vec3.atBottomCenterOf(world(0, 0, 7)), way = Vec3.atBottomCenterOf(world(0, 0, 1)).subtract(home);
        final float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
        golem.moveTo(home.x, home.y, home.z, yaw, 0);
        golem.yBodyRot = yaw;
        golem.yHeadRot = yaw;
        golem.ram(new BarkGolem.Ram(home, HALF - 0.5, p -> contains(kind, site.toLocal(p), 1, WALL - 1), (body, heading) -> crash(level, body, heading)));
        level.addFreshEntity(golem);
        golem.playSound(SoundContent.GOLEM_SPAWN.get(), 2f, 0.6f);
    }

    /** The entrance closes behind the player; it waits a little for those following, and never closes on anyone. */
    private void shutIn(ServerLevel level) {
        if (closed || age % 5 != 0) {
            return;
        }
        boolean inside = false, near = false, across = false;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) {
                continue;
            }
            final BlockPos local = site.toLocal(player.blockPosition());
            // in Creative, you are not locked in
            inside |= !player.isCreative() && contains(kind, local, 2, WALL - 1);
            across |= contains(kind, local, -1, 1);
            near |= contains(kind, local, -8, 1);
        }
        waiting = inside ? waiting + 5 : 0;
        if (inside && !across && (!near || waiting > 100)) {
            closed = true;
            close(level, site, true);
            level.playSound(null, world(0, 1, 0), SoundContent.ARENA_LOCK.get(), SoundSource.BLOCKS, 2f, 1.2f);
        }
    }

    private static void close(ServerLevel level, DungeonSite site, boolean shut) {
        final BlockState root = shut(CHARGE);
        for (BlockPos p : entrance(ForestDungeon.plan(site))) {
            final BlockPos pos = site.toWorld(p);
            if (level.getBlockState(pos).is(root.getBlock()) != shut) {
                level.levelEvent(2001, pos, Block.getId(root));
                level.setBlock(pos, shut ? root : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /** Roots left after a server stop: whoever arrives through the corridor makes them fall. */
    private static void reopen(ServerLevel level, ServerPlayer player) {
        final DungeonSite site = DungeonSite.at(player.getBlockX(), player.getBlockZ());
        if (site != null && contains(CHARGE, site.toLocal(player.blockPosition()), -8, 0) && !ACTIVE.containsKey(new Key(site, CHARGE))) {
            close(level, site, false);
        }
    }

    private AABB pillarBox(int[] p) {
        return AABB.encapsulatingFullBlocks(world(p[0], 0, p[1]), world(p[0] + 1, HIGH - 1, p[1] + 1));
    }

    private boolean standing(ServerLevel level, int[] p) {
        return level.getBlockState(world(p[0], 0, p[1])).is(pillar(0).getBlock());
    }

    /** The pillar hit by the charging golem collapses; the third one breaks it. */
    private BarkGolem.Crash crash(ServerLevel level, AABB body, Vec3 heading) {
        for (int[] p : PILLARS) {
            final AABB box = pillarBox(p);
            if (!standing(level, p) || !body.inflate(0.4, 0, 0.4).intersects(box) || box.getCenter().subtract(body.getCenter()).multiply(1, 0, 1).dot(heading) <= 0) {
                continue;
            }
            for (int i = 0; i < 4 * HIGH; i++) {
                final BlockPos pos = world(p[0] + (i & 1), i / 4, p[1] + (i >> 1 & 1));
                level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            level.playSound(null, body.getCenter().x, body.getCenter().y, body.getCenter().z, SoundContent.GUARDIAN_SLAM.get(), SoundSource.BLOCKS, 1.5f, 1.3f);
            if (java.util.Arrays.stream(PILLARS).filter(q -> !standing(level, q)).count() >= NEEDED) {
                solve(level);
                return BarkGolem.Crash.BROKEN;
            }
            return BarkGolem.Crash.STUNNED;
        }
        return BarkGolem.Crash.NONE;
    }

    // --- Responses ---

    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !RiftWorld.isRift(level) || event.isCanceled()) {
            return;
        }
        final DungeonSite site = DungeonSite.at(event.getPos().getX(), event.getPos().getZ());
        if (site == null) {
            return;
        }
        final BlockPos local = site.toLocal(event.getPos());
        for (int kind = 0; kind < 4; kind++) {
            // including the cells of the door: the temple has no say in them
            if (!contains(kind, local, 1, WALL) || !ForestDungeon.plan(site).dynamic.contains(local) || level.getBlockState(event.getPos()).isAir()) {
                continue;
            }
            DungeonHeart.stop(event);
            final DungeonLessons lesson = ACTIVE.get(new Key(site, kind));
            if (event.getHand() == InteractionHand.MAIN_HAND && lesson != null && !solved(level, site, kind)) {
                lesson.answer(level, local);
            }
            return;
        }
    }

    private void answer(ServerLevel level, BlockPos local) {
        final BlockPos pos = site.toWorld(local);
        boolean done = false;
        if (kind == SONG) {
            for (int i = 0; i < CRYSTALS.length; i++) {
                if (local.getX() != at(kind, CRYSTALS[i], 0, CRYSTAL_V).getX() || local.getZ() != at(kind, CRYSTALS[i], 0, CRYSTAL_V).getZ()) {
                    continue;
                }
                sing(level, i);
                idle = 0;
                if (order[step] == i) {
                    done = ++step == order.length;
                } else {
                    step = 0;
                    // the song starts again one second later
                    song = 0;
                    level.playSound(null, pos, SoundContent.PUZZLE_WRONG.get(), SoundSource.BLOCKS, 1.5f, 1f);
                }
            }
        } else if (kind == CONDUIT) {
            for (int c = 0; c < arms.length && !done; c++) {
                if (at(kind, panelU(c), panelH(c), PANEL_V).equals(local) || at(kind, panelU(c), panelH(c), PANEL_V + 1).equals(local)) {
                    arms[c] = PipeGrid.turn(arms[c]);
                    panel(level);
                    level.playSound(null, pos, SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 1f, 1f);
                    done = grid.solved(arms);
                }
            }
        } else if (kind == STELES) {
            for (int i = 0; i < STANDS.length; i++) {
                if (local.getX() != at(kind, STANDS[i], 0, STELE_V).getX() || local.getZ() != at(kind, STANDS[i], 0, STELE_V).getZ()) {
                    continue;
                }
                // as in the arena, the first drags the next along
                for (int k = i; k < 2; k++) {
                    shown[k] = (shown[k] + 1) % 4;
                    show(level, STANDS[k], 1, STELE_V, ArenaTrial.symbol(shown[k]));
                }
                level.playSound(null, pos, SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 1f, 0.8f);
                done = java.util.Arrays.equals(shown, symbols);
            }
        }
        if (done) {
            solve(level);
        }
    }

    private void solve(ServerLevel level) {
        final DungeonData data = DungeonData.get(level);
        data.of(site).lessons |= 1 << kind;
        data.setDirty();
        final BlockState shut = shut(kind);
        for (BlockPos p : door(kind)) {
            final BlockPos pos = site.toWorld(p);
            if (level.getBlockState(pos).is(shut.getBlock())) {
                level.levelEvent(2001, pos, Block.getId(shut));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        final BlockPos middle = world(0, 1, WALL);
        level.playSound(null, middle, SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 2f, 1f);
        level.playSound(null, middle, SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 1.5f, 1.2f);
        TheRift.LOGGER.info("Lecon {} apprise dans le donjon en {} {}", kind, site.cx(), site.cz());
    }

    /** Next correct action (world), or null: for tests only, never shown to players. */
    private BlockPos next() {
        if (kind == SONG) {
            return world(CRYSTALS[order[step]], 2, CRYSTAL_V);
        }
        if (kind == CONDUIT) {
            final int c = grid.next(arms);
            return c < 0 ? null : world(panelU(c), panelH(c), PANEL_V);
        }
        for (int i = 0; kind == STELES && i < 2; i++) {
            if (shown[i] != symbols[i]) {
                return world(STANDS[i], 1, STELE_V);
            }
        }
        // next to a standing pillar: that is where to wait for it
        for (int[] p : PILLARS) {
            if (kind == CHARGE && golem != null && standing((ServerLevel) golem.level(), p)) {
                return world(p[0] < 0 ? p[0] - 1 : p[0] + 2, 0, p[1]);
            }
        }
        return null;
    }

    /** For tests. */
    public static BlockPos next(DungeonSite site, int kind) {
        final DungeonLessons lesson = ACTIVE.get(new Key(site, kind));
        return lesson == null || lesson.step == 3 ? null : lesson.next();
    }
}
