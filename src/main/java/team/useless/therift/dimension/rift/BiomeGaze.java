package team.useless.therift.dimension.rift;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.dungeon.ForestArena;
import team.useless.therift.dimension.network.GazeEyesPayload;
import team.useless.therift.dimension.network.GazeStrainPayload;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.network.PassagePayload;
import team.useless.therift.dimension.travel.RiftGlider;
import team.useless.therift.dimension.travel.RiftGrapple;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.GiantIslands.Island;
import team.useless.therift.dimension.world.GiantIslands.Kind;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * "The gaze" (the team's choice, 27 December 2026): a giant island the player is not yet entitled to is guarded by an eye. Nothing shows from outside; once past the
 * biome boundary, it is born in the sky and opens, and the player has {@link #LEAVE_TICKS} ticks to leave, then a rift sets them down on another island,
 * outside ({@link #refuge}). No damage, no death, no item lost. Right per player, given by victory over a boss ({@link #unlock}); the reefs, the ordinary
 * islands and the crash island are always open.
 */
public final class BiomeGaze {
    /** Time to leave, and time spent outside to regain it in full. */
    public static final int LEAVE_TICKS = 200, RECOVER_TICKS = 1200;
    /**
     * This far into the island, or having arrived by teleportation, they have only the end of that time: enough to see the eye
     * open.
     */
    private static final double DEEP = 120, HURRIED = 0.5;
    /** Value of a giant island below which ordinary islands begin; nearer, these are the islets of its own coast. */
    private static final double OUTER = -0.3;
    /** A known refuge further away is used only if no island is found near the player. */
    private static final double NEARBY = 700;
    /** A longer move in one tick is a teleportation. */
    private static final double LEAP = 24;
    /**
     * The place to set the player down is searched for from this distance to the biome; if not ready after this time
     * (ms), the colony.
     */
    private static final double PREPARE = 60;
    private static final long PATIENCE = 20_000;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_gaze", java.util.Comparator.comparingLong(ChunkPos::toLong), 60);
    private static final int VORTEX_MS = 1500;
    private static final int PROTECTED_TICKS = 100;
    /** After arrival: grapple refused (vortex, plus network lag), then end of the watch ({@link #guard}). */
    private static final int SETTLE_TICKS = 50, GUARD_TICKS = 100;
    /**
     * Ground wanted all around the spot, and the least accepted for want of better (seen in game: set down 2 blocks from
     * the void).
     */
    private static final int MARGIN = 5, EDGE = 2;
    /** Fallen this far with nothing beneath over this height: they are in the void. */
    private static final int FALLEN = 3, VOID_BELOW = 24;

    private static final class Watch {
        /** 0: undisturbed; 1: the eye expels the player. */
        double strain;
        float sent = -1;
        @Nullable Vec3 last;
        /** No other expulsion before this server tick. */
        int restUntil;
        int toldAt = -1000;
        @Nullable Search search;
        /** Last known place, now dangerous. */
        @Nullable BlockPos spoiled;
        /** Where they have just been set down, and when (server tick). */
        @Nullable Vec3 landed;
        int landedAt;
        /** Time (ms) since which they should have left, 0 otherwise. */
        long waiting;
        List<GazeEyesPayload.Eye> eyes = List.of();
    }

    private static final Map<UUID, Watch> WATCHES = new HashMap<>();

    private BiomeGaze() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(BiomeGaze::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (BlockEvent.BreakEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player && holds(player, Vec3.atCenterOf(event.getPos()))) {
                event.setCanceled(true);
            }
        });
        // chests, machines, beds; placing a block stays allowed: one must be able to leave
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.level().getBlockEntity(event.getPos()) != null
                    && holds(player, Vec3.atCenterOf(event.getPos()))) {
                event.setUseBlock(TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent.EnderPearl event) -> refuseLeap(event, event.getPlayer()));
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent.ChorusFruit event) -> {
            if (event.getEntityLiving() instanceof ServerPlayer player) {
                refuseLeap(event, player);
            }
        });
        // after RiftDeath
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, BiomeGaze::onRespawnPosition);
        // the client has forgotten everything
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> forget(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> forget(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> WATCHES.clear());
    }

    // --- rights ------------------------------------------------------------------------------------------------------

    public static String id(Kind kind) {
        return kind.name().toLowerCase(Locale.ROOT);
    }

    /** Biomes closed by the config. */
    public static boolean isGuarded(Kind kind) {
        return kind != Kind.REEFS && DimensionConfig.closedBiomes().contains(id(kind));
    }

    public static boolean isOpen(Player player, Kind kind) {
        return !isGuarded(kind) || player.getData(RiftTravel.BIOMES.get()).getBoolean(id(kind));
    }

    /** This player has earned entry to this biome, even if the config leaves it open to all. */
    public static boolean hasKey(Player player, Kind kind) {
        return player.getData(RiftTravel.BIOMES.get()).getBoolean(id(kind));
    }

    /**
     * Opens this biome to this player, forever. {@code scene}: the eye closes before them as soon as they are
     * undisturbed.
     */
    public static void unlock(ServerPlayer player, Kind kind, boolean scene) {
        final CompoundTag tag = player.getData(RiftTravel.BIOMES.get()).copy();
        if (tag.getBoolean(id(kind))) {
            return;
        }
        tag.putBoolean(id(kind), true);
        if (scene && isGuarded(kind)) {
            tag.putBoolean("scene_" + id(kind), true);
        }
        player.setData(RiftTravel.BIOMES.get(), tag);
        TheRift.LOGGER.info("{} peut entrer dans le biome {}", player.getScoreboardName(), id(kind));
    }

    public static void lock(ServerPlayer player, Kind kind) {
        final CompoundTag tag = player.getData(RiftTravel.BIOMES.get()).copy();
        tag.remove(id(kind));
        tag.remove("scene_" + id(kind));
        player.setData(RiftTravel.BIOMES.get(), tag);
    }

    /** A ship does not jump to an island closed to this player (unknown or absent: allowed, the eye will judge those aboard). */
    public static boolean refusesJump(ServerLevel to, Vec3 arrival, @Nullable UUID id) {
        final ServerPlayer player = id == null ? null : to.getServer().getPlayerList().getPlayer(id);
        return player != null && RiftWorld.isRift(to) && !spared(player) && depth(player, arrival) > 0;
    }

    private static boolean spared(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    // --- places
    // -------------------------------------------------------------------------------------------------------

    /**
     * Blocks covered from the boundary of the nearest closed biome (negative outside, very negative far from
     * everything).
     */
    private static double depth(Player player, Vec3 at) {
        double deepest = Double.NEGATIVE_INFINITY;
        for (Island island : around(player, at)) {
            deepest = Math.max(deepest, island.depth(at.x, at.z));
        }
        return deepest;
    }

    private static boolean inClosedBiome(Player player, Vec3 at) {
        final var biome = player.level().getBiome(BlockPos.containing(at));
        return biome.is(RiftWorld.PETRIFIED_FOREST) && !isOpen(player, Kind.FOREST) || biome.is(RiftWorld.CRYSTAL_FIELDS) && !isOpen(player, Kind.CRYSTAL)
                || biome.is(RiftWorld.ABYSS) && !isOpen(player, Kind.ABYSS);
    }

    /** The closed island where the player is, or which is less than {@code -margin} blocks away. */
    @Nullable
    private static Island over(Player player, Vec3 at, double margin) {
        for (Island island : around(player, at)) {
            if (island.depth(at.x, at.z) >= margin) {
                return island;
            }
        }
        return null;
    }

    private static List<Island> around(Player player, Vec3 at) {
        final int ci = GiantIslands.cellX((int) Math.floor(at.x)), cj = GiantIslands.cellZ((int) Math.floor(at.z));
        final List<Island> closed = new ArrayList<>();
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                final Island island = GiantIslands.inCell(i, j);
                if (island != null && !isOpen(player, island.kind())) {
                    closed.add(island);
                }
            }
        }
        return closed;
    }

    /** Position in the world: a ship's seat or chest is stored by Sable very far from there. */
    private static Vec3 where(Level level, Vec3 at) {
        return TheRift.worldPosition.apply(level, at);
    }

    // --- the gaze ---------------------------------------------------------------------------------------------------

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !RiftWorld.isRift(player.level()) || !player.isAlive()) {
            return;
        }
        final Watch watch = WATCHES.computeIfAbsent(player.getUUID(), id -> new Watch());
        final int now = player.server.getTickCount();
        final Vec3 at = where(player.level(), player.position());
        if ((now + player.getId()) % 10 == 0) {
            show(player, watch, at);
            playScenes(player);
        }
        // the game blurs biome edges a little: at the boundary, it is the biome underfoot that counts
        final double measured = depth(player, at);
        final double depth = measured <= 0 && measured > -10 && inClosedBiome(player, at) ? 0.1 : measured;
        final boolean leapt = watch.last == null || watch.last.distanceToSqr(at) > LEAP * LEAP;
        watch.last = at;
        if (watch.landed != null) {
            guard(player, watch, at, leapt, now);
        }
        if (spared(player)) {
            watch.strain = 0;
        } else if (depth <= 0) {
            watch.strain = Math.max(0, watch.strain - 1.0 / RECOVER_TICKS);
            if (now % 10 == 0 && outer(player, at) && player.onGround() && !player.isPassenger()
                    && sure(player.serverLevel(), player.position())
                    && SafeSpots.steady(player.serverLevel(), player.position(), MARGIN)) {
                remember(player);
            }
        } else if (now >= watch.restUntil && !RiftVoice.listening(player) && !ForestArena.inFight(player.level(), player.blockPosition())) {
            watch.strain = Math.min(1, Math.max(watch.strain, leapt || depth > DEEP ? HURRIED : 0) + 1.0 / LEAVE_TICKS);
        }
        // the place to set them down is prepared before they even enter
        final Island island = spared(player) || depth < -PREPARE ? null : over(player, at, -PREPARE);
        if (island == null) {
            watch.search = null;
            watch.waiting = 0;
        } else {
            Vec3 to = refuge(player, watch, at, island);
            if (to != null && watch.strain >= 1 && !sure(player.serverLevel(), to)) {
                // ready for a while, the place has changed
                if (watch.search != null) {
                    watch.search.result = null;
                }
                to = null;
            }
            if (watch.strain >= 1 && depth > 0 && now >= watch.restUntil && !RiftVoice.listening(player)
                    && !ForestArena.inFight(player.level(), player.blockPosition())) {
                RiftTravel.protect(player, 40);
                if (watch.waiting == 0) {
                    watch.waiting = Util.getMillis();
                }
                if (to == null && (watch.search != null && watch.search.next >= 0 && watch.search.failed() || Util.getMillis() - watch.waiting > PATIENCE)) {
                    to = fallback(player);
                    if (to == null) {
                        // better to wait than be set down in the void
                        TheRift.LOGGER.warn("Aucun sol sur ou deposer {}", player.getScoreboardName());
                        watch.strain = HURRIED;
                        watch.waiting = 0;
                    }
                }
                if (to != null) {
                    reject(player, watch, at, island, to);
                }
            }
        }
        final float strain = (float) watch.strain;
        if (strain != watch.sent && (now % 4 == 0 || strain == 0)) {
            watch.sent = strain;
            PacketDistributor.sendToPlayer(player, new GazeStrainPayload(strain));
        }
    }

    /** A player set down there fits, and does not fall at the first step. */
    private static boolean sure(ServerLevel rift, Vec3 at) {
        return SafeSpots.safe(rift, at) && SafeSpots.steady(rift, at, EDGE);
    }

    /** When no island is found: last known place, colony, landing area; null if none is safe. */
    @Nullable
    private static Vec3 fallback(ServerPlayer player) {
        final ServerLevel rift = player.serverLevel();
        Vec3 to = known(player);
        if (to == null) {
            to = RiftTravel.village(rift);
        }
        if (!SafeSpots.safe(rift, to)) {
            to = RiftTravel.landing(rift);
        }
        return SafeSpots.safe(rift, to) ? to : null;
    }

    /** Have they just been set down by the eye? The client may not know it yet. */
    public static boolean settling(ServerPlayer player) {
        final Watch watch = WATCHES.get(player.getUUID());
        return watch != null && watch.landed != null && player.server.getTickCount() - watch.landedAt < SETTLE_TICKS;
    }

    /**
     * Right after arrival, the screen still hidden: if they fall into the void, they are put back where they were set
     * down.
     */
    private static void guard(ServerPlayer player, Watch watch, Vec3 at, boolean leapt, int now) {
        final ServerLevel rift = player.serverLevel();
        if (leapt || spared(player) || now - watch.landedAt >= GUARD_TICKS) {
            watch.landed = null;
        } else if (at.y < watch.landed.y - FALLEN
                && rift.noCollision(player, player.getBoundingBox().expandTowards(0, -VOID_BELOW, 0))) {
            final Vec3 to = sure(rift, watch.landed) ? watch.landed : fallback(player);
            if (to != null) {
                RiftGlider.set(player, false);
                RiftGrapple.set(player, false);
                place(player, to);
                watch.last = watch.landed = to;
                watch.landedAt = now;
                TheRift.LOGGER.info("{} tombait dans le vide apres l'arrivee, remis en {}", player.getScoreboardName(), to);
            }
        }
    }

    /** Sets the player down, with no speed or fall. */
    private static void place(ServerPlayer player, Vec3 to) {
        player.teleportTo(player.serverLevel(), to.x, to.y, to.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        player.resetFallDistance();
        RiftTravel.protect(player, PROTECTED_TICKS);
    }

    private static void remember(ServerPlayer player) {
        final CompoundTag tag = player.getData(RiftTravel.BIOMES.get());
        final long here = player.blockPosition().asLong();
        if (tag.getLong("refuge") != here || !tag.contains("refuge")) {
            final CompoundTag copy = tag.copy();
            copy.putLong("refuge", here);
            player.setData(RiftTravel.BIOMES.get(), copy);
        }
    }

    /** Outside any closed island, islets of its coast included. */
    private static boolean outer(Player player, Vec3 at) {
        return around(player, at).stream().allMatch(island -> island.value(at.x, at.z) < OUTER);
    }

    /**
     * Where to set the player down: their last safe place, otherwise the nearest outer island. Nothing is generated by blocking the server:
     * the chunks are requested ahead by tickets. Null as long as the place is not ready.
     */
    @Nullable
    private static Vec3 refuge(ServerPlayer player, Watch watch, Vec3 from, Island island) {
        final ServerLevel rift = player.serverLevel();
        final CompoundTag tag = player.getData(RiftTravel.BIOMES.get());
        final BlockPos home = tag.contains("refuge") ? BlockPos.of(tag.getLong("refuge")) : null;
        if (home != null && !home.equals(watch.spoiled) && Math.hypot(home.getX() - from.x, home.getZ() - from.z) < NEARBY
                && outer(player, Vec3.atBottomCenterOf(home))) {
            if (!loaded(rift, home, 1)) {
                return null;
            }
            final Vec3 at = known(player);
            if (at != null) {
                return at;
            }
            watch.spoiled = home;
        }
        if (watch.search == null || watch.search.island.seed() != island.seed() || watch.search.from.distanceToSqr(from) > 200 * 200) {
            watch.search = new Search(island, from);
        }
        return watch.search.step(player, watch.strain >= 1);
    }

    /** Requests these chunks without waiting; true when they are there. */
    private static boolean loaded(ServerLevel rift, BlockPos pos, int radius) {
        final ChunkPos center = new ChunkPos(pos);
        rift.getChunkSource().addRegionTicket(TICKET, center, radius, center);
        return ChunkPos.rangeClosed(center, radius).allMatch(chunk -> rift.getChunkSource().getChunkNow(chunk.x, chunk.z) != null);
    }

    /**
     * Land on the other side of the void, searched for in the terrain noise moving away from the player, a little each
     * tick.
     */
    private static final class Search {
        /** Search time per tick, in nanoseconds: on approach, then when the player must leave. */
        private static final long CALM = 2_000_000, URGENT = 12_000_000;
        final Island island;
        final Vec3 from;
        private final List<BlockPos> found = new ArrayList<>();
        private int ray;
        private double r;
        private int next = -1;
        /** First pass: far from any edge; second: the best that can be found. */
        private boolean wide = true;
        @Nullable private Vec3 result;

        Search(Island island, Vec3 from) {
            this.island = island;
            this.from = from;
            this.r = island.radius();
        }

        boolean failed() {
            return next >= Math.min(4, found.size());
        }

        @Nullable
        Vec3 step(ServerPlayer player, boolean urgent) {
            final ServerLevel rift = player.serverLevel();
            if (next < 0) {
                scan(player, rift, urgent);
                return null;
            }
            // the neighbours too: the client sees a chunk only when they are there
            if (result == null && !failed() && loaded(rift, found.get(next), 1)) {
                final BlockPos top = SafeSpots.surface(rift, found.get(next));
                result = top.getY() < 45 ? null : SafeSpots.near(rift, top, 6,
                        at -> SafeSpots.steady(rift, at, wide ? MARGIN : EDGE) && ground(rift, BlockPos.containing(at).getX(), BlockPos.containing(at).getZ())).orElse(null);
                if (result == null) {
                    next++;
                    if (failed() && wide) {
                        wide = false;
                        next = 0;
                    }
                }
            } else if (result != null && !loaded(rift, BlockPos.containing(result), 1)) {
                return null;
            }
            return result;
        }

        private void scan(ServerPlayer player, ServerLevel rift, boolean urgent) {
            final double facing = Math.atan2(from.z - island.z(), from.x - island.x());
            final long end = System.nanoTime() + (urgent ? URGENT : CALM);
            while (ray < 24 && found.size() < 6) {
                final double a = facing + (ray % 2 == 0 ? 1 : -1) * ((ray + 1) / 2) * Math.PI / 24;
                final int x = (int) (island.x() + Math.cos(a) * r), z = (int) (island.z() + Math.sin(a) * r);
                r += 16;
                final boolean land = outer(player, new Vec3(x, 0, z)) && ground(rift, x, z) && ground(rift, x + 6, z) && ground(rift, x - 6, z)
                        && ground(rift, x, z + 6) && ground(rift, x, z - 6);
                if (land) {
                    // in the middle of its chunk: searching for a safe place loads no others
                    found.add(new BlockPos((x & ~15) + 8, 64, (z & ~15) + 8));
                }
                if (land || r >= island.radius() * 2.2) {
                    ray++;
                    r = island.radius();
                }
                if (System.nanoTime() > end) {
                    return;
                }
            }
            found.sort(java.util.Comparator.comparingDouble(pos -> Math.hypot(pos.getX() - from.x, pos.getZ() - from.z)));
            next = 0;
        }
    }

    private static boolean ground(ServerLevel rift, int x, int z) {
        return rift.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, rift,
                rift.getChunkSource().randomState()) >= 45;
    }

    /** Last safe place of the player, if one can still stand there. */
    @Nullable
    private static Vec3 known(ServerPlayer player) {
        final ServerLevel rift = player.serverLevel();
        final CompoundTag tag = player.getData(RiftTravel.BIOMES.get());
        if (tag.contains("refuge")) {
            final BlockPos pos = BlockPos.of(tag.getLong("refuge"));
            final Vec3 exact = Vec3.atBottomCenterOf(pos);
            if (outer(player, exact)) {
                rift.getChunk(pos);
                if (sure(rift, exact)) {
                    return exact;
                }
                final Vec3 near = SafeSpots.near(rift, pos, 6, at -> SafeSpots.steady(rift, at, EDGE)).orElse(null);
                if (near != null && outer(player, near)) {
                    return near;
                }
            }
        }
        return null;
    }

    private static void reject(ServerPlayer player, Watch watch, Vec3 at, Island island, Vec3 to) {
        final ServerLevel rift = player.serverLevel();
        PacketDistributor.sendToPlayer(player, new PassagePayload(VORTEX_MS, false, false));
        NaturalRiftEntity.open(rift, at, player.getYRot(), 50, 0);
        // otherwise the hook, still stuck in the island, brings them back to it
        RiftGrapple.set(player, false);
        // the mount comes back with them, but they are no longer on it; a ship stays where it is
        final Entity mount = player.getRootVehicle();
        player.stopRiding();
        player.ejectPassengers();
        if (mount != player && mount instanceof LivingEntity && mount.position().distanceToSqr(at) < 64) {
            mount.teleportTo(to.x, to.y, to.z);
            mount.setDeltaMovement(Vec3.ZERO);
            mount.resetFallDistance();
        }
        RiftGlider.set(player, false);
        place(player, to);
        watch.landed = to;
        watch.landedAt = player.server.getTickCount();
        rift.playSound(null, to.x, to.y, to.z, SoundContent.RIFT_TRANSIT.get(), SoundSource.PLAYERS, 1f, 0.8f);
        watch.strain = 0;
        watch.last = to;
        watch.restUntil = player.server.getTickCount() + 40;
        NoticePayload.show(player, "gaze_" + id(island.kind()));
        team.useless.therift.dimension.progress.Milestones.award(player, "adventure/gaze", VORTEX_MS / 50 + 20);
        TheRift.LOGGER.info("Le regard rejette {} de {} ({} {}) vers {}, attente {} ms", player.getScoreboardName(), id(island.kind()), (int) at.x,
                (int) at.z, to, Util.getMillis() - watch.waiting);
        watch.waiting = 0;
        watch.search = null;
        watch.spoiled = null;
    }

    /** Under the gaze, nothing is taken: no block, no contents. Says so at most every 3 s. */
    private static boolean holds(ServerPlayer player, Vec3 block) {
        if (!RiftWorld.isRift(player.level()) || spared(player) || depth(player, where(player.level(), block)) <= 0) {
            return false;
        }
        tell(player);
        return true;
    }

    private static void tell(ServerPlayer player) {
        final Watch watch = WATCHES.computeIfAbsent(player.getUUID(), id -> new Watch());
        if (player.server.getTickCount() - watch.toldAt >= 60) {
            watch.toldAt = player.server.getTickCount();
            NoticePayload.show(player, Component.translatable("message.therift.gaze_holds"));
        }
    }

    private static void refuseLeap(EntityTeleportEvent event, ServerPlayer player) {
        if (RiftWorld.isRift(player.level()) && !spared(player) && depth(player, event.getTarget()) > 0) {
            event.setCanceled(true);
            tell(player);
        }
    }

    private static void onRespawnPosition(PlayerRespawnPositionEvent event) {
        final DimensionTransition planned = event.getDimensionTransition();
        if (event.getEntity() instanceof ServerPlayer player && RiftWorld.isRift(planned.newLevel()) && !spared(player)
                && depth(player, planned.pos()) > 0) {
            event.setDimensionTransition(new DimensionTransition(planned.newLevel(), RiftTravel.village(planned.newLevel()), Vec3.ZERO,
                    player.getYRot(), 0f, DimensionTransition.DO_NOTHING));
        }
    }

    // --- client ------------------------------------------------------------------------------------------------------

    private static void forget(Player player) {
        final Watch watch = WATCHES.get(player.getUUID());
        if (watch != null) {
            watch.eyes = List.of();
            watch.sent = -1;
            watch.last = null;
            watch.landed = null;
            watch.search = null;
        }
    }

    /** Eyes of the closed islands around the player, sent again when the list changes. */
    private static void show(ServerPlayer player, Watch watch, Vec3 at) {
        final List<GazeEyesPayload.Eye> eyes = around(player, at).stream().map(GazeEyesPayload.Eye::of).toList();
        if (!eyes.equals(watch.eyes)) {
            watch.eyes = eyes;
            PacketDistributor.sendToPlayer(player, new GazeEyesPayload(eyes, ""));
        }
    }

    private static void playScenes(ServerPlayer player) {
        final CompoundTag tag = player.getData(RiftTravel.BIOMES.get());
        for (Kind kind : Kind.values()) {
            if (tag.getBoolean("scene_" + id(kind)) && RiftVoice.quiet(player)) {
                final CompoundTag copy = tag.copy();
                copy.remove("scene_" + id(kind));
                player.setData(RiftTravel.BIOMES.get(), copy);
                PacketDistributor.sendToPlayer(player, new GazeEyesPayload(WATCHES.get(player.getUUID()).eyes, id(kind)));
                return;
            }
        }
    }
}
