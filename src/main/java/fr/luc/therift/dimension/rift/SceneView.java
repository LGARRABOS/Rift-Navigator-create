package fr.luc.therift.dimension.rift;

import fr.luc.therift.dimension.network.ScenePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/**
 * Terrain pendant une cinematique. Minecraft n'envoie et ne dessine que les troncons autour du joueur, meme si la camera est ailleurs : il
 * manquait donc des bouts de terrain des qu'une scene s'eloignait de lui, et Distant Horizons, qui compte sur de vrais troncons pres de la
 * camera, n'y mettait rien non plus (Luc, 28 decembre 2026). Pour toutes les scenes, le centre de ces troncons suit maintenant la camera, le
 * joueur dut-il ne plus recevoir les siens ; il revient sous le noir de la fin.
 *
 * <p>Serveur : {@code mixin/ChunkMapMixin} et {@code PlayerChunkSenderMixin}. Le client dessine autour du centre recu
 * ({@code mixin/ClientChunkCacheMixin}, {@code LevelRendererMixin}) et garde le noir tant que le decor n'est pas pret
 * ({@code client/SceneCamera}). Rien a faire pour une nouvelle scene lancee par {@link Cinematic#play}.
 */
public final class SceneView {
    /** Renouvele chaque seconde. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_scene", Comparator.comparingLong(ChunkPos::toLong), 60);
    private static final int RENEW = 20;
    /** Un lieu plus eloigne (troncons) n'est pas montre. */
    private static final int REACH = 24;
    /** Camera a cette distance du joueur (troncons) ou moins : rien ne change. */
    private static final int NEAR = 1;
    /** Les troncons sont demandes avant que la camera y arrive (ticks). */
    private static final int AHEAD = 10;
    /** Le client peut garder le noir ce temps de plus (ticks), au changement de lieu et a la fin : le joueur reste protege. */
    public static final int EXTRA = 40;
    /** Un client arrete a un changement de lieu repart de lui-meme avant (ticks). */
    private static final int PAUSE = EXTRA + 20;
    /** Fondu du client au debut d'une scene, et quand il la passe. */
    private static final int FADE = 8;

    private static final class Track {
        final ServerLevel level;
        final ScenePayload scene;
        /** Heure du serveur au debut de la scene ; avance quand le client s'arrete. */
        int start;
        /** Heure ou le client s'est arrete ; -1 : il avance. */
        int paused = -1;
        int end;

        Track(ServerLevel level, ScenePayload scene, int start) {
            this.level = level;
            this.scene = scene;
            this.start = start;
            // une suite arrive : le terrain ne revient pas au joueur entre les deux
            this.end = scene.length() + (scene.more() ? EXTRA : 0);
        }

        int time(int now) {
            return (paused < 0 ? now : paused) - start;
        }
    }

    private static final Map<UUID, Track> TRACKS = new ConcurrentHashMap<>();

    private SceneView() {
    }

    private static int view(ServerPlayer player) {
        return Math.min(player.requestedViewDistance(), player.server.getPlayerList().getViewDistance());
    }

    /** Ce lieu n'est pas trop loin pour etre montre a ce joueur. */
    public static boolean reaches(ServerPlayer player, BlockPos place) {
        return player.chunkPosition().getChessboardDistance(new ChunkPos(place)) <= REACH;
    }

    /**
     * Le terrain suit la camera de cette scene, tant que le joueur est fige ({@link RiftVoice#stage}).
     *
     * @return la camera s'eloigne assez du joueur pour que son client garde le noir au retour
     */
    static boolean follow(ServerPlayer player, ScenePayload scene) {
        final ServerLevel level = player.serverLevel();
        final int now = player.server.getTickCount();
        final long late = scene.start() < 0 ? 0 : level.getGameTime() - scene.start();
        final Track track = new Track(level, scene, now - (int) late);
        TRACKS.put(player.getUUID(), track);
        load(player, track);
        return scene.keys().stream().anyMatch(k -> chunk(k.at()).getChessboardDistance(player.chunkPosition()) > NEAR);
    }

    /** Charge le terrain autour de toutes les etapes, d'avance. */
    private static void load(ServerPlayer player, Track track) {
        final List<ChunkPos> done = new ArrayList<>();
        final int view = view(player);
        for (ScenePayload.Key key : track.scene.keys()) {
            final ChunkPos at = chunk(key.at());
            if (at.getChessboardDistance(player.chunkPosition()) > NEAR && done.stream().allMatch(d -> d.getChessboardDistance(at) > 1)) {
                done.add(at);
                // le dernier rang envoye doit etre complet, avec ses voisins
                track.level.getChunkSource().addRegionTicket(TICKET, at, view + 2, at);
            }
        }
    }

    static void tick(MinecraftServer server) {
        final int now = server.getTickCount();
        TRACKS.entrySet().removeIf(entry -> {
            final ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            final Track track = entry.getValue();
            if (player == null || !player.isAlive() || player.level() != track.level || track.time(now) >= track.end || !RiftVoice.frozen(player)) {
                return true;
            }
            if (track.paused >= 0 && now - track.paused >= PAUSE) {
                pause(player, false);
            }
            if (now % RENEW == 0) {
                load(player, track);
            }
            return false;
        });
    }

    /** Le client arrete la scene sous le noir d'un changement de lieu, le temps que le decor arrive ({@code ScenePausePayload}), ou la reprend. */
    public static void pause(ServerPlayer player, boolean paused) {
        final Track track = TRACKS.get(player.getUUID());
        if (track == null || track.scene.cut() < 0 || paused == track.paused >= 0) {
            return;
        }
        final int now = player.server.getTickCount();
        if (paused) {
            track.paused = now;
        } else {
            track.start += Math.min(now - track.paused, PAUSE);
            track.paused = -1;
        }
    }

    /** Moment ou en est cette scene chez ce joueur, arrets compris ; -1 : il ne la regarde pas. Pour qu'un evenement du monde tombe sous la camera. */
    public static int time(ServerPlayer player, ScenePayload scene) {
        final Track track = TRACKS.get(player.getUUID());
        return track == null || track.scene != scene || !RiftVoice.frozen(player) ? -1 : track.time(player.server.getTickCount());
    }

    /** Le joueur passe la scene : le centre revient une fois l'ecran noir ; duree de protection a ajouter. */
    static int leave(ServerPlayer player) {
        final Track track = TRACKS.get(player.getUUID());
        if (track == null) {
            return 0;
        }
        pause(player, false);
        track.end = Math.min(track.end, track.time(player.server.getTickCount()) + FADE);
        return EXTRA;
    }

    public static void clear() {
        TRACKS.clear();
    }

    /** Centre des troncons envoyes a ce joueur. */
    public static ChunkPos center(ServerPlayer player, ChunkPos own) {
        final Track track = TRACKS.isEmpty() ? null : TRACKS.get(player.getUUID());
        if (track == null || player.level() != track.level || !RiftVoice.frozen(player)) {
            return own;
        }
        final int time = track.time(player.server.getTickCount());
        // le fondu du debut montre encore ce que voit le joueur
        if (time >= track.end || time < FADE && track.scene.entry() == ScenePayload.Entry.FADE) {
            return own;
        }
        final ChunkPos camera = chunk(camera(track.scene, time));
        final int away = camera.getChessboardDistance(own);
        // a bord d'un vaisseau, le joueur doit garder ses troncons
        return away <= NEAR || track.scene.aboard() && !ChunkTrackingView.isInViewDistance(camera.x, camera.z, view(player) - 1, own.x, own.z) ? own : camera;
    }

    private static ChunkPos chunk(Vec3 at) {
        return new ChunkPos(BlockPos.containing(at));
    }

    /** Place de la camera un peu apres ce tick, en ligne droite entre les etapes : assez juste pour un troncon. */
    private static Vec3 camera(ScenePayload scene, int time) {
        final int cut = scene.cut(), ahead = cut >= 0 && time < cut ? Math.min(time + AHEAD, cut - 1) : time + AHEAD;
        ScenePayload.Key a = null;
        for (ScenePayload.Key b : scene.keys()) {
            if (cut >= 0 && time >= cut && b.tick() < cut) {
                continue;
            }
            if (cut >= 0 && time < cut && b.tick() >= cut) {
                break;
            }
            if (b.tick() >= ahead) {
                return a == null || b.tick() == a.tick() ? b.at() : a.at().lerp(b.at(), (ahead - a.tick()) / (double) (b.tick() - a.tick()));
            }
            a = b;
        }
        return a == null ? scene.keys().getFirst().at() : a.at();
    }
}
