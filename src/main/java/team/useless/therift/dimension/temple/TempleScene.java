package team.useless.therift.dimension.temple;

import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.rift.Cinematic;
import team.useless.therift.dimension.rift.RiftVoice;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The cutscenes of the temple: the great door opens; the chimney is climbed; the summit catches fire and the sun of the facade lights up; the village forge is relit. */
public final class TempleScene {
    /**
     * The summit lights up at this tick of its scene; then, counted from that moment: the sun, then the rest of the facade, the gorge and
     * the way.
     */
    static final int SUMMIT_AT = 34, EYES = 78, FACE = 92;
    private static final int TO_FACE = 84, SUMMIT_LENGTH = 236;
    static final int FORGE_AT = 22;
    private static final int OUTSIDE = 84, FORGE_LENGTH = 200;

    /** The door moves at this tick of its scene; length when it opens, then when it is already open. */
    private static final int DOOR_AT = 26, GLIDE = 104;
    /** Climb: the camera leaves the mountain at this tick; the first time, then afterwards. */
    private static final int OUT = 46, CLIMB_LENGTH = 126, OUT_SHORT = 26, CLIMB_SHORT = 86;
    /**
     * The great hearth: the camera is there at this tick; length. It catches at tick {@link #HEARTH_AT}, the door of the way down opens at tick {@link
     * #DOWN_AT}.
     */
    private static final int HALL = 12, HEARTH_LENGTH = 236;
    static final int HEARTH_AT = 84, DOWN_AT = 158;
    /** The village, then its cold forge, after the summit. */
    private static final int VILLAGE = 150, COLD = 84;

    static final List<Cinematic.Id> IDS = List.of(Cinematic.Id.ENTRANCE, Cinematic.Id.CLIMB, Cinematic.Id.SUMMIT, Cinematic.Id.FORGE, Cinematic.Id.HEARTH);

    private TempleScene() {
    }

    /** Point of the island, in {@code tools/temple} coordinates. */
    private static Vec3 at(double x, double y, double z) {
        return Vec3.atLowerCornerOf(RiftWorld.ISLAND_ORIGIN).add(x, y, z);
    }

    /** What happens only once at the temple is shown to everyone present, already seen or not (the team, 28 December 2026). */
    private static List<ServerPlayer> audience(ServerLevel level, BlockPos around, int reach) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.blockPosition().closerThan(around, reach) && !RiftVoice.frozen(p)).toList();
    }

    /** From the foot of the steps to the door, then through it up above the nave. */
    static List<ScenePayload.Key> entranceKeys(boolean opening) {
        final int through = opening ? DOOR_AT + TempleDoor.length() - 14 : 20;
        final List<ScenePayload.Key> keys = new ArrayList<>();
        if (opening) {
            keys.add(Cinematic.key(0, at(196.5, 115.5, 224), at(196.5, 129, 203)));
            keys.add(Cinematic.key(DOOR_AT + 20, at(196.5, 118.5, 219), at(196.5, 130, 203)));
            keys.add(Cinematic.key(through, at(196.5, 124.5, 211), at(196.5, 126, 190)));
        } else {
            keys.add(Cinematic.key(0, at(196.5, 121.5, 215), at(196.5, 128, 195)));
            keys.add(Cinematic.key(through, at(196.5, 124.5, 210), at(196.5, 126, 190)));
        }
        keys.add(Cinematic.key(through + 34, at(196.5, 126, 186), at(196.5, 125, 160)));
        keys.add(Cinematic.key(through + 64, at(196.5, 126, 166), at(196.5, 119, 140)));
        keys.add(Cinematic.key(through + GLIDE, at(196.5, 127, 156), at(196.5, 116, 132)));
        return keys;
    }

    /** In front of the great door. {@code opening}: it is opening now, with or without a scene. */
    static void entrance(ServerLevel level, List<ServerPlayer> near, boolean opening) {
        final List<ServerPlayer> free = near.stream().filter(p -> !RiftVoice.frozen(p)).toList();
        final boolean play = !free.isEmpty() && (opening || Cinematic.wanted(free, Cinematic.Id.ENTRANCE));
        if (opening) {
            Temple.start(level, TempleDoor.EVENT, play ? DOOR_AT : 10);
        }
        if (play) {
            final List<ScenePayload.Key> keys = entranceKeys(opening);
            Cinematic.play(free, Cinematic.Id.ENTRANCE, new ScenePayload(keys, keys.getLast().tick()), 0);
        }
    }

    /** Point of the spiral staircase: {@code turn} turns above its foot, three blocks above the steps. */
    private static Vec3 stair(double turn) {
        final double a = Math.PI / 2 + turn * 2 * Math.PI;
        return at(196.5 + Math.cos(a) * 4.7, 63 + turn * 9 + 2.6, 99.5 + Math.sin(a) * 4.7);
    }

    /** The first steps, then the mountain seen from outside up to the unlit summit. */
    static List<ScenePayload.Key> climbKeys(boolean whole) {
        final List<ScenePayload.Key> keys = new ArrayList<>();
        final int out = whole ? OUT : OUT_SHORT, steps = whole ? 6 : 3;
        for (int i = 0; i <= steps; i++) {
            final double turn = 0.06 + i * 0.11;
            keys.add(Cinematic.key(i == steps ? out - 1 : i * out / steps, stair(turn), stair(turn + 0.14)));
        }
        if (whole) {
            keys.addAll(List.of(
                    Cinematic.key(OUT, at(232, 142, 268), at(200, 134, 210)),
                    Cinematic.key(OUT + 30, at(238, 176, 232), at(198, 162, 160)),
                    Cinematic.key(OUT + 52, at(224, 193, 170), at(197, 168, 110)),
                    Cinematic.key(CLIMB_LENGTH - 12, at(214, 185, 118), at(196.5, 169, 88)),
                    Cinematic.key(CLIMB_LENGTH, at(212, 184, 114), at(196.5, 169, 88))));
        } else {
            keys.add(Cinematic.key(OUT_SHORT, at(212, 184, 114), at(196.5, 169, 88)));
            keys.add(Cinematic.key(CLIMB_SHORT, at(206, 180, 106), at(196.5, 170, 88)));
        }
        return keys;
    }

    /** Returns the number of ticks before moving the player, when their screen is black. */
    static int climb(ServerPlayer player) {
        final boolean whole = !Cinematic.seen(player, Cinematic.Id.CLIMB) || !TempleData.get(player.serverLevel()).has(Temple.SUMMIT);
        Cinematic.play(List.of(player), Cinematic.Id.CLIMB, new ScenePayload(climbKeys(whole), whole ? CLIMB_LENGTH : CLIMB_SHORT, ScenePayload.Entry.FADE, -1, false,
                whole ? OUT : OUT_SHORT), 0);
        return whole ? OUT : OUT_SHORT;
    }

    /** Summit, then the whole facade seen from the gorge; the camera ends facing the village, at the end of the way lighting up. */
    static List<ScenePayload.Key> summitKeys() {
        return List.of(
                Cinematic.key(0, at(203, 172, 97), at(196.5, 169, 87.5)),
                Cinematic.key(SUMMIT_AT + 10, at(202, 173, 96), at(196.5, 170, 87.5)),
                Cinematic.key(TO_FACE - 1, at(206, 178, 101), at(196.5, 172, 87.5)),
                Cinematic.key(TO_FACE, at(196.5, 142, 292), at(196.5, 168, 205)),
                Cinematic.key(SUMMIT_AT + EYES + 24, at(196.5, 146, 308), at(196.5, 173, 205)),
                Cinematic.key(SUMMIT_AT + EYES + 62, at(204, 156, 308), at(196.5, 170, 205)),
                Cinematic.key(SUMMIT_LENGTH - 24, at(222, 170, 272), at(330, 112, 200)),
                Cinematic.key(SUMMIT_LENGTH, at(224, 171, 274), at(500, 118, 240)));
    }

    /**
     * The four braziers are burning: the fire reaches the middle of the nave, the great hearth catches, then the south
     * door opens.
     */
    private static List<ScenePayload.Key> hearthKeys() {
        return List.of(
                Cinematic.key(HALL, at(213, 126, 122), at(197, 113, 140)),
                Cinematic.key(HEARTH_AT - 4, at(209, 119, 127), at(196.5, 114, 140)),
                Cinematic.key(HEARTH_AT + 36, at(210, 118.5, 128), at(196.5, 117, 140)),
                Cinematic.key(DOWN_AT - 4, at(209, 118, 144), at(196.5, 113, 161)),
                Cinematic.key(HEARTH_LENGTH, at(202, 115.5, 150), at(196.5, 112, 165)));
    }

    static void hearth(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && Temple.isInside(level, p.blockPosition()) && !RiftVoice.frozen(p)) {
                final Vec3 eye = p.getEyePosition();
                final List<ScenePayload.Key> keys = new ArrayList<>(List.of(Cinematic.key(0, eye, eye.add(p.getLookAngle().scale(5)))));
                keys.addAll(hearthKeys());
                Cinematic.play(List.of(p), Cinematic.Id.HEARTH, new ScenePayload(keys, HEARTH_LENGTH, ScenePayload.Entry.FADE, -1, false, HALL), 0);
            }
        }
    }

    /**
     * The whole ruined town and the airship seen from the south-east, harbour and craftsmen in front; then the camera goes down to the forge
     * chimney.
     */
    private static List<ScenePayload.Key> villageKeys() {
        final Vec3 out = Vec3.atCenterOf(TempleLayout.get().chimney);
        return List.of(Cinematic.key(0, at(787, 158, 484), at(690, 114, 404)), Cinematic.key(84, at(781, 153, 470), at(700, 115, 404)),
                Cinematic.key(VILLAGE - 16, out.add(33, 17, 46), out), Cinematic.key(VILLAGE, out.add(31, 16, 43), out));
    }

    private static List<ScenePayload.Key> coldKeys() {
        final Vec3 fire = Vec3.atCenterOf(TempleLayout.get().forge);
        return List.of(Cinematic.key(0, fire.add(-0.8, 1.2, -6), fire), Cinematic.key(COLD - 16, fire.add(-0.3, 0.9, -3.4), fire), Cinematic.key(COLD, fire.add(-0.3, 0.9, -3.2), fire));
    }

    /** The gate to the village rises at this tick of its shot; length of the shot. */
    static final int GATE_AT = 14;
    private static final int GATE_LENGTH = GATE_AT + TempleReturn.LENGTH + 40;

    /** Above the heads, facing the gate, the altar to the left. */
    private static List<ScenePayload.Key> gateKeys() {
        return List.of(Cinematic.key(0, at(192.5, 171.5, 96), at(204.5, 169.4, 91.5)), Cinematic.key(GATE_AT + TempleReturn.LENGTH - 20, at(196, 170.9, 94.2), at(204.5, 170.8, 91.5)),
                Cinematic.key(GATE_LENGTH, at(196.8, 170.6, 93.4), at(204.5, 171, 91.5)));
    }

    /** Last shot of the summit: the same for all, {@link TempleReturn} waits for a player to reach it. */
    static final ScenePayload GATE = new ScenePayload(gateKeys(), GATE_LENGTH, ScenePayload.Entry.CUT, -1, false, 0);

    static void summit(ServerLevel level) {
        final List<ServerPlayer> players = audience(level, TempleLayout.get().summit.get(4), 40);
        if (players.isEmpty()) {
            return;
        }
        final ScenePayload fire = new ScenePayload(summitKeys(), SUMMIT_LENGTH, ScenePayload.Entry.FADE, -1, false, TO_FACE);
        final List<ScenePayload> then = new ArrayList<>();
        if (!TempleData.get(level).has(Temple.FORGE)) {
            // the village and its cold forge: that is where the heart must go
            then.add(new ScenePayload(villageKeys(), VILLAGE, ScenePayload.Entry.CUT, -1, false, 0).followed());
            then.add(new ScenePayload(coldKeys(), COLD, ScenePayload.Entry.CUT, -1, false, 0));
        }
        if (TempleReturn.free(level)) {
            // finally the gate that leads there: it rises under the camera (the team, 29 December 2026: it was not seen
            // opening)
            if (!then.isEmpty()) {
                then.add(then.removeLast().followed());
            }
            then.add(GATE);
        }
        if (then.isEmpty()) {
            Cinematic.play(players, Cinematic.Id.SUMMIT, fire, 0);
        } else {
            Cinematic.play(players, Cinematic.Id.SUMMIT, fire.followed(), then);
        }
    }

    /** The forge, then its chimney smoking above the airship, then the open sky: what follows is done by gliding. */
    static List<ScenePayload.Key> forgeKeys() {
        final BlockPos forge = TempleLayout.get().forge, top = TempleLayout.get().chimney;
        final Vec3 fire = Vec3.atCenterOf(forge), out = Vec3.atCenterOf(top);
        return List.of(
                Cinematic.key(0, fire.add(-0.8, 1.2, -6), fire),
                Cinematic.key(FORGE_AT + 12, fire.add(-0.3, 0.9, -3.6), fire),
                Cinematic.key(OUTSIDE - 1, fire.add(0, 1, -3), fire.add(0, 0.3, 0)),
                Cinematic.key(OUTSIDE, out.add(14, 5, 20), out.add(0, 1, 0)),
                Cinematic.key(OUTSIDE + 50, out.add(18, 9, 17), out.add(0, 4, 0)),
                Cinematic.key(FORGE_LENGTH - 26, out.add(24, 13, 10), out.add(70, 14, -6)),
                Cinematic.key(FORGE_LENGTH, out.add(26, 14, 9), out.add(90, 15, -8)));
    }

    static void forge(ServerLevel level) {
        final List<ServerPlayer> players = audience(level, TempleLayout.get().forge, 24);
        if (!players.isEmpty()) {
            Cinematic.play(players, Cinematic.Id.FORGE, new ScenePayload(forgeKeys(), FORGE_LENGTH, ScenePayload.Entry.FADE, -1, false, OUTSIDE), 0);
        }
    }

    /** Debug: the camera goes through no block. */
    static String check(ServerLevel level) {
        final List<ScenePayload.Key> s = summitKeys(), f = forgeKeys();
        final List<ScenePayload.Key> e = entranceKeys(true), c = climbKeys(true), b = climbKeys(false);
        return "entrance " + Cinematic.open(level, e) + " stairs " + Cinematic.open(level, c.subList(0, 7)) + " outside " + Cinematic.open(level, c.subList(7, c.size()))
                + " short " + Cinematic.open(level, b.subList(4, 6)) + " summit " + Cinematic.open(level, s.subList(0, 3)) + " face " + Cinematic.open(level, s.subList(3, s.size())) + " forge " + Cinematic.open(level, f.subList(0, 3))
                + " chimney " + Cinematic.open(level, f.subList(3, f.size())) + " hearth " + Cinematic.open(level, hearthKeys()) + " village " + Cinematic.open(level, villageKeys())
                + " cold " + Cinematic.open(level, coldKeys()) + " gate " + Cinematic.open(level, gateKeys());
    }

    /** Debug, {@code /rift scene summit|forge}: plays the scene again in front of this player. */
    public static void replay(ServerLevel level, ServerPlayer player, Cinematic.Id id) {
        if (id == Cinematic.Id.HEARTH) {
            final Vec3 hall = Vec3.atBottomCenterOf(TempleLayout.get().nave);
            player.stopRiding();
            player.teleportTo(level, hall.x, hall.y, hall.z, 180, 0);
            Cinematic.later(level, 60, () -> {
                Temple.stop(level, Temple.NAVE);
                Temple.stop(level, "descente");
                Temple.hearth(level);
            });
            return;
        }
        if (id == Cinematic.Id.ENTRANCE || id == Cinematic.Id.CLIMB) {
            final Vec3 start = id == Cinematic.Id.ENTRANCE ? at(196.5, 121, 206.5) : at(196.5, 63, 111.5);
            player.stopRiding();
            Cinematic.mark(player, id, id == Cinematic.Id.ENTRANCE);
            player.teleportTo(level, start.x, start.y, start.z, 180, 0);
            Cinematic.later(level, 60, () -> {
                if (id == Cinematic.Id.CLIMB) {
                    final Vec3 foot = at(196.5, 63, 104.5);
                    player.teleportTo(level, foot.x, foot.y, foot.z, 180, 0);
                } else {
                    Cinematic.mark(player, id, false);
                    Temple.stop(level, TempleDoor.EVENT);
                }
            });
            return;
        }
        final Vec3 to = id == Cinematic.Id.SUMMIT ? Vec3.atBottomCenterOf(TempleLayout.get().belvedere) : Vec3.atBottomCenterOf(TempleLayout.get().forge.offset(0, -1, -3));
        player.stopRiding();
        player.teleportTo(level, to.x, to.y, to.z, id == Cinematic.Id.SUMMIT ? 180 : 0, 0);
        Cinematic.mark(player, id, false);
        Cinematic.later(level, 60, () -> {
            if (id == Cinematic.Id.SUMMIT) {
                TempleReturn.rehearse(level);
                summit(level);
            } else {
                forge(level);
            }
        });
    }
}
