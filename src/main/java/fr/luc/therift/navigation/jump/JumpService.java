package fr.luc.therift.navigation.jump;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.anchor.AnchorScan;
import fr.luc.therift.navigation.content.RiftContent;
import fr.luc.therift.navigation.rift.RiftCrossing;
import fr.luc.therift.navigation.rift.RiftEntity;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.core.Direction;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.anchor.AnchorRules;
import fr.luc.therift.dimension.content.RiftCellItem;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.content.RiftEmitterBlockEntity;
import fr.luc.therift.navigation.content.RiftGeneratorBlockEntity;
import fr.luc.therift.navigation.protection.ZoneProtection;
import fr.luc.therift.navigation.warp.ShipWarpService;
import fr.luc.therift.navigation.warp.WarpResult;
import fr.luc.therift.navigation.wreck.Shipwreck;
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
 * Verifications et execution d'un saut vers une ancre. Un saut se prepare en deux temps :
 * <ol>
 *     <li>la charge : le generateur aspire de la rotation (energie {@link JumpCost#energy}) ;</li>
 *     <li>le saut : les cellules d'energie sont videes (cout {@link JumpCost#cost}) et le vaisseau traverse.</li>
 * </ol>
 * Tout est verifie cote serveur au lancement de la charge, chaque seconde pendant la charge et au moment du saut ;
 * le client n'envoie que l'intention « charger vers telle ancre ». La commande {@code /rift jump} saute sans charge.
 */
public final class JumpService {

    /** Volume maximal controle pour l'espace libre a l'arrivee. */
    private static final long MAX_CHECKED_VOLUME = 2_000_000L;

    private JumpService() {
    }

    /**
     * Etat d'un vaisseau : ses blocs de saut et son nombre de blocs.
     *
     * @param console   la console de navigation (la premiere trouvee), ou null
     * @param generator le generateur de faille (le premier trouve), ou null
     * @param emitter   l'emetteur (le premier trouve), ou null
     */
    public record ShipState(@Nullable ServerSubLevel ship, int emitters, int generators, int consoles, int blocks,
                            @Nullable RiftConsoleBlockEntity console, @Nullable RiftGeneratorBlockEntity generator,
                            @Nullable RiftEmitterBlockEntity emitter) {
        static final ShipState NONE = new ShipState(null, 0, 0, 0, 0, null, null, null);

        /** Tier du meilleur emetteur du vaisseau, 0 sans emetteur. */
        public int emitterTier() {
            return emitter == null ? 0 : emitter.tier();
        }

        /**
         * Probleme d'emetteur pour cette ancre (cle de traduction) ou null : changer de dimension demande un emetteur
         * tier 2 au moins.
         */
        @Nullable
        public String emitterProblem(ServerLevel from, AnchorRecord anchor) {
            if (anchor.dimension != from.dimension() && emitterTier() < 2) {
                return "status.therift.emitter_tier2";
            }
            return null;
        }

        /** Cle de traduction du probleme qui empeche tout saut, ou null. */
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

    /** Inspecte le vaisseau qui porte ce bloc (console ou generateur). */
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
                    // Le meilleur emetteur du vaisseau ouvre la faille.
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
        // Blocs emportes : le vaisseau et ceux qui partent avec lui (vaisseaux amarres a ses ancres connecteur).
        for (ServerSubLevel member : fr.luc.therift.navigation.warp.ShipGroup.carried(ship)) {
            blocks[0] += countBlocks(member);
        }
        return new ShipState(ship, emitters, generators, consoles, blocks[0], console, generator, emitter);
    }

    /** Nombre de blocs d'un sous-niveau, compte par palette (rapide meme pour un gros vaisseau). */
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

    /** Vaisseau Sable de ce monde, par identifiant, ou null. */
    @Nullable
    public static ServerSubLevel findShip(ServerLevel level, UUID id) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return null;
        }
        return container.getSubLevel(id) instanceof ServerSubLevel ship && !ship.isRemoved() ? ship : null;
    }

    /** Direction de tir de l'emetteur dans le monde (tournee avec le vaisseau) ; vers le nord sans emetteur. */
    public static Vec3 emitterDirection(ShipState state) {
        if (state.emitter() == null || state.ship() == null) {
            return new Vec3(0, 0, -1);
        }
        final Direction facing = state.emitter().facing();
        final Vector3d dir = new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        state.ship().logicalPose().orientation().transform(dir);
        return new Vec3(dir.x, dir.y, dir.z).normalize();
    }

    /** Cout en UC d'un saut vers une ancre. */
    public static int cost(ServerLevel from, AnchorRecord anchor, int distance, int shipBlocks) {
        return JumpCost.cost(distance, shipBlocks, anchor.dimension != from.dimension(), anchor.isConnector());
    }

    /**
     * Probleme de charge : cle de traduction, ou null si les cellules suffisent.
     * Au-dela de la capacite maximale du generateur (12 cellules renforcees), l'ancre est hors de portee.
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

    /** Position d'un bloc du vaisseau dans le monde (hors du plot Sable). */
    public static Vec3 worldPosition(BlockEntity onShip) {
        return Sable.HELPER.projectOutOfSubLevel(onShip.getLevel(), Vec3.atCenterOf(onShip.getBlockPos()));
    }

    /** Secondes de recharge restantes, 0 si pret. */
    public static int cooldownSeconds(MinecraftServer server, RiftConsoleBlockEntity console) {
        final long remaining = console.lastJumpTick() + AnchorRules.cooldownTicks() - server.overworld().getGameTime();
        return remaining <= 0 ? 0 : (int) ((remaining + 19) / 20);
    }

    /** Distance horizontale en equivalent Overworld (une distance du Nether compte x8). */
    public static int distance(MinecraftServer server, ServerLevel from, Vec3 fromPos, AnchorRecord anchor) {
        final ServerLevel to = server.getLevel(anchor.dimension);
        final double fromScale = from.dimensionType().coordinateScale();
        final double toScale = to != null ? to.dimensionType().coordinateScale() : 1.0;
        final double dx = fromPos.x * fromScale - (anchor.pos.getX() + 0.5) * toScale;
        final double dz = fromPos.z * fromScale - (anchor.pos.getZ() + 0.5) * toScale;
        return (int) Math.round(Math.sqrt(dx * dx + dz * dz));
    }

    /** L'ancre apparait-elle pour un vaisseau de cette dimension ? (tier 1 : meme dimension seulement) */
    public static boolean visible(ServerLevel from, AnchorRecord anchor) {
        return anchor.tier >= 2 || anchor.dimension == from.dimension();
    }

    /**
     * Probleme propre a l'ancre qui empeche le saut, en cle de traduction, ou null.
     * Ne controle pas l'espace libre a l'arrivee (couteux : seulement au moment du saut).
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
     * Dans l'End, une ancre proche du centre (rayon {@code jumps.endDragonRadius}) reste inactive tant que le dragon
     * n'a jamais ete tue, ou tant qu'un dragon (ressuscite) est vivant.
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

    /** Point d'ouverture de la faille d'arrivee au-dessus de l'ancre, ou null si elle ne peut pas s'ouvrir. */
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
     * Garde charges les chunks d'arrivee pendant la charge et l'ouverture de la faille (ticket de portail, qui expire
     * seul 15 s apres le dernier appel). A appeler chaque seconde.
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
     * Garde actifs les chunks autour du vaisseau qui part, sur le meme principe : sans joueur a cote (vaisseau fille
     * rappele de loin), la faille de depart restait figee et le vaisseau n'etait pas aspire. Le rayon va jusqu'a la
     * faille, qui s'ouvre devant le vaisseau : ses entites ne sont actives qu'a deux chunks du bord du ticket.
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
     * Resultat d'une tentative de saut, avec le message pour le joueur. {@code silent} : reussi, mais l'equipage ne doit
     * pas encore savoir ce qui l'attend (saut devie).
     */
    public record Outcome(boolean success, Component message, boolean silent) {
        public Outcome(boolean success, Component message) {
            this(success, message, false);
        }
    }

    /** La console de navigation d'un vaisseau, ou null s'il n'en a pas. */
    @Nullable
    public static RiftConsoleBlockEntity findConsole(ServerSubLevel ship) {
        return inspect(ship).console();
    }

    /** Saut verifie et pret a partir. */
    private record Plan(ServerLevel from, ServerLevel target, ServerSubLevel ship, RiftGeneratorBlockEntity generator,
                        AnchorRecord anchor, int blocks,
                        int distance, int cost, Vec3 shipPos, Vec3 arrival, Vector3d destination,
                        @Nullable ConnectorDocking.Placement docking) {
    }

    /** Resultat d'une verification : un plan, ou l'echec a annoncer. */
    private record Check(@Nullable Plan plan, @Nullable Outcome failure) {
        static Check fail(Outcome outcome) {
            return new Check(null, outcome);
        }
    }

    /**
     * Verifie tout ce qui empeche un saut.
     *
     * @param checkSpace controler aussi l'espace libre a l'arrivee (plus couteux)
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

        // Le centre de la boite englobante du vaisseau arrive au point d'ouverture, au-dessus de l'ancre.
        final Vec3 arrival = arrivalPoint(server, anchor);
        if (arrival == null) {
            return Check.fail(fail("status.therift.too_high"));
        }
        if (fr.luc.therift.dimension.rift.BiomeGaze.refusesJump(target, arrival, console.owner())) {
            return Check.fail(fail("status.therift.biome_closed"));
        }
        final BoundingBox3dc box = ship.boundingBox();
        final Vec3 boxCenter = new Vec3((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2, (box.minZ() + box.maxZ()) / 2);
        final Vector3d logical = new Vector3d(ship.logicalPose().position());
        final Vector3d destination = new Vector3d(
                arrival.x + logical.x - boxCenter.x,
                arrival.y + logical.y - boxCenter.y,
                arrival.z + logical.z - boxCenter.z);

        // Ancre connecteur : arrivee amarree, calculee si l'ancre est chargee (sinon le saut est refuse).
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
     * Apercu d'un saut sans rien lancer (ordinateurs CC: Tweaked) : les memes controles que la charge, espace
     * d'arrivee compris.
     *
     * @param failure  le refus (message complet, comme pour le joueur), ou null si le saut peut partir
     * @param distance distance en equivalent Overworld, -1 si inconnue (ancre absente, pas de vaisseau)
     * @param cost     UC que le saut retirerait des cellules en place (entieres), -1 si inconnu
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

    /** UC que ce prix retirerait vraiment des cellules du vaisseau ({@link RiftGeneratorBlockEntity#billed}). */
    public static int billed(ShipState state, int cost) {
        return state.generator() == null ? cost : state.generator().billed(cost);
    }

    // --- Charge en rotation ---

    /** Depuis l'ecran de la console : verifie le saut puis lance la charge en rotation. */
    public static void startCharge(ServerPlayer player, RiftConsoleBlockEntity console, UUID anchorId) {
        startCharge(player.server, console, anchorId, player.getUUID(), player::sendSystemMessage);
    }

    /**
     * Verifie le saut puis lance la charge sur le generateur du vaisseau.
     *
     * @param player   joueur prevenu de la fin de la charge, ou null
     * @param feedback recoit le message immediat (charge lancee ou refus)
     * @return vrai si la charge a commence (ou si le saut est parti directement, sans energie a aspirer)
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
        // Le joueur qui lance le saut doit aussi avoir le droit de construire a l'arrivee (le proprietaire est deja
        // controle par validate).
        if (player != null && !player.equals(console.owner())) {
            if (fr.luc.therift.dimension.rift.BiomeGaze.refusesJump(plan.target(), plan.arrival(), player)) {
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
        final double energy = JumpCost.energy(plan.blocks());
        if (energy <= 0) {
            final Outcome outcome = jump(server, console, anchorId);
            feedback.accept(outcome.message());
            return outcome.success();
        }
        plan.generator().startCharge(anchorId, energy, player);
        keepArrivalLoaded(server, anchorId, plan.ship().boundingBox());
        keepDepartureLoaded(plan.ship());
        ArrivalAlert.pulse(server, plan.generator(), console.shipName(), emitterDirection(inspect(plan.ship())));
        chargeEffects(server, inspect(plan.ship()), plan.generator(), true);
        plan.from().playSound(null, BlockPos.containing(plan.shipPos()), fr.luc.therift.navigation.content.RiftSounds.GENERATOR_CHARGE_START.get(),
                SoundSource.BLOCKS, 1.5f, 1.0f);
        TheRift.LOGGER.info("Charge du vaisseau {} vers l'ancre {} : {} kSU.s", console.shipCode(),
                plan.anchor().code, kilo(energy));
        feedback.accept(Component.translatable("message.therift.charge.started", plan.anchor().name,
                kilo(energy), (int) JumpCost.chargeStress(), (int) Math.ceil(energy / JumpCost.chargeStress()))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** Annulation par le joueur, depuis la console ou le generateur. */
    public static void cancelCharge(ServerPlayer player, @Nullable RiftGeneratorBlockEntity generator) {
        if (generator != null && generator.isCharging()) {
            generator.stopCharge();
            player.sendSystemMessage(Component.translatable("message.therift.charge.cancelled")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Controle periodique pendant la charge : la charge s'arrete si le saut n'est plus possible. */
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
        ArrivalAlert.pulse(server, generator, state.console().shipName(), emitterDirection(state));
        keepArrivalLoaded(server, generator.chargeTarget(), state.ship() == null ? null : state.ship().boundingBox());
        keepDepartureLoaded(state.ship());
        chargeEffects(server, state, generator, false);
    }

    /** Pendant la charge : eclair de l'emetteur et compte a rebours pour l'equipage. */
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
        final int remaining = (int) Math.ceil(
                (generator.chargeRequired() - generator.chargeStored()) / JumpCost.chargeStress());
        final Component message = generator.getSpeed() != 0
                ? Component.translatable("message.therift.rift.countdown", remaining)
                : Component.translatable("message.therift.rift.countdown_paused");
        // Meme presentation que l'alerte d'arrivee : ligne au milieu de l'ecran au debut et pour les 5 dernieres
        // secondes, barre d'action le reste du temps.
        final boolean banner = first || (generator.getSpeed() != 0 && remaining >= 1 && remaining <= 5);
        // Passagers debout : ils mourront au passage de la faille. Alarme et consigne les 10 dernieres secondes.
        final boolean alarm = generator.getSpeed() != 0 && remaining >= 1 && remaining <= 10;
        final java.util.List<ServerSubLevel> group = fr.luc.therift.navigation.warp.ShipGroup.carried(state.ship());
        for (ServerPlayer player : Passage.around(level, group)) {
            if (fr.luc.therift.navigation.rift.RiftPassengers.atRisk(player, state.emitterTier(), group)) {
                final Component sit = Component.translatable("message.therift.rift.sit_down", Math.max(remaining, 0))
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                if (first || alarm) {
                    RiftHud.banner(player, sit, first ? 3 : 1);
                }
                RiftHud.status(player, sit);
                if (alarm) {
                    player.playNotifySound(fr.luc.therift.navigation.content.RiftSounds.JUMP_COUNTDOWN.get(), SoundSource.BLOCKS, 1.0f,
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

    /** Energie atteinte : le saut part (verification complete, cellules videes). */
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
                fr.luc.therift.navigation.content.RiftSounds.GENERATOR_CHARGE_READY.get(), SoundSource.BLOCKS, 2.0f, 1.0f);
        // Hors du tick de l'entite de bloc : le saut deplace (ou change de monde) le bloc qui est en train de tourner.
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

    /** Valeur en kSU.s, arrondie au dixieme. */
    public static String kilo(double suSeconds) {
        return String.format(java.util.Locale.ROOT, "%.1f", suSeconds / 1000.0);
    }

    // --- Saut ---

    /** Verifie tout, puis fait sauter le vaisseau de la console vers l'ancre, sans charge en rotation. */
    /**
     * Fin de la charge : ouvre la faille de depart devant l'emetteur. Le saut part quand le vaisseau la traverse
     * ({@link fr.luc.therift.navigation.rift.RiftCrossing}).
     */
    public static Outcome openDeparture(MinecraftServer server, RiftConsoleBlockEntity console, UUID anchorId) {
        final Check check = validate(server, console, anchorId, true);
        if (check.plan() == null) {
            return check.failure();
        }
        final Plan plan = check.plan();
        // Amarre a une ancre connecteur : le saut le detache, sinon l'aspiration ne peut pas l'emmener.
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
        plan.from().playSound(null, BlockPos.containing(center), fr.luc.therift.navigation.content.RiftSounds.RIFT_OPEN.get(), SoundSource.BLOCKS,
                4.0f, 1.0f);
        fr.luc.therift.navigation.rift.CrossingScene.play(plan.from(), Passage.aboard(plan.from(), plan.ship()), rift,
                center.subtract(dir.scale(size[2] + 4.0)), size[2]);
        return new Outcome(true, Component.translatable("message.therift.rift.opened", plan.anchor().name,
                RiftConfig.RIFT_OPEN_SECONDS.get()).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Saut immediat (commande de test), faille d'arrivee orientee selon l'emetteur. */
    public static Outcome jump(MinecraftServer server, RiftConsoleBlockEntity console, UUID anchorId) {
        return jump(server, console, anchorId, null, null);
    }

    /**
     * Saut : verifie tout, vide les cellules, deplace le vaisseau et ouvre la faille d'arrivee.
     *
     * @param direction sens de traversee (normale de la faille de depart), ou null pour celui de l'emetteur
     * @param entry     centre de la faille de depart (les passagers debout y sont dechires), ou null pour le point
     *                  ou elle se serait ouverte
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
        // Annonce partout ce qui part vraiment des cellules, pas seulement le prix.
        final int cost = generator.billed(plan.cost());
        final int chargeBefore = generator.totalCharge();

        final long previousJump = console.lastJumpTick();
        // Avant le saut : les donnees de la console et du generateur (recharge, cellules videes) voyagent avec le vaisseau.
        final ItemStack[] cellsBefore = generator.drain(plan.cost());
        if (cellsBefore == null) {
            return fail(Component.translatable("status.therift.charge_detail", cost, generator.totalCharge()));
        }
        console.setLastJumpTick(server.overworld().getGameTime());
        plan.from().playSound(null, BlockPos.containing(plan.shipPos()), fr.luc.therift.navigation.content.RiftSounds.JUMP_DEPART.get(),
                SoundSource.BLOCKS, 3.0f, 1.0f);

        // Passagers debout : dechires au point d'entree, devant la faille (leurs objets tombent la, pas sur le pont).
        final BoundingBox3dc shipBox = plan.ship().boundingBox();
        final Vec3 boxCenter = new Vec3((shipBox.minX() + shipBox.maxX()) / 2, (shipBox.minY() + shipBox.maxY()) / 2,
                (shipBox.minZ() + shipBox.maxZ()) / 2);
        final Vec3 riftCenter = entry != null ? entry : boxCenter.add(dir.scale(riftSize[2] + 4.0));
        final Vec3 killPoint = riftCenter.add(dir.scale(4.0));
        int victims = 0;
        // Emetteur tier 3 : la faille epargne aussi les passagers debout.
        final int emitterTier = inspect(plan.ship()).emitterTier();
        for (net.minecraft.world.entity.LivingEntity victim : emitterTier >= 3 ? java.util.List.<net.minecraft.world.entity.LivingEntity>of()
                : fr.luc.therift.navigation.rift.RiftPassengers.victims(plan.from(),
                        fr.luc.therift.navigation.warp.ShipGroup.carried(plan.ship()))) {
            fr.luc.therift.navigation.rift.RiftPassengers.kill(plan.from(), victim, killPoint);
            victims++;
        }

        // Avant le depart : qui est a bord, assis ou debout, et la flotte emportee.
        final fr.luc.therift.navigation.progress.NavigationMilestones.Crew crew = fr.luc.therift.navigation.progress.NavigationMilestones.crew(plan.from(), plan.ship());

        // Detache d'une ancre connecteur (sinon Dimensional Sable emmenerait le vaisseau-mere avec lui).
        ConnectorDocking.release(plan.ship());

        final ConnectorDocking.Placement docking = plan.docking();
        if (anchor.isConnector() && docking == null) {
            console.setLastJumpTick(previousJump);
            generator.restoreCells(cellsBefore);
            return fail("status.therift.connector_unloaded");
        }
        // Naufrage : meme depart, mais le vaisseau finit sur l'ile de crash de The Rift.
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
            final ServerLevel riftLevel = server.getLevel(fr.luc.therift.dimension.world.RiftWorld.LEVEL);
            final net.minecraft.world.phys.Vec3 landed = verdict.landing().box().getCenter();
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new fr.luc.therift.navigation.api.RiftJumpEvent(
                    wreck.shipId(), plan.from(), riftLevel, boxCenter, landed, anchor.id, plan.distance(), chargeBefore));
            return new Outcome(true, Component.translatable("message.therift.wreck.diverted").withStyle(ChatFormatting.RED), true);
        }
        // Joueurs a bord : vortex pendant le saut, sans ecran de chargement (client/RiftPassage). Le vaisseau attend
        // alors dans la faille d'arrivee jusqu'a la fin du vortex, puis en sort (ArrivalHold).
        final int passengers = Passage.announce(plan.from(), plan.ship(), plan.distance(),
                plan.target() != plan.from());
        // + 10 ticks : le temps que le client finisse de dessiner l'arrivee avant de quitter le vortex.
        final int holdTicks = passengers > 0 ? (Passage.minMillis(plan.distance()) + 49) / 50 + 10 : 0;
        // Vitesse de sortie le long de la normale : l'elan dans ce sens, 6 blocs/s au moins.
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
        plan.target().playSound(null, BlockPos.containing(plan.arrival()), fr.luc.therift.navigation.content.RiftSounds.JUMP_ARRIVE.get(),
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
                // Reste ouverte pendant l'attente et la sortie du vaisseau.
                arrivalRift.setLifetime(holdTicks + 80);
            }
            plan.target().addFreshEntity(arrivalRift);
        }
        TheRift.LOGGER.info("Saut du vaisseau {} ({} blocs) vers l'ancre {} ({}, {} blocs, {} UC, {} victime(s))",
                console.shipCode(), plan.blocks(), anchor.code, anchor.dimension.location(), plan.distance(), cost,
                victims);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new fr.luc.therift.navigation.api.RiftJumpEvent(
                warp.shipId(), plan.from(), plan.target(), boxCenter, plan.arrival(), anchor.id, plan.distance(), cost));
        crew.jumped(plan.from(), plan.target(), plan.distance(), emitterTier, holdTicks);
        return new Outcome(true, Component.translatable("message.therift.jump.success",
                anchor.name, anchor.code, plan.distance(), cost).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /**
     * Autre vaisseau dans le volume d'arrivee (celui de {@link #findObstacle} plus 2 blocs de marge), ou null.
     * Sans ce controle, deux vaisseaux envoyes a la meme ancre se superposaient et restaient colles.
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
     * Premier bloc solide dans le volume d'arrivee (boite du vaisseau centree sur le point d'ouverture,
     * plus un bloc de marge), ou null si l'espace est libre.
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
     * Volume d'arrivee (boite du vaisseau centree sur {@code center}) dans une zone ou ce joueur n'a pas le droit de
     * construire ({@link ZoneProtection}).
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
