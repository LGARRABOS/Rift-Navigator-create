package team.useless.therift.dimension.rift;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.network.ScenePayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cutscenes seen only once per player (asked by the team, 27 December 2026). A group scene plays for everyone as soon as a single one has not
 * seen it. New scene: an {@link Id}, a list of steps, {@link #play}, and a {@code /rift scene} command to play it again.
 */
public final class Cinematic {
    public enum Id {
        /** Awakening of the two Guardians, victory over the first. */
        GUARDIAN, MACHINE, VICTORY,
        /** First arrival on foot, first passage through a rift by ship. */
        ARRIVAL, CROSSING,
        /** Reef dungeon: discovery, each great valve, the empty lake, awakening and defeat of each Hermit, the gong. */
        REEF_DISCOVERY, REEF_VALVE_1, REEF_VALVE_2, REEF_VALVE_3, REEF_GONG,
        /** Gears of a floor of the temple linked; {@code REEF_BELL} is the last floor: the great wheel empties the arena. */
        REEF_GEARS_1, REEF_GEARS_2, REEF_GEARS_3,
        REEF_LAKE, REEF_BELL, HERMIT, HERMIT_VICTORY, DEEP_HERMIT, DEEP_VICTORY,
        /** Temple of the crash island: great door, climb up the chimney, summit ablaze; village forge relit; great hearth of the nave. */
        ENTRANCE, CLIMB, SUMMIT, FORGE, HEARTH,
        /** Shipwreck: plays every time. */
        WRECK
    }

    /** Scenes where the server acts at a fixed time after the change of place (sounds, sparks, eyes lighting up). */
    private static final Set<Id> TIMED = EnumSet.of(Id.VICTORY, Id.SUMMIT, Id.HEARTH);

    /** Respite between returning to the player and the end of their protection (ticks). */
    private static final int AFTER = 30;

    private record Task(int at, Runnable run) {
    }

    /**
     * What follows a scene on the server (falling grate, coils...); lost if the server stops, the state of the world must do without
     * it.
     */
    private static final List<Task> LATER = new ArrayList<>();

    /** Sequels of a scene ({@link ScenePayload#more}): other paths, even far from the player. */
    private static final java.util.Map<java.util.UUID, java.util.ArrayDeque<ScenePayload>> NEXT = new java.util.HashMap<>();

    private Cinematic() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            final int now = event.getServer().getTickCount();
            SceneView.tick(event.getServer());
            for (Task task : List.copyOf(LATER)) {
                if (task.at() <= now) {
                    LATER.remove(task);
                    task.run().run();
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            LATER.clear();
            NEXT.clear();
            SceneView.clear();
        });
    }

    public static void later(ServerLevel level, int ticks, Runnable run) {
        LATER.add(new Task(level.getServer().getTickCount() + ticks, run));
    }

    private static String key(Id id) {
        return "cinematic_" + id.name().toLowerCase(Locale.ROOT);
    }

    /** Forgotten with the voice scenes by {@code /rift voice reset}. */
    public static boolean seen(ServerPlayer player, Id id) {
        return player.hasData(RiftTravel.VOICE_SCENES.get()) && player.getData(RiftTravel.VOICE_SCENES.get()).getBoolean(key(id));
    }

    public static void mark(ServerPlayer player, Id id, boolean seen) {
        final CompoundTag scenes = player.getData(RiftTravel.VOICE_SCENES.get()).copy();
        if (seen) {
            scenes.putBoolean(key(id), true);
        } else {
            scenes.remove(key(id));
        }
        player.setData(RiftTravel.VOICE_SCENES.get(), scenes);
    }

    public static boolean wanted(Collection<ServerPlayer> players, Id id) {
        return players.stream().anyMatch(p -> !seen(p, id));
    }

    /** @param wait ticks before the client can begin (vortex); the player is already frozen and protected */
    public static void play(Collection<ServerPlayer> players, Id id, ScenePayload scene, int wait) {
        for (ServerPlayer player : players) {
            mark(player, id, true);
            send(player, TIMED.contains(id) ? scene.onTime() : scene, wait + scene.length() + AFTER);
        }
        TheRift.LOGGER.info("Cinematique {} : {} joueur(s), {} ticks", id, players.size(), scene.length());
    }

    /**
     * Starts the scene for this player, freezes them and makes the terrain follow; every scene goes through here.
     * @param ticks length of their protection, without the time the client may keep the black in addition
     */
    public static void send(ServerPlayer player, ScenePayload scene, int ticks) {
        PacketDistributor.sendToPlayer(player, scene);
        final boolean strays = SceneView.follow(player, scene);
        RiftVoice.stage(player, ticks + (scene.cut() >= 0 ? SceneView.PAUSE + SceneView.EXTRA : strays ? SceneView.EXTRA : 0));
    }

    /**
     * {@code first} and the sequels except the last are {@link ScenePayload#more}: the client stays in the black, then asks for what
     * follows.
     */
    public static void play(Collection<ServerPlayer> players, Id id, ScenePayload first, List<ScenePayload> then) {
        play(players, id, first, 0);
        for (ServerPlayer player : players) {
            NEXT.put(player.getUUID(), new java.util.ArrayDeque<>(then));
        }
    }

    /** A path ends for this player. True if there is another, sent at once. */
    static boolean next(ServerPlayer player) {
        final java.util.ArrayDeque<ScenePayload> left = NEXT.remove(player.getUUID());
        final ScenePayload next = left == null || !player.isAlive() ? null : left.poll();
        if (next == null) {
            return false;
        }
        send(player, next, next.length() + AFTER);
        NEXT.put(player.getUUID(), left);
        return true;
    }

    static void drop(ServerPlayer player) {
        NEXT.remove(player.getUUID());
    }

    /** Nothing between these two points, within half a block: neither the camera nor what it looks at is in a wall. */
    public static boolean open(ServerLevel level, Vec3 from, Vec3 to) {
        final int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) * 2));
        for (int i = 0; i <= steps; i++) {
            final BlockPos pos = BlockPos.containing(from.lerp(to, i / (double) steps));
            if (!level.isLoaded(pos) || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The whole path of the camera is clear. */
    public static boolean open(ServerLevel level, List<ScenePayload.Key> keys) {
        for (int i = 0; i < keys.size() - 1; i++) {
            if (!open(level, keys.get(i).at(), keys.get(i + 1).at())) {
                return false;
            }
        }
        return true;
    }

    public static ScenePayload.Key key(int tick, Vec3 at, Vec3 look) {
        return new ScenePayload.Key(tick, at, look, 0);
    }
}
