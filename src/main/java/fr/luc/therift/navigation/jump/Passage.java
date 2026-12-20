package fr.luc.therift.navigation.jump;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.navigation.network.PassagePayload;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;

/**
 * Passage d'une faille cote joueur (remplace le sous-espace, demande de Luc du 19 decembre 2026) : juste avant le
 * saut, les joueurs a bord sont prevenus ; leur client couvre le saut par le vortex ({@code client/RiftPassage}) au
 * lieu de l'ecran de chargement de Minecraft. Le vortex dure au moins {@link #minMillis(int)}, plus si le monde
 * d'arrivee met plus de temps a charger.
 */
public final class Passage {

    private Passage() {
    }

    /** Duree minimale du vortex pour une distance donnee, en millisecondes (section {@code passage} de la config). */
    public static int minMillis(int distance) {
        final double seconds = Math.min(RiftConfig.PASSAGE_MAX_SECONDS.get(),
                RiftConfig.PASSAGE_MIN_SECONDS.get() + RiftConfig.PASSAGE_SECONDS_PER_1000.get() * distance / 1000.0);
        return (int) Math.round(seconds * 1000.0);
    }

    /** Previent un joueur qu'il va traverser une faille. */
    public static void announce(ServerPlayer player, int distance, boolean otherLevel) {
        final int millis = minMillis(distance);
        fr.luc.therift.TheRift.LOGGER.info("Passage de {} : {} blocs, vortex {} ms au moins",
                player.getName().getString(), distance, millis);
        PacketDistributor.sendToPlayer(player, new PassagePayload(millis, otherLevel));
    }

    /** Previent les joueurs a bord du vaisseau qui saute ; renvoie leur nombre. */
    public static int announce(ServerLevel level, ServerSubLevel ship, int distance, boolean otherLevel) {
        final List<ServerPlayer> players = aboard(level, ship);
        for (ServerPlayer player : players) {
            announce(player, distance, otherLevel);
        }
        return players.size();
    }

    /** Joueurs a bord (dans la boite du vaisseau, un peu elargie). */
    private static List<ServerPlayer> aboard(ServerLevel level, ServerSubLevel ship) {
        final BoundingBox3dc box = ship.boundingBox();
        return level.getEntitiesOfClass(ServerPlayer.class,
                new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).inflate(4.0));
    }
}
