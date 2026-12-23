package fr.luc.therift.navigation.jump;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.dimension.network.PassagePayload;
import fr.luc.therift.navigation.warp.ShipGroup;
import fr.luc.therift.navigation.rift.RiftPassengers;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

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
        PacketDistributor.sendToPlayer(player, new PassagePayload(millis, otherLevel, false));
    }

    /** Previent les joueurs a bord du vaisseau qui saute ; renvoie leur nombre. */
    public static int announce(ServerLevel level, ServerSubLevel ship, int distance, boolean otherLevel) {
        final List<ServerPlayer> players = aboard(level, ship);
        for (ServerPlayer player : players) {
            announce(player, distance, otherLevel);
        }
        return players.size();
    }

    /** Joueurs a bord du vaisseau et de ceux qu'il emporte (vaisseaux fille amarres). */
    public static List<ServerPlayer> aboard(ServerLevel level, ServerSubLevel ship) {
        final List<ServerSubLevel> group = ShipGroup.carried(ship);
        return around(level, group).stream().filter(p -> RiftPassengers.isAboard(p, group)).toList();
    }

    /** Joueurs a bord ou a quelques blocs, quai compris : ils voient les annonces du depart. */
    public static List<ServerPlayer> around(ServerLevel level, Collection<ServerSubLevel> group) {
        final Set<ServerPlayer> players = new LinkedHashSet<>();
        for (ServerSubLevel member : group) {
            players.addAll(level.getEntitiesOfClass(ServerPlayer.class, member.boundingBox().toMojang().inflate(4.0)));
        }
        return new ArrayList<>(players);
    }
}
