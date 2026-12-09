package fr.luc.riftnavigator.protection;

import com.mojang.authlib.GameProfile;
import fr.luc.riftnavigator.RiftConfig;
import fr.luc.riftnavigator.RiftNavigator;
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
 * Zones protegees : un vaisseau n'arrive pas la ou son proprietaire (ou le joueur qui lance le saut) n'a pas le
 * droit de construire.
 *
 * <p>Couche generique : on simule une pose de bloc ({@link BlockEvent.EntityPlaceEvent}) par un faux joueur qui
 * porte l'identite du joueur, sur une position representative de chaque tronçon (chunk) touche par le volume
 * d'arrivee. Rien n'est pose : on regarde seulement si un mod de protection annule l'evenement (FTB Chunks, Open
 * Parties and Claims, etc.). S'y ajoutent la protection du spawn du serveur et, si le mod est present, une requete
 * directe a Open Parties and Claims (plus fiable que l'evenement pour un faux joueur).
 */
public final class ZoneProtection {

    /** Au-dela, on n'examine qu'un tronçon sur deux, puis sur trois... (vaisseaux immenses). */
    private static final int MAX_CHUNKS = 256;

    private static final boolean OPAC = ModList.get().isLoaded("openpartiesandclaims");

    /** Vrai pendant une pose simulee (les ecouteurs du mod l'ignorent). */
    private static boolean simulating;

    private ZoneProtection() {
    }

    public static boolean simulating() {
        return simulating;
    }

    /**
     * Vrai si le volume est protege contre ce joueur.
     *
     * @param box  volume d'arrivee, en coordonnees du monde
     * @param id   joueur au nom duquel le vaisseau arrive (proprietaire ou lanceur), null si inconnu : pas de controle
     * @param name son nom (pour le faux joueur), peut etre vide
     */
    public static boolean isProtected(MinecraftServer server, ServerLevel level, AABB box, @Nullable UUID id,
                                      @Nullable String name) {
        final boolean claims = RiftConfig.PROTECTION_RESPECT_CLAIMS.get();
        final boolean spawn = RiftConfig.PROTECTION_SPAWN.get();
        if (id == null || (!claims && !spawn)) {
            return false;
        }
        final GameProfile profile = new GameProfile(id, name == null || name.isEmpty() ? "[RiftNavigator]" : name);
        if (RiftConfig.PROTECTION_OPS_BYPASS.get() && server.getProfilePermissions(profile) >= 2) {
            return false;
        }
        final Player actor = actor(server, level, profile);
        if (spawn && spawnProtected(server, level, box, actor)) {
            return true;
        }
        return claims && claimed(level, box, id, actor);
    }

    /** Le vrai joueur s'il est sur ce monde (meme droits), sinon un faux joueur portant son identite. */
    private static Player actor(MinecraftServer server, ServerLevel level, GameProfile profile) {
        final ServerPlayer online = server.getPlayerList().getPlayer(profile.getId());
        if (online != null && online.serverLevel() == level) {
            return online;
        }
        return FakePlayerFactory.get(level, profile);
    }

    /** Protection du spawn (et bordure du monde) : point du volume le plus proche du spawn. */
    private static boolean spawnProtected(MinecraftServer server, ServerLevel level, AABB box, Player actor) {
        final BlockPos spawn = level.getSharedSpawnPos();
        final BlockPos nearest = BlockPos.containing(
                Math.max(box.minX, Math.min(box.maxX, spawn.getX() + 0.5)),
                (box.minY + box.maxY) / 2,
                Math.max(box.minZ, Math.min(box.maxZ, spawn.getZ() + 0.5)));
        return server.isUnderSpawnProtection(level, nearest, actor) || !level.getWorldBorder().isWithinBounds(nearest);
    }

    /** Zones revendiquees : une pose simulee par tronçon touche, plus Open Parties and Claims s'il est la. */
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
                    // Centre de la partie du volume qui tombe dans ce tronçon.
                    final double x0 = Math.max(box.minX, cx << 4);
                    final double x1 = Math.min(box.maxX, (cx << 4) + 16);
                    final double z0 = Math.max(box.minZ, cz << 4);
                    final double z1 = Math.min(box.maxZ, (cz << 4) + 16);
                    final BlockPos pos = BlockPos.containing((x0 + x1) / 2, y, (z0 + z1) / 2);
                    if (OPAC && !fr.luc.riftnavigator.compat.opac.OpacClaims.mayBuild(level, id, cx, cz)) {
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
            // Un mod de protection qui ne supporte pas les faux joueurs ne doit pas bloquer tous les sauts.
            RiftNavigator.LOGGER.warn("Controle des zones protegees impossible : {}", e.toString());
        } finally {
            simulating = false;
            if (fake) {
                actor.setPos(actorX, actorY, actorZ);
            }
        }
        return false;
    }

    /** Pas suivant, sans jamais sauter le dernier tronçon. */
    private static int next(int value, int step, int max) {
        return value < max && value + step > max ? max : value + step;
    }
}
