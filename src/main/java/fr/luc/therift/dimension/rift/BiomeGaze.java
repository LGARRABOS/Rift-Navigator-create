package fr.luc.therift.dimension.rift;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.dungeon.ForestArena;
import fr.luc.therift.dimension.network.GazeEyesPayload;
import fr.luc.therift.dimension.network.GazeStrainPayload;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.network.PassagePayload;
import fr.luc.therift.dimension.travel.RiftGlider;
import fr.luc.therift.dimension.travel.RiftGrapple;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.GiantIslands.Island;
import fr.luc.therift.dimension.world.GiantIslands.Kind;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * « Le regard » (choix de Luc, 27 decembre 2026) : une ile geante dont le joueur n'a pas encore le droit est gardee par un oeil. Rien
 * ne se voit du dehors ; passe la limite du biome, il nait dans le ciel et s'ouvre, et le joueur a {@link #LEAVE_TICKS} ticks pour repartir, puis une faille le depose sur une
 * autre ile, dehors ({@link #refuge}). Ni degats, ni mort, ni objet perdu. Droit par joueur, donne par la victoire sur un boss
 * ({@link #unlock}) ; les recifs, les iles ordinaires et l'ile de crash sont toujours ouverts.
 */
public final class BiomeGaze {
    /** Temps pour repartir, et temps passe dehors pour le retrouver en entier. */
    public static final int LEAVE_TICKS = 200, RECOVER_TICKS = 1200;
    /** Aussi loin dans l'ile, ou arrive par teleportation, il n'a plus que la fin de ce temps : assez pour voir l'oeil s'ouvrir. */
    private static final double DEEP = 120, HURRIED = 0.5;
    /** Valeur d'une ile geante sous laquelle commencent les iles ordinaires ; plus pres, ce sont les ilots de sa propre cote. */
    private static final double OUTER = -0.3;
    /** Un refuge connu plus loin ne sert que si aucune ile n'est trouvee pres du joueur. */
    private static final double NEARBY = 700;
    /** Un deplacement plus long en un tick est une teleportation. */
    private static final double LEAP = 24;
    /** La place ou deposer le joueur se cherche a cette distance du biome ; pas prete apres ce temps (ms), la colonie. */
    private static final double PREPARE = 60;
    private static final long PATIENCE = 20_000;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_gaze", java.util.Comparator.comparingLong(ChunkPos::toLong), 60);
    private static final int VORTEX_MS = 1500;
    private static final int PROTECTED_TICKS = 100;
    /** Apres l'arrivee : grappin refuse (vortex, plus le retard du reseau), puis fin de la surveillance ({@link #guard}). */
    private static final int SETTLE_TICKS = 50, GUARD_TICKS = 100;
    /** Sol voulu tout autour de la place, et le moins qu'on accepte faute de mieux (vu en jeu : depose a 2 blocs du vide). */
    private static final int MARGIN = 5, EDGE = 2;
    /** Tombe d'autant sans rien dessous sur cette hauteur : il est dans le vide. */
    private static final int FALLEN = 3, VOID_BELOW = 24;

    private static final class Watch {
        /** 0 : tranquille ; 1 : l'oeil rejette le joueur. */
        double strain;
        float sent = -1;
        @Nullable Vec3 last;
        /** Pas d'autre rejet avant ce tick du serveur. */
        int restUntil;
        int toldAt = -1000;
        @Nullable Search search;
        /** Dernier endroit connu, devenu dangereux. */
        @Nullable BlockPos spoiled;
        /** Ou il vient d'etre depose, et quand (tick du serveur). */
        @Nullable Vec3 landed;
        int landedAt;
        /** Heure (ms) depuis laquelle il devrait etre parti, 0 sinon. */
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
        // coffres, machines, lits ; poser un bloc reste permis : il faut pouvoir repartir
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
        // apres RiftDeath
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, BiomeGaze::onRespawnPosition);
        // le client a tout oublie
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> forget(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> forget(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> WATCHES.clear());
    }

    // --- droits ------------------------------------------------------------------------------------------------------

    public static String id(Kind kind) {
        return kind.name().toLowerCase(Locale.ROOT);
    }

    /** Biomes que la config ferme. */
    public static boolean isGuarded(Kind kind) {
        return kind != Kind.REEFS && DimensionConfig.closedBiomes().contains(id(kind));
    }

    public static boolean isOpen(Player player, Kind kind) {
        return !isGuarded(kind) || player.getData(RiftTravel.BIOMES.get()).getBoolean(id(kind));
    }

    /** Ce joueur a gagne l'entree de ce biome, meme si la config le laisse ouvert a tous. */
    public static boolean hasKey(Player player, Kind kind) {
        return player.getData(RiftTravel.BIOMES.get()).getBoolean(id(kind));
    }

    /** Ouvre ce biome a ce joueur, pour toujours. {@code scene} : l'oeil se ferme sous ses yeux des qu'il est tranquille. */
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

    /** Un vaisseau ne saute pas vers une ile fermee a ce joueur (inconnu ou absent : permis, l'oeil jugera ceux qui sont a bord). */
    public static boolean refusesJump(ServerLevel to, Vec3 arrival, @Nullable UUID id) {
        final ServerPlayer player = id == null ? null : to.getServer().getPlayerList().getPlayer(id);
        return player != null && RiftWorld.isRift(to) && !spared(player) && depth(player, arrival) > 0;
    }

    private static boolean spared(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    // --- lieux -------------------------------------------------------------------------------------------------------

    /** Blocs parcourus depuis la limite du biome ferme le plus proche (negatif dehors, tres negatif loin de tout). */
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

    /** L'ile fermee ou se trouve le joueur, ou dont il est a moins de {@code -margin} blocs. */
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
        final int ci = Math.floorDiv((int) Math.floor(at.x), GiantIslands.CELL), cj = Math.floorDiv((int) Math.floor(at.z), GiantIslands.CELL);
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

    /** Position dans le monde : un siege ou un coffre de vaisseau est range par Sable tres loin de la. */
    private static Vec3 where(Level level, Vec3 at) {
        return TheRift.worldPosition.apply(level, at);
    }

    // --- le regard ---------------------------------------------------------------------------------------------------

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
        // le jeu brouille un peu le bord des biomes : au contact, c'est le biome sous les pieds qui compte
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
        // la place ou le deposer se prepare avant meme qu'il entre
        final Island island = spared(player) || depth < -PREPARE ? null : over(player, at, -PREPARE);
        if (island == null) {
            watch.search = null;
            watch.waiting = 0;
        } else {
            Vec3 to = refuge(player, watch, at, island);
            if (to != null && watch.strain >= 1 && !sure(player.serverLevel(), to)) {
                // prete depuis un moment, la place a change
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
                        // plutot attendre qu'etre depose dans le vide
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

    /** Un joueur depose la y tient, et ne tombe pas au premier pas. */
    private static boolean sure(ServerLevel rift, Vec3 at) {
        return SafeSpots.safe(rift, at) && SafeSpots.steady(rift, at, EDGE);
    }

    /** Quand aucune ile n'est trouvee : dernier endroit connu, colonie, aire d'atterrissage ; null si aucun n'est sur. */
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

    /** Vient-il d'etre depose par l'oeil ? Le client peut l'ignorer encore. */
    public static boolean settling(ServerPlayer player) {
        final Watch watch = WATCHES.get(player.getUUID());
        return watch != null && watch.landed != null && player.server.getTickCount() - watch.landedAt < SETTLE_TICKS;
    }

    /** Juste apres l'arrivee, l'ecran encore cache : s'il tombe dans le vide, il est remis ou il a ete depose. */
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

    /** Pose le joueur, sans vitesse ni chute. */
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

    /** Hors de toute ile fermee, ilots de sa cote compris. */
    private static boolean outer(Player player, Vec3 at) {
        return around(player, at).stream().allMatch(island -> island.value(at.x, at.z) < OUTER);
    }

    /**
     * Ou deposer le joueur : son dernier endroit sur, sinon l'ile exterieure la plus proche. Rien n'est genere en bloquant le serveur : les
     * troncons sont demandes d'avance par tickets. Null tant que la place n'est pas prete.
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

    /** Demande ces troncons sans attendre ; vrai quand ils sont la. */
    private static boolean loaded(ServerLevel rift, BlockPos pos, int radius) {
        final ChunkPos center = new ChunkPos(pos);
        rift.getChunkSource().addRegionTicket(TICKET, center, radius, center);
        return ChunkPos.rangeClosed(center, radius).allMatch(chunk -> rift.getChunkSource().getChunkNow(chunk.x, chunk.z) != null);
    }

    /** Terre de l'autre cote du vide, cherchee dans le bruit du terrain en s'ecartant du joueur, un peu a chaque tick. */
    private static final class Search {
        /** Temps de recherche par tick, en nanosecondes : a l'approche, puis quand le joueur doit partir. */
        private static final long CALM = 2_000_000, URGENT = 12_000_000;
        final Island island;
        final Vec3 from;
        private final List<BlockPos> found = new ArrayList<>();
        private int ray;
        private double r;
        private int next = -1;
        /** Premier passage : loin de tout bord ; second : le mieux qu'on trouve. */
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
            // les voisins aussi : le client ne voit un troncon que quand ils sont la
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
                    // au milieu de son troncon : la recherche d'une place sure n'en charge pas d'autre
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

    /** Dernier endroit sur du joueur, si on peut encore s'y tenir. */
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
        // sinon le crochet, reste plante dans l'ile, l'y ramene
        RiftGrapple.set(player, false);
        // la monture revient avec lui, mais il n'est plus dessus ; un vaisseau reste ou il est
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
        fr.luc.therift.dimension.progress.Milestones.award(player, "adventure/gaze", VORTEX_MS / 50 + 20);
        TheRift.LOGGER.info("Le regard rejette {} de {} ({} {}) vers {}, attente {} ms", player.getScoreboardName(), id(island.kind()), (int) at.x,
                (int) at.z, to, Util.getMillis() - watch.waiting);
        watch.waiting = 0;
        watch.search = null;
        watch.spoiled = null;
    }

    /** Sous le regard, on ne prend rien : ni bloc, ni contenu. Le dit au plus toutes les 3 s. */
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

    /** Yeux des iles fermees autour du joueur, renvoyes quand la liste change. */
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
