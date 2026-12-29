package fr.luc.therift.navigation.wreck;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.api.DistressBeaconEvent;
import fr.luc.therift.dimension.api.RiftEntryEvent;
import fr.luc.therift.dimension.network.PassagePayload;
import fr.luc.therift.dimension.rift.NaturalRiftEntity;
import fr.luc.therift.dimension.rift.NaturalRifts;
import fr.luc.therift.dimension.rift.RiftTravel;
import fr.luc.therift.dimension.rift.SafeSpots;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.content.RiftContent;
import fr.luc.therift.navigation.content.RiftSounds;
import fr.luc.therift.navigation.jump.Passage;
import fr.luc.therift.navigation.jump.RiftHud;
import fr.luc.therift.navigation.rift.RiftCrossing;
import fr.luc.therift.navigation.rift.RiftEntity;
import fr.luc.therift.navigation.rift.RiftPassengers;
import fr.luc.therift.navigation.warp.JumpInertia;
import fr.luc.therift.navigation.warp.ShipGroup;
import fr.luc.therift.navigation.warp.ShipStabilizer;
import fr.luc.therift.navigation.warp.ShipWarpService;
import fr.luc.therift.navigation.warp.WarpResult;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Naufrage (etape 6b) : un saut peut etre devie et finir sur l'ile de crash de The Rift. Le tirage est secret, fait a
 * l'ouverture de la faille ; le vaisseau traverse normalement, attend dans une faille au-dessus de l'aire pendant le
 * vortex, descend et reste cloue au sol ({@link WreckNail}). Une expedition commence alors : plus aucun naufrage tant
 * qu'elle dure.
 */
public final class Shipwreck {
    /** Hauteur de la faille au-dessus de la position finale, si le monde le permet. */
    private static final int DROP = 45;
    private static final int MAX_Y = 250;
    /** Le vortex d'un naufrage doit laisser le temps de virer au rouge ; un long trajet ne l'allonge pas trop (ms). */
    private static final int MIN_VORTEX_MS = 8_000;
    private static final int MAX_VORTEX_MS = 15_000;
    /** Moment ou le vortex vire au rouge (voir client/RiftPassage). */
    private static final int RED_TICKS = 50;
    /** Descente (blocs/s) : prise de vitesse moins forte que la gravite de The Rift, pour ne pas decoller les passagers debout. */
    private static final double MAX_SPEED = 14, ACCELERATION = 7, BRAKING = 6, TOUCH_SPEED = 0.8;
    private static final int MAX_DESCENT_TICKS = 600;
    /** Distance horizontale maximale entre le vaisseau et l'ancre de depart. */
    private static final double DEPARTURE_RADIUS = 96;
    private static final int RESCUE_TICKS = 30 * 20;
    private static final int RESCUE_WAIT = 5 * 20;
    private static final int WRECK_COLOR = 0xFF3B4E;

    /** Tirage fait a l'ouverture de la faille, garde jusqu'au saut. */
    private record Draw(boolean wreck, boolean forced) {
    }

    /** Verdict au moment du saut. {@code counts} : un saut reussi fait monter la chance. */
    public record Verdict(boolean counts, @Nullable LandingPlan landing, boolean forced) {
    }

    private static final Map<UUID, Draw> DRAWS = new HashMap<>();
    /** Joueurs qui viennent de se reconnecter : a examiner a ce tick du serveur. */
    private static final Map<UUID, Integer> LOGGED_IN = new HashMap<>();
    /** Derniere faille de secours de chaque ancre (tick du serveur). */
    private static final Map<UUID, Integer> RESCUES = new HashMap<>();
    private static final List<Descent> DESCENTS = new ArrayList<>();

    private Shipwreck() {
    }

    public static void register() {
        WreckNail.register();
        TheRift.jumpsCanFail = () -> RiftConfig.SHIPWRECK_ENABLED.get();
        TheRift.occupied = Shipwreck::occupied;
        NeoForge.EVENT_BUS.addListener(Shipwreck::onServerTick);
        NeoForge.EVENT_BUS.addListener(Shipwreck::onLogout);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                LOGGED_IN.put(player.getUUID(), player.server.getTickCount() + 20);
            }
        });
        NeoForge.EVENT_BUS.addListener((RiftEntryEvent event) -> join(event.getPlayer()));
        NeoForge.EVENT_BUS.addListener((DistressBeaconEvent event) -> openRescue(event.getPlayer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            DRAWS.clear();
            LOGGED_IN.clear();
            RESCUES.clear();
            DESCENTS.clear();
        });
    }

    // --- chance et tirage --------------------------------------------------------------------------------------------

    public static double chance(MinecraftServer server) {
        final double chance = ShipwreckData.get(server).chance;
        return chance < 0 ? RiftConfig.SHIPWRECK_BASE.get() : chance;
    }

    static void setChance(MinecraftServer server, double chance) {
        final ShipwreckData data = ShipwreckData.get(server);
        data.chance = chance;
        data.setDirty();
    }

    /** Un saut reussi, avec ou sans equipage : la chance monte. */
    public static void jumped(MinecraftServer server, Verdict verdict) {
        final double max = RiftConfig.SHIPWRECK_MAX.get();
        final double now = chance(server);
        if (verdict.counts() && now < max) {
            setChance(server, Math.min(max, now + RiftConfig.SHIPWRECK_STEP.get()));
        }
    }

    /** Jauge de la console : 0 calme, 1 instable, 2 tres instable ; calme aussi quand aucun naufrage n'est possible. */
    public static int instability(MinecraftServer server) {
        if (idle(server) != null) {
            return 0;
        }
        final double chance = chance(server);
        return chance < 0.12 ? 0 : chance < 0.30 ? 1 : 2;
    }

    /** Raison pour laquelle aucun vaisseau ne peut faire naufrage (ni la chance monter), ou null. */
    @Nullable
    static String idle(MinecraftServer server) {
        return idle(server, false);
    }

    /** {@code forced} : un naufrage force par commande n'attend pas la mort du dragon. */
    @Nullable
    private static String idle(MinecraftServer server, boolean forced) {
        if (!RiftConfig.SHIPWRECK_ENABLED.get()) {
            return "disabled in the config";
        }
        if (!forced && !NaturalRifts.dragonDefeated(server)) {
            return "the Ender Dragon has not been defeated";
        }
        if (server.getLevel(RiftWorld.LEVEL) == null) {
            return "no therift:rift dimension";
        }
        return ShipwreckData.get(server).expedition != null ? "an expedition is under way" : null;
    }

    /** La faille de depart s'ouvre : tirage secret, et tronçons de l'aire charges d'avance s'il est mauvais. */
    public static void onDeparture(MinecraftServer server, ServerSubLevel ship) {
        final ServerLevel rift = server.getLevel(RiftWorld.LEVEL);
        final boolean forced = ShipwreckData.get(server).forced;
        if (idle(server, forced) != null || rift == null) {
            return;
        }
        if (!LandingPlan.hasRoom(rift, LandingPlan.shape(ship, ShipGroup.of(ship)), ShipwreckData.get(server))) {
            return;
        }
        if (DRAWS.computeIfAbsent(ship.getUniqueId(), id -> draw(server)).wreck() || forced) {
            preload(rift);
        }
    }

    private static Draw draw(MinecraftServer server) {
        return new Draw(server.overworld().random.nextDouble() < chance(server), false);
    }

    private static void preload(ServerLevel rift) {
        final ChunkPos center = new ChunkPos(RiftWorld.LANDING);
        rift.getChunkSource().addRegionTicket(TicketType.PORTAL, center, 6, RiftWorld.LANDING);
    }

    /**
     * Verdict au moment du saut, une fois les passagers debout tues et les amarrages laches. Un vaisseau sans equipage
     * vivant ne fait jamais naufrage (decision de Luc), sauf naufrage force par commande.
     */
    public static Verdict judge(MinecraftServer server, ServerSubLevel ship) {
        final Draw early = DRAWS.remove(ship.getUniqueId());
        final ServerLevel rift = server.getLevel(RiftWorld.LEVEL);
        final Verdict normal = new Verdict(false, null, false);
        final ShipwreckData data = ShipwreckData.get(server);
        final boolean forced = data.forced;
        if (idle(server, forced) != null || rift == null) {
            return normal;
        }
        final LandingPlan.Shape shape = LandingPlan.shape(ship, ShipGroup.of(ship));
        if (!LandingPlan.hasRoom(rift, shape, data)) {
            TheRift.LOGGER.info("Vaisseau {} trop grand ({} x {} x {}) ou plus de place sur l'aire : jamais devie", ship.getUniqueId(),
                    (int) shape.box().getXsize(), (int) shape.box().getYsize(), (int) shape.box().getZsize());
            return normal;
        }
        final Verdict counted = new Verdict(true, null, false);
        final Draw draw = forced ? new Draw(true, true) : early != null ? early : draw(server);
        if (!draw.wreck() || (!forced && crew(ship.getLevel(), ship).isEmpty())) {
            return counted;
        }
        final LandingPlan landing = LandingPlan.find(rift, shape, data);
        return landing == null ? counted : new Verdict(true, landing, forced);
    }

    /** Joueurs vivants a bord (assis, ou epargnes par la faille). */
    private static List<ServerPlayer> crew(ServerLevel level, ServerSubLevel ship) {
        final Set<ServerPlayer> crew = new HashSet<>();
        final List<ServerSubLevel> group = ShipGroup.of(ship);
        for (ServerSubLevel member : group) {
            crew.addAll(level.getEntitiesOfClass(ServerPlayer.class, member.boundingBox().toMojang().inflate(1.0),
                    p -> p.isAlive() && !p.isSpectator() && RiftPassengers.isAboard(p, group)));
        }
        return new ArrayList<>(crew);
    }

    // --- saut devie --------------------------------------------------------------------------------------------------

    /**
     * Envoie le vaisseau dans The Rift. En cas d'echec, rien n'a change (instantane de secours compris) et l'appelant
     * rend les cellules.
     *
     * @param distance distance du saut prevu, pour la duree du vortex
     * @param target   ancre visee
     */
    public static WarpResult divert(MinecraftServer server, ServerSubLevel ship, Verdict verdict, int distance, AnchorRecord target) {
        final LandingPlan landing = verdict.landing();
        final ServerLevel from = ship.getLevel();
        final ServerLevel rift = server.getLevel(RiftWorld.LEVEL);
        final UUID shipId = ship.getUniqueId();
        final List<ServerPlayer> crew = crew(from, ship);
        final AABB start = ship.boundingBox().toMojang();
        final Map<UUID, Vec3> entries = new HashMap<>();
        crew.forEach(p -> entries.put(p.getUUID(), ground(from, p.position())));

        final int millis = Math.max(MIN_VORTEX_MS, Math.min(MAX_VORTEX_MS, Passage.minMillis(distance)));
        for (ServerPlayer player : Passage.aboard(from, ship)) {
            PacketDistributor.sendToPlayer(player, new PassagePayload(millis, true, true));
        }
        final double drop = Math.max(8, Math.min(DROP, MAX_Y - landing.box().maxY));
        final Vector3d hold = new Vector3d(landing.goals().get(shipId).pos()).add(0, drop, 0);
        preload(rift);
        final WarpResult result = ShipWarpService.get().warp(ship, rift, hold, new Vector3d(), landing.turn());
        if (!result.success()) {
            return result;
        }

        final ShipwreckData data = ShipwreckData.get(server);
        final ShipwreckData.Expedition expedition = new ShipwreckData.Expedition(shipId);
        expedition.ships.addAll(landing.goals().keySet());
        expedition.targetAnchor = target.id;
        expedition.departureAnchor = departureAnchor(server, from, start.getCenter(), landing.goals().keySet());
        expedition.crewless = verdict.forced() && crew.isEmpty();
        data.expedition = expedition;
        if (verdict.forced()) {
            data.forced = false;
        }
        data.landings.putAll(landing.goals());
        data.wrecks.put(shipId, landing.box());
        data.setDirty();

        final int holdTicks = crew.isEmpty() ? 40 : millis / 50 + 10;
        for (ServerPlayer player : crew) {
            if (RiftWorld.isRift(player.level())) {
                RiftTravel.boarded(player, from, entries.get(player.getUUID()));
                RiftTravel.protect(player, holdTicks + 200);
                expedition.members.put(player.getUUID(), 0L);
                // une fois le vaisseau pose
                fr.luc.therift.dimension.progress.Milestones.award(player, "navigation/wreck", holdTicks + 160);
            }
        }
        DESCENTS.add(new Descent(shipId, landing, drop, holdTicks));
        final List<ServerPlayer> watching = crew.stream().filter(p -> p.isAlive() && RiftWorld.isRift(p.level())).toList();
        if (!watching.isEmpty()) {
            final List<AABB> others = data.wrecks.entrySet().stream().filter(w -> !w.getKey().equals(shipId)).map(Map.Entry::getValue).toList();
            WreckScene.play(rift, watching, landing.box(), others, drop, millis / 50, holdTicks - millis / 50, Descent.falls(drop));
        }

        final Vec3 center = landing.box().getCenter().add(0, drop, 0);
        final RiftEntity arrival = RiftContent.RIFT.get().create(rift);
        if (arrival != null) {
            // Faille couchee : le vaisseau en tombe.
            final Vec3 down = new Vec3(0, -1, 0);
            final AABB box = landing.box();
            final float width = (float) Math.min(60, (box.getXsize() + 4) * 1.4);
            final float length = (float) Math.min(80, Math.max((box.getZsize() + 4) * 1.7, width * 0.9));
            arrival.setup(center, down, width, length, WRECK_COLOR);
            arrival.setLifetime(holdTicks + 80);
            rift.addFreshEntity(arrival);
        }
        rift.playSound(null, BlockPos.containing(center), RiftSounds.RIFT_TEAR.get(), SoundSource.BLOCKS, 6.0f, 0.7f);
        TheRift.LOGGER.info("Naufrage du vaisseau {} : {} sous-niveau(x), {} membre(s), pose en {} (faille {} blocs plus haut), ancres {} et {}",
                shipId, landing.goals().size(), expedition.members.size(), landing.goals().get(shipId).pos(), (int) drop, target.code,
                expedition.departureAnchor);
        return result;
    }

    /** Sol sous le joueur : son point d'entree. Au-dessus du vide, sa position. */
    private static Vec3 ground(ServerLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos at = BlockPos.containing(pos).mutable();
        while (at.getY() > level.getMinBuildHeight()) {
            final BlockState state = level.getBlockState(at);
            if (!state.getCollisionShape(level, at).isEmpty() || !state.getFluidState().isEmpty()) {
                return new Vec3(pos.x, at.getY() + 1, pos.z);
            }
            at.move(0, -1, 0);
        }
        return pos;
    }

    @Nullable
    private static UUID departureAnchor(MinecraftServer server, ServerLevel from, Vec3 pos, Set<UUID> ships) {
        AnchorRecord best = null;
        double bestDistance = DEPARTURE_RADIUS * DEPARTURE_RADIUS;
        for (AnchorRecord anchor : AnchorRegistry.get(server).all()) {
            if (anchor.dimension != from.dimension() || (anchor.mothership != null && ships.contains(anchor.mothership))) {
                continue;
            }
            final double dx = anchor.pos.getX() + 0.5 - pos.x;
            final double dz = anchor.pos.getZ() + 0.5 - pos.z;
            if (dx * dx + dz * dz <= bestDistance) {
                bestDistance = dx * dx + dz * dz;
                best = anchor;
            }
        }
        return best == null ? null : best.id;
    }

    /** Vaisseau naufrage : en descente ou cloue. */
    public static boolean wrecked(ServerSubLevel ship) {
        return WreckNail.isNailed(ship)
                || ShipwreckData.get(ship.getLevel().getServer()).landings.containsKey(ship.getUniqueId());
    }

    /** Attente dans la faille, puis descente a plat jusqu'au contact. */
    /** Vaisseau en pleine descente de naufrage, pilote par {@link Descent}. */
    static boolean descending(UUID ship) {
        return DESCENTS.stream().anyMatch(descent -> descent.plan.goals().containsKey(ship));
    }

    private static final class Descent {
        final UUID ship;
        final LandingPlan plan;
        final double drop;
        final int holdTicks;
        int age;
        int missing;
        double speed;

        Descent(UUID ship, LandingPlan plan, double drop, int holdTicks) {
            this.ship = ship;
            this.plan = plan;
            this.drop = drop;
            this.holdTicks = holdTicks;
        }

        /** Vitesse au tick suivant (blocs/s), a cette hauteur au-dessus de la pose. */
        static double faster(double speed, double left) {
            return Math.min(Math.min(speed + ACCELERATION / 20, MAX_SPEED), Math.sqrt(2 * BRAKING * Math.max(0, left)) + TOUCH_SPEED);
        }

        /** Hauteur prevue a chaque tick de la chute, pour la camera. */
        static List<Double> falls(double drop) {
            final List<Double> heights = new ArrayList<>();
            double left = drop, speed = 0;
            while (left > 0.06 && heights.size() < MAX_DESCENT_TICKS) {
                speed = faster(speed, left);
                left -= speed / 20;
                heights.add(Math.max(0, left));
            }
            return heights;
        }

        /** Vrai quand c'est fini. */
        boolean tick(ServerLevel rift) {
            final ServerSubLevel main = WreckNail.find(rift, ship);
            if (main == null) {
                // Pas encore arrive, ou decharge : la pose est sauvegardee, settle() finira le travail.
                return ++missing > 100;
            }
            age++;
            if (age == RED_TICKS) {
                final Component text = Component.translatable("message.therift.wreck.diverted").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                members(rift.getServer()).forEach(p -> p.sendSystemMessage(text));
            }
            final double goalY = plan.goals().get(ship).pos().y;
            final double left = main.logicalPose().position().y() - goalY;
            double height = drop;
            if (age > holdTicks) {
                if (left <= 0.06 || age > holdTicks + MAX_DESCENT_TICKS) {
                    land(rift, plan);
                    return true;
                }
                speed = faster(speed, left);
                height = left;
            }
            final PhysicsPipeline pipeline = pipeline(rift);
            for (Map.Entry<UUID, ShipwreckData.Goal> e : plan.goals().entrySet()) {
                final ServerSubLevel member = WreckNail.find(rift, e.getKey());
                if (member == null || pipeline == null) {
                    continue;
                }
                final Vector3d velocity = new Vector3d(e.getValue().pos()).add(0, height, 0)
                        .sub(member.logicalPose().position()).mul(4).add(0, -speed, 0);
                pipeline.resetVelocity(member);
                pipeline.addLinearAndAngularVelocity(member, velocity,
                        ShipStabilizer.correction(member.logicalPose().orientation(), e.getValue().rot()));
                pipeline.wakeUp(member);
            }
            return false;
        }
    }

    @Nullable
    private static PhysicsPipeline pipeline(ServerLevel level) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        return container == null ? null : container.physicsSystem().getPipeline();
    }

    /** Contact : chaque sous-niveau est pose exactement et cloue ; choc, poussiere, message d'arrivee. */
    private static void land(ServerLevel rift, LandingPlan plan) {
        final MinecraftServer server = rift.getServer();
        final List<ServerSubLevel> ships = new ArrayList<>();
        plan.goals().keySet().forEach(id -> Optional.ofNullable(WreckNail.find(rift, id)).ifPresent(ships::add));
        final var aboard = JumpInertia.collect(rift, ships);
        settle(rift, plan.goals());
        // L'arret net ne doit pas projeter un passager qui se leve.
        JumpInertia.settle(aboard);
        final AABB box = plan.box();
        final Vec3 at = new Vec3(box.getCenter().x, box.minY, box.getCenter().z);
        rift.playSound(null, BlockPos.containing(at), RiftSounds.CONNECTOR_DOCK.get(), SoundSource.BLOCKS, 6.0f, 0.5f);
        rift.playSound(null, BlockPos.containing(at), RiftSounds.JUMP_ARRIVE.get(), SoundSource.BLOCKS, 5.0f, 0.5f);
        dust(rift, box);
        for (ServerPlayer player : members(server)) {
            if (RiftWorld.isRift(player.level())) {
                RiftTravel.protect(player, 60);
                player.sendSystemMessage(Component.translatable("message.therift.wreck.arrival"));
            }
        }
        TheRift.LOGGER.info("Epave posee en {} {} {}", at.x, at.y, at.z);
    }

    private static void dust(ServerLevel rift, AABB box) {
        final double step = Math.max(1.5, (box.getXsize() + box.getZsize()) / 40);
        for (double d = 0; d < 2 * (box.getXsize() + box.getZsize()); d += step) {
            final double sx = box.getXsize(), sz = box.getZsize();
            final double x = d < sx ? box.minX + d : d < sx + sz ? box.maxX : d < 2 * sx + sz ? box.maxX - (d - sx - sz) : box.minX;
            final double z = d < sx ? box.minZ : d < sx + sz ? box.minZ + (d - sx) : d < 2 * sx + sz ? box.maxZ : box.maxZ - (d - 2 * sx - sz);
            final int y = rift.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            final BlockState ground = rift.getBlockState(BlockPos.containing(x, y - 1, z));
            for (ServerPlayer viewer : rift.players()) {
                if (!ground.isAir()) {
                    rift.sendParticles(viewer, new BlockParticleOption(ParticleTypes.BLOCK, ground), true, x, y + 0.3, z, 12, 0.6, 0.3, 0.6, 0.25);
                }
                rift.sendParticles(viewer, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, y + 0.4, z, 2, 0.5, 0.2, 0.5, 0.03);
                rift.sendParticles(viewer, ParticleTypes.POOF, true, x, y + 0.3, z, 3, 0.6, 0.2, 0.6, 0.08);
            }
        }
    }

    /** Cloue les sous-niveaux presents ; les absents restent a poser quand ils seront charges. */
    private static void settle(ServerLevel rift, Map<UUID, ShipwreckData.Goal> goals) {
        final ShipwreckData data = ShipwreckData.get(rift.getServer());
        for (Map.Entry<UUID, ShipwreckData.Goal> e : Map.copyOf(goals).entrySet()) {
            final ServerSubLevel ship = WreckNail.find(rift, e.getKey());
            if (ship != null) {
                WreckNail.nail(ship, e.getValue().pos(), e.getValue().rot());
                data.landings.remove(e.getKey());
                data.setDirty();
            }
        }
    }

    // --- liberation --------------------------------------------------------------------------------------------------

    /** Libere une epave et ce qui lui est amarre (etape 6g). Vrai si quelque chose etait cloue. */
    public static boolean release(ServerSubLevel ship) {
        boolean released = false;
        for (ServerSubLevel member : ShipGroup.of(ship)) {
            released |= WreckNail.release(member);
            forget(member.getLevel().getServer(), member.getUniqueId());
        }
        return released;
    }

    /** L'epave n'existe plus, ou n'est plus clouee : sa place est libre. */
    static void forget(MinecraftServer server, UUID ship) {
        final ShipwreckData data = ShipwreckData.get(server);
        if (data.wrecks.remove(ship) != null | data.landings.remove(ship) != null) {
            data.setDirty();
        }
    }

    // --- expedition --------------------------------------------------------------------------------------------------

    private static List<ServerPlayer> members(MinecraftServer server) {
        final ShipwreckData.Expedition expedition = ShipwreckData.get(server).expedition;
        final List<ServerPlayer> online = new ArrayList<>();
        if (expedition != null) {
            for (UUID id : expedition.members.keySet()) {
                final ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    online.add(player);
                }
            }
        }
        return online;
    }

    /** Un joueur entre a pied dans The Rift pendant l'expedition : il la rejoint. */
    private static void join(ServerPlayer player) {
        final ShipwreckData data = ShipwreckData.get(player.server);
        if (data.expedition != null) {
            data.expedition.members.put(player.getUUID(), 0L);
            data.setDirty();
        }
    }

    static boolean end(MinecraftServer server) {
        final ShipwreckData data = ShipwreckData.get(server);
        if (data.expedition == null) {
            return false;
        }
        data.expedition = null;
        data.chance = -1;
        data.setDirty();
        TheRift.LOGGER.info("Expedition terminee : la chance de naufrage revient a {} %", Math.round(chance(server) * 100));
        return true;
    }

    private static void updateExpedition(MinecraftServer server, ShipwreckData data) {
        final ShipwreckData.Expedition expedition = data.expedition;
        final long now = System.currentTimeMillis();
        final long patience = (long) (RiftConfig.SHIPWRECK_OFFLINE_DAYS.get() * 86_400_000.0);
        final boolean changed = expedition.members.entrySet().removeIf(e -> {
            final ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            if (player != null) {
                e.setValue(0L);
                // Mort dans The Rift : il y est encore jusqu'a sa reapparition.
                return player.isAlive() && !RiftWorld.isRift(player.level());
            }
            if (e.getValue() == 0) {
                e.setValue(now);
                data.setDirty();
            }
            return now - e.getValue() > patience;
        });
        if (changed) {
            data.setDirty();
        }
        if (expedition.members.isEmpty() && !expedition.crewless) {
            end(server);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        final MinecraftServer server = event.getServer();
        final ServerLevel rift = server.getLevel(RiftWorld.LEVEL);
        if (rift == null) {
            return;
        }
        DESCENTS.removeIf(d -> d.tick(rift));
        final ShipwreckData data = ShipwreckData.get(server);
        if (!LOGGED_IN.isEmpty()) {
            LOGGED_IN.entrySet().removeIf(e -> {
                if (e.getValue() > server.getTickCount()) {
                    return false;
                }
                final ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
                if (player != null) {
                    followShip(player, rift, data);
                }
                return true;
            });
        }
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        if (data.expedition != null) {
            updateExpedition(server, data);
        }
        if (!data.landings.isEmpty()) {
            if (DESCENTS.isEmpty()) {
                // Serveur arrete, ou vaisseau decharge pendant la descente : pose directe.
                settle(rift, data.landings);
            } else {
                preload(rift);
            }
        }
        for (Map.Entry<UUID, Draw> e : DRAWS.entrySet()) {
            if (e.getValue().wreck() && RiftEntity.departureOf(e.getKey()) != null) {
                preload(rift);
            }
        }
    }

    // --- joueur deconnecte a bord ------------------------------------------------------------------------------------

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LOGGED_IN.remove(player.getUUID());
        final ShipwreckData data = ShipwreckData.get(player.server);
        if (data.expedition != null && player.isAlive() && !RiftWorld.isRift(player.level())
                && data.expedition.members.remove(player.getUUID()) != null) {
            data.setDirty();
        }
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(player.serverLevel());
        if (container == null || RiftWorld.isRift(player.level()) || !player.isAlive()) {
            return;
        }
        final List<UUID> ships = new ArrayList<>();
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            if (!ship.isRemoved() && ship.boundingBox().toMojang().inflate(1.0).contains(player.position())) {
                ships.add(ship.getUniqueId());
            }
        }
        if (!ships.isEmpty()) {
            data.leftAboard.put(player.getUUID(), ships);
            data.setDirty();
        }
    }

    /** Le vaisseau ou ce joueur s'etait deconnecte a fait naufrage : il arrive a cote de l'epave, si l'expedition dure. */
    private static void followShip(ServerPlayer player, ServerLevel rift, ShipwreckData data) {
        final List<UUID> ships = data.leftAboard.remove(player.getUUID());
        if (ships == null) {
            return;
        }
        data.setDirty();
        final ShipwreckData.Expedition expedition = data.expedition;
        if (expedition == null || !player.isAlive() || RiftWorld.isRift(player.level())
                || ships.stream().noneMatch(expedition.ships::contains)) {
            return;
        }
        final AABB wreck = data.wrecks.get(expedition.ship);
        RiftTravel.enter(player, ground(player.serverLevel(), player.position()), wreck == null ? null : beside(rift, wreck));
        TheRift.LOGGER.info("{} s'etait deconnecte a bord du vaisseau {} : il rejoint l'epave", player.getScoreboardName(), expedition.ship);
    }

    @Nullable
    private static Vec3 beside(ServerLevel rift, AABB wreck) {
        final Vec3 c = wreck.getCenter();
        for (int ring = 2; ring <= 14; ring += 3) {
            for (Vec3 side : List.of(new Vec3(wreck.maxX + ring, 0, c.z), new Vec3(wreck.minX - ring, 0, c.z),
                    new Vec3(c.x, 0, wreck.maxZ + ring), new Vec3(c.x, 0, wreck.minZ - ring))) {
                final Vec3 at = Vec3.atBottomCenterOf(SafeSpots.surface(rift, BlockPos.containing(side.x, wreck.minY, side.z)));
                if (SafeSpots.safe(rift, at) && !occupied(rift, at)) {
                    return at;
                }
            }
        }
        return null;
    }

    /** Un vaisseau occupe-t-il cette place ? */
    private static boolean occupied(ServerLevel level, Vec3 at) {
        final AABB body = new AABB(at.x - 1, at.y - 0.5, at.z - 1, at.x + 1, at.y + 2.5, at.z + 1);
        if (RiftWorld.isRift(level) && ShipwreckData.get(level.getServer()).wrecks.values().stream().anyMatch(body::intersects)) {
            return true;
        }
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        return container != null && container.getAllSubLevels().stream()
                .anyMatch(s -> !s.isRemoved() && s.boundingBox().toMojang().intersects(body));
    }

    // --- secours -----------------------------------------------------------------------------------------------------

    private static void openRescue(ServerPlayer player) {
        final ShipwreckData data = ShipwreckData.get(player.server);
        if (data.expedition == null || !data.expedition.members.containsKey(player.getUUID()) || data.expedition.rescueOpen) {
            return;
        }
        data.expedition.rescueOpen = true;
        data.setDirty();
        final List<String> names = new ArrayList<>();
        for (UUID id : new UUID[]{data.expedition.targetAnchor, data.expedition.departureAnchor}) {
            final AnchorRecord anchor = AnchorRegistry.get(player.server).get(id);
            final String name = anchor == null ? "" : anchor.name.contains(anchor.code) ? anchor.name : anchor.name + " (" + anchor.code + ")";
            if (anchor != null && !names.contains(name)) {
                names.add(name);
            }
        }
        if (!names.isEmpty()) {
            player.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.therift.rescue.open",
                    String.join(", ", names)).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    /** Cette ancre ouvre-t-elle des failles de secours en ce moment ? */
    public static boolean rescueOpen(MinecraftServer server, AnchorRecord anchor) {
        final ShipwreckData.Expedition expedition = ShipwreckData.get(server).expedition;
        return expedition != null && expedition.rescueOpen
                && (anchor.id.equals(expedition.targetAnchor) || anchor.id.equals(expedition.departureAnchor));
    }

    /** Bouton de l'ancre : faille a pied pres du joueur, sans attraction, vers l'ile de crash. */
    public static void openRescueRift(ServerPlayer player, AnchorRecord anchor) {
        if (!rescueOpen(player.server, anchor)) {
            return;
        }
        final int now = player.server.getTickCount();
        if (RESCUES.getOrDefault(anchor.id, -RESCUE_WAIT) + RESCUE_WAIT > now) {
            player.displayClientMessage(Component.translatable("message.therift.rescue.wait").withStyle(ChatFormatting.RED), true);
            return;
        }
        RESCUES.put(anchor.id, now);
        final ServerLevel level = player.serverLevel();
        // Le joueur regarde l'ancre : la faille s'ouvre sur le cote, la ou rien ne le separe d'elle.
        // Sur le pont d'un vaisseau, il n'y a pas de sol du monde : elle s'ouvre a sa hauteur.
        final boolean aboard = Sable.HELPER.getTrackingSubLevel(player) != null;
        Vec3 floor = null;
        float yaw = player.getYRot();
        for (int turn : new int[]{55, -55, 90, -90, 180, 0}) {
            final Vec3 beside = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + turn).scale(3.5));
            final Vec3 at = aboard ? beside : SafeSpots.near(level, BlockPos.containing(beside), 1).orElse(null);
            if (at != null && level.clip(new ClipContext(player.getEyePosition(), at.add(0, 1.2, 0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                floor = at;
                yaw = player.getYRot() + turn;
                break;
            }
        }
        if (floor == null) {
            floor = player.position().subtract(Vec3.directionFromRotation(0, player.getYRot()).scale(2));
        }
        NaturalRiftEntity.open(level, floor, yaw, RESCUE_TICKS, 0);
        fr.luc.therift.dimension.progress.Milestones.award(player, "navigation/rescue");
        player.displayClientMessage(Component.translatable("message.therift.rescue.rift").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    // --- commandes de test -------------------------------------------------------------------------------------------

    /** Prochain saut force ; renvoie la raison qui l'empecherait aujourd'hui, ou null. */
    @Nullable
    public static String force(MinecraftServer server) {
        final ShipwreckData data = ShipwreckData.get(server);
        data.forced = true;
        data.setDirty();
        return idle(server, true);
    }

    public static boolean underWay(MinecraftServer server) {
        return ShipwreckData.get(server).expedition != null;
    }

    public static boolean stop(MinecraftServer server) {
        return end(server);
    }

    public static void chance(MinecraftServer server, double chance) {
        setChance(server, chance);
    }

    public static String status(MinecraftServer server) {
        final ShipwreckData data = ShipwreckData.get(server);
        final String idle = idle(server, data.forced);
        final StringBuilder text = new StringBuilder(String.format(java.util.Locale.ROOT, "Shipwreck chance %.1f %%%s, %s",
                chance(server) * 100, data.forced ? ", next jump forced" : "", idle == null ? "active" : "inactive: " + idle));
        if (data.expedition != null) {
            final ShipwreckData.Expedition e = data.expedition;
            text.append("\nExpedition of ship ").append(e.ship).append(", ").append(e.members.size()).append(" member(s)")
                    .append(e.crewless ? " (no crew, until /rift wreck end)" : "").append(", rescue ").append(e.rescueOpen ? "open" : "closed");
            for (UUID id : new UUID[]{e.targetAnchor, e.departureAnchor}) {
                final AnchorRecord anchor = AnchorRegistry.get(server).get(id);
                text.append(id == null ? ", no departure anchor" : anchor == null ? ", anchor gone" : ", anchor " + anchor.code);
            }
        }
        data.wrecks.forEach((id, box) -> text.append(String.format(java.util.Locale.ROOT, "%nWreck %s: %.1f %.1f %.1f to %.1f %.1f %.1f%s", id,
                box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, data.landings.containsKey(id) ? " (not landed yet)" : "")));
        return text.toString();
    }
}
