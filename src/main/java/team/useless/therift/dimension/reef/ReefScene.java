package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.HermitBoss;
import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.rift.Cinematic;
import team.useless.therift.dimension.rift.RiftVoice;
import team.useless.therift.dimension.rift.SceneView;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cutscenes of the reef dungeon: the discovery, each great valve, the empty lake and the great door, the awakening of each Hermit,
 * their defeats, the gong. None decides anything: if it does not play, the dungeon moves on all the same. Never during a fight (the team,
 * 29 December 2026).
 */
public final class ReefScene {
    private static final int LAKE_LENGTH = 225;
    /** Awakening: the Hermit moves at this tick, roars next, and the fight begins at the end. */
    private static final int WAKES = 40, WAKE_LENGTH = 142;
    /** First Hermit: before that, the whole room, and the Hermit seeming to be merely its temple. */
    private static final int HALL = 60;
    /** Victory: the body; then the returning lake and the temple gong; for the second, the grate of the pearl garden. */
    private static final int BODY = 100, RETURN_LENGTH = 130, RETURNS = 30, GONG_SHOT = 120, PEARLS_LENGTH = 180;
    private static final int DISCOVERY_LENGTH = 240, VALVE_CUT = 135, VALVE_LENGTH = 235;
    /** Floor of the temple solved: the gears turn, then the door of the wing. Last floor: the great wheel, the arena emptying, the great door. */
    private static final int GEARS = 64, GEARS_LENGTH = 185, WHEEL_LENGTH = 100, DRAIN_LENGTH = 165, DOOR_LENGTH = 130;
    /** The gong: the bell answering under the ground, the slab opening. */
    private static final int ANSWER = 42, SLAB_AT = 82, SLAB_LENGTH = 160;
    /** Name of the lake water in {@link #holds}, alongside the doors. */
    static final String WATER = "water";
    /** Likewise for the great wheel and the water of the arena. */
    static final String WHEEL = "great wheel", ARENA = "arena water";

    /** What waits to be under the camera: a door, the lake water or a sound. */
    private record Cue(ServerLevel level, ReefSite site, String what, ScenePayload scene, int at, int until, List<UUID> viewers, @Nullable Runnable run) {
    }

    private static final List<Cue> CUES = new ArrayList<>();

    private ReefScene() {
    }

    /**
     * Without those already watching something else: a friend discovering the lake does not deprive the others of the
     * scene.
     */
    private static List<ServerPlayer> others(List<ServerPlayer> players) {
        return players.stream().filter(p -> !RiftVoice.listening(p)).toList();
    }

    static void clear() {
        READY.clear();
        CUES.clear();
    }

    /** @param at moment of this scene when the thing happens; at once if nobody is watching any more */
    private static void cue(ServerLevel level, ReefSite site, String what, List<ServerPlayer> players, ScenePayload scene, int at, @Nullable Runnable run) {
        CUES.add(new Cue(level, site, what, scene, at, level.getServer().getTickCount() + 700, players.stream().map(ServerPlayer::getUUID).toList(), run));
    }

    static boolean holds(ReefSite site, String what) {
        return CUES.stream().anyMatch(c -> c.site().equals(site) && c.what().equals(what));
    }

    static void tick(ServerLevel level) {
        for (Cue c : List.copyOf(CUES)) {
            if (c.level() != level) {
                continue;
            }
            final List<ServerPlayer> watching = level.players().stream().filter(p -> c.viewers().contains(p.getUUID()) && RiftVoice.frozen(p)).toList();
            if (watching.isEmpty() || level.getServer().getTickCount() >= c.until() || watching.stream().anyMatch(p -> SceneView.time(p, c.scene()) >= c.at())) {
                CUES.remove(c);
                if (c.run() != null) {
                    c.run().run();
                }
                ReefWorks.refresh(level, c.site());
            }
        }
    }

    /** Point at this distance from the middle of the lake, in this local direction. */
    private static Vec3 around(ReefSite site, double angle, double far, double y) {
        return site.point(far * Math.cos(angle), y, far * Math.sin(angle));
    }

    /** Local direction of these cells, seen from the middle of the lake. */
    private static double angle(java.util.Collection<BlockPos> cells) {
        double x = 0, z = 0;
        for (BlockPos p : cells) {
            x += p.getX();
            z += p.getZ();
        }
        return Math.atan2(z, x);
    }

    // --- Discovery ---

    /**
     * Facing the statue, the five waterfalls on each side; the camera rises to the jar, follows the water, then shows where to
     * begin.
     */
    private static List<ScenePayload.Key> discovery(ReefSite site) {
        final int s = ReefDungeon.SURFACE;
        final double garden = angle(List.of(ReefDungeon.plan(site).valves[0]));
        return List.of(
                Cinematic.key(0, site.point(24, s + 5, 24), site.point(-46, s + 34, -46)),
                Cinematic.key(70, site.point(19, s + 24, 19), site.point(-46, s + 66, -46)),
                Cinematic.key(112, site.point(5, s + 50, 5), site.point(-36, s + 62, -36)),
                Cinematic.key(155, site.point(4, s + 34, 4), site.point(-28, s, -28)),
                Cinematic.key(192, site.point(13, s + 26, 13), site.point(-1, s - 8, -1)),
                Cinematic.key(DISCOVERY_LENGTH, around(site, garden + Math.PI, 14, s + 24), around(site, garden, 72, s + 14)));
    }

    /** Consecutive seconds during which all the scenery was with this player. */
    private static final java.util.Map<UUID, Integer> READY = new java.util.HashMap<>();

    /**
     * All of the dungeon the player can see is generated and sent: when they arrived by a rift or a teleportation, bits of terrain were
     * missing.
     */
    private static boolean received(ServerLevel level, ReefSite site, ServerPlayer player) {
        final net.minecraft.world.level.ChunkPos middle = new net.minecraft.world.level.ChunkPos(site.toWorld(0, 0, 0));
        for (int x = middle.x - 8; x <= middle.x + 8; x++) {
            for (int z = middle.z - 8; z <= middle.z + 8; z++) {
                if (player.getChunkTrackingView().contains(x, z)
                        && (level.getChunkSource().getChunkNow(x, z) == null || player.connection.chunkSender.isPending(net.minecraft.world.level.ChunkPos.asLong(x, z)))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A player arrives at the edge of the lake, feet on the ground. */
    static void discover(ServerLevel level, ReefSite site, ReefData.State state) {
        if (ReefWorks.valves(state) == 4 || state.defeated || ReefWorks.flowing(state)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            final BlockPos p = site.toLocal(player.blockPosition());
            if (!player.isAlive() || player.isSpectator() || !player.onGround() || player.isPassenger() || Cinematic.seen(player, Cinematic.Id.REEF_DISCOVERY) || RiftVoice.listening(player)
                    || RiftVoice.frozen(player) || p.getY() < ReefDungeon.SURFACE - 4 || Math.hypot(p.getX(), p.getZ()) > ReefDungeon.R + 30) {
                continue;
            }
            // three more seconds: their client still has to draw it
            if (!received(level, site, player)) {
                READY.remove(player.getUUID());
                continue;
            }
            if (READY.merge(player.getUUID(), 1, Integer::sum) < 4) {
                continue;
            }
            READY.remove(player.getUUID());
            final List<ScenePayload.Key> keys = discovery(site);
            if (Cinematic.open(level, keys)) {
                // "change of place" from the start: the black lasts as long as the statue and the aqueducts are not
                // drawn
                Cinematic.play(List.of(player), Cinematic.Id.REEF_DISCOVERY, new ScenePayload(keys, DISCOVERY_LENGTH, ScenePayload.Entry.CUT, -1, false, 0), 0);
            }
        }
    }

    private static List<ServerPlayer> aroundLake(ServerLevel level, ReefSite site) {
        final BlockPos center = site.toWorld(0, 60, 0);
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && Math.hypot(p.getX() - center.getX(), p.getZ() - center.getZ()) < 160 && SceneView.reaches(p, center)).toList();
    }

    /**
     * From the other side of the lake, the whole waterfall drying up from the top and the lake dropping around the temple; then the floor it has just
     * uncovered.
     */
    private static List<ScenePayload.Key> valveKeys(ReefSite site, int count, int side) {
        final ReefPlan plan = ReefDungeon.plan(site);
        final double fall = angle(plan.falls.get(count - 1)), from = fall + Math.PI + side * 0.45;
        final int s = ReefDungeon.SURFACE, high = ReefDungeon.WATER[count - 1], low = ReefDungeon.WATER[count];
        final Vec3 temple = site.point(0, low + 6, 0);
        return List.of(
                Cinematic.key(0, around(site, from, 38, s + 18), around(site, fall, 40, s + 27)),
                Cinematic.key(88, around(site, from - side * 0.08, 36, s + 16), around(site, fall, 38, s + 14)),
                Cinematic.key(VALVE_CUT - 1, around(site, from - side * 0.16, 33, s + 14), around(site, fall, 22, high - 2)),
                Cinematic.key(VALVE_CUT, site.point(35, low + 10, 13), temple),
                Cinematic.key(VALVE_LENGTH, site.point(29, low + 6.5, 4), temple));
    }

    /** In line with the corridor of this wing, its door. */
    private static List<ScenePayload.Key> doorKeys(ReefSite site, int count, int from, int to) {
        final ReefPlan plan = ReefDungeon.plan(site);
        final int low = ReefDungeon.WATER[count];
        double x = 0, z = 0;
        final List<BlockPos> gate = plan.gate("wing" + count);
        for (BlockPos p : gate) {
            x += (p.getX() + 0.5) / gate.size();
            z += (p.getZ() + 0.5) / gate.size();
        }
        // the corridor of wing 2 heads towards +x, the other two towards +z
        final int ix = count == 2 ? -1 : 0, iz = count == 2 ? 0 : -1;
        final Vec3 door = site.point(x - 6 * ix, low + 4.5, z - 6 * iz);
        return List.of(
                Cinematic.key(from, site.point(x + 19 * ix, low + 8, z + 19 * iz), door),
                Cinematic.key(to, site.point(x + 12 * ix, low + 5.5, z + 12 * iz), door));
    }

    /** The gears of a floor of the temple are linked: they turn, and the door of the next wing opens. */
    static void floor(ServerLevel level, ReefSite site, int floor) {
        final Cinematic.Id id = Cinematic.Id.valueOf("REEF_GEARS_" + (floor + 1));
        final List<ServerPlayer> players = others(aroundLake(level, site));
        if (players.isEmpty()) {
            return;
        }
        final ReefTemple.Floor f = ReefTemple.FLOORS[floor];
        final Vec3 wall = site.point(-f.plane(), f.y() + 5, 0);
        final List<ScenePayload.Key> keys = new ArrayList<>(List.of(
                Cinematic.key(0, site.point(f.plane() * 0.5, f.y() + 4.5, -4.5), wall),
                Cinematic.key(GEARS - 1, site.point(f.plane() * 0.5 - 1, f.y() + 4.8, -3.6), wall)));
        keys.addAll(doorKeys(site, floor + 1, GEARS, GEARS_LENGTH));
        if (!Cinematic.open(level, keys.subList(0, 2)) || !Cinematic.open(level, keys.subList(2, 4))) {
            team.useless.therift.TheRift.LOGGER.info("Donjon des recifs : trajet de la camera de l'etage {} bouche, scene sautee", floor + 1);
            return;
        }
        final String wing = "wing" + (floor + 1);
        final ScenePayload scene = new ScenePayload(keys, GEARS_LENGTH, ScenePayload.Entry.FADE, -1, false, GEARS);
        Cinematic.play(players, id, scene, 0);
        // under the black: the door can then change nature without being seen
        cue(level, site, "ready", players, scene, GEARS + 1, () -> ReefWorks.raise(level, site, wing, true));
        cue(level, site, wing, players, scene, GEARS + 31, null);
    }

    private static void valve(ServerLevel level, ReefSite site, int count) {
        final Cinematic.Id id = Cinematic.Id.valueOf("REEF_VALVE_" + count);
        final List<ServerPlayer> players = others(aroundLake(level, site));
        if (players.isEmpty()) {
            return;
        }
        for (int side : new int[]{1, -1}) {
            final List<ScenePayload.Key> keys = valveKeys(site, count, side);
            // two shots: nothing to check between them; the water does not stop the camera, but it drops faster than
            // the camera
            if (Cinematic.open(level, keys.subList(0, 3)) && Cinematic.open(level, keys.subList(3, 5))) {
                final ScenePayload scene = new ScenePayload(keys, VALVE_LENGTH, ScenePayload.Entry.FADE, -1, false, VALVE_CUT);
                Cinematic.play(players, id, scene, 0);
                cue(level, site, WATER, players, scene, 8, null);
                return;
            }
        }
        team.useless.therift.TheRift.LOGGER.info("Donjon des recifs : trajet de la camera de la vanne {} bouche, scene sautee", count);
    }

    private static Cinematic.Id wakeId(boolean deep) {
        return deep ? Cinematic.Id.DEEP_HERMIT : Cinematic.Id.HERMIT;
    }

    private static List<ServerPlayer> inside(ServerLevel level, ReefSite site, boolean deep) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && site.equals(ReefArena.site(level, p.blockPosition(), deep))).toList();
    }

    private static List<ServerPlayer> free(List<ServerPlayer> players, Cinematic.Id id) {
        return players.stream().anyMatch(RiftVoice::listening) || !Cinematic.wanted(players, id) ? List.of() : players;
    }

    /** A great valve has just closed; at the fourth, the bottom is seen uncovering and the arena door opening. */
    static void lake(ServerLevel level, ReefSite site, @Nullable ServerPlayer player, int count) {
        final Vec3 middle = site.point(0, ReefDungeon.WATER[count - 1], 0);
        level.playSound(null, middle.x, middle.y, middle.z, SoundContent.LAKE_DRAIN.get(), SoundSource.BLOCKS, 6f, 0.8f);
        if (count < 4) {
            valve(level, site, count);
            return;
        }
        final List<ServerPlayer> players = others(aroundLake(level, site));
        if (players.isEmpty()) {
            return;
        }
        final Vec3 door = site.point(19, ReefDungeon.FLOOR + 5, 0);
        final List<ScenePayload.Key> keys = List.of(
                Cinematic.key(0, site.point(-16, 78, 38), site.point(6, 50, 10)),
                Cinematic.key(70, site.point(6, 66, 39), site.point(12, 48, 8)),
                Cinematic.key(130, site.point(33, 52, 20), door),
                Cinematic.key(LAKE_LENGTH, site.point(37, 47.5, 6), door));
        if (!Cinematic.open(level, keys)) {
            team.useless.therift.TheRift.LOGGER.info("Donjon des recifs : trajet de la camera du lac bouche, scene sautee");
            return;
        }
        final ScenePayload scene = new ScenePayload(keys, LAKE_LENGTH);
        Cinematic.play(players, Cinematic.Id.REEF_LAKE, scene, 0);
        cue(level, site, WATER, players, scene, 10, null);
    }

    /** Everything is linked: the great wheel starts, the arena empties, the great back door opens. */
    static void wheel(ServerLevel level, ReefSite site) {
        final List<ServerPlayer> players = others(aroundLake(level, site));
        if (players.isEmpty()) {
            return;
        }
        final BlockPos w = ReefTemple.WHEEL, arena = BlockPos.containing(ReefArena.center(site, false));
        final Vec3 hub = site.point(w.getX() + 1, w.getY() - 1, w.getZ()), gate = site.point(33, ReefDungeon.FLOOR + 5, 33), floor = ReefArena.center(site, false);
        final int y = ReefDungeon.AY;
        final ScenePayload turning = new ScenePayload(List.of(
                Cinematic.key(0, site.point(21, w.getY() + 1, 24), hub),
                Cinematic.key(WHEEL_LENGTH, site.point(16, w.getY() - 3.5, 25), hub)), WHEEL_LENGTH, ScenePayload.Entry.FADE, -1, false).followed();
        final ScenePayload drain = new ScenePayload(List.of(
                Cinematic.key(0, site.point(ReefDungeon.AX - 13, y + 29, ReefDungeon.AZ - 13), floor.add(3, 6, 3)),
                Cinematic.key(70, site.point(ReefDungeon.AX - 15, y + 24, ReefDungeon.AZ - 12), floor.add(1, 2, 1)),
                Cinematic.key(DRAIN_LENGTH, site.point(ReefDungeon.AX - 18, y + 13, ReefDungeon.AZ - 11), floor.add(0, 1, 0))), DRAIN_LENGTH, ScenePayload.Entry.CUT, -1, false, 0).followed();
        final ScenePayload door = new ScenePayload(List.of(
                Cinematic.key(0, site.point(14, 53, 34), gate),
                Cinematic.key(DOOR_LENGTH, site.point(18, 47.5, 27), gate)), DOOR_LENGTH, ScenePayload.Entry.CUT, -1, false, 0);
        if (!Cinematic.open(level, turning.keys()) || !Cinematic.open(level, door.keys())) {
            team.useless.therift.TheRift.LOGGER.info("Donjon des recifs : trajet de la camera de la grande roue bouche, scene sautee");
            return;
        }
        final boolean seen = players.stream().allMatch(p -> SceneView.reaches(p, arena));
        Cinematic.play(players, Cinematic.Id.REEF_BELL, turning, seen ? List.of(drain, door) : List.of(door));
        cue(level, site, WHEEL, players, turning, 14, null);
        if (seen) {
            ReefArena.film(site, level, 2 * (WHEEL_LENGTH + DRAIN_LENGTH));
            cue(level, site, ARENA, players, drain, 12, null);
        }
        cue(level, site, "ready", players, door, 2, () -> ReefWorks.raise(level, site, ReefDungeon.BOTTOM, true));
        cue(level, site, ReefDungeon.BOTTOM, players, door, 34, null);
    }

    /** The voice is still speaking to a player in the arena: it sleeps until then. */
    public static boolean waits(ServerLevel level, HermitBoss boss, boolean deep) {
        final ReefSite site = ReefArena.site(level, boss.blockPosition(), deep);
        final List<ServerPlayer> players = site == null ? List.of() : inside(level, site, deep);
        return players.stream().anyMatch(RiftVoice::listening) && Cinematic.wanted(players, wakeId(deep));
    }

    /** Starts the filmed awakening; returns the ticks before it moves, 0 if there is no scene. */
    public static int wake(ServerLevel level, HermitBoss boss, boolean deep) {
        final ReefSite site = ReefArena.site(level, boss.blockPosition(), deep);
        final List<ServerPlayer> players = site == null ? List.of() : free(inside(level, site, deep), wakeId(deep));
        if (players.isEmpty()) {
            return 0;
        }
        final Vec3 c = boss.position(), chest = c.add(0, deep ? 5 : 3, 0);
        final double k = deep ? 1.5 : 1;
        List<ScenePayload.Key> keys = List.of();
        int before = 0;
        // from the front, otherwise slightly to the side: no wall on the way, no column in front of it
        for (int i = 0; i < 24; i++) {
            final int s = i % 2 == 0 ? 1 : -1;
            final Vec3 front = Vec3.directionFromRotation(0, boss.getYRot() + s * (i / 2) * 7), side = new Vec3(-front.z, 0, front.x);
            keys = List.of(
                    Cinematic.key(0, c.add(front.scale(20 * k)).add(side.scale(6 * s)).add(0, 1.4, 0), c.add(0, 3 * k, 0)),
                    Cinematic.key(WAKES, c.add(front.scale(15 * k)).add(side.scale(6 * s)).add(0, 1.4, 0), c.add(0, 3 * k, 0)),
                    Cinematic.key(WAKES + 55, c.add(front.scale(12 * k)).add(side.scale(3 * s)).add(0, 1.6, 0), c.add(0, 4 * k, 0)),
                    Cinematic.key(WAKE_LENGTH, c.add(front.scale(12.5 * k)).add(side.scale(s)).add(0, 2, 0), c.add(0, 3.6 * k, 0)));
            if (Cinematic.open(level, keys) && keys.stream().allMatch(key -> clear(level, key.at(), chest, 2.5))) {
                if (!deep) {
                    final List<ScenePayload.Key> whole = hall(level, c, front, side.scale(s), keys);
                    before = whole.size() > keys.size() ? HALL : 0;
                    keys = whole;
                }
                break;
            }
        }
        Cinematic.play(players, wakeId(deep), new ScenePayload(keys, WAKE_LENGTH + before), 0);
        return WAKES + before;
    }

    /** The first has always slept in the middle of its room: the room is seen first, and what looks like a temple. */
    private static List<ScenePayload.Key> hall(ServerLevel level, Vec3 c, Vec3 front, Vec3 side, List<ScenePayload.Key> then) {
        final Vec3 roof = c.add(0, 9, 0);
        for (int i = 0; i < 45; i++) {
            final double wide = 16 - 4 * (i % 5), high = 14 + 3 * (i / 5 % 3), near = 20 - 2 * (i / 15);
            final List<ScenePayload.Key> whole = new ArrayList<>(List.of(
                    Cinematic.key(0, c.add(front.scale(28)).add(side.scale(wide)).add(0, high, 0), c.add(0, 7, 0)),
                    Cinematic.key(HALL - 20, c.add(front.scale(near)).add(side.scale(wide / 4 + 4)).add(0, high - 5, 0), c.add(0, 5, 0))));
            then.forEach(key -> whole.add(Cinematic.key(key.tick() + HALL, key.at(), key.look())));
            if (Cinematic.open(level, whole) && clear(level, whole.getFirst().at(), roof, 2) && clear(level, whole.get(1).at(), roof, 2)) {
                return whole;
            }
        }
        return then;
    }

    /** Nothing between the camera and it, over {@code wide} blocks on each side. */
    private static boolean clear(ServerLevel level, Vec3 from, Vec3 to, double wide) {
        final Vec3 way = to.subtract(from), side = new Vec3(-way.z, 0, way.x).normalize().scale(wide);
        return Cinematic.open(level, from, to) && Cinematic.open(level, from, to.add(side)) && Cinematic.open(level, from, to.subtract(side));
    }

    /** No great bell, much wider than its block, in front of the camera. */
    private static boolean awayFromBells(ReefSite site, Vec3 from, Vec3 to) {
        for (int i = 0; i < ReefDungeon.BELLS.length; i++) {
            final Vec3 bell = ReefArena.bell(site, i), way = to.subtract(from).multiply(1, 0, 1), off = bell.subtract(from).multiply(1, 0, 1);
            final double along = Math.clamp(off.dot(way) / way.lengthSqr(), 0, 1);
            if (off.subtract(way.scale(along)).length() < 6) {
                return false;
            }
        }
        return true;
    }

    /** Length of the awakening, fight suspended. */
    public static int busy(boolean deep) {
        return WAKE_LENGTH - WAKES;
    }

    /** Bottom of the middle of a grate. */
    private static BlockPos middle(List<BlockPos> gate) {
        int x = 0, y = Integer.MAX_VALUE, z = 0;
        for (BlockPos p : gate) {
            x += p.getX();
            y = Math.min(y, p.getY());
            z += p.getZ();
        }
        return new BlockPos(Math.round((float) x / gate.size()), y + 1, Math.round((float) z / gate.size()));
    }

    /** A Hermit has just fallen: its body, then the place to go. */
    static void victory(ServerLevel level, ReefSite site, HermitBoss boss, boolean deep) {
        final Cinematic.Id id = deep ? Cinematic.Id.DEEP_VICTORY : Cinematic.Id.HERMIT_VICTORY;
        final List<ServerPlayer> players = free(inside(level, site, deep), id);
        final BlockPos goal = site.toWorld(deep ? middle(ReefDungeon.plan(site).gate(ReefDungeon.PEARLS)) : ReefDungeon.gong());
        if (players.isEmpty()) {
            after(level, site, deep, 40);
            return;
        }
        final Vec3 body = boss.position(), chest = body.add(0, deep ? 5 : 3, 0);
        final double far = deep ? 19 : 12;
        // the body of the first disappears a little before
        final int end = deep ? BODY : 86;
        Vec3 a = null, b = null;
        for (int i = 0; i < 32 && a == null; i++) {
            final double turn = Math.toRadians(boss.getYRot() + 90) + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 16;
            final Vec3 way = new Vec3(Math.cos(turn), 0, Math.sin(turn));
            final Vec3 from = body.add(way.scale(far)).add(0, 1.6, 0), back = body.add(way.scale(far + 4)).add(0, 4, 0);
            if (Cinematic.open(level, from, back) && clear(level, from, chest, 2) && (!deep || awayFromBells(site, from, body))) {
                a = from;
                b = back;
            }
        }
        if (a == null) {
            a = body.add(0, far, far);
            b = a;
        }
        final List<ScenePayload.Key> keys = new ArrayList<>(List.of(Cinematic.key(0, a, chest), Cinematic.key(end - 1, b, chest)));
        final ScenePayload body0 = new ScenePayload(List.copyOf(keys), end, ScenePayload.Entry.CUT, -1, false);
        final List<ServerPlayer> seeing = players.stream().filter(p -> SceneView.reaches(p, goal)).toList();
        final List<ServerPlayer> near = players.stream().filter(p -> !seeing.contains(p)).toList();
        if (!near.isEmpty()) {
            Cinematic.play(near, id, body0, 0);
        }
        if (!seeing.isEmpty()) {
            final Vec3 at = Vec3.atCenterOf(goal);
            if (deep) {
                // straight in front of the door, looking into the garden
                final Vec3 in = ReefArena.center(site, true).subtract(at).multiply(1, 0, 1).normalize(), garden = at.subtract(in.scale(14)).add(0, 2, 0);
                keys.add(Cinematic.key(BODY, at.add(in.scale(10)).add(0, 1.5, 0), garden));
                keys.add(Cinematic.key(PEARLS_LENGTH, at.add(in.scale(2)).add(0, 1.4, 0), garden));
                final ScenePayload scene = new ScenePayload(keys, PEARLS_LENGTH, ScenePayload.Entry.CUT, -1, false, BODY);
                Cinematic.play(seeing, id, scene, 0);
                cue(level, site, ReefDungeon.PEARLS, seeing, scene, BODY + 20, null);
            } else {
                // the lake returns around the glass passage, which leads to the temple
                final Vec3 walk = site.point(35, ReefDungeon.FLOOR + 5, 10);
                final ScenePayload lake = new ScenePayload(List.of(
                        Cinematic.key(0, site.point(27, ReefDungeon.FLOOR + 17, -21), walk),
                        Cinematic.key(RETURN_LENGTH, site.point(24, ReefDungeon.FLOOR + 25, -26), site.point(30, ReefDungeon.FLOOR + 8, 6))),
                        RETURN_LENGTH, ScenePayload.Entry.CUT, -1, false, 0).followed();
                // the gong faces +x
                final BlockPos g = ReefDungeon.gong();
                final ScenePayload last = new ScenePayload(List.of(
                        Cinematic.key(0, site.point(g.getX() + 13, g.getY() + 1.5, g.getZ() + 1.4), at),
                        Cinematic.key(60, site.point(g.getX() + 7, g.getY() + 0.6, g.getZ() + 0.7), at),
                        Cinematic.key(GONG_SHOT, site.point(g.getX() + 6, g.getY() + 0.5, g.getZ() + 0.4), at.add(0, -0.5, 0))),
                        GONG_SHOT, ScenePayload.Entry.CUT, -1, false, 0);
                // beaten without having emptied the lake: there is no return of the water to show
                final boolean empty = ReefData.get(level).of(site).water < ReefDungeon.WATER[3];
                Cinematic.play(seeing, id, body0.followed(), empty ? List.of(lake, last) : List.of(last));
                if (empty) {
                    cue(level, site, WATER, seeing, lake, RETURNS, null);
                }
                cue(level, site, "gong", seeing, last, 45, () -> rings(level, site));
                return;
            }
        }
        after(level, site, deep, BODY + 50);
    }

    /** The gong rings by itself once, so that players know where to go. */
    private static void after(ServerLevel level, ReefSite site, boolean deep, int ticks) {
        Cinematic.later(level, ticks, () -> {
            if (!deep) {
                rings(level, site);
            }
            ReefWorks.refresh(level, site);
        });
    }

    private static void rings(ServerLevel level, ReefSite site) {
        final BlockPos gong = site.toWorld(ReefDungeon.gong());
        level.playSound(null, gong, SoundContent.REEF_GONG.get(), SoundSource.BLOCKS, 10f, 0.8f);
        final Vec3 at = Vec3.atCenterOf(gong);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 40, 0.8, 0.8, 0.8, 0.05);
    }

    /**
     * First strike of the gong after the victory: a bell answers under the ground, the slab opens. False if there is no
     * scene.
     */
    static boolean gong(ServerLevel level, ReefSite site) {
        final Vec3 at = Vec3.atCenterOf(site.toWorld(ReefDungeon.gong()));
        final List<ServerPlayer> players = others(level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().closerThan(at, 40)).toList());
        final int f = ReefDungeon.FLOOR;
        final List<ScenePayload.Key> keys = List.of(
                Cinematic.key(0, site.point(1.5, f + 5.2, 1.3), at),
                Cinematic.key(ANSWER, site.point(-0.5, f + 4.8, 0.8), at.add(0, -0.3, 0)),
                Cinematic.key(SLAB_AT - 6, site.point(2.5, f + 6, -1.5), site.point(0, f + 1, -9.5)),
                Cinematic.key(SLAB_AT + 24, site.point(1.5, f + 5.8, -3.5), site.point(0, f - 1, -10)),
                Cinematic.key(SLAB_LENGTH, site.point(0, f + 3.5, -6.5), site.point(0, f - 9, -11.5)));
        if (players.isEmpty() || !Cinematic.open(level, keys)) {
            return false;
        }
        final ScenePayload scene = new ScenePayload(keys, SLAB_LENGTH);
        Cinematic.play(players, Cinematic.Id.REEF_GONG, scene, 0);
        final Vec3 below = site.point(0, f - 12, -4);
        cue(level, site, "answer", players, scene, ANSWER, () -> level.playSound(null, below.x, below.y, below.z, SoundContent.TIDE_BELL.get(), SoundSource.BLOCKS, 8f, 0.5f));
        cue(level, site, ReefDungeon.SLAB, players, scene, SLAB_AT, null);
        return true;
    }

    /** Puts the lake and its waterfalls back as after {@code valves} valves. */
    private static void rewind(ReefData.State s, int valves) {
        s.valves = (1 << valves) - 1;
        s.defeated = s.slab = s.deepDefeated = false;
        s.floors = 0;
        java.util.Arrays.fill(s.cogs, 0);
        for (int t = 0; t < valves; t++) {
            ReefTemple.complete(s, t);
        }
        s.arena = s.arena == 0 ? -1 : s.arena;
        for (int i = 0; i < s.fade.length; i++) {
            s.fade[i] = i < valves ? 2000 : 0;
        }
    }

    /** Waits for the lake to be at its level (30 s at most from the bottom). */
    private static void still(ServerLevel level, ReefData.State s, int tries, Runnable then) {
        Cinematic.later(level, 20, () -> {
            if (ReefWorks.flowing(s) && tries > 0) {
                still(level, s, tries - 1, then);
            } else {
                then.run();
            }
        });
    }

    /** Debug, {@code /rift scene}: forgets the scene and places the player; the fight starts from scratch. */
    public static void replay(ServerLevel level, ReefSite site, ServerPlayer player, Cinematic.Id id) {
        final boolean deep = id == Cinematic.Id.DEEP_HERMIT || id == Cinematic.Id.DEEP_VICTORY, wins = id == Cinematic.Id.HERMIT_VICTORY || id == Cinematic.Id.DEEP_VICTORY;
        final ReefData data = ReefData.get(level);
        final ReefData.State s = data.of(site);
        level.players().forEach(p -> {
            Cinematic.mark(p, id, false);
            if (wins) {
                Cinematic.mark(p, wakeId(deep), true);
            }
        });
        player.stopRiding();
        CUES.clear();
        if (id == Cinematic.Id.REEF_GONG) {
            s.valves = 15;
            s.defeated = true;
            s.slab = s.deepDefeated = false;
            data.setDirty();
            ReefWorks.refresh(level, site);
            final Vec3 to = site.point(-3, ReefDungeon.FLOOR + 1, 3);
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), 0);
            Cinematic.later(level, 60, () -> ReefWorks.gong(level, site, s, site.toWorld(ReefDungeon.gong())));
            return;
        }
        if (id == Cinematic.Id.REEF_DISCOVERY || id.name().startsWith("REEF_VALVE")) {
            final int count = id == Cinematic.Id.REEF_DISCOVERY ? 0 : id.name().charAt(11) - '0';
            rewind(s, Math.max(0, count - 1));
            data.setDirty();
            // the discovery also waits for the lake level; for a valve, it must not go first
            Cinematic.mark(player, Cinematic.Id.REEF_DISCOVERY, count > 0);
            final Vec3 to = site.point(0, ReefDungeon.SURFACE + 1, -ReefDungeon.R - 4);
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), 30);
            if (count > 0) {
                still(level, s, 40, () -> Cinematic.later(level, 40, () -> ReefWorks.closeGreatValve(level, site, count - 1, player)));
            }
            return;
        }
        if (id == Cinematic.Id.REEF_BELL || id.name().startsWith("REEF_GEARS")) {
            final int floor = id == Cinematic.Id.REEF_BELL ? 3 : id.name().charAt(11) - '1';
            rewind(s, floor + 1);
            s.floors = (1 << floor) - 1;
            s.cogs[floor] = 0;
            data.setDirty();
            ReefWorks.refresh(level, site);
            final Vec3 to = site.point(-2, ReefTemple.FLOORS[floor].y(), floor == 3 ? 5 : 0);
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), 0);
            still(level, s, 60, () -> Cinematic.later(level, 40, () -> ReefTemple.solve(level, site, s, floor)));
            return;
        }
        if (id == Cinematic.Id.REEF_LAKE) {
            rewind(s, 3);
            s.water = Math.min(s.water, ReefDungeon.WATER[3]);
            data.setDirty();
            final Vec3 to = site.point(0, ReefDungeon.SURFACE + 1, -ReefDungeon.R - 4);
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), 30);
            Cinematic.later(level, 60, () -> ReefWorks.closeGreatValve(level, site, 3, player));
            return;
        }
        skip(level, site, deep);
        final Vec3 center = ReefArena.center(site, deep), door = ReefArena.door(site, deep);
        final Vec3 to = center.add(door.subtract(center).multiply(1, 0, 1).normalize().scale(28));
        player.teleportTo(level, to.x, to.y, to.z, (float) Math.toDegrees(Math.atan2(center.z - to.z, center.x - to.x)) - 90, 0);
        Cinematic.later(level, 40, () -> {
            ReefArena.forget(level, site);
            Cinematic.later(level, 2, () -> {
                final HermitBoss boss = ReefArena.prepare(level, site, deep);
                if (boss != null && wins) {
                    Cinematic.later(level, 5, boss::kill);
                } else if (boss != null) {
                    boss.start();
                }
            });
        });
    }

    /** Debug: everything before this fight is done, and this fight is to be done again. */
    public static void skip(ServerLevel level, ReefSite site, boolean deep) {
        final ReefData data = ReefData.get(level);
        final ReefData.State s = data.of(site);
        s.valves = 15;
        for (int t = 0; t < 4; t++) {
            ReefTemple.complete(s, t);
        }
        ReefArena.dry(level, site, s);
        s.defeated = deep;
        s.slab = deep;
        s.deepDefeated = false;
        data.setDirty();
        ReefArena.forget(level, site);
        ReefWorks.refresh(level, site);
    }
}
