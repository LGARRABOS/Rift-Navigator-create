package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.SylvanGuardian;
import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.rift.Cinematic;
import team.useless.therift.dimension.rift.RiftVoice;
import team.useless.therift.dimension.rift.SceneView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Guardian cutscenes (agreed by the team, 27 December 2026): awakening of the first, restarting of the second, victory over the first. */
public final class GuardianScene {
    /** Awakening: the Guardian moves at this tick, roars sixty ticks later, and the fight resumes at the end. */
    private static final int WAKES = 42, WAKE_LENGTH = 146;
    /** Machine: first coil, gap between two coils, waking, end. */
    private static final int COILS_AT = 30, COIL_STEP = 4, RESTARTS = 62, MACHINE_LENGTH = 166;
    /**
     * Victory: the back grate falls at this tick; the camera then moves to the tomb room, so that players know where to go (asked by the team, 27
     * December 2026); down below, something stirs.
     */
    private static final int GRATE = 104, GRATE_LENGTH = 152, TOMB = 142, STIRS = TOMB + 72, VICTORY_LENGTH = TOMB + 126;

    private GuardianScene() {
    }

    /** Players in the arena; empty if one of them is already held by a scene or if all have seen this one. */
    private static List<ServerPlayer> audience(ServerLevel level, DungeonSite site, boolean crypt, Cinematic.Id id) {
        final List<ServerPlayer> players = inside(level, site, crypt);
        return players.stream().anyMatch(RiftVoice::listening) || !Cinematic.wanted(players, id) ? List.of() : players;
    }

    /**
     * The voice is still speaking to a player in the arena, and the awakening scene has yet to be seen: the Guardian sleeps until
     * the voice ends.
     */
    public static boolean waits(ServerLevel level, SylvanGuardian guardian) {
        final DungeonSite site = ForestArena.site(level, guardian.blockPosition());
        final List<ServerPlayer> players = site == null ? List.of() : inside(level, site, false);
        return players.stream().anyMatch(RiftVoice::listening) && Cinematic.wanted(players, Cinematic.Id.GUARDIAN);
    }

    private static List<ServerPlayer> inside(ServerLevel level, DungeonSite site, boolean crypt) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()
                && site.equals(crypt ? CryptArena.site(level, p.blockPosition()) : ForestArena.site(level, p.blockPosition()))).toList();
    }

    /** Point of the plan, in fractions of a block from the middle of the block. */
    private static Vec3 at(DungeonSite site, double x, double y, double z) {
        final int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        final Vec3 o = Vec3.atBottomCenterOf(site.toWorld(bx, 0, bz));
        final Vec3 ex = Vec3.atBottomCenterOf(site.toWorld(bx + 1, 0, bz)).subtract(o), ez = Vec3.atBottomCenterOf(site.toWorld(bx, 0, bz + 1)).subtract(o);
        return o.add(ex.scale(x - bx)).add(ez.scale(z - bz)).add(0, y, 0);
    }

    /** Starts the filmed awakening; returns the ticks before the Guardian moves, 0 if there is no scene. */
    public static int wake(ServerLevel level, SylvanGuardian guardian) {
        final boolean crypt = guardian.awakened();
        final DungeonSite site = crypt ? CryptArena.site(level, guardian.blockPosition()) : ForestArena.site(level, guardian.blockPosition());
        if (site == null) {
            return 0;
        }
        final Cinematic.Id id = crypt ? Cinematic.Id.MACHINE : Cinematic.Id.GUARDIAN;
        final List<ServerPlayer> players = audience(level, site, crypt, id);
        if (players.isEmpty()) {
            return 0;
        }
        if (crypt) {
            machine(level, site, players);
            return RESTARTS;
        }
        final Vec3 c = guardian.position();
        final Vec3 front = Vec3.directionFromRotation(0, guardian.getYRot()), side = new Vec3(-front.z, 0, front.x);
        List<ScenePayload.Key> keys = List.of();
        for (int s : new int[]{1, -1}) {
            keys = List.of(
                    Cinematic.key(0, c.add(front.scale(19)).add(side.scale(2.5 * s)).add(0, 0.9, 0), c.add(0, 2.6, 0)),
                    Cinematic.key(WAKES, c.add(front.scale(12.5)).add(side.scale(3.5 * s)).add(0, 1.1, 0), c.add(0, 3, 0)),
                    Cinematic.key(WAKES + 50, c.add(front.scale(9.5)).add(side.scale(3 * s)).add(0, 1.5, 0), c.add(0, 4.8, 0)),
                    Cinematic.key(WAKES + 66, c.add(front.scale(9)).add(side.scale(1.2 * s)).add(0, 1.9, 0), c.add(0, 5.4, 0)),
                    Cinematic.key(WAKE_LENGTH, c.add(front.scale(10)).add(side.scale(0.4 * s)).add(0, 2.1, 0), c.add(0, 5.2, 0)));
            if (Cinematic.open(level, keys)) {
                break;
            }
        }
        Cinematic.play(players, id, new ScenePayload(keys, WAKE_LENGTH), 0);
        return WAKES;
    }

    /** Length of the awakening and the roar, fight suspended: the arena does not close, no attack. */
    public static int busy(boolean crypt) {
        return crypt ? MACHINE_LENGTH - RESTARTS : WAKE_LENGTH - WAKES;
    }

    private static void machine(ServerLevel level, DungeonSite site, List<ServerPlayer> players) {
        final double x = CryptArena.X, y = CryptArena.FLOOR + 1, z = CryptArena.Z;
        final List<ScenePayload.Key> keys = List.of(
                new ScenePayload.Key(0, at(site, x - 21.5, y + 2.2, z + 2.6), at(site, x - 18.5, y + 1, z), 0),
                new ScenePayload.Key(COILS_AT, at(site, x - 20.5, y + 2.6, z + 2.8), at(site, x - 15, y + 1.8, z), 0),
                new ScenePayload.Key(RESTARTS + 4, at(site, x - 13, y + 5, z + 2.5), at(site, x, y + 4, z), 0),
                new ScenePayload.Key(RESTARTS + 60, at(site, x - 9.5, y + 1.6, z + 1.5), at(site, x, y + 5.2, z), 0),
                new ScenePayload.Key(MACHINE_LENGTH, at(site, x - 10.5, y + 2, z + 0.4), at(site, x, y + 5.2, z), 0));
        Cinematic.play(players, Cinematic.Id.MACHINE, new ScenePayload(keys, MACHINE_LENGTH), 0);
        for (int i = 0; i < CryptArena.COILS; i++) {
            // two by two, from the entrance to the back
            final int coil = i % 2 == 0 ? 3 - i / 2 : 4 + i / 2;
            Cinematic.later(level, COILS_AT + i * COIL_STEP, () -> CryptArena.show(level, site, coil, true));
            Cinematic.later(level, MACHINE_LENGTH - 6, () -> CryptArena.show(level, site, coil, false));
        }
    }

    /** The first Guardian has just fallen: true if the scene plays, the back grate will then fall at tick {@link #GRATE}. */
    static boolean victory(ServerLevel level, DungeonSite site, SylvanGuardian guardian, Runnable grate, Runnable after) {
        final List<ServerPlayer> players = audience(level, site, false, Cinematic.Id.VICTORY);
        if (players.isEmpty()) {
            return false;
        }
        final double x = ForestDungeon.ARENA_X, y = ForestDungeon.ARENA_Y, z = ForestDungeon.ARENA_Z;
        final Vec3 door = at(site, x + ForestDungeon.ARENA_R + 1, y + 2.4, z);
        final Vec3 turn = at(site, x + 8, y + 3.6, z), close = at(site, x + 19, y + 2.6, z);
        final Vec3 body = guardian.position(), chest = body.add(0, 3, 0), face = Vec3.directionFromRotation(0, guardian.yBodyRot);
        // side from which the body is seen, with no pillar on the way to the grate
        Vec3 from = null, back = null;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < 24; i++) {
            final Vec3 way = new Vec3(Math.cos(i * Math.PI / 12), 0, Math.sin(i * Math.PI / 12));
            final Vec3 a = body.add(way.scale(9)).add(0, 1.6, 0), b = body.add(way.scale(11)).add(0, 3, 0);
            // preferably in front of it, to see its heart go out, and from the side: neither a half-turn towards the grate nor a
            // pass through the body
            final double along = way.dot(door.subtract(body).multiply(1, 0, 1).normalize());
            final Vec3 path = turn.subtract(b).multiply(1, 0, 1), off = body.subtract(b).multiply(1, 0, 1);
            final double near = off.subtract(path.scale(Math.max(0, Math.min(1, off.dot(path) / path.lengthSqr())))).length();
            final double cost = Math.abs(along + 0.4) - way.dot(face) + (near < 4.5 ? 2 : 0);
            if (cost < best && Cinematic.open(level, a, b) && Cinematic.open(level, a, chest) && Cinematic.open(level, b, turn)) {
                best = cost;
                from = a;
                back = b;
            }
        }
        final List<ScenePayload.Key> keys = new ArrayList<>();
        if (from != null) {
            keys.add(Cinematic.key(0, from, chest));
            keys.add(Cinematic.key(70, back, body.add(0, 1.6, 0)));
        } else {
            keys.add(Cinematic.key(0, turn, chest));
            keys.add(Cinematic.key(70, turn, body.add(0, 1.6, 0)));
        }
        keys.add(Cinematic.key(GRATE - 6, turn, door));
        final Vec3 beyond = door.add(door.subtract(turn).normalize().scale(8));
        // no fade: the fall begins at once
        final BlockPos tomb = site.toWorld(ForestDungeon.plan(site).tomb);
        final List<ServerPlayer> far = players.stream().filter(p -> SceneView.reaches(p, tomb)).toList();
        final List<ServerPlayer> near = players.stream().filter(p -> !far.contains(p)).toList();
        if (!near.isEmpty()) {
            // render distance too short to show the tomb
            final List<ScenePayload.Key> few = new ArrayList<>(keys);
            few.add(Cinematic.key(GRATE_LENGTH, close, beyond));
            Cinematic.play(near, Cinematic.Id.VICTORY, new ScenePayload(few, GRATE_LENGTH, ScenePayload.Entry.CUT, -1, false), 0);
        }
        if (!far.isEmpty()) {
            keys.add(Cinematic.key(TOMB - 1, close, beyond));
            keys.addAll(tomb(site));
            Cinematic.play(far, Cinematic.Id.VICTORY, new ScenePayload(keys, VICTORY_LENGTH, ScenePayload.Entry.CUT, -1, false, TOMB), 0);
            Cinematic.later(level, STIRS, () -> stir(level, site, tomb));
        }
        Cinematic.later(level, GRATE, grate);
        Cinematic.later(level, (far.isEmpty() ? GRATE_LENGTH : VICTORY_LENGTH) + 12, after);
        return true;
    }

    /** From the entrance of the mausoleum, the one already known, to the effigy. */
    private static List<ScenePayload.Key> tomb(DungeonSite site) {
        final DungeonPlan plan = ForestDungeon.plan(site);
        final double x = plan.tomb.getX() + 0.5, z = plan.tomb.getZ() + 0.5;
        final int floor = plan.tomb.getY() - 1;
        int from = -1;
        for (int s : new int[]{-1, 1}) {
            boolean free = true;
            for (int d = 4; d <= 11; d++) {
                free &= plan.air(plan.tomb.getX() + s * d, floor + 3, plan.tomb.getZ()) && plan.air(plan.tomb.getX() + s * d, floor + 4, plan.tomb.getZ());
            }
            if (free) {
                from = s;
                break;
            }
        }
        final Vec3 top = at(site, x, floor + 1.2, z);
        return List.of(
                Cinematic.key(TOMB, at(site, x + from * 11, floor + 3.6, z), top.add(0, 1.6, 0)),
                Cinematic.key(TOMB + 34, at(site, x + from * 10.2, floor + 3.6, z), top.add(0, 1.4, 0)),
                Cinematic.key(STIRS + 6, at(site, x + from * 6.2, floor + 3.5, z), top),
                Cinematic.key(VICTORY_LENGTH, at(site, x + from * 5.2, floor + 3.7, z), top));
    }

    /**
     * Under the effigy, the machine of the forgotten workshop: dust, sparks and rumbling, for those who are watching.
     */
    private static void stir(ServerLevel level, DungeonSite site, BlockPos tomb) {
        final Vec3 at = Vec3.atBottomCenterOf(tomb);
        DoorScene.sound(level, tomb, SoundContent.DUNGEON_MECHANISM_CHARGE.get(), 1.5f, 0.6f);
        for (int i = 0; i < 6; i++) {
            Cinematic.later(level, 1 + i * 8, () -> {
                DoorScene.particles(level, ParticleContent.RIFT_DUST_PUFF.get(), at, 5, 1.3, 0.02);
                DoorScene.particles(level, ParticleContent.SAP_GLOW_BLUE.get(), at.add(0, 0.6, 0), 8, 1.1, 0.03);
                DoorScene.particles(level, ParticleContent.ELECTRIC_SPARK.get(), at.add(0, 0.4, 0), 6, 1.2, 0.08);
            });
        }
    }

    /**
     * Debug, {@code /rift scene}: makes the scene playable again for every player in the world, and places this one.
     */
    public static void replay(ServerLevel level, DungeonSite site, ServerPlayer player, Cinematic.Id id) {
        level.players().forEach(p -> {
            Cinematic.mark(p, id, false);
            if (id == Cinematic.Id.VICTORY) {
                // the awakening must not take its place
                Cinematic.mark(p, Cinematic.Id.GUARDIAN, true);
            }
        });
        player.stopRiding();
        if (id == Cinematic.Id.MACHINE) {
            CryptArena.skipFirst(level, site);
            final Vec3 to = at(site, CryptArena.X - 21, CryptArena.FLOOR + 1, CryptArena.Z);
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), 0);
            return;
        }
        final Vec3 center = ForestArena.center(site), gate = Vec3.atBottomCenterOf(site.toWorld(ForestDungeon.gateMiddle()));
        final Vec3 to = center.add(gate.subtract(center).multiply(1, 0, 1).normalize().scale(24));
        player.teleportTo(level, to.x, center.y, to.z, (float) Math.toDegrees(Math.atan2(center.z - to.z, center.x - to.x)) - 90, 0);
        final DungeonData data = DungeonData.get(level);
        data.of(site).defeated = false;
        data.setDirty();
        // time for the arena to load
        Cinematic.later(level, 40, () -> {
            level.getEntitiesOfClass(SylvanGuardian.class, new net.minecraft.world.phys.AABB(center, center).inflate(40, 24, 40)).forEach(SylvanGuardian::discard);
            Cinematic.later(level, 2, () -> {
                final SylvanGuardian fresh = ForestArena.prepare(level, site);
                // the arena may have put it back itself just before
                final SylvanGuardian guardian = fresh != null ? fresh : level.getEntitiesOfClass(SylvanGuardian.class,
                        new net.minecraft.world.phys.AABB(center, center).inflate(40, 24, 40)).stream().filter(SylvanGuardian::isAlive).findFirst().orElse(null);
                if (guardian != null && id == Cinematic.Id.VICTORY) {
                    // once its place is recorded, otherwise its death does not count
                    Cinematic.later(level, 5, guardian::kill);
                } else if (guardian != null) {
                    guardian.start();
                }
            });
        });
    }
}
