package team.useless.therift.navigation.wreck;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.api.DistressBeaconEvent;
import team.useless.therift.dimension.api.RiftEntryEvent;
import team.useless.therift.dimension.network.PassagePayload;
import team.useless.therift.dimension.rift.NaturalRiftEntity;
import team.useless.therift.dimension.rift.NaturalRifts;
import team.useless.therift.dimension.rift.RiftTravel;
import team.useless.therift.dimension.rift.SafeSpots;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.content.RiftSounds;
import team.useless.therift.navigation.jump.Passage;
import team.useless.therift.navigation.jump.RiftHud;
import team.useless.therift.navigation.rift.RiftCrossing;
import team.useless.therift.navigation.rift.RiftEntity;
import team.useless.therift.navigation.rift.RiftPassengers;
import team.useless.therift.navigation.warp.JumpInertia;
import team.useless.therift.navigation.warp.ShipGroup;
import team.useless.therift.navigation.warp.ShipStabilizer;
import team.useless.therift.navigation.warp.ShipWarpService;
import team.useless.therift.navigation.warp.WarpResult;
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
 * Shipwreck (step 6b): a jump can be diverted and end on the crash island of The Rift. The draw is secret, made when
 * the rift opens; the ship goes through normally, waits in a rift above the landing area during the vortex, comes down
 * and stays nailed to the ground ({@link WreckNail}). An expedition then begins: no more shipwrecks as long as it
 * lasts.
 */
public final class Shipwreck {
    /** Height of the rift above the final position, if the world allows it. */
    private static final int DROP = 45;
    private static final int MAX_Y = 250;
    /** The vortex of a shipwreck must leave time to turn red; a long trip does not lengthen it too much (ms). */
    private static final int MIN_VORTEX_MS = 8_000;
    private static final int MAX_VORTEX_MS = 15_000;
    /** Moment when the vortex turns red (see client/RiftPassage). */
    private static final int RED_TICKS = 50;
    /** Descent (blocks/s): picks up speed less strongly than The Rift's gravity, so as not to lift standing passengers off. */
    private static final double MAX_SPEED = 14, ACCELERATION = 7, BRAKING = 6, TOUCH_SPEED = 0.8;
    private static final int MAX_DESCENT_TICKS = 600;
    /** Maximum horizontal distance between the ship and the departure anchor. */
    private static final double DEPARTURE_RADIUS = 96;
    private static final int RESCUE_TICKS = 30 * 20;
    private static final int RESCUE_WAIT = 5 * 20;
    private static final int WRECK_COLOR = 0xFF3B4E;

    /** Draw made when the rift opens, kept until the jump. */
    private record Draw(boolean wreck, boolean forced) {
    }

    /** Verdict at the moment of the jump. {@code counts}: a successful jump raises the chance. */
    public record Verdict(boolean counts, @Nullable LandingPlan landing, boolean forced) {
    }

    private static final Map<UUID, Draw> DRAWS = new HashMap<>();
    /** Players who have just reconnected: to be examined at this server tick. */
    private static final Map<UUID, Integer> LOGGED_IN = new HashMap<>();
    /** Last rescue rift of each anchor (server tick). */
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

    // --- chance and draw --------------------------------------------------------------------------------------------

    public static double chance(MinecraftServer server) {
        final double chance = ShipwreckData.get(server).chance;
        return chance < 0 ? RiftConfig.SHIPWRECK_BASE.get() : chance;
    }

    static void setChance(MinecraftServer server, double chance) {
        final ShipwreckData data = ShipwreckData.get(server);
        data.chance = chance;
        data.setDirty();
    }

    /** A successful jump, with or without a crew: the chance rises. */
    public static void jumped(MinecraftServer server, Verdict verdict) {
        final double max = RiftConfig.SHIPWRECK_MAX.get();
        final double now = chance(server);
        if (verdict.counts() && now < max) {
            setChance(server, Math.min(max, now + RiftConfig.SHIPWRECK_STEP.get()));
        }
    }

    /** Gauge of the console: 0 calm, 1 unstable, 2 very unstable; also calm when no shipwreck is possible. */
    public static int instability(MinecraftServer server) {
        if (idle(server) != null) {
            return 0;
        }
        final double chance = chance(server);
        return chance < 0.12 ? 0 : chance < 0.30 ? 1 : 2;
    }

    /** Reason why no ship can be wrecked (nor the chance rise), or null. */
    @Nullable
    static String idle(MinecraftServer server) {
        return idle(server, false);
    }

    /** {@code forced}: a shipwreck forced by command does not wait for the dragon's death. */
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

    /** The departure rift opens: secret draw, and chunks of the landing area loaded in advance if it is bad. */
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
     * Verdict at the moment of the jump, once the standing passengers are killed and the dockings released. A ship
     * without a living crew is never wrecked (the team's decision), except a shipwreck forced by command.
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

    /** Living players aboard (seated, or spared by the rift). */
    private static List<ServerPlayer> crew(ServerLevel level, ServerSubLevel ship) {
        final Set<ServerPlayer> crew = new HashSet<>();
        final List<ServerSubLevel> group = ShipGroup.of(ship);
        for (ServerSubLevel member : group) {
            crew.addAll(level.getEntitiesOfClass(ServerPlayer.class, member.boundingBox().toMojang().inflate(1.0),
                    p -> p.isAlive() && !p.isSpectator() && RiftPassengers.isAboard(p, group)));
        }
        return new ArrayList<>(crew);
    }

    // --- diverted jump
    // --------------------------------------------------------------------------------------------------

    /**
     * Sends the ship to The Rift. On failure, nothing has changed (rescue snapshot included) and the caller gives the
     * cells back.
     * @param distance distance of the planned jump, for the duration of the vortex
     * @param target   target anchor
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
                // once the ship is laid down
                team.useless.therift.dimension.progress.Milestones.award(player, "navigation/wreck", holdTicks + 160);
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
            // Rift lying flat: the ship falls out of it.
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

    /** Ground under the player: their entry point. Above the void, their position. */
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

    /** Wrecked ship: coming down or nailed. */
    public static boolean wrecked(ServerSubLevel ship) {
        return WreckNail.isNailed(ship)
                || ShipwreckData.get(ship.getLevel().getServer()).landings.containsKey(ship.getUniqueId());
    }

    /** Wait in the rift, then level descent until contact. */
    /** Ship in the middle of a shipwreck descent, driven by {@link Descent}. */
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

        /** Speed at the next tick (blocks/s), at this height above the final pose. */
        static double faster(double speed, double left) {
            return Math.min(Math.min(speed + ACCELERATION / 20, MAX_SPEED), Math.sqrt(2 * BRAKING * Math.max(0, left)) + TOUCH_SPEED);
        }

        /** Height expected at each tick of the fall, for the camera. */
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

        /** True when it is over. */
        boolean tick(ServerLevel rift) {
            final ServerSubLevel main = WreckNail.find(rift, ship);
            if (main == null) {
                // Not arrived yet, or unloaded: the pose is saved, settle() will finish the work.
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

    /** Contact: each sub-level is placed exactly and nailed; impact, dust, arrival message. */
    private static void land(ServerLevel rift, LandingPlan plan) {
        final MinecraftServer server = rift.getServer();
        final List<ServerSubLevel> ships = new ArrayList<>();
        plan.goals().keySet().forEach(id -> Optional.ofNullable(WreckNail.find(rift, id)).ifPresent(ships::add));
        final var aboard = JumpInertia.collect(rift, ships);
        settle(rift, plan.goals());
        // The sudden stop must not fling a passenger who stands up.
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

    /** Nails the sub-levels present; the missing ones remain to be placed when they are loaded. */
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

    // --- release --------------------------------------------------------------------------------------------------

    /** Releases a wreck and what is docked to it (step 6g). True if something was nailed. */
    public static boolean release(ServerSubLevel ship) {
        boolean released = false;
        for (ServerSubLevel member : ShipGroup.of(ship)) {
            released |= WreckNail.release(member);
            forget(member.getLevel().getServer(), member.getUniqueId());
        }
        return released;
    }

    /** The wreck no longer exists, or is no longer nailed: its place is free. */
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

    /** A player enters The Rift on foot during the expedition: they join it. */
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
                // Dead in The Rift: they are still in it until they respawn.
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
                // Server stopped, or ship unloaded during the descent: placed directly.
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

    // --- player disconnected on board
    // ------------------------------------------------------------------------------------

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

    /**
     * The ship this player had disconnected on was wrecked: they arrive next to the wreck, if the expedition is still
     * going.
     */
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

    /** Does a ship occupy this place? */
    private static boolean occupied(ServerLevel level, Vec3 at) {
        final AABB body = new AABB(at.x - 1, at.y - 0.5, at.z - 1, at.x + 1, at.y + 2.5, at.z + 1);
        if (RiftWorld.isRift(level) && ShipwreckData.get(level.getServer()).wrecks.values().stream().anyMatch(body::intersects)) {
            return true;
        }
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        return container != null && container.getAllSubLevels().stream()
                .anyMatch(s -> !s.isRemoved() && s.boundingBox().toMojang().intersects(body));
    }

    // --- rescue -----------------------------------------------------------------------------------------------------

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

    /** Is this anchor opening rescue rifts right now? */
    public static boolean rescueOpen(MinecraftServer server, AnchorRecord anchor) {
        final ShipwreckData.Expedition expedition = ShipwreckData.get(server).expedition;
        return expedition != null && expedition.rescueOpen
                && (anchor.id.equals(expedition.targetAnchor) || anchor.id.equals(expedition.departureAnchor));
    }

    /** Button of the anchor: rift on foot near the player, without attraction, to the crash island. */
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
        // The player is looking at the anchor: the rift opens to the side, where nothing separates them from it. On the
        // deck of a ship, there is no ground of the world: it opens at their height.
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
        team.useless.therift.dimension.progress.Milestones.award(player, "navigation/rescue");
        player.displayClientMessage(Component.translatable("message.therift.rescue.rift").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    // --- test commands -------------------------------------------------------------------------------------------

    /** Next jump forced; returns the reason that would prevent it today, or null. */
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
