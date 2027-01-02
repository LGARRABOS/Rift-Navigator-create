package team.useless.therift.dimension.reef;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.DeepHermit;
import team.useless.therift.dimension.entity.HermitBoss;
import team.useless.therift.dimension.entity.MossCrab;
import team.useless.therift.dimension.entity.ReefCreatures;
import team.useless.therift.dimension.entity.ReefHermit;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.travel.RiftGlider;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The two arenas of the reef dungeon: that of the Lagoon Hermit, hung above the void, and the cistern of the Deep Hermit. Each
 * lays its boss asleep in the middle when a player approaches, closes during the fight and fills with water.
 */
public final class ReefArena {
    /** A closed arena. */
    private record Key(ReefSite site, boolean deep) {
    }

    private static final Set<Key> LOCKED = new HashSet<>();
    /** Silent bells of the cistern: time when they light up again. */
    private static final java.util.Map<BlockPos, Long> SILENT = new java.util.HashMap<>();
    private static final int BELL_TICKS = 400;
    /** Arenas draining: layer to remove next. The water drops one layer at a time (the team, 29 December 2026). */
    private static final java.util.Map<Key, Integer> EBB = new java.util.HashMap<>();
    private static final int EBB_TICKS = 16, LAYERS = 6;

    private ReefArena() {
    }

    static void clear() {
        LOCKED.clear();
        SILENT.clear();
        EBB.clear();
        FILL.clear();
        FILMED.clear();
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent event) -> {
            if (event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand
                    || !(event.getEntity().level() instanceof ServerLevel level)) {
                return;
            }
            final BlockPos from = event.getEntity().blockPosition(), to = BlockPos.containing(event.getTarget());
            if (isLocked(level, from) != isLocked(level, to)) {
                event.setCanceled(true);
                if (event.getEntity() instanceof ServerPlayer player) {
                    NoticePayload.show(player, "reef_no_escape");
                }
            }
        });
        // no fish or other wild beast in an arena, nor fish in a waterfall
        NeoForge.EVENT_BUS.addListener((MobSpawnEvent.PositionCheck event) -> {
            final BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
            if (wild(event.getSpawnType()) && (inFight(event.getLevel().getLevel(), pos) || swims(event.getEntity()) && isFall(event.getLevel().getLevel(), pos))) {
                event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        });
        // a stop in the middle of the ebb does not leave the arena half full
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
            final ServerLevel level = event.getServer().getLevel(RiftWorld.LEVEL);
            for (Key key : level == null ? Set.<Key>of() : Set.copyOf(EBB.keySet())) {
                drain(level, key.site, key.deep);
            }
        });
        // reconnection in the middle of a fight: in front of the door
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && isLocked(player.level(), player.blockPosition())) {
                final ReefSite site = ReefSite.at(player.getBlockX(), player.getBlockZ());
                final Vec3 out = outside(site, inside(site.toLocal(player.blockPosition()), true));
                player.teleportTo(out.x, out.y, out.z);
            }
        });
    }

    // --- Places ---

    public static boolean inside(BlockPos p, boolean deep) {
        return deep ? p.getY() >= ReefDungeon.CY && p.getY() < ReefDungeon.CTOP + 1 && Math.hypot(p.getX(), p.getZ()) <= ReefDungeon.CR + 1
                : p.getY() >= ReefDungeon.AY - 1 && p.getY() < ReefDungeon.AY + 40 && Math.hypot(p.getX() - ReefDungeon.AX, p.getZ() - ReefDungeon.AZ) <= ReefDungeon.AR + 1;
    }

    /** Dungeon whose arena contains this cell, or null. */
    @Nullable
    public static ReefSite site(Level level, BlockPos pos, boolean deep) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && inside(site.toLocal(pos), deep) ? site : null;
    }

    public static boolean inFight(Level level, BlockPos pos) {
        return site(level, pos, false) != null || site(level, pos, true) != null;
    }

    static boolean closed(ReefSite site, boolean deep) {
        return LOCKED.contains(new Key(site, deep));
    }

    /** In a closed arena: no beacon, no pearl, no rift, no glider. */
    public static boolean isLocked(Level level, BlockPos pos) {
        final ReefSite site = RiftWorld.isRift(level) && !LOCKED.isEmpty() ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        if (site == null) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        return closed(site, false) && inside(p, false) || closed(site, true) && inside(p, true);
    }

    public static Vec3 center(ReefSite site, boolean deep) {
        return deep ? site.point(0, ReefDungeon.CY + 1, 0) : site.point(ReefDungeon.AX, ReefDungeon.AY + 1, ReefDungeon.AZ);
    }

    public static double radius(boolean deep) {
        return deep ? ReefDungeon.CR : ReefDungeon.AR;
    }

    /** In front of the door, outside. */
    public static Vec3 outside(ReefSite site, boolean deep) {
        return deep ? site.point(0, ReefDungeon.CY + 1, -ReefDungeon.CR - 7) : site.point(54, 27, 54).add(0, stairs(), 0);
    }

    /** Height of the steps in front of the arena, at point {@link #outside}. */
    private static double stairs() {
        return ReefDungeon.stairs(108) + 1.6 - 27;
    }

    /** Angle of the door seen from the middle, in world radians. */
    public static Vec3 door(ReefSite site, boolean deep) {
        return deep ? site.point(0, ReefDungeon.CY + 1, -ReefDungeon.CR) : site.point(ReefDungeon.AX - 25, ReefDungeon.AY + 1, ReefDungeon.AZ - 25);
    }

    /** Middle of the arena's eight bases, or of the cistern's ten columns, on the ground. */
    public static List<Vec3> covers(ReefSite site, boolean deep) {
        final List<Vec3> all = new ArrayList<>();
        for (int i = 0; i < (deep ? 10 : 8); i++) {
            if (deep) {
                final BlockPos c = ReefDungeon.column(i);
                all.add(site.point(c.getX(), ReefDungeon.CY + 1, c.getZ()));
            } else {
                final double a = Math.toRadians(i * 45 + 22.5);
                all.add(site.point(ReefDungeon.AX + Math.round(23 * Math.cos(a)), ReefDungeon.AY + 1, ReefDungeon.AZ + Math.round(23 * Math.sin(a))));
            }
        }
        return all;
    }

    public static List<Vec3> emptyShells(ReefSite site) {
        final List<Vec3> all = new ArrayList<>();
        for (int[] s : ReefDungeon.EMPTY_SHELLS) {
            all.add(site.point(ReefDungeon.AX + s[0], ReefDungeon.AY + 1, ReefDungeon.AZ + s[1]));
        }
        return all;
    }

    /** Bronze mouths or, in the cistern, nothing. */
    public static List<Vec3> mouths(ReefSite site) {
        final List<Vec3> all = new ArrayList<>();
        for (int[] m : ReefDungeon.MOUTHS) {
            all.add(site.point(ReefDungeon.AX + m[0], ReefDungeon.AY + 8, ReefDungeon.AZ + m[1]));
        }
        return all;
    }

    public static Vec3 valve(ReefSite site, int i) {
        return Vec3.atCenterOf(site.toWorld(ReefDungeon.arenaValve(i)));
    }

    public static Vec3 bell(ReefSite site, int i) {
        return site.point(ReefDungeon.BELLS[i][0], ReefDungeon.CY + 1, ReefDungeon.BELLS[i][1]);
    }

    // --- Boss ---

    private static <T extends HermitBoss> List<T> bosses(ServerLevel level, ReefSite site, Class<T> type, boolean deep) {
        final Vec3 center = center(site, deep);
        return level.getEntitiesOfClass(type, new AABB(center, center).inflate(radius(deep) + 20));
    }

    /** Arenas about to be filmed from afar, until this time: their Hermit must be there although nobody is near (the team, 1 January 2027). */
    private static final java.util.Map<ReefSite, Long> FILMED = new java.util.HashMap<>();
    private static final net.minecraft.server.level.TicketType<ChunkPos> SCENE = net.minecraft.server.level.TicketType.create("therift_arena", java.util.Comparator.comparingLong(ChunkPos::toLong), 100);

    /** A scene shows this arena within {@code ticks}: its terrain is kept, and its Hermit laid in the middle. */
    static void film(ReefSite site, ServerLevel level, int ticks) {
        FILMED.put(site, level.getGameTime() + ticks);
    }

    private static boolean filmed(ServerLevel level, ReefSite site) {
        final Long end = FILMED.get(site);
        if (end == null) {
            return false;
        }
        if (level.getGameTime() > end) {
            FILMED.remove(site);
            return false;
        }
        final ChunkPos middle = new ChunkPos(BlockPos.containing(center(site, false)));
        level.getChunkSource().addRegionTicket(SCENE, middle, 5, middle);
        return true;
    }

    static void tick(ServerLevel level, ReefSite site, ReefData.State state) {
        // no glider in a closed arena
        if (!LOCKED.isEmpty()) {
            for (ServerPlayer player : level.players()) {
                if (!player.isCreative() && RiftGlider.gliding(player) && isLocked(level, player.blockPosition())) {
                    RiftGlider.set(player, false);
                }
            }
        }
        tide(level, site, state);
        final long now = level.getGameTime();
        if (now % EBB_TICKS == 0) {
            ebbing(level, new Key(site, false));
            ebbing(level, new Key(site, true));
        }
        SILENT.entrySet().removeIf(e -> {
            if (now < e.getValue() || !level.isLoaded(e.getKey())) {
                return false;
            }
            light(level, e.getKey(), true);
            return true;
        });
        // during a rebuild, the arena no longer has a floor: a Hermit would fall through, and its death would count as
        // a victory
        if (now % 20 != 0 || ReefRegrow.busy(site)) {
            return;
        }
        if (now % 100 == 0) {
            strays(level, site);
        }
        for (boolean deep : new boolean[]{false, true}) {
            final Vec3 center = center(site, deep);
            if (!(!deep && filmed(level, site)) && level.players().stream().noneMatch(p -> !p.isSpectator() && p.position().closerThan(center, deep ? 60 : 72))
                    || !level.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(center)))) {
                continue;
            }
            wildlife(level, site, deep);
            final List<? extends HermitBoss> bosses = bosses(level, site, HermitBoss.class, deep);
            if (bosses.stream().allMatch(HermitBoss::dormant)) {
                unlock(level, site, deep);
            }
            // asleep in its room as soon as a player approaches, valves closed or not, as in the forest (the team, 29
            // December 2026), and under the water too while the bell is full (the team, 1 January 2027)
            final boolean ready = deep ? !state.deepDefeated : !state.defeated;
            if (ready && bosses.isEmpty()) {
                prepare(level, site, deep);
            }
            // no lesson: now and then, the calm water heals
            if (state.defeated && now % 60 == 0) {
                bathe(level, site, state);
            }
        }
    }

    /** After the victory, the water of the lake slowly heals those who bathe in it. */
    private static void bathe(ServerLevel level, ReefSite site, ReefData.State state) {
        for (ServerPlayer player : level.players()) {
            final BlockPos p = site.toLocal(player.blockPosition());
            if (player.isInWater() && p.getY() > ReefDungeon.FLOOR && p.getY() <= state.water + 1 && Math.hypot(p.getX(), p.getZ()) < ReefDungeon.R) {
                player.heal(1);
            }
        }
    }

    @Nullable
    static HermitBoss prepare(ServerLevel level, ReefSite site, boolean deep) {
        if (!EBB.containsKey(new Key(site, deep)) && (deep || !isFlooded(ReefData.get(level).of(site)))) {
            drain(level, site, deep);
        }
        clean(level, site, deep);
        final HermitBoss boss = (deep ? ReefCreatures.DEEP_HERMIT : ReefCreatures.REEF_HERMIT).get().create(level);
        if (boss == null) {
            return null;
        }
        final Vec3 center = center(site, deep), door = door(site, deep);
        final float yaw = (float) Math.toDegrees(Math.atan2(door.z - center.z, door.x - center.x)) - 90;
        boss.moveTo(center.x, center.y, center.z, yaw, 0);
        boss.yBodyRot = yaw;
        boss.yHeadRot = yaw;
        level.addFreshEntity(boss);
        return boss;
    }

    private static void clean(ServerLevel level, ReefSite site, boolean deep) {
        final Vec3 center = center(site, deep);
        level.getEntitiesOfClass(MossCrab.class, new AABB(center, center).inflate(radius(deep) + 2, 20, radius(deep) + 2)).forEach(net.minecraft.world.entity.Entity::discard);
        level.getEntitiesOfClass(team.useless.therift.dimension.entity.ReefShell.class, new AABB(center, center).inflate(radius(deep) + 2, 20, radius(deep) + 2))
                .forEach(net.minecraft.world.entity.Entity::discard);
        if (deep) {
            for (int[] b : ReefDungeon.BELLS) {
                final BlockPos pos = site.toWorld(b[0], ReefDungeon.CY + 4, b[1]);
                SILENT.remove(pos);
                light(level, pos, true);
            }
        } else {
            for (int i = 0; i < 4; i++) {
                final BlockPos pos = site.toWorld(ReefDungeon.arenaValve(i));
                final BlockState state = level.getBlockState(pos);
                if (state.is(ReefDungeonContent.VALVE.get())) {
                    level.setBlock(pos, state.setValue(ReefDungeonContent.ValveBlock.TURN, 0), ReefWorks.QUIET);
                }
            }
        }
    }

    // --- Door ---

    public static boolean lock(ServerLevel level, BlockPos pos, boolean deep) {
        final ReefSite site = site(level, pos, deep);
        if (site == null || !LOCKED.add(new Key(site, deep))) {
            return false;
        }
        shut(level, site, deep);
        return true;
    }

    private static void unlock(ServerLevel level, ReefSite site, boolean deep) {
        if (LOCKED.remove(new Key(site, deep))) {
            level.playSound(null, BlockPos.containing(door(site, deep)), SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 4f, 1f);
        }
        shut(level, site, deep);
    }

    private static void shut(ServerLevel level, ReefSite site, boolean deep) {
        if (!deep) {
            ReefWorks.gate(level, site, ReefDungeon.ARENA);
            return;
        }
        final boolean closed = closed(site, true);
        final BlockState grille = ReefDungeonContent.GRILLE.get().defaultBlockState();
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 5; y++) {
                final BlockPos pos = site.toWorld(x, ReefDungeon.CY + y, -ReefDungeon.CR - 1);
                if (level.isLoaded(pos) && level.getBlockState(pos).is(grille.getBlock()) != closed) {
                    level.setBlock(pos, closed ? grille : Blocks.AIR.defaultBlockState(), ReefWorks.QUIET);
                }
            }
        }
        if (closed) {
            level.playSound(null, BlockPos.containing(door(site, true)), SoundContent.ARENA_LOCK.get(), SoundSource.BLOCKS, 4f, 1f);
        }
    }

    /** End of the fight, won or not: the door opens, the water goes away. */
    public static void reopen(ServerLevel level, BlockPos pos, boolean deep) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        if (site != null) {
            // not while the entity is being removed, which may come from a chunk unloading
            level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> {
                if (level.isLoaded(BlockPos.containing(center(site, deep)))) {
                    unlock(level, site, deep);
                    ebb(site, deep);
                    clean(level, site, deep);
                } else {
                    LOCKED.remove(new Key(site, deep));
                }
            }));
        }
    }

    static void forget(ServerLevel level, ReefSite site) {
        for (boolean deep : new boolean[]{false, true}) {
            bosses(level, site, HermitBoss.class, deep).forEach(net.minecraft.world.entity.Entity::discard);
            LOCKED.remove(new Key(site, deep));
        }
        FILL.remove(site);
    }

    // --- Water ---

    /**
     * Before the great wheel turns, the bell is full to the top (the team, 1 January 2027): layer being filled, lost if the server stops. Ticks per layer
     * while it empties.
     */
    private static final java.util.Map<ReefSite, Integer> FILL = new java.util.HashMap<>();
    private static final int DRAIN_TICKS = 3;

    static boolean isFlooded(ReefData.State state) {
        return state.arena != 0 && !state.defeated;
    }

    /** The bell is still full: its Hermit sleeps on and nothing touches it. */
    public static boolean isFlooded(ServerLevel level, @Nullable ReefSite site) {
        return site != null && isFlooded(ReefData.get(level).of(site));
    }

    private static boolean loaded(ServerLevel level, ReefSite site) {
        for (int x = -ReefDungeon.AR - 3; x <= ReefDungeon.AR + 3; x += 13) {
            for (int z = -ReefDungeon.AR - 3; z <= ReefDungeon.AR + 3; z += 13) {
                if (!level.isLoaded(site.toWorld(ReefDungeon.AX + x, ReefDungeon.AY, ReefDungeon.AZ + z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void brim(ServerLevel level, ReefSite site, int k, boolean fill) {
        final int r = ReefDungeon.AR + 3, y = ReefDungeon.AY + k;
        final ReefPlan plan = ReefDungeon.plan(site);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                final int px = ReefDungeon.AX + x, pz = ReefDungeon.AZ + z;
                if (ReefDungeon.isHollow(x, k, z) && (plan.code(px, y, pz) <= ReefPlan.LAKE || plan.dynamic.contains(new BlockPos(px, y, pz)))) {
                    ReefWorks.soak(level, site.toWorld(px, y, pz), fill);
                }
            }
        }
        ReefWorks.settle(level, site, new BlockPos(ReefDungeon.AX - r, y - 1, ReefDungeon.AZ - r), new BlockPos(ReefDungeon.AX + r, y + 1, ReefDungeon.AZ + r));
    }

    /** Fills the bell once, then empties it when the four floors of the temple are linked. */
    private static void tide(ServerLevel level, ReefSite site, ReefData.State state) {
        if (!isFlooded(state) || ReefRegrow.busy(site) || !ReefTemple.isBuilt(level, site) || !loaded(level, site)) {
            return;
        }
        if (state.floors == 15) {
            if (level.getGameTime() % DRAIN_TICKS != 0 || ReefScene.holds(site, ReefScene.ARENA)) {
                return;
            }
            FILL.remove(site);
            state.arena = state.arena < 0 ? ReefDungeon.BRIM : state.arena;
            brim(level, site, state.arena, false);
            if (state.arena % 6 == 0) {
                level.playSound(null, BlockPos.containing(center(site, false).add(0, state.arena, 0)), SoundContent.LAKE_DRAIN.get(), SoundSource.BLOCKS, 6f, 0.8f + state.arena / 200f);
            }
            state.arena--;
            ReefData.get(level).setDirty();
            if (state.arena == 0) {
                wildlife(level, site, false);
                ReefWorks.refresh(level, site);
            }
        } else if (state.arena < 0) {
            final int k = FILL.merge(site, 1, Integer::sum);
            brim(level, site, k, true);
            if (k >= ReefDungeon.BRIM) {
                FILL.remove(site);
                state.arena = ReefDungeon.BRIM;
                ReefData.get(level).setDirty();
            }
        }
    }

    /** No water left at once: the fight can begin, or has been won by someone who got in some other way. */
    static void dry(ServerLevel level, ReefSite site, ReefData.State state) {
        if (state.arena != 0 && loaded(level, site)) {
            for (int k = ReefDungeon.BRIM; k > 0; k--) {
                brim(level, site, k, false);
            }
        }
        FILL.remove(site);
        state.arena = 0;
    }

    /** Water layer {@code k}, counted from the floor (1 is the first). */
    public static void flood(ServerLevel level, ReefSite site, boolean deep, int k, boolean fill) {
        if (fill) {
            EBB.remove(new Key(site, deep));
        }
        final int r = (int) radius(deep), cx = deep ? 0 : ReefDungeon.AX, cz = deep ? 0 : ReefDungeon.AZ, y = (deep ? ReefDungeon.CY : ReefDungeon.AY) + k;
        final ReefPlan plan = ReefDungeon.plan(site);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (Math.hypot(x, z) >= r + 0.5 || plan.code(cx + x, y, cz + z) != ReefPlan.AIR && !plan.dynamic.contains(new BlockPos(cx + x, y, cz + z))) {
                    continue;
                }
                ReefWorks.soak(level, site.toWorld(cx + x, y, cz + z), fill);
            }
        }
        ReefWorks.settle(level, site, new BlockPos(cx - r - 1, y - 1, cz - r - 1), new BlockPos(cx + r + 1, y + 1, cz + r + 1));
    }

    private static void drain(ServerLevel level, ReefSite site, boolean deep) {
        for (int k = 1; k <= LAYERS; k++) {
            flood(level, site, deep, k, false);
        }
        wildlife(level, site, deep);
        EBB.remove(new Key(site, deep));
    }

    /** The water withdraws, layer by layer. */
    public static void ebb(ReefSite site, boolean deep) {
        EBB.putIfAbsent(new Key(site, deep), LAYERS);
    }

    private static void ebbing(ServerLevel level, Key key) {
        Integer k = EBB.get(key);
        while (k != null && k > 0 && !wet(level, key, k)) {
            k--;
        }
        if (k == null) {
            return;
        }
        if (k > 0) {
            flood(level, key.site, key.deep, k, false);
            level.playSound(null, BlockPos.containing(center(key.site, key.deep)), SoundContent.LAKE_DRAIN.get(), SoundSource.BLOCKS, 3f, 0.7f + 0.05f * k);
        }
        if (k <= 1) {
            EBB.remove(key);
            wildlife(level, key.site, key.deep);
        } else {
            EBB.put(key, k - 1);
        }
    }

    /** Water in this layer, at one of the four free points around the middle. */
    private static boolean wet(ServerLevel level, Key key, int k) {
        final Vec3 c = center(key.site, key.deep);
        for (int[] d : new int[][]{{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
            if (!level.getFluidState(BlockPos.containing(c.x + d[0], c.y - 1 + k, c.z + d[1])).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean wild(@Nullable MobSpawnType type) {
        return type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION;
    }

    private static boolean swims(Mob mob) {
        final var kind = mob.getType().getCategory();
        return kind == net.minecraft.world.entity.MobCategory.WATER_AMBIENT || kind == net.minecraft.world.entity.MobCategory.WATER_CREATURE;
    }

    /** In the dungeon, but not in still water: a waterfall, the water column of the temple, or the dry bed of the lake. */
    private static boolean isFall(Level level, BlockPos pos) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && level.isLoaded(pos) && (!level.getFluidState(pos).isSource() || ReefDungeon.isLift(site.toLocal(pos)));
    }

    /** Wild fish carried off by a waterfall or stranded by the lake (the team, 1 January 2027); those of the dungeon and of the players stay. */
    private static void strays(ServerLevel level, ReefSite site) {
        final Vec3 middle = site.point(0, 70, 0);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(middle, middle).inflate(125, 75, 125),
                m -> swims(m) && wild(m.getSpawnType()) && !m.isPersistenceRequired() && isFall(level, m.blockPosition()))) {
            mob.discard();
        }
    }

    /** Wild beasts that appeared in the arena; the boss's reinforcements, and those a player brought or named, stay. */
    private static void wildlife(ServerLevel level, ReefSite site, boolean deep) {
        final Vec3 center = center(site, deep);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(radius(deep) + 2, 20, radius(deep) + 2),
                m -> wild(m.getSpawnType()) && !m.isPersistenceRequired() && !(m instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwnerUUID() != null)
                        && inside(site.toLocal(m.blockPosition()), deep))) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, mob.getX(), mob.getY() + 0.3, mob.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
            mob.discard();
        }
    }

    // --- Valves and bells ---

    static boolean useValve(ServerLevel level, ReefSite site, BlockPos p, ServerPlayer player) {
        for (int i = 0; i < 4; i++) {
            if (p.equals(ReefDungeon.arenaValve(i))) {
                final int valve = i;
                if (bosses(level, site, ReefHermit.class, false).stream().noneMatch(h -> h.turnValve(valve))) {
                    ReefWorks.play(level, site.toWorld(p), SoundContent.PUZZLE_WRONG.get(), 0.8f, 0.7f);
                } else {
                    ReefWorks.turn(level, site.toWorld(p));
                }
                return true;
            }
        }
        return false;
    }

    private static void light(ServerLevel level, BlockPos pos, boolean ready) {
        final BlockState state = level.getBlockState(pos);
        if (state.is(ReefDungeonContent.BELL.get())) {
            level.setBlock(pos, state.setValue(ReefDungeonContent.BellBlock.READY, ready), ReefWorks.QUIET);
        }
    }

    static void ring(ServerLevel level, ReefSite site, BlockPos p, ServerPlayer player) {
        for (int i = 0; i < 4; i++) {
            if (p.getX() != ReefDungeon.BELLS[i][0] || p.getZ() != ReefDungeon.BELLS[i][1]) {
                continue;
            }
            final BlockPos pos = site.toWorld(p);
            if (!level.getBlockState(pos).getValue(ReefDungeonContent.BellBlock.READY)) {
                ReefWorks.play(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.8f, 0.7f);
                return;
            }
            light(level, pos, false);
            SILENT.put(pos, level.getGameTime() + BELL_TICKS);
            ReefWorks.play(level, pos, SoundContent.TIDE_BELL.get(), 5f, 0.7f);
            final Vec3 at = bell(site, i);
            for (int k = 0; k < 40; k++) {
                final double a = k * Math.PI / 20;
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, at.x, at.y + 3, at.z, 0, Math.cos(a), 0, Math.sin(a), 0.5);
            }
            bosses(level, site, DeepHermit.class, true).forEach(h -> h.rung(at));
        }
    }

    // --- Victories ---

    public static void defeated(ServerLevel level, HermitBoss boss, boolean deep, int fighters) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(boss.getBlockX(), boss.getBlockZ()) : null;
        if (site == null) {
            return;
        }
        final ReefData data = ReefData.get(level);
        final ReefData.State state = data.of(site);
        if (deep) {
            state.deepDefeated = true;
            state.slab = true;
            chests(level, site, fighters);
        } else {
            dry(level, site, state);
            state.defeated = true;
            state.floors = 15;
            state.valves = 15; // beaten by someone who got in without the valves: the dungeon follows
        }
        data.setDirty();
        LOCKED.remove(new Key(site, deep));
        ReefScene.victory(level, site, boss, deep);
        TheRift.LOGGER.info("{} vaincu dans le donjon des recifs en {} {}", boss.getType(), site.cx(), site.cz());
    }

    /** One chest per fighter, in a circle in the middle of the cistern. */
    private static void chests(ServerLevel level, ReefSite site, int fighters) {
        for (int i = 0; i < Math.clamp(fighters, 1, 4); i++) {
            final BlockPos pos = site.toWorld((i % 2 == 0 ? 1 : -1) * (6 + i / 2 * 3), ReefDungeon.CY + 1, 0);
            level.setBlock(pos, Blocks.CHEST.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, level.random, pos,
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, TheRift.id("chests/reef_dungeon/deep")));
        }
    }
}
