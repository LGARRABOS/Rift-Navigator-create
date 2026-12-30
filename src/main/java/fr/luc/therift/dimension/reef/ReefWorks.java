package fr.luc.therift.dimension.reef;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.ReefDungeonContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Mecanique du donjon des recifs : quatre grandes vannes vident le lac etage par etage, chaque etage ouvre une aile, le fond ouvre
 * l'arene. L'etat est dans {@link ReefData}, les blocs sont remis d'accord avec lui par {@link #refresh}. L'eau est posee sans
 * reveiller ses voisines ({@link #QUIET}) : le lac ne coule nulle part.
 */
public final class ReefWorks {
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Ticks entre deux couches d'eau ; quarts de tour pour fermer une grande vanne. */
    private static final int LAYER_TICKS = 10, GREAT_TURNS = 4, ACTIVE = 170, REFRESH_TICKS = 40;
    private static final long SHELL_TICKS = 72000;
    /** Rideaux que change chaque petite vanne. */
    /**
     * Courants que chaque vanne change ; deux vannes devant, une entre le premier et le deuxieme courant, une entre le deuxieme et le troisieme :
     * il faut s'ouvrir un chemin pour les atteindre. Quatre tours au mieux, et jamais d'impasse (les 22 situations possibles ont ete controlees).
     */
    private static final int[] CURTAIN_MASKS = {3, 6, 7, 5};
    /** Bassins que monte chaque vanne de l'ecluse ; un bassin plein se vide. Toute mosaique a une seule suite de tours. */
    private static final int[] BASIN_MASKS = {3, 6, 7};

    /** Tours qu'il faut, en tout, pour remplir les bassins vides comme la mosaique. */
    static int basinTurns(int[] goal) {
        for (int n = 0; n < 64; n++) {
            final int[] turns = {n & 3, n >> 2 & 3, n >> 4 & 3}, level = new int[3];
            for (int v = 0; v < 3; v++) {
                for (int i = 0; i < 3; i++) {
                    level[i] += (BASIN_MASKS[v] >> i & 1) * turns[v];
                }
            }
            if (level[0] % 4 == goal[0] && level[1] % 4 == goal[1] && level[2] % 4 == goal[2]) {
                return turns[0] + turns[1] + turns[2];
            }
        }
        return 0;
    }
    /** Allee seche sous l'eau revenue : du bas de l'escalier au temple, et a la porte de l'arene. */
    private static final double[][] WALK = {{52, 0, 20, 0}, {40, 0, 38, 19}, {38, 19, 30, 30}, {30, 30, 38, 38}};
    /** Tours deja donnes a une grande vanne. */
    private static final Map<ReefSite, int[]> TURNS = new HashMap<>();

    private ReefWorks() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level)) {
                tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ReefWorks::onUse);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            TURNS.clear();
            ReefLessons.clear();
            ReefDive.clear();
            ReefTemple.clear();
            ReefArena.clear();
            ReefScene.clear();
            ReefGates.clear();
        });
        ReefArena.register();
        ReefGates.register();
    }

    private static void tick(ServerLevel level) {
        final Set<ReefSite> sites = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            final ReefSite site = ReefSite.of(fr.luc.therift.dimension.world.GiantIslands.nearest(player.getBlockX(), player.getBlockZ()));
            if (site != null && Math.hypot(player.getX() - site.cx(), player.getZ() - site.cz()) < ACTIVE) {
                sites.add(site);
            }
        }
        final long now = level.getGameTime();
        ReefScene.tick(level);
        ReefGates.tick(level);
        for (ReefSite site : sites) {
            final ReefPlan plan = ReefDungeon.plan(site);
            final ReefData.State state = ReefData.get(level).of(site);
            if (now % LAYER_TICKS == 0) {
                flow(level, site, plan, state);
                lift(level, site, plan, state);
            }
            if (now % 4 == 0) {
                carry(level, site, plan, state);
            }
            if (now % REFRESH_TICKS == 0) {
                refresh(level, site);
            }
            if (now % 20 == 0) {
                ReefScene.discover(level, site, state);
                ReefFoes.tick(level, site, plan, state);
            }
            current(level, site, plan, state);
            ReefDive.tick(level, site, plan, state);
            ReefTemple.tick(level, site, plan, state);
            ReefLessons.tick(level, site, plan, state);
            ReefArena.tick(level, site, state);
        }
    }

    // --- Le lac ---

    static int valves(ReefData.State state) {
        return Integer.bitCount(state.valves);
    }

    private static int goal(ReefData.State state) {
        return state.defeated ? ReefDungeon.WATER[3] : ReefDungeon.WATER[valves(state)];
    }

    /** Le lac monte ou descend encore. */
    static boolean flowing(ReefData.State state) {
        return goal(state) != state.water;
    }

    private static boolean loaded(ServerLevel level, ReefSite site, int reach) {
        for (int x = -reach; x <= reach + 15; x += 16) {
            for (int z = -reach; z <= reach + 15; z += 16) {
                if (!level.isLoaded(site.toWorld(Math.min(x, reach), 50, Math.min(z, reach)))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Une couche d'eau en moins, ou en plus. */
    private static void flow(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        final int goal = goal(state);
        if (goal == state.water && !fading(plan, state) || ReefScene.holds(site, ReefScene.WATER) || !loaded(level, site, ReefDungeon.R)) {
            return;
        }
        fade(level, site, plan, state);
        ReefData.get(level).setDirty();
        if (goal == state.water) {
            return;
        }
        lamps(level, site, state);
        final Vec3 middle = site.point(0, state.water, 0);
        if (goal < state.water) {
            layer(level, site, plan, state, state.water, false);
            state.water--;
            if (state.water % 5 == 0) {
                level.playSound(null, middle.x, middle.y, middle.z, SoundContent.LAKE_DRAIN.get(), SoundSource.BLOCKS, 5f, 0.9f + state.water / 500f);
            }
        } else {
            if (state.water == ReefDungeon.FLOOR) {
                walkway(level, site, plan, state.defeated);
            }
            state.water++;
            layer(level, site, plan, state, state.water, true);
        }
        if (state.water == goal) {
            level.playSound(null, middle.x, middle.y, middle.z, SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 4f, 0.7f);
            refresh(level, site);
        }
    }

    private static void layer(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state, int y, boolean fill) {
        final int r = ReefDungeon.R;
        final Set<Long> falling = new HashSet<>();
        if (!fill) {
            for (int i = 0; i < 5; i++) {
                final int fall = i;
                plan.falls.get(i).forEach(p -> {
                    if (top(plan, state, fall, p) > y) {
                        falling.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
                    }
                });
            }
        }
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (plan.code(x, y, z) != ReefPlan.LAKE) {
                    continue;
                }
                final BlockPos pos = site.toWorld(x, y, z);
                final BlockState old = level.getBlockState(pos);
                if (fill) {
                    if ((!state.defeated || kind(x, y, z) == 0) && old.canBeReplaced()) {
                        level.setBlock(pos, ReefDungeon.water(), QUIET);
                    }
                } else if (old.is(ReefDungeon.water().getBlock())) {
                    level.setBlock(pos, falling.contains(BlockPos.asLong(x, 0, z)) ? ReefDungeon.falling() : Blocks.AIR.defaultBlockState(), QUIET);
                }
            }
        }
        settle(level, site, new BlockPos(-r, y - 1, -r), new BlockPos(r, y + 1, r));
    }

    /** L'eau posee la ne coulera pas. */
    static void settle(ServerLevel level, ReefSite site, BlockPos a, BlockPos b) {
        level.getFluidTicks().clearArea(BoundingBox.fromCorners(site.toWorld(a), site.toWorld(b)));
    }

    /** Chute encore alimentee : celle du colosse tarit avec la quatrieme. */
    private static boolean running(ReefData.State state, int fall) {
        return !state.defeated && (fall < 4 ? fall >= valves(state) : valves(state) < 4);
    }

    /** Une chute se retire de {@link #RETREAT} blocs par couche d'eau ; ses bords partent {@link #NARROW} blocs plus tot par bloc de largeur. */
    private static final int RETREAT = 7, NARROW = 9;

    /** De combien de blocs ce filet est en retard sur le premier parti : le milieu du rideau tarit le dernier. */
    private static int delay(ReefPlan plan, int fall, BlockPos p) {
        final List<BlockPos> all = plan.falls.get(fall);
        double x = 0, z = 0, far = 0;
        for (BlockPos o : all) {
            x += o.getX() / (double) all.size();
            z += o.getZ() / (double) all.size();
        }
        for (BlockPos o : all) {
            far = Math.max(far, Math.hypot(o.getX() - x, o.getZ() - z));
        }
        return (int) (NARROW * (far - Math.hypot(p.getX() - x, p.getZ() - z)));
    }

    /** Bloc le plus haut ou ce filet coule encore. */
    private static int top(ReefPlan plan, ReefData.State state, int fall, BlockPos p) {
        return state.fade[fall] == 0 ? p.getY() : p.getY() - Math.max(0, state.fade[fall] - delay(plan, fall, p));
    }

    private static boolean dried(ReefPlan plan, ReefData.State state, int fall) {
        return plan.falls.get(fall).stream().allMatch(p -> top(plan, state, fall, p) <= state.water);
    }

    private static boolean fading(ReefPlan plan, ReefData.State state) {
        for (int i = 0; i < 5; i++) {
            if (!running(state, i) && !dried(plan, state, i)) {
                return true;
            }
        }
        return false;
    }

    /** Referme d'un cran les chutes dont la vanne est fermee : le rideau se resserre, et son haut tombe vers le lac. */
    private static void fade(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        for (int i = 0; i < 5; i++) {
            if (running(state, i) || dried(plan, state, i)) {
                continue;
            }
            if (state.fade[i] == 0) {
                plan.springs.get(i).forEach(p -> erase(level, site.toWorld(p)));
            }
            final int fall = i;
            final int[] before = plan.falls.get(i).stream().mapToInt(p -> top(plan, state, fall, p)).toArray();
            state.fade[i] += RETREAT;
            for (int k = 0; k < before.length; k++) {
                final BlockPos p = plan.falls.get(i).get(k);
                for (int y = before[k]; y > Math.max(state.water, top(plan, state, i, p)); y--) {
                    erase(level, site.toWorld(p.getX(), y, p.getZ()));
                }
            }
        }
    }

    /** Remet chaque chute comme elle doit etre : pleine jusqu'au lac, ou retiree. Repare aussi les mondes ou elles pendaient dans le vide. */
    private static void falls(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        if (!loaded(level, site, ReefDungeon.R)) {
            return;
        }
        for (int i = 0; i < 5; i++) {
            final boolean dry = !running(state, i) && dried(plan, state, i);
            for (BlockPos p : plan.falls.get(i)) {
                final int top = top(plan, state, i, p);
                for (int y = p.getY(); y > state.water; y--) {
                    final BlockPos pos = site.toWorld(p.getX(), y, p.getZ());
                    final BlockState old = level.getBlockState(pos);
                    if (y > top) {
                        erase(level, pos);
                    } else if (old.isAir() || old != ReefDungeon.falling() && old.is(ReefDungeon.water().getBlock())) {
                        level.setBlock(pos, ReefDungeon.falling(), QUIET);
                    }
                }
            }
            if (dry) {
                plan.springs.get(i).forEach(p -> erase(level, site.toWorld(p)));
            } else if (running(state, i)) {
                for (BlockPos p : plan.springs.get(i)) {
                    final BlockPos pos = site.toWorld(p);
                    final BlockState old = level.getBlockState(pos);
                    if (level.isLoaded(pos) && (old.isAir() || old != ReefDungeon.water() && old.is(ReefDungeon.water().getBlock()))) {
                        level.setBlock(pos, ReefDungeon.water(), QUIET);
                    }
                }
            }
        }
    }

    /**
     * Bloc d'une chute qui coule encore ici : l'eau de Minecraft ne doit pas le recalculer. Rien ne coule au-dessus du haut d'une chute,
     * donc Minecraft la rabotait par le haut et {@link #refresh} la remettait 2 s apres : elle sautait d'un bloc sans fin.
     */
    public static boolean holds(net.minecraft.world.level.Level world, BlockPos pos) {
        if (!(world instanceof ServerLevel level) || !RiftWorld.isRift(level)) {
            return false;
        }
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final ReefPlan plan = ReefDungeon.plan(site);
        if (ReefDungeon.isLift(site.toLocal(pos))) {
            return true;
        }
        final ReefPlan.Fall fall = plan.fallAt(site.localX(pos.getX(), pos.getZ()), site.localZ(pos.getX(), pos.getZ()));
        if (fall == null) {
            return false;
        }
        final ReefData.State state = ReefData.get(level).of(site);
        return pos.getY() > state.water && pos.getY() <= top(plan, state, fall.which(), fall.top());
    }

    /** Donjons batis avant le 30 decembre 2026 : les vannes des bassins entraient dans le sol, et une colonne cachait la derniere. */
    private static void raiseValves(ServerLevel level, ReefSite site, ReefPlan plan) {
        for (BlockPos p : plan.basinValves) {
            final BlockPos pos = site.toWorld(p), low = pos.below(), wall = site.toWorld(p.east());
            if (!level.isLoaded(pos) || !level.isLoaded(wall) || !level.getBlockState(low).is(ReefDungeonContent.VALVE.get()) || !level.getBlockState(pos).isAir()) {
                continue;
            }
            final BlockState valve = level.getBlockState(low), glass = level.getBlockState(wall);
            level.setBlock(low, Blocks.AIR.defaultBlockState(), QUIET);
            level.setBlock(pos, valve, QUIET);
            level.setBlock(wall, level.getBlockState(wall.below()), QUIET);
            level.setBlock(wall.below(), glass, QUIET);
            for (int side = -1; side <= 1; side += 2) {
                for (int k = -1; k <= 5; k++) {
                    final int x = p.getX() - 5 + side * 4;
                    final BlockPos from = site.toWorld(x, p.getY() + k, ReefDungeon.LOCK_POST - 1), to = site.toWorld(x, p.getY() + k, ReefDungeon.LOCK_POST);
                    if (level.isLoaded(from) && level.isLoaded(to) && !level.getBlockState(from).isAir() && level.getBlockState(to).isAir()) {
                        level.setBlock(to, level.getBlockState(from), QUIET);
                        level.setBlock(from, Blocks.AIR.defaultBlockState(), QUIET);
                    }
                }
            }
        }
    }

    private static void erase(ServerLevel level, BlockPos pos) {
        if (level.isLoaded(pos) && level.getBlockState(pos).is(ReefDungeon.water().getBlock())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
        }
    }

    // --- Le passage a sec, apres la victoire ---

    /** Case du lac une fois l'eau revenue : 0, eau ; 1, air ; 2, verre. */
    static int kind(int x, int y, int z) {
        final double r = Math.hypot(x, z);
        if (r <= ReefDungeon.HALL - 1.6 && y <= 56) {
            return 1; // rez-de-chaussee du temple
        }
        double near = 99;
        for (double[] s : WALK) {
            final double dx = s[2] - s[0], dz = s[3] - s[1], t = Math.clamp(((x - s[0]) * dx + (z - s[1]) * dz) / (dx * dx + dz * dz), 0, 1);
            near = Math.min(near, Math.hypot(x - s[0] - t * dx, z - s[1] - t * dz));
        }
        if (near <= 2 && y <= ReefDungeon.FLOOR + 4) {
            return 1;
        }
        return near <= 3.2 && y <= ReefDungeon.FLOOR + 5 || r <= ReefDungeon.HALL + 0.4 ? 2 : 0;
    }

    private static BlockState glass() {
        return ReefDungeonContent.GLASS.get().defaultBlockState();
    }

    /** Passage de verre au sec, seulement apres la victoire ; avant, le lac ne remonte que par une repetition de debogage et ne doit rien laisser. */
    private static void walkway(ServerLevel level, ReefSite site, ReefPlan plan, boolean built) {
        for (int x = -ReefDungeon.R; x <= ReefDungeon.R; x++) {
            for (int z = -ReefDungeon.R; z <= ReefDungeon.R; z++) {
                for (int y = ReefDungeon.FLOOR + 1; y <= ReefDungeon.WATER[3]; y++) {
                    if (plan.code(x, y, z) == ReefPlan.LAKE && kind(x, y, z) == 2) {
                        final BlockPos pos = site.toWorld(x, y, z);
                        if (built) {
                            level.setBlock(pos, glass(), QUIET);
                        } else if (level.getBlockState(pos).is(glass().getBlock())) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
                        }
                    }
                }
            }
        }
    }

    static boolean isWalkway(ReefPlan plan, BlockPos p) {
        return plan.code(p) == ReefPlan.LAKE && p.getY() > ReefDungeon.FLOOR && p.getY() <= ReefDungeon.WATER[3] && kind(p.getX(), p.getY(), p.getZ()) == 2;
    }

    // --- Portes et blocs qui suivent l'etat ---

    private static boolean isOpen(ReefSite site, ReefData.State s, String gate) {
        // une cinematique va la montrer : elle s'ouvre sous la camera
        if (ReefScene.holds(site, gate)) {
            return false;
        }
        if (gate.startsWith("tower")) {
            final int i = gate.charAt(5) - '0';
            return i == 3 ? s.drained() : s.defeated || s.water <= ReefDungeon.WATER[i + 1];
        }
        if (gate.startsWith("wing")) {
            return isWingOpen(s, gate.charAt(4) - '0');
        }
        if (gate.startsWith("temple")) {
            return (s.temple >> gate.charAt(6) - '0' & 1) != 0 || s.rung || s.defeated;
        }
        if (gate.startsWith("lesson")) {
            return (s.lessons >> gate.charAt(6) - '0' & 1) != 0;
        }
        return switch (gate) {
            case ReefDungeon.BOTTOM -> s.open();
            case ReefDungeon.ARENA -> !ReefArena.closed(site, false);
            case ReefDungeon.SOURCE -> isSourceOpen(s);
            case ReefDungeon.FOUNTAIN -> s.defeated;
            case ReefDungeon.SLAB -> s.slab;
            case ReefDungeon.PEARLS -> s.deepDefeated;
            case "canals" -> s.curtains == 0;
            case "wheels" -> s.wheels == 7;
            case ReefDungeon.DIVE -> s.dive || (s.lessons & 8) != 0 || (s.valves & 8) != 0 || s.defeated;
            default -> false;
        };
    }

    /** L'aile est accessible : le lac est descendu sous sa corniche. Les jardins (0) le sont depuis le debut. */
    static boolean isWingOpen(ReefData.State s, int wing) {
        return wing <= 0 || s.defeated || s.water <= ReefDungeon.WATER[wing];
    }

    /** Lumiere sans source devant la grande porte du fond, tres sombre alors que la salle derriere est claire ; retiree avant que l'eau revienne. */
    private static void lamps(ServerLevel level, ReefSite site, ReefData.State s) {
        final int y = ReefDungeon.FLOOR + 9;
        final boolean on = goal(s) < y;
        if (s.water >= y) {
            return;
        }
        for (BlockPos p : List.of(new BlockPos(28, y, 28), new BlockPos(32, y, 24), new BlockPos(24, y, 32))) {
            final BlockPos pos = site.toWorld(p);
            if (level.isLoaded(pos) && (on ? level.getBlockState(pos).isAir() : level.getBlockState(pos).is(Blocks.LIGHT))) {
                level.setBlock(pos, on ? Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 13) : Blocks.AIR.defaultBlockState(), QUIET);
            }
        }
    }

    /** Remet portes, rideaux, roues, puits, sceaux et coquillages d'accord avec l'avancement. */
    public static void refresh(ServerLevel level, ReefSite site) {
        final ReefPlan plan = ReefDungeon.plan(site);
        final ReefData.State s = ReefData.get(level).of(site);
        plan.gates.keySet().forEach(name -> gate(level, site, name));
        falls(level, site, plan, s);
        raiseValves(level, site, plan);
        lamps(level, site, s);
        if (s.water <= ReefDungeon.FLOOR || s.defeated) {
            // la salle du gong n'a de lampes que derriere lui : lumiere sans source, devant le gong et au-dessus de la dalle
            for (BlockPos p : List.of(ReefDungeon.gong().offset(4, 1, 0), new BlockPos(3, ReefDungeon.FLOOR + 5, 0), new BlockPos(0, ReefDungeon.FLOOR + 5, -6))) {
                final BlockPos pos = site.toWorld(p);
                if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 13), QUIET);
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            final boolean on = (s.curtains >> i & 1) != 0;
            final List<BlockPos> cells = plan.curtains.get(i);
            if (cells.isEmpty() || !level.isLoaded(site.toWorld(cells.getFirst())) || !level.isLoaded(site.toWorld(cells.getLast()))) {
                continue;
            }
            boolean changed = false;
            for (BlockPos p : cells) {
                final BlockPos pos = site.toWorld(p);
                final BlockState old = level.getBlockState(pos), wanted = on ? ReefDungeon.falling() : Blocks.AIR.defaultBlockState();
                if (old != wanted && (old.isAir() || old.is(wanted.getBlock()) || old.is(ReefDungeon.water().getBlock()))) {
                    level.setBlock(pos, wanted, QUIET);
                    changed = true;
                }
            }
            if (changed) {
                settle(level, site, cells.getFirst().offset(0, 0, -1), cells.getLast().offset(0, 0, 1));
            }
        }
        jets(level, site, plan, s);
        for (int i = 0; i < plan.wheels.size(); i++) {
            property(level, site.toWorld(plan.wheels.get(i)), ReefDungeonContent.WHEEL.get(), ReefDungeonContent.WheelBlock.TURNING, (s.wheels >> i & 1) != 0);
        }
        for (int i = 0; i < 4; i++) {
            if (plan.seals[i] != null) {
                property(level, site.toWorld(plan.seals[i]), ReefDungeonContent.BELL.get(), ReefDungeonContent.BellBlock.READY, (s.seals >> i & 1) == 0);
            }
        }
        // tous les coquillages se rouvrent ensemble, quelques jours apres le premier ramasse
        if (s.shellsAt != 0 && level.getGameTime() >= s.shellsAt && !plan.shells.isEmpty() && level.isLoaded(site.toWorld(plan.shells.getFirst()))) {
            s.shellsAt = 0;
            plan.shells.forEach(p -> property(level, site.toWorld(p), ReefDungeonContent.SHELL.get(), ReefDungeonContent.ShellBlock.OPEN, true));
            ReefData.get(level).setDirty();
        }
        ReefDive.lamps(level, site, plan, s);
        ReefTemple.refresh(level, site, plan, s);
        well(level, site, plan, s);
    }

    /**
     * Salle des roues : six jets a partager entre trois roues. Chaque roue tourne si assez d'eau tombe sur elle (un, deux ou trois jets,
     * selon sa taille) ; sa vanne envoie autant de jets a la roue suivante. Six en tout : elles ne tournent ensemble que si rien ne tombe a cote.
     */
    static final int[] NEED = {1, 2, 3}, FIRST_JETS = {3, 3, 0};
    private static final int JETS = 4;

    static int driven(ReefData.State s) {
        int all = 0;
        for (int i = 0; i < 3; i++) {
            all |= s.jets[i] >= NEED[i] ? 1 << i : 0;
        }
        return all;
    }

    private static void jets(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        final BlockState fall = ReefDungeon.falling(), air = Blocks.AIR.defaultBlockState();
        for (int i = 0; i < plan.jets.size(); i++) {
            final List<BlockPos> holes = plan.jets.get(i);
            for (int k = 0; k < holes.size(); k++) {
                final BlockPos hole = holes.get(k), top = site.toWorld(hole);
                if (!level.isLoaded(top)) {
                    continue;
                }
                final BlockState shut = plan.state(plan.code(hole)), old = level.getBlockState(top);
                final boolean on = k < s.jets[i];
                if (!old.is(shut.getBlock()) && !old.is(fall.getBlock()) || on == old.is(fall.getBlock())) {
                    continue; // deja fait, ou donjon genere avant les rigoles
                }
                level.setBlock(top, on ? fall : shut, QUIET);
                BlockPos p = hole.below();
                for (; plan.code(p) == ReefPlan.AIR; p = p.below()) {
                    final BlockPos pos = site.toWorld(p);
                    if (level.getBlockState(pos).isAir() || level.getBlockState(pos).is(fall.getBlock())) {
                        level.setBlock(pos, on ? fall : air, QUIET);
                    }
                }
                settle(level, site, hole.offset(-1, 2, -1), p.offset(1, -1, 1));
            }
        }
    }

    private static <T extends Comparable<T>> void property(ServerLevel level, BlockPos pos, Block block,
                                                           net.minecraft.world.level.block.state.properties.Property<T> property, T value) {
        if (level.isLoaded(pos)) {
            final BlockState old = level.getBlockState(pos);
            if (old.is(block) && !old.getValue(property).equals(value)) {
                level.setBlock(pos, old.setValue(property, value), QUIET);
            }
        }
    }

    /** A deux cases ou moins d'une porte : tout bloc pose la serait efface, ou generait le passage. */
    public static boolean nearGate(ReefSite site, BlockPos local) {
        return ReefDungeon.plan(site).gates.values().stream().flatMap(List::stream).anyMatch(p -> local.getX() >= p.getX() - 2 && local.getX() <= p.getX() + 2
                && local.getY() >= p.getY() - 2 && local.getY() <= p.getY() + 2 && local.getZ() >= p.getZ() - 2 && local.getZ() <= p.getZ() + 2);
    }

    /** @param held seulement preparee, encore immobile : une scene la montrera bientot, et le client dessine deja ce qu'elle cache */
    static boolean raise(ServerLevel level, ReefSite site, String name, boolean held) {
        final List<BlockPos> shut = ReefDungeon.plan(site).gate(name).stream().map(site::toWorld).toList();
        // fermee en entier ; deja entamee avant un redemarrage, elle s'ouvre sans facon
        return ReefGates.slides(name) && !ReefGates.moving(site, name) && !shut.isEmpty() && shut.stream().allMatch(level::isLoaded)
                && shut.stream().allMatch(p -> !level.getBlockState(p).is(Blocks.BARRIER) && !level.getBlockState(p).getCollisionShape(level, p).isEmpty())
                && ReefGates.open(level, site, name, shut, held);
    }

    /** Ouvre ou ferme une porte selon l'etat ; vrai si un bloc a change. */
    static boolean gate(ServerLevel level, ReefSite site, String name) {
        final ReefPlan plan = ReefDungeon.plan(site);
        final ReefData.State s = ReefData.get(level).of(site);
        final boolean open = isOpen(site, s, name);
        final BlockState grille = ReefDungeonContent.GRILLE.get().defaultBlockState();
        if (name.equals(ReefDungeon.DIVE) && !open && (!level.isLoaded(site.toWorld(plan.diveValves.getFirst()))
                || !level.getBlockState(site.toWorld(plan.diveValves.getFirst())).is(ReefDungeonContent.VALVE.get()))) {
            return false; // donjon bati avant cette epreuve : la salle reste ouverte
        }
        if (ReefGates.moving(site, name)) {
            if (open) {
                ReefGates.release(site, name);
                return false;
            }
            if (ReefGates.held(site, name)) {
                return false;
            }
            ReefGates.stop(site, name);
        }
        if (open && !(name.equals(ReefDungeon.BOTTOM) && s.defeated) && raise(level, site, name, false)) {
            return true;
        }
        boolean changed = false;
        BlockPos last = null;
        for (BlockPos p : plan.gate(name)) {
            final BlockPos pos = site.toWorld(p);
            if (!level.isLoaded(pos)) {
                return false;
            }
            BlockState wanted = open ? Blocks.AIR.defaultBlockState() : plan.code(p) <= ReefPlan.LAKE ? grille : site.orient(plan.state(plan.code(p)));
            // l'eau est revenue : la grande porte ne garde que son allee
            if (open && name.equals(ReefDungeon.BOTTOM) && s.defeated && kind(p.getX(), p.getY(), p.getZ()) != 1) {
                wanted = glass();
            }
            if (open && name.equals(ReefDungeon.DIVE)) {
                wanted = ReefDungeon.water();
            }
            final BlockState old = level.getBlockState(pos);
            if (old != wanted && old.is(wanted.getBlock()) && old.is(ReefDungeonContent.SLUICE.get())) {
                level.setBlock(pos, wanted, QUIET); // monde d'avant : place des coquilles
            }
            if (!old.is(wanted.getBlock()) && !(wanted.isAir() && old.getCollisionShape(level, pos).isEmpty())) {
                if (wanted.isAir() && level.random.nextInt(4) == 0) {
                    level.levelEvent(2001, pos, Block.getId(old));
                }
                level.setBlock(pos, wanted, QUIET);
                changed = true;
                last = pos;
            }
        }
        if (changed) {
            level.playSound(null, last, open ? SoundContent.DUNGEON_DOOR_OPEN.get() : SoundContent.ARENA_LOCK.get(), SoundSource.BLOCKS, 2.5f, 1f);
        }
        return changed;
    }

    /** Blocs d'eau du conduit de l'ecluse, du sol de la salle a celui du temple de la source. */
    static final int LIFT = 15;

    /** L'ecluse des jardins est ouverte : son enigme, ou n'importe quel progres d'avant elle (anciens mondes). */
    static boolean isSourceOpen(ReefData.State s) {
        return s.well && s.lift >= LIFT || (s.lessons & 1) != 0 || (s.valves & 1) != 0 || s.defeated;
    }

    /** Bassins et conduit a la hauteur voulue. */
    private static void well(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (plan.well.isEmpty() || !level.isLoaded(site.toWorld(plan.well.getFirst())) || !level.isLoaded(site.toWorld(plan.basins.getFirst().getFirst()))) {
            return;
        }
        if (isSourceOpen(s)) {
            s.lift = LIFT;
        }
        final int floor = plan.well.getFirst().getY();
        for (BlockPos p : plan.well) {
            // tant qu'elle monte, l'eau tombe du haut du conduit par deux filets, contre le mur du fond
            final boolean pours = s.well && s.lift < LIFT && p.getY() - floor >= s.lift && p.getZ() == plan.well.getLast().getZ() && Math.abs(p.getX() - ReefDungeon.GARDEN) == 1;
            if (pours) {
                final BlockPos pos = site.toWorld(p);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, ReefDungeon.falling(), QUIET);
                }
            } else if (p.getY() - floor < s.lift) {
                film(level, site.toWorld(p), 4);
            } else {
                soak(level, site.toWorld(p), false);
            }
        }
        for (int i = 0; i < 3; i++) {
            for (BlockPos p : plan.basins.get(i)) {
                soak(level, site.toWorld(p), p.getY() - floor < (s.well ? plan.basinGoal[i] : s.basins[i]));
            }
        }
        // rien ne coule par la porte du conduit
        final BlockPos a = plan.well.getFirst(), b = plan.well.getLast();
        for (int x = a.getX() - 1; x <= b.getX() + 1; x++) {
            for (int z = a.getZ() + 1; z <= a.getZ() + 14; z++) {
                for (int y = floor; y < floor + 3; y++) {
                    if (plan.code(x, y, z) == ReefPlan.AIR && !plan.well.contains(new BlockPos(x, y, z))) {
                        soak(level, site.toWorld(x, y, z), false);
                    }
                }
            }
        }
        settle(level, site, a.offset(-10, -1, -4), new BlockPos(b.getX() + 10, b.getY() + 1, -60));
    }

    /** L'eau monte d'un bloc a la fois une fois les trois bassins regles ; en haut, la grille du temple s'ouvre. */
    private static void lift(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (!s.well || s.lift >= LIFT || !level.isLoaded(site.toWorld(plan.well.getFirst()))) {
            return;
        }
        s.lift++;
        ReefData.get(level).setDirty();
        well(level, site, plan, s);
        play(level, site.toWorld(plan.well.getFirst().above(s.lift)), SoundContent.LAKE_DRAIN.get(), 1.5f, 0.8f + 0.04f * s.lift);
        if (s.lift == LIFT) {
            gate(level, site, ReefDungeon.SOURCE);
        }
    }

    /** L'eau du conduit porte le joueur jusqu'en haut ; s'accroupir laisse redescendre. */
    private static void carry(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        final int[] t = ReefDungeon.LIFT;
        if (ReefTemple.isBuilt(level, site, plan)) {
            carry(level, site, new BlockPos(t[0] - 1, ReefDungeon.FLOOR + 1, t[1] - 1), new BlockPos(t[0] + 1, 0, t[1] + 1), ReefDungeon.BELFRY - ReefDungeon.FLOOR - 1);
        }
        if (s.lift != 0 && !plan.well.isEmpty()) {
            carry(level, site, plan.well.getFirst(), plan.well.getLast(), s.lift);
        }
    }

    private static void carry(ServerLevel level, ReefSite site, BlockPos a, BlockPos b, int height) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isShiftKeyDown() || player.getAbilities().flying) {
                continue;
            }
            final Vec3 at = site.local(player.position());
            if (at.x > Math.min(a.getX(), b.getX()) - 0.5 && at.x < Math.max(a.getX(), b.getX()) + 0.5 && at.z > Math.min(a.getZ(), b.getZ()) - 0.5
                    && at.z < Math.max(a.getZ(), b.getZ()) + 0.5 && at.y > a.getY() - 0.5 && at.y < a.getY() + height - 1.2) {
                final Vec3 speed = player.getDeltaMovement();
                player.setDeltaMovement(speed.x, 0.32, speed.z);
                player.hurtMarked = true;
                player.resetFallDistance();
                player.setAirSupply(player.getMaxAirSupply());
                level.sendParticles(ParticleTypes.BUBBLE, player.getX(), player.getY(), player.getZ(), 3, 0.5, 0.3, 0.5, 0.05);
            }
        }
    }

    // --- Le courant des rideaux ---

    private static void current(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        if (state.curtains == 0) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator() || level != player.serverLevel()) {
                continue;
            }
            final Vec3 at = site.local(player.position());
            for (int i = 0; i < 3; i++) {
                if ((state.curtains >> i & 1) == 0) {
                    continue;
                }
                final BlockPos a = plan.curtains.get(i).getFirst(), b = plan.curtains.get(i).getLast();
                final double off = at.z - a.getZ() - 0.5;
                if (Math.abs(off) < 0.9 && at.x > Math.min(a.getX(), b.getX()) - 0.8 && at.x < Math.max(a.getX(), b.getX()) + 0.8 && at.y > a.getY() - 1 && at.y < b.getY() + 1) {
                    // les ailes s'eloignent du lac vers +z : on est repousse du cote d'ou l'on vient
                    final Vec3 out = site.point(0, 0, off > 0 ? 1 : -1).subtract(site.point(0, 0, 0)).scale(0.6);
                    player.setDeltaMovement(out.x, 0.12, out.z);
                    player.hurtMarked = true;
                }
            }
        }
    }

    // --- Creatures du plan ---

    @org.jetbrains.annotations.Nullable
    static Entity spawn(ServerLevel level, ResourceLocation type, BlockPos pos) {
        final Entity entity = BuiltInRegistries.ENTITY_TYPE.get(type).create(level);
        if (entity == null) {
            return null;
        }
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        if (entity instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(entity);
        return entity;
    }

    /** Remplit ou vide une case ; les vannes et les cloches restent, noyees. Rien d'autre n'est touche. */
    static void soak(ServerLevel level, BlockPos pos, boolean fill) {
        final BlockState old = level.getBlockState(pos);
        if (old.hasProperty(ReefDungeonContent.WET)) {
            level.setBlock(pos, old.setValue(ReefDungeonContent.WET, fill), QUIET);
        } else if (fill ? old.isAir() : old.is(ReefDungeon.water().getBlock())) {
            level.setBlock(pos, fill ? ReefDungeon.water() : Blocks.AIR.defaultBlockState(), QUIET);
        }
    }

    /** Nappe d'eau qui n'a pas encore atteint le haut de sa couche : {@code step} quarts de bloc. */
    static void film(ServerLevel level, BlockPos pos, int step) {
        final BlockState old = level.getBlockState(pos), wanted = ReefDungeon.water().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8 - 2 * step);
        if (old != wanted && (old.isAir() || old.is(wanted.getBlock()))) {
            level.setBlock(pos, wanted, QUIET);
        }
    }

    // --- Clics ---

    static void stop(PlayerInteractEvent.RightClickBlock event) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** Tourne la vanne d'un cran, avec son bruit. */
    static void turn(ServerLevel level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        if (state.is(ReefDungeonContent.VALVE.get())) {
            level.setBlock(pos, state.cycle(ReefDungeonContent.ValveBlock.TURN), QUIET);
        }
        play(level, pos, SoundContent.PUZZLE_TURN.get(), 1.5f, 0.8f);
        final Vec3 at = Vec3.atCenterOf(pos);
        level.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y, at.z, 12, 0.4, 0.4, 0.4, 0.1);
    }

    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !RiftWorld.isRift(level) || event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        final BlockPos pos = event.getPos();
        final BlockState block = level.getBlockState(pos);
        final boolean chest = block.is(Blocks.CHEST);
        if (!chest && !block.is(ReefDungeonContent.VALVE.get()) && !block.is(ReefDungeonContent.BELL.get()) && !block.is(ReefDungeonContent.GONG.get())
                && !block.is(ReefDungeonContent.SHELL.get()) && !block.is(ReefTemple.metal().getBlock())) {
            return;
        }
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return;
        }
        final ReefPlan plan = ReefDungeon.plan(site);
        final BlockPos p = site.toLocal(pos);
        final ReefData data = ReefData.get(level);
        final ReefData.State s = data.of(site);
        // rien ne marche dans une aile avant que le lac y donne acces
        if (!isWingOpen(s, plan.wingOf(p)) && (chest || plan.dynamic.contains(p))) {
            stop(event);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 0.6f);
            }
            return;
        }
        if (chest) {
            if (p.equals(plan.guardians) && s.seals != 15) {
                stop(event);
                if (event.getHand() == InteractionHand.MAIN_HAND) {
                    NoticePayload.show(player, "guardians_locked", Integer.bitCount(s.seals));
                    play(level, pos, SoundContent.PUZZLE_WRONG.get(), 1f, 0.8f);
                }
            }
            return;
        }
        if (!plan.dynamic.contains(p) || block.is(ReefTemple.metal().getBlock()) && !ReefTemple.isBell(plan, p)) {
            return;
        }
        stop(event);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (block.is(ReefDungeonContent.GONG.get())) {
            gong(level, site, s, pos);
        } else if (block.is(ReefDungeonContent.SHELL.get())) {
            shell(level, site, s, pos, player);
        } else if (block.is(ReefDungeonContent.BELL.get())) {
            bell(level, site, plan, s, pos, p, player);
        } else if (ReefTemple.isBell(plan, p)) {
            ReefTemple.ring(level, site, s);
        } else if (ReefTemple.useValve(level, site, plan, s, p)) {
            data.setDirty();
        } else if (!ReefArena.useValve(level, site, p, player) && !ReefLessons.useValve(level, site, plan, s, p, player)) {
            valve(level, site, plan, s, pos, p, player);
        }
        data.setDirty();
    }

    private static void valve(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos pos, BlockPos p, ServerPlayer player) {
        for (int i = 0; i < 4; i++) {
            if (!p.equals(plan.valves[i])) {
                continue;
            }
            if ((s.valves >> i & 1) != 0 || flowing(s)) {
                play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 0.7f);
                return;
            }
            turn(level, pos);
            final int[] turns = TURNS.computeIfAbsent(site, k -> new int[4]);
            if (++turns[i] >= GREAT_TURNS) {
                turns[i] = 0;
                closeGreatValve(level, site, i, player);
            }
            return;
        }
        final int curtain = plan.curtainValves.indexOf(p), wheel = plan.wheelValves.indexOf(p);
        if (curtain >= 0) {
            turn(level, pos);
            if (s.curtains != 0) {
                s.curtains ^= CURTAIN_MASKS[curtain];
                if (s.curtains == 0) {
                    play(level, pos, SoundContent.PUZZLE_SOLVED.get(), 2f, 1f);
                }
            }
            refresh(level, site);
        } else if (wheel >= 0) {
            turn(level, pos);
            if (s.wheels != 7) {
                final int next = (wheel + 1) % 3, amount = NEED[wheel];
                if (s.jets[wheel] >= amount && s.jets[next] + amount <= JETS) {
                    s.jets[wheel] -= amount;
                    s.jets[next] += amount;
                    s.wheels = driven(s);
                    play(level, pos, s.wheels == 7 ? SoundContent.PUZZLE_SOLVED.get() : SoundContent.LAKE_DRAIN.get(), 2f, s.wheels == 7 ? 1f : 1.4f);
                } else {
                    play(level, pos, SoundContent.PUZZLE_WRONG.get(), 1f, 1f);
                }
            }
            refresh(level, site);
        } else if (plan.diveValves.contains(p)) {
            ReefDive.turn(level, site, plan, s, pos, plan.diveValves.indexOf(p));
        } else if (plan.basinValves.contains(p)) {
            if (isSourceOpen(s) || s.well) {
                play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 1f);
                return;
            }
            turn(level, pos);
            final int i = plan.basinValves.indexOf(p);
            for (int k = 0; k < 3; k++) {
                s.basins[k] = (s.basins[k] + (BASIN_MASKS[i] >> k & 1)) % 4;
            }
            play(level, pos, SoundContent.PUZZLE_NOTE_1.get(), 1.2f, 0.7f + 0.2f * s.basins[i]);
            if (java.util.Arrays.equals(s.basins, plan.basinGoal)) {
                s.well = true;
                play(level, pos, SoundContent.PUZZLE_SOLVED.get(), 2f, 1f);
            }
            well(level, site, plan, s);
        } else {
            turn(level, pos);
        }
    }

    /** Une grande vanne vient de se fermer : une chute tarit, le lac descend d'un etage. */
    public static void closeGreatValve(ServerLevel level, ReefSite site, int i, @org.jetbrains.annotations.Nullable ServerPlayer player) {
        final ReefPlan plan = ReefDungeon.plan(site);
        final ReefData data = ReefData.get(level);
        final ReefData.State s = data.of(site);
        if ((s.valves >> i & 1) != 0) {
            return;
        }
        s.valves |= 1 << i;
        data.setDirty();
        final int count = valves(s);
        play(level, site.toWorld(plan.valves[i]), SoundContent.PUZZLE_SOLVED.get(), 3f, 0.8f);
        ReefScene.lake(level, site, player, count);
        fr.luc.therift.TheRift.LOGGER.info("Donjon des recifs {} {} : vanne {} fermee, {} sur 4", site.cx(), site.cz(), i, count);
    }

    private static void bell(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos pos, BlockPos p, ServerPlayer player) {
        for (int i = 0; i < 4; i++) {
            if (p.equals(plan.seals[i])) {
                if ((s.seals >> i & 1) == 0) {
                    s.seals |= 1 << i;
                    play(level, pos, SoundContent.TIDE_BELL.get(), 2f, 1.2f);
                    NoticePayload.show(player, "guardians_locked", Integer.bitCount(s.seals));
                    refresh(level, site);
                }
                return;
            }
        }
        ReefArena.ring(level, site, p, player);
    }

    static void gong(ServerLevel level, ReefSite site, ReefData.State s, BlockPos pos) {
        play(level, pos, SoundContent.REEF_GONG.get(), 4f, s.defeated ? 1f : 0.6f);
        if (s.defeated && !s.slab) {
            s.slab = true;
            if (!ReefScene.gong(level, site)) {
                fr.luc.therift.dimension.rift.Cinematic.later(level, 40, () -> refresh(level, site));
            }
        }
    }

    private static void shell(ServerLevel level, ReefSite site, ReefData.State s, BlockPos pos, ServerPlayer player) {
        final BlockState state = level.getBlockState(pos);
        if (!state.getValue(ReefDungeonContent.ShellBlock.OPEN)) {
            NoticePayload.show(player, "shell_closed");
            return;
        }
        level.setBlock(pos, state.setValue(ReefDungeonContent.ShellBlock.OPEN, false), QUIET);
        if (s.shellsAt == 0) {
            s.shellsAt = level.getGameTime() + SHELL_TICKS;
        }
        play(level, pos, SoundContent.HERMIT_CLAW.get(), 0.8f, 1.6f);
        final var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, fr.luc.therift.TheRift.id("gameplay/giant_shell")));
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.GIFT);
        for (ItemStack stack : table.getRandomItems(params)) {
            Block.popResource(level, pos.above(), stack);
        }
    }

    // --- Remise a zero (debug, voir ReefRegrow) ---

    /** Oublie tout l'avancement et ses creatures. */
    static void forget(ServerLevel level, ReefSite site) {
        ReefData.get(level).reset(site);
        TURNS.remove(site);
        ReefDungeon.plan(site).gates.keySet().forEach(name -> ReefGates.stop(site, name));
        ReefLessons.forget(site);
        ReefDive.forget(site);
        ReefTemple.forget(site);
        ReefArena.forget(level, site);
    }

    /** Recopie la part du plan d'un tronçon. */
    static void paste(ServerLevel level, ReefSite site, net.minecraft.world.level.ChunkPos c) {
        final BoundingBox box = new BoundingBox(Math.max(c.getMinBlockX(), site.cx() - ReefSite.REACH), ReefPlan.MIN_Y, Math.max(c.getMinBlockZ(), site.cz() - ReefSite.REACH),
                Math.min(c.getMaxBlockX(), site.cx() + ReefSite.REACH), ReefPlan.MIN_Y + ReefPlan.SIZE_Y - 1, Math.min(c.getMaxBlockZ(), site.cz() + ReefSite.REACH));
        if (box.minX() <= box.maxX() && box.minZ() <= box.maxZ()) {
            ReefStructure.paste(level, site, box, QUIET);
            level.getFluidTicks().clearArea(box);
        }
    }
}
