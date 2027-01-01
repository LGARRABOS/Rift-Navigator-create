package team.useless.therift.navigation.protection;

import com.mojang.authlib.GameProfile;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Protected zones: a ship does not arrive where its owner (or the player starting the jump) does not have the right to
 * build.
 * <p>Generic layer: a block placement is simulated ({@link BlockEvent.EntityPlaceEvent}) by a fake player carrying the
 * player's identity, at a representative position of each chunk touched by the arrival volume. Nothing is placed: we
 * only look at whether a protection mod cancels the event (FTB Chunks, Open Parties and Claims, etc.). Added to this
 * are the server's spawn protection and, if the mod is present, a direct request to Open Parties and Claims (more
 * reliable than the event for a fake player).
 */
public final class ZoneProtection {

    /** Beyond that, we examine only one chunk in two, then in three... (huge ships). */
    private static final int MAX_CHUNKS = 256;

    private static final boolean OPAC = ModList.get().isLoaded("openpartiesandclaims");

    /** True during a simulated placement (the mod's listeners ignore it). */
    private static boolean simulating;

    private ZoneProtection() {
    }

    public static boolean simulating() {
        return simulating;
    }

    /**
     * True if the volume is protected against this player.
     * @param box  arrival volume, in world coordinates
     * @param id   player in whose name the ship arrives (owner or initiator), null if unknown: no check
     * @param name their name (for the fake player), may be empty
     */
    public static boolean isProtected(MinecraftServer server, ServerLevel level, AABB box, @Nullable UUID id,
                                      @Nullable String name) {
        final boolean claims = RiftConfig.PROTECTION_RESPECT_CLAIMS.get();
        final boolean spawn = RiftConfig.PROTECTION_SPAWN.get();
        if (id == null || (!claims && !spawn)) {
            return false;
        }
        final GameProfile profile = new GameProfile(id, name == null || name.isEmpty() ? "[TheRift]" : name);
        if (RiftConfig.PROTECTION_OPS_BYPASS.get() && server.getProfilePermissions(profile) >= 2) {
            return false;
        }
        final Player actor = actor(server, level, profile);
        if (spawn && spawnProtected(server, level, box, actor)) {
            return true;
        }
        return claims && claimed(level, box, id, actor);
    }

    /** The real player if they are in this world (same rights), otherwise a fake player carrying their identity. */
    private static Player actor(MinecraftServer server, ServerLevel level, GameProfile profile) {
        final ServerPlayer online = server.getPlayerList().getPlayer(profile.getId());
        if (online != null && online.serverLevel() == level) {
            return online;
        }
        return FakePlayerFactory.get(level, profile);
    }

    /** Spawn protection (and world border): point of the volume closest to the spawn. */
    private static boolean spawnProtected(MinecraftServer server, ServerLevel level, AABB box, Player actor) {
        final BlockPos spawn = level.getSharedSpawnPos();
        final BlockPos nearest = BlockPos.containing(
                Math.max(box.minX, Math.min(box.maxX, spawn.getX() + 0.5)),
                (box.minY + box.maxY) / 2,
                Math.max(box.minZ, Math.min(box.maxZ, spawn.getZ() + 0.5)));
        return server.isUnderSpawnProtection(level, nearest, actor) || !level.getWorldBorder().isWithinBounds(nearest);
    }

    /** Claimed zones: one simulated placement per chunk touched, plus Open Parties and Claims if it is there. */
    private static boolean claimed(ServerLevel level, AABB box, UUID id, Player actor) {
        final int minCx = (int) Math.floor(box.minX) >> 4;
        final int maxCx = (int) Math.floor(box.maxX) >> 4;
        final int minCz = (int) Math.floor(box.minZ) >> 4;
        final int maxCz = (int) Math.floor(box.maxZ) >> 4;
        final long chunks = (long) (maxCx - minCx + 1) * (maxCz - minCz + 1);
        final int step = (int) Math.max(1, Math.ceil(Math.sqrt((double) chunks / MAX_CHUNKS)));
        final int y = Math.max(level.getMinBuildHeight(),
                Math.min(level.getMaxBuildHeight() - 1, (int) Math.floor((box.minY + box.maxY) / 2)));
        final double actorX = actor.getX();
        final double actorY = actor.getY();
        final double actorZ = actor.getZ();
        final boolean fake = actor instanceof net.neoforged.neoforge.common.util.FakePlayer;
        simulating = true;
        try {
            for (int cx = minCx; cx <= maxCx; cx = next(cx, step, maxCx)) {
                for (int cz = minCz; cz <= maxCz; cz = next(cz, step, maxCz)) {
                    // Centre of the part of the volume that falls in this chunk.
                    final double x0 = Math.max(box.minX, cx << 4);
                    final double x1 = Math.min(box.maxX, (cx << 4) + 16);
                    final double z0 = Math.max(box.minZ, cz << 4);
                    final double z1 = Math.min(box.maxZ, (cz << 4) + 16);
                    final BlockPos pos = BlockPos.containing((x0 + x1) / 2, y, (z0 + z1) / 2);
                    if (OPAC && !team.useless.therift.navigation.compat.opac.OpacClaims.mayBuild(level, id, cx, cz)) {
                        return true;
                    }
                    if (fake) {
                        actor.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    }
                    final BlockEvent.EntityPlaceEvent event = new BlockEvent.EntityPlaceEvent(
                            BlockSnapshot.create(level.dimension(), level, pos), Blocks.AIR.defaultBlockState(), actor);
                    if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
                        return true;
                    }
                }
            }
        } catch (RuntimeException e) {
            // A protection mod that does not support fake players must not block all jumps.
            TheRift.LOGGER.warn("Controle des zones protegees impossible : {}", e.toString());
        } finally {
            simulating = false;
            if (fake) {
                actor.setPos(actorX, actorY, actorZ);
            }
        }
        return false;
    }

    /** Next step, without ever skipping the last chunk. */
    private static int next(int value, int step, int max) {
        return value < max && value + step > max ? max : value + step;
    }
}
