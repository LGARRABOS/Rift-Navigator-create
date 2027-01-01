package team.useless.therift.dimension.rift;

import team.useless.therift.dimension.network.ScenePayload;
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
 * Terrain during a cutscene. Minecraft sends and draws only the chunks around the player, even if the camera is elsewhere: so bits of
 * terrain were missing as soon as a scene moved away from them, and Distant Horizons, which relies on real chunks near the camera, put
 * nothing there either (the team, 28 December 2026). For all scenes, the centre of these chunks now follows the camera, even if the player no
 * longer receives their own; it comes back under the black at the end.
 * <p>Server: {@code mixin/ChunkMapMixin} and {@code PlayerChunkSenderMixin}. The client draws around the centre received ({@code
 * mixin/ClientChunkCacheMixin}, {@code LevelRendererMixin}) and keeps the black as long as the scenery is not ready ({@code
 * client/SceneCamera}). Nothing to do for a new scene started by {@link Cinematic#play}.
 */
public final class SceneView {
    /** Renewed every second. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_scene", Comparator.comparingLong(ChunkPos::toLong), 60);
    private static final int RENEW = 20;
    /** Time between two searches for the creatures and moving blocks seen by the camera. */
    private static final int TRACK = 4, SETTLE = 60;
    /** A place further away (chunks) is not shown. */
    private static final int REACH = 24;
    /** Camera at this distance from the player (chunks) or less: nothing changes. */
    private static final int NEAR = 1;
    /** The chunks are requested before the camera gets there (ticks). */
    private static final int AHEAD = 10;
    /**
     * The client can keep the black this much longer (ticks), at the change of place and at the end: the player stays
     * protected.
     */
    public static final int EXTRA = 40;
    /** A client stopped at a change of place starts again by itself before this (ticks). */
    static final int PAUSE = 120;
    /** Client fade at the start of a scene, and when it is skipped. */
    private static final int FADE = 8;

    private static final class Track {
        final ServerLevel level;
        final ScenePayload scene;
        /** Server time at the start of the scene; moves on when the client stops. */
        int start;
        /** Time when the client stopped; -1: it is moving on. */
        int paused = -1;
        int end;

        Track(ServerLevel level, ScenePayload scene, int start) {
            this.level = level;
            this.scene = scene;
            this.start = start;
            // a sequel is coming: the terrain does not return to the player in between
            this.end = scene.length() + (scene.more() ? EXTRA : 0);
        }

        int time(int now) {
            return (paused < 0 ? now : paused) - start;
        }
    }

    private static final Map<UUID, Track> TRACKS = new ConcurrentHashMap<>();
    /** Until when the entities around these players are searched again. */
    private static final Map<UUID, Integer> AFTER = new ConcurrentHashMap<>();

    private SceneView() {
    }

    private static int view(ServerPlayer player) {
        return Math.min(player.requestedViewDistance(), player.server.getPlayerList().getViewDistance());
    }

    /** This place is not too far to be shown to this player. */
    public static boolean reaches(ServerPlayer player, BlockPos place) {
        return player.chunkPosition().getChessboardDistance(new ChunkPos(place)) <= REACH;
    }

    /**
     * The terrain follows the camera of this scene, as long as the player is frozen ({@link RiftVoice#stage}).
     * @return the camera moves far enough from the player for their client to keep the black on return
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

    /** Loads the terrain around all the steps, in advance. */
    private static void load(ServerPlayer player, Track track) {
        final List<ChunkPos> done = new ArrayList<>();
        final int view = view(player);
        for (ScenePayload.Key key : track.scene.keys()) {
            final ChunkPos at = chunk(key.at());
            if (at.getChessboardDistance(player.chunkPosition()) > NEAR && done.stream().allMatch(d -> d.getChessboardDistance(at) > 1)) {
                done.add(at);
                // the last row sent must be complete, with its neighbours
                track.level.getChunkSource().addRegionTicket(TICKET, at, view + 2, at);
            }
        }
    }

    static void tick(MinecraftServer server) {
        final int now = server.getTickCount();
        if (now % TRACK == 0) {
            // what lives or moves under the camera, and not near the player (a lake door opened unseen); then what surrounds them again
            TRACKS.keySet().forEach(id -> AFTER.put(id, now + SETTLE));
            AFTER.entrySet().removeIf(entry -> {
                final ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player != null) {
                    player.serverLevel().getChunkSource().move(player);
                }
                return player == null || now > entry.getValue();
            });
        }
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

    /** The client stops the scene under the black of a change of place, until the scenery arrives ({@code ScenePausePayload}), or resumes it. */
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

    /**
     * Moment this scene has reached for this player, stops included; -1: they are not watching it. So that a world event happens under the camera.
     */
    public static int time(ServerPlayer player, ScenePayload scene) {
        final Track track = TRACKS.get(player.getUUID());
        return track == null || track.scene != scene || !RiftVoice.frozen(player) ? -1 : track.time(player.server.getTickCount());
    }

    /** The player skips the scene: the centre comes back once the screen is black; length of protection to add. */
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
        AFTER.clear();
    }

    /** Where this player sees from: the distance of creatures and moving blocks is counted from there ({@code mixin/TrackedEntityMixin}). */
    public static Vec3 eye(ServerPlayer player, Vec3 own) {
        final ChunkPos here = player.chunkPosition();
        if (TRACKS.isEmpty() || center(player, here).equals(here)) {
            return own;
        }
        final Track track = TRACKS.get(player.getUUID());
        return track == null ? own : camera(track.scene, track.time(player.server.getTickCount()));
    }

    /** Centre of the chunks sent to this player. */
    public static ChunkPos center(ServerPlayer player, ChunkPos own) {
        final Track track = TRACKS.isEmpty() ? null : TRACKS.get(player.getUUID());
        if (track == null || player.level() != track.level || !RiftVoice.frozen(player)) {
            return own;
        }
        final int time = track.time(player.server.getTickCount());
        // the opening fade still shows what the player sees
        if (time >= track.end || time < FADE && track.scene.entry() == ScenePayload.Entry.FADE) {
            return own;
        }
        final ChunkPos camera = chunk(camera(track.scene, time));
        final int away = camera.getChessboardDistance(own);
        // aboard a ship, the player must keep their chunks
        return away <= NEAR || track.scene.aboard() && !ChunkTrackingView.isInViewDistance(camera.x, camera.z, view(player) - 1, own.x, own.z) ? own : camera;
    }

    private static ChunkPos chunk(Vec3 at) {
        return new ChunkPos(BlockPos.containing(at));
    }

    /**
     * Position of the camera a little after this tick, in a straight line between the steps: accurate enough for a
     * chunk.
     */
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
