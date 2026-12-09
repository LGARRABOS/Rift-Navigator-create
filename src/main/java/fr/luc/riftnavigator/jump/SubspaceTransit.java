package fr.luc.riftnavigator.jump;

import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.riftnavigator.RiftConfig;
import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.anchor.AnchorRecord;
import fr.luc.riftnavigator.anchor.AnchorRegistry;
import fr.luc.riftnavigator.anchor.AnchorScan;
import fr.luc.riftnavigator.content.RiftContent;
import fr.luc.riftnavigator.network.SubspacePayload;
import fr.luc.riftnavigator.rift.RiftCrossing;
import fr.luc.riftnavigator.rift.RiftEntity;
import fr.luc.riftnavigator.warp.ShipStabilizer;
import fr.luc.riftnavigator.warp.ShipWarpService;
import fr.luc.riftnavigator.warp.WarpResult;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Transit par le sous-espace (demande de Luc, 7 decembre 2026) : le vaisseau qui traverse la faille de depart passe
 * d'abord dans la dimension {@code riftnavigator:subspace} (vide, ciel anime cote client), y reste immobile un temps
 * qui depend de la distance, puis ressort par une faille d'arrivee au-dessus de l'ancre avec l'elan qu'il avait en
 * entrant. Chaque vaisseau en transit a son propre emplacement dans le sous-espace. Les transits sont sauvegardes
 * ({@code riftnavigator_transits}) et reprennent apres un redemarrage.
 */
public final class SubspaceTransit extends SavedData {

    public static final ResourceKey<Level> SUBSPACE = ResourceKey.create(Registries.DIMENSION,
            RiftNavigator.id("subspace"));
    private static final String FILE = "riftnavigator_transits";
    /** Hauteur du vaisseau dans le sous-espace. */
    private static final double HOLD_Y = 128.0;
    /** Ecart entre deux emplacements de transit (blocs, axe z). */
    private static final int SLOT_SPACING = 2048;
    /** La faille d'arrivee s'ouvre ce nombre de ticks avant la sortie. */
    private static final int ARRIVAL_LEAD = 20;
    /** Attente maximale d'un espace d'arrivee libre avant de renvoyer le vaisseau d'ou il vient (ticks). */
    private static final int MAX_BLOCKED_TICKS = 200;
    /** Vitesse minimale de sortie le long de la normale (blocs/s), pour degager la faille d'arrivee. */
    private static final double MIN_EXIT_SPEED = 6.0;
    /**
     * Failles visibles dans le sous-espace (demande de Luc) : celle d'entree reste derriere le vaisseau et s'eloigne
     * en se refermant ; celle de sortie apparait loin devant {@code EXIT_RIFT_LEAD} ticks avant la sortie et vient
     * au-devant du vaisseau, qu'elle atteint au moment du saut.
     */
    private static final int ENTRY_RIFT_TICKS = 100;
    private static final double ENTRY_RIFT_RECEDE = 30.0;
    private static final int EXIT_RIFT_LEAD = 200;
    private static final double EXIT_RIFT_DISTANCE = 128.0;

    /** Un vaisseau en transit. */
    static final class Transit {
        UUID shipId;
        UUID anchorId;
        String shipName = "";
        ResourceKey<Level> from;
        Vec3 fromCenter;
        Vector3d returnPos;
        Vec3 normal;
        double exitSpeed;
        int ticksLeft;
        int totalTicks;
        int blockedTicks;
        int slot;
        int distance;
        int cost;
        boolean arrivalOpened;
        /** Faille de sortie dans le sous-espace (non sauvegardee : recreee a la bonne distance apres redemarrage). */
        @Nullable
        UUID exitRift;
        /** Cellules du generateur avant le saut et dernier saut precedent : rendus si le vaisseau revient au depart. */
        ListTag cellsBefore = new ListTag();
        long previousJump;

        CompoundTag save() {
            final CompoundTag tag = new CompoundTag();
            tag.putUUID("ship", shipId);
            tag.putUUID("anchor", anchorId);
            tag.putString("name", shipName);
            tag.putString("from", from.location().toString());
            putVec(tag, "fromCenter", fromCenter);
            putVec(tag, "return", new Vec3(returnPos.x, returnPos.y, returnPos.z));
            putVec(tag, "normal", normal);
            tag.putDouble("exitSpeed", exitSpeed);
            tag.putInt("ticksLeft", ticksLeft);
            tag.putInt("totalTicks", totalTicks);
            tag.putInt("blocked", blockedTicks);
            tag.putInt("slot", slot);
            tag.putInt("distance", distance);
            tag.putInt("cost", cost);
            tag.put("cellsBefore", cellsBefore);
            tag.putLong("previousJump", previousJump);
            return tag;
        }

        static Transit load(CompoundTag tag) {
            final Transit t = new Transit();
            t.shipId = tag.getUUID("ship");
            t.anchorId = tag.getUUID("anchor");
            t.shipName = tag.getString("name");
            t.from = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("from")));
            t.fromCenter = getVec(tag, "fromCenter");
            final Vec3 r = getVec(tag, "return");
            t.returnPos = new Vector3d(r.x, r.y, r.z);
            t.normal = getVec(tag, "normal");
            t.exitSpeed = tag.getDouble("exitSpeed");
            t.ticksLeft = tag.getInt("ticksLeft");
            t.totalTicks = tag.getInt("totalTicks");
            t.blockedTicks = tag.getInt("blocked");
            t.slot = tag.getInt("slot");
            t.distance = tag.getInt("distance");
            t.cost = tag.getInt("cost");
            t.cellsBefore = tag.getList("cellsBefore", Tag.TAG_COMPOUND);
            t.previousJump = tag.getLong("previousJump");
            return t;
        }

        private static void putVec(CompoundTag tag, String key, Vec3 v) {
            final ListTag list = new ListTag();
            list.add(net.minecraft.nbt.DoubleTag.valueOf(v.x));
            list.add(net.minecraft.nbt.DoubleTag.valueOf(v.y));
            list.add(net.minecraft.nbt.DoubleTag.valueOf(v.z));
            tag.put(key, list);
        }

        private static Vec3 getVec(CompoundTag tag, String key) {
            final ListTag list = tag.getList(key, Tag.TAG_DOUBLE);
            return new Vec3(list.getDouble(0), list.getDouble(1), list.getDouble(2));
        }

        Transit withSlot(int slot) {
            this.slot = slot;
            return this;
        }

        Vec3 holdPos() {
            return new Vec3(0.5, HOLD_Y, slot * (double) SLOT_SPACING + 0.5);
        }
    }

    private final List<Transit> transits = new ArrayList<>();

    private SubspaceTransit() {
    }

    public static SubspaceTransit get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(SubspaceTransit::new, SubspaceTransit::load, null), FILE);
    }

    private static SubspaceTransit load(CompoundTag tag, HolderLookup.Provider registries) {
        final SubspaceTransit data = new SubspaceTransit();
        for (Tag t : tag.getList("transits", Tag.TAG_COMPOUND)) {
            try {
                data.transits.add(Transit.load((CompoundTag) t));
            } catch (RuntimeException e) {
                RiftNavigator.LOGGER.warn("Transit illisible ignore : {}", t, e);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        final ListTag list = new ListTag();
        for (Transit t : transits) {
            list.add(t.save());
        }
        tag.put("transits", list);
        return tag;
    }

    /** Le transit par le sous-espace est-il actif (config, et la dimension existe) ? */
    public static boolean enabled(MinecraftServer server) {
        return RiftConfig.SUBSPACE_ENABLED.get() && server.getLevel(SUBSPACE) != null;
    }

    /** Duree du transit pour une distance (ticks). */
    public static int durationTicks(int distance) {
        final double seconds = RiftConfig.SUBSPACE_MIN_SECONDS.get()
                + distance / 1000.0 * RiftConfig.SUBSPACE_SECONDS_PER_1000.get();
        return (int) Math.round(Math.min(RiftConfig.SUBSPACE_MAX_SECONDS.get(),
                Math.max(RiftConfig.SUBSPACE_MIN_SECONDS.get(), seconds)) * 20);
    }

    /** Ce vaisseau est-il en transit ? */
    public static boolean inTransit(MinecraftServer server, UUID shipId) {
        return get(server).find(shipId) != null;
    }

    @Nullable
    private Transit find(UUID shipId) {
        for (Transit t : transits) {
            if (t.shipId.equals(shipId)) {
                return t;
            }
        }
        return null;
    }

    private int freeSlot() {
        final Set<Integer> used = new HashSet<>();
        for (Transit t : transits) {
            used.add(t.slot);
        }
        int slot = 0;
        while (used.contains(slot)) {
            slot++;
        }
        return slot;
    }

    /**
     * Entree dans le sous-espace (les cellules sont deja videes et les victimes dechirees).
     *
     * @return le resultat du deplacement vers le sous-espace
     */
    static WarpResult enter(MinecraftServer server, ServerSubLevel ship, AnchorRecord anchor, String shipName,
                            Vec3 normal, Vec3 fromCenter, int distance, int cost,
                            net.minecraft.world.item.ItemStack[] cellsBefore, long previousJump) {
        final ServerLevel subspace = server.getLevel(SUBSPACE);
        final SubspaceTransit data = get(server);
        final Transit t = new Transit();
        t.shipId = ship.getUniqueId();
        t.anchorId = anchor.id;
        t.shipName = shipName;
        t.from = ship.getLevel().dimension();
        t.fromCenter = fromCenter;
        t.returnPos = new Vector3d(ship.logicalPose().position());
        t.normal = normal.normalize();
        final Vector3d velocity = ShipWarpService.get().linearVelocity(ship);
        t.exitSpeed = Math.max(MIN_EXIT_SPEED, velocity == null ? 0 : velocity.dot(normal.x, normal.y, normal.z));
        t.totalTicks = durationTicks(distance);
        t.ticksLeft = t.totalTicks;
        t.slot = data.freeSlot();
        t.distance = distance;
        t.cost = cost;
        t.previousJump = previousJump;
        for (net.minecraft.world.item.ItemStack stack : cellsBefore) {
            t.cellsBefore.add(stack.saveOptional(server.registryAccess()));
        }

        final Vec3 hold = t.holdPos();
        forceChunks(subspace, hold, true);
        final BoundingBox3dc box = ship.boundingBox();
        final Vector3d logical = new Vector3d(ship.logicalPose().position());
        final Vector3d dest = new Vector3d(hold.x + logical.x - (box.minX() + box.maxX()) / 2,
                hold.y + logical.y - (box.minY() + box.maxY()) / 2,
                hold.z + logical.z - (box.minZ() + box.maxZ()) / 2);
        // Prevenir les clients a bord : l'ecran de chargement du changement de monde sera habille en sous-espace.
        announce(ship.getLevel(), ship);
        final WarpResult result = ShipWarpService.get().warp(ship, subspace, dest, new Vector3d());
        if (!result.success()) {
            forceChunks(subspace, hold, false);
            return result;
        }
        data.transits.add(t);
        data.setDirty();
        spawnEntryRift(subspace, ship, t, AnchorScan.portalWidth(anchor.tier));
        subspace.playSound(null, BlockPos.containing(hold), SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 0.6f, 1.6f);
        // Ciel du sous-espace cote client : sens de la course et duree.
        for (ServerPlayer player : aboard(subspace, hold, ship)) {
            PacketDistributor.sendToPlayer(player, new SubspacePayload(
                    (float) t.normal.x, (float) t.normal.y, (float) t.normal.z, t.totalTicks));
        }
        RiftNavigator.LOGGER.info("Vaisseau {} dans le sous-espace (emplacement {}) pour {} s", t.shipId, t.slot,
                t.totalTicks / 20.0);
        return result;
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        final MinecraftServer server = event.getServer();
        final ServerLevel subspace = server.getLevel(SUBSPACE);
        if (subspace == null) {
            return;
        }
        final SubspaceTransit data = get(server);
        if (server.getTickCount() % 20 == 0 && enabled(server)) {
            // Le prochain emplacement est garde charge : sinon, au moment de l'entree, ses chunks ne sont pas encore
            // accessibles aux entites, les passagers assis n'y sont pas retrouves et descendent de leur siege (vu
            // au serveur : le siege de Create, vide a son premier tick, se supprime).
            loadAround(subspace, new Transit().withSlot(data.freeSlot()).holdPos());
        }
        if (data.transits.isEmpty()) {
            return;
        }
        final Iterator<Transit> it = data.transits.iterator();
        final List<Transit> done = new ArrayList<>();
        while (it.hasNext()) {
            final Transit t = it.next();
            final ServerSubLevel ship = JumpService.findShip(subspace, t.shipId);
            if (ship == null) {
                // Pas encore charge (redemarrage) : on garde ses chunks et on attend.
                forceChunks(subspace, t.holdPos(), true);
                continue;
            }
            hold(subspace, ship, t);
            t.ticksLeft--;
            if (t.ticksLeft % 20 == 0 || t.ticksLeft == t.totalTicks - 1) {
                tick(server, subspace, ship, t);
            }
            if (t.ticksLeft == ARRIVAL_LEAD) {
                openArrival(server, ship, t);
            }
            final int exitLead = Math.max(20, Math.min(EXIT_RIFT_LEAD, t.totalTicks - 40));
            if (t.ticksLeft == exitLead + 40) {
                loadAround(subspace, exitRiftStart(ship, t, exitLead));
            }
            if (t.ticksLeft <= exitLead && t.ticksLeft > 0 && t.exitRift == null) {
                spawnExitRift(server, subspace, ship, t, exitLead);
            }
            if (t.ticksLeft <= 0 && exit(server, subspace, ship, t)) {
                done.add(t);
            }
        }
        if (!done.isEmpty()) {
            data.transits.removeAll(done);
        }
        data.setDirty();
    }

    /** Immobile, a plat, a son emplacement (la gravite le ferait tomber dans le vide). */
    private static void hold(ServerLevel subspace, ServerSubLevel ship, Transit t) {
        final BoundingBox3dc box = ship.boundingBox();
        final Vec3 center = new Vec3((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2,
                (box.minZ() + box.maxZ()) / 2);
        final Vec3 back = t.holdPos().subtract(center).scale(4.0);
        ShipStabilizer.holdStill(subspace, ship, new Vector3d(back.x, back.y, back.z));
    }

    /** Distance entre le centre du vaisseau et sa face avant (le long de la normale). */
    private static double halfDepth(ServerSubLevel ship, Vec3 n) {
        final BoundingBox3dc box = ship.boundingBox();
        return (Math.abs(n.x) * (box.maxX() - box.minX()) + Math.abs(n.y) * (box.maxY() - box.minY())
                + Math.abs(n.z) * (box.maxZ() - box.minZ())) / 2;
    }

    /** Faille d'entree : derriere le vaisseau, deja ouverte, elle s'eloigne et se referme. */
    private static void spawnEntryRift(ServerLevel subspace, ServerSubLevel ship, Transit t, int maxSide) {
        final RiftEntity rift = RiftContent.RIFT.get().create(subspace);
        if (rift == null) {
            return;
        }
        final Vec3 at = t.holdPos().subtract(t.normal.scale(halfDepth(ship, t.normal) + 3.0));
        final float[] size = RiftCrossing.size(ship.boundingBox(), t.normal, maxSide);
        rift.setup(at, t.normal, size[0], size[1], RiftConfig.riftColor(t.from));
        rift.setLifetime(ENTRY_RIFT_TICKS);
        rift.drift(at.subtract(t.normal.scale(ENTRY_RIFT_RECEDE)), ENTRY_RIFT_RECEDE / (ENTRY_RIFT_TICKS + 20));
        subspace.addFreshEntity(rift);
    }

    /** Point ou la faille de sortie apparait pour qu'elle atteigne le vaisseau a la fin du transit. */
    private static Vec3 exitRiftStart(ServerSubLevel ship, Transit t, int exitLead) {
        final double travel = EXIT_RIFT_DISTANCE * Math.max(0, Math.min(t.ticksLeft, exitLead)) / exitLead;
        return exitRiftEnd(ship, t).add(t.normal.scale(travel));
    }

    private static Vec3 exitRiftEnd(ServerSubLevel ship, Transit t) {
        return t.holdPos().add(t.normal.scale(halfDepth(ship, t.normal) + 2.0));
    }

    /** Faille de sortie : loin devant, couleur de la destination, elle vient au-devant du vaisseau. */
    private static void spawnExitRift(MinecraftServer server, ServerLevel subspace, ServerSubLevel ship, Transit t,
                                      int exitLead) {
        final RiftEntity rift = RiftContent.RIFT.get().create(subspace);
        if (rift == null) {
            return;
        }
        final AnchorRecord anchor = AnchorRegistry.get(server).get(t.anchorId);
        final int maxSide = anchor == null ? 32 : AnchorScan.portalWidth(anchor.tier);
        final float[] size = RiftCrossing.size(ship.boundingBox(), t.normal, maxSide);
        final Vec3 start = exitRiftStart(ship, t, exitLead);
        rift.setup(start, t.normal.scale(-1), size[0], size[1],
                RiftConfig.riftColor(anchor == null ? t.from : anchor.dimension));
        rift.setLifetime(t.ticksLeft + MAX_BLOCKED_TICKS + 40);
        rift.drift(exitRiftEnd(ship, t), EXIT_RIFT_DISTANCE / exitLead);
        subspace.addFreshEntity(rift);
        t.exitRift = rift.getUUID();
        subspace.playSound(null, BlockPos.containing(start), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS,
                6.0f, 0.6f);
    }

    private static void closeExitRift(ServerLevel subspace, Transit t) {
        if (t.exitRift != null && subspace.getEntity(t.exitRift) instanceof RiftEntity rift) {
            rift.close();
        }
        t.exitRift = null;
    }

    /** Chaque seconde : compte a rebours a bord, son, chunks d'arrivee. */
    private static void tick(MinecraftServer server, ServerLevel subspace, ServerSubLevel ship, Transit t) {
        final int seconds = (t.ticksLeft + 19) / 20;
        final Component status = Component.translatable("message.riftnavigator.subspace.status", Math.max(seconds, 0))
                .withStyle(ChatFormatting.LIGHT_PURPLE);
        // Dans le sous-espace on peut se lever et marcher a bord ; la faille de sortie est aussi mortelle : il faut
        // se rasseoir avant (sauf emetteur tier 3). Consigne et alarme les 10 dernieres secondes.
        final int tier = JumpService.inspect(ship).emitterTier();
        for (ServerPlayer player : aboard(subspace, t.holdPos(), ship)) {
            if (seconds <= 10 && seconds > 0 && fr.luc.riftnavigator.rift.RiftPassengers.atRisk(player, tier)) {
                final Component sit = Component.translatable("message.riftnavigator.subspace.sit_down", seconds)
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                RiftHud.banner(player, sit, 1);
                RiftHud.status(player, sit);
                player.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.0f,
                        seconds % 2 == 0 ? 1.4f : 1.1f);
                continue;
            }
            RiftHud.status(player, status);
            if (t.ticksLeft == t.totalTicks - 1) {
                RiftHud.banner(player, Component.translatable("message.riftnavigator.subspace.entered")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), 2);
                PacketDistributor.sendToPlayer(player, new SubspacePayload(
                        (float) t.normal.x, (float) t.normal.y, (float) t.normal.z, t.ticksLeft));
            }
        }
        subspace.playSound(null, BlockPos.containing(t.holdPos()), SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS,
                2.0f, 0.5f);
        JumpService.keepArrivalLoaded(server, t.anchorId, ship.boundingBox());
        if (t.exitRift != null && subspace.getEntity(t.exitRift) instanceof RiftEntity exitRift) {
            loadAround(subspace, exitRift.position());
        }
        // Point de depart aussi, pour un retour eventuel (arrivee bloquee ou ancre disparue).
        final ServerLevel from = server.getLevel(t.from);
        if (from != null) {
            loadAround(from, new Vec3(t.returnPos.x, t.returnPos.y, t.returnPos.z));
        }
    }

    /** Ticket temporaire (celui des portails, 15 s) : chunks accessibles aux entites autour de {@code pos}. */
    private static void loadAround(ServerLevel level, Vec3 pos) {
        final BlockPos block = BlockPos.containing(pos);
        level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new ChunkPos(block), 3,
                block);
    }

    private static void openArrival(MinecraftServer server, ServerSubLevel ship, Transit t) {
        final AnchorRecord anchor = AnchorRegistry.get(server).get(t.anchorId);
        final ServerLevel target = anchor == null ? null : server.getLevel(anchor.dimension);
        final Vec3 arrival = anchor == null ? null : JumpService.arrivalPoint(server, anchor);
        if (target == null || arrival == null || t.arrivalOpened) {
            return;
        }
        t.arrivalOpened = true;
        // Ancre connecteur : faille derriere la place d'arrivee du vaisseau, tournee vers l'ancre.
        Vec3 at = arrival;
        Vec3 normal = t.normal;
        if (anchor.isConnector()) {
            final ConnectorDocking.Placement placement = ConnectorDocking.plan(server, anchor, ship).placement();
            if (placement != null) {
                at = placement.riftCenter();
                normal = placement.riftNormal();
            }
        }
        final float[] size = RiftCrossing.size(ship.boundingBox(), normal, AnchorScan.portalWidth(anchor.tier));
        final RiftEntity rift = RiftContent.RIFT.get().create(target);
        if (rift != null) {
            rift.setup(at, normal, size[0], size[1], RiftConfig.riftColor(anchor.dimension));
            target.addFreshEntity(rift);
        }
        target.playSound(null, BlockPos.containing(arrival), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS,
                3.0f, 0.7f);
    }

    /** Sortie : vers l'ancre si possible, sinon retour au depart. Vrai quand le transit est termine. */
    private static boolean exit(MinecraftServer server, ServerLevel subspace, ServerSubLevel ship, Transit t) {
        final AnchorRecord anchor = AnchorRegistry.get(server).get(t.anchorId);
        final ServerLevel target = anchor == null ? null : server.getLevel(anchor.dimension);
        final Vec3 arrival = anchor == null ? null : JumpService.arrivalPoint(server, anchor);
        final BoundingBox3dc box = ship.boundingBox();
        final List<ServerPlayer> players = aboard(subspace, t.holdPos(), ship);
        if (target != null && arrival != null) {
            // Arrivee : au-dessus de l'ancre, ou amarree a une ancre connecteur (vaisseau tourne, immobile).
            BlockPos obstacle = null;
            Component blocked = null;
            Vector3d dest = null;
            Vector3d velocity = null;
            ConnectorDocking.Placement docking = null;
            if (anchor.isConnector()) {
                final ConnectorDocking.Result result = ConnectorDocking.plan(server, anchor, ship);
                docking = result.placement();
                if (docking == null) {
                    blocked = Component.translatable(result.problem());
                } else if ((obstacle = ConnectorDocking.obstacle(docking)) == null) {
                    dest = docking.arrivalPosition();
                    velocity = new Vector3d();
                }
            } else {
                obstacle = JumpService.findObstacle(target, arrival,
                        box.maxX() - box.minX(), box.maxY() - box.minY(), box.maxZ() - box.minZ());
                if (obstacle == null && JumpService.otherShipAt(target, arrival, ship) != null) {
                    blocked = Component.translatable("message.riftnavigator.subspace.blocked_ship");
                } else if (obstacle == null) {
                    final Vector3d logical = new Vector3d(ship.logicalPose().position());
                    dest = new Vector3d(arrival.x + logical.x - (box.minX() + box.maxX()) / 2,
                            arrival.y + logical.y - (box.minY() + box.maxY()) / 2,
                            arrival.z + logical.z - (box.minZ() + box.maxZ()) / 2);
                    velocity = new Vector3d(t.normal.x, t.normal.y, t.normal.z).mul(t.exitSpeed);
                }
            }
            if (obstacle != null) {
                blocked = Component.translatable("message.riftnavigator.subspace.blocked",
                        obstacle.getX(), obstacle.getY(), obstacle.getZ());
            }
            // La zone a pu etre revendiquee (ou l'ancre mobile y entrer) pendant le transit.
            if (dest != null) {
                final fr.luc.riftnavigator.content.RiftConsoleBlockEntity console = JumpService.findConsole(ship);
                if (console != null && JumpService.zoneProtected(server, target,
                        docking != null ? docking.boxCenter() : arrival, box, console.owner(), console.ownerName())) {
                    dest = null;
                    blocked = Component.translatable("status.riftnavigator.zone_protected");
                }
            }
            if (dest != null) {
                if (!t.arrivalOpened) {
                    openArrival(server, ship, t);
                }
                tearStanding(subspace, ship, t);
                announce(subspace, ship);
                final WarpResult warp = ShipWarpService.get().warp(ship, target, dest, velocity,
                        docking != null ? docking.rotation() : null);
                if (warp.success()) {
                    if (docking != null) {
                        ConnectorDocking.arrive(server, target, t.shipId, docking);
                    }
                    closeExitRift(subspace, t);
                    forceChunks(subspace, t.holdPos(), false);
                    final ServerLevel from = server.getLevel(t.from);
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new fr.luc.riftnavigator.api.RiftJumpEvent(
                            t.shipId, from == null ? target : from, target, t.fromCenter, arrival, anchor.id,
                            t.distance, t.cost));
                    final Component message = Component.translatable("message.riftnavigator.jump.success",
                            anchor.name, anchor.code, t.distance, t.cost).withStyle(ChatFormatting.LIGHT_PURPLE);
                    for (ServerPlayer player : players) {
                        player.displayClientMessage(message, false);
                        RiftHud.banner(player, message, 3);
                        PacketDistributor.sendToPlayer(player, new SubspacePayload(0, 0, 0, 0));
                    }
                    RiftNavigator.LOGGER.info("Vaisseau {} sorti du sous-espace vers l'ancre {}{}", t.shipId, anchor.code,
                            docking != null ? " (amarrage)" : "");
                    return true;
                }
                RiftNavigator.LOGGER.warn("Sortie du sous-espace vers {} echouee : {}", anchor.code, warp.error());
            } else if (t.blockedTicks < MAX_BLOCKED_TICKS) {
                if (t.blockedTicks % 20 == 0 && blocked != null) {
                    for (ServerPlayer player : players) {
                        RiftHud.status(player, blocked.copy().withStyle(ChatFormatting.RED));
                    }
                }
                t.blockedTicks++;
                return false;
            }
        }
        // Ancre disparue ou arrivee bloquee trop longtemps : retour au point de depart.
        final ServerLevel from = server.getLevel(t.from);
        if (from == null) {
            return false;
        }
        tearStanding(subspace, ship, t);
        announce(subspace, ship);
        final WarpResult back = ShipWarpService.get().warp(ship, from, t.returnPos, new Vector3d());
        if (!back.success()) {
            return false;
        }
        closeExitRift(subspace, t);
        forceChunks(subspace, t.holdPos(), false);
        refund(server, from, t);
        final Component message = Component.translatable("message.riftnavigator.subspace.returned")
                .withStyle(ChatFormatting.RED);
        for (ServerPlayer player : players) {
            player.displayClientMessage(message, false);
            PacketDistributor.sendToPlayer(player, new SubspacePayload(0, 0, 0, 0));
        }
        RiftNavigator.LOGGER.warn("Vaisseau {} renvoye a son point de depart (arrivee impossible)", t.shipId);
        return true;
    }

    /**
     * Retour au depart (decision de Luc, 7 decembre 2026) : les cellules retrouvent leur charge d'avant le saut et la
     * recharge est annulee. Fait au tick suivant, quand le vaisseau est installe dans son monde de depart.
     */
    private static void refund(MinecraftServer server, ServerLevel from, Transit t) {
        server.tell(new net.minecraft.server.TickTask(server.getTickCount() + 1, () -> {
            final ServerSubLevel ship = JumpService.findShip(from, t.shipId);
            if (ship == null) {
                RiftNavigator.LOGGER.warn("Remboursement impossible : vaisseau {} introuvable", t.shipId);
                return;
            }
            final JumpService.ShipState state = JumpService.inspect(ship);
            if (state.generator() != null && !t.cellsBefore.isEmpty()) {
                final net.minecraft.world.item.ItemStack[] cells =
                        new net.minecraft.world.item.ItemStack[t.cellsBefore.size()];
                for (int i = 0; i < cells.length; i++) {
                    cells[i] = net.minecraft.world.item.ItemStack.parseOptional(server.registryAccess(),
                            t.cellsBefore.getCompound(i));
                }
                state.generator().restoreCells(cells);
            }
            if (state.console() != null) {
                state.console().setLastJumpTick(t.previousJump);
            }
            RiftNavigator.LOGGER.info("Vaisseau {} revenu au depart : cellules rendues, recharge annulee", t.shipId);
        }));
    }

    /** Faille de sortie : ceux qui sont restes debout (sans emetteur tier 3) sont dechires et tombent dans le vide. */
    private static void tearStanding(ServerLevel subspace, ServerSubLevel ship, Transit t) {
        if (JumpService.inspect(ship).emitterTier() >= 3) {
            return;
        }
        final BoundingBox3dc box = ship.boundingBox();
        final Vec3 center = new Vec3((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2,
                (box.minZ() + box.maxZ()) / 2);
        final double depth = Math.max(box.maxX() - box.minX(), box.maxZ() - box.minZ()) / 2;
        final Vec3 killPoint = center.add(t.normal.scale(depth + 8.0));
        for (net.minecraft.world.entity.LivingEntity victim : fr.luc.riftnavigator.rift.RiftPassengers.victims(subspace,
                box.toMojang())) {
            fr.luc.riftnavigator.rift.RiftPassengers.kill(subspace, victim, killPoint);
        }
    }

    /** Changement de monde imminent pour les joueurs a bord (duree -1 dans {@link SubspacePayload}). */
    private static void announce(ServerLevel level, ServerSubLevel ship) {
        for (ServerPlayer player : aboard(level, null, ship)) {
            PacketDistributor.sendToPlayer(player, new SubspacePayload(0, 0, 0, -1));
        }
    }

    /** Joueurs a bord (dans la boite du vaisseau, un peu elargie). */
    private static List<ServerPlayer> aboard(ServerLevel level, Vec3 hold, ServerSubLevel ship) {
        final BoundingBox3dc box = ship.boundingBox();
        return level.getEntitiesOfClass(ServerPlayer.class,
                new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).inflate(4.0));
    }

    private static void forceChunks(ServerLevel level, Vec3 pos, boolean force) {
        final ChunkPos center = new ChunkPos(BlockPos.containing(pos));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setChunkForced(center.x + dx, center.z + dz, force);
            }
        }
    }

    /**
     * Un joueur qui se connecte dans le sous-espace sans vaisseau en transit autour de lui (deconnecte pendant un
     * transit qui s'est termine depuis) est renvoye a son point de reapparition.
     */
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != SUBSPACE) {
            return;
        }
        final MinecraftServer server = player.server;
        final ServerLevel subspace = server.getLevel(SUBSPACE);
        for (Transit t : get(server).transits) {
            final ServerSubLevel ship = subspace == null ? null : JumpService.findShip(subspace, t.shipId);
            if (ship != null && ship.boundingBox().toMojang().inflate(8.0).contains(player.position())) {
                return;
            }
        }
        final ServerLevel spawnLevel = server.getLevel(player.getRespawnDimension()) != null
                ? server.getLevel(player.getRespawnDimension()) : server.overworld();
        final BlockPos spawn = player.getRespawnPosition() != null ? player.getRespawnPosition()
                : spawnLevel.getSharedSpawnPos();
        player.teleportTo(spawnLevel, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, player.getYRot(),
                player.getXRot());
        player.displayClientMessage(Component.translatable("message.riftnavigator.subspace.rescued")
                .withStyle(ChatFormatting.GRAY), false);
    }
}
