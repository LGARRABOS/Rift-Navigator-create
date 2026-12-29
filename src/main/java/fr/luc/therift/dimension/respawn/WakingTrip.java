package fr.luc.therift.dimension.respawn;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.dungeon.ForestArena;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.rift.RiftTravel;
import fr.luc.therift.dimension.rift.RiftVoice;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Voyage par la carte des eveils : un cocon de pierre se referme en deux secondes sur le joueur ({@link WakingCocoonPayload}), pendant que les
 * tronçons d'arrivee se chargent sans figer le serveur, puis s'ouvre devant la pierre choisie. Un coup recu l'annule : la carte ne sert pas a
 * fuir un combat. S'accroupir aussi. Toujours dans le meme monde, sinon elle remplacerait la balise
 * de retour.
 */
public final class WakingTrip {
    private static final int PREPARE = WakingCocoonPayload.CLOSE_TICKS, PATIENCE = 400, REST = 200;

    /** Distance jusqu'ou les autres joueurs voient le cocon. */
    private static final int SEEN = 96;

    private static final class Trip {
        private final ServerLevel level;
        private final String key;
        private final BlockPos pos;
        private final int start;
        /** Il etait deja accroupi au depart : il faut se relever avant de pouvoir annuler ainsi. */
        private boolean crouched;

        private Trip(ServerLevel level, String key, BlockPos pos, int start, boolean crouched) {
            this.level = level;
            this.key = key;
            this.pos = pos;
            this.start = start;
            this.crouched = crouched;
        }
    }

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    private WakingTrip() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(WakingTrip::onTick);
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (event.getNewDamage() > 0 && event.getEntity() instanceof ServerPlayer player && TRIPS.remove(player.getUUID()) != null) {
                cut(player);
                NoticePayload.show(player, "waking_map_cut");
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> TRIPS.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> TRIPS.clear());
    }

    /** Demande venue de la carte. */
    public static void receive(ServerPlayer player, WakingMapActionPayload action) {
        if (!WakingMapItem.carries(player)) {
            if (action.key().isEmpty()) {
                NoticePayload.show(player, "waking_map_none");
            }
            return;
        }
        if (action.key().isEmpty()) {
            if (!player.isSpectator()) {
                WakingMapItem.open(player);
            }
        } else if (action.name().isPresent()) {
            WakingAtlas.rename(player, action.key(), action.name().get());
        } else {
            start(player, action.key());
        }
    }

    private static void start(ServerPlayer player, String key) {
        if (!ready(player) || TRIPS.containsKey(player.getUUID()) || player.getCooldowns().isOnCooldown(WakingStoneContent.MAP.get())) {
            return;
        }
        final Optional<BlockPos> at = WakingAtlas.find(player, key);
        if (at.isEmpty()) {
            NoticePayload.show(player, "waking_map_gone");
            return;
        }
        final ServerLevel level = player.serverLevel();
        if (BiomeGaze.refusesJump(level, Vec3.atCenterOf(at.get()), player.getUUID())) {
            NoticePayload.show(player, "waking_map_closed");
            return;
        }
        TRIPS.put(player.getUUID(), new Trip(level, key, at.get(), player.server.getTickCount(), player.isShiftKeyDown()));
        load(level, at.get());
        fr.luc.therift.dimension.travel.RiftGrapple.set(player, false);
        fr.luc.therift.dimension.travel.RiftGlider.set(player, false);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new WakingCocoonPayload(WakingCocoonPayload.CLOSE, player.getId(), player.position(), player.getYRot()));
        level.playSound(null, player.blockPosition(), SoundContent.WAKING_COCOON.get(), SoundSource.PLAYERS, 0.9f, 1);
    }

    /** Ni mort, ni scene, ni combat de boss. */
    private static boolean ready(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !RiftVoice.free(player)) {
            return false;
        }
        if (ForestArena.isLocked(player.level(), player.blockPosition())) {
            ForestArena.refuse(player);
            return false;
        }
        return true;
    }

    /** Voyage annule : le cocon se rouvre et rentre dans le sol. */
    private static void cut(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new WakingCocoonPayload(WakingCocoonPayload.CUT, player.getId(), player.position(), 0));
    }

    private static void load(ServerLevel level, BlockPos pos) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 3, pos);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        final Trip trip = TRIPS.get(player.getUUID());
        if (trip == null) {
            return;
        }
        final int age = player.server.getTickCount() - trip.start;
        if (player.serverLevel() != trip.level || !ready(player)) {
            TRIPS.remove(player.getUUID());
            cut(player);
            return;
        }
        if (!player.isShiftKeyDown()) {
            trip.crouched = false;
        } else if (!trip.crouched) {
            TRIPS.remove(player.getUUID());
            cut(player);
            NoticePayload.show(player, "waking_map_cut");
            return;
        }
        final float part = Math.min(1, age / (float) PREPARE);
        for (int i = 0; i < 2; i++) {
            final double angle = age * 0.35 + i * Math.PI, r = 1.1 - 0.5 * part;
            trip.level.sendParticles(ParticleContent.TEMPLE_SPARK.get(), player.getX() + Math.cos(angle) * r, player.getY() + 0.1 + 1.8 * part,
                    player.getZ() + Math.sin(angle) * r, 1, 0.03, 0.03, 0.03, 0.01);
        }
        if (age < PREPARE) {
            return;
        }
        if (!trip.level.hasChunksAt(trip.pos.offset(-16, 0, -16), trip.pos.offset(16, 0, 16))) {
            if (age > PATIENCE) {
                TRIPS.remove(player.getUUID());
                cut(player);
                NoticePayload.show(player, "waking_map_blocked");
            } else if (age % 20 == 0) {
                load(trip.level, trip.pos);
            }
            return;
        }
        TRIPS.remove(player.getUUID());
        arrive(player, trip);
    }

    private static void arrive(ServerPlayer player, Trip trip) {
        final BlockPos pos = trip.pos;
        if (!WakingStoneContent.isStone(trip.level.getBlockState(pos))) {
            // une pierre du jeu revient d'elle-meme quand un joueur approche : elle reste connue
            if (trip.key.equals(WakingAtlas.key(pos))) {
                WakingAtlas.unmade(trip.level, pos);
            }
            cut(player);
            NoticePayload.show(player, "waking_map_gone");
            return;
        }
        final Optional<Vec3> at = RespawnAnchorBlock.findStandUpPosition(EntityType.PLAYER, trip.level, pos);
        if (at.isEmpty()) {
            cut(player);
            NoticePayload.show(player, "waking_map_blocked");
            return;
        }
        final Vec3 to = at.get(), look = Vec3.atBottomCenterOf(pos).subtract(to);
        player.getCooldowns().addCooldown(WakingStoneContent.MAP.get(), REST);
        final float yaw = (float) Mth.wrapDegrees(Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG - 90);
        final Vec3 left = player.position();
        final ServerLevel level = trip.level;
        PacketDistributor.sendToPlayer(player, new WakingCocoonPayload(WakingCocoonPayload.COVER, player.getId(), to, yaw));
        PacketDistributor.sendToPlayersNear(level, player, left.x, left.y, left.z, SEEN, new WakingCocoonPayload(WakingCocoonPayload.LEAVE, player.getId(), left, player.getYRot()));
        PacketDistributor.sendToPlayersNear(level, player, to.x, to.y, to.z, SEEN, new WakingCocoonPayload(WakingCocoonPayload.ARRIVE, -1, to, yaw));
        level.sendParticles(ParticleContent.TEMPLE_SPARK.get(), left.x, left.y + 1.5, left.z, 40, 0.5, 0.9, 0.5, 0.12);
        RiftTravel.carry(player, to, yaw);
    }
}
