package team.useless.therift.navigation.jump;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorScan;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.rift.RiftCrossing;
import team.useless.therift.navigation.rift.RiftEntity;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.core.Direction;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.anchor.AnchorRules;
import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.content.RiftEmitterBlockEntity;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import team.useless.therift.navigation.protection.ZoneProtection;
import team.useless.therift.navigation.warp.ShipWarpService;
import team.useless.therift.navigation.warp.WarpResult;
import team.useless.therift.navigation.wreck.Shipwreck;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Checks and execution of a jump to an anchor. A jump is prepared in two steps:
 * <ol>
 * <li>the charge: the generator draws rotation (energy {@link JumpCost#energy});</li>
 * <li>the jump: the energy cells are emptied (cost {@link JumpCost#cost}) and the ship goes through.</li>
 * </ol> Everything is checked on the server when the charge starts, every second while charging and at the moment of
 * the jump; the client only sends the intent "charge towards this anchor". The command {@code /rift jump} jumps without
 * charging.
 */
public final class JumpService {

    /** Maximum volume checked for the free space on arrival. */
    private static final long MAX_CHECKED_VOLUME = 2_000_000L;

    private JumpService() {
    }

    /**
     * State of a ship: its jump blocks and its number of blocks.
     * @param console   the navigation console (the first found), or null
     * @param generator the rift generator (the first found), or null
     * @param emitter   the emitter (the first found), or null
     */
    public record ShipState(@Nullable ServerSubLevel ship, int emitters, int generators, int consoles, int blocks,
                            @Nullable RiftConsoleBlockEntity console, @Nullable RiftGeneratorBlockEntity generator,
                            @Nullable RiftEmitterBlockEntity emitter) {
        static final ShipState NONE = new ShipState(null, 0, 0, 0, 0, null, null, null);

        /** Tier of the ship's best emitter, 0 without an emitter. */
        public int emitterTier() {
            return emitter == null ? 0 : emitter.tier();
        }

        /**
         * Emitter problem for this anchor (translation key) or null: changing dimension requires at least a tier 2
         * emitter.
         */
        @Nullable
        public String emitterProblem(ServerLevel from, AnchorRecord anchor) {
            if (anchor.dimension != from.dimension() && emitterTier() < 2) {
                return "status.therift.emitter_tier2";
            }
            return null;
        }

        /** Translation key of the problem that prevents any jump, or null. */
        @Nullable
        public String problem() {
            if (ship == null) {
                return "status.therift.not_on_ship";
            }
            if (Shipwreck.wrecked(ship)) {
                return "status.therift.wrecked";
            }
            if (consoles == 0) {
                return "status.therift.no_console";
            }
            if (consoles > 1) {
                return "status.therift.several_consoles";
            }
            if (generators == 0) {
                return "status.therift.no_generator";
            }
            if (generators > 1) {
                return "status.therift.several_generators";
            }
            if (emitters == 0) {
                return "status.therift.no_emitter";
            }
            return null;
        }
    }

    /** Inspects the ship that carries this block (console or generator). */
    public static ShipState inspect(BlockEntity onShip) {
        if (onShip.getLevel() == null || onShip.getLevel().isClientSide
                || !(Sable.HELPER.getContaining(onShip) instanceof ServerSubLevel ship) || ship.isRemoved()) {
            return ShipState.NONE;
        }
        return inspect(ship);
    }

    public static ShipState inspect(ServerSubLevel ship) {
        int emitters = 0;
        int generators = 0;
        int consoles = 0;
        RiftConsoleBlockEntity console = null;
        RiftGeneratorBlockEntity generator = null;
        RiftEmitterBlockEntity emitter = null;
        final int[] blocks = {0};
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            final LevelChunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (be instanceof RiftEmitterBlockEntity e) {
                    emitters++;
                    // The ship's best emitter opens the rift.
                    if (emitter == null || e.tier() > emitter.tier()) {
                        emitter = e;
                    }
                } else if (be instanceof RiftGeneratorBlockEntity g) {
                    generators++;
                    if (generator == null) {
                        generator = g;
                    }
                } else if (be instanceof RiftConsoleBlockEntity c) {
                    consoles++;
                    if (console == null) {
                        console = c;
                    }
                }
            }
        }
        // Blocks carried: the ship and those that leave with it (ships docked to its connector anchors).
        for (ServerSubLevel member : team.useless.therift.navigation.warp.ShipGroup.carried(ship)) {
            blocks[0] += countBlocks(member);
        }
        return new ShipState(ship, emitters, generators, consoles, blocks[0], console, generator, emitter);
    }

    /** Number of blocks of a sub-level, counted by palette (fast even for a big ship). */
    public static int countBlocks(ServerSubLevel subLevel) {
        final int[] blocks = {0};
        for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
            final LevelChunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }
            for (LevelChunkSection section : chunk.getSections()) {
                if (!section.hasOnlyAir()) {
                    section.getStates().count((state, count) -> {
                        if (!state.isAir()) {
                            blocks[0] += count;
                        }
                    });
                }
            }
        }
        return blocks[0];
    }

    /** Sable ship of this world, by identifier, or null. */
    @Nullable
    public static ServerSubLevel findShip(ServerLevel level, UUID id) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return null;
        }
        return container.getSubLevel(id) instanceof ServerSubLevel ship && !ship.isRemoved() ? ship : null;
    }

    /** Firing direction of the emitter in the world (turned with the ship); north without an emitter. */
    public static Vec3 emitterDirection(ShipState state) {
        if (state.emitter() == null || state.ship() == null) {
            return new Vec3(0, 0, -1);
        }
        final Direction facing = state.emitter().facing();
        final Vector3d dir = new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        state.ship().logicalPose().orientation().transform(dir);
        return new Vec3(dir.x, dir.y, dir.z).normalize();
    }

    /** Cost in CU of a jump to an anchor. */
    public static int cost(ServerLevel from, AnchorRecord anchor, int distance, int shipBlocks) {
        return JumpCost.cost(distance, shipBlocks, anchor.dimension != from.dimension(), anchor.isConnector());
    }

    /**
     * Charge problem: translation key, or null if the cells are enough. Beyond the maximum capacity of the generator
     * (12 reinforced cells), the anchor is out of range.
     */
    @Nullable
    public static String chargeProblem(RiftGeneratorBlockEntity generator, int cost) {
        if (cost > RiftGeneratorBlockEntity.CELL_SLOTS * RiftCellItem.REINFORCED_CAPACITY) {
            return "status.therift.beyond_capacity";
        }
        if (generator.totalCharge() < cost) {
            return "status.therift.not_enough_charge";
        }
        return null;
    }

    /** Position of a block of the ship in the world (outside the Sable plot). */
    public static Vec3 worldPosition(BlockEntity onShip) {
        return Sable.HELPER.projectOutOfSubLevel(onShip.getLevel(), Vec3.atCenterOf(onShip.getBlockPos()));
    }

    /** Seconds of cooldown left, 0 if ready. */
    public static int cooldownSeconds(MinecraftServer server, RiftConsoleBlockEntity console) {
        final long remaining = console.lastJumpTick() + AnchorRules.cooldownTicks() - server.overworld().getGameTime();
        return remaining <= 0 ? 0 : (int) ((remaining + 19) / 20);
    }

    /** Horizontal distance in Overworld equivalent (a Nether distance counts x8). */
    public static int distance(MinecraftServer server, ServerLevel from, Vec3 fromPos, AnchorRecord anchor) {
        final ServerLevel to = server.getLevel(anchor.dimension);
        final double fromScale = from.dimensionType().coordinateScale();
        final double toScale = to != null ? to.dimensionType().coordinateScale() : 1.0;
        final double dx = fromPos.x * fromScale - (anchor.pos.getX() + 0.5) * toScale;
        final double dz = fromPos.z * fromScale - (anchor.pos.getZ() + 0.5) * toScale;
        return (int) Math.round(Math.sqrt(dx * dx + dz * dz));
    }

    /** Does the anchor appear for a ship of this dimension? (tier 1: same dimension only) */
    public static boolean visible(ServerLevel from, AnchorRecord anchor) {
        return anchor.tier >= 2 || anchor.dimension == from.dimension();
    }

    /**
     * Problem specific to the anchor that prevents the jump, as a translation key, or null. Does not check the free
     * space on arrival (costly: only at the moment of the jump).
     */
    @Nullable
    public static String anchorProblem(MinecraftServer server, RiftConsoleBlockEntity console, ServerLevel from,
                                       @Nullable AnchorRecord anchor, int distance) {
        if (anchor == null) {
            return "status.therift.anchor_missing";
        }
        if (!visible(from, anchor)) {
            return "status.therift.other_dimension";
        }
        if (!AnchorRules.dimensionAllowed(from.dimension()) || !AnchorRules.dimensionAllowed(anchor.dimension)
                || server.getLevel(anchor.dimension) == null) {
            return "status.therift.dimension_forbidden";
        }
        if (!anchor.allows(console.shipId(), console.owner())) {
            return "status.therift.access_denied";
        }
        if (AnchorRules.mothershipMissing(server, anchor)) {
            return "status.therift.mothership_missing";
        }
        if (anchor.mothership != null && console.getLevel() != null
                && Sable.HELPER.getContaining(console) instanceof ServerSubLevel own
                && anchor.mothership.equals(own.getUniqueId())) {
            return "status.therift.own_mothership";
        }
        if (anchor.isConnector()) {
            final String docking = ConnectorDocking.quickProblem(server, anchor,
                    Sable.HELPER.getContaining(console) instanceof ServerSubLevel ship ? ship : null);
            if (docking != null) {
                return docking;
            }
        } else if (AnchorRules.effectiveHeight(server, anchor) < 0) {
            return "status.therift.too_high";
        }
        if (distance > AnchorRules.maxRange()) {
            return "status.therift.too_far";
        }
        if (guardedByDragon(server, anchor)) {
            return "status.therift.dragon_alive";
        }
        return null;
    }

    /**
     * In the End, an anchor close to the centre (radius {@code jumps.endDragonRadius}) stays inactive as long as the
     * dragon has never been killed, or as long as a (resurrected) dragon is alive.
     */
    public static boolean guardedByDragon(MinecraftServer server, AnchorRecord anchor) {
        final int radius = RiftConfig.END_DRAGON_RADIUS.get();
        if (radius <= 0 || anchor.dimension != net.minecraft.world.level.Level.END) {
            return false;
        }
        final double x = anchor.pos.getX() + 0.5;
        final double z = anchor.pos.getZ() + 0.5;
        if (x * x + z * z >= (double) radius * radius) {
            return false;
        }
        final ServerLevel end = server.getLevel(net.minecraft.world.level.Level.END);
        final net.minecraft.world.level.dimension.end.EndDragonFight fight = end == null ? null : end.getDragonFight();
        if (fight == null) {
            return false;
        }
        return !fight.hasPreviouslyKilledDragon() || !end.getDragons().isEmpty();
    }

    /** Opening point of the arrival rift above the anchor, or null if it cannot open. */
    @Nullable
    public static Vec3 arrivalPoint(MinecraftServer server, AnchorRecord anchor) {
        if (anchor.isConnector()) {
            return ConnectorDocking.approach(server, anchor);
        }
        final int height = AnchorRules.effectiveHeight(server, anchor);
        if (height < 0) {
            return null;
        }
        return new Vec3(anchor.pos.getX() + 0.5, anchor.baseY() + height, anchor.pos.getZ() + 0.5);
    }

    /**
     * Keeps the arrival chunks loaded while charging and while the rift is open (portal ticket, which expires by itself
     * 15 s after the last call). To be called every second.
     */
    public static void keepArrivalLoaded(MinecraftServer server, @Nullable UUID anchorId, @Nullable BoundingBox3dc shipBox) {
        final AnchorRecord anchor = anchorId == null ? null : AnchorRegistry.get(server).get(anchorId);
        final ServerLevel target = anchor == null ? null : server.getLevel(anchor.dimension);
        final Vec3 arrival = anchor == null ? null : arrivalPoint(server, anchor);
        if (target == null || arrival == null) {
            return;
        }
        final double size = shipBox == null ? 16 : longestSide(shipBox);
        keepLoaded(target, arrival, Math.min(4, 1 + (int) Math.ceil(size / 32.0)));
    }

    /**
     * Keeps the chunks around the departing ship active, on the same principle: without a player nearby (daughter ship
     * recalled from afar), the departure rift stayed frozen and the ship was not pulled in. The radius reaches the
     * rift, which opens in front of the ship: its entities are active only two chunks from the edge of the ticket.
     */
    public static void keepDepartureLoaded(@Nullable ServerSubLevel ship) {
        if (ship != null && !ship.isRemoved()) {
            final BoundingBox3dc box = ship.boundingBox();
            keepLoaded(ship.getLevel(), new Vec3((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2,
                    (box.minZ() + box.maxZ()) / 2), 2 + (int) Math.ceil((longestSide(box) / 2 + 8) / 16));
        }
    }

    private static double longestSide(BoundingBox3dc box) {
        return Math.max(box.maxX() - box.minX(), Math.max(box.maxY() - box.minY(), box.maxZ() - box.minZ()));
    }

    private static void keepLoaded(ServerLevel target, Vec3 center, int radius) {
        final BlockPos pos = BlockPos.containing(center);
        target.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL,
                new net.minecraft.world.level.ChunkPos(pos), radius, pos);
    }

    /**
     * Result of a jump attempt, with the message for the player. {@code silent}: successful, but the crew must not yet
     * know what awaits them (diverted jump).
     */
    public record Outcome(boolean success, Component message, boolean silent) {
        public Outcome(boolean success, Component message) {
            this(success, message, false);
        }
    }

    /** The navigation console of a ship, or null if it has none. */
    @Nullable
    public static RiftConsoleBlockEntity findConsole(ServerSubLevel ship) {
        return inspect(ship).console();
    }

    /** Jump checked and ready to go. */
    private record Plan(ServerLevel from, ServerLevel target, ServerSubLevel ship, RiftGeneratorBlockEntity generator,
                        AnchorRecord anchor, int blocks,
                        int distance, int cost, Vec3 shipPos, Vec3 arrival, Vector3d destination,
                        @Nullable ConnectorDocking.Placement docking) {
    }

    /** Result of a check: a plan, or the failure to announce. */
    private record Check(@Nullable Plan plan, @Nullable Outcome failure) {
        static Check fail(Outcome outcome) {
            return new Check(null, outcome);
        }
    }

    /**
     * Checks everything that prevents a jump.
     * @param checkSpace also check the free space on arrival (more costly)
     */
    private static Check validate(MinecraftServer server, RiftConsoleBlockEntity console, @Nullable UUID anchorId,
                                  boolean checkSpace) {
        if (!(console.getLevel() instanceof ServerLevel from)) {
            return Check.fail(fail("status.therift.not_on_ship"));
        }
        final ShipState state = inspect(console);
        if (state.problem() != null) {
            return Check.fail(fail(state.problem()));
        }
        final RiftGeneratorBlockEntity generator = state.generator();
        final int cooldown = cooldownSeconds(server, console);
        if (cooldown > 0) {
            return Check.fail(fail(Component.translatable("status.therift.cooldown", cooldown)));
        }
        if (anchorId == null || !console.knownAnchors().contains(anchorId)) {
            return Check.fail(fail("status.therift.anchor_unknown"));
        }
        final AnchorRecord anchor = AnchorRegistry.get(server).get(anchorId);
        final Vec3 shipPos = worldPosition(console);
        final int distance = anchor == null ? 0 : distance(server, from, shipPos, anchor);
        final String problem = anchorProblem(server, console, from, anchor, distance);
        if (problem != null) {
            return Check.fail(fail(problem));
        }
        final String emitterProblem = state.emitterProblem(from, anchor);
        if (emitterProblem != null) {
            return Check.fail(fail(emitterProblem));
        }
        final ServerLevel target = server.getLevel(anchor.dimension);
        final ServerSubLevel ship = state.ship();
        final int cost = cost(from, anchor, distance, state.blocks());
        if (chargeProblem(generator, cost) != null) {
            return Check.fail(fail(Component.translatable("status.therift.charge_detail", cost,
                    generator.totalCharge())));
        }

        // The centre of the ship's bounding box arrives at the opening point, above the anchor.
        final Vec3 arrival = arrivalPoint(server, anchor);
        if (arrival == null) {
            return Check.fail(fail("status.therift.too_high"));
        }
        if (team.useless.therift.dimension.rift.BiomeGaze.refusesJump(target, arrival, console.owner())) {
            return Check.fail(fail("status.therift.biome_closed"));
        }
        final BoundingBox3dc box = ship.boundingBox();
        final Vec3 boxCenter = new Vec3((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2, (box.minZ() + box.maxZ()) / 2);
        final Vector3d logical = new Vector3d(ship.logicalPose().position());
        final Vector3d destination = new Vector3d(
                arrival.x + logical.x - boxCenter.x,
                arrival.y + logical.y - boxCenter.y,
                arrival.z + logical.z - boxCenter.z);

        // Connector anchor: docked arrival, computed if the anchor is loaded (otherwise the jump is refused).
        if (anchor.isConnector()) {
            ConnectorDocking.Placement docking = null;
            if (checkSpace && ConnectorDocking.anchorBlock(server, anchor) != null) {
                final ConnectorDocking.Result result = ConnectorDocking.plan(server, anchor, ship);
                if (result.problem() != null) {
                    return Check.fail(fail(result.problem()));
                }
                docking = result.placement();
                final BlockPos obstacle = ConnectorDocking.obstacle(docking);
                if (obstacle != null) {
                    return Check.fail(fail(Component.translatable("status.therift.blocked",
                            obstacle.getX(), obstacle.getY(), obstacle.getZ())));
                }
            }
            if (checkSpace && zoneProtected(server, target, docking != null ? docking.boxCenter() : arrival, box,
                    console.owner(), console.ownerName())) {
                return Check.fail(fail("status.therift.zone_protected"));
            }
            return new Check(new Plan(from, target, ship, generator, anchor, state.blocks(), distance, cost, shipPos,
                    docking != null ? docking.boxCenter() : arrival,
                    docking != null ? docking.position() : destination, docking), null);
        }

        if (checkSpace) {
            final BlockPos obstacle = findObstacle(target, arrival,
                    box.maxX() - box.minX(), box.maxY() - box.minY(), box.maxZ() - box.minZ());
            if (obstacle != null) {
                return Check.fail(fail(Component.translatable("status.therift.blocked",
                        obstacle.getX(), obstacle.getY(), obstacle.getZ())));
            }
            if (otherShipAt(target, arrival, ship) != null) {
                return Check.fail(fail("status.therift.blocked_ship"));
            }
            if (zoneProtected(server, target, arrival, box, console.owner(), console.ownerName())) {
                return Check.fail(fail("status.therift.zone_protected"));
            }
        }
        return new Check(new Plan(from, target, ship, generator, anchor, state.blocks(), distance, cost, shipPos, arrival,
                destination, null), null);
    }

    /**
     * Preview of a jump without starting anything (CC: Tweaked computers): the same checks as the charge, arrival space
     * included.
     * @param failure  the refusal (full message, as for the player), or null if the jump can go
     * @param distance distance in Overworld equivalent, -1 if unknown (missing anchor, no ship)
     * @param cost     CU the jump would withdraw from the cells in place (whole ones), -1 if unknown
     */
    public record Preview(@Nullable Component failure, int distance, int cost) {
    }

    public static Preview preview(MinecraftServer server, RiftConsoleBlockEntity console, @Nullable UUID anchorId) {
        final ShipState state = inspect(console);
        final AnchorRecord anchor = anchorId == null ? null : AnchorRegistry.get(server).get(anchorId);
        int distance = -1;
        int cost = -1;
        if (anchor != null && console.getLevel() instanceof ServerLevel from && state.ship() != null) {
            distance = distance(server, from, worldPosition(console), anchor);
            cost = billed(state, cost(from, anchor, distance, state.blocks()));
        }
        if ((state.generator() != null && state.generator().isCharging())
                || (state.ship() != null && RiftEntity.departureOf(state.ship().getUniqueId()) != null)) {
            return new Preview(fail("status.therift.already_charging").message(), distance, cost);
        }
        final Check check = validate(server, console, anchorId, true);
        if (check.plan() == null) {
            return new Preview(check.failure().message(), distance, cost);
        }
        return new Preview(null, check.plan().distance(), check.plan().generator().billed(check.plan().cost()));
    }

    /** CU this price would really withdraw from the ship's cells ({@link RiftGeneratorBlockEntity#billed}). */
    public static int billed(ShipState state, int cost) {
        return state.generator() == null ? cost : state.generator().billed(cost);
    }

    // --- Charging by rotation ---

    /** From the console screen: checks the jump then starts charging by rotation. */
    public static void startCharge(ServerPlayer player, RiftConsoleBlockEntity console, UUID anchorId) {
        startCharge(player.server, console, anchorId, player.getUUID(), player::sendSystemMessage);
    }

    /**
     * Checks the jump then starts the charge on the ship's generator.
     * @param player   player told of the end of the charge, or null
     * @param feedback receives the immediate message (charge started or refusal)
     * @return true if the charge has begun (or if the jump left directly, without energy to draw)
     */
    public static boolean startCharge(MinecraftServer server, RiftConsoleBlockEntity console, UUID anchorId,
                                      @Nullable UUID player, java.util.function.Consumer<Component> feedback) {
        final ShipState currentState = inspect(console);
        final RiftGeneratorBlockEntity current = currentState.generator();
        if ((current != null && current.isCharging())
                || (currentState.ship() != null && RiftEntity.departureOf(currentState.ship().getUniqueId()) != null)) {
            feedback.accept(fail("status.therift.already_charging").message());
            return false;
        }
        final Check check = validate(server, console, anchorId, true);
        if (check.plan() == null) {
            feedback.accept(check.failure().message());
            return false;
        }
        final Plan plan = check.plan();
        // The player starting the jump must also have the right to build at the arrival (the owner is already checked
        // by validate).
        if (player != null && !player.equals(console.owner())) {
            if (team.useless.therift.dimension.rift.BiomeGaze.refusesJump(plan.target(), plan.arrival(), player)) {
                feedback.accept(fail("status.therift.biome_closed").message());
                return false;
            }
            final ServerPlayer launcher = server.getPlayerList().getPlayer(player);
            if (zoneProtected(server, plan.target(), plan.arrival(), plan.ship().boundingBox(), player,
                    launcher != null ? launcher.getGameProfile().getName() : null)) {
                feedback.accept(fail("status.therift.zone_protected").message());
                return false;
            }
        }
        final double energy = JumpCost.energy(plan.distance(), plan.blocks());
        if (energy <= 0) {
            final Outcome outcome = jump(server, console, anchorId);
            feedback.accept(outcome.message());
            return outcome.success();
        }
        plan.generator().startCharge(anchorId, energy, player);
        keepArrivalLoaded(server, anchorId, plan.ship().boundingBox());
        keepDepartureLoaded(plan.ship());
        // Countdown and alerts start a second later (checkCharge), once the flywheels have joined the network.
        plan.from().playSound(null, BlockPos.containing(plan.shipPos()), team.useless.therift.navigation.content.RiftSounds.GENERATOR_CHARGE_START.get(),
                SoundSource.BLOCKS, 1.5f, 1.0f);
        TheRift.LOGGER.info("Charge du vaisseau {} vers l'ancre {} : {} kSU.s", console.shipCode(),
                plan.anchor().code, kilo(energy));
        feedback.accept(Component.translatable("message.therift.charge.started", plan.anchor().name, kilo(energy))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** Cancelled by the player, from the console or the generator. */
    public static void cancelCharge(ServerPlayer player, @Nullable RiftGeneratorBlockEntity generator) {
        if (generator != null && generator.isCharging()) {
            generator.stopCharge();
            player.sendSystemMessage(Component.translatable("message.therift.charge.cancelled")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Periodic check while charging: the charge stops if the jump is no longer possible. */
    public static void checkCharge(RiftGeneratorBlockEntity generator) {
        final MinecraftServer server = generator.getLevel() == null ? null : generator.getLevel().getServer();
        if (server == null) {
            return;
        }
        final ShipState state = inspect(generator);
        if (state.console() == null || state.generator() != generator) {
            abortCharge(generator, fail(state.problem() != null ? state.problem() : "status.therift.several_generators"));
            return;
        }
        final Check check = validate(server, state.console(), generator.chargeTarget(), false);
        if (check.plan() == null) {
            abortCharge(generator, check.failure());
            return;
        }
        ArrivalAlert.pulse(server, generator, state.ship(), state.console().shipName());
        keepArrivalLoaded(server, generator.chargeTarget(), state.ship() == null ? null : state.ship().boundingBox());
        keepDepartureLoaded(state.ship());
        chargeEffects(server, state, generator, generator.isFirstSecond());
    }

    /** While charging: flash of the emitter and countdown for the crew. */
    private static void chargeEffects(MinecraftServer server, ShipState state, RiftGeneratorBlockEntity generator,
                                      boolean first) {
        final AnchorRecord anchor = generator.chargeTarget() == null ? null
                : AnchorRegistry.get(server).get(generator.chargeTarget());
        final int color = anchor == null ? RiftConfig.riftColor(net.minecraft.world.level.Level.OVERWORLD)
                : RiftConfig.riftColor(anchor.dimension);
        final float progress = generator.chargeRequired() <= 0 ? 1f
                : (float) Math.min(1.0, generator.chargeStored() / generator.chargeRequired());
        if (state.emitter() != null) {
            state.emitter().setBeam(RiftEmitterBlockEntity.BEAM_CHARGING, progress, color);
        }
        if (state.ship() == null || !(generator.getLevel() instanceof ServerLevel level)) {
            return;
        }
        final boolean turning = generator.getSpeed() != 0 && generator.chargeDraw() > 0;
        final int remaining = turning ? (int) Math.ceil(
                (generator.chargeRequired() - generator.chargeStored()) / generator.chargeDraw()) : 0;
        final Component message = turning
                ? Component.translatable("message.therift.rift.countdown", remaining)
                : Component.translatable("message.therift.rift.countdown_paused");
        // Same presentation as the arrival alert: line in the middle of the screen at the start and for the last 5
        // seconds, action bar the rest of the time.
        final boolean banner = first || (turning && remaining >= 1 && remaining <= 5);
        // Standing passengers: they will die going through the rift. Alarm and instruction for the last 10 seconds.
        final boolean alarm = turning && remaining >= 1 && remaining <= 10;
        final java.util.List<ServerSubLevel> group = team.useless.therift.navigation.warp.ShipGroup.carried(state.ship());
        for (ServerPlayer player : Passage.around(level, group)) {
            if (team.useless.therift.navigation.rift.RiftPassengers.atRisk(player, state.emitterTier(), group)) {
                final Component sit = Component.translatable("message.therift.rift.sit_down", Math.max(remaining, 0))
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                if (first || alarm) {
                    RiftHud.banner(player, sit, first ? 3 : 1);
                }
                RiftHud.status(player, sit);
                if (alarm) {
                    player.playNotifySound(team.useless.therift.navigation.content.RiftSounds.JUMP_COUNTDOWN.get(), SoundSource.BLOCKS, 1.0f,
                            remaining % 2 == 0 ? 1.0f : 0.8f);
                }
                continue;
            }
            final Component styled = message.copy().withStyle(ChatFormatting.LIGHT_PURPLE);
            if (banner) {
                RiftHud.banner(player, styled, first ? 3 : 1);
            }
            RiftHud.status(player, styled);
        }
    }

    /** Energy reached: the jump leaves (full check, cells emptied). */
    public static void completeCharge(RiftGeneratorBlockEntity generator) {
        final MinecraftServer server = generator.getLevel() == null ? null : generator.getLevel().getServer();
        final UUID target = generator.chargeTarget();
        final ServerPlayer starter = generator.chargeStarter();
        generator.stopCharge();
        if (server == null || target == null) {
            return;
        }
        final Vec3 at = Sable.HELPER.projectOutOfSubLevel(generator.getLevel(), Vec3.atCenterOf(generator.getBlockPos()));
        generator.getLevel().playSound(null, at.x, at.y, at.z,
                team.useless.therift.navigation.content.RiftSounds.GENERATOR_CHARGE_READY.get(), SoundSource.BLOCKS, 2.0f, 1.0f);
        // Outside the block entity's tick: the jump moves (or sends to another world) the block that is being ticked.
        server.tell(new TickTask(server.getTickCount(), () -> {
            if (generator.isRemoved()) {
                return;
            }
            final RiftConsoleBlockEntity console = inspect(generator).console();
            final Outcome outcome = console != null ? openDeparture(server, console, target)
                    : fail("status.therift.no_console");
            if (!outcome.success()) {
                TheRift.LOGGER.info("Ouverture de faille refusee : {}", outcome.message().getString());
            }
            if (starter != null) {
                starter.sendSystemMessage(outcome.message());
            }
        }));
    }

    private static void abortCharge(RiftGeneratorBlockEntity generator, Outcome failure) {
        TheRift.LOGGER.info("Charge du generateur {} interrompue : {}", generator.getBlockPos(),
                failure.message().getString());
        final ServerPlayer starter = generator.chargeStarter();
        generator.stopCharge();
        if (starter != null) {
            starter.sendSystemMessage(Component.translatable("message.therift.charge.aborted",
                    failure.message()).withStyle(ChatFormatting.RED));
        }
    }

    /** Value in kSU.s, rounded to one decimal. */
    public static String kilo(double suSeconds) {
        return String.format(java.util.Locale.ROOT, "%.1f", suSeconds / 1000.0);
    }

    // --- Jump ---

    /** Checks everything, then makes the console's ship jump to the anchor, without charging by rotation. */
    /**
     * End of the charge: opens the departure rift in front of the emitter. The jump leaves when the ship goes through
     * it ({@link team.useless.therift.navigation.rift.RiftCrossing}).
     */
    public static Outcome openDeparture(MinecraftServer server, RiftConsoleBlockEntity console, UUID anchorId) {
        final Check check = validate(server, console, anchorId, true);
        if (check.plan() == null) {
            return check.failure();
        }
        final Plan plan = check.plan();
        // Docked to a connector anchor: the jump undocks it, otherwise the pull cannot take it away.
        ConnectorDocking.release(plan.ship());
        Shipwreck.onDeparture(server, plan.ship());
        final ShipState state = inspect(plan.ship());
        final Vec3 dir = emitterDirection(state);
        final BoundingBox3dc box = plan.ship().boundingBox();
        final float[] size = RiftCrossing.size(box, dir, AnchorScan.portalWidth(plan.anchor().tier));
        final Vec3 center = new Vec3((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2,
                (box.minZ() + box.maxZ()) / 2).add(dir.scale(size[2] + 4.0));
        final RiftEntity rift = RiftContent.RIFT.get().create(plan.from());
        if (rift == null) {
            return fail("status.therift.warp_failed");
        }
        rift.setup(center, dir, size[0], size[1], RiftConfig.riftColor(plan.anchor().dimension));
        rift.setDeparture(plan.ship().getUniqueId(), anchorId,
                RiftEntity.FORMING_TICKS + RiftConfig.RIFT_OPEN_SECONDS.get() * 20);
        keepDepartureLoaded(plan.ship());
        plan.from().addFreshEntity(rift);
        plan.from().playSound(null, BlockPos.containing(center), team.useless.therift.navigation.content.RiftSounds.RIFT_OPEN.get(), SoundSource.BLOCKS,
                4.0f, 1.0f);
        team.useless.therift.navigation.rift.CrossingScene.play(plan.from(), Passage.aboard(plan.from(), plan.ship()), rift,
                center.subtract(dir.scale(size[2] + 4.0)), size[2]);
        return new Outcome(true, Component.translatable("message.therift.rift.opened", plan.anchor().name,
                RiftConfig.RIFT_OPEN_SECONDS.get()).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Immediate jump (test command), arrival rift oriented according to the emitter. */
    public static Outcome jump(MinecraftServer server, RiftConsoleBlockEntity console, UUID anchorId) {
        return jump(server, console, anchorId, null, null);
    }

    /**
     * Jump: checks everything, empties the cells, moves the ship and opens the arrival rift.
     * @param direction direction of crossing (normal of the departure rift), or null for that of the emitter
     * @param entry     centre of the departure rift (standing passengers are torn apart there), or null for the point
     * where it would have opened
     */
    public static Outcome jump(MinecraftServer server, RiftConsoleBlockEntity console, UUID anchorId,
                               @Nullable Vec3 direction, @Nullable Vec3 entry) {
        final Check check = validate(server, console, anchorId, true);
        if (check.plan() == null) {
            return check.failure();
        }
        final Plan plan = check.plan();
        final Vec3 dir = direction != null ? direction : emitterDirection(inspect(plan.ship()));
        final float[] riftSize = RiftCrossing.size(plan.ship().boundingBox(), dir,
                AnchorScan.portalWidth(plan.anchor().tier));
        final AnchorRecord anchor = plan.anchor();
        final RiftGeneratorBlockEntity generator = plan.generator();
        // Announces everywhere what really leaves the cells, not just the price.
        final int cost = generator.billed(plan.cost());
        final int chargeBefore = generator.totalCharge();

        final long previousJump = console.lastJumpTick();
        // Before the jump: the data of the console and the generator (cooldown, emptied cells) travels with the ship.
        final ItemStack[] cellsBefore = generator.drain(plan.cost());
        if (cellsBefore == null) {
            return fail(Component.translatable("status.therift.charge_detail", cost, generator.totalCharge()));
        }
        console.setLastJumpTick(server.overworld().getGameTime());
        plan.from().playSound(null, BlockPos.containing(plan.shipPos()), team.useless.therift.navigation.content.RiftSounds.JUMP_DEPART.get(),
                SoundSource.BLOCKS, 3.0f, 1.0f);

        // Standing passengers: torn apart at the entry point, in front of the rift (their items fall there, not on the
        // deck).
        final BoundingBox3dc shipBox = plan.ship().boundingBox();
        final Vec3 boxCenter = new Vec3((shipBox.minX() + shipBox.maxX()) / 2, (shipBox.minY() + shipBox.maxY()) / 2,
                (shipBox.minZ() + shipBox.maxZ()) / 2);
        final Vec3 riftCenter = entry != null ? entry : boxCenter.add(dir.scale(riftSize[2] + 4.0));
        final Vec3 killPoint = riftCenter.add(dir.scale(4.0));
        int victims = 0;
        // Tier 3 emitter: the rift also spares standing passengers.
        final int emitterTier = inspect(plan.ship()).emitterTier();
        for (net.minecraft.world.entity.LivingEntity victim : emitterTier >= 3 ? java.util.List.<net.minecraft.world.entity.LivingEntity>of()
                : team.useless.therift.navigation.rift.RiftPassengers.victims(plan.from(),
                        team.useless.therift.navigation.warp.ShipGroup.carried(plan.ship()))) {
            team.useless.therift.navigation.rift.RiftPassengers.kill(plan.from(), victim, killPoint);
            victims++;
        }

        // Before departure: who is aboard, seated or standing, and the fleet carried along.
        final team.useless.therift.navigation.progress.NavigationMilestones.Crew crew = team.useless.therift.navigation.progress.NavigationMilestones.crew(plan.from(), plan.ship());

        // Undocks from a connector anchor (otherwise Dimensional Sable would take the mothership with it).
        ConnectorDocking.release(plan.ship());

        final ConnectorDocking.Placement docking = plan.docking();
        if (anchor.isConnector() && docking == null) {
            console.setLastJumpTick(previousJump);
            generator.restoreCells(cellsBefore);
            return fail("status.therift.connector_unloaded");
        }
        // Shipwreck: same departure, but the ship ends up on the crash island of The Rift.
        final Shipwreck.Verdict verdict = Shipwreck.judge(server, plan.ship());
        if (verdict.landing() != null) {
            generator.drain(generator.totalCharge());
            final WarpResult wreck = Shipwreck.divert(server, plan.ship(), verdict, plan.distance(), anchor);
            if (!wreck.success()) {
                console.setLastJumpTick(previousJump);
                generator.restoreCells(cellsBefore);
                TheRift.LOGGER.warn("Naufrage du vaisseau {} impossible : {}", console.shipCode(), wreck.error());
                return fail(Component.translatable("status.therift.warp_failed", String.valueOf(wreck.error())));
            }
            final ServerLevel riftLevel = server.getLevel(team.useless.therift.dimension.world.RiftWorld.LEVEL);
            final net.minecraft.world.phys.Vec3 landed = verdict.landing().box().getCenter();
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new team.useless.therift.navigation.api.RiftJumpEvent(
                    wreck.shipId(), plan.from(), riftLevel, boxCenter, landed, anchor.id, plan.distance(), chargeBefore));
            return new Outcome(true, Component.translatable("message.therift.wreck.diverted").withStyle(ChatFormatting.RED), true);
        }
        // Players aboard: vortex during the jump, without a loading screen (client/RiftPassage). The ship then waits in
        // the arrival rift until the end of the vortex, then comes out of it (ArrivalHold).
        final int passengers = Passage.announce(plan.from(), plan.ship(), plan.distance(),
                plan.target() != plan.from());
        // + 10 ticks: time for the client to finish drawing the arrival before leaving the vortex.
        final int holdTicks = passengers > 0 ? (Passage.minMillis(plan.distance()) + 49) / 50 + 10 : 0;
        // Exit speed along the normal: the momentum in that direction, 6 blocks/s at least.
        final Vector3d elan = ShipWarpService.get().linearVelocity(plan.ship());
        final double along = elan == null ? 0 : elan.dot(dir.x, dir.y, dir.z);
        final Vector3d exit = new Vector3d(dir.x, dir.y, dir.z).mul(Math.max(6.0, along));
        final WarpResult warp = docking != null
                ? ShipWarpService.get().warp(plan.ship(), plan.target(), docking.arrivalPosition(), new Vector3d(),
                        docking.rotation())
                : holdTicks > 0
                ? ShipWarpService.get().warp(plan.ship(), plan.target(), plan.destination(), new Vector3d())
                : ShipWarpService.get().warp(plan.ship(), plan.target(), plan.destination());
        if (warp.success()) {
            final ServerLevel target = plan.target();
            final UUID shipId = warp.shipId();
            if (holdTicks > 0) {
                ArrivalHold.start(target, shipId, holdTicks, docking != null ? new Vector3d() : exit,
                        docking != null ? () -> ConnectorDocking.arrive(server, target, shipId, docking) : null);
            } else if (docking != null) {
                ConnectorDocking.arrive(server, target, shipId, docking);
            }
        }
        if (!warp.success()) {
            console.setLastJumpTick(previousJump);
            generator.restoreCells(cellsBefore);
            TheRift.LOGGER.warn("Saut vers l'ancre {} echoue : {}", anchor.code, warp.error());
            return fail(Component.translatable("status.therift.warp_failed", String.valueOf(warp.error())));
        }
        Shipwreck.jumped(server, verdict);
        plan.target().playSound(null, BlockPos.containing(plan.arrival()), team.useless.therift.navigation.content.RiftSounds.JUMP_ARRIVE.get(),
                SoundSource.BLOCKS, 4.0f, 1.0f);
        final RiftEntity arrivalRift = RiftContent.RIFT.get().create(plan.target());
        if (arrivalRift != null) {
            if (docking != null) {
                arrivalRift.setup(docking.riftCenter(), docking.riftNormal(), riftSize[0], riftSize[1],
                        RiftConfig.riftColor(anchor.dimension));
            } else {
                arrivalRift.setup(plan.arrival(), dir, riftSize[0], riftSize[1], RiftConfig.riftColor(anchor.dimension));
            }
            if (holdTicks > 0) {
                // Stays open while the ship waits and comes out.
                arrivalRift.setLifetime(holdTicks + 80);
            }
            plan.target().addFreshEntity(arrivalRift);
        }
        TheRift.LOGGER.info("Saut du vaisseau {} ({} blocs) vers l'ancre {} ({}, {} blocs, {} UC, {} victime(s))",
                console.shipCode(), plan.blocks(), anchor.code, anchor.dimension.location(), plan.distance(), cost,
                victims);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new team.useless.therift.navigation.api.RiftJumpEvent(
                warp.shipId(), plan.from(), plan.target(), boxCenter, plan.arrival(), anchor.id, plan.distance(), cost));
        crew.jumped(plan.from(), plan.target(), plan.distance(), emitterTier, holdTicks);
        return new Outcome(true, Component.translatable("message.therift.jump.success",
                anchor.name, anchor.code, plan.distance(), cost).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /**
     * Another ship in the arrival volume (that of {@link #findObstacle} plus 2 blocks of margin), or null. Without this
     * check, two ships sent to the same anchor overlapped and stayed stuck together.
     */
    @Nullable
    public static UUID otherShipAt(ServerLevel level, Vec3 center, ServerSubLevel ship) {
        final BoundingBox3dc box = ship.boundingBox();
        final double margin = 1 + 2;
        final double hx = (box.maxX() - box.minX()) / 2 + margin;
        final double hy = (box.maxY() - box.minY()) / 2 + margin;
        final double hz = (box.maxZ() - box.minZ()) / 2 + margin;
        return ShipWarpService.get().otherShipIn(level,
                new net.minecraft.world.phys.AABB(center.x - hx, center.y - hy, center.z - hz,
                        center.x + hx, center.y + hy, center.z + hz), ship);
    }

    /**
     * First solid block in the arrival volume (the ship's box centred on the opening point, plus one block of margin),
     * or null if the space is free.
     */
    @Nullable
    public static BlockPos findObstacle(ServerLevel level, Vec3 center, double sizeX, double sizeY, double sizeZ) {
        final int minX = (int) Math.floor(center.x - sizeX / 2) - 1;
        final int maxX = (int) Math.floor(center.x + sizeX / 2) + 1;
        final int minY = Math.max(level.getMinBuildHeight(), (int) Math.floor(center.y - sizeY / 2) - 1);
        final int maxY = Math.min(level.getMaxBuildHeight() - 1, (int) Math.floor(center.y + sizeY / 2) + 1);
        final int minZ = (int) Math.floor(center.z - sizeZ / 2) - 1;
        final int maxZ = (int) Math.floor(center.z + sizeZ / 2) + 1;
        final long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (volume > MAX_CHECKED_VOLUME) {
            TheRift.LOGGER.warn("Volume d'arrivee trop grand pour etre controle ({} blocs)", volume);
            return null;
        }
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    pos.set(x, y, z);
                    final BlockState state = level.getBlockState(pos);
                    if (!state.isAir() && !state.getCollisionShape(level, pos).isEmpty()) {
                        return pos.immutable();
                    }
                }
            }
        }
        return null;
    }

    /**
     * Arrival volume (the ship's box centred on {@code center}) in an area where this player does not have the right to
     * build ({@link ZoneProtection}).
     */
    public static boolean zoneProtected(MinecraftServer server, ServerLevel level, Vec3 center, BoundingBox3dc box,
                                        @Nullable UUID player, @Nullable String name) {
        final double hx = (box.maxX() - box.minX()) / 2;
        final double hy = (box.maxY() - box.minY()) / 2;
        final double hz = (box.maxZ() - box.minZ()) / 2;
        return ZoneProtection.isProtected(server, level, new net.minecraft.world.phys.AABB(center.x - hx,
                center.y - hy, center.z - hz, center.x + hx, center.y + hy, center.z + hz), player, name);
    }

    private static Outcome fail(String key) {
        return fail(Component.translatable(key));
    }

    private static Outcome fail(Component reason) {
        return new Outcome(false,
                Component.translatable("message.therift.jump.failed", reason).withStyle(ChatFormatting.RED));
    }
}
