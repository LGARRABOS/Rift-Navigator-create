package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.network.ScenePayload;
import fr.luc.therift.dimension.rift.Cinematic;
import fr.luc.therift.dimension.rift.RiftVoice;
import fr.luc.therift.dimension.rift.SceneView;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Les cinematiques du temple : la grande porte s'ouvre ; la cheminee se monte ; le sommet s'embrase et le visage ouvre les yeux ; la forge du village se rallume. */
public final class TempleScene {
    /** Le sommet s'allume a ce tick de sa scene ; ensuite, depuis cet instant : les yeux, puis le reste du visage, la gorge et la voie. */
    static final int SUMMIT_AT = 34, EYES = 78, FACE = 92;
    private static final int TO_FACE = 84, SUMMIT_LENGTH = 236, SUMMIT_SHORT = 84;
    static final int FORGE_AT = 22;
    private static final int OUTSIDE = 84, FORGE_LENGTH = 200;

    /** La porte bouge a ce tick de sa scene ; duree quand elle s'ouvre, puis quand elle est deja ouverte. */
    private static final int DOOR_AT = 26, GLIDE = 104;
    /** Montee : la camera sort de la montagne a ce tick ; la premiere fois, puis ensuite. */
    private static final int OUT = 46, CLIMB_LENGTH = 126, OUT_SHORT = 26, CLIMB_SHORT = 40;

    private TempleScene() {
    }

    /** Point de l'ile, en coordonnees de {@code tools/temple}. */
    private static Vec3 at(double x, double y, double z) {
        return Vec3.atLowerCornerOf(RiftWorld.ISLAND_ORIGIN).add(x, y, z);
    }

    private static List<ServerPlayer> audience(ServerLevel level, BlockPos around, Cinematic.Id id) {
        final List<ServerPlayer> players = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.blockPosition().closerThan(around, 24)).toList();
        return players.stream().anyMatch(RiftVoice::listening) || !Cinematic.wanted(players, id) ? List.of() : players;
    }

    /** Du bas des marches a la porte, puis a travers elle jusqu'au-dessus de la nef. */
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

    /** Devant la grande porte. {@code opening} : elle s'ouvre maintenant, avec ou sans scene. */
    static void entrance(ServerLevel level, List<ServerPlayer> near, boolean opening) {
        final List<ServerPlayer> free = near.stream().filter(p -> !RiftVoice.listening(p)).toList();
        final boolean play = !free.isEmpty() && Cinematic.wanted(free, Cinematic.Id.ENTRANCE);
        if (opening) {
            Temple.start(level, TempleDoor.EVENT, play ? DOOR_AT : 10);
        }
        if (play) {
            final List<ScenePayload.Key> keys = entranceKeys(opening);
            Cinematic.play(free, Cinematic.Id.ENTRANCE, new ScenePayload(keys, keys.getLast().tick()), 0);
        }
    }

    /** Point de l'escalier en colimacon : {@code turn} tours au-dessus du pied, trois blocs au-dessus des marches. */
    private static Vec3 stair(double turn) {
        final double a = Math.PI / 2 + turn * 2 * Math.PI;
        return at(196.5 + Math.cos(a) * 4.7, 63 + turn * 9 + 2.6, 99.5 + Math.sin(a) * 4.7);
    }

    /** Les premieres marches, puis la montagne vue du dehors jusqu'au sommet eteint. */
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
            keys.add(Cinematic.key(CLIMB_SHORT, at(210, 183, 111), at(196.5, 169, 88)));
        }
        return keys;
    }

    /** Rend le nombre de ticks avant de deplacer le joueur, quand son ecran est noir. */
    static int climb(ServerPlayer player) {
        final boolean whole = !Cinematic.seen(player, Cinematic.Id.CLIMB);
        Cinematic.play(List.of(player), Cinematic.Id.CLIMB, new ScenePayload(climbKeys(whole), whole ? CLIMB_LENGTH : CLIMB_SHORT, ScenePayload.Entry.FADE, -1, false,
                whole ? OUT : OUT_SHORT), 0);
        return whole ? OUT : OUT_SHORT;
    }

    /** Sommet, puis le visage vu de la gorge ; la camera finit tournee vers le village, au bout de la voie qui s'allume. */
    static List<ScenePayload.Key> summitKeys(boolean whole) {
        final List<ScenePayload.Key> keys = new ArrayList<>(List.of(
                Cinematic.key(0, at(203, 172, 97), at(196.5, 169, 87.5)),
                Cinematic.key(SUMMIT_AT + 10, at(202, 173, 96), at(196.5, 170, 87.5)),
                Cinematic.key(TO_FACE - 1, at(206, 178, 101), at(196.5, 172, 87.5))));
        if (whole) {
            keys.addAll(List.of(
                    Cinematic.key(TO_FACE, at(196.5, 138, 262), at(196.5, 144, 205)),
                    Cinematic.key(SUMMIT_AT + EYES + 24, at(196.5, 142, 250), at(196.5, 147, 205)),
                    Cinematic.key(SUMMIT_AT + EYES + 62, at(204, 162, 264), at(196.5, 144, 215)),
                    Cinematic.key(SUMMIT_LENGTH - 24, at(222, 170, 272), at(330, 112, 200)),
                    Cinematic.key(SUMMIT_LENGTH, at(224, 171, 274), at(500, 118, 240))));
        }
        return keys;
    }

    static void summit(ServerLevel level) {
        final BlockPos face = BlockPos.containing(at(196, 141, 232));
        final List<ServerPlayer> players = audience(level, TempleLayout.get().summit.get(4), Cinematic.Id.SUMMIT);
        final List<ServerPlayer> far = players.stream().filter(p -> SceneView.reaches(p, face)).toList(), near = players.stream().filter(p -> !far.contains(p)).toList();
        if (!near.isEmpty()) {
            Cinematic.play(near, Cinematic.Id.SUMMIT, new ScenePayload(summitKeys(false), SUMMIT_SHORT), 0);
        }
        if (!far.isEmpty()) {
            Cinematic.play(far, Cinematic.Id.SUMMIT, new ScenePayload(summitKeys(true), SUMMIT_LENGTH, ScenePayload.Entry.FADE, -1, false, TO_FACE), 0);
            SceneView.show(level, far, face, TO_FACE, SUMMIT_LENGTH);
        }
    }

    /** La forge, puis sa cheminee qui fume au-dessus du dirigeable, puis le ciel ouvert : la suite se fera en planant. */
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
        final List<ServerPlayer> players = audience(level, TempleLayout.get().forge, Cinematic.Id.FORGE);
        if (!players.isEmpty()) {
            Cinematic.play(players, Cinematic.Id.FORGE, new ScenePayload(forgeKeys(), FORGE_LENGTH, ScenePayload.Entry.FADE, -1, false, OUTSIDE), 0);
        }
    }

    /** Debug : la camera ne traverse aucun bloc. */
    static String check(ServerLevel level) {
        final List<ScenePayload.Key> s = summitKeys(true), f = forgeKeys();
        final List<ScenePayload.Key> e = entranceKeys(true), c = climbKeys(true), b = climbKeys(false);
        return "entrance " + Cinematic.open(level, e) + " stairs " + Cinematic.open(level, c.subList(0, 7)) + " outside " + Cinematic.open(level, c.subList(7, c.size()))
                + " short " + Cinematic.open(level, b.subList(4, 6)) + " summit " + Cinematic.open(level, s.subList(0, 3)) + " face " + Cinematic.open(level, s.subList(3, s.size())) + " forge " + Cinematic.open(level, f.subList(0, 3))
                + " chimney " + Cinematic.open(level, f.subList(3, f.size()));
    }

    /** Debug, {@code /rift scene summit|forge} : rejoue la scene devant ce joueur. */
    public static void replay(ServerLevel level, ServerPlayer player, Cinematic.Id id) {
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
                summit(level);
            } else {
                forge(level);
            }
        });
    }
}
