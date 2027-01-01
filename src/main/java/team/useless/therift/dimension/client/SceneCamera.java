package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.network.ScenePayload;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Cinematic: fade to black, the camera follows a path given by the server ({@link ScenePayload}), black bars and hidden interface, then back
 * to the player, frozen meanwhile ({@link SceneHold}). Only the camera moves ({@code mixin/CameraMixin}): the player stays in control of
 * their body as far as the server knows, otherwise they would be kicked for flying if caught in mid-jump.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class SceneCamera {
    /** Fade, and black kept afterwards while the distant scenery is drawn (ticks). */
    private static final int FADE = 8, BLACK = 10;
    /** Black kept after a change of place, while the new scenery is drawn (ticks). */
    private static final int CUT_BLACK = 14;
    /** Chunks that must be there around the camera, then around the player on return. */
    private static final int DECOR = 6, HOME = 4;
    /**
     * Extra black kept at the start, at the change of place and on return, as long as the scenery is not ready (ticks, at
     * most).
     */
    private static final int WAIT = 40;
    /**
     * The same at the change of place, where the scene stops: nothing is lost by waiting (ticks, at most; less than {@code SceneView.PAUSE}).
     */
    private static final int PLACE = 70;
    /**
     * The new shot is very close to the previous one ({@link #CLOSE} blocks): its terrain is already there, a longer black is more bother than use
     * (ticks).
     */
    private static final int BESIDE = 24, CLOSE = 96;
    /**
     * Consecutive frames where everything must be drawn, and minimum ticks at the change of place: the scenery is discovered step by
     * step.
     */
    private static final int STEADY = 4, CALM = 5;
    private static long calm;
    /** Field of view, the same for everyone; height of the black bars, as a share of the screen. */
    private static final double FOV = 70;
    private static final float BARS = 0.11f;

    /** View of the camera at this instant. */
    public record View(Vec3 at, float yaw, float pitch) {
    }

    @Nullable
    private static ScenePayload scene;
    private static ClientLevel level;
    private static int age;
    /**
     * World time at the start of the scene: below 2 frames per second the client skips ticks of it, the server does
     * not.
     */
    private static long origin;
    /** Gap with the world time from which the scene realigns (ticks). */
    private static final int DRIFT = 5;
    /**
     * Moment of the path shown on the previous frame, game time at that frame, average frame duration and duration of the last one
     * (ticks).
     */
    private static float shown, clock, frame, last;
    /** Beyond this frame duration, the PC is slow; delay the camera then never exceeds for long (ticks). */
    private static final float SLOW = 2, LATE = 3;
    private static long lastNano;
    /** Keyframes followed now; the scene has changed place; the player has skipped it, it no longer changes place. */
    private static List<ScenePayload.Key> path = List.of();
    private static boolean moved, leaving;
    /** Moment when the black of the change of place lifts, -1 before; ticks spent in the final black; the player's scenery is back. */
    private static float lifted;
    private static int waited;
    private static boolean home;
    /**
     * Moment when the opening black lifts, -1 before; the terrain followed the camera far from the player, theirs will have to be
     * waited for on return.
     */
    private static float opened;
    private static boolean strayed;
    /** The server knows the scene is stopped. */
    private static boolean told;
    /** Complete chunks around the camera, in rings; -1 outside a cinematic. */
    private static int whole = -1;
    /** Chunks around the camera that have been drawn at least once since they were received; empty at the start of a scene. */
    private static LongSet drawn = new LongOpenHashSet();
    /** Ticks since the end of the last scene. */
    private static int since = Integer.MAX_VALUE;
    /** World time at which the black of the change of place started to last longer than planned; -1: not yet. */
    private static long stalled;
    /** Consecutive frames where the scenery was ready. */
    private static int steady;
    /** Centre of the chunks sent by the server, in chunks. */
    private static int centerX, centerZ;
    private static boolean centered;
    /** End of a scene that has a sequel: ticks spent in the black waiting for it; -1: not yet. */
    private static int asked = -1;
    /** Scene waiting for the end of the vortex. */
    @Nullable
    private static ScenePayload pending;

    private SceneCamera() {
    }

    /** {@link SceneHold#keepsEscape}, for {@code mixin/MinecraftPauseMixin}. */
    public static boolean keepsEscape() {
        return SceneHold.keepsEscape();
    }

    public static void receive(ScenePayload payload) {
        if (payload.entry() == ScenePayload.Entry.VORTEX) {
            pending = payload;
        } else {
            start(payload, 0);
        }
    }

    /** The vortex opens onto the arrival: the scene takes the place of the player's eyes under the white flash. */
    private static void startPending(Minecraft mc) {
        if (pending == null || mc.level == null || RiftPassage.hides()) {
            return;
        }
        final ScenePayload next = pending;
        final long late = next.start() < 0 ? 0 : Math.max(0, mc.level.getGameTime() - next.start());
        pending = null;
        if (late > next.length() / 2 || SceneHold.active() || mc.player == null || !mc.player.isAlive()) {
            // loading took too long: there is nothing left to see, the player gets control back at once
            if (!SceneHold.active()) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new team.useless.therift.dimension.network.SceneOverPayload());
            }
            return;
        }
        start(next, (int) late);
    }

    /** A scene is about to take the place of the player's eyes: the vortex must cover the screen until then. */
    static boolean waiting() {
        return pending != null;
    }

    /** The vortex covers the screen: the current scene stops dead. */
    static void cut() {
        pending = null;
        stop();
    }

    private static void start(ScenePayload payload, int from) {
        final Minecraft mc = Minecraft.getInstance();
        final boolean follows = scene != null && asked >= 0;
        if (payload.keys().isEmpty() || mc.level == null || SceneHold.active() && !follows) {
            return;
        }
        asked = -1;
        scene = payload;
        level = mc.level;
        whole = -1;
        drawn = new LongOpenHashSet();
        age = from;
        origin = mc.level.getGameTime() - from;
        shown = clock = frame = last = 0;
        lastNano = 0;
        moved = leaving = home = false;
        lifted = -1;
        opened = sharp() ? 0 : -1;
        strayed = told = false;
        stalled = -1;
        waited = steady = 0;
        path = payload.cut() < 0 ? payload.keys() : payload.keys().stream().filter(k -> k.tick() < payload.cut()).toList();
        if (follows) {
            SceneHold.resume(SceneCamera::leave);
            return;
        }
        SceneHold.begin(SceneCamera::leave, payload.aboard());
        RiftPassage.uncover();
    }

    /** Fade-out, right away. */
    private static void leave() {
        leaving = true;
        opened = Math.max(opened, 0);
        steady = 0;
        age = Math.max(age, scene.length() - FADE);
    }

    private static boolean away() {
        return scene != null && (age >= FADE || sharp()) && age < scene.length();
    }

    /** A scene's camera is showing a place: the storm must not hide it ({@link RiftStormClient#felt}). */
    static boolean shows() {
        return away();
    }

    /** Without a fade in. */
    private static boolean sharp() {
        return scene.entry() != ScenePayload.Entry.FADE;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        startPending(mc);
        if (scene == null && since < Integer.MAX_VALUE) {
            since++;
        }
        if (scene == null || mc.isPaused()) {
            return;
        }
        strayed |= scene.cut() >= 0 || mc.player != null && centered && !near(mc);
        whole = around(mc);
        final int before = age++;
        final long due = mc.level.getGameTime() - origin;
        if (due > age + DRIFT) {
            age = (int) Math.min(due, scene.length() + FADE);
        }
        if (age > scene.cut() + CUT_BLACK && lifted < 0 && waitsForPlace(mc)) {
            // the scene waits for the scenery under the black: the second place stays visible as long as on a fast PC
            if (stalled < 0) {
                stalled = mc.level.getGameTime();
                tell(true);
            }
            age = scene.cut() + CUT_BLACK;
            origin = mc.level.getGameTime() - age;
            if (mc.level.getGameTime() - stalled >= patience()) {
                lifted = age;
            }
        }
        if (told && (lifted >= 0 || leaving)) {
            tell(false);
        }
        if (scene.more() && !leaving && !home && age >= scene.length()) {
            // full black until the sequel, which the server sends
            if (asked < 0) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new team.useless.therift.dimension.network.SceneOverPayload());
            }
            if (asked++ < 2 * WAIT) {
                asked = Math.max(asked, 0);
                age = scene.length();
                origin = mc.level.getGameTime() - age;
                return;
            }
            asked = -1;
            home = true;
            age = scene.length() + 1;
        }
        if (strayed && !home && age >= scene.length()) {
            // back to the player: full black until their scenery has returned
            if (before < scene.length()) {
                steady = 0;
            }
            if (waited++ < WAIT && (steady < STEADY || waited <= 4)) {
                age = scene.length();
            } else {
                home = true;
                age = scene.length() + 1;
            }
            origin = mc.level.getGameTime() - age;
        }
        if (before < scene.length() - FADE && age >= scene.length() - FADE) {
            SceneHold.closing();
        }
        if (age >= scene.length() + FADE || mc.level != level || mc.player == null || !mc.player.isAlive()) {
            stop();
        }
    }

    /**
     * The scene's time may stop at its change of place: there is something to see afterwards, and the server does nothing at a fixed time in
     * it ({@link ScenePayload#timed}).
     */
    private static boolean waitsForPlace(Minecraft mc) {
        return scene.cut() >= 0 && !scene.timed() && !leaving && scene.length() - scene.cut() - CUT_BLACK > 2 * FADE && mc.player != null;
    }

    /** Ticks to wait at most under the black of the change of place. */
    private static int patience() {
        ScenePayload.Key before = null, after = null;
        for (ScenePayload.Key key : scene.keys()) {
            if (key.tick() < scene.cut()) {
                before = key;
            } else if (after == null) {
                after = key;
            }
        }
        return before != null && after != null && before.at().distanceTo(after.at()) < CLOSE ? BESIDE : PLACE;
    }

    /** The received terrain is centred on the player, give or take one chunk. */
    private static boolean near(Minecraft mc) {
        return Math.abs(centerX - mc.player.chunkPosition().x) <= 1 && Math.abs(centerZ - mc.player.chunkPosition().z) <= 1;
    }

    /** The server stops or resumes the scene with us: the terrain must leave and come back at the right moment. */
    private static void tell(boolean paused) {
        told = paused;
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new team.useless.therift.dimension.network.ScenePausePayload(paused));
    }

    /** Rings of chunks received and drawn all around the camera, up to the render distance; -1 if the view is the player's. */
    private static int around(Minecraft mc) {
        if (!away()) {
            return -1;
        }
        final ChunkPos at = new ChunkPos(mc.gameRenderer.getMainCamera().getBlockPosition());
        final int view = mc.options.getEffectiveRenderDistance();
        remember(mc, at, view);
        for (int r = 0; r <= view; r++) {
            for (int i = -r; i <= r; i++) {
                if (undrawn(mc, at, i, -r, view) || undrawn(mc, at, i, r, view) || undrawn(mc, at, -r, i, view) || undrawn(mc, at, r, i, view)) {
                    return r;
                }
            }
        }
        return view + 1;
    }

    /**
     * Received does not mean drawn: the distant terrain must stay underneath until then, otherwise it gets holes around the camera. But once
     * drawn, a chunk stays drawn: a flame or lamp that changes causes a bit of terrain to be redrawn at any moment, and the whole scenery
     * flickered (the team, 28 December 2026). No delay, and those present at the start of a scene do not count automatically: a chunk taken as drawn
     * too early leaves a hole, whereas the distant terrain never shows in front of Minecraft's.
     */
    private static void remember(Minecraft mc, ChunkPos at, int view) {
        final LongSet now = new LongOpenHashSet();
        for (int i = -view; i <= view; i++) {
            for (int j = -view; j <= view; j++) {
                final int x = at.x + i, z = at.z + j;
                if (!mc.level.getChunkSource().hasChunk(x, z)) {
                    continue;
                }
                final long key = ChunkPos.asLong(x, z);
                if (drawn.contains(key) || ground(mc, x, z)) {
                    now.add(key);
                }
            }
        }
        drawn = now;
    }

    /** Minecraft does not draw what the camera does not see: a chunk out of view is not late. */
    private static boolean inSight(Minecraft mc, int x, int z) {
        return mc.levelRenderer.getFrustum().isVisible(new AABB(x * 16 - 8, mc.level.getMinBuildHeight(), z * 16 - 8, x * 16 + 24, mc.level.getMaxBuildHeight(), z * 16 + 24));
    }

    /** The top of its terrain is drawn, in the middle and near the corners. */
    private static boolean ground(Minecraft mc, int x, int z) {
        for (int k = 0; k < 5; k++) {
            final int px = x * 16 + (k == 4 ? 8 : k % 2 * 13 + 1), pz = z * 16 + (k == 4 ? 8 : k / 2 * 13 + 1);
            final int y = mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, px, pz) - 1;
            if (y >= mc.level.getMinBuildHeight() && !mc.levelRenderer.isSectionCompiled(new BlockPos(px, y, pz))) {
                return false;
            }
        }
        return true;
    }

    private static boolean undrawn(Minecraft mc, ChunkPos at, int i, int j, int view) {
        final int x = at.x + i, z = at.z + j;
        return ChunkTrackingView.isInViewDistance(0, 0, view, i, j) && !drawn.contains(ChunkPos.asLong(x, z))
                && (!mc.level.getChunkSource().hasChunk(x, z) || inSight(mc, x, z));
    }

    /**
     * A cinematic is playing, or has just ended: the camera jumped from one place to another ({@code
     * compat/DimensionDistantHorizons}).
     */
    public static boolean recent() {
        return scene != null || since < 60;
    }

    /** The corners, beyond the render distance, are never sent. */
    private static boolean missing(Minecraft mc, int x, int z, int i, int j, int view) {
        return ChunkTrackingView.isInViewDistance(0, 0, view, i, j) && !mc.level.getChunkSource().hasChunk(x + i, z + j);
    }

    /**
     * During a cinematic, distance in blocks up to which the terrain is complete around the camera; beyond it, a distant terrain mod must
     * fill the holes ({@code compat/DimensionDistantHorizons}). Negative outside a cinematic.
     */
    public static int whole() {
        return scene == null || whole < 0 ? -1 : Math.max(0, whole - 1) * 16;
    }

    private static void stop() {
        if (scene != null) {
            scene = null;
            level = null;
            since = 0;
            asked = -1;
            SceneHold.end();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        pending = null;
        scene = null;
        level = null;
    }

    /** View to give to Minecraft's camera, or null outside a cinematic. */
    @Nullable
    public static View view(float partial) {
        if (!away()) {
            return null;
        }
        final float passed = elapsed();
        if (scene.cut() >= 0 && !moved && !leaving && age + partial >= scene.cut()) {
            // under the black: the second path starts on time
            moved = true;
            steady = 0;
            path = scene.keys().stream().filter(k -> k.tick() >= scene.cut()).toList();
            shown = clock = age + partial;
        }
        return view(path, Minecraft.getInstance().isPaused() ? shown : advance(age + partial, passed));
    }

    /** Centre received from the server ({@code mixin/ClientChunkCacheMixin}). */
    public static void center(int x, int z) {
        centerX = x;
        centerZ = z;
        centered = true;
    }

    /**
     * Centre of the drawn chunks: the server's, which follows the camera and not the player ({@code rift/SceneView}).
     */
    public static double middleX(double own) {
        return scene == null && pending == null || !centered ? own : centerX * 16 + 8;
    }

    public static double middleZ(double own) {
        return scene == null && pending == null || !centered ? own : centerZ * 16 + 8;
    }

    /** Once per frame, under the black: is the scenery around the camera received and drawn? */
    private static void watch(float time) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        final boolean back = strayed && age >= scene.length(), opening = opened < 0 && away();
        if (!back && !opening && (!moved || leaving || lifted >= 0)) {
            return;
        }
        final BlockPos at = back ? BlockPos.containing(mc.player.getEyePosition()) : mc.gameRenderer.getMainCamera().getBlockPosition();
        final boolean drawn = opening ? shows(mc, at, BlockPos.containing(scene.keys().getFirst().look()), DECOR)
                : back ? shows(mc, at, mc.player.blockPosition().below(), HOME) : ready(mc, at);
        steady = drawn ? steady + 1 : 0;
        if (steady <= 1) {
            calm = mc.level.getGameTime();
        }
        if (opening) {
            // the scene's time goes on: the server plays it at fixed times
            if (steady >= STEADY && time >= FADE + BLACK || time >= FADE + BLACK + WAIT || scene.cut() >= 0 && time >= scene.cut() - FADE) {
                opened = time;
                steady = 0;
            }
        } else if (!back && (steady >= STEADY && mc.level.getGameTime() - calm >= CALM && time >= scene.cut() + CUT_BLACK || time >= scene.cut() + CUT_BLACK + WAIT)) {
            lifted = time;
        }
    }

    /**
     * At the start and on return, the place is usually already drawn: the camera and what it looks at are enough. Waiting until nothing is left to
     * draw, like {@link #ready}, would take the whole delay as soon as the camera moves, and ate into the first shot.
     */
    private static boolean shows(Minecraft mc, BlockPos at, BlockPos seen, int around) {
        return received(mc, at, around) && mc.levelRenderer.isSectionCompiled(at) && mc.levelRenderer.isSectionCompiled(seen);
    }

    /**
     * Everything the camera sees, up to a little behind what it looks at. Not "nothing left to draw": a sinking lake redraws constantly and the
     * black lasted for the whole delay; not only the surroundings: the reef statue, 110 blocks away, was missing (29 December 2026).
     */
    private static boolean ready(Minecraft mc, BlockPos at) {
        final ScenePayload.Key first = path.isEmpty() ? scene.keys().getLast() : path.getFirst();
        final double away = first.at().subtract(first.look()).horizontalDistance();
        // beyond that, a visible piece whose neighbour is not sent is never drawn
        final double range = Math.min(away + (away > 64 ? 32 : 24), (mc.options.getEffectiveRenderDistance() - 2) * 16);
        return received(mc, at, Math.max(DECOR, (int) Math.ceil(range / 16))) && mc.levelRenderer.isSectionCompiled(at)
                && ((SectionWatch) mc.levelRenderer).therift$drawn(first.at(), range);
    }

    private static boolean received(Minecraft mc, BlockPos at, int around) {
        final int reach = Math.min(around, mc.options.getEffectiveRenderDistance() - 2);
        final int x = at.getX() >> 4, z = at.getZ() >> 4;
        for (int i = -reach; i <= reach; i++) {
            for (int j = -reach; j <= reach; j++) {
                if (missing(mc, x, z, i, j, reach)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Time elapsed since the previous frame, in ticks, measured with the fine clock: Minecraft's counts in whole milliseconds. */
    private static float elapsed() {
        final long nano = System.nanoTime();
        final float ticks = lastNano == 0 ? 0 : (nano - lastNano) / 1e6f / level.tickRateManager().millisecondsPerTick();
        lastNano = nano;
        return ticks;
    }

    /**
     * Moment of the path to show. The camera advances on each frame by one average frame duration, so always by the same step, instead of
     * following ticks or a measurement that varies from frame to frame; it realigns with game time by going at most 15% faster or slower. A
     * late frame therefore does not make it jump (the team, 27 December 2026: stutters, then shaking).
     * <p>On a slow PC (two consecutive frames longer than {@link #SLOW} ticks), the average duration takes the right value at once, and a delay
     * of more than {@link #LATE} ticks is caught up quickly: the camera reaches the end with the scene.
     * @param now    game time since the start of the scene, in ticks
     * @param passed time elapsed since the previous frame, in ticks
     */
    static float advance(float now, float passed) {
        if (now == clock) {
            // same frame drawn twice
            return shown;
        }
        clock = now;
        if (frame == 0) {
            // the first two frames, still under the black, give the duration of a frame
            shown = now;
            frame = Math.min(passed, 1);
            return shown;
        }
        final float shorter = Math.min(passed, last), longer = Math.max(passed, last);
        last = passed;
        if (shorter > SLOW && shorter > frame) {
            frame = shorter;
        } else if (frame > SLOW && longer < frame / 2) {
            frame = longer;
        } else {
            frame += (Math.min(passed, frame * 2) - frame) * 0.1f;
        }
        shown += frame * (1 + Mth.clamp((now - shown) * 0.1f, -0.15f, 0.15f));
        if (now - shown > LATE) {
            final float excess = (now - shown - LATE) * (1 - (float) Math.exp(-frame / 6));
            // smooth picture: a gentle acceleration; slow PC: at once
            shown += frame > SLOW ? excess : Math.min(excess, frame * 0.25f);
        }
        // game time stopped or greatly slowed: do not run ahead
        shown = Math.min(shown, now + 3);
        return shown;
    }

    static View view(List<ScenePayload.Key> keys, float time) {
        int i = 0;
        while (i < keys.size() - 2 && time >= keys.get(i + 1).tick()) {
            i++;
        }
        final Vec3 to = along(keys, i, time, ScenePayload.Key::look);
        Vec3 at = along(keys, i, time, ScenePayload.Key::at);
        final Vec3 sight = to.subtract(at);
        final float shake = shake(keys, i, time);
        if (shake > 0) {
            // moves the camera without turning the look
            at = at.add(shake * Mth.sin(time * 0.47f), shake * Mth.sin(time * 0.61f + 1), shake * Mth.sin(time * 0.53f + 2));
        }
        return new View(at, (float) Math.toDegrees(Math.atan2(sight.z, sight.x)) - 90,
                (float) -Math.toDegrees(Math.atan2(sight.y, sight.horizontalDistance())));
    }

    private static float shake(List<ScenePayload.Key> keys, int i, float time) {
        final ScenePayload.Key a = keys.get(i), b = keys.get(Math.min(i + 1, keys.size() - 1));
        return b.tick() <= a.tick() ? b.shake() : Mth.clampedLerp(a.shake(), b.shake(), (time - a.tick()) / (b.tick() - a.tick()));
    }

    /**
     * Point of the path between keyframes {@code i} and {@code i + 1}: a curve passing through each keyframe without a jolt
     * in speed.
     */
    private static Vec3 along(List<ScenePayload.Key> keys, int i, float time, Function<ScenePayload.Key, Vec3> point) {
        final ScenePayload.Key a = keys.get(i), b = keys.get(Math.min(i + 1, keys.size() - 1));
        final double span = b.tick() - a.tick();
        if (span <= 0) {
            return point.apply(b);
        }
        final double t = Mth.clamp((time - a.tick()) / span, 0, 1), t2 = t * t, t3 = t2 * t;
        return point.apply(a).scale(2 * t3 - 3 * t2 + 1).add(point.apply(b).scale(3 * t2 - 2 * t3))
                .add(speed(keys, i, point).scale((t3 - 2 * t2 + t) * span)).add(speed(keys, i + 1, point).scale((t3 - t2) * span));
    }

    /** Speed when passing a keyframe: zero at the start, at the end, before or after a pause and at a U-turn, so it never overshoots. */
    private static Vec3 speed(List<ScenePayload.Key> keys, int i, Function<ScenePayload.Key, Vec3> point) {
        if (i <= 0 || i >= keys.size() - 1) {
            return Vec3.ZERO;
        }
        final ScenePayload.Key a = keys.get(i - 1), b = keys.get(i), c = keys.get(i + 1);
        final Vec3 in = point.apply(b).subtract(point.apply(a)).scale(1.0 / Math.max(1, b.tick() - a.tick()));
        final Vec3 out = point.apply(c).subtract(point.apply(b)).scale(1.0 / Math.max(1, c.tick() - b.tick()));
        return new Vec3(between(in.x, out.x), between(in.y, out.y), between(in.z, out.z));
    }

    private static double between(double in, double out) {
        return in * out <= 0 ? 0 : 2 * in * out / (in + out);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (away()) {
            event.setFOV(FOV);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (away()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        if (away()) {
            event.setCanceled(true);
        }
    }

    /** Banners (advancements, recipes, help) are drawn after the interface: waiting ones come after the scene ({@code mixin/ToastComponentMixin}). */
    public static boolean hidesToasts() {
        return away();
    }

    /** During the path, nothing on screen but the picture. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGui(RenderGuiEvent.Pre event) {
        if (away()) {
            draw(event.getGuiGraphics(), partial(event));
            // the vortex flash is normally drawn after the interface
            RiftPassage.overlay(event.getGuiGraphics(), event.getPartialTick());
            event.setCanceled(true);
        }
    }

    /** The two fades, at the player's position, also cover the interface. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void afterGui(RenderGuiEvent.Post event) {
        if (scene != null && !away()) {
            draw(event.getGuiGraphics(), partial(event));
        }
    }

    private static float partial(RenderGuiEvent event) {
        return Minecraft.getInstance().isPaused() ? 0 : event.getPartialTick().getGameTimeDeltaPartialTick(false);
    }

    /** Black of the screen, from 0 to 1. */
    private static float darkness(float time) {
        final int end = scene.length(), cut = scene.cut();
        final float in = sharp() ? 0 : Mth.clamp(opened < 0 ? time / FADE : 1 - (time - opened) / FADE, 0, 1);
        if (cut >= 0 && !leaving && time > cut - FADE && (lifted < 0 || time < lifted + FADE)) {
            return time < cut ? Math.max(in, 1 - (cut - time) / FADE) : lifted < 0 ? 1 : Mth.clamp(1 - (time - lifted) / FADE, 0, 1);
        }
        if ((strayed || scene.more() && !leaving) && !home && age >= end) {
            return 1;
        }
        return Math.max(in, Mth.clamp(1 - Math.abs(time - end) / FADE, 0, 1));
    }

    private static void draw(GuiGraphics g, float partial) {
        final int w = g.guiWidth(), h = g.guiHeight();
        watch(age + partial);
        final float dark = darkness(age + partial);
        g.pose().pushPose();
        g.pose().translate(0, 0, 1000);
        if (away()) {
            final int bar = Math.round(h * BARS);
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
            SceneHold.drawSkip(g, w, h, 1 - dark, partial);
        }
        if (dark > 0.004f) {
            g.fill(0, 0, w, h, SceneHold.argb(dark, 0x000000));
        }
        g.flush();
        g.pose().popPose();
    }
}
