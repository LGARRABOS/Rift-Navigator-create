package fr.luc.therift.dimension.rift;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/**
 * Cinematique qui montre un lieu trop loin du joueur : Minecraft n'envoie et ne dessine que les troncons autour de lui, meme si la camera est
 * ailleurs. Le centre de ces troncons se deplace donc vers ce lieu, juste assez : des le debut si tout ce qui entoure le joueur reste
 * visible, sinon seulement une fois l'ecran noir, au changement de lieu, et il revient sous le noir de la fin. Serveur :
 * {@code mixin/ChunkMapMixin} ; le client dessine autour du centre recu ({@code mixin/ClientChunkCacheMixin}, {@code LevelRendererMixin}) et
 * garde le noir tant que le decor n'est pas pret ({@code client/SceneCamera}).
 */
public final class SceneView {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_scene", Comparator.comparingLong(ChunkPos::toLong), 400);
    /** Troncons entierement visibles autour du lieu montre, et autour du joueur pour deplacer le centre des le debut. */
    private static final int PLACE = 2, AROUND = 4;
    /** Le client peut garder le noir ce temps de plus a la fin (ticks) : le joueur reste protege. */
    public static final int EXTRA = 40;
    /** Fondu du client quand il passe la scene. */
    private static final int FADE = 8;

    private record Center(ChunkPos chunk, boolean early) {
    }

    private record Shift(ServerLevel level, ChunkPos own, int view, ChunkPos center, int from, int until) {
    }

    private static final Map<UUID, Shift> AWAY = new ConcurrentHashMap<>();

    private SceneView() {
    }

    private static int view(ServerPlayer player) {
        return Math.min(player.requestedViewDistance(), player.server.getPlayerList().getViewDistance());
    }

    /** La distance d'affichage de ce joueur suffit pour voir ce lieu. */
    public static boolean reaches(ServerPlayer player, BlockPos place) {
        return find(player.chunkPosition(), new ChunkPos(place), view(player)) != null;
    }

    /**
     * Charge ce lieu et l'envoie a ces joueurs.
     *
     * @param cut    tick de la scene ou la camera y passe
     * @param length fin de la scene
     */
    public static void show(ServerLevel level, List<ServerPlayer> players, BlockPos place, int cut, int length) {
        final ChunkPos chunk = new ChunkPos(place);
        level.getChunkSource().addRegionTicket(TICKET, chunk, 4, chunk);
        final int now = level.getServer().getTickCount();
        for (ServerPlayer p : players) {
            final Center center = find(p.chunkPosition(), chunk, view(p));
            if (center != null) {
                AWAY.put(p.getUUID(), new Shift(level, p.chunkPosition(), view(p), center.chunk(), center.early() ? now : now + cut, now + length));
            }
        }
    }

    /** Le joueur passe la scene : le centre revient une fois l'ecran noir ; duree de protection a ajouter. */
    static int leave(ServerPlayer player) {
        final int end = player.server.getTickCount() + FADE;
        return AWAY.computeIfPresent(player.getUUID(), (id, s) -> new Shift(s.level(), s.own(), s.view(), s.center(), s.from(), Math.min(s.until(), end))) == null ? 0 : EXTRA;
    }

    /** Centre des troncons envoyes a ce joueur. */
    public static ChunkPos center(ServerPlayer player, ChunkPos own) {
        final Shift shift = AWAY.isEmpty() ? null : AWAY.get(player.getUUID());
        if (shift == null) {
            return own;
        }
        final int now = player.server.getTickCount();
        if (now >= shift.until() || !player.isAlive() || player.level() != shift.level() || !own.equals(shift.own()) || view(player) != shift.view()
                || !RiftVoice.frozen(player)) {
            AWAY.remove(player.getUUID());
            return own;
        }
        return now < shift.from() ? own : shift.center();
    }

    /** Centre le plus proche du joueur d'ou l'on voit tout ; null si la distance d'affichage est trop courte. */
    @Nullable
    private static Center find(ChunkPos own, ChunkPos place, int view) {
        final Center early = find(own, place, view, AROUND);
        return early != null ? early : find(own, place, view, 0);
    }

    @Nullable
    private static Center find(ChunkPos own, ChunkPos place, int view, int around) {
        ChunkPos best = null;
        for (int x = Math.min(own.x, place.x); x <= Math.max(own.x, place.x); x++) {
            for (int z = Math.min(own.z, place.z); z <= Math.max(own.z, place.z); z++) {
                final ChunkPos center = new ChunkPos(x, z);
                if ((best == null || center.distanceSquared(own) < best.distanceSquared(own)) && sees(center, own, view, around) && sees(center, place, view, PLACE)) {
                    best = center;
                }
            }
        }
        return best == null ? null : new Center(best, around == AROUND);
    }

    private static boolean sees(ChunkPos center, ChunkPos at, int view, int around) {
        for (int x = -around; x <= around; x++) {
            for (int z = -around; z <= around; z++) {
                if (!ChunkTrackingView.isInViewDistance(center.x, center.z, view, at.x + x, at.z + z)) {
                    return false;
                }
            }
        }
        return true;
    }
}
