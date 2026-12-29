package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.dungeon.DungeonRules;
import fr.luc.therift.dimension.network.InvasionMusicPayload;
import fr.luc.therift.dimension.network.InvasionMusicPayload.Cue;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Musique des invasions (demande de Luc, 29 decembre 2026) : le serveur dit aux joueurs du village ou en est l'attaque, le client joue
 * ({@code client/InvasionMusicClient}). {@link Invasion} appelle {@link #alert}, {@link #fight}, puis {@link #over} ou {@link #stop} ; qui entre au
 * village, en sort ou se reconnecte est suivi ici.
 */
final class InvasionMusic {
    private static final int EVERY = 10, REMIND = 60;
    /** Dernier signal envoye a chaque joueur qui entend la musique. */
    private static final Map<UUID, Cue> HEARS = new HashMap<>();
    private static Cue cue = Cue.NONE;
    private static boolean hunt;
    private static long begins;

    private InvasionMusic() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % EVERY == 0 && RiftWorld.isRift(level)) {
                follow(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> HEARS.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            HEARS.clear();
            cue = Cue.NONE;
        });
    }

    /** L'alerte sonne ; premiere vague a l'heure {@code at} du monde. */
    static void alert(ServerLevel level, Attacker attacker, long at) {
        hunt = attacker.hunts();
        begins = at;
        cue = Cue.ALERT;
        follow(level);
    }

    static void fight(ServerLevel level, Attacker attacker) {
        hunt = attacker.hunts();
        cue = Cue.FIGHT;
        follow(level);
    }

    /** Fin entendue par ceux qui suivaient l'attaque. */
    static void over(ServerLevel level, boolean won) {
        finish(level, won ? Cue.WON : Cue.LOST);
    }

    /** Attaque annulee : la musique s'eteint. */
    static void stop(ServerLevel level) {
        finish(level, Cue.NONE);
    }

    private static void finish(ServerLevel level, Cue last) {
        cue = Cue.NONE;
        HEARS.keySet().forEach(id -> {
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new InvasionMusicPayload(last, hunt, 0));
            }
        });
        HEARS.clear();
    }

    private static void follow(ServerLevel level) {
        if (cue == Cue.NONE) {
            return;
        }
        final boolean remind = level.getGameTime() % REMIND == 0;
        final int left = cue == Cue.ALERT ? (int) Math.max(0, begins - level.getGameTime()) : 0;
        for (ServerPlayer player : level.players()) {
            final boolean here = Invasion.inVillage(player) && !DungeonRules.holds(level, player.blockPosition());
            if (here && (HEARS.put(player.getUUID(), cue) != cue || remind)) {
                PacketDistributor.sendToPlayer(player, new InvasionMusicPayload(cue, hunt, left));
            } else if (!here && HEARS.remove(player.getUUID()) != null) {
                PacketDistributor.sendToPlayer(player, new InvasionMusicPayload(Cue.NONE, hunt, 0));
            }
        }
    }
}
