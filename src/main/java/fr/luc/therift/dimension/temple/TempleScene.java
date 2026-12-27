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

/** Les deux cinematiques du temple : le sommet s'embrase et le visage ouvre les yeux ; la forge du village se rallume. */
public final class TempleScene {
    /** Le sommet s'allume a ce tick de sa scene ; ensuite, depuis cet instant : les yeux, puis le reste du visage, la gorge et la voie. */
    static final int SUMMIT_AT = 34, EYES = 78, FACE = 92;
    private static final int TO_FACE = 84, SUMMIT_LENGTH = 236, SUMMIT_SHORT = 84;
    static final int FORGE_AT = 22;
    private static final int OUTSIDE = 84, FORGE_LENGTH = 200;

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

    /** Sommet, puis le visage vu de la gorge ; la camera finit tournee vers le village, au bout de la voie qui s'allume. */
    static List<ScenePayload.Key> summitKeys(boolean whole) {
        final List<ScenePayload.Key> keys = new ArrayList<>(List.of(
                Cinematic.key(0, at(203, 157, 110), at(196.5, 154, 100.5)),
                Cinematic.key(SUMMIT_AT + 10, at(202, 158, 109), at(196.5, 155, 100.5)),
                Cinematic.key(TO_FACE - 1, at(206, 163, 114), at(196.5, 157, 100.5))));
        if (whole) {
            keys.addAll(List.of(
                    Cinematic.key(TO_FACE, at(196.5, 122, 262), at(196.5, 128, 205)),
                    Cinematic.key(SUMMIT_AT + EYES + 24, at(196.5, 126, 250), at(196.5, 131, 205)),
                    Cinematic.key(SUMMIT_AT + EYES + 62, at(204, 150, 262), at(196.5, 128, 215)),
                    Cinematic.key(SUMMIT_LENGTH - 24, at(220, 166, 268), at(300, 118, 330)),
                    Cinematic.key(SUMMIT_LENGTH, at(222, 167, 269), at(420, 122, 352))));
        }
        return keys;
    }

    static void summit(ServerLevel level) {
        final BlockPos face = BlockPos.containing(at(196, 125, 232));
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
        return "summit " + Cinematic.open(level, s.subList(0, 3)) + " face " + Cinematic.open(level, s.subList(3, s.size())) + " forge " + Cinematic.open(level, f.subList(0, 3))
                + " chimney " + Cinematic.open(level, f.subList(3, f.size()));
    }

    /** Debug, {@code /rift scene summit|forge} : rejoue la scene devant ce joueur. */
    public static void replay(ServerLevel level, ServerPlayer player, Cinematic.Id id) {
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
